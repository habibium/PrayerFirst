package com.habibium.prayerfirst.core

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PrayTimesTest {
  private val mwl = CalculationMethod.MWL.params

  @Test
  fun `times across the date line fall on the requested local date`() {
    val apia = Coordinates(-13.8333, -171.7667)
    val date = LocalDate.of(2026, 7, 1)
    val local = PrayTimes.compute(date, apia, ZoneId.of("Pacific/Apia"), mwl)
    val solar = PrayTimes.compute(date.minusDays(1), apia, ZoneOffset.ofHours(-11), mwl)

    for (prayer in Prayer.entries) {
      assertEquals(solar[prayer]!!.toInstant(), local[prayer]!!.toInstant(), prayer.name)
      if (prayer != Prayer.Midnight) assertEquals(date, local[prayer]!!.toLocalDate(), prayer.name)
    }
  }

  @Test
  fun `midnight sun leaves sun-relative times undefined without a high latitude rule`() {
    val tromso = Coordinates(69.6492, 18.9553)
    val params = mwl.copy(highLatitudeRule = HighLatitudeRule.None)
    val times = PrayTimes.compute(LocalDate.of(2026, 6, 21), tromso, ZoneId.of("Europe/Oslo"), params)

    listOf(Prayer.Fajr, Prayer.Sunrise, Prayer.Sunset, Prayer.Maghrib, Prayer.Isha)
      .forEach { assertNull(times[it], it.name) }
    listOf(Prayer.Dhuhr, Prayer.Asr, Prayer.Midnight).forEach { assertNotNull(times[it], it.name) }
  }

  @Test
  fun `local times use the zone offset in effect on dst days`() {
    val london = Coordinates(51.5074, -0.1278)
    val times = PrayTimes.compute(LocalDate.of(2026, 3, 29), london, ZoneId.of("Europe/London"), mwl)

    assertEquals(ZoneOffset.ofHours(1), times[Prayer.Fajr]!!.offset)
    assertEquals(13, times[Prayer.Dhuhr]!!.hour)
  }

  @Test
  fun `dhuhr offset and tune shift times by whole minutes`() {
    val makkah = Coordinates(21.4225, 39.8262)
    val zone = ZoneId.of("Asia/Riyadh")
    val date = LocalDate.of(2026, 5, 10)
    val base = PrayTimes.compute(date, makkah, zone, mwl)
    val tuned = PrayTimes.compute(
      date,
      makkah,
      zone,
      mwl.copy(dhuhrOffsetMinutes = 3.0, tuneMinutes = mapOf(Prayer.Isha to -2.0)),
    )

    assertEquals(base[Prayer.Dhuhr]!!.plusMinutes(3), tuned[Prayer.Dhuhr])
    assertEquals(base[Prayer.Isha]!!.minusMinutes(2), tuned[Prayer.Isha])
    assertEquals(base[Prayer.Asr], tuned[Prayer.Asr])
  }

  @Test
  fun `minute based twilight does not force the adjusted jafari midnight`() {
    val makkah = Coordinates(21.4225, 39.8262)
    val zone = ZoneId.of("Asia/Riyadh")
    val date = LocalDate.of(2026, 1, 15)
    val jafari = CalculationMethod.Jafari.params.copy(
      maghrib = TwilightParam.Minutes(1.0),
      rounding = Rounding.None,
    )
    val withRule = PrayTimes.compute(date, makkah, zone, jafari)
    val withoutRule = PrayTimes.compute(date, makkah, zone, jafari.copy(highLatitudeRule = HighLatitudeRule.None))

    // praytime.js gives 1768510533051 with NightMiddle, 3 s earlier than with None.
    assertEquals(1768510536071, withoutRule[Prayer.Midnight]!!.toInstant().toEpochMilli())
    assertEquals(withoutRule[Prayer.Midnight], withRule[Prayer.Midnight])
  }
}
