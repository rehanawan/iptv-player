package com.rehan.iptvtv.ui.series

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.rehan.iptvtv.data.Episode
import com.rehan.iptvtv.data.Series
import com.rehan.iptvtv.ui.AppViewModel
import com.rehan.iptvtv.ui.EmptyState
import com.rehan.iptvtv.ui.ErrorMessage
import com.rehan.iptvtv.ui.KeyHints
import com.rehan.iptvtv.ui.LoadingState
import com.rehan.iptvtv.ui.TallySurface
import com.rehan.iptvtv.ui.theme.Ink
import com.rehan.iptvtv.ui.theme.Muted
import com.rehan.iptvtv.ui.theme.Panel
import com.rehan.iptvtv.ui.theme.Paper
import com.rehan.iptvtv.ui.theme.Tally

@Composable
fun SeriesDetailScreen(vm: AppViewModel, series: Series) {
    val context = LocalContext.current
    LaunchedEffect(series.seriesId) { vm.loadEpisodes(series.seriesId) }
    val state by vm.episodes.collectAsStateWithLifecycle()
    val episodes = state.data

    Box(Modifier.fillMaxSize()) {
        // Soft, blurred cover behind the header for atmosphere (blur is a no-op before Android 12).
        AsyncImage(
            model = series.cover,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(360.dp).blur(40.dp).alpha(0.28f),
        )
        Box(
            Modifier.fillMaxWidth().height(360.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Ink))),
        )

        Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 28.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                var coverFailed by remember(series.cover) { mutableStateOf(series.cover.isNullOrBlank()) }
                if (!coverFailed) {
                    AsyncImage(
                        model = series.cover,
                        contentDescription = series.name,
                        contentScale = ContentScale.Crop,
                        onError = { coverFailed = true },
                        modifier = Modifier
                            .size(width = 140.dp, height = 210.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Panel),
                    )
                    Spacer(Modifier.width(28.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(series.name, style = MaterialTheme.typography.displaySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    episodes?.takeIf { it.isNotEmpty() }?.let { eps ->
                        val seasons = eps.map { it.season }.distinct().size
                        Text(
                            "${plural(seasons, "season")}, ${plural(eps.size, "episode")}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Muted,
                        )
                    }
                    series.plot?.let {
                        Text(
                            it,
                            color = Paper.copy(alpha = 0.82f),
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(720.dp),
                        )
                    }
                    KeyHints("OK" to "Play episode", "Back" to "Series", modifier = Modifier.padding(top = 4.dp))
                }
            }
            Spacer(Modifier.height(22.dp))

            when {
                state.loading -> LoadingState("Loading episodes…")
                state.error != null -> ErrorMessage(state.error!!, onRetry = { vm.loadEpisodes(series.seriesId) })
                episodes == null -> LoadingState("Loading episodes…")
                episodes.isEmpty() -> EmptyState("No episodes yet", "Your provider hasn't added episodes for this series.")
                else -> EpisodeBrowser(series, episodes) { list, i -> vm.playEpisodes(context, series.name, list, i) }
            }
        }
    }
}

@Composable
private fun EpisodeBrowser(series: Series, episodes: List<Episode>, onPlay: (List<Episode>, Int) -> Unit) {
    val seasons = remember(episodes) { episodes.map { it.season }.distinct().sorted() }
    var selectedSeason by rememberSaveable(series.seriesId) { mutableStateOf(seasons.first()) }
    val seasonEpisodes = remember(episodes, selectedSeason) { episodes.filter { it.season == selectedSeason } }
    // Some panels number every episode "1"; fall back to list position when numbers aren't usable.
    val useOwnNumbers = remember(seasonEpisodes) {
        seasonEpisodes.all { it.episodeNum > 0 } && seasonEpisodes.map { it.episodeNum }.distinct().size == seasonEpisodes.size
    }
    val firstEpisode = remember { FocusRequester() }
    LaunchedEffect(series.seriesId) { runCatching { firstEpisode.requestFocus() } }

    Column(Modifier.fillMaxSize()) {
        if (seasons.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp),
            ) {
                items(seasons) { s ->
                    SeasonChip("Season $s", s == selectedSeason) { selectedSeason = s }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp),
        ) {
            itemsIndexed(seasonEpisodes, key = { _, e -> e.id }) { i, ep ->
                EpisodeRow(
                    ep,
                    number = if (useOwnNumbers) ep.episodeNum else i + 1,
                    fallbackImage = series.cover,
                    modifier = if (i == 0) Modifier.focusRequester(firstEpisode) else Modifier,
                ) { onPlay(seasonEpisodes, i) }
            }
        }
    }
}

@Composable
private fun SeasonChip(label: String, selected: Boolean, onSelect: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    TallySurface(
        onClick = onSelect,
        selected = selected,
        shape = CircleShape,
        modifier = Modifier.onFocusChanged {
            focused = it.isFocused
            if (it.isFocused) onSelect()
        },
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected && !focused) Tally else Paper,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun EpisodeRow(ep: Episode, number: Int, fallbackImage: String?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TallySurface(
        onClick = onClick,
        focusedScale = 1.015f,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(width = 160.dp, height = 90.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Panel),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = ep.image ?: fallbackImage,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                // Play glyph, readable over any thumbnail.
                Box(
                    Modifier.size(34.dp).background(Ink.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text("▶", color = Paper, style = MaterialTheme.typography.labelLarge) }
            }
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Episode $number",
                    style = MaterialTheme.typography.labelLarge,
                    color = Muted,
                )
                Text(ep.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun plural(n: Int, word: String) = if (n == 1) "1 $word" else "$n ${word}s"
