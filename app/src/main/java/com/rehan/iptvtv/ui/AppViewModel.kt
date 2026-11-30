package com.rehan.iptvtv.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rehan.iptvtv.data.AccountInfo
import com.rehan.iptvtv.data.AuthException
import com.rehan.iptvtv.data.Category
import com.rehan.iptvtv.data.Credentials
import com.rehan.iptvtv.data.EpgEntry
import com.rehan.iptvtv.data.Episode
import com.rehan.iptvtv.data.LiveChannel
import com.rehan.iptvtv.data.Movie
import com.rehan.iptvtv.data.Network
import com.rehan.iptvtv.data.PlayItem
import com.rehan.iptvtv.data.Series
import com.rehan.iptvtv.data.SettingsStore
import com.rehan.iptvtv.data.XtreamClient
import com.rehan.iptvtv.data.normalizeServer
import com.rehan.iptvtv.player.PlaybackQueue
import com.rehan.iptvtv.player.PlayerActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed interface Session {
    data object Loading : Session
    data class LoggedOut(val error: String? = null, val prefill: Credentials? = null) : Session
    data class LoggedIn(val credentials: Credentials, val account: AccountInfo) : Session
}

sealed interface Screen {
    data object Home : Screen
    data class SeriesDetail(val series: Series) : Screen
}

data class Loadable<T>(
    val loading: Boolean = false,
    val data: T? = null,
    val error: String? = null,
)

/** Pseudo category id meaning "the whole catalog". */
const val ALL_CATEGORY = "__all__"

