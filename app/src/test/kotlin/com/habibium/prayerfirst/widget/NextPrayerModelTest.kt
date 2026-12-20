package com.habibium.prayerfirst.widget

import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.core.PrayerTimes
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextPrayerModelTest {
  private val zone = ZoneId.of("Europe/London")
  private val date = LocalDate.of(2026, 6, 1)

  private fun day(d: LocalDate, vararg times: Pair<Prayer, String>) =
    PrayerTimes(d, zone, times.associate { (p, t) -> p to d.atTime(LocalTime.parse(t)).atZone(zone).toInstant() })

  private fun full(d: LocalDate) = day(
    d, Prayer.Fajr to "02:50", Prayer.Sunrise to "04:45", Prayer.Dhuhr to "13:00",
    Prayer.Asr to "17:20", Prayer.Maghrib to "21:10", Prayer.Isha to "22:40",
  )

  private fun at(d: LocalDate, t: String): Instant = d.atTime(LocalTime.parse(t)).atZone(zone).toInstant()

  @Test
  fun nextIsFirstObligatoryPrayerAfterNow() {
    val model = NextPrayerModel.build(full(date), full(date.plusDays(1)), at(date, "05:00"))!!
    assertEquals(Prayer.Dhuhr, model.next)
    assertEquals(false, model.isTomorrow)
    assertEquals(NextPrayerModel.ShownPrayers, model.schedule.map { it.first })
  }

  @Test
  fun afterIshaNextIsTomorrowsFajr() {
    val model = NextPrayerModel.build(full(date), full(date.plusDays(1)), at(date, "23:00"))!!
    assertEquals(Prayer.Fajr, model.next)
    assertEquals(true, model.isTomorrow)
    assertEquals(date.plusDays(1), model.nextTime.toLocalDate())
  }

  @Test
  fun missingTimesAreKeptAsNullRows() {
    val polar = day(date, Prayer.Dhuhr to "13:00", Prayer.Asr to "17:20", Prayer.Maghrib to "23:50")
    val model = NextPrayerModel.build(polar, full(date.plusDays(1)), at(date, "14:00"))!!
    assertEquals(Prayer.Asr, model.next)
    assertNull(model.schedule.first { it.first == Prayer.Isha }.second)
  }

  @Test
  fun nullWhenNoTimesAtAll() {
    assertNull(NextPrayerModel.build(day(date), day(date.plusDays(1)), at(date, "12:00")))
  }
}
