package com.habibium.prayerfirst.platform.reminder

import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.core.PrayerTimes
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
    assertEquals(EventKind.Prayer, next.kind)
    assertEquals(Prayer.Asr, next.prayer)
    assertEquals(at(today, "15:30"), next.at)
    assertTrue(next.notify)
  }

  @Test
  fun boundariesAreScheduledEvenWithNotificationsOff() {
    val silent = UserSettings(notificationsEnabled = Prayer.entries.associateWith { false })
    val events = ReminderPlanner.events(days, silent)
    val next = ReminderPlanner.next(events, at(today, "13:00"))!!
    assertEquals(Prayer.Asr, next.prayer)
    assertEquals(false, next.notify)
    assertTrue(events.none { it.prayer == Prayer.Sunrise })
  }

  @Test
  fun sunriseOnlyWhenItsNotificationIsOn() {
    val settings = UserSettings(notificationsEnabled = UserSettings.DefaultNotifications + (Prayer.Sunrise to true))
    val next = ReminderPlanner.next(ReminderPlanner.events(days, settings), at(today, "05:30"))!!
    assertEquals(Prayer.Sunrise, next.prayer)
    val withoutSunrise = ReminderPlanner.next(ReminderPlanner.events(days, UserSettings()), at(today, "05:30"))!!
    assertEquals(Prayer.Dhuhr, withoutSunrise.prayer)
  }

  @Test
  fun preReminderComesBeforeEnabledPrayersOnly() {
    val settings = UserSettings(
      preReminderMinutes = 10,
      notificationsEnabled = UserSettings.DefaultNotifications + (Prayer.Asr to false),
    )
    val events = ReminderPlanner.events(days, settings)
    val beforeDhuhr = ReminderPlanner.next(events, at(today, "11:00"))!!
    assertEquals(EventKind.PreReminder, beforeDhuhr.kind)
    assertEquals(at(today, "12:00"), beforeDhuhr.at)
    assertEquals(at(today, "12:10"), beforeDhuhr.prayerTime)
    val afterDhuhr = ReminderPlanner.next(events, at(today, "12:10"))!!
    assertEquals(EventKind.Prayer, afterDhuhr.kind)
    assertEquals(Prayer.Asr, afterDhuhr.prayer)
    assertEquals(false, afterDhuhr.notify)
  }

  @Test
  fun nextLocalMidnightFollowsIsha() {
    val events = ReminderPlanner.events(days, UserSettings())
    val next = ReminderPlanner.next(events, at(today, "19:20"))!!
    assertEquals(EventKind.DayStart, next.kind)
    assertEquals(today.plusDays(1).atStartOfDay(zone).toInstant(), next.at)
    assertEquals(Prayer.Fajr, ReminderPlanner.next(events, next.at)!!.prayer)
  }

  @Test
  fun nextIsStrictlyAfterTheFiredInstant() {
    val events = ReminderPlanner.events(days, UserSettings())
    assertEquals(Prayer.Dhuhr, ReminderPlanner.next(events, at(today, "05:00"))!!.prayer)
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
    assertEquals(listOf(Prayer.Dhuhr, Prayer.Asr), events.mapNotNull { it.prayer })
  }

  @Test
  fun dueOnTimePostsNotification() {
    val events = ReminderPlanner.events(days, UserSettings())
    val due = ReminderPlanner.due(events, at(today, "15:30"), at(today, "15:30:02"))
    assertEquals(listOf(Prayer.Asr), due.map { it.prayer })
  }

  @Test
  fun staleEventIsSkipped() {
    val events = ReminderPlanner.events(days, UserSettings())
    assertTrue(ReminderPlanner.due(events, at(today, "15:30"), at(today, "15:40")).isEmpty())
    val inexact = ReminderPlanner.due(events, at(today, "15:30"), at(today, "15:40"), ReminderPlanner.StaleAfterInexact)
    assertEquals(listOf(Prayer.Asr), inexact.map { it.prayer })
  }

  @Test
  fun lateAlarmStillPostsLaterTimelyEvent() {
    val settings = UserSettings(preReminderMinutes = 15)
    val events = ReminderPlanner.events(days, settings)
    // The 15:15 reminder alarm fired at 15:32: the reminder is stale, Asr itself is still timely.
    val due = ReminderPlanner.due(events, at(today, "15:15"), at(today, "15:32"))
    assertEquals(listOf(EventKind.Prayer to Prayer.Asr), due.map { it.kind to it.prayer })
  }

  @Test
  fun reminderDroppedWhenItsPrayerIsAlsoDue() {
    val settings = UserSettings(preReminderMinutes = 1)
    val events = ReminderPlanner.events(days, settings)
    val due = ReminderPlanner.due(events, at(today, "15:29"), at(today, "15:30:30"))
    assertEquals(listOf(EventKind.Prayer), due.map { it.kind })
  }

  @Test
  fun silentEventsAreNeverDue() {
    val silent = UserSettings(notificationsEnabled = Prayer.entries.associateWith { false })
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
    assertEquals(listOf(Prayer.Isha), due.map { it.prayer })
    assertEquals(Prayer.Fajr, ReminderPlanner.next(events, at(today, "00:01"))!!.prayer)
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
    assertEquals(Prayer.Fajr, sunFajr.prayer)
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
}
