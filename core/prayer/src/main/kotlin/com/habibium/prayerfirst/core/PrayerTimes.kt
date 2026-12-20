package com.habibium.prayerfirst.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** A prayer missing from [times] is undefined for this date and location (e.g. polar night). */
data class PrayerTimes(
  val date: LocalDate,
  val zone: ZoneId,
  private val times: Map<Prayer, Instant>,
) {
  operator fun get(prayer: Prayer): ZonedDateTime? = times[prayer]?.atZone(zone)

  /**
   * The first obligatory prayer strictly after [after] on this date, or null if none remain
   * (after Isha: look at the next date's times).
   */
  fun next(after: Instant): Pair<Prayer, ZonedDateTime>? {
    var best: Prayer? = null
    var bestTime: Instant? = null
    for (prayer in Prayer.entries) {
      if (!prayer.isObligatory) continue
      val time = times[prayer] ?: continue
      if (time > after && (bestTime == null || time < bestTime)) {
        best = prayer
        bestTime = time
      }
    }
    return best?.let { it to bestTime!!.atZone(zone) }
  }

  /**
   * The latest obligatory prayer that has started at [at]; its window lasts until the next one
   * (Isha until the next date's Fajr). Null before this date's Fajr: the previous date's Isha is current.
   */
  fun current(at: Instant): Pair<Prayer, ZonedDateTime>? {
    var best: Prayer? = null
    var bestTime: Instant? = null
    for (prayer in Prayer.entries) {
      if (!prayer.isObligatory) continue
      val time = times[prayer] ?: continue
      if (time <= at && (bestTime == null || time > bestTime)) {
        best = prayer
        bestTime = time
      }
    }
    return best?.let { it to bestTime!!.atZone(zone) }
  }
}
