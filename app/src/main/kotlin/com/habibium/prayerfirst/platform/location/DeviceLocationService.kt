package com.habibium.prayerfirst.platform.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import com.habibium.prayerfirst.data.LocationSource
import com.habibium.prayerfirst.data.SavedLocation
import com.habibium.prayerfirst.platform.LocationResult
import com.habibium.prayerfirst.platform.LocationService
import com.habibium.prayerfirst.platform.PlatformState
import com.habibium.prayerfirst.platform.geo.CityNames
import com.habibium.prayerfirst.platform.geo.CityRepository
import com.habibium.prayerfirst.platform.geo.toSavedLocation
import java.time.ZoneId
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Coarse, one-shot device location; no Play Services, no continuous updates. */
internal class DeviceLocationService(
  private val context: Context,
  private val cities: CityRepository,
  private val state: PlatformState,
) : LocationService {
  private val locationManager = context.getSystemService(LocationManager::class.java)

  fun hasPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED

  override suspend fun currentLocation(): LocationResult {
    if (!hasPermission()) return LocationResult.PermissionDenied
    val manager = locationManager ?: return LocationResult.Unavailable
    val fix = try {
      freshLastKnown(manager) ?: requestFix(manager) ?: freshestLastKnown(manager)
    } catch (_: SecurityException) {
      return LocationResult.PermissionDenied
    } ?: return LocationResult.Unavailable
    withContext(Dispatchers.IO) { state.lastDeviceFixMillis = System.currentTimeMillis() }
    return LocationResult.Success(fix.toSavedLocation())
  }

  private suspend fun Location.toSavedLocation(): SavedLocation {
    val zoneId = ZoneId.systemDefault().id
    val city = cities.database().nearest(latitude, longitude)
    return if (city != null) {
      val locale = Locale.getDefault()
      city.toSavedLocation(CityNames.displayName(city, locale), CityNames.localName(city, locale), zoneId, LocationSource.Device)
        .copy(latitude = latitude, longitude = longitude)
    } else {
      SavedLocation(
        name = String.format(Locale.getDefault(), "%.3f, %.3f", latitude, longitude),
        latitude = latitude,
        longitude = longitude,
        zoneId = zoneId,
        source = LocationSource.Device,
      )
    }
  }

  private fun enabledProviders(manager: LocationManager): List<String> =
    listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
      .filter { manager.hasProvider(it) && manager.isProviderEnabled(it) }

  @RequiresPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
  private fun freshestLastKnown(manager: LocationManager): Location? =
    manager.allProviders
      .mapNotNull { manager.getLastKnownLocation(it) }
      .maxByOrNull { it.elapsedRealtimeNanos }

  @RequiresPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
  private fun freshLastKnown(manager: LocationManager): Location? =
    freshestLastKnown(manager)?.takeIf { it.ageMillis() <= ReuseFixWithinMillis }

  @RequiresPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
  private suspend fun requestFix(manager: LocationManager): Location? {
    val provider = enabledProviders(manager).firstOrNull() ?: return null
    return withTimeoutOrNull(FixTimeoutMillis) {
      suspendCancellableCoroutine { continuation ->
        val signal = CancellationSignal()
        continuation.invokeOnCancellation { signal.cancel() }
        manager.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(context)) { location ->
          if (continuation.isActive) continuation.resume(location)
        }
      }
    }
  }

  private fun Location.ageMillis(): Long =
    (SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos) / 1_000_000

  private companion object {
    const val FixTimeoutMillis = 15_000L
    const val ReuseFixWithinMillis = 2 * 60_000L
  }
}
