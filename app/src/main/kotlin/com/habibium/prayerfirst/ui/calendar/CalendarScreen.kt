package com.habibium.prayerfirst.ui.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.appContainer
import com.habibium.prayerfirst.core.HijriDate
import com.habibium.prayerfirst.core.HijriMonth
import com.habibium.prayerfirst.core.IslamicEvent
import com.habibium.prayerfirst.platform.bidiIsolated
import com.habibium.prayerfirst.ui.common.LocalFormatters
import com.habibium.prayerfirst.ui.common.SectionTitle
import com.habibium.prayerfirst.ui.common.daysUntilText
import com.habibium.prayerfirst.ui.common.hijriDateText
import com.habibium.prayerfirst.ui.common.hijriMonthName
import com.habibium.prayerfirst.ui.common.labelRes
import com.habibium.prayerfirst.ui.common.segmentedShapes
import com.habibium.prayerfirst.ui.preview.PreviewData
import com.habibium.prayerfirst.ui.preview.PreviewTheme
import com.habibium.prayerfirst.ui.preview.ScreenPreviews
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.WeekFields
import kotlinx.coroutines.launch

private const val PageCount = 2401
private const val CenterPage = PageCount / 2

@Composable
fun CalendarScreen() {
  val container = LocalContext.current.appContainer
  val viewModel = viewModel { CalendarViewModel(container.settingsRepository, container.prayerRepository) }
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val selected by viewModel.selectedDay.collectAsStateWithLifecycle()
  val locale = LocalFormatters.current.locale
  val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }

  CalendarScaffold { padding ->
    when (val current = state) {
      CalendarUiState.Loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
        LoadingIndicator(Modifier.size(64.dp))
      }
      is CalendarUiState.Ready -> CalendarContent(
        state = current,
        firstDayOfWeek = firstDayOfWeek,
        monthFor = { offset -> viewModel.month(current, offset, firstDayOfWeek) },
        onDayClick = viewModel::selectDay,
        contentPadding = padding,
      )
    }
  }
  selected?.let { DaySheet(it, onDismiss = viewModel::dismissDay) }
}

@Composable
private fun CalendarScaffold(content: @Composable (PaddingValues) -> Unit) {
  Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_calendar)) }) }, content = content)
}

@Composable
fun CalendarContent(
  state: CalendarUiState.Ready,
  firstDayOfWeek: DayOfWeek,
  monthFor: (Int) -> CalendarMonth,
  onDayClick: (CalendarDay) -> Unit,
  contentPadding: PaddingValues,
) {
  val pagerState = rememberPagerState(initialPage = CenterPage) { PageCount }
  val visibleMonth = monthFor(pagerState.currentPage - CenterPage)

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      top = contentPadding.calculateTopPadding(),
      bottom = contentPadding.calculateBottomPadding() + 24.dp,
    ),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item(key = "header") {
      MonthHeader(visibleMonth, pagerState, Modifier.widthIn(max = 640.dp).padding(horizontal = 16.dp))
    }
    item(key = "weekdays") {
      WeekdayHeader(firstDayOfWeek, Modifier.widthIn(max = 640.dp).padding(horizontal = 12.dp, vertical = 8.dp))
    }
    item(key = "pager") {
      HorizontalPager(
        state = pagerState,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().height(CalendarCellHeight * CalendarRows),
        beyondViewportPageCount = 0,
        key = { it },
      ) { page ->
        MonthGrid(monthFor(page - CenterPage), onDayClick, Modifier.padding(horizontal = 12.dp))
      }
    }
    val monthEvents = visibleMonth.eventDays
    item(key = "monthTitle") {
      SectionTitle(stringResource(R.string.calendar_this_month), Modifier.widthIn(max = 640.dp).fillMaxWidth())
    }
    if (monthEvents.isEmpty()) {
      item(key = "monthEmpty") {
        Text(
          text = stringResource(R.string.calendar_no_events_month),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 20.dp),
        )
      }
    } else {
      itemsIndexed(monthEvents, key = { _, day -> "month-${day.hijri}" }) { index, day ->
        EventRow(
          event = day.events.first(),
          supporting = hijriDateText(day.hijri) + " · " + LocalFormatters.current.dayMonth(day.gregorian),
          trailing = null,
          index = index,
          count = monthEvents.size,
          onClick = { onDayClick(day) },
        )
      }
    }
    item(key = "upcomingTitle") {
      SectionTitle(stringResource(R.string.calendar_upcoming), Modifier.widthIn(max = 640.dp).fillMaxWidth())
    }
    itemsIndexed(state.upcoming, key = { _, event -> "upcoming-${event.event}-${event.date}" }) { index, upcoming ->
      EventRow(
        event = upcoming.event,
        supporting = hijriDateText(upcoming.hijri) + " · " + LocalFormatters.current.dayMonth(upcoming.date),
        trailing = daysUntilText(upcoming.daysUntil),
        index = index,
        count = state.upcoming.size,
        onClick = null,
      )
    }
  }
}

