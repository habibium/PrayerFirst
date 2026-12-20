package com.habibium.prayerfirst.platform.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.habibium.prayerfirst.platform.goAsync
import com.habibium.prayerfirst.platform.reminderSchedulerImpl
import java.time.Instant

class ReminderAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != ActionAlarm) return
    val firedFor = intent.getLongExtra(ExtraFiredFor, 0L).takeIf { it > 0 } ?: System.currentTimeMillis()
    goAsync(context) { context.reminderSchedulerImpl.onAlarm(Instant.ofEpochMilli(firedFor)) }
  }

  companion object {
    const val ActionAlarm = "com.habibium.prayerfirst.action.PRAYER_ALARM"
    const val ExtraFiredFor = "fired_for"
  }
}
