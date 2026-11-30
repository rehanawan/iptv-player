package com.rehan.iptvtv.player

import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import androidx.media3.ui.PlayerView
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.rehan.iptvtv.data.EpgEntry
import com.rehan.iptvtv.data.PlayItem
import com.rehan.iptvtv.data.USER_AGENT
import com.rehan.iptvtv.ui.theme.Accent
import com.rehan.iptvtv.ui.theme.IptvTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Movies/episodes give up after this many failed reconnects. Live channels keep trying. */
private const val MAX_RETRIES = 5

/** Longest wait between live reconnect attempts. */
private const val MAX_LIVE_RETRY_DELAY_MS = 10_000L

/** A live stream whose position hasn't moved for this long is treated as dead and reopened. */
private const val LIVE_STALL_MS = 12_000L

/** How long the remote must rest on a channel before its stream is opened. */
private const val ZAP_SETTLE_MS = 400L

/**
 * Full-screen player.
 * Live TV: ▲/▼ or CH+/CH− zap channels, OK shows/hides the info bar.
 * Movies/episodes: standard Media3 controls; next episode plays automatically.
 */
@OptIn(UnstableApi::class)
class PlayerActivity : ComponentActivity() {

    private var exo: ExoPlayer? = null
    private var playerView: PlayerView? = null

    private val index = mutableIntStateOf(0)
    private val showInfo = mutableStateOf(true)
    private val epg = mutableStateOf<List<EpgEntry>>(emptyList())
    private val status = mutableStateOf<String?>(null)

    private var retries = 0
    private var hideJob: Job? = null
    private var epgJob: Job? = null
    private var retryJob: Job? = null
    private var zapJob: Job? = null

