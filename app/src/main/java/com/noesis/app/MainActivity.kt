package com.noesis.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.noesis.app.core.designsystem.NoesisFontMode
import com.noesis.app.core.designsystem.NoesisTheme
import com.noesis.app.core.designsystem.NoesisThemeMode
import com.noesis.app.core.designsystem.paletteForTheme
import com.noesis.app.core.navigation.NoesisAppRoot
import com.noesis.app.data.local.UserSettings

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as NoesisApplication

        setContent {
            val settings by app.preferences.settingsFlow.collectAsState(initial = UserSettings())
            val themeMode = NoesisThemeMode.fromId(settings.themeMode)
            val fontMode = NoesisFontMode.fromId(settings.fontMode)
            val systemDark = isSystemInDarkTheme()
            val isLight = !paletteForTheme(themeMode, systemDark).isDark

            LaunchedEffect(isLight) {
                if (isLight) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                }
            }

            NoesisTheme(
                themeMode = themeMode,
                fontMode = fontMode,
                language = settings.language,
                reducedMotion = settings.reducedMotion,
                hapticsEnabled = settings.hapticsEnabled
            ) {
                NoesisAppRoot(repository = app.repository)
            }
        }
    }
}
