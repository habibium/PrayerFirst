package com.habibium.prayerfirst.platform

import com.habibium.prayerfirst.data.SavedLocation

sealed interface LocationResult {
  data class Success(val location: SavedLocation) : LocationResult

  data object PermissionDenied : LocationResult

  data object Unavailable : LocationResult
}

interface LocationService {
  suspend fun currentLocation(): LocationResult
}
