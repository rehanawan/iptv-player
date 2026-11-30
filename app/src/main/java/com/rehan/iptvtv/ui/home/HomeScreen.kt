package com.rehan.iptvtv.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Tab
import androidx.tv.material3.TabDefaults
import androidx.tv.material3.TabRow
import androidx.tv.material3.TabRowDefaults
import androidx.tv.material3.Text
import com.rehan.iptvtv.ui.AppViewModel
import com.rehan.iptvtv.ui.Clock
import com.rehan.iptvtv.ui.Session
import com.rehan.iptvtv.ui.favorites.FavoritesScreen
import com.rehan.iptvtv.ui.live.LiveScreen
import com.rehan.iptvtv.ui.movies.MoviesScreen
import com.rehan.iptvtv.ui.series.SeriesScreen
import com.rehan.iptvtv.ui.settings.SettingsScreen
import com.rehan.iptvtv.ui.theme.Muted
import com.rehan.iptvtv.ui.theme.OnTally
import com.rehan.iptvtv.ui.theme.PanelRaised
import com.rehan.iptvtv.ui.theme.Paper
import com.rehan.iptvtv.ui.theme.Tally

private val tabs = listOf("Favorites", "Live TV", "Movies", "Series", "Settings")

@Composable
fun HomeScreen(vm: AppViewModel, session: Session.LoggedIn) {
    val selected by vm.homeTab.collectAsStateWithLifecycle()
    // Land the remote on the current tab at launch, so the first key press does something visible.
    val tabFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { tabFocus.requestFocus() } }

    Column(Modifier.fillMaxSize().padding(start = 40.dp, end = 40.dp, top = 22.dp, bottom = 18.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Wordmark()
            Spacer(Modifier.width(40.dp))
            TabRow(
                selectedTabIndex = selected,
                indicator = { positions, rowFocused ->
                    positions.getOrNull(selected)?.let {
                        TabRowDefaults.PillIndicator(
                            currentTabPosition = it,
                            doesTabRowHaveFocus = rowFocused,
                            activeColor = Tally,
                            inactiveColor = PanelRaised,
                        )
                    }
                },
            ) {
                tabs.forEachIndexed { i, title ->
                    Tab(
                        selected = i == selected,
                        onFocus = { vm.homeTab.value = i },
                        modifier = if (i == selected) Modifier.focusRequester(tabFocus) else Modifier,
                        colors = TabDefaults.pillIndicatorTabColors(
                            contentColor = Muted,
                            selectedContentColor = Paper,
                            focusedContentColor = OnTally,
                            focusedSelectedContentColor = OnTally,
                        ),
                    ) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Clock()
        }
        Spacer(Modifier.height(22.dp))
        Box(Modifier.fillMaxWidth().weight(1f)) {
            when (selected) {
                0 -> FavoritesScreen(vm)
                1 -> LiveScreen(vm)
                2 -> MoviesScreen(vm)
                3 -> SeriesScreen(vm)
                else -> SettingsScreen(vm, session)
            }
        }
    }
}

/** App mark: the name with an amber tally lamp. */
@Composable
fun Wordmark(large: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (large) 14.dp else 9.dp)) {
        Box(Modifier.size(if (large) 16.dp else 10.dp).background(Tally, CircleShape))
        Text(
            "IPTV Player",
            style = if (large) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineSmall,
        )
    }
}
