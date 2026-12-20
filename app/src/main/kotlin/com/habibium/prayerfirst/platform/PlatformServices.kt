package com.habibium.prayerfirst.platform

import android.content.Context
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.habibium.prayerfirst.data.PrayerRepository
import com.habibium.prayerfirst.data.SettingsRepository
import com.habibium.prayerfirst.data.ThemeMode
import com.habibium.prayerfirst.data.UserSettings
import com.habibium.prayerfirst.platform.geo.CityRepository
import com.habibium.prayerfirst.platform.geo.OfflineGeocodingService
import com.habibium.prayerfirst.platform.location.DeviceLocationService
import com.habibium.prayerfirst.platform.location.LocationRefresher
import com.habibium.prayerfirst.platform.reminder.AlarmReminderScheduler
import com.habibium.prayerfirst.widget.GlanceWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Platform implementations wired into AppContainer. Construction only registers observers. */
class PlatformServices(
  context: Context,
  private val settingsRepository: SettingsRepository,
  prayerRepository: PrayerRepository,
  private val applicationScope: CoroutineScope,
) {
  private val appContext = context.applicationContext
  private val state = PlatformState(appContext)
  private val cities = CityRepository(appContext)
  private val deviceLocation = DeviceLocationService(appContext, cities, state)
  private val locationRefresher = LocationRefresher(deviceLocation, settingsRepository, state)
  private val scheduler: AlarmReminderScheduler

  val locationService: LocationService = deviceLocation
  val geocodingService: GeocodingService = OfflineGeocodingService(cities)
  val widgetUpdater: WidgetUpdater = GlanceWidgetUpdater(appContext, settingsRepository, state)
  val reminderScheduler: ReminderScheduler

  init {
    scheduler = AlarmReminderScheduler(appContext, settingsRepository, prayerRepository, widgetUpdater, applicationScope)
    reminderScheduler = scheduler
    appContext.registerComponentCallbacks(cities)
    observeSettings()
    applicationScope.launch(Dispatchers.Main) { ProcessLifecycleOwner.get().lifecycle.addObserver(AppLifecycle()) }
  }

  @OptIn(FlowPreview::class)
  private fun observeSettings() {
    applicationScope.launch {
      var first = true
      settingsRepository.settings
        .map { it.schedulingRelevant() }
        .distinctUntilChanged()
        .debounce(SettingsDebounceMillis)
        .collect {
          scheduler.rescheduleNow()
          if (!first || localeChangedSinceLastRun()) widgetUpdater.updateAll()
          first = false
        }
    }
  }

  private suspend fun localeChangedSinceLastRun(): Boolean = withContext(Dispatchers.IO) {
    val tag = appContext.resources.configuration.locales.toLanguageTags()
    (state.widgetLocale != tag).also { state.widgetLocale = tag }
  }

  /** Foreground: refresh a stale device location. Background: re-render widgets so countdowns are fresh. */
  private inner class AppLifecycle : DefaultLifecycleObserver {
    override fun onStart(owner: LifecycleOwner) {
      applicationScope.launch { locationRefresher.refreshIfStale() }
    }

    override fun onStop(owner: LifecycleOwner) {
      applicationScope.launch { widgetUpdater.updateAll() }
    }
  }

  private companion object {
    const val SettingsDebounceMillis = 300L
  }
}

/** Settings the alarm and widget depend on; appearance-only fields are normalized away. */
private fun UserSettings.schedulingRelevant(): UserSettings =
  copy(themeMode = ThemeMode.System, useDynamicColor = true, onboardingComplete = false)
