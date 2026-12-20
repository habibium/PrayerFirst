package com.habibium.prayerfirst.platform

import android.content.Intent

interface ReminderScheduler {
  /** Cancels pending prayer alarms and schedules the next ones from current settings. */
  fun reschedule()

  fun canScheduleExactAlarms(): Boolean

  /** Opens the system screen to grant exact alarms, or null when no grant is needed. */
  fun exactAlarmSettingsIntent(): Intent?
}
