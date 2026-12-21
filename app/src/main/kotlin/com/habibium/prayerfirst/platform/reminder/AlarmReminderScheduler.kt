package com.habibium.prayerfirst.platform.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.net.toUri
import com.habibium.prayerfirst.core.PrayerTimes
import com.habibium.prayerfirst.data.PrayerRepository
import com.habibium.prayerfirst.data.SettingsRepository
import com.habibium.prayerfirst.data.UserSettings
import com.habibium.prayerfirst.platform.ReminderScheduler
import com.habibium.prayerfirst.platform.WidgetUpdater
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Keeps a single pending alarm armed for the next [ReminderEvent]. */
internal class AlarmReminderScheduler(
  private val context: Context,
  private val settingsRepository: SettingsRepository,
  private val prayerRepository: PrayerRepository,
  private val widgetUpdater: WidgetUpdater,
  private val scope: CoroutineScope,
  private val clock: () -> Instant = Instant::now,
) : ReminderScheduler {
  private val alarmManager = context.getSystemService(AlarmManager::class.java)
  private val notifier by lazy { PrayerNotifier(context) }
  private val mutex = Mutex()

  override fun reschedule() {
    scope.launch { rescheduleNow() }
  }

  override fun canScheduleExactAlarms(): Boolean = alarmManager.canScheduleExactAlarms()

  override fun exactAlarmSettingsIntent(): Intent? =
    if (canScheduleExactAlarms()) {
      null
    } else {
      Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())
    }

  suspend fun rescheduleNow() {
    mutex.withLock { arm(settingsRepository.current(), after = clock()) }
  }

  /** Handles the alarm armed for [firedFor]: posts timely notifications, refreshes widgets, re-arms. */
  suspend fun onAlarm(firedFor: Instant) {
    mutex.withLock {
      val settings = settingsRepository.current()
      val now = clock()
      val location = settings.location
      if (location != null) {
        val staleAfter = if (canScheduleExactAlarms()) ReminderPlanner.StaleAfterExact else ReminderPlanner.StaleAfterInexact
        val events = withContext(Dispatchers.Default) { eventsAround(settings, now) }
        // Clamped so a clock nudged backwards still treats the fired event as due.
        for (event in ReminderPlanner.due(events, firedFor, maxOf(now, firedFor), staleAfter)) {
          notifier.post(event, location.zone, now)
        }
      }
      arm(settings, after = maxOf(now, firedFor))
    }
    widgetUpdater.updateAll()
  }

  private suspend fun arm(settings: UserSettings, after: Instant) {
    val next = if (settings.location == null) {
      null
    } else {
      withContext(Dispatchers.Default) { ReminderPlanner.next(eventsAround(settings, after), after) }
    }
    if (next == null) {
      alarmManager.cancel(alarmIntent(0L))
      return
    }
    val trigger = next.at.toEpochMilli()
    val operation = alarmIntent(trigger)
    try {
      if (alarmManager.canScheduleExactAlarms()) {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
      } else {
        alarmManager.setWindow(AlarmManager.RTC_WAKEUP, trigger, InexactWindowMillis, operation)
      }
    } catch (_: SecurityException) {
      alarmManager.setWindow(AlarmManager.RTC_WAKEUP, trigger, InexactWindowMillis, operation)
    }
  }

  private fun eventsAround(settings: UserSettings, instant: Instant): List<ReminderEvent> {
    val zone = settings.location?.zone ?: return emptyList()
    val today = instant.atZone(zone).toLocalDate()
    // One day past tomorrow so tomorrow's night, and its alerts, have an end.
    val days: List<PrayerTimes> = (-1L..2L).mapNotNull { prayerRepository.timesFor(today.plusDays(it), settings) }
    return ReminderPlanner.events(days, settings)
  }

  private fun alarmIntent(firedFor: Long): PendingIntent {
    val intent = Intent(context, ReminderAlarmReceiver::class.java)
      .setAction(ReminderAlarmReceiver.ActionAlarm)
      .putExtra(ReminderAlarmReceiver.ExtraFiredFor, firedFor)
    return PendingIntent.getBroadcast(
      context,
      0,
      intent,
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
  }

  private companion object {
    const val InexactWindowMillis = 10 * 60_000L
  }
}
