package com.habibium.prayerfirst.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PrayerTimesTest {
  private val date = LocalDate.of(2026, 3, 1)
  private fun at(hour: Int, minute: Int = 0): Instant =
    date.atTime(hour, minute).toInstant(ZoneOffset.UTC)

  private val times = PrayerTimes(
    date,
    ZoneOffset.UTC,
    mapOf(
      Prayer.Fajr to at(5),
      Prayer.Sunrise to at(6, 30),
      Prayer.Dhuhr to at(12),
      Prayer.Asr to at(15),
      Prayer.Sunset to at(18),
      Prayer.Maghrib to at(18, 1),
      Prayer.Isha to at(19, 30),
      Prayer.Midnight to at(23, 45),
    ),
  )

  @Test
  fun `next skips non obligatory times`() {
    assertEquals(Prayer.Fajr, times.next(at(1))?.first)
    assertEquals(Prayer.Dhuhr, times.next(at(5, 1))?.first)
    assertEquals(Prayer.Maghrib, times.next(at(18))?.first)
    assertEquals(at(18, 1), times.next(at(18))?.second?.toInstant())
  }

  @Test
  fun `next is strictly after and null once isha has started`() {
    assertEquals(Prayer.Dhuhr, times.next(at(5))?.first)
    assertNull(times.next(at(19, 30)))
    assertNull(times.next(at(23, 59)))
  }

  @Test
  fun `current is the latest started obligatory prayer`() {
    assertNull(times.current(at(4, 59)))
    assertEquals(Prayer.Fajr, times.current(at(5))?.first)
    assertEquals(Prayer.Fajr, times.current(at(11, 59))?.first)
    assertEquals(Prayer.Asr, times.current(at(18))?.first)
    assertEquals(Prayer.Isha, times.current(at(23, 59))?.first)
  }

  @Test
  fun `undefined prayers are skipped`() {
    val polar = PrayerTimes(
      date,
      ZoneOffset.UTC,
      mapOf(Prayer.Dhuhr to at(12), Prayer.Asr to at(15), Prayer.Midnight to at(23)),
    )
    assertNull(polar[Prayer.Fajr])
    assertEquals(Prayer.Dhuhr, polar.next(at(1))?.first)
    assertNull(polar.current(at(11)))
    assertNull(polar.next(at(16)))
    assertEquals(Prayer.Asr, polar.current(at(23, 30))?.first)
  }
}
