package com.habibium.prayerfirst

import android.content.Context
import com.habibium.prayerfirst.data.PrayerRepository
import com.habibium.prayerfirst.data.SettingsRepository
import com.habibium.prayerfirst.data.settingsDataStore
import com.habibium.prayerfirst.platform.GeocodingService
import com.habibium.prayerfirst.platform.LocationService
import com.habibium.prayerfirst.platform.PlatformServices
import com.habibium.prayerfirst.platform.ReminderScheduler
import com.habibium.prayerfirst.platform.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency graph; one instance per process, owned by [PrayerFirstApplication]. */
class AppContainer(context: Context) {
  private val appContext = context.applicationContext

  val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  val settingsRepository = SettingsRepository(appContext.settingsDataStore)
  val prayerRepository = PrayerRepository(settingsRepository)

  private val platform by lazy {
    PlatformServices(appContext, settingsRepository, prayerRepository, applicationScope)
  }
  val locationService: LocationService get() = platform.locationService
  val geocodingService: GeocodingService get() = platform.geocodingService
  val reminderScheduler: ReminderScheduler get() = platform.reminderScheduler
  val widgetUpdater: WidgetUpdater get() = platform.widgetUpdater
}

val Context.appContainer: AppContainer
  get() = (applicationContext as PrayerFirstApplication).container
