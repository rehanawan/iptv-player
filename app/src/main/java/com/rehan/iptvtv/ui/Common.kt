package com.rehan.iptvtv.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.rehan.iptvtv.data.Category
import com.rehan.iptvtv.ui.theme.Body
import com.rehan.iptvtv.ui.theme.ErrorColor
import com.rehan.iptvtv.ui.theme.Hairline
import com.rehan.iptvtv.ui.theme.Ink
import com.rehan.iptvtv.ui.theme.Muted
import com.rehan.iptvtv.ui.theme.Panel
import com.rehan.iptvtv.ui.theme.PanelRaised
import com.rehan.iptvtv.ui.theme.Paper
import com.rehan.iptvtv.ui.theme.Tally
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material3.MaterialTheme as M3Theme
import androidx.compose.material3.Text as M3Text
import androidx.compose.material3.darkColorScheme as m3DarkColors

// ---------------------------------------------------------------------------
// The tally surface: every focusable thing in the app lights up the same way —
// raised panel, amber outline and a soft amber glow — so the remote's position
// is always obvious from the sofa.
// ---------------------------------------------------------------------------

@Composable
fun TallySurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(10.dp),
    selected: Boolean = false,
    focusedScale: Float = 1.03f,
    restingColor: Color = Color.Transparent,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) PanelRaised else restingColor,
            contentColor = if (selected) Paper else Paper.copy(alpha = 0.86f),
            focusedContainerColor = PanelRaised,
            focusedContentColor = Paper,
            pressedContainerColor = PanelRaised,
            pressedContentColor = Paper,
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(2.dp, Tally), shape = shape),
        ),
        glow = ClickableSurfaceDefaults.glow(
            focusedGlow = Glow(elevationColor = Tally.copy(alpha = 0.35f), elevation = 12.dp),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = focusedScale),
    ) { content() }
}

// ---------------------------------------------------------------------------
// States
// ---------------------------------------------------------------------------

@Composable
fun CenterMessage(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = Muted, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}

@Composable
fun LoadingState(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            CircularProgressIndicator(color = Tally, trackColor = Hairline, strokeWidth = 3.dp, modifier = Modifier.size(40.dp))
            Text(text, color = Muted, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun EmptyState(title: String, hint: String? = null, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.width(520.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            hint?.let { Text(it, color = Muted, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center) }
        }
    }
}

@Composable
fun ErrorMessage(text: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.width(560.dp),
        ) {
            Text("Couldn't load this list", style = MaterialTheme.typography.headlineSmall)
            Text(text, color = ErrorColor, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            OutlinedButton(onClick = onRetry) { Text("Try again") }
        }
    }
}

// ---------------------------------------------------------------------------
// Category rail
// ---------------------------------------------------------------------------

