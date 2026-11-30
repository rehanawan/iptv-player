package com.rehan.iptvtv.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rehan.iptvtv.ui.AppViewModel
import com.rehan.iptvtv.ui.Session
import com.rehan.iptvtv.ui.home.Wordmark
import com.rehan.iptvtv.ui.theme.Body
import com.rehan.iptvtv.ui.theme.ErrorColor
import com.rehan.iptvtv.ui.theme.Muted
import com.rehan.iptvtv.ui.theme.OnTally
import com.rehan.iptvtv.ui.theme.Panel
import com.rehan.iptvtv.ui.theme.PanelRaised
import com.rehan.iptvtv.ui.theme.Paper
import com.rehan.iptvtv.ui.theme.Tally
import androidx.compose.material3.MaterialTheme as M3Theme
import androidx.compose.material3.Text as M3Text
import androidx.compose.material3.darkColorScheme as m3DarkColors

@Composable
fun LoginScreen(vm: AppViewModel, state: Session.LoggedOut) {
    val busy by vm.loginBusy.collectAsStateWithLifecycle()
    var server by rememberSaveable { mutableStateOf(state.prefill?.server ?: "http://") }
    var user by rememberSaveable { mutableStateOf(state.prefill?.username ?: "") }
    var pass by rememberSaveable { mutableStateOf(state.prefill?.password ?: "") }

    Row(Modifier.fillMaxSize()) {
        // ---- Brand side ----
        Column(
            Modifier.weight(1f).fillMaxHeight().padding(start = 72.dp, end = 40.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Wordmark(large = true)
            Spacer(Modifier.height(20.dp))
            Text(
                "Live TV, movies and series from your IPTV provider, on the big screen.",
                style = MaterialTheme.typography.headlineSmall,
                color = Muted,
                modifier = Modifier.width(440.dp),
            )
        }

        // ---- Form side ----
        Box(
            Modifier.weight(1f).fillMaxHeight().background(Panel.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center,
        ) {
            M3Theme(colorScheme = m3DarkColors(primary = Tally)) {
                Column(Modifier.width(460.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Log in", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "Use the Xtream Codes details your provider sent you.",
                        color = Muted,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(4.dp))
                    LoginField("Server URL", "http://example.com:8080", server, { server = it }, KeyboardType.Uri)
                    LoginField("Username", null, user, { user = it }, KeyboardType.Text)
                    LoginField("Password", null, pass, { pass = it }, KeyboardType.Password, isPassword = true, imeAction = ImeAction.Done)
                    state.error?.let {
                        Text(it, color = ErrorColor, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { vm.login(server, user, pass) },
                        enabled = !busy && server.length > 8 && user.isNotBlank() && pass.isNotBlank(),
                        colors = ButtonDefaults.colors(
                            containerColor = PanelRaised,
                            contentColor = Paper,
                            focusedContainerColor = Tally,
                            focusedContentColor = OnTally,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (busy) "Logging in…" else "Log in",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginField(
    label: String,
    placeholder: String?,
    value: String,
    onChange: (String) -> Unit,
    keyboardType: KeyboardType,
    isPassword: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { M3Text(label, fontFamily = Body) },
        placeholder = placeholder?.let { { M3Text(it, fontFamily = Body, color = Muted) } },
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = Paper),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = PanelRaised,
            unfocusedContainerColor = Panel,
            focusedBorderColor = Tally,
            unfocusedBorderColor = Color.Transparent,
            focusedLabelColor = Tally,
            unfocusedLabelColor = Muted,
            cursorColor = Tally,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}
