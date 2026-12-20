package com.habibium.prayerfirst.core

import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class HijriCalendarTest {
  // Each agrees with ICU's islamic-umalqura calendar and the Saudi announced dates.
  @ParameterizedTest
  @CsvSource(
    "2023-03-23, 1444, 9, 1",
    "2024-03-11, 1445, 9, 1",
    "2024-04-10, 1445, 10, 1",
    "2025-03-01, 1446, 9, 1",
    "2025-03-30, 1446, 10, 1",
    "2025-06-06, 1446, 12, 10",
    "2025-06-26, 1447, 1, 1",
    "2026-02-18, 1447, 9, 1",
    "2026-03-20, 1447, 10, 1",
    "2026-05-27, 1447, 12, 10",
    "2026-06-16, 1448, 1, 1",
    "1882-11-12, 1300, 1, 1",
    "2174-11-25, 1600, 12, 30",
  )
  fun `matches umm al-qura reference dates`(gregorian: LocalDate, year: Int, month: Int, day: Int) {
    val hijri = HijriDate(year, month, day)
    assertEquals(hijri, HijriCalendar.fromGregorian(gregorian))
    assertEquals(gregorian, HijriCalendar.toGregorian(hijri))
  }

  // Tabular values from ICU's islamic-civil calendar.
  @ParameterizedTest
  @CsvSource(
    "0622-07-19, 1, 1, 1",
    "1800-01-01, 1214, 8, 4",
    "1882-11-11, 1299, 12, 29",
    "2174-11-26, 1601, 1, 1",
    "2200-01-01, 1626, 11, 14",
  )
  fun `falls back to the tabular calendar outside umm al-qura`(
    gregorian: LocalDate,
    year: Int,
    month: Int,
    day: Int,
  ) {
    val hijri = HijriDate(year, month, day)
    assertEquals(hijri, HijriCalendar.fromGregorian(gregorian))
    assertEquals(gregorian, HijriCalendar.toGregorian(hijri))
  }

  @Test
  fun `round trips every day with every adjustment`() {
    var date = LocalDate.of(1870, 1, 1)
    var previous = HijriCalendar.fromGregorian(date.minusDays(1))
    while (date.year < 2190) {
      val hijri = HijriCalendar.fromGregorian(date)
      assertTrue(hijri > previous, "$date: $hijri after $previous")
      for (adjustment in -2..2) {
        val adjusted = HijriCalendar.fromGregorian(date, adjustment)
        assertEquals(date, HijriCalendar.toGregorian(adjusted, adjustment))
      }
      previous = hijri
      date = date.plusDays(1)
    }
  }

  @Test
  fun `adjustment shifts the hijri date by whole days`() {
    val ramadan = HijriDate(1447, 9, 1)
    assertEquals(ramadan, HijriCalendar.fromGregorian(LocalDate.of(2026, 2, 17), adjustmentDays = 1))
    assertEquals(ramadan, HijriCalendar.fromGregorian(LocalDate.of(2026, 2, 16), adjustmentDays = 2))
    assertEquals(ramadan, HijriCalendar.fromGregorian(LocalDate.of(2026, 2, 19), adjustmentDays = -1))
    assertEquals(ramadan, HijriCalendar.fromGregorian(LocalDate.of(2026, 2, 20), adjustmentDays = -2))
    assertEquals(LocalDate.of(2026, 2, 16), HijriCalendar.toGregorian(ramadan, adjustmentDays = 2))
    assertEquals(LocalDate.of(2026, 2, 20), HijriCalendar.toGregorian(ramadan, adjustmentDays = -2))
  }

  @Test
  fun `month lengths follow umm al-qura`() {
    val lengths1447 = (1..12).map { HijriCalendar.lengthOfMonth(1447, it) }
    assertEquals(listOf(30, 29, 30, 30, 30, 29, 30, 29, 30, 29, 30, 29), lengths1447)

    for (year in 1290..1610) {
      for (month in 1..12) {
        val length = HijriCalendar.lengthOfMonth(year, month)
        assertTrue(length == 29 || length == 30, "$year-$month: $length")
        val start = HijriCalendar.toGregorian(HijriDate(year, month, 1))
        val next = if (month == 12) HijriDate(year + 1, 1, 1) else HijriDate(year, month + 1, 1)
        assertEquals(length.toLong(), ChronoUnit.DAYS.between(start, HijriCalendar.toGregorian(next)))
      }
    }
  }

  @Test
  fun `rejects invalid dates`() {
    assertThrows<IllegalArgumentException> { HijriCalendar.toGregorian(HijriDate(1447, 10, 30)) }
    assertThrows<IllegalArgumentException> { HijriCalendar.toGregorian(HijriDate(1447, 13, 1)) }
    assertThrows<IllegalArgumentException> { HijriCalendar.lengthOfMonth(1447, 0) }
  }

  @Test
  fun `events fall on their hijri dates`() {
    assertEquals(listOf(IslamicEvent.RamadanStart), HijriCalendar.eventsOn(HijriDate(1447, 9, 1)))
    assertEquals(listOf(IslamicEvent.EidAlAdha), HijriCalendar.eventsOn(HijriDate(1447, 12, 10)))
    assertEquals(listOf(IslamicEvent.Ashura), HijriCalendar.eventsOn(HijriDate(1448, 1, 10)))
    assertEquals(emptyList<IslamicEvent>(), HijriCalendar.eventsOn(HijriDate(1447, 9, 2)))
    val all = (1..12).flatMap { m -> (1..30).flatMap { d -> HijriCalendar.eventsOn(HijriDate(1447, m, d)) } }
    assertEquals(IslamicEvent.entries.toList(), all)
  }

  @Test
  fun `islamic day begins at maghrib`() {
    val zone = ZoneId.of("Asia/Riyadh")
    val maghrib = LocalDate.of(2026, 2, 17).atTime(18, 5).atZone(zone)
    val shaban29 = HijriDate(1447, 8, 29)
    val ramadan1 = HijriDate(1447, 9, 1)

    assertEquals(shaban29, HijriCalendar.forMoment(maghrib.minusMinutes(1), maghrib))
    assertEquals(ramadan1, HijriCalendar.forMoment(maghrib, maghrib))
    assertEquals(ramadan1, HijriCalendar.forMoment(maghrib.plusHours(5), maghrib))
    assertEquals(shaban29, HijriCalendar.forMoment(maghrib.plusHours(1), maghrib = null))
    assertEquals(HijriDate(1447, 9, 2), HijriCalendar.forMoment(maghrib, maghrib, adjustmentDays = 1))
  }
}
