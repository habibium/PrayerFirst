package com.habibium.prayerfirst.core

/**
 * Twilight setting for Maghrib or Isha. [Minutes] is measured from sunset for Maghrib
 * and from Maghrib for Isha, matching praytime.js.
 */
sealed interface TwilightParam {
  data class Angle(val degrees: Double) : TwilightParam

  data class Minutes(val minutes: Double) : TwilightParam
}

enum class AsrMethod(val shadowFactor: Double) {
  Standard(1.0),
  Hanafi(2.0),
}

enum class MidnightMode {
  /** Solar midnight, twelve hours after solar noon (praytime.js v3.2). */
  Standard,

  /** Midpoint of sunset and the next Fajr: Islamic midnight, when Isha's preferred time ends. */
  SunsetToFajr,
}

enum class HighLatitudeRule {
  None,
  NightMiddle,
  OneSeventh,
  AngleBased,
}

enum class Rounding {
  Nearest,
  Up,
  Down,
  None,
}

/** Defaults mirror praytime.js v3.2 `methods.defaults` and `settings`. */
data class CalculationParams(
  val fajr: Double,
  val isha: TwilightParam = TwilightParam.Angle(14.0),
  val maghrib: TwilightParam = TwilightParam.Minutes(1.0),
  val midnight: MidnightMode = MidnightMode.Standard,
  val asr: AsrMethod = AsrMethod.Standard,
  val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.NightMiddle,
  val dhuhrOffsetMinutes: Double = 0.0,
  val tuneMinutes: Map<Prayer, Double> = emptyMap(),
  val rounding: Rounding = Rounding.Nearest,
)
