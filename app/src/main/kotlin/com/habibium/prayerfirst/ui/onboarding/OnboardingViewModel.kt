package com.habibium.prayerfirst.ui.onboarding

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.data.SavedLocation
import com.habibium.prayerfirst.data.SettingsRepository
import com.habibium.prayerfirst.platform.LocationService
import com.habibium.prayerfirst.ui.location.DeviceLocator
import com.habibium.prayerfirst.ui.location.LocatorStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class OnboardingUiState(
  val locatorStatus: LocatorStatus = LocatorStatus.Idle,
  val location: SavedLocation? = null,
  val method: CalculationMethod = CalculationMethod.MWL,
  val suggestedMethod: CalculationMethod? = null,
  /** One-shot: a device location was saved and the flow should advance. */
  val locationJustSet: Boolean = false,
)

class OnboardingViewModel(
  private val settingsRepository: SettingsRepository,
  locationService: LocationService,
) : ViewModel() {
  private val locator = DeviceLocator(locationService, viewModelScope)
  private val locationJustSet = MutableStateFlow(false)

  val uiState: StateFlow<OnboardingUiState> =
    combine(settingsRepository.settings, locator.status, locationJustSet) { settings, status, justSet ->
      OnboardingUiState(
        locatorStatus = status,
        location = settings.location,
        method = settings.calculationMethod,
        suggestedMethod = settings.location?.let { suggestedMethodFor(it.zoneId) },
        locationJustSet = justSet,
      )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OnboardingUiState())

  fun useDeviceLocation() {
    locator.locate { location ->
      applyLocation(location)
      locationJustSet.value = true
    }
  }

  fun onPermissionDenied() = locator.onPermissionDenied()

  fun onLocationJustSetHandled() {
    locationJustSet.value = false
  }

  fun selectMethod(method: CalculationMethod) {
    viewModelScope.launch { settingsRepository.update { it.copy(calculationMethod = method) } }
  }

  suspend fun complete() {
    settingsRepository.update { it.copy(onboardingComplete = true) }
  }

  private suspend fun applyLocation(location: SavedLocation) {
    settingsRepository.update { it.copy(location = location, calculationMethod = suggestedMethodFor(location.zoneId)) }
  }
}
