package com.habibium.prayerfirst.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.habibium.prayerfirst.ui.common.ProvideFormatters
import com.habibium.prayerfirst.ui.location.CitySearchScreen
import com.habibium.prayerfirst.ui.navigation.About
import com.habibium.prayerfirst.ui.navigation.CalculationMethodPicker
import com.habibium.prayerfirst.ui.navigation.CitySearch
import com.habibium.prayerfirst.ui.navigation.Home
import com.habibium.prayerfirst.ui.navigation.HomeScreen
import com.habibium.prayerfirst.ui.navigation.OnboardingExactAlarms
import com.habibium.prayerfirst.ui.navigation.OnboardingMethod
import com.habibium.prayerfirst.ui.navigation.OnboardingNotifications
import com.habibium.prayerfirst.ui.navigation.PrayerAdjustments
import com.habibium.prayerfirst.ui.navigation.Settings
import com.habibium.prayerfirst.ui.navigation.Welcome
import com.habibium.prayerfirst.ui.onboarding.ExactAlarmStepScreen
import com.habibium.prayerfirst.ui.onboarding.MethodStepScreen
import com.habibium.prayerfirst.ui.onboarding.NotificationStepScreen
import com.habibium.prayerfirst.ui.onboarding.WelcomeScreen
import com.habibium.prayerfirst.ui.settings.AboutScreen
import com.habibium.prayerfirst.ui.settings.AdjustmentsScreen
import com.habibium.prayerfirst.ui.settings.MethodPickerScreen
import com.habibium.prayerfirst.ui.settings.SettingsScreen

/** Single back stack for the whole app; [onboardingComplete] only picks the start destination. */
@Composable
fun PrayerFirstApp(onboardingComplete: Boolean) {
  ProvideFormatters {
    val backStack = rememberNavBackStack(if (onboardingComplete) Home else Welcome)
    val pop: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
    fun push(key: NavKey) = backStack.add(key)
    fun finishOnboarding() {
      backStack.clear()
      backStack.add(Home)
    }
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
      NavDisplay(
        backStack = backStack,
        onBack = pop,
        entryDecorators = listOf(
          rememberSaveableStateHolderNavEntryDecorator(),
          rememberViewModelStoreNavEntryDecorator(),
        ),
        transitionSpec = { sharedAxis(forward = true, direction) },
        popTransitionSpec = { sharedAxis(forward = false, direction) },
        predictivePopTransitionSpec = {
          fadeIn(tween(PredictiveDurationMs)).togetherWith(scaleOut(targetScale = 0.9f) + fadeOut(tween(PredictiveDurationMs)))
        },
        entryProvider = entryProvider {
          entry<Welcome> {
            WelcomeScreen(
              onChooseCity = { push(CitySearch(fromOnboarding = true)) },
              onLocationSet = { push(OnboardingMethod) },
            )
          }
          entry<OnboardingMethod> { MethodStepScreen(onContinue = { push(OnboardingNotifications) }) }
          entry<OnboardingNotifications> {
            NotificationStepScreen(
              onNeedsExactAlarms = { push(OnboardingExactAlarms) },
              onDone = ::finishOnboarding,
            )
          }
          entry<OnboardingExactAlarms> { ExactAlarmStepScreen(onDone = ::finishOnboarding) }
          entry<CitySearch> { key ->
            CitySearchScreen(
              fromOnboarding = key.fromOnboarding,
              onBack = pop,
              onChosen = {
                pop()
                if (key.fromOnboarding) push(OnboardingMethod)
              },
            )
          }
          entry<Home> {
            HomeScreen(
              onOpenSettings = { push(Settings) },
              onSearchCity = { push(CitySearch(fromOnboarding = false)) },
            )
          }
          entry<Settings> {
            SettingsScreen(
              onBack = pop,
              onSearchCity = { push(CitySearch(fromOnboarding = false)) },
              onOpenMethod = { push(CalculationMethodPicker) },
              onOpenAdjustments = { push(PrayerAdjustments) },
              onOpenAbout = { push(About) },
            )
          }
          entry<CalculationMethodPicker> { MethodPickerScreen(onBack = pop) }
          entry<PrayerAdjustments> { AdjustmentsScreen(onBack = pop) }
          entry<About> { AboutScreen(onBack = pop) }
        },
      )
    }
  }
}

private const val SharedAxisDurationMs = 350
private const val PredictiveDurationMs = 200

/** Material shared-axis X: a short slide plus a cross-fade, mirrored for RTL. */
private fun sharedAxis(forward: Boolean, direction: Int): ContentTransform {
  val sign = if (forward) direction else -direction
  val spec = tween<IntOffset>(SharedAxisDurationMs)
  return (slideInHorizontally(spec) { sign * it / 5 } + fadeIn(tween(SharedAxisDurationMs, delayMillis = 50)))
    .togetherWith(slideOutHorizontally(spec) { -sign * it / 5 } + fadeOut(tween(SharedAxisDurationMs / 2)))
}
