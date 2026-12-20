package com.habibium.prayerfirst.platform.reminder

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.habibium.prayerfirst.appContainer
import com.habibium.prayerfirst.data.LocationSource
import com.habibium.prayerfirst.platform.goAsync
import com.habibium.prayerfirst.platform.reminderSchedulerImpl
import java.time.ZoneId

/** Re-arms the alarm and redraws widgets after reboot, app update, clock/zone/locale changes and exact-alarm grants. */
class SystemEventsReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    if (action !in HandledActions) return
    goAsync(context) {
      val container = context.appContainer
      if (action == Intent.ACTION_TIMEZONE_CHANGED) {
        val systemZone = ZoneId.systemDefault().id
        container.settingsRepository.update { settings ->
          val location = settings.location
          if (location?.source == LocationSource.Device && location.zoneId != systemZone) {
            settings.copy(location = location.copy(zoneId = systemZone))
          } else {
            settings
          }
        }
      }
      context.reminderSchedulerImpl.rescheduleNow()
      container.widgetUpdater.updateAll()
    }
  }

  private companion object {
    val HandledActions = setOf(
      Intent.ACTION_BOOT_COMPLETED,
      Intent.ACTION_MY_PACKAGE_REPLACED,
      Intent.ACTION_TIME_CHANGED,
      Intent.ACTION_TIMEZONE_CHANGED,
      Intent.ACTION_LOCALE_CHANGED,
      AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
    )
  }
}
