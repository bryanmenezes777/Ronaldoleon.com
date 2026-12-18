package com.bryan.ia

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Settings.init(this)
        App.voice = Voice(this)
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}
            .launch(arrayOf(Manifest.permission.RECORD_AUDIO))
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { Root() } }
    }

    override fun onDestroy() {
        App.voice.shutdown()
        super.onDestroy()
    }
}

private val tabs = listOf("💬", "🎙️", "🎨", "📷", "🌐", "🛰️", "📱", "⚙️")

@Composable
fun Root() {
    var tab by remember { mutableIntStateOf(0) }
    LiquidBackground {
        Column(Modifier.fillMaxSize().imePadding()) {
            Box(Modifier.weight(1f)) {
                AnimatedContent(tab, transitionSpec = {
                    (fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.93f)) togetherWith
                        (fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 1.04f))
                }, label = "tabs") { t ->
                    when (t) {
                        0 -> ChatScreen()
                        1 -> CallScreen()
                        2 -> ImageScreen()
                        3 -> CameraScreen()
                        4 -> WebScreen()
                        5 -> IpScreen()
                        6 -> PhoneScreen()
                        else -> SettingsScreen()
                    }
                }
            }
            Box(Modifier.navigationBarsPadding()) { LiquidBar(tabs, tab) { tab = it } }
        }
    }
}
