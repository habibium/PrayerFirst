package com.habibium.prayerfirst.ui.qibla

import android.hardware.GeomagneticField
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habibium.prayerfirst.core.Qibla
import com.habibium.prayerfirst.data.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@Immutable
sealed interface QiblaUiState {
  data object Loading : QiblaUiState

  data object NoLocation : QiblaUiState

  data class Ready(
    val locationName: String,
    /** Clockwise from true north. */
    val bearingDegrees: Float,
    val distanceKm: Double,
    /** Added to magnetic headings to get true headings. */
    val declinationDegrees: Float,
  ) : QiblaUiState
}

class QiblaViewModel(settingsRepository: SettingsRepository) : ViewModel() {
  val uiState: StateFlow<QiblaUiState> = settingsRepository.settings
    .map { it.location }
    .distinctUntilChanged()
    .map { location ->
      if (location == null) {
        QiblaUiState.NoLocation
      } else {
        val field = GeomagneticField(location.latitude.toFloat(), location.longitude.toFloat(), 0f, System.currentTimeMillis())
        QiblaUiState.Ready(
          locationName = location.name,
          bearingDegrees = Qibla.bearingDegrees(location.coordinates).toFloat(),
          distanceKm = Qibla.distanceKm(location.coordinates),
          declinationDegrees = field.declination,
        )
      }
    }
    .flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QiblaUiState.Loading)
}
