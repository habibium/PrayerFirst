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

/** Minutes are lead times before the period starts or ends; 0 turns that alert off. */
data class PeriodAlerts(val atStart: Boolean = false, val beforeStart: Int = 0, val beforeEnd: Int = 0) {
  val isAnyOn: Boolean get() = atStart || beforeStart > 0 || beforeEnd > 0
}

data class UserSettings(
  val location: SavedLocation? = null,
  val calculationMethod: CalculationMethod = CalculationMethod.MWL,
  /** Per-prayer methods for the prayers in [MethodDependentPrayers]; the rest follow [calculationMethod]. */
  val methodOverrides: Map<Prayer, CalculationMethod> = emptyMap(),
  val asrMethod: AsrMethod = AsrMethod.Standard,
  val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.NightMiddle,
  val adjustmentMinutes: Map<Prayer, Int> = emptyMap(),
  val hijriAdjustmentDays: Int = 0,
  val alerts: Map<DayPeriod, PeriodAlerts> = DefaultAlerts,
  val themeMode: ThemeMode = ThemeMode.System,
  val useDynamicColor: Boolean = true,
  val onboardingComplete: Boolean = false,
) {
  val calculationParams: CalculationParams
    get() = calculationMethod.params.copy(
      fajr = methodFor(Prayer.Fajr).params.fajr,
      isha = methodFor(Prayer.Isha).params.isha,
      asr = asrMethod,
      // Midnight marks the end of Isha's time: half the night from sunset to Fajr.
      midnight = MidnightMode.SunsetToFajr,
      highLatitudeRule = highLatitudeRule,
      tuneMinutes = adjustmentMinutes.mapValues { it.value.toDouble() },
    )

  fun alertsFor(period: DayPeriod): PeriodAlerts = alerts[period] ?: PeriodAlerts()

  fun methodFor(prayer: Prayer): CalculationMethod = methodOverrides[prayer] ?: calculationMethod

  companion object {
    val HijriAdjustmentRange = -2..2

    /** Methods differ only in their Fajr angle and Isha rule; every other time is the same under all of them. */
    val MethodDependentPrayers = listOf(Prayer.Fajr, Prayer.Isha)
    val DefaultAlerts: Map<DayPeriod, PeriodAlerts> = DayPeriod.entries.associateWith { PeriodAlerts(atStart = it.isObligatory) }
    val LeadMinuteOptions = listOf(0, 5, 10, 15, 30)
  }
}

/** [settings]' overrides with [prayer] set to [method]; null, or the default method itself, clears it. */
fun methodOverridesWith(settings: UserSettings, prayer: Prayer, method: CalculationMethod?): Map<Prayer, CalculationMethod> =
  if (method == null || method == settings.calculationMethod) settings.methodOverrides - prayer else settings.methodOverrides + (prayer to method)
