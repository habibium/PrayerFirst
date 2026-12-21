package com.habibium.prayerfirst.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.habibium.prayerfirst.core.AsrMethod
import com.habibium.prayerfirst.data.DayPeriod
import com.habibium.prayerfirst.data.PeriodAlerts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
    actions = remember(viewModel) { TodayActions(viewModel::setAlerts, viewModel::setAsrMethod) },
  )
}

class TodayActions(
  val onAlertsChange: (DayPeriod, PeriodAlerts) -> Unit,
  val onAsrMethodChange: (AsrMethod) -> Unit,
) {
  companion object {
    val None = TodayActions({ _, _ -> }, {})
  }
}

@Composable
fun TodayContent(
  state: TodayUiState,
  onOpenSettings: () -> Unit,
  onSearchCity: () -> Unit,
  actions: TodayActions,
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
      is TodayUiState.Ready -> ReadyContent(state, padding, actions)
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
private fun ReadyContent(state: TodayUiState.Ready, padding: PaddingValues, actions: TodayActions) {
  var openPeriod by rememberSaveable { mutableStateOf<DayPeriod?>(null) }
  val onRowClick = { period: DayPeriod -> openPeriod = period }
  BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
    val count = state.rows.size
    val gaps = ListItemDefaults.SegmentedGap * (count - 1)
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    if (maxWidth >= 720.dp) {
      val rowHeight = ((maxHeight - gaps - 32.dp) / count).coerceIn(MinRowHeight * fontScale, maxOf(MaxRowHeight, MinRowHeight * fontScale))
      val rowsFit = rowHeight * count + gaps + 32.dp <= maxHeight
      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(32.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        BoxWithConstraints(Modifier.weight(1f).widthIn(max = 560.dp)) {
          val ring = (maxWidth - SpotlightPadding * 2 - 16.dp - DatesMinWidth * fontScale).coerceIn(MinRing * fontScale, MaxRing)
          SpotlightCard(state, ring, Modifier.fillMaxWidth())
        }
        PeriodRows(
          state = state,
          rowHeight = rowHeight,
          onRowClick = onRowClick,
          modifier = Modifier
            .weight(1f)
            .widthIn(max = 560.dp)
            .then(if (rowsFit) Modifier else Modifier.verticalScroll(rememberScrollState()))
            .padding(vertical = 16.dp),
        )
      }
    } else {
      val width = (maxWidth - 32.dp).coerceAtMost(560.dp)
      val layout = remember(maxHeight, width, count, fontScale) { fitTodayLayout(maxHeight, width, count, fontScale) }
      Column(
        modifier = Modifier
          .fillMaxSize()
          .then(if (layout.fits) Modifier else Modifier.verticalScroll(rememberScrollState()))
          .padding(horizontal = 16.dp)
          .padding(bottom = BottomPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        SpotlightCard(state, layout.ring, Modifier.widthIn(max = 560.dp).fillMaxWidth())
        if (layout.fits) Spacer(Modifier.weight(1f).heightIn(min = CardGap)) else Spacer(Modifier.height(CardGap))
        PeriodRows(state, layout.rowHeight, onRowClick, Modifier.widthIn(max = 560.dp))
      }
    }
  }
  val open = openPeriod?.let { period -> state.rows.firstOrNull { it.period == period } }
  if (open != null) {
    PeriodSheet(
      row = open,
      asr = state.asr,
      onAlertsChange = actions.onAlertsChange,
      onAsrMethodChange = actions.onAsrMethodChange,
      onDismiss = { openPeriod = null },
    )
  }
}

private val MinRowHeight = 48.dp
private val TightRowHeight = 42.dp
private val MaxRowHeight = 64.dp
private val MinRing = 120.dp
private val MaxRing = 196.dp
private val DatesMinWidth = 140.dp
private val CompactCardHeight = 104.dp
private val CardGap = 12.dp
private val BottomPadding = 8.dp

/** [ring] is null when the spotlight falls back to its compact form. */
internal class TodayLayout(val rowHeight: Dp, val ring: Dp?, val fits: Boolean)

/**
 * Picks the roomiest layout that fits [height] without scrolling: the spotlight with its ring
 * beside the dates, then the compact spotlight. Rows grow into what's left, and scrolling is the
 * last resort. [width] is the spotlight's width, which caps the ring.
 */
internal fun fitTodayLayout(height: Dp, width: Dp, count: Int, fontScale: Float): TodayLayout {
  val gaps = ListItemDefaults.SegmentedGap * (count - 1)
  val avail = height - BottomPadding - gaps - CardGap
  val minRow = MinRowHeight * fontScale
  val maxRow = maxOf(MaxRowHeight, minRow)
  val ringCap = minOf(MaxRing, width - SpotlightPadding * 2 - 16.dp - DatesMinWidth * fontScale)
  for (target in listOf(56.dp * fontScale, 52.dp * fontScale)) {
    val rows = target.coerceIn(minRow, maxRow)
    val ring = minOf(avail - rows * count - SpotlightPadding * 2, ringCap)
    if (ring >= MinRing * fontScale) {
      val rowHeight = ((avail - ring - SpotlightPadding * 2) / count).coerceAtMost(maxRow)
      return TodayLayout(rowHeight, ring, fits = true)
    }
  }
  val compactRow = (avail - CompactCardHeight * fontScale) / count
  if (compactRow >= TightRowHeight * fontScale) return TodayLayout(compactRow.coerceAtMost(maxRow), ring = null, fits = true)
  return TodayLayout(minRow, ring = null, fits = false)
}

@Composable
private fun PeriodRows(state: TodayUiState.Ready, rowHeight: Dp, onRowClick: (DayPeriod) -> Unit, modifier: Modifier = Modifier) {
  Column(modifier, verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
    state.rows.forEachIndexed { index, row ->
      key(row.period) {
        PeriodTimeRow(
          row = row,
          index = index,
          count = state.rows.size,
          height = rowHeight,
          onClick = { onRowClick(row.period) },
        )
      }
    }
  }
}

@ScreenPreviews
@Composable
private fun TodayPreview() {
  PreviewTheme {
    val state = remember { buildTodayState(PreviewData.schedule(), PreviewData.instant(13, 39)) }
    TodayContent(state, onOpenSettings = {}, onSearchCity = {}, actions = TodayActions.None)
  }
}

@ScreenPreviews
@Composable
private fun TodayNoLocationPreview() {
  PreviewTheme {
    TodayContent(TodayUiState.NoLocation, onOpenSettings = {}, onSearchCity = {}, actions = TodayActions.None)
  }
}
