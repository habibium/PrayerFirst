package com.habibium.prayerfirst.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object Welcome : NavKey

@Serializable
data object OnboardingMethod : NavKey

@Serializable
data object OnboardingNotifications : NavKey

@Serializable
data object OnboardingExactAlarms : NavKey

@Serializable
data class CitySearch(val fromOnboarding: Boolean) : NavKey

@Serializable
data object Home : NavKey

@Serializable
data object Settings : NavKey

@Serializable
data object CalculationMethodPicker : NavKey

@Serializable
data object PrayerAdjustments : NavKey

@Serializable
data object About : NavKey

enum class TopLevelTab { Today, Calendar, Qibla }
