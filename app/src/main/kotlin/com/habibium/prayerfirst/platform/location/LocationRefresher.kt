package com.habibium.prayerfirst.platform.location

import com.habibium.prayerfirst.data.LocationSource
import com.habibium.prayerfirst.data.SavedLocation
import com.habibium.prayerfirst.data.SettingsRepository
import com.habibium.prayerfirst.platform.LocationResult
import com.habibium.prayerfirst.platform.PlatformState
import com.habibium.prayerfirst.platform.geo.CityDatabase
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Quietly refreshes a device-sourced location, meant to run when the app comes to the foreground. */
internal class LocationRefresher(
  private val locationService: DeviceLocationService,
  private val settingsRepository: SettingsRepository,
  private val state: PlatformState,
  private val clock: () -> Long = System::currentTimeMillis,
) {
  private val running = AtomicBoolean(false)

  suspend fun refreshIfStale() {
    if (!running.compareAndSet(false, true)) return
    try {
      refresh()
    } finally {
      running.set(false)
    }
  }

  private suspend fun refresh() {
    val saved = settingsRepository.current().location ?: return
    if (saved.source != LocationSource.Device || !locationService.hasPermission()) return
    val lastFix = withContext(Dispatchers.IO) { state.lastDeviceFixMillis }
    if (clock() - lastFix < RefreshAfterMillis) return
    val fresh = (locationService.currentLocation() as? LocationResult.Success)?.location ?: return
    settingsRepository.update { current ->
      val location = current.location
      if (location?.source == LocationSource.Device && shouldReplace(location, fresh)) {
        current.copy(location = fresh)
      } else {
        current
      }
    }
  }

  companion object {
    const val RefreshAfterMillis = 6 * 60 * 60 * 1000L
    private const val MovedKm = 5.0

    fun shouldReplace(old: SavedLocation, new: SavedLocation): Boolean =
      old.zoneId != new.zoneId ||
        CityDatabase.haversineKm(old.latitude, old.longitude, new.latitude, new.longitude) > MovedKm
  }
}
