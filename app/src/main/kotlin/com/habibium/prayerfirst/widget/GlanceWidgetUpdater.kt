package com.habibium.prayerfirst.widget

import android.content.Context
import android.os.Build
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import com.habibium.prayerfirst.data.SettingsRepository
import com.habibium.prayerfirst.platform.PlatformState
import com.habibium.prayerfirst.platform.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class GlanceWidgetUpdater(
  private val context: Context,
  private val settingsRepository: SettingsRepository,
  private val state: PlatformState,
) : WidgetUpdater {
  private val manager by lazy { GlanceAppWidgetManager(context) }

  override suspend fun updateAll() {
    if (manager.getGlanceIds(NextPrayerWidget::class.java).isNotEmpty()) {
      NextPrayerWidget().updateAll(context)
    }
    refreshPreviewIfChanged()
  }

  /** Generated previews are rate limited (about twice an hour), so only publish when the content changes. */
  private suspend fun refreshPreviewIfChanged() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
    val settings = settingsRepository.current()
    val key = listOf(settings.location?.name, settings.calculationMethod, settings.asrMethod, context.resources.configuration.locales[0])
      .joinToString("|")
    if (withContext(Dispatchers.IO) { state.widgetPreviewKey } == key) return
    val result = manager.setWidgetPreviews(NextPrayerWidgetReceiver::class)
    if (result == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS) {
      withContext(Dispatchers.IO) { state.widgetPreviewKey = key }
    }
  }
}
