package com.rehan.iptvtv.data

import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit

/** Some providers block unknown players. Change this if yours rejects the app. */
const val USER_AGENT = "IPTVPlayer/1.0 (Linux; Android TV)"

object Network {
    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
}

/** The server rejected the credentials or the account is no longer usable. Never retried. */
class AuthException(message: String) : IOException(message)

/** Non-2xx HTTP response. */
class HttpStatusException(val code: Int) : IOException("Server returned HTTP $code")

/** 5xx / 429 / dropped connections are usually momentary on Xtream panels (overload, rate limiting). */
private fun Throwable.isTransient(): Boolean = when (this) {
    is AuthException -> false
    is HttpStatusException -> code >= 500 || code == 429 || code == 408
    is InterruptedIOException, is IOException -> true // timeouts, resets, DNS hiccups after TV wake
    else -> false
}

/** Accepts "host:port", "http://host:port/" or even a full player_api / get.php link. */
fun normalizeServer(raw: String): String {
    var s = raw.trim()
    if (!s.startsWith("http://", ignoreCase = true) && !s.startsWith("https://", ignoreCase = true)) {
        s = "http://$s"
    }
    s = s.substringBefore("/player_api.php").substringBefore("/get.php").substringBefore("?")
    return s.trimEnd('/')
}

// ---- lenient JSON helpers: Xtream servers mix numbers, strings and nulls freely ----

internal fun JsonObject.str(key: String): String? {
    val e = this[key] ?: return null
    if (e is JsonNull) return null
    val content = (e as? JsonPrimitive)?.content ?: return null
    return content.takeIf { it.isNotBlank() && it != "null" }
}

internal fun JsonObject.int(key: String): Int? = str(key)?.toDoubleOrNull()?.toInt()

