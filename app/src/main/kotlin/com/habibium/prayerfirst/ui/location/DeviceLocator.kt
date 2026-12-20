package com.habibium.prayerfirst.ui.location

import com.habibium.prayerfirst.data.SavedLocation
import com.habibium.prayerfirst.platform.LocationResult
import com.habibium.prayerfirst.platform.LocationService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class LocatorStatus { Idle, Locating, PermissionDenied, Unavailable }

/** Shared "use my location" flow for view models; call [locate] after the permission prompt. */
class DeviceLocator(private val locationService: LocationService, private val scope: CoroutineScope) {
  private val _status = MutableStateFlow(LocatorStatus.Idle)
  val status: StateFlow<LocatorStatus> = _status.asStateFlow()
  private var job: Job? = null

  fun locate(onLocated: suspend (SavedLocation) -> Unit) {
    if (job?.isActive == true) return
    job = scope.launch {
      _status.value = LocatorStatus.Locating
      _status.value = when (val result = locationService.currentLocation()) {
        is LocationResult.Success -> {
          onLocated(result.location)
          LocatorStatus.Idle
        }
        LocationResult.PermissionDenied -> LocatorStatus.PermissionDenied
        LocationResult.Unavailable -> LocatorStatus.Unavailable
      }
    }
  }

  fun onPermissionDenied() {
    _status.value = LocatorStatus.PermissionDenied
  }
}
