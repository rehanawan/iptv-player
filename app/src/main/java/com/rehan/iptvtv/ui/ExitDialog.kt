package com.rehan.iptvtv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rehan.iptvtv.ui.theme.ErrorColor
import com.rehan.iptvtv.ui.theme.Hairline
import com.rehan.iptvtv.ui.theme.Muted
import com.rehan.iptvtv.ui.theme.Panel
import com.rehan.iptvtv.ui.theme.PanelRaised

/**
 * Asked when Back is pressed on the home screen. "Stay" has focus first, so an accidental
 * OK keeps the user in the app; Back again dismisses the dialog.
 */
@Composable
fun ExitDialog(onStay: () -> Unit, onExit: () -> Unit) {
    val stayFocus = remember { FocusRequester() }
    Dialog(onDismissRequest = onStay) {
        Column(
            Modifier
                .width(440.dp)
                .background(Panel, RoundedCornerShape(16.dp))
                .border(1.dp, Hairline, RoundedCornerShape(16.dp))
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Exit IPTV Player?", style = MaterialTheme.typography.headlineSmall)
            Text(
                "You'll be signed in when you come back.",
                style = MaterialTheme.typography.bodyLarge,
                color = Muted,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DialogButton("Stay", onStay, Modifier.focusRequester(stayFocus))
                DialogButton("Exit", onExit, danger = true)
            }
        }
    }
    LaunchedEffect(Unit) { runCatching { stayFocus.requestFocus() } }
}

@Composable
private fun DialogButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, danger: Boolean = false) {
    TallySurface(onClick = onClick, restingColor = PanelRaised, shape = RoundedCornerShape(10.dp), modifier = modifier) {
        Box(Modifier.width(120.dp).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.titleMedium,
                color = if (danger) ErrorColor else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
