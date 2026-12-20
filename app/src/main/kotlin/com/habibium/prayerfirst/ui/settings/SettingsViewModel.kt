package com.habibium.prayerfirst.ui.settings

import android.content.Intent
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habibium.prayerfirst.core.HijriCalendar
import com.habibium.prayerfirst.core.HijriDate
import com.habibium.prayerfirst.data.SettingsRepository
import com.habibium.prayerfirst.data.UserSettings
import com.habibium.prayerfirst.platform.LocationService
import com.habibium.prayerfirst.platform.ReminderScheduler
import com.habibium.prayerfirst.ui.location.DeviceLocator
import com.habibium.prayerfirst.ui.location.LocatorStatus
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class SettingsUiState(
  val settings: UserSettings,
  val locatorStatus: LocatorStatus,
  /** Today's Hijri date under the current adjustment, for the live preview. */
  val todayHijri: HijriDate,
)

class SettingsViewModel(
  private val settingsRepository: SettingsRepository,
  locationService: LocationService,
  private val reminderScheduler: ReminderScheduler,
  private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
  private val locator = DeviceLocator(locationService, viewModelScope)

  private val todayHijri = settingsRepository.settings
    .map { (it.location?.zone ?: clock.zone) to it.hijriAdjustmentDays }
    .distinctUntilChanged()
    .map { (zone, adjustment) -> HijriCalendar.fromGregorian(LocalDate.now(clock.withZone(zone)), adjustment) }
    .flowOn(Dispatchers.Default)

  val uiState: StateFlow<SettingsUiState?> =
    combine(settingsRepository.settings, locator.status, todayHijri) { settings, status, hijri ->
      SettingsUiState(settings, status, hijri)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

  fun update(transform: (UserSettings) -> UserSettings) {
    viewModelScope.launch { settingsRepository.update(transform) }
  }

  fun useDeviceLocation() {
    locator.locate { location -> settingsRepository.update { it.copy(location = location) } }
  }

  fun onLocationPermissionDenied() = locator.onPermissionDenied()

  fun canScheduleExactAlarms(): Boolean = reminderScheduler.canScheduleExactAlarms()

  fun exactAlarmSettingsIntent(): Intent? = reminderScheduler.exactAlarmSettingsIntent()
}
