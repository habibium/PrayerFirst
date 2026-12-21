package com.habibium.prayerfirst.data

import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.core.PrayerTimes
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime

/** The rows of a day, in order. [LastThird] (Qiyam) has no engine time; it is derived from the night. */
enum class DayPeriod(val prayer: Prayer?) {
  Fajr(Prayer.Fajr),
  Sunrise(Prayer.Sunrise),
  Dhuhr(Prayer.Dhuhr),
  Asr(Prayer.Asr),
  Maghrib(Prayer.Maghrib),
  Isha(Prayer.Isha),
  LastThird(null),
  ;

  val isObligatory: Boolean get() = prayer?.isObligatory == true

  /** Sunrise only marks the end of Fajr, so there is nothing of its own to run out. */
  val hasEnd: Boolean get() = this != Sunrise
}

data class PeriodWindow(val period: DayPeriod, val start: ZonedDateTime, val end: ZonedDateTime) {
  fun isActiveAt(now: Instant): Boolean = !start.toInstant().isAfter(now) && end.toInstant().isAfter(now)

  /** Elapsed share of the window: 0 before it starts, 1 once it has ended. */
  fun progressAt(now: Instant): Float {
    val total = Duration.between(start, end).toMillis()
    if (total <= 0) return if (now.isBefore(start.toInstant())) 0f else 1f
    val elapsed = Duration.between(start.toInstant(), now).toMillis()
    return (elapsed.toFloat() / total).coerceIn(0f, 1f)
  }
}

/**
 * Windows that start on [day]'s date. The night (sunset to [nextDay]'s Fajr) closes Isha at its
 * middle and opens the last third two thirds in. Periods with an undefined time are left out.
 */
fun periodWindows(day: PrayerTimes, nextDay: PrayerTimes): List<PeriodWindow> {
  val sunset = day[Prayer.Sunset]
  val nextFajr = nextDay[Prayer.Fajr]
  val night = if (sunset != null && nextFajr != null) Duration.between(sunset, nextFajr) else null
  val nightMiddle = night?.let { sunset!!.plus(it.dividedBy(2)) }
  val lastThird = night?.let { sunset!!.plus(it.multipliedBy(2).dividedBy(3)) }
  return DayPeriod.entries.mapNotNull { period ->
    val (start, end) = when (period) {
      DayPeriod.Fajr -> day[Prayer.Fajr] to day[Prayer.Sunrise]
      DayPeriod.Sunrise -> day[Prayer.Sunrise] to day[Prayer.Dhuhr]
      DayPeriod.Dhuhr -> day[Prayer.Dhuhr] to day[Prayer.Asr]
      DayPeriod.Asr -> day[Prayer.Asr] to day[Prayer.Maghrib]
      DayPeriod.Maghrib -> day[Prayer.Maghrib] to day[Prayer.Isha]
      DayPeriod.Isha -> day[Prayer.Isha] to nightMiddle
      DayPeriod.LastThird -> lastThird to nextFajr
    }
    if (start != null && end != null && !end.isBefore(start)) PeriodWindow(period, start, end) else null
  }
}
