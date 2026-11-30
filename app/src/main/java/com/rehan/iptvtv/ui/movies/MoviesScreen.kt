package com.rehan.iptvtv.ui.movies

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
import androidx.compose.ui.platform.LocalContext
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
fun MoviesScreen(vm: AppViewModel) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { vm.loadVodCategories() }
    val cats by vm.vodCategories.collectAsStateWithLifecycle()
    val movies by vm.movies.collectAsStateWithLifecycle()
    val categories = cats.data

    when {
        cats.loading -> LoadingState("Loading movies…")
        cats.error != null -> ErrorMessage(cats.error!!, onRetry = { vm.loadVodCategories(force = true) })
        categories == null -> LoadingState("Loading movies…")
        categories.isEmpty() -> EmptyState("No movies yet", "Your provider hasn't added any movies to this account.")
        else -> {
            val allCategories = remember(categories) { listOf(Category(ALL_CATEGORY, "All movies")) + categories }
            var selected by rememberSaveable { mutableStateOf(categories.first().id) }
            var query by rememberSaveable { mutableStateOf("") }
            // Small delay so scrolling quickly through categories doesn't fire a request for each one.
            LaunchedEffect(selected) {
                delay(350)
                vm.loadMovies(selected)
            }
            Row(Modifier.fillMaxSize()) {
                CategoryList(allCategories, selected, onSelect = { selected = it }, width = 220.dp)
                Spacer(Modifier.width(20.dp))
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    SearchField(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "Search ${allCategories.firstOrNull { it.id == selected }?.name ?: "movies"}",
                        modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
                    )
                    val all = movies.data
                    val list = remember(all, query) {
                        if (all == null || query.isBlank()) all else all.filter { matchesQuery(it.name, query) }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when {
                            movies.loading -> LoadingState("Loading movies…")
                            movies.error != null -> ErrorMessage(movies.error!!, onRetry = { vm.loadMovies(selected) })
                            list == null -> LoadingState("Loading movies…")
                            list.isEmpty() && query.isNotBlank() -> EmptyState("No movies match \"${query.trim()}\"", "Try a shorter title, or search in All movies.")
                            list.isEmpty() -> EmptyState("This category is empty", "Pick another category on the left.")
                            else -> LazyVerticalGrid(
                                columns = GridCells.Adaptive(160.dp),
                                horizontalArrangement = Arrangement.spacedBy(22.dp),
                                verticalArrangement = Arrangement.spacedBy(26.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp),
                            ) {
                                items(list) { m ->
                                    PosterCard(m.name, m.poster, onClick = { vm.playMovie(context, m) }, badge = m.rating?.toDoubleOrNull()?.takeIf { it > 0 }?.let { "★ %.1f".format(it) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
