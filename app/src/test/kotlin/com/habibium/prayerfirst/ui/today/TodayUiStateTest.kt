package com.habibium.prayerfirst.ui.today

import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.core.PrayerTimes
import com.habibium.prayerfirst.core.AsrMethod
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.data.DayPeriod
import com.habibium.prayerfirst.data.DailySchedule
import com.habibium.prayerfirst.data.LocationSource
import com.habibium.prayerfirst.data.SavedLocation
import com.habibium.prayerfirst.data.UserSettings
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayUiStateTest {
  private val zone = ZoneId.of("Asia/Dhaka")
  private val date = LocalDate.of(2026, 12, 21)
  private val location = SavedLocation("Dhaka", 23.81, 90.41, zone.id, LocationSource.Manual)

  private fun at(hour: Int, minute: Int, day: LocalDate = date): Instant = day.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant()

  private fun times(day: LocalDate) = PrayerTimes(
    day,
    zone,
    mapOf(
      Prayer.Fajr to at(5, 12, day),
      Prayer.Sunrise to at(6, 33, day),
      Prayer.Dhuhr to at(11, 57, day),
      Prayer.Asr to at(15, 2, day),
      Prayer.Sunset to at(17, 18, day),
      Prayer.Maghrib to at(17, 21, day),
      Prayer.Isha to at(18, 40, day),
      Prayer.Midnight to at(23, 16, day),
    ),
  )

  private fun schedule(asr: AsrMethod = AsrMethod.Standard) = DailySchedule(
    settings = UserSettings(location = location, asrMethod = asr),
    location = location,
    date = date,
    yesterday = times(date.minusDays(1)),
    today = times(date),
    tomorrow = times(date.plusDays(1)),
    otherAsr = at(15, 49).atZone(zone),
  )

  private fun TodayUiState.Ready.row(period: DayPeriod) = rows.single { it.period == period }

  @Test
  fun currentRowFillsWithElapsedTime() {
    val state = buildTodayState(schedule(), at(16, 0))
    val asr = state.row(DayPeriod.Asr)
    assertTrue(asr.isCurrent)
    assertEquals(58f / 139f, asr.progress, 0.001f)
    assertEquals(81L, asr.minutesLeft)
    assertEquals(Urgency.Normal, asr.urgency)
    assertTrue(state.row(DayPeriod.Dhuhr).isPast)
    assertEquals(0f, state.row(DayPeriod.Maghrib).progress)
    assertEquals(Prayer.Maghrib, state.next?.prayer)
  }

  @Test
  fun urgencyRisesAsThePeriodRunsOut() {
    assertEquals(Urgency.Warning, buildTodayState(schedule(), at(17, 5)).row(DayPeriod.Asr).urgency)
    assertEquals(Urgency.Critical, buildTodayState(schedule(), at(17, 10)).row(DayPeriod.Asr).urgency)
  }

  @Test
  fun ishaEndsAtTheMiddleOfTheNightAndQiyamStartsAtItsLastThird() {
    // Sunset 17:18 to Fajr 05:12 is a 714 minute night.
    val state = buildTodayState(schedule(), at(20, 0))
    val isha = state.row(DayPeriod.Isha)
    assertTrue(isha.isCurrent)
    assertEquals(at(23, 15), isha.end?.toInstant())
    val qiyam = state.row(DayPeriod.LastThird)
    assertEquals(at(1, 14, date.plusDays(1)), qiyam.start?.toInstant())
    assertEquals(at(5, 12, date.plusDays(1)), qiyam.end?.toInstant())
    assertFalse(qiyam.isCurrent)
  }

  @Test
  fun lastNightsQiyamIsCurrentBeforeFajr() {
    val state = buildTodayState(schedule(), at(2, 0))
    val qiyam = state.row(DayPeriod.LastThird)
    assertTrue(qiyam.isCurrent)
    assertEquals(at(1, 14), qiyam.start?.toInstant())
    assertEquals(at(18, 40), state.row(DayPeriod.Isha).start?.toInstant())
    assertEquals(Prayer.Fajr, state.next?.prayer)
    assertFalse(state.next!!.isTomorrow)
  }

  @Test
  fun nothingIsCurrentBetweenIshaAndQiyam() {
    val state = buildTodayState(schedule(), at(0, 30))
    assertTrue(state.rows.none { it.isCurrent })
    assertFalse(state.row(DayPeriod.Isha).isPast)
    assertEquals(at(1, 14), state.row(DayPeriod.LastThird).start?.toInstant())
  }

  @Test
  fun asrShowsBothCalculations() {
    val standard = buildTodayState(schedule(AsrMethod.Standard), at(12, 0)).asr
    assertEquals(at(15, 2), standard.standard?.toInstant())
    assertEquals(at(15, 49), standard.hanafi?.toInstant())
    val hanafi = buildTodayState(schedule(AsrMethod.Hanafi), at(12, 0)).asr
    assertEquals(AsrMethod.Hanafi, hanafi.selected)
    assertEquals(at(15, 2), hanafi.hanafi?.toInstant())
    assertEquals(at(15, 49), hanafi.standard?.toInstant())
  }

  @Test
  fun overriddenPrayersCarryTheirMethod() {
    val settings = UserSettings(
      location = location,
      calculationMethod = CalculationMethod.Makkah,
      methodOverrides = mapOf(Prayer.Isha to CalculationMethod.Karachi),
    )
    val methodTimes = mapOf(Prayer.Isha to CalculationMethod.entries.associateWith { at(18, 40).atZone(zone) })
    val state = buildTodayState(schedule().copy(settings = settings, methodTimes = methodTimes), at(12, 0))
    assertEquals(CalculationMethod.Karachi, state.row(DayPeriod.Isha).methodOverride)
    assertEquals(null, state.row(DayPeriod.Fajr).methodOverride)
    val isha = checkNotNull(state.methods[DayPeriod.Isha])
    assertEquals(CalculationMethod.Makkah, isha.defaultMethod)
    assertEquals(CalculationMethod.Karachi, isha.override)
  }
}
