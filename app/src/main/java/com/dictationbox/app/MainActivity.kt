package com.dictationbox.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.dictationbox.app.ui.SplashScreen
import com.dictationbox.app.ui.MainScreen
import com.dictationbox.app.ui.PermissionScreen
import com.dictationbox.app.ui.theme.DictationBoxTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Splash is shown once per launch (and survives rotation).
            var showSplash by rememberSaveable { mutableStateOf(true) }
            DictationBoxTheme(splashing = showSplash) {
                if (showSplash) SplashScreen(onDone = { showSplash = false }) else MainScreen()
            }
        }
    }
}