private fun JsonElement.objects(): List<JsonObject> =
    (this as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()

/**
 * Minimal Xtream Codes API client.
 * Docs (community): player_api.php?username=&password=&action=...
 */
class XtreamClient(private val http: OkHttpClient) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /** Delays between attempts; providers often answer the first request(s) with 503 and then succeed. */
    private val retryDelaysMs = longArrayOf(1_000, 2_000, 4_000)

    private suspend fun call(
        c: Credentials,
        action: String?,
        params: Map<String, String> = emptyMap(),
    ): JsonElement {
        var attempt = 0
        while (true) {
            try {
                return callOnce(c, action, params)
            } catch (e: IOException) {
                if (!e.isTransient() || attempt >= retryDelaysMs.size) throw e
                delay(retryDelaysMs[attempt++])
            }
        }
    }

    private suspend fun callOnce(
        c: Credentials,
        action: String?,
        params: Map<String, String>,
    ): JsonElement = withContext(Dispatchers.IO) {
        val base: HttpUrl = try {
            "${c.server}/player_api.php".toHttpUrl()
        } catch (e: IllegalArgumentException) {
            throw AuthException("Invalid server address")
        }
        val url = base.newBuilder()
            .addQueryParameter("username", c.username)
            .addQueryParameter("password", c.password)
            .apply {
                if (action != null) addQueryParameter("action", action)
                params.forEach { (k, v) -> addQueryParameter(k, v) }
            }
            .build()
        val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw HttpStatusException(response.code)
            val body = response.body?.string().orEmpty().trim()
            if (body.isEmpty()) {
                JsonNull
            } else {
                try {
                    json.parseToJsonElement(body)
                } catch (e: IllegalArgumentException) {
                    throw IOException("Unexpected response from server")
                }
            }
        }
    }

    suspend fun login(c: Credentials): AccountInfo {
        val root = call(c, null) as? JsonObject
            ?: throw IOException("Unexpected response from server")
        val info = root["user_info"] as? JsonObject
            ?: throw AuthException("Login failed – check username and password")
        if (info.int("auth") == 0) throw AuthException("Login failed – check username and password")
        val status = info.str("status") ?: "Unknown"
        if (status.equals("Expired", true) || status.equals("Banned", true) || status.equals("Disabled", true)) {
            throw AuthException("Account status: $status")
        }
        return AccountInfo(
            status = status,
            expiresAt = info.str("exp_date")?.toLongOrNull(),
            maxConnections = info.str("max_connections") ?: "?",
            activeConnections = info.str("active_cons") ?: "?",
        )
    }

    private fun categories(el: JsonElement) = el.objects().map {
        Category(it.str("category_id") ?: "", it.str("category_name") ?: "Unnamed")
    }

    suspend fun liveCategories(c: Credentials) = categories(call(c, "get_live_categories"))
    suspend fun vodCategories(c: Credentials) = categories(call(c, "get_vod_categories"))
    suspend fun seriesCategories(c: Credentials) = categories(call(c, "get_series_categories"))

    private fun categoryParam(categoryId: String?): Map<String, String> =
        if (categoryId == null) emptyMap() else mapOf("category_id" to categoryId)

    suspend fun liveStreams(c: Credentials): List<LiveChannel> =
        call(c, "get_live_streams").objects().mapIndexedNotNull { i, o ->
            val id = o.str("stream_id") ?: return@mapIndexedNotNull null
            LiveChannel(
                streamId = id,
                num = o.int("num") ?: (i + 1),
                name = o.str("name") ?: "Channel $id",
                logo = o.str("stream_icon"),
                categoryId = o.str("category_id") ?: "",
                epgChannelId = o.str("epg_channel_id"),
                hasArchive = o.int("tv_archive") == 1,
            )
        }

    /** [categoryId] null = every movie in the catalog. */
    suspend fun vodStreams(c: Credentials, categoryId: String?): List<Movie> =
        call(c, "get_vod_streams", categoryParam(categoryId)).objects().mapNotNull { o ->
            val id = o.str("stream_id") ?: return@mapNotNull null
            Movie(
                streamId = id,
                name = o.str("name") ?: "Movie $id",
                poster = o.str("stream_icon"),
                categoryId = o.str("category_id") ?: categoryId.orEmpty(),
                extension = o.str("container_extension") ?: "mp4",
                rating = o.str("rating"),
            )
        }

    /** [categoryId] null = every series in the catalog. */
    suspend fun series(c: Credentials, categoryId: String?): List<Series> =
        call(c, "get_series", categoryParam(categoryId)).objects().mapNotNull { o ->
            val id = o.str("series_id") ?: return@mapNotNull null
            Series(
                seriesId = id,
                name = o.str("name") ?: "Series $id",
                cover = o.str("cover"),
                categoryId = o.str("category_id") ?: categoryId.orEmpty(),
                plot = o.str("plot"),
            )
        }

    suspend fun seriesEpisodes(c: Credentials, seriesId: String): List<Episode> {
        val root = call(c, "get_series_info", mapOf("series_id" to seriesId)) as? JsonObject
            ?: return emptyList()
        val raw = mutableListOf<Pair<Int?, JsonObject>>()
        // "episodes" is usually {"1":[...], "2":[...]}, but some panels send [[...],[...]]
        when (val eps = root["episodes"]) {
            is JsonObject -> eps.forEach { (season, arr) ->
                (arr as? JsonArray)?.forEach { e ->
                    if (e is JsonObject) raw.add(season.toIntOrNull() to e)
                }
            }
            is JsonArray -> eps.forEach { group ->
                if (group is JsonArray) {
                    group.forEach { e -> if (e is JsonObject) raw.add(null to e) }
                } else if (group is JsonObject) {
                    raw.add(null to group)
                }
            }
            else -> Unit
        }
        return raw.mapNotNull { (seasonKey, o) ->
            val id = o.str("id") ?: return@mapNotNull null
            val info = o["info"] as? JsonObject
            Episode(
                id = id,
                season = o.int("season") ?: seasonKey ?: 1,
                episodeNum = o.int("episode_num") ?: 0,
                title = o.str("title") ?: "Episode",
                extension = o.str("container_extension") ?: "mp4",
                image = info?.str("movie_image"),
            )
        }.sortedWith(compareBy<Episode>({ it.season }, { it.episodeNum }))
    }

    suspend fun shortEpg(c: Credentials, streamId: String): List<EpgEntry> {
        val root = call(c, "get_short_epg", mapOf("stream_id" to streamId, "limit" to "4")) as? JsonObject
            ?: return emptyList()
        val now = System.currentTimeMillis() / 1000
        return (root["epg_listings"] ?: JsonNull).objects().map { o ->
            EpgEntry(
                title = decode(o.str("title")),
                description = decode(o.str("description")),
                start = o.str("start_timestamp")?.toLongOrNull() ?: 0L,
                end = o.str("stop_timestamp")?.toLongOrNull() ?: 0L,
            )
        }.filter { it.end == 0L || it.end > now }
    }

    /** EPG titles/descriptions are base64-encoded by Xtream panels. */
    private fun decode(s: String?): String {
        if (s.isNullOrBlank()) return ""
        return try {
            String(Base64.decode(s, Base64.DEFAULT), Charsets.UTF_8)
        } catch (e: IllegalArgumentException) {
            s
        }
    }

    // ---- playback URLs ----

    private fun seg(s: String): String = Uri.encode(s)

    fun liveUrl(c: Credentials, streamId: String, format: String) =
        "${c.server}/live/${seg(c.username)}/${seg(c.password)}/$streamId.$format"

    fun movieUrl(c: Credentials, streamId: String, ext: String) =
        "${c.server}/movie/${seg(c.username)}/${seg(c.password)}/$streamId.$ext"

    fun episodeUrl(c: Credentials, episodeId: String, ext: String) =
        "${c.server}/series/${seg(c.username)}/${seg(c.password)}/$episodeId.$ext"
}