/** Left-hand category column. Moving focus onto a category selects it. */
@Composable
fun CategoryList(
    categories: List<Category>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    counts: Map<String, Int> = emptyMap(),
    width: Dp = 260.dp,
) {
    LazyColumn(
        modifier = modifier.width(width).fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp),
    ) {
        items(categories, key = { it.id }) { cat ->
            val selected = cat.id == selectedId
            TallySurface(
                onClick = { onSelect(cat.id) },
                selected = selected,
                focusedScale = 1.02f,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (it.isFocused) onSelect(cat.id) },
            ) {
                Row(
                    Modifier.padding(start = 0.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Selected marker: a short amber bar, like a channel strip's active lamp.
                    Box(
                        Modifier
                            .padding(end = 12.dp)
                            .width(3.dp)
                            .size(width = 3.dp, height = 18.dp)
                            .background(if (selected) Tally else Color.Transparent, RoundedCornerShape(2.dp)),
                    )
                    Text(
                        cat.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (selected) Paper else Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    counts[cat.id]?.let {
                        Text("$it", style = MaterialTheme.typography.labelMedium, color = Muted)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Posters
// ---------------------------------------------------------------------------

@Composable
fun PosterCard(
    title: String,
    image: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
) {
    var focused by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TallySurface(
            onClick = onClick,
            focusedScale = 1.06f,
            shape = RoundedCornerShape(10.dp),
            restingColor = Panel,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .onFocusChanged { focused = it.isFocused },
        ) {
            Box(Modifier.fillMaxSize()) {
                // Title as a fallback so a missing poster is still identifiable.
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Muted,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center).padding(14.dp),
                )
                AsyncImage(
                    model = image,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                badge?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelMedium,
                        color = Paper,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .background(Ink.copy(alpha = 0.78f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
        }
        Text(
            text = title,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            color = if (focused) Paper else Muted,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

// ---------------------------------------------------------------------------
// Remote-control hints: small keycaps instead of prose instructions.
// ---------------------------------------------------------------------------

@Composable
fun KeyHints(vararg hints: Pair<String, String>, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        hints.forEach { (key, action) -> KeyHint(key, action) }
    }
}

@Composable
private fun RowScope.KeyHint(key: String, action: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            key,
            style = MaterialTheme.typography.labelSmall,
            color = Paper,
            modifier = Modifier
                .border(1.dp, Hairline, RoundedCornerShape(5.dp))
                .background(Panel, RoundedCornerShape(5.dp))
                .padding(horizontal = 7.dp, vertical = 2.dp),
        )
        Text(action, style = MaterialTheme.typography.labelMedium, color = Muted)
    }
}

/** Compact status pill, e.g. LIVE or account status. */
@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .background(color.copy(alpha = 0.14f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(7.dp).background(color, CircleShape))
        Text(text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

/** Wall clock for the header; ticks on the minute. */
@Composable
fun Clock(modifier: Modifier = Modifier) {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(60_000 - value % 60_000)
        }
    }
    val time = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now)) }
    val date = remember(now) { SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date(now)) }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(date, style = MaterialTheme.typography.bodyMedium, color = Muted)
        Text(time, style = MaterialTheme.typography.headlineMedium)
    }
}

// ---------------------------------------------------------------------------
// Search
// ---------------------------------------------------------------------------

/**
 * Search box shown above a list/grid. Filters by name as you type.
 *
 * On a TV a bare text field is a focus trap: D-pad onto it and the keyboard pops up and
 * swallows Up/Down. So the box is a normal focusable surface whose inner text field can
 * only take focus after OK is pressed. Both stay composed the whole time, so focus is
 * never dropped (dropping it made the tab row grab focus and switch tabs).
 */
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf(false) }
    var fieldHadFocus by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val fieldFocus = remember { FocusRequester() }
    val surfaceFocus = remember { FocusRequester() }

    fun stopEditing(direction: FocusDirection?) {
        keyboard?.hide()
        editing = false
        fieldHadFocus = false
        runCatching { surfaceFocus.requestFocus() }
        if (direction != null) focus.moveFocus(direction)
    }

    val view = LocalView.current
    val imm = remember(view) { view.context.getSystemService(InputMethodManager::class.java) }

    // Some TV keyboards ignore a show request made before the text field's input session exists,
    // so wait for the focus change to land (two frames), then ask both Compose and the platform.
    fun showKeyboard() {
        keyboard?.show()
        imm?.showSoftInput(view, 0)
    }

    LaunchedEffect(editing) {
        if (editing) {
            fieldFocus.requestFocus()
            withFrameNanos { }
            withFrameNanos { }
            showKeyboard()
            delay(250)
            showKeyboard()
        }
    }

    TallySurface(
        onClick = { editing = true },
        restingColor = Panel,
        focusedScale = 1f,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.fillMaxWidth().focusRequester(surfaceFocus),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Search,
                contentDescription = null,
                tint = if (editing) Tally else Muted,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        if (editing) "Type to search" else placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Paper),
                    cursorBrush = SolidColor(Tally),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { stopEditing(FocusDirection.Down) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(fieldFocus)
                        .focusProperties { canFocus = editing }
                        .onPreviewKeyEvent { e ->
                            if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (e.key) {
                                // OK while editing with the keyboard closed: bring it back.
                                Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> { showKeyboard(); true }
                                Key.DirectionDown -> { stopEditing(FocusDirection.Down); true }
                                Key.DirectionUp -> { stopEditing(FocusDirection.Up); true }
                                Key.Back, Key.Escape -> { stopEditing(null); true }
                                else -> false
                            }
                        }
                        .onFocusChanged {
                            if (it.isFocused) {
                                fieldHadFocus = true
                            } else if (fieldHadFocus) {
                                // Focus left the field some other way: drop back to browse mode.
                                editing = false
                                fieldHadFocus = false
                            }
                        },
                )
            }
            if (editing) {
                Text("Back when done", style = MaterialTheme.typography.labelMedium, color = Muted)
            } else if (query.isNotEmpty()) {
                Text("OK to edit", style = MaterialTheme.typography.labelMedium, color = Muted)
            }
        }
    }
}

/** Case-insensitive name match; every word in [query] must appear. */
fun matchesQuery(name: String, query: String): Boolean {
    val words = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return words.all { name.contains(it, ignoreCase = true) }
}
