package com.habibium.prayerfirst.platform

import android.content.Intent
import com.habibium.prayerfirst.data.SavedLocation

internal object NoOpLocationService : LocationService {
  override suspend fun currentLocation(): LocationResult = LocationResult.Unavailable
}

internal object NoOpGeocodingService : GeocodingService {
  override suspend fun search(query: String): List<SavedLocation> = emptyList()
}

internal object NoOpReminderScheduler : ReminderScheduler {
  override fun reschedule() = Unit

  override fun canScheduleExactAlarms(): Boolean = true

  override fun exactAlarmSettingsIntent(): Intent? = null
}

internal object NoOpWidgetUpdater : WidgetUpdater {
  override suspend fun updateAll() = Unit
}
