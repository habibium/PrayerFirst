package com.habibium.prayerfirst.ui.location

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.appContainer
import com.habibium.prayerfirst.data.LocationSource
import com.habibium.prayerfirst.data.SavedLocation
import com.habibium.prayerfirst.ui.common.EmptyState
import com.habibium.prayerfirst.ui.common.segmentedShapes
import com.habibium.prayerfirst.ui.preview.PreviewTheme
import com.habibium.prayerfirst.ui.preview.ScreenPreviews
import kotlinx.coroutines.launch

@Composable
fun CitySearchScreen(fromOnboarding: Boolean, onBack: () -> Unit, onChosen: () -> Unit) {
  val container = LocalContext.current.appContainer
  val viewModel = viewModel { CitySearchViewModel(container.geocodingService, container.settingsRepository) }
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val textState = rememberTextFieldState()
  val scope = rememberCoroutineScope()
  LaunchedEffect(textState) {
    snapshotFlow { textState.text.toString() }.collect(viewModel::onQueryChange)
  }
  CitySearchContent(
    textState = textState,
    results = state.results,
    onBack = onBack,
    onChoose = { location ->
      scope.launch {
        viewModel.choose(location, adoptSuggestedMethod = fromOnboarding)
        onChosen()
      }
    },
  )
}

@Composable
fun CitySearchContent(
  textState: TextFieldState,
  results: SearchResults,
  onBack: () -> Unit,
  onChoose: (SavedLocation) -> Unit,
) {
  val focusRequester = remember { FocusRequester() }
  val keyboard = LocalSoftwareKeyboardController.current
  LaunchedEffect(Unit) { focusRequester.requestFocus() }

  Scaffold(
    topBar = {
      Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack) {
          Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.action_back))
        }
        TextField(
          state = textState,
          modifier = Modifier.weight(1f).focusRequester(focusRequester),
          placeholder = { Text(stringResource(R.string.search_hint)) },
          leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
          trailingIcon = if (textState.text.isNotEmpty()) {
            {
              IconButton(onClick = { textState.clearText() }) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.action_clear))
              }
            }
          } else {
            null
          },
          lineLimits = TextFieldLineLimits.SingleLine,
          shape = CircleShape,
          colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
          ),
        )
      }
    },
  ) { padding ->
    when (results) {
      SearchResults.Idle -> EmptyState(
        icon = R.drawable.ic_public,
        title = stringResource(R.string.search_idle_title),
        body = stringResource(R.string.search_idle_body),
        modifier = Modifier.padding(padding),
      )
      SearchResults.Searching -> Box(Modifier.fillMaxSize().padding(padding).padding(top = 48.dp), contentAlignment = Alignment.TopCenter) {
        LoadingIndicator(Modifier.size(56.dp))
      }
      SearchResults.Failed -> EmptyState(
        icon = R.drawable.ic_error,
        title = stringResource(R.string.search_failed_title),
        body = stringResource(R.string.search_failed_body),
        modifier = Modifier.padding(padding),
      )
      is SearchResults.Loaded -> if (results.cities.isEmpty()) {
        EmptyState(
          icon = R.drawable.ic_location_off,
          title = stringResource(R.string.search_no_results_title),
          body = stringResource(R.string.search_no_results_body),
          modifier = Modifier.padding(padding),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 16.dp,
            start = 16.dp,
            end = 16.dp,
          ),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          itemsIndexed(results.cities, key = { _, city -> "${city.name}|${city.latitude}|${city.longitude}" }) { index, city ->
            SegmentedListItem(
              onClick = {
                keyboard?.hide()
                onChoose(city)
              },
              shapes = segmentedShapes(index, results.cities.size),
              colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
              modifier = Modifier.widthIn(max = 640.dp).padding(bottom = ListItemDefaults.SegmentedGap),
              leadingContent = { Icon(painterResource(R.drawable.ic_location_on), contentDescription = null) },
              supportingContent = { Text(zoneLabel(city.zoneId)) },
            ) {
              Text(city.name)
            }
          }
        }
      }
    }
  }
}

private fun zoneLabel(zoneId: String): String = zoneId.replace('_', ' ').split('/').joinToString(" · ")

@ScreenPreviews
@Composable
private fun CitySearchPreview() {
  PreviewTheme {
    CitySearchContent(
      textState = rememberTextFieldState("Lon"),
      results = SearchResults.Loaded(
        listOf(
          SavedLocation("London, United Kingdom", 51.5072, -0.1276, "Europe/London", LocationSource.Manual),
          SavedLocation("London, Canada", 42.9849, -81.2453, "America/Toronto", LocationSource.Manual),
          SavedLocation("Londonderry, United Kingdom", 54.9966, -7.3086, "Europe/London", LocationSource.Manual),
        ),
      ),
      onBack = {},
      onChoose = {},
    )
  }
}
