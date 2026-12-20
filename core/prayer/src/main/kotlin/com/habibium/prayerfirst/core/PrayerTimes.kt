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

  /** The first obligatory prayer strictly after [instant] on this date, or null if none remain. */
  fun next(after: Instant): Pair<Prayer, ZonedDateTime>? = TODO("engine agent")

  /** The obligatory prayer whose time window contains [instant], or null before Fajr. */
  fun current(at: Instant): Pair<Prayer, ZonedDateTime>? = TODO("engine agent")
}
