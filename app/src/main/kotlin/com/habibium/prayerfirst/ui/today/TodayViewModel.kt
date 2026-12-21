package com.habibium.prayerfirst.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habibium.prayerfirst.core.AsrMethod
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.data.methodOverridesWith
import com.habibium.prayerfirst.data.DayPeriod
import com.habibium.prayerfirst.data.PeriodAlerts
import com.habibium.prayerfirst.data.PrayerRepository
import com.habibium.prayerfirst.data.SettingsRepository
import com.habibium.prayerfirst.ui.common.minuteTicks
import java.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TodayViewModel(
  prayerRepository: PrayerRepository,
  private val settingsRepository: SettingsRepository,
  clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

  val uiState: StateFlow<TodayUiState> =
    combine(prayerRepository.todaySchedule, minuteTicks(clock)) { schedule, now ->
      if (schedule == null) TodayUiState.NoLocation else buildTodayState(schedule, now)
    }
      .flowOn(Dispatchers.Default)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState.Loading)

  fun setAlerts(period: DayPeriod, alerts: PeriodAlerts) {
    viewModelScope.launch { settingsRepository.update { it.copy(alerts = it.alerts + (period to alerts)) } }
  }

  fun setMethodOverride(prayer: Prayer, method: CalculationMethod?) {
    viewModelScope.launch {
      settingsRepository.update { it.copy(methodOverrides = methodOverridesWith(it, prayer, method)) }
    }
  }

  fun setAsrMethod(method: AsrMethod) {
    viewModelScope.launch { settingsRepository.update { it.copy(asrMethod = method) } }
  }
}
