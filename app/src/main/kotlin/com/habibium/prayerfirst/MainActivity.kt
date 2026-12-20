package com.habibium.prayerfirst

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habibium.prayerfirst.data.ThemeMode
import com.habibium.prayerfirst.ui.PrayerFirstApp
import com.habibium.prayerfirst.ui.theme.PrayerFirstTheme

class MainActivity : ComponentActivity() {
  private var settingsLoaded = false

  override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen().setKeepOnScreenCondition { !settingsLoaded }
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val settingsFlow = appContainer.settingsRepository.settings
    setContent {
      val settings by settingsFlow.collectAsStateWithLifecycle(initialValue = null)
      val current = settings ?: return@setContent
      settingsLoaded = true

      val darkTheme = when (current.themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
      }
      DisposableEffect(darkTheme) {
        enableEdgeToEdge(
          statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
          navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
        )
        onDispose {}
      }

      PrayerFirstTheme(darkTheme = darkTheme, dynamicColor = current.useDynamicColor) {
        PrayerFirstApp(onboardingComplete = current.onboardingComplete)
      }
    }
  }
}
