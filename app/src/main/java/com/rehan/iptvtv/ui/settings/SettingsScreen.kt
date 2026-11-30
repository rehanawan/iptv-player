package com.rehan.iptvtv.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rehan.iptvtv.ui.AppViewModel
import com.rehan.iptvtv.ui.Pill
import com.rehan.iptvtv.ui.Session
import com.rehan.iptvtv.ui.TallySurface
import com.rehan.iptvtv.ui.theme.ErrorColor
import com.rehan.iptvtv.ui.theme.Hairline
import com.rehan.iptvtv.ui.theme.Muted
import com.rehan.iptvtv.ui.theme.Panel
import com.rehan.iptvtv.ui.theme.Paper
import com.rehan.iptvtv.ui.theme.Tally
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private val Healthy = Color(0xFF5BD69B)

@Composable
fun SettingsScreen(vm: AppViewModel, session: Session.LoggedIn) {
    val format by vm.liveFormat.collectAsStateWithLifecycle()
    val acc = session.account

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        // ---- Account ----
        Section("Account", Modifier.width(460.dp).fillMaxHeight()) {
            val active = acc.status.equals("Active", ignoreCase = true)
            Pill(acc.status, if (active) Healthy else Tally)
            Spacer(Modifier.height(6.dp))
            InfoRow("Username", session.credentials.username)
            InfoRow("Server", session.credentials.server)
            InfoRow("Expires", expiryText(acc.expiresAt))
            InfoRow("Connections", "${acc.activeConnections} in use of ${acc.maxConnections}")
        }

        // ---- Playback + actions ----
        Column(
            Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Section("Live stream format") {
                Text(
                    "If live channels stutter or won't start, try the other format.",
                    color = Muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    FormatOption("MPEG-TS", "Lowest delay, works with most providers", format == "ts", Modifier.weight(1f)) {
                        vm.setLiveFormat("ts")
                    }
                    FormatOption("HLS", "Steadier on weak or busy connections", format == "m3u8", Modifier.weight(1f)) {
                        vm.setLiveFormat("m3u8")
                    }
                }
            }
            Section("Library") {
                ActionRow("Reload everything", "Fetch channels, movies and series again from your provider.") { vm.reloadAll() }
                ActionRow("Log out", "Your server and username stay filled in for next time.", danger = true) { vm.logout() }
            }
        }
    }
}

@Composable
private fun Section(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .background(Panel.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        content()
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Muted)
        Text(value, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(1.dp).background(Hairline))
    }
}

@Composable
private fun FormatOption(title: String, detail: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    TallySurface(onClick = onClick, selected = selected, restingColor = Panel, shape = RoundedCornerShape(12.dp), modifier = modifier) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            // Radio lamp
            Box(
                Modifier
                    .padding(top = 3.dp)
                    .size(16.dp)
                    .background(if (selected) Tally else Hairline, CircleShape),
            )
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
    }
}

@Composable
private fun ActionRow(title: String, detail: String, danger: Boolean = false, onClick: () -> Unit) {
    TallySurface(onClick = onClick, restingColor = Panel, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (danger) ErrorColor else Paper)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
    }
}

private fun expiryText(expiresAt: Long?): String {
    if (expiresAt == null) return "Never"
    val ms = expiresAt * 1000
    val date = SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(Date(ms))
    val days = TimeUnit.MILLISECONDS.toDays(ms - System.currentTimeMillis())
    return when {
        days < 0 -> "$date (expired)"
        days == 0L -> "$date (today)"
        days == 1L -> "$date (tomorrow)"
        else -> "$date (in $days days)"
    }
}
