package com.habibium.prayerfirst.core

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.EnumMap

/** Port of the praytimes.org v3.2 algorithm (see reference/praytime.js). */
object PrayTimes {
  private const val MillisPerDay = 86_400_000L

  fun compute(
    date: LocalDate,
    coordinates: Coordinates,
    zone: ZoneId,
    params: CalculationParams,
  ): PrayerTimes {
    val lng = coordinates.longitude
    val solarDate = solarDate(date, lng, zone)
    val hours = SolarCalculator(coordinates.latitude, lng, solarDate.toEpochDay().toDouble())
      .times(params)

    val utcMillis = solarDate.toEpochDay() * MillisPerDay
    val times = EnumMap<Prayer, Instant>(Prayer::class.java)
    for (prayer in Prayer.entries) {
      val time = hours[prayer.ordinal] - lng / 15
      if (time.isNaN()) continue
      val timestamp = utcMillis + StrictMath.floor(time * 36e5).toLong()
      times[prayer] = Instant.ofEpochMilli(round(timestamp, params.rounding))
    }
    return PrayerTimes(date, zone, times)
  }

  // praytime.js computes the solar day of the UTC calendar date; for zones across the date line
  // (e.g. Pacific/Apia) that solar day falls on the neighbouring local date, so shift it back.
  private fun solarDate(date: LocalDate, lng: Double, zone: ZoneId): LocalDate {
    val offsetHours = zone.rules.getOffset(date.atTime(LocalTime.NOON)).totalSeconds / 3600.0
    val delta = offsetHours - lng / 15
    return when {
      delta > 12 -> date.minusDays(1)
      delta < -12 -> date.plusDays(1)
      else -> date
    }
  }

  private fun round(timestamp: Long, rounding: Rounding): Long {
    val minutes = timestamp / 6e4
    val rounded = when (rounding) {
      Rounding.Nearest -> Math.round(minutes).toDouble()
      Rounding.Up -> StrictMath.ceil(minutes)
      Rounding.Down -> StrictMath.floor(minutes)
      Rounding.None -> return timestamp
    }
    return (rounded * 6e4).toLong()
  }
}

/**
 * Times in hours of the solar day, indexed by [Prayer.ordinal]. Arithmetic order and StrictMath
 * (fdlibm, as in V8) are kept identical to praytime.js so results match it bit for bit.
 */
