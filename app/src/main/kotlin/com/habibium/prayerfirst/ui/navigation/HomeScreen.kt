package com.habibium.prayerfirst.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.Icon
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.ui.calendar.CalendarScreen
import com.habibium.prayerfirst.ui.qibla.QiblaScreen
import com.habibium.prayerfirst.ui.today.TodayScreen

@get:StringRes
private val TopLevelTab.labelRes: Int
  get() = when (this) {
    TopLevelTab.Today -> R.string.nav_today
    TopLevelTab.Calendar -> R.string.nav_calendar
    TopLevelTab.Qibla -> R.string.nav_qibla
  }

@DrawableRes
private fun TopLevelTab.iconRes(selected: Boolean): Int = when (this) {
  TopLevelTab.Today -> if (selected) R.drawable.ic_mosque_filled else R.drawable.ic_mosque
  TopLevelTab.Calendar -> if (selected) R.drawable.ic_calendar_month_filled else R.drawable.ic_calendar_month
  TopLevelTab.Qibla -> if (selected) R.drawable.ic_explore_filled else R.drawable.ic_explore
}

/** Top-level destinations; a bar on phones, a rail on larger windows. */
@Composable
fun HomeScreen(onOpenSettings: () -> Unit, onSearchCity: () -> Unit) {
  var tab by rememberSaveable { mutableStateOf(TopLevelTab.Today) }
  val stateHolder = rememberSaveableStateHolder()
  BackHandler(enabled = tab != TopLevelTab.Today) { tab = TopLevelTab.Today }

  val layoutType = NavigationSuiteScaffoldDefaults.navigationSuiteType(currentWindowAdaptiveInfo())
  NavigationSuiteScaffold(
    navigationSuiteType = layoutType,
    navigationItems = {
      TopLevelTab.entries.forEach { item ->
        val selected = item == tab
        NavigationSuiteItem(
          selected = selected,
          onClick = { tab = item },
          icon = { Icon(painterResource(item.iconRes(selected)), contentDescription = null) },
          label = { Text(stringResource(item.labelRes)) },
        )
      }
    },
  ) {
    val enterSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val exitSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedContent(
      targetState = tab,
      // The bottom bar already pads for the system navigation bar; screens shouldn't pad again.
      modifier = if (layoutType == NavigationSuiteType.NavigationBar) {
        Modifier.consumeWindowInsets(WindowInsets.navigationBars)
      } else {
        Modifier
      },
      transitionSpec = { (fadeIn(enterSpec) + scaleIn(enterSpec, initialScale = 0.96f)).togetherWith(fadeOut(exitSpec)) },
      label = "topLevelTab",
    ) { target ->
      stateHolder.SaveableStateProvider(target.name) {
        when (target) {
          TopLevelTab.Today -> TodayScreen(onOpenSettings = onOpenSettings, onSearchCity = onSearchCity)
          TopLevelTab.Calendar -> CalendarScreen()
          TopLevelTab.Qibla -> QiblaScreen(onSearchCity = onSearchCity)
        }
      }
    }
  }
}
