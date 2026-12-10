package com.videomimic.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.videomimic.app.ui.GenerateScreen
import com.videomimic.app.ui.MainViewModel
import com.videomimic.app.ui.SettingsScreen
import com.videomimic.app.ui.theme.VideoMimicTheme

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleShare(intent)
        setContent {
            VideoMimicTheme {
                val nav = rememberNavController()
                NavHost(nav, startDestination = "generate") {
                    composable("generate") { GenerateScreen(vm) { nav.navigate("settings") } }
                    composable("settings") { SettingsScreen(vm) { nav.popBackStack() } }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShare(intent)
    }

    private fun handleShare(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.let(vm::onShared)
        }
    }
}
