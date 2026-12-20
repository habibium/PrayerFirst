package com.habibium.prayerfirst.platform

import android.content.Context
import androidx.lifecycle.ProcessLifecycleInitializer
import androidx.startup.Initializer
import com.habibium.prayerfirst.appContainer

/** Builds PlatformServices at process start so its settings observer runs even if the UI never asks. */
class PlatformInitializer : Initializer<Unit> {
  override fun create(context: Context) {
    context.appContainer.reminderScheduler
  }

  override fun dependencies(): List<Class<out Initializer<*>>> = listOf(ProcessLifecycleInitializer::class.java)
}