data class LiveLists(val categories: List<Category>, val channels: List<LiveChannel>)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val store = SettingsStore(app)
    private val client = XtreamClient(Network.http)

    private val _session = MutableStateFlow<Session>(Session.Loading)
    val session: StateFlow<Session> = _session.asStateFlow()

    private val _loginBusy = MutableStateFlow(false)
    val loginBusy: StateFlow<Boolean> = _loginBusy.asStateFlow()

    val favorites: StateFlow<Set<String>> =
        store.favorites.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val liveFormat: StateFlow<String> =
        store.liveFormat.stateIn(viewModelScope, SharingStarted.Eagerly, "ts")

    private val _stack = MutableStateFlow<List<Screen>>(listOf(Screen.Home))
    val stack: StateFlow<List<Screen>> = _stack.asStateFlow()

    val homeTab = MutableStateFlow(0)

    private val _live = MutableStateFlow(Loadable<LiveLists>())
    val live: StateFlow<Loadable<LiveLists>> = _live.asStateFlow()

    private val _vodCategories = MutableStateFlow(Loadable<List<Category>>())
    val vodCategories: StateFlow<Loadable<List<Category>>> = _vodCategories.asStateFlow()
    private val _movies = MutableStateFlow(Loadable<List<Movie>>())
    val movies: StateFlow<Loadable<List<Movie>>> = _movies.asStateFlow()
    private val movieCache = mutableMapOf<String, List<Movie>>()
    private val epgCache = mutableMapOf<String, Pair<Long, List<EpgEntry>>>()
    private var moviesJob: Job? = null

    private val _seriesCategories = MutableStateFlow(Loadable<List<Category>>())
    val seriesCategories: StateFlow<Loadable<List<Category>>> = _seriesCategories.asStateFlow()
    private val _series = MutableStateFlow(Loadable<List<Series>>())
    val series: StateFlow<Loadable<List<Series>>> = _series.asStateFlow()
    private val seriesCache = mutableMapOf<String, List<Series>>()
    private var seriesJob: Job? = null

    private val _episodes = MutableStateFlow(Loadable<List<Episode>>())
    val episodes: StateFlow<Loadable<List<Episode>>> = _episodes.asStateFlow()
    private var episodesJob: Job? = null

    private val creds: Credentials?
        get() = (_session.value as? Session.LoggedIn)?.credentials

    init {
        viewModelScope.launch {
            val saved = store.credentials.first()
            if (saved == null) {
                _session.value = Session.LoggedOut(prefill = store.lastLogin.first())
            } else {
                // Stay logged in with the saved details; verify the account quietly in the background.
                val cached = store.cachedAccount.first()
                    ?: AccountInfo(status = "Active", expiresAt = null, maxConnections = "?", activeConnections = "?")
                _session.value = Session.LoggedIn(saved, cached)
                refreshAccountInBackground(saved)
            }
        }
    }

    private var refreshJob: Job? = null

    /**
     * Re-checks the saved login without ever bouncing the user to the login screen for
     * temporary problems (HTTP 503, timeouts, no network yet). Only a definitive rejection
     * from the server (wrong password, expired/banned account) logs out.
     */
    private fun refreshAccountInBackground(c: Credentials) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            var wait = 15_000L
            while (true) {
                try {
                    val account = client.login(c)
                    store.saveAccount(account)
                    val s = _session.value
                    if (s is Session.LoggedIn && s.credentials == c) _session.value = s.copy(account = account)
                    return@launch
                } catch (e: CancellationException) {
                    throw e
                } catch (e: AuthException) {
                    if ((_session.value as? Session.LoggedIn)?.credentials == c) {
                        store.clearPassword()
                        resetData()
                        _session.value = Session.LoggedOut(error = friendly(e), prefill = c.copy(password = ""))
                    }
                    return@launch
                } catch (e: Exception) {
                    delay(wait) // transient – keep the session and try again later
                    wait = (wait * 2).coerceAtMost(5 * 60_000L)
                }
            }
        }
    }

    // ---------------- session ----------------

    fun login(server: String, username: String, password: String) {
        if (_loginBusy.value) return
        val c = Credentials(normalizeServer(server), username.trim(), password.trim())
        viewModelScope.launch { doLogin(c) }
    }

    private suspend fun doLogin(c: Credentials) {
        _loginBusy.value = true
        try {
            val account = client.login(c)
            store.saveCredentials(c)
            store.saveAccount(account)
            resetData()
            _session.value = Session.LoggedIn(c, account)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _session.value = Session.LoggedOut(error = friendly(e), prefill = c)
        } finally {
            _loginBusy.value = false
        }
    }

    fun logout() {
        val c = creds
        refreshJob?.cancel()
        viewModelScope.launch {
            store.clearPassword()
            resetData()
            _session.value = Session.LoggedOut(prefill = c?.copy(password = ""))
        }
    }

    fun reloadAll() {
        resetData()
        loadLive()
    }

    private fun resetData() {
        moviesJob?.cancel(); seriesJob?.cancel(); episodesJob?.cancel()
        _live.value = Loadable()
        _vodCategories.value = Loadable()
        _movies.value = Loadable()
        _seriesCategories.value = Loadable()
        _series.value = Loadable()
        _episodes.value = Loadable()
        movieCache.clear()
        epgCache.clear()
        seriesCache.clear()
        _stack.value = listOf(Screen.Home)
        homeTab.value = 0
    }

    // ---------------- navigation ----------------

    fun openSeries(s: Series) {
        _stack.value = _stack.value + Screen.SeriesDetail(s)
    }

    fun pop() {
        if (_stack.value.size > 1) _stack.value = _stack.value.dropLast(1)
    }

    // ---------------- loading ----------------

    private suspend fun <T> load(block: suspend () -> T): Loadable<T> = try {
        Loadable(data = block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Loadable(error = friendly(e))
    }

    fun loadLive(force: Boolean = false) {
        val c = creds ?: return
        val cur = _live.value
        if (!force && (cur.loading || cur.data != null)) return
        viewModelScope.launch {
            _live.value = Loadable(loading = true)
            _live.value = load {
                coroutineScope {
                    val cats = async { client.liveCategories(c) }
                    val channels = async { client.liveStreams(c) }
                    LiveLists(cats.await(), channels.await())
                }
            }
        }
    }

    fun loadVodCategories(force: Boolean = false) {
        val c = creds ?: return
        val cur = _vodCategories.value
        if (!force && (cur.loading || cur.data != null)) return
        viewModelScope.launch {
            _vodCategories.value = Loadable(loading = true)
            _vodCategories.value = load { client.vodCategories(c) }
        }
    }

    fun loadMovies(categoryId: String) {
        val c = creds ?: return
        moviesJob?.cancel()
        movieCache[categoryId]?.let { _movies.value = Loadable(data = it); return }
        moviesJob = viewModelScope.launch {
            _movies.value = Loadable(loading = true)
            val result = load { client.vodStreams(c, categoryId.takeUnless { it == ALL_CATEGORY }) }
            result.data?.let { movieCache[categoryId] = it }
            _movies.value = result
        }
    }

    fun loadSeriesCategories(force: Boolean = false) {
        val c = creds ?: return
        val cur = _seriesCategories.value
        if (!force && (cur.loading || cur.data != null)) return
        viewModelScope.launch {
            _seriesCategories.value = Loadable(loading = true)
            _seriesCategories.value = load { client.seriesCategories(c) }
        }
    }

    fun loadSeries(categoryId: String) {
        val c = creds ?: return
        seriesJob?.cancel()
        seriesCache[categoryId]?.let { _series.value = Loadable(data = it); return }
        seriesJob = viewModelScope.launch {
            _series.value = Loadable(loading = true)
            val result = load { client.series(c, categoryId.takeUnless { it == ALL_CATEGORY }) }
            result.data?.let { seriesCache[categoryId] = it }
            _series.value = result
        }
    }

    fun loadEpisodes(seriesId: String) {
        val c = creds ?: return
        episodesJob?.cancel()
        episodesJob = viewModelScope.launch {
            _episodes.value = Loadable(loading = true)
            _episodes.value = load { client.seriesEpisodes(c, seriesId) }
        }
    }

    // ---------------- EPG ----------------

    /** Now/next for a channel, cached for 5 minutes. Never throws; empty when unavailable. */
    suspend fun epg(streamId: String): List<EpgEntry> {
        val c = creds ?: return emptyList()
        val now = System.currentTimeMillis()
        epgCache[streamId]?.let { (at, list) -> if (now - at < 5 * 60_000) return list }
        return try {
            client.shortEpg(c, streamId).also { epgCache[streamId] = now to it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }

    // ---------------- settings ----------------

    fun toggleFavorite(streamId: String) {
        viewModelScope.launch { store.toggleFavorite(streamId) }
    }

    fun setLiveFormat(format: String) {
        viewModelScope.launch { store.setLiveFormat(format) }
    }

    // ---------------- playback ----------------

    fun playLive(context: Context, channels: List<LiveChannel>, index: Int) {
        val c = creds ?: return
        val format = liveFormat.value
        val items = channels.map {
            PlayItem(
                title = "${it.num}. ${it.name}",
                url = client.liveUrl(c, it.streamId, format),
                isLive = true,
                streamId = it.streamId,
                logo = it.logo,
            )
        }
        PlaybackQueue.set(items, index) { id -> client.shortEpg(c, id) }
        startPlayer(context)
    }

    fun playMovie(context: Context, movie: Movie) {
        val c = creds ?: return
        PlaybackQueue.set(
            listOf(PlayItem(movie.name, client.movieUrl(c, movie.streamId, movie.extension), false, logo = movie.poster)),
            0,
        )
        startPlayer(context)
    }

    fun playEpisodes(context: Context, seriesName: String, episodes: List<Episode>, index: Int) {
        val c = creds ?: return
        val items = episodes.map {
            PlayItem(
                title = "$seriesName – S${it.season}E${it.episodeNum} ${it.title}",
                url = client.episodeUrl(c, it.id, it.extension),
                isLive = false,
                logo = it.image,
            )
        }
        PlaybackQueue.set(items, index)
        startPlayer(context)
    }

    private fun startPlayer(context: Context) {
        context.startActivity(Intent(context, PlayerActivity::class.java))
    }

    private fun friendly(e: Throwable): String = when (e) {
        is UnknownHostException -> "Server not found – check the server URL and your internet connection."
        is SocketTimeoutException -> "The server did not respond in time. Try again."
        is IOException -> e.message ?: "Network error"
        else -> e.message ?: e.javaClass.simpleName
    }
}