private class SolarCalculator(
  private val lat: Double,
  private val lng: Double,
  private val utcDays: Double,
) {
  private var declination = 0.0
  private var equation = 0.0
  private var adjusted = false

  fun times(params: CalculationParams): DoubleArray {
    val t = DoubleArray(8)
    t[Fajr] = angleTime(params.fajr, 5.0, -1)
    t[Sunrise] = angleTime(Horizon, 6.0, -1)
    t[Dhuhr] = midDay(12.0)
    t[Asr] = angleTime(asrAngle(params.asr.shadowFactor, 13.0), 13.0)
    t[Sunset] = angleTime(Horizon, 18.0)
    t[Maghrib] = twilightTime(params.maghrib)
    t[Isha] = twilightTime(params.isha)
    t[Midnight] = midDay(24.0) + 12

    adjustHighLats(t, params)
    updateTimes(t, params)
    for ((prayer, minutes) in params.tuneMinutes) t[prayer.ordinal] += minutes / 60
    return t
  }

  private fun twilightTime(param: TwilightParam): Double = when (param) {
    is TwilightParam.Angle -> angleTime(param.degrees, 18.0)
    is TwilightParam.Minutes -> Double.NaN
  }

  // praytime.js also runs minute-based params through the high-latitude rule, where their NaN
  // time sets `adjusted`; that only skews sunset-to-Fajr midnight, so minute params are skipped here.
  private fun adjustHighLats(t: DoubleArray, params: CalculationParams) {
    adjusted = false
    val rule = params.highLatitudeRule
    if (rule == HighLatitudeRule.None) return
    val night = 24 + t[Sunrise] - t[Sunset]
    t[Fajr] = adjustTime(t[Fajr], t[Sunrise], params.fajr, night, rule, -1)
    (params.isha as? TwilightParam.Angle)?.let {
      t[Isha] = adjustTime(t[Isha], t[Sunset], it.degrees, night, rule, 1)
    }
    (params.maghrib as? TwilightParam.Angle)?.let {
      t[Maghrib] = adjustTime(t[Maghrib], t[Sunset], it.degrees, night, rule, 1)
    }
  }

  private fun adjustTime(
    time: Double,
    base: Double,
    angle: Double,
    night: Double,
    rule: HighLatitudeRule,
    direction: Int,
  ): Double {
    val factor = when (rule) {
      HighLatitudeRule.NightMiddle -> 1.0 / 2
      HighLatitudeRule.OneSeventh -> 1.0 / 7
      HighLatitudeRule.AngleBased -> 1.0 / 60 * angle
      HighLatitudeRule.None -> return time
    }
    val portion = factor * night
    val timeDiff = (time - base) * direction
    if (time.isNaN() || timeDiff > portion) {
      adjusted = true
      return base + portion * direction
    }
    return time
  }

  private fun updateTimes(t: DoubleArray, params: CalculationParams) {
    (params.maghrib as? TwilightParam.Minutes)?.let { t[Maghrib] = t[Sunset] + it.minutes / 60 }
    (params.isha as? TwilightParam.Minutes)?.let { t[Isha] = t[Maghrib] + it.minutes / 60 }
    if (params.midnight == MidnightMode.SunsetToFajr) {
      val fajr = if (adjusted) t[Fajr] + 24 else angleTime(params.fajr, 29.0, -1) + 24
      t[Midnight] = (t[Sunset] + fajr) / 2
    }
    t[Dhuhr] += params.dhuhrOffsetMinutes / 60
  }

  private fun sunPosition(time: Double) {
    val d = utcDays - 10957.5 + time / 24 - lng / 360
    val g = mod(357.529 + 0.98560028 * d, 360.0)
    val q = mod(280.459 + 0.98564736 * d, 360.0)
    val l = mod(q + 1.915 * sin(g) + 0.020 * sin(2 * g), 360.0)
    val e = 23.439 - 0.00000036 * d
    val ra = mod(arctan2(cos(e) * sin(l), cos(l)) / 15, 24.0)
    declination = arcsin(sin(e) * sin(l))
    equation = q / 15 - ra
  }

  private fun midDay(time: Double): Double {
    sunPosition(time)
    return mod(12 - equation, 24.0)
  }

  private fun angleTime(angle: Double, time: Double, direction: Int = 1): Double {
    sunPosition(time)
    val numerator = -sin(angle) - sin(lat) * sin(declination)
    val diff = arccos(numerator / (cos(lat) * cos(declination))) / 15
    return mod(12 - equation, 24.0) + diff * direction
  }

  private fun asrAngle(shadowFactor: Double, time: Double): Double {
    sunPosition(time)
    return -arccot(shadowFactor + tan(StrictMath.abs(lat - declination)))
  }

  private companion object {
    const val Fajr = 0
    const val Sunrise = 1
    const val Dhuhr = 2
    const val Asr = 3
    const val Sunset = 4
    const val Maghrib = 5
    const val Isha = 6
    const val Midnight = 7
    const val Horizon = 0.833

    fun mod(a: Double, b: Double): Double = ((a % b) + b) % b

    fun dtr(d: Double): Double = d * Math.PI / 180
    fun rtd(r: Double): Double = r * 180 / Math.PI

    fun sin(d: Double): Double = StrictMath.sin(dtr(d))
    fun cos(d: Double): Double = StrictMath.cos(dtr(d))
    fun tan(d: Double): Double = StrictMath.tan(dtr(d))

    fun arcsin(x: Double): Double = rtd(StrictMath.asin(x))
    fun arccos(x: Double): Double = rtd(StrictMath.acos(x))
    fun arccot(x: Double): Double = rtd(StrictMath.atan(1 / x))
    fun arctan2(y: Double, x: Double): Double = rtd(StrictMath.atan2(y, x))
  }
}
