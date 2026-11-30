package com.rehan.iptvtv

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rehan.iptvtv.ui.AppViewModel
import com.rehan.iptvtv.ui.ExitDialog
import com.rehan.iptvtv.ui.LoadingState
import com.rehan.iptvtv.ui.Screen
import com.rehan.iptvtv.ui.Session
import com.rehan.iptvtv.ui.home.HomeScreen
import com.rehan.iptvtv.ui.login.LoginScreen
import com.rehan.iptvtv.ui.series.SeriesDetailScreen
import com.rehan.iptvtv.ui.theme.IptvTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            IptvTheme { App() }
        }
    }
}

@Composable
private fun App(vm: AppViewModel = viewModel()) {
    val session by vm.session.collectAsStateWithLifecycle()
    when (val s = session) {
        Session.Loading -> LoadingState("Connecting…")
        is Session.LoggedOut -> LoginScreen(vm, s)
        is Session.LoggedIn -> {
            val stack by vm.stack.collectAsStateWithLifecycle()
            val activity = LocalContext.current as? Activity
            var confirmExit by remember { mutableStateOf(false) }
            // Inner screens go back; on the home screen, Back asks before leaving the app.
            BackHandler { if (stack.size > 1) vm.pop() else confirmExit = true }
            if (confirmExit) {
                ExitDialog(onStay = { confirmExit = false }, onExit = { activity?.finish() })
            }
            when (val top = stack.last()) {
                Screen.Home -> HomeScreen(vm, s)
                is Screen.SeriesDetail -> SeriesDetailScreen(vm, top.series)
            }
        }
    }
}
