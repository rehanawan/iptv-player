package com.rehan.iptvtv.ui.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.rehan.iptvtv.data.Category
import com.rehan.iptvtv.data.EpgEntry
import com.rehan.iptvtv.data.LiveChannel
import com.rehan.iptvtv.ui.AppViewModel
import com.rehan.iptvtv.ui.CategoryList
import com.rehan.iptvtv.ui.EmptyState
import com.rehan.iptvtv.ui.ErrorMessage
import com.rehan.iptvtv.ui.KeyHints
import com.rehan.iptvtv.ui.LiveLists
import com.rehan.iptvtv.ui.LoadingState
import com.rehan.iptvtv.ui.Pill
import com.rehan.iptvtv.ui.SearchField
import com.rehan.iptvtv.ui.TallySurface
import com.rehan.iptvtv.ui.matchesQuery
import com.rehan.iptvtv.ui.theme.Hairline
import com.rehan.iptvtv.ui.theme.Muted
import com.rehan.iptvtv.ui.theme.OnAir
import com.rehan.iptvtv.ui.theme.Panel
import com.rehan.iptvtv.ui.theme.Tally
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val ALL = "__all__"

@Composable
fun LiveScreen(vm: AppViewModel) {
    LaunchedEffect(Unit) { vm.loadLive() }
    val state by vm.live.collectAsStateWithLifecycle()
    val data = state.data
    when {
        state.loading -> LoadingState("Loading channels…")
        state.error != null -> ErrorMessage(state.error!!, onRetry = { vm.loadLive(force = true) })
        data != null -> LiveContent(vm, data)
        else -> LoadingState("Loading channels…")
    }
}

@Composable
private fun LiveContent(vm: AppViewModel, data: LiveLists) {
    val context = LocalContext.current
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    var selectedCat by rememberSaveable { mutableStateOf(ALL) }
    var query by rememberSaveable { mutableStateOf("") }
    var focused by remember { mutableStateOf<LiveChannel?>(null) }

    val categories = remember(data) { listOf(Category(ALL, "All channels")) + data.categories }
    val counts = remember(data) {
        data.channels.groupingBy { it.categoryId }.eachCount() + (ALL to data.channels.size)
    }
    val channels: List<LiveChannel> = remember(data, selectedCat, query) {
        val inCategory = if (selectedCat == ALL) data.channels else data.channels.filter { it.categoryId == selectedCat }
        if (query.isBlank()) inCategory else inCategory.filter { matchesQuery(it.name, query) }
    }

    Row(Modifier.fillMaxSize()) {
        CategoryList(categories, selectedCat, onSelect = { selectedCat = it }, counts = counts, width = 220.dp)
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f).fillMaxHeight()) {
            SearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Search ${categories.firstOrNull { it.id == selectedCat }?.name ?: "channels"}",
                modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (channels.isEmpty()) {
                    if (query.isNotBlank()) {
                        EmptyState("No channels match \"${query.trim()}\"", "Try a shorter name, or search in All channels.")
                    } else {
                        EmptyState("This category is empty", "Pick another category on the left.")
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp),
                    ) {
                        itemsIndexed(channels, key = { _, ch -> ch.streamId }) { i, ch ->
                            ChannelRow(
                                channel = ch,
                                isFavorite = ch.streamId in favorites,
                                onClick = { vm.playLive(context, channels, i) },
                                onLongClick = { vm.toggleFavorite(ch.streamId) },
                                onFocused = { focused = ch },
                            )
                        }
                    }
                }
            }
            KeyHints("OK" to "Watch", "Hold OK" to "Favorite", modifier = Modifier.padding(top = 10.dp, start = 4.dp))
        }
        Spacer(Modifier.width(18.dp))
        NowNextPanel(vm, focused, Modifier.width(270.dp).fillMaxHeight())
    }
}

@Composable
private fun ChannelRow(
    channel: LiveChannel,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onFocused: () -> Unit,
) {
    TallySurface(
        onClick = onClick,
        onLongClick = onLongClick,
        focusedScale = 1.02f,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) onFocused() },
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${channel.num}",
                style = MaterialTheme.typography.labelLarge,
                color = Muted,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.width(38.dp),
            )
            Spacer(Modifier.width(10.dp))
            ChannelLogo(channel, Modifier.size(width = 52.dp, height = 34.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                channel.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (isFavorite) Text("★", color = Tally, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun ChannelLogo(channel: LiveChannel, modifier: Modifier = Modifier, padding: Int = 4, nameFallback: Boolean = false) {
    Box(
        modifier.background(Panel, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        var failed by remember(channel.logo) { mutableStateOf(channel.logo.isNullOrBlank()) }
        if (failed && nameFallback) {
            Text(
                channel.name,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(16.dp),
            )
        } else if (failed) {
            Text(
                channel.name.take(2).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = Muted,
            )
        } else {
            AsyncImage(
                model = channel.logo,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize().padding(padding.dp),
            )
        }
    }
}

/** Right-hand panel: what's on the focused channel now and next. */
@Composable
private fun NowNextPanel(vm: AppViewModel, channel: LiveChannel?, modifier: Modifier) {
    val epg by produceState<List<EpgEntry>?>(null, channel?.streamId) {
        value = null
        val id = channel?.streamId ?: return@produceState
        delay(350) // wait until the remote settles on a channel
        value = vm.epg(id)
    }
    Column(
        modifier
            .background(Panel.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (channel == null) {
            EmptyState("Pick a channel", "Its programme guide shows here.")
            return@Column
        }
        ChannelLogo(channel, Modifier.fillMaxWidth().aspectRatio(16f / 9f), padding = 18, nameFallback = true)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill("LIVE", OnAir)
            Text("Channel ${channel.num}", style = MaterialTheme.typography.labelLarge, color = Muted)
        }
        Text(channel.name, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Box(Modifier.fillMaxWidth().height(1.dp).background(Hairline))

        val list = epg
        when {
            list == null -> Text("Loading guide…", color = Muted, style = MaterialTheme.typography.bodyMedium)
            list.isEmpty() -> Text("No programme guide for this channel.", color = Muted, style = MaterialTheme.typography.bodyMedium)
            else -> {
                val now = list.first()
                Programme("Now", now, showProgress = true)
                list.getOrNull(1)?.let { Programme("Next", it, showProgress = false) }
            }
        }
    }
}

@Composable
private fun Programme(label: String, e: EpgEntry, showProgress: Boolean) {
    val fmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val span = if (e.start > 0 && e.end > 0) "${fmt.format(Date(e.start * 1000))} – ${fmt.format(Date(e.end * 1000))}" else ""
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = if (showProgress) Tally else Muted)
            Text(span, style = MaterialTheme.typography.labelMedium, color = Muted)
        }
        Text(e.title.ifBlank { "Untitled" }, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (showProgress && e.start > 0 && e.end > e.start) {
            val nowSec = System.currentTimeMillis() / 1000
            val p = ((nowSec - e.start).toFloat() / (e.end - e.start)).coerceIn(0f, 1f)
            Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(3.dp).background(Hairline, RoundedCornerShape(2.dp))) {
                Box(Modifier.fillMaxWidth(p).fillMaxHeight().background(Tally, RoundedCornerShape(2.dp)))
            }
        }
        if (showProgress && e.description.isNotBlank()) {
            Text(
                e.description,
                style = MaterialTheme.typography.bodyMedium,
                color = Muted,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
