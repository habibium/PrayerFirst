package com.habibium.prayerfirst.platform.reminder

import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.core.PrayerTimes
import com.habibium.prayerfirst.data.DayPeriod
import com.habibium.prayerfirst.data.PeriodAlerts
import com.habibium.prayerfirst.data.UserSettings
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPlannerTest {
  private val zone = ZoneId.of("Asia/Dhaka")
  private val today = LocalDate.of(2026, 3, 10)

  private fun day(date: LocalDate, zone: ZoneId = this.zone, vararg times: Pair<Prayer, String>) =
    PrayerTimes(date, zone, times.associate { (p, t) -> p to date.atTime(LocalTime.parse(t)).atZone(zone).toInstant() })

  private fun standardDay(date: LocalDate, zone: ZoneId = this.zone) = day(
    date, zone,
    Prayer.Fajr to "05:00", Prayer.Sunrise to "06:15", Prayer.Dhuhr to "12:10",
    Prayer.Asr to "15:30", Prayer.Sunset to "18:05", Prayer.Maghrib to "18:06",
    Prayer.Isha to "19:20", Prayer.Midnight to "23:40",
  )

  private fun at(date: LocalDate, time: String, zone: ZoneId = this.zone): Instant =
    date.atTime(LocalTime.parse(time)).atZone(zone).toInstant()

  private val days = listOf(standardDay(today.minusDays(1)), standardDay(today), standardDay(today.plusDays(1)))

  @Test
  fun nextIsUpcomingPrayerBoundary() {
    val events = ReminderPlanner.events(days, UserSettings())
    val next = ReminderPlanner.next(events, at(today, "13:00"))!!
    assertEquals(EventKind.Start, next.kind)
    assertEquals(DayPeriod.Asr, next.period)
    assertEquals(at(today, "15:30"), next.at)
    assertTrue(next.notify)
  }

  @Test
  fun boundariesAreScheduledEvenWithNotificationsOff() {
    val silent = UserSettings(alerts = DayPeriod.entries.associateWith { PeriodAlerts() })
    val events = ReminderPlanner.events(days, silent)
    val next = ReminderPlanner.next(events, at(today, "13:00"))!!
    assertEquals(DayPeriod.Asr, next.period)
    assertEquals(false, next.notify)
    assertTrue(events.none { it.period == DayPeriod.Sunrise })
  }

  @Test
  fun sunriseOnlyWhenItsNotificationIsOn() {
    val settings = UserSettings(alerts = UserSettings.DefaultAlerts + (DayPeriod.Sunrise to PeriodAlerts(atStart = true)))
    val next = ReminderPlanner.next(ReminderPlanner.events(days, settings), at(today, "05:30"))!!
    assertEquals(DayPeriod.Sunrise, next.period)
    val withoutSunrise = ReminderPlanner.next(ReminderPlanner.events(days, UserSettings()), at(today, "05:30"))!!
    assertEquals(DayPeriod.Dhuhr, withoutSunrise.period)
  }

  @Test
  fun beforeStartReminderLeadsOnlyItsOwnPeriod() {
    val settings = UserSettings(
      alerts = UserSettings.DefaultAlerts + (DayPeriod.Dhuhr to PeriodAlerts(atStart = true, beforeStart = 10)) +
        (DayPeriod.Asr to PeriodAlerts()),
    )
    val events = ReminderPlanner.events(days, settings)
    val beforeDhuhr = ReminderPlanner.next(events, at(today, "11:00"))!!
    assertEquals(EventKind.BeforeStart, beforeDhuhr.kind)
    assertEquals(at(today, "12:00"), beforeDhuhr.at)
    assertEquals(at(today, "12:10"), beforeDhuhr.start)
    val afterDhuhr = ReminderPlanner.next(events, at(today, "12:10"))!!
    assertEquals(EventKind.Start, afterDhuhr.kind)
    assertEquals(DayPeriod.Asr, afterDhuhr.period)
    assertEquals(false, afterDhuhr.notify)
  }

  @Test
  fun nextLocalMidnightFollowsIsha() {
    val events = ReminderPlanner.events(days, UserSettings())
    val next = ReminderPlanner.next(events, at(today, "19:20"))!!
    assertEquals(EventKind.DayStart, next.kind)
    assertEquals(today.plusDays(1).atStartOfDay(zone).toInstant(), next.at)
    assertEquals(DayPeriod.Fajr, ReminderPlanner.next(events, next.at)!!.period)
  }

  @Test
  fun nextIsStrictlyAfterTheFiredInstant() {
    val events = ReminderPlanner.events(days, UserSettings())
    assertEquals(DayPeriod.Dhuhr, ReminderPlanner.next(events, at(today, "05:00"))!!.period)
  }

  @Test
  fun nothingAfterLastDay() {
    val events = ReminderPlanner.events(listOf(standardDay(today)), UserSettings())
    assertNull(ReminderPlanner.next(events, at(today, "23:59")))
  }

  @Test
  fun missingPrayerIsSkipped() {
    val polar = day(today, zone, Prayer.Dhuhr to "12:10", Prayer.Asr to "15:30")
    val events = ReminderPlanner.events(listOf(polar), UserSettings())
    assertEquals(listOf(DayPeriod.Dhuhr, DayPeriod.Asr), events.mapNotNull { it.period })
  }

  @Test
  fun dueOnTimePostsNotification() {
    val events = ReminderPlanner.events(days, UserSettings())
    val due = ReminderPlanner.due(events, at(today, "15:30"), at(today, "15:30:02"))
    assertEquals(listOf(DayPeriod.Asr), due.map { it.period })
  }

  @Test
  fun staleEventIsSkipped() {
    val events = ReminderPlanner.events(days, UserSettings())
    assertTrue(ReminderPlanner.due(events, at(today, "15:30"), at(today, "15:40")).isEmpty())
    val inexact = ReminderPlanner.due(events, at(today, "15:30"), at(today, "15:40"), ReminderPlanner.StaleAfterInexact)
    assertEquals(listOf(DayPeriod.Asr), inexact.map { it.period })
  }

  @Test
  fun lateAlarmStillPostsLaterTimelyEvent() {
    val settings = UserSettings(alerts = UserSettings.DefaultAlerts + (DayPeriod.Asr to PeriodAlerts(atStart = true, beforeStart = 15)))
    val events = ReminderPlanner.events(days, settings)
    // The 15:15 reminder alarm fired at 15:32: the reminder is stale, Asr itself is still timely.
    val due = ReminderPlanner.due(events, at(today, "15:15"), at(today, "15:32"))
    assertEquals(listOf(EventKind.Start to DayPeriod.Asr), due.map { it.kind to it.period })
  }

  @Test
  fun reminderDroppedWhenItsPrayerIsAlsoDue() {
    val settings = UserSettings(alerts = UserSettings.DefaultAlerts + (DayPeriod.Asr to PeriodAlerts(atStart = true, beforeStart = 1)))
    val events = ReminderPlanner.events(days, settings)
    val due = ReminderPlanner.due(events, at(today, "15:29"), at(today, "15:30:30"))
    assertEquals(listOf(EventKind.Start), due.map { it.kind })
  }

  @Test
  fun silentEventsAreNeverDue() {
    val silent = UserSettings(alerts = DayPeriod.entries.associateWith { PeriodAlerts() })
    val events = ReminderPlanner.events(days, silent)
    assertTrue(ReminderPlanner.due(events, at(today, "15:30"), at(today, "15:30")).isEmpty())
  }

  @Test
  fun dueAcrossMidnightIncludesYesterday() {
    val late = listOf(
      day(today.minusDays(1), zone, Prayer.Isha to "23:58"),
      day(today, zone, Prayer.Fajr to "05:00"),
    )
    val events = ReminderPlanner.events(late, UserSettings())
    val due = ReminderPlanner.due(events, at(today.minusDays(1), "23:58"), at(today, "00:01"))
    assertEquals(listOf(DayPeriod.Isha), due.map { it.period })
    assertEquals(DayPeriod.Fajr, ReminderPlanner.next(events, at(today, "00:01"))!!.period)
  }

  @Test
  fun dstSpringForwardDayKeepsOrderAndMidnight() {
    val newYork = ZoneId.of("America/New_York")
    val dstDay = LocalDate.of(2026, 3, 8)
    val week = listOf(standardDay(dstDay.minusDays(1), newYork), standardDay(dstDay, newYork), standardDay(dstDay.plusDays(1), newYork))
    val events = ReminderPlanner.events(week, UserSettings())
    assertEquals(events.sortedBy { it.at }, events)
    val afterIsha = ReminderPlanner.next(events, at(dstDay, "19:20", newYork))!!
    assertEquals(EventKind.DayStart, afterIsha.kind)
    assertEquals(at(dstDay.plusDays(1), "00:00", newYork), afterIsha.at)
    // 23 hour day: Saturday's Isha to Sunday's Fajr is one hour shorter in absolute time.
    val satIsha = at(dstDay.minusDays(1), "19:20", newYork)
    val sunFajr = ReminderPlanner.next(events, at(dstDay, "00:00", newYork))!!
    assertEquals(DayPeriod.Fajr, sunFajr.period)
    assertEquals(java.time.Duration.ofMinutes(8 * 60 + 40), java.time.Duration.between(satIsha, sunFajr.at))
  }

  @Test
  fun dstGapAtMidnightUsesFirstValidInstant() {
    // America/Santiago skips 00:00-01:00 when DST starts (first Sunday of September 2026).
    val santiago = ZoneId.of("America/Santiago")
    val gapDay = LocalDate.of(2026, 9, 6)
    val events = ReminderPlanner.events(listOf(standardDay(gapDay, santiago)), UserSettings())
    val dayStart = events.first { it.kind == EventKind.DayStart }
    assertEquals(gapDay.atStartOfDay(santiago).toInstant(), dayStart.at)
    assertEquals(1, dayStart.at.atZone(santiago).hour)
  }

  @Test
  fun beforeEndReminderLeadsTheNextBoundary() {
    val settings = UserSettings(alerts = UserSettings.DefaultAlerts + (DayPeriod.Fajr to PeriodAlerts(atStart = true, beforeEnd = 15)))
    val next = ReminderPlanner.next(ReminderPlanner.events(days, settings), at(today, "05:00"))!!
    assertEquals(EventKind.BeforeEnd, next.kind)
    assertEquals(DayPeriod.Fajr, next.period)
    assertEquals(at(today, "06:00"), next.at)
    assertEquals(at(today, "06:15"), next.end)
  }

  @Test
  fun ishaEndAndQiyamFollowTheNight() {
    // Sunset 18:05 to Fajr 05:00 is a 655 minute night: middle 23:32:30, last third from 01:21:40.
    val settings = UserSettings(
      alerts = UserSettings.DefaultAlerts +
        (DayPeriod.Isha to PeriodAlerts(atStart = true, beforeEnd = 30)) +
        (DayPeriod.LastThird to PeriodAlerts(atStart = true, beforeEnd = 20)),
    )
    val events = ReminderPlanner.events(days, settings).filter { it.notify }
    val ishaEnd = events.single { it.kind == EventKind.BeforeEnd && it.period == DayPeriod.Isha && it.start == at(today, "19:20") }
    assertEquals(at(today, "23:02:30"), ishaEnd.at)
    val qiyam = events.single { it.kind == EventKind.Start && it.period == DayPeriod.LastThird && it.at > at(today, "12:00") }
    assertEquals(at(today.plusDays(1), "01:21:40"), qiyam.at)
    val beforeFajr = events.single { it.kind == EventKind.BeforeEnd && it.period == DayPeriod.LastThird && it.at > at(today, "12:00") }
    assertEquals(at(today.plusDays(1), "04:40"), beforeFajr.at)
  }

  @Test
  fun lastDayKeepsIshaButHasNoNight() {
    val events = ReminderPlanner.events(listOf(standardDay(today)), UserSettings(alerts = UserSettings.DefaultAlerts + (DayPeriod.LastThird to PeriodAlerts(atStart = true))))
    assertEquals(DayPeriod.Isha, events.last { it.kind == EventKind.Start }.period)
    assertTrue(events.none { it.period == DayPeriod.LastThird })
  }

  @Test
  fun sunriseNeverRemindsBeforeItsEnd() {
    val settings = UserSettings(alerts = UserSettings.DefaultAlerts + (DayPeriod.Sunrise to PeriodAlerts(beforeEnd = 10)))
    assertTrue(ReminderPlanner.events(days, settings).none { it.kind == EventKind.BeforeEnd })
  }
}
