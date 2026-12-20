package com.habibium.prayerfirst.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.appContainer
import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.ui.common.EmptyState
import com.habibium.prayerfirst.ui.common.LocalFormatters
import com.habibium.prayerfirst.ui.common.hijriDateText
import com.habibium.prayerfirst.ui.preview.PreviewData
import com.habibium.prayerfirst.ui.preview.PreviewTheme
import com.habibium.prayerfirst.ui.preview.ScreenPreviews

@Composable
fun TodayScreen(onOpenSettings: () -> Unit, onSearchCity: () -> Unit) {
  val container = LocalContext.current.appContainer
  val viewModel = viewModel { TodayViewModel(container.prayerRepository, container.settingsRepository) }
  // RESUMED so the minute ticker stops as soon as anything covers the screen.
  val state by viewModel.uiState.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
  TodayContent(
    state = state,
    onOpenSettings = onOpenSettings,
    onSearchCity = onSearchCity,
    onNotificationChange = viewModel::setNotificationEnabled,
  )
}

@Composable
fun TodayContent(
  state: TodayUiState,
  onOpenSettings: () -> Unit,
  onSearchCity: () -> Unit,
  onNotificationChange: (Prayer, Boolean) -> Unit,
) {
  val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = {
      TopAppBar(
        title = {
          if (state is TodayUiState.Ready) LocationTitle(state.locationName, onClick = onOpenSettings)
        },
        actions = {
          IconButton(onClick = onOpenSettings) {
            Icon(painterResource(R.drawable.ic_settings), contentDescription = stringResource(R.string.settings_title))
          }
        },
        scrollBehavior = scrollBehavior,
      )
    },
  ) { padding ->
    when (state) {
      TodayUiState.Loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
        LoadingIndicator(Modifier.size(64.dp))
      }
      TodayUiState.NoLocation -> EmptyState(
        icon = R.drawable.ic_location_off,
        title = stringResource(R.string.today_no_location_title),
        body = stringResource(R.string.today_no_location_body),
        modifier = Modifier.padding(padding),
      ) {
        Button(onClick = onSearchCity) { Text(stringResource(R.string.action_search_city)) }
      }
      is TodayUiState.Ready -> ReadyContent(state, padding, onNotificationChange)
    }
  }
}

@Composable
private fun LocationTitle(name: String, onClick: () -> Unit) {
  TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 12.dp)) {
    Icon(painterResource(R.drawable.ic_location_on_filled), contentDescription = null, modifier = Modifier.size(20.dp))
    Spacer(Modifier.width(8.dp))
    Text(
      text = name,
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun ReadyContent(state: TodayUiState.Ready, padding: PaddingValues, onNotificationChange: (Prayer, Boolean) -> Unit) {
  BoxWithConstraints(Modifier.fillMaxSize()) {
    val wide = maxWidth >= 720.dp
    if (wide) {
      Row(
        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(32.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
          DateHeader(state)
          Spacer(Modifier.height(24.dp))
          PrayerHero(state.next, state.progress)
        }
        LazyColumn(
          modifier = Modifier.weight(1f).widthIn(max = 560.dp),
          contentPadding = PaddingValues(vertical = 16.dp),
        ) {
          prayerRows(state, onNotificationChange)
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
          top = padding.calculateTopPadding() + 8.dp,
          bottom = padding.calculateBottomPadding() + 24.dp,
          start = 16.dp,
          end = 16.dp,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        item(key = "header", contentType = "header") { DateHeader(state) }
        item(key = "hero", contentType = "hero") {
          PrayerHero(state.next, state.progress, Modifier.padding(vertical = 24.dp))
        }
        prayerRows(state, onNotificationChange)
      }
    }
  }
}

private fun LazyListScope.prayerRows(state: TodayUiState.Ready, onNotificationChange: (Prayer, Boolean) -> Unit) {
  itemsIndexed(state.rows, key = { _, row -> row.prayer }, contentType = { _, _ -> "prayer" }) { index, row ->
    PrayerTimeRow(
      row = row,
      index = index,
      count = state.rows.size,
      onNotificationChange = onNotificationChange,
      modifier = Modifier
        .widthIn(max = 560.dp)
        .padding(bottom = ListItemDefaults.SegmentedGap)
        .animateItem(),
    )
  }
}

@Composable
private fun DateHeader(state: TodayUiState.Ready) {
  val formatters = LocalFormatters.current
  Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
    Text(
      text = formatters.fullDate(state.date),
      style = MaterialTheme.typography.headlineSmall,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = hijriDateText(state.hijriDate),
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

@ScreenPreviews
@Composable
private fun TodayPreview() {
  PreviewTheme {
    val state = remember { buildTodayState(PreviewData.schedule(), PreviewData.instant(13, 39)) }
    TodayContent(state, onOpenSettings = {}, onSearchCity = {}, onNotificationChange = { _, _ -> })
  }
}

@ScreenPreviews
@Composable
private fun TodayNoLocationPreview() {
  PreviewTheme {
    TodayContent(TodayUiState.NoLocation, onOpenSettings = {}, onSearchCity = {}, onNotificationChange = { _, _ -> })
  }
}
