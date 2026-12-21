package com.habibium.prayerfirst.ui.today

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyPaletteTest {
  private val zone = ZoneId.of("Asia/Dhaka")
  private val date = LocalDate.of(2026, 12, 21)

  private fun at(hour: Int, minute: Int): Instant = date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant()

  private val times = SkyTimes(
    fajr = at(5, 15),
    sunrise = at(6, 36),
    dhuhr = at(11, 56),
    asr = at(14, 56),
    sunset = at(17, 15),
    isha = at(18, 37),
  )

  @Test
  fun nightIsDarkAndStarry() {
    for (now in listOf(at(2, 0), at(22, 0))) {
      val palette = skyPaletteAt(now, times)
      assertTrue(palette.isDark)
      assertEquals(1f, palette.stars)
    }
  }

  @Test
  fun middayIsBrightWithTheSunHigh() {
    val palette = skyPaletteAt(at(12, 0), times)
    assertFalse(palette.isDark)
    assertEquals(0f, palette.stars)
    assertTrue(palette.sunArc in 0.45f..0.6f)
  }

  @Test
  fun sunIsBelowTheHorizonOutsideDaylight() {
    assertTrue(skyPaletteAt(at(5, 30), times).sunArc < 0f)
    assertTrue(skyPaletteAt(at(18, 0), times).sunArc > 1f)
  }

  @Test
  fun starsFadeThroughDawn() {
    val dawn = skyPaletteAt(at(5, 50), times).stars
    assertTrue(dawn > 0f && dawn < 1f)
  }
}
