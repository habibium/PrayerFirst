package com.habibium.prayerfirst.ui.today

import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.core.PrayerTimes
import com.habibium.prayerfirst.data.AsrSetting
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
import org.junit.Assert.assertNull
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

  private fun schedule(asr: AsrSetting) = DailySchedule(
    settings = UserSettings(location = location, asrMethod = asr),
    location = location,
    date = date,
    today = times(date),
    tomorrow = times(date.plusDays(1)),
    hanafiAsr = if (asr == AsrSetting.Both) at(15, 49).atZone(zone) else null,
  )

  private fun TodayUiState.Ready.asrRow() = rows.single { it.prayer == Prayer.Asr }

  @Test
  fun bothCountsDownToHanafiAsrOnceStandardAsrBegins() {
    val state = buildTodayState(schedule(AsrSetting.Both), at(15, 10))
    val next = checkNotNull(state.next)
    assertEquals(Prayer.Asr, next.prayer)
    assertTrue(next.isHanafiAsr)
    assertEquals(39, next.minutesUntil)
    assertTrue(state.asrRow().isCurrent)
    assertEquals(at(15, 49), state.asrRow().hanafiAsr?.toInstant())
    assertFalse(state.asrRow().hanafiAsrStarted)
  }

  @Test
  fun bothMovesOnToMaghribAfterHanafiAsr() {
    val state = buildTodayState(schedule(AsrSetting.Both), at(16, 0))
    assertEquals(Prayer.Maghrib, state.next?.prayer)
    assertFalse(state.next!!.isHanafiAsr)
    assertTrue(state.asrRow().hanafiAsrStarted)
  }

  @Test
  fun bothCountsDownToStandardAsrBeforeEitherBegins() {
    val next = checkNotNull(buildTodayState(schedule(AsrSetting.Both), at(14, 0)).next)
    assertEquals(Prayer.Asr, next.prayer)
    assertFalse(next.isHanafiAsr)
    assertEquals(at(15, 2), next.time.toInstant())
  }

  @Test
  fun singleAsrSettingShowsOneTime() {
    val state = buildTodayState(schedule(AsrSetting.Standard), at(15, 10))
    assertEquals(Prayer.Maghrib, state.next?.prayer)
    assertNull(state.asrRow().hanafiAsr)
  }

  @Test
  fun midnightClosesTheListAsTheEndOfIsha() {
    val state = buildTodayState(schedule(AsrSetting.Standard), at(23, 30))
    val midnight = state.rows.last()
    assertEquals(Prayer.Midnight, midnight.prayer)
    assertEquals(at(23, 16), midnight.time?.toInstant())
    assertTrue(midnight.isPast)
    assertFalse(midnight.isCurrent)
    assertTrue(state.rows.single { it.prayer == Prayer.Isha }.isCurrent)
    assertEquals(Prayer.Fajr, state.next?.prayer)
  }
}
