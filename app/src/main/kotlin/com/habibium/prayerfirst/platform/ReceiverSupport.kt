package com.habibium.prayerfirst.platform

import android.content.BroadcastReceiver
import android.content.Context
import com.habibium.prayerfirst.appContainer
import com.habibium.prayerfirst.platform.reminder.AlarmReminderScheduler
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal val Context.reminderSchedulerImpl: AlarmReminderScheduler
  get() = appContainer.reminderScheduler as AlarmReminderScheduler

/** Runs [block] off the main thread, finishing the broadcast before the system's 10 s limit. */
internal fun BroadcastReceiver.goAsync(context: Context, block: suspend () -> Unit) {
  val pending = goAsync()
  context.appContainer.applicationScope.launch {
    try {
      withTimeoutOrNull(ReceiverBudgetMillis) { block() }
    } finally {
      pending.finish()
    }
  }
}

private const val ReceiverBudgetMillis = 8_000L
