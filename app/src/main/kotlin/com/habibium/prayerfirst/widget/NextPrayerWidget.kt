package com.habibium.prayerfirst.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import com.habibium.prayerfirst.appContainer
import com.habibium.prayerfirst.core.HijriCalendar
import com.habibium.prayerfirst.core.HijriDate
import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.data.LocationSource
import com.habibium.prayerfirst.data.SavedLocation
import com.habibium.prayerfirst.platform.PlatformFormat
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NextPrayerWidget : GlanceAppWidget() {
  override val sizeMode = SizeMode.Responsive(setOf(Line, WideLine, Small, Compact, Wide, Medium, Tall, Split, SplitWide, Large, LargeWide))

  override val previewSizeMode = SizeMode.Responsive(setOf(Tall, Large))

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val state = loadState(context, preview = false)
    provideContent { Content(state) }
  }

  override suspend fun providePreview(context: Context, widgetCategory: Int) {
    val state = loadState(context, preview = true)
    provideContent { Content(state) }
  }

  @Composable
  private fun Content(state: WidgetState) {
    GlanceTheme { NextPrayerContent(state) }
  }

  private suspend fun loadState(context: Context, preview: Boolean): WidgetState =
    withContext(Dispatchers.Default) {
      val container = context.appContainer
      var settings = container.settingsRepository.current()
      if (settings.location == null) {
        if (!preview) return@withContext WidgetState.NoLocation
        settings = settings.copy(location = PreviewLocation)
      }
      val location = checkNotNull(settings.location)
      val now = Instant.now()
      val date = now.atZone(location.zone).toLocalDate()
      val today = container.prayerRepository.timesFor(date, settings)
      val tomorrow = container.prayerRepository.timesFor(date.plusDays(1), settings)
      val model = if (today != null && tomorrow != null) NextPrayerModel.build(today, tomorrow, now) else null
      model ?: return@withContext WidgetState.NoLocation
      val hijri = HijriCalendar.forMoment(now.atZone(location.zone), today?.get(Prayer.Maghrib), settings.hijriAdjustmentDays)
      render(context, location, hijri, model, now)
    }

  private fun render(
    context: Context,
    location: SavedLocation,
    hijri: HijriDate,
    model: NextPrayerModel,
    now: Instant,
  ): WidgetState.Ready {
    val format = PlatformFormat(context)
    return WidgetState.Ready(
      locationName = location.shortName,
      nextName = format.prayerName(model.next),
      nextTime = format.time(model.nextTime),
      countdown = format.relative(Duration.between(now, model.nextTime.toInstant())),
      hijriDate = format.hijriDate(hijri),
      isTomorrow = model.isTomorrow,
      rows = model.schedule.map { (prayer, time) ->
        WidgetState.Row(format.prayerName(prayer), time?.let(format::time) ?: "—", prayer == model.next)
      },
      upcoming = model.following.map { (prayer, time) -> WidgetState.Row(format.prayerName(prayer), format.time(time), isNext = false) },
    )
  }

  companion object {
    // Glance renders the closest size that fits, so each layout must fit its own minimum.
    val Line = DpSize(57.dp, 40.dp)
    val WideLine = DpSize(200.dp, 40.dp)
    val Small = DpSize(57.dp, 64.dp)
    val Compact = DpSize(120.dp, 80.dp)
    val Wide = DpSize(240.dp, 64.dp)
    val Medium = DpSize(130.dp, 110.dp)
    val Tall = DpSize(150.dp, 180.dp)
    val Split = DpSize(260.dp, 120.dp)
    val SplitWide = DpSize(330.dp, 150.dp)
    val Large = DpSize(150.dp, 240.dp)
    val LargeWide = DpSize(260.dp, 240.dp)

    private val PreviewLocation =
      SavedLocation("Makkah", 21.4266, 39.8256, "Asia/Riyadh", LocationSource.Manual)
  }
}

class NextPrayerWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = NextPrayerWidget()
}
