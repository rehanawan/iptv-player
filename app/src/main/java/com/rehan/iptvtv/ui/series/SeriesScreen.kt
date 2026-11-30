package com.rehan.iptvtv.ui.series

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rehan.iptvtv.data.Category
import com.rehan.iptvtv.ui.ALL_CATEGORY
import com.rehan.iptvtv.ui.AppViewModel
import com.rehan.iptvtv.ui.CategoryList
import com.rehan.iptvtv.ui.EmptyState
import com.rehan.iptvtv.ui.LoadingState
import com.rehan.iptvtv.ui.ErrorMessage
import com.rehan.iptvtv.ui.PosterCard
import com.rehan.iptvtv.ui.SearchField
import com.rehan.iptvtv.ui.matchesQuery
import kotlinx.coroutines.delay

@Composable
fun SeriesScreen(vm: AppViewModel) {
    LaunchedEffect(Unit) { vm.loadSeriesCategories() }
    val cats by vm.seriesCategories.collectAsStateWithLifecycle()
    val series by vm.series.collectAsStateWithLifecycle()
    val categories = cats.data

    when {
        cats.loading -> LoadingState("Loading series…")
        cats.error != null -> ErrorMessage(cats.error!!, onRetry = { vm.loadSeriesCategories(force = true) })
        categories == null -> LoadingState("Loading series…")
        categories.isEmpty() -> EmptyState("No series yet", "Your provider hasn't added any series to this account.")
        else -> {
            val allCategories = remember(categories) { listOf(Category(ALL_CATEGORY, "All series")) + categories }
            var selected by rememberSaveable { mutableStateOf(categories.first().id) }
            var query by rememberSaveable { mutableStateOf("") }
            LaunchedEffect(selected) {
                delay(350)
                vm.loadSeries(selected)
            }
            Row(Modifier.fillMaxSize()) {
                CategoryList(allCategories, selected, onSelect = { selected = it }, width = 220.dp)
                Spacer(Modifier.width(20.dp))
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    SearchField(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "Search ${allCategories.firstOrNull { it.id == selected }?.name ?: "series"}",
                        modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
                    )
                    val all = series.data
                    val list = remember(all, query) {
                        if (all == null || query.isBlank()) all else all.filter { matchesQuery(it.name, query) }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when {
                            series.loading -> LoadingState("Loading series…")
                            series.error != null -> ErrorMessage(series.error!!, onRetry = { vm.loadSeries(selected) })
                            list == null -> LoadingState("Loading series…")
                            list.isEmpty() && query.isNotBlank() -> EmptyState("No series match \"${query.trim()}\"", "Try a shorter title, or search in All series.")
                            list.isEmpty() -> EmptyState("This category is empty", "Pick another category on the left.")
                            else -> LazyVerticalGrid(
                                columns = GridCells.Adaptive(160.dp),
                                horizontalArrangement = Arrangement.spacedBy(22.dp),
                                verticalArrangement = Arrangement.spacedBy(26.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp),
                            ) {
                                items(list) { s ->
                                    PosterCard(s.name, s.cover, onClick = { vm.openSeries(s) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