@Composable
private fun MonthHeader(month: CalendarMonth, pagerState: PagerState, modifier: Modifier = Modifier) {
  val scope = rememberCoroutineScope()
  val formatters = LocalFormatters.current
  val hijriMonth = HijriMonth.of(month.month)
  val localName = hijriMonthName(month.month)
  val localTitle = stringResource(R.string.calendar_month_title, localName, formatters.number(month.year))
  val title = if (localName == hijriMonth.arabicName) {
    localTitle
  } else {
    stringResource(R.string.calendar_month_title_bilingual, hijriMonth.arabicName.bidiIsolated(), localTitle.bidiIsolated())
  }
  val first = month.firstGregorian
  val last = month.lastGregorian
  val span = when {
    first.month == last.month -> formatters.monthYear(first)
    first.year == last.year -> stringResource(R.string.calendar_gregorian_span, formatters.month(first), formatters.monthYear(last))
    else -> stringResource(R.string.calendar_gregorian_span, formatters.monthYear(first), formatters.monthYear(last))
  }

  Column(modifier.fillMaxWidth()) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      FilledTonalIconButton(onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } }) {
        Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = stringResource(R.string.calendar_previous_month))
      }
      Column(Modifier.weight(1f).padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = title,
          style = MaterialTheme.typography.headlineSmall,
          textAlign = TextAlign.Center,
          modifier = Modifier.semantics { heading() },
        )
        Text(
          text = span,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
      FilledTonalIconButton(onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } }) {
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = stringResource(R.string.calendar_next_month))
      }
    }
    AnimatedVisibility(
      visible = pagerState.currentPage != CenterPage,
      modifier = Modifier.align(Alignment.CenterHorizontally),
      enter = fadeIn() + scaleIn(),
      exit = fadeOut() + scaleOut(),
    ) {
      TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(CenterPage) } }) {
        Icon(painterResource(R.drawable.ic_today), contentDescription = null, modifier = Modifier.size(18.dp))
        Text(stringResource(R.string.calendar_go_to_today), modifier = Modifier.padding(start = 8.dp))
      }
    }
  }
}

@Composable
private fun EventRow(
  event: IslamicEvent,
  supporting: String,
  trailing: String?,
  index: Int,
  count: Int,
  onClick: (() -> Unit)?,
) {
  val modifier = Modifier
    .widthIn(max = 640.dp)
    .fillMaxWidth()
    .padding(horizontal = 16.dp)
    .padding(bottom = ListItemDefaults.SegmentedGap)
  val colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
  val leading: @Composable () -> Unit = {
    Icon(painterResource(R.drawable.ic_star_filled), contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
  }
  val trailingContent: (@Composable () -> Unit)? = trailing?.let {
    { Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
  }
  if (onClick != null) {
    SegmentedListItem(
      onClick = onClick,
      shapes = segmentedShapes(index, count),
      colors = colors,
      modifier = modifier,
      leadingContent = leading,
      supportingContent = { Text(supporting) },
      trailingContent = trailingContent,
    ) { Text(stringResource(event.labelRes)) }
  } else {
    SegmentedListItem(
      shapes = segmentedShapes(index, count),
      colors = colors,
      modifier = modifier.semantics(mergeDescendants = true) {},
      leadingContent = leading,
      supportingContent = { Text(supporting) },
      trailingContent = trailingContent,
    ) { Text(stringResource(event.labelRes)) }
  }
}

@ScreenPreviews
@Composable
private fun CalendarPreview() {
  PreviewTheme {
    val state = CalendarUiState.Ready(
      today = PreviewData.date,
      todayHijri = PreviewData.hijriDate,
      adjustmentDays = 0,
      upcoming = listOf(
        UpcomingEvent(IslamicEvent.IsraMiraj, HijriDate(1448, 7, 27), PreviewData.date.plusDays(17), 17),
        UpcomingEvent(IslamicEvent.MidShaban, HijriDate(1448, 8, 15), PreviewData.date.plusDays(35), 35),
        UpcomingEvent(IslamicEvent.RamadanStart, HijriDate(1448, 9, 1), PreviewData.date.plusDays(50), 50),
      ),
    )
    val firstDay = WeekFields.of(LocalFormatters.current.locale).firstDayOfWeek
    CalendarScaffold { padding ->
      CalendarContent(state, firstDay, monthFor = { previewMonth(firstDay) }, onDayClick = {}, contentPadding = padding)
    }
  }
}

private fun previewMonth(firstDay: DayOfWeek): CalendarMonth {
  val first = LocalDate.of(2026, 12, 11)
  val days = (1..30).map { day ->
    val hijri = HijriDate(1448, 7, day)
    val gregorian = first.plusDays(day - 1L)
    CalendarDay(hijri, gregorian, if (day == 27) listOf(IslamicEvent.IsraMiraj) else emptyList(), gregorian == PreviewData.date)
  }
  return CalendarMonth(1448, 7, Math.floorMod(first.dayOfWeek.value - firstDay.value, 7), days)
}
