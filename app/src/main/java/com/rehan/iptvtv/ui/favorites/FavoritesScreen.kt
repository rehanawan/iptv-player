package com.rehan.iptvtv.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rehan.iptvtv.data.LiveChannel
import com.rehan.iptvtv.ui.AppViewModel
import com.rehan.iptvtv.ui.EmptyState
import com.rehan.iptvtv.ui.ErrorMessage
import com.rehan.iptvtv.ui.KeyHints
import com.rehan.iptvtv.ui.LoadingState
import com.rehan.iptvtv.ui.TallySurface
import com.rehan.iptvtv.ui.live.ChannelLogo
import com.rehan.iptvtv.ui.theme.Muted
import com.rehan.iptvtv.ui.theme.Panel

/** First tab: favourite live channels as a grid of logos. */
@Composable
fun FavoritesScreen(vm: AppViewModel) {
    LaunchedEffect(Unit) { vm.loadLive() }
    val state by vm.live.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val data = state.data
    when {
        data != null -> {
            // Keep the provider's channel order.
            val channels = remember(data, favorites) { data.channels.filter { it.streamId in favorites } }
            if (channels.isEmpty()) {
                EmptyState(
                    "Your favorite channels live here",
                    "Open Live TV and hold OK on a channel to add it.",
                )
            } else {
                FavoritesGrid(vm, channels)
            }
        }
        state.error != null -> ErrorMessage(state.error!!, onRetry = { vm.loadLive(force = true) })
        else -> LoadingState("Loading favorites…")
    }
}

@Composable
private fun FavoritesGrid(vm: AppViewModel, channels: List<LiveChannel>) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (channels.size == 1) "1 channel" else "${channels.size} channels",
                style = MaterialTheme.typography.titleMedium,
                color = Muted,
                modifier = Modifier.weight(1f),
            )
            KeyHints("OK" to "Watch", "Hold OK" to "Remove")
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(190.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 6.dp),
        ) {
            itemsIndexed(channels, key = { _, ch -> ch.streamId }) { i, ch ->
                ChannelCard(
                    channel = ch,
                    onClick = { vm.playLive(context, channels, i) },
                    onLongClick = { vm.toggleFavorite(ch.streamId) },
                )
            }
        }
    }
}

@Composable
private fun ChannelCard(channel: LiveChannel, onClick: () -> Unit, onLongClick: () -> Unit) {
    TallySurface(
        onClick = onClick,
        onLongClick = onLongClick,
        focusedScale = 1.07f,
        shape = RoundedCornerShape(14.dp),
        restingColor = Panel,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f), contentAlignment = Alignment.Center) {
                // Missing or broken logo: the channel name itself becomes the tile.
                ChannelLogo(channel, Modifier.fillMaxSize(), padding = 22, nameFallback = true)
            }
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${channel.num}", style = MaterialTheme.typography.labelLarge, color = Muted)
                Text(
                    channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
        }
    }
}
