package com.habibium.prayerfirst.platform.reminder

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.data.DayPeriod
import com.habibium.prayerfirst.platform.PlatformFormat
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

internal class PrayerNotifier(private val context: Context) {
  private val manager = context.getSystemService(NotificationManager::class.java)
  private val format = PlatformFormat(context)

  fun canPost(): Boolean {
    if (!manager.areNotificationsEnabled()) return false
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
      PackageManager.PERMISSION_GRANTED
  }

  fun post(event: ReminderEvent, zone: ZoneId, now: Instant) {
    val period = event.period ?: return
    val start = event.start ?: return
    if (!canPost()) return
    val channel = if (event.kind == EventKind.Start) ChannelPrayers else ChannelReminders
    ensureChannel(channel)
    val name = format.periodName(period)
    val time = format.time(start.atZone(zone))
    val end = event.end
    val (title, text) = when {
      event.kind == EventKind.BeforeEnd && end != null -> {
        val minutes = minutesUntil(now, end)
        context.resources.getQuantityString(R.plurals.notification_end_reminder_title, minutes, name, minutes) to
          context.getString(R.string.notification_end_reminder_text, format.time(end.atZone(zone)))
      }
      event.kind == EventKind.BeforeStart -> {
        val minutes = minutesUntil(now, start)
        context.resources.getQuantityString(R.plurals.notification_reminder_title, minutes, name, minutes) to
          context.getString(R.string.notification_reminder_text, time)
      }
      period == DayPeriod.Sunrise -> name to context.getString(R.string.notification_sunrise_text, time)
      else -> name to context.getString(R.string.notification_prayer_text, name, time)
    }
    val notification = NotificationCompat.Builder(context, channel)
      .setSmallIcon(R.drawable.ic_stat_prayer)
      .setContentTitle(title)
      .setContentText(text)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setPriority(
        if (channel == ChannelPrayers) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT,
      )
      .setWhen((if (event.kind == EventKind.BeforeEnd) end ?: start else start).toEpochMilli())
      .setShowWhen(true)
      .setAutoCancel(true)
      .setContentIntent(openAppIntent())
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .build()
    // One slot per period: each alert replaces the period's earlier one.
    try {
      manager.notify(NotificationIdBase + period.ordinal, notification)
    } catch (_: SecurityException) {
      // Permission revoked between the check and the post.
    }
  }

  private fun minutesUntil(now: Instant, target: Instant): Int =
    Duration.between(now, target).toMinutes().coerceAtLeast(1).toInt()

  /** Re-creating is a no-op apart from refreshing the localized name and description. */
  private fun ensureChannel(id: String) {
    val channel = when (id) {
      ChannelPrayers -> NotificationChannel(
        id,
        context.getString(R.string.notification_channel_prayers),
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = context.getString(R.string.notification_channel_prayers_description)
        enableVibration(true)
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
      }
      else -> NotificationChannel(
        id,
        context.getString(R.string.notification_channel_reminders),
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = context.getString(R.string.notification_channel_reminders_description)
      }
    }
    manager.createNotificationChannel(channel)
  }

  private fun openAppIntent(): PendingIntent? {
    val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
    return PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  }

  private companion object {
    const val ChannelPrayers = "prayer_times"
    const val ChannelReminders = "prayer_reminders"
    const val NotificationIdBase = 1000
  }
}
