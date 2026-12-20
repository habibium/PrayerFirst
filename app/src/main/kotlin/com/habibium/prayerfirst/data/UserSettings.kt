package com.habibium.prayerfirst.data

import com.habibium.prayerfirst.core.AsrMethod
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.core.CalculationParams
import com.habibium.prayerfirst.core.Coordinates
import com.habibium.prayerfirst.core.HighLatitudeRule
import com.habibium.prayerfirst.core.MidnightMode
import com.habibium.prayerfirst.core.Prayer
import java.time.ZoneId

enum class LocationSource { Device, Manual }

data class SavedLocation(
  val name: String,
  val latitude: Double,
  val longitude: Double,
  val zoneId: String,
  val source: LocationSource,
  /** The place alone, for tight titles; [name] adds region and country. */
  val shortName: String = name,
) {
  val coordinates: Coordinates get() = Coordinates(latitude, longitude)
  val zone: ZoneId get() = ZoneId.of(zoneId)
}

enum class ThemeMode { System, Light, Dark }

/** [Both] calculates with [AsrMethod.Standard] and shows the Hanafi time beside it. */
enum class AsrSetting(val method: AsrMethod) {
  Standard(AsrMethod.Standard),
  Hanafi(AsrMethod.Hanafi),
  Both(AsrMethod.Standard),
}

data class UserSettings(
  val location: SavedLocation? = null,
  val calculationMethod: CalculationMethod = CalculationMethod.MWL,
  val asrMethod: AsrSetting = AsrSetting.Standard,
  val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.NightMiddle,
  val adjustmentMinutes: Map<Prayer, Int> = emptyMap(),
  val hijriAdjustmentDays: Int = 0,
  val notificationsEnabled: Map<Prayer, Boolean> = DefaultNotifications,
  /** Minutes before each enabled prayer to post a reminder; 0 disables it. */
  val preReminderMinutes: Int = 0,
  val themeMode: ThemeMode = ThemeMode.System,
  val useDynamicColor: Boolean = true,
  val onboardingComplete: Boolean = false,
) {
  val calculationParams: CalculationParams
    get() = calculationMethod.params.copy(
      asr = asrMethod.method,
      // Midnight marks the end of Isha's time: half the night from sunset to Fajr.
      midnight = MidnightMode.SunsetToFajr,
      highLatitudeRule = highLatitudeRule,
      tuneMinutes = adjustmentMinutes.mapValues { it.value.toDouble() },
    )

  fun isNotificationEnabled(prayer: Prayer): Boolean = notificationsEnabled[prayer] ?: false

  companion object {
    val HijriAdjustmentRange = -2..2
    val DefaultNotifications: Map<Prayer, Boolean> = Prayer.entries.associateWith { it.isObligatory }
  }
}