    private val items: List<PlayItem> get() = PlaybackQueue.items
    private val current: PlayItem get() = items[index.intValue]
    private val isLive: Boolean get() = items.firstOrNull()?.isLive == true

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_READY -> {
                    status.value = null
                    retries = 0
                }
                // A live channel never really ends: the provider closed the connection. Reconnect.
                Player.STATE_ENDED ->
                    if (isLive) scheduleRetry(null)
                    else if (index.intValue < items.lastIndex) step(1)
                else -> Unit
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val p = exo ?: return
            if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                p.seekToDefaultPosition()
                p.prepare()
                return
            }
            scheduleRetry(error)
        }
    }

    /**
     * Reconnects after an error or a dropped stream. Live channels retry indefinitely (backing off
     * to [MAX_LIVE_RETRY_DELAY_MS]) and reopen the stream from scratch, as switching channel and
     * back would. Movies/episodes resume at their position and give up after [MAX_RETRIES].
     */
    private fun scheduleRetry(error: PlaybackException?) {
        if (retryJob?.isActive == true) return
        if (!isLive && retries >= MAX_RETRIES) {
            status.value = "Can't play this stream (${error?.errorCodeName ?: "ended"})"
            showInfo.value = true
            return
        }
        retries++
        status.value = if (isLive) "Signal lost – reconnecting…" else "Connection lost – retrying ($retries/$MAX_RETRIES)…"
        showInfo.value = true
        val wait = if (isLive) (1_000L * retries).coerceAtMost(MAX_LIVE_RETRY_DELAY_MS) else 2_000L * retries
        retryJob = lifecycleScope.launch {
            delay(wait)
            if (isLive) reopenLive() else exo?.prepare()
        }
    }

    /** Opens the current live channel again on a fresh connection. */
    private fun reopenLive() {
        val p = exo ?: return
        p.stop()
        p.setMediaItem(mediaItem(current))
        p.prepare()
        p.play()
    }

    private fun mediaItem(item: PlayItem): MediaItem {
        val builder = MediaItem.Builder().setUri(item.url)
        if (item.url.endsWith(".m3u8", ignoreCase = true)) builder.setMimeType(MimeTypes.APPLICATION_M3U8)
        return builder.build()
    }

    /**
     * Some providers stop sending data without closing the connection, so the player buffers
     * forever without an error. While the activity is visible, reopen a live stream whose
     * position hasn't advanced for [LIVE_STALL_MS].
     */
    private suspend fun watchForStalls() {
        var lastPos = -1L
        var stuckSince = 0L
        while (true) {
            delay(2_000)
            val p = exo ?: continue
            val active = isLive && p.playWhenReady && zapJob?.isActive != true && retryJob?.isActive != true &&
                (p.playbackState == Player.STATE_BUFFERING || p.playbackState == Player.STATE_READY)
            val pos = p.currentPosition
            val now = System.currentTimeMillis()
            if (!active || pos != lastPos) {
                lastPos = pos
                stuckSince = now
                continue
            }
            if (now - stuckSince >= LIVE_STALL_MS) {
                stuckSince = now
                scheduleRetry(null)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (items.isEmpty()) {
            finish()
            return
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        index.intValue = PlaybackQueue.index.coerceIn(0, items.lastIndex)

        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
        val extractors = DefaultExtractorsFactory()
            .setTsExtractorFlags(DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES)

        // Start as soon as ~1 s is buffered (default 2.5 s) so channels come up faster, and keep the
        // buffer modest (15–30 s instead of 50 s) to spare memory on TV hardware.
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 30_000, 1_000, 2_500)
            .build()
        // If the preferred hardware decoder can't initialise a stream (seen on some MediaTek TV chips),
        // try the next available decoder instead of failing.
        val renderers = DefaultRenderersFactory(this).setEnableDecoderFallback(true)

        exo = ExoPlayer.Builder(this, renderers)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(DefaultMediaSourceFactory(http, extractors))
            .build()
            .apply {
                addListener(listener)
                playWhenReady = true
            }

        setContent { IptvTheme { PlayerScreen() } }
        playCurrent()
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { watchForStalls() } }
    }

    private fun playCurrent() {
        zapJob?.cancel()
        val item = current
        PlaybackQueue.index = index.intValue
        retries = 0
        retryJob?.cancel()
        status.value = null
        exo?.run {
            setMediaItem(mediaItem(item))
            prepare()
            play()
        }
        flashInfo()
        loadEpg(item)
    }

    private fun step(delta: Int) {
        if (items.size < 2) return
        index.intValue = (index.intValue + delta).mod(items.size)
        if (!isLive) {
            playCurrent()
            return
        }
        // Live zapping: show the new channel's info at once, but only open its stream once the
        // remote settles. Holding ▲/▼ would otherwise open a connection per channel, which trips
        // providers' connection limits (single-connection accounts get errors such as HTTP 503).
        // Stopping right away also frees the current connection for the next channel.
        exo?.stop()
        retryJob?.cancel()
        status.value = null
        epg.value = emptyList()
        flashInfo()
        zapJob?.cancel()
        zapJob = lifecycleScope.launch {
            delay(ZAP_SETTLE_MS)
            playCurrent()
        }
    }

    private fun flashInfo() {
        showInfo.value = true
        hideJob?.cancel()
        hideJob = lifecycleScope.launch {
            delay(5000)
            if (status.value == null) showInfo.value = false
        }
    }

    private fun loadEpg(item: PlayItem) {
        epgJob?.cancel()
        epg.value = emptyList()
        val loader = PlaybackQueue.epgLoader
        val id = item.streamId
        if (!item.isLive || loader == null || id == null) return
        epgJob = lifecycleScope.launch {
            epg.value = try {
                loader(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK || items.isEmpty()) return super.dispatchKeyEvent(event)

        if (isLive) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                        step(-1); return true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_CHANNEL_UP -> {
                        step(1); return true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_INFO,
                    KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (showInfo.value && status.value == null) showInfo.value = false else flashInfo()
                        return true
                    }
                }
            }
            return super.dispatchKeyEvent(event)
        }

        // Movies / episodes: let PlayerView show its controls and handle seeking.
        val view = playerView
        if (view != null && view.dispatchKeyEvent(event)) return true
        return super.dispatchKeyEvent(event)
    }

    override fun onStop() {
        super.onStop()
        zapJob?.cancel()
        retryJob?.cancel()
        // Live: close the stream so the provider connection is released while the app is in the
        // background (onRestart reopens it). Movies/episodes: pause, keeping the position.
        if (isLive) exo?.stop() else exo?.pause()
    }

    override fun onRestart() {
        super.onRestart()
        if (items.isEmpty()) return
        if (isLive) playCurrent() else exo?.play()
    }

    override fun onDestroy() {
        super.onDestroy()
        hideJob?.cancel(); epgJob?.cancel(); retryJob?.cancel(); zapJob?.cancel()
        exo?.release()
        exo = null
        playerView = null
    }

    @Composable
    private fun PlayerScreen() {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exo
                        useController = !isLive
                        setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS)
                        isFocusable = true
                        isFocusableInTouchMode = true
                        playerView = this
                        post { requestFocus() }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            if (showInfo.value || status.value != null) {
                InfoOverlay(
                    item = current,
                    position = index.intValue + 1,
                    total = items.size,
                    epg = epg.value,
                    status = status.value,
                    live = isLive,
                    modifier = Modifier.align(if (isLive) Alignment.BottomCenter else Alignment.TopCenter),
                )
            }
        }
    }
}

@Composable
private fun InfoOverlay(
    item: PlayItem,
    position: Int,
    total: Int,
    epg: List<EpgEntry>,
    status: String?,
    live: Boolean,
    modifier: Modifier = Modifier,
) {
    val fmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    Column(
        modifier
            .fillMaxWidth()
            .background(Color(0xCC000000))
            .padding(horizontal = 48.dp, vertical = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (item.logo != null && live) {
                AsyncImage(model = item.logo, contentDescription = null, modifier = Modifier.size(56.dp))
                Spacer(Modifier.width(16.dp))
            }
            Column {
                Text(
                    item.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (live) {
                    Text(
                        "Channel $position of $total   •   ▲▼ change channel   •   OK hide info   •   Back to list",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB0BEC5),
                    )
                }
            }
        }
        epg.take(2).forEachIndexed { i, e ->
            Spacer(Modifier.height(8.dp))
            val label = if (i == 0) "NOW" else "NEXT"
            Text(
                "$label   ${fmt.format(Date(e.start * 1000))}–${fmt.format(Date(e.end * 1000))}   ${e.title}",
                color = if (i == 0) Accent else Color.White,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (i == 0 && e.description.isNotBlank()) {
                Text(
                    e.description,
                    color = Color(0xFFCFD8DC),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (status != null) {
            Spacer(Modifier.height(8.dp))
            Text(status, color = Color(0xFFFFB74D), style = MaterialTheme.typography.titleSmall)
        }
    }
}
