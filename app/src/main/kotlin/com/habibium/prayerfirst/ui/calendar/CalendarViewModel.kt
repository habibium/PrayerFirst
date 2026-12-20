package com.habibium.prayerfirst.ui.calendar

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habibium.prayerfirst.core.HijriCalendar
import com.habibium.prayerfirst.core.HijriDate
import com.habibium.prayerfirst.data.PrayerRepository
import com.habibium.prayerfirst.data.SettingsRepository
import com.habibium.prayerfirst.data.UserSettings
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
sealed interface CalendarUiState {
  data object Loading : CalendarUiState

  data class Ready(
    val today: LocalDate,
    val todayHijri: HijriDate,
    val adjustmentDays: Int,
    val upcoming: List<UpcomingEvent>,
  ) : CalendarUiState
}

private data class CalendarInputs(val zone: ZoneId, val adjustmentDays: Int, val today: LocalDate)

class CalendarViewModel(
  private val settingsRepository: SettingsRepository,
  private val prayerRepository: PrayerRepository,
  private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

  val uiState: StateFlow<CalendarUiState> = settingsRepository.settings
    .map { settings ->
      val zone = settings.location?.zone ?: clock.zone
      CalendarInputs(zone, settings.hijriAdjustmentDays, LocalDate.now(clock.withZone(zone)))
    }
    .distinctUntilChanged()
    .map { inputs ->
      CalendarUiState.Ready(
        today = inputs.today,
        todayHijri = HijriCalendar.fromGregorian(inputs.today, inputs.adjustmentDays),
        adjustmentDays = inputs.adjustmentDays,
        upcoming = upcomingEvents(inputs.today, inputs.adjustmentDays, limit = UpcomingLimit),
      )
    }
    .flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarUiState.Loading)

  private val _selectedDay = MutableStateFlow<DayDetails?>(null)
  val selectedDay: StateFlow<DayDetails?> = _selectedDay.asStateFlow()

  private val monthCache = HashMap<MonthKey, CalendarMonth>()

  /** Pure and cheap, but memoised so paging back and forth does not rebuild grids. */
  fun month(state: CalendarUiState.Ready, offset: Int, firstDayOfWeek: DayOfWeek): CalendarMonth {
    val (year, month) = shiftMonth(state.todayHijri, offset)
    val key = MonthKey(year, month, state.adjustmentDays, state.today, firstDayOfWeek)
    return monthCache.getOrPut(key) { buildCalendarMonth(year, month, state.adjustmentDays, state.today, firstDayOfWeek) }
  }

  fun selectDay(day: CalendarDay) {
    viewModelScope.launch {
      val settings: UserSettings = settingsRepository.current()
      val (times, hanafiAsr) = withContext(Dispatchers.Default) {
        prayerRepository.timesFor(day.gregorian, settings) to prayerRepository.hanafiAsrFor(day.gregorian, settings)
      }
      _selectedDay.value = DayDetails(day.gregorian, day.hijri, day.events, times, hanafiAsr)
    }
  }

  fun dismissDay() {
    _selectedDay.value = null
  }

  private data class MonthKey(val year: Int, val month: Int, val adjustment: Int, val today: LocalDate, val firstDay: DayOfWeek)

  companion object {
    const val UpcomingLimit = 6
  }
}
