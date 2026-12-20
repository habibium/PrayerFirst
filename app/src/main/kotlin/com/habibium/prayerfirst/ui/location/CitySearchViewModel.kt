package com.habibium.prayerfirst.ui.location

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habibium.prayerfirst.data.SavedLocation
import com.habibium.prayerfirst.data.SettingsRepository
import com.habibium.prayerfirst.platform.GeocodingService
import com.habibium.prayerfirst.ui.onboarding.suggestedMethodFor
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.ExperimentalCoroutinesApi

@Immutable
sealed interface SearchResults {
  data object Idle : SearchResults

  data object Searching : SearchResults

  data object Failed : SearchResults

  data class Loaded(val cities: List<SavedLocation>) : SearchResults
}

@Immutable
data class CitySearchUiState(val query: String = "", val results: SearchResults = SearchResults.Idle)

class CitySearchViewModel(
  private val geocodingService: GeocodingService,
  private val settingsRepository: SettingsRepository,
) : ViewModel() {
  private val query = MutableStateFlow("")

  @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
  private val results = query
    .map { it.trim() }
    .distinctUntilChanged()
    .debounce { if (it.isEmpty()) 0L else 300L }
    .flatMapLatest { text ->
      flow {
        if (text.length < 2) {
          emit(SearchResults.Idle)
          return@flow
        }
        emit(SearchResults.Searching)
        val outcome = try {
          SearchResults.Loaded(geocodingService.search(text))
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          SearchResults.Failed
        }
        emit(outcome)
      }
    }

  val uiState: StateFlow<CitySearchUiState> = combine(query, results) { text, found -> CitySearchUiState(text, found) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CitySearchUiState())

  fun onQueryChange(text: String) {
    query.value = text
  }

  /** Onboarding also adopts the method suggested for the new location; Settings keeps the user's. */
  suspend fun choose(location: SavedLocation, adoptSuggestedMethod: Boolean) {
    settingsRepository.update { settings ->
      if (adoptSuggestedMethod) {
        settings.copy(location = location, calculationMethod = suggestedMethodFor(location.zoneId))
      } else {
        settings.copy(location = location)
      }
    }
  }
}
