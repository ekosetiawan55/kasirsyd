package com.poskelontong.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.poskelontong.app.ui.nav.AppNavGraph
import com.poskelontong.app.ui.theme.PosKelontongTheme
import com.poskelontong.app.ui.theme.ThemeController
import com.poskelontong.app.ui.theme.ThemeMode
import com.poskelontong.app.ui.theme.ThemeStyle

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeController.init(applicationContext)
        setContent {
            val themeSettings by ThemeController.settings.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeSettings.mode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> systemDark
            }

            PosKelontongTheme(darkTheme = darkTheme, style = themeSettings.style) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = if (themeSettings.style == ThemeStyle.GRADIENT_GLASS) {
                        Color.Transparent
                    } else {
                        MaterialTheme.colorScheme.background
                    }
                ) {
                    AppNavGraph()
                }
            }
        }
    }
}
