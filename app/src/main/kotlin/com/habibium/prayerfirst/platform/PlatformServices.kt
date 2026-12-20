package com.habibium.prayerfirst.platform

import android.content.Context
import com.habibium.prayerfirst.data.PrayerRepository
import com.habibium.prayerfirst.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope

/** Platform implementations wired into AppContainer; swap the no-ops here. */
class PlatformServices(
  context: Context,
  settingsRepository: SettingsRepository,
  prayerRepository: PrayerRepository,
  applicationScope: CoroutineScope,
) {
  val locationService: LocationService = NoOpLocationService
  val geocodingService: GeocodingService = NoOpGeocodingService
  val reminderScheduler: ReminderScheduler = NoOpReminderScheduler
  val widgetUpdater: WidgetUpdater = NoOpWidgetUpdater
}
