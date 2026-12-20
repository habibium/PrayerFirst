package com.habibium.prayerfirst.platform

import android.content.Context
import androidx.core.content.edit

/** Platform-only bookkeeping, kept apart from user settings. Read off the main thread. */
internal class PlatformState(context: Context) {
  private val prefs by lazy { context.getSharedPreferences("platform_state", Context.MODE_PRIVATE) }

  var lastDeviceFixMillis: Long
    get() = prefs.getLong(KeyLastFix, 0L)
    set(value) = prefs.edit { putLong(KeyLastFix, value) }

  var widgetPreviewKey: String?
    get() = prefs.getString(KeyPreview, null)
    set(value) = prefs.edit { putString(KeyPreview, value) }

  var widgetLocale: String?
    get() = prefs.getString(KeyLocale, null)
    set(value) = prefs.edit { putString(KeyLocale, value) }

  private companion object {
    const val KeyLastFix = "last_device_fix_millis"
    const val KeyPreview = "widget_preview_key"
    const val KeyLocale = "widget_locale"
  }
}
