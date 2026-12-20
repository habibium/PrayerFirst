package com.habibium.prayerfirst.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.habibium.prayerfirst.R

@Composable
internal fun NextPrayerContent(state: WidgetState) {
  val context = LocalContext.current
  val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
  var modifier = GlanceModifier
    .fillMaxSize()
    .appWidgetBackground()
    .background(GlanceTheme.colors.widgetBackground)
    .cornerRadius(android.R.dimen.system_app_widget_background_radius)
  if (launch != null) modifier = modifier.clickable(actionStartActivity(launch))

  val size = LocalSize.current
  fun fits(min: DpSize) = size.width >= min.width && size.height >= min.height
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    when (state) {
      WidgetState.NoLocation -> NoLocation(compact = size.height < NextPrayerWidget.Medium.height)
      is WidgetState.Ready -> when {
        fits(NextPrayerWidget.Large) -> Large(state)
        fits(NextPrayerWidget.SplitWide) -> Split(state, wide = true)
        fits(NextPrayerWidget.Split) -> Split(state, wide = false)
        fits(NextPrayerWidget.Tall) -> Tall(state)
        fits(NextPrayerWidget.Medium) -> Medium(state)
        fits(NextPrayerWidget.Wide) -> Wide(state)
        fits(NextPrayerWidget.Compact) -> Compact(state)
        fits(NextPrayerWidget.Small) -> Small(state)
        else -> Line(state, withCountdown = size.width >= NextPrayerWidget.WideLine.width)
      }
    }
  }
}

private fun style(color: ColorProvider, size: Int, weight: FontWeight = FontWeight.Normal, align: TextAlign = TextAlign.Start) =
  TextStyle(color = color, fontSize = size.sp, fontWeight = weight, textAlign = align)

@Composable
private fun NoLocation(compact: Boolean) {
  val context = LocalContext.current
  Column(
    modifier = GlanceModifier.padding(horizontal = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = context.getString(R.string.widget_no_location),
      style = style(GlanceTheme.colors.onSurface, 16, FontWeight.Medium, TextAlign.Center),
      maxLines = if (compact) 1 else 2,
    )
    if (!compact) {
      Spacer(GlanceModifier.height(4.dp))
      Text(
        text = context.getString(R.string.widget_no_location_hint),
        style = style(GlanceTheme.colors.onSurfaceVariant, 13, align = TextAlign.Center),
        maxLines = 2,
      )
    }
  }
}

@Composable
private fun Line(state: WidgetState.Ready, withCountdown: Boolean) {
  Row(
    modifier = GlanceModifier.fillMaxSize().padding(horizontal = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(state.nextName, style = style(GlanceTheme.colors.primary, 14, FontWeight.Medium), maxLines = 1)
    Spacer(GlanceModifier.width(8.dp))
    Text(state.nextTime, style = style(GlanceTheme.colors.onSurface, 16, FontWeight.Medium), maxLines = 1)
    if (withCountdown) {
      Spacer(GlanceModifier.width(8.dp))
      Text(state.countdown, style = style(GlanceTheme.colors.onSurfaceVariant, 14), maxLines = 1)
    }
  }
}

@Composable
private fun Small(state: WidgetState.Ready) {
  Column(
    modifier = GlanceModifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(state.nextName, style = style(GlanceTheme.colors.primary, 14, FontWeight.Medium), maxLines = 1)
    Text(state.nextTime, style = style(GlanceTheme.colors.onSurface, 18, FontWeight.Medium), maxLines = 1)
  }
}

@Composable
private fun Compact(state: WidgetState.Ready) {
  Column(
    modifier = GlanceModifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Hero(state, timeSize = 22, align = TextAlign.Center)
  }
}

@Composable
private fun Wide(state: WidgetState.Ready) {
  Row(
    modifier = GlanceModifier.fillMaxSize().padding(horizontal = 20.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = GlanceModifier.defaultWeight()) {
      Text(state.nextName, style = style(GlanceTheme.colors.primary, 14, FontWeight.Medium), maxLines = 1)
      Text(state.nextTime, style = style(GlanceTheme.colors.onSurface, 22, FontWeight.Medium), maxLines = 1)
    }
    Column(horizontalAlignment = Alignment.End) {
      Text(state.countdown, style = style(GlanceTheme.colors.onSurface, 14, FontWeight.Medium, TextAlign.End), maxLines = 1)
      Text(state.hijriDate, style = style(GlanceTheme.colors.onSurfaceVariant, 12, align = TextAlign.End), maxLines = 1)
    }
  }
}

@Composable
private fun Medium(state: WidgetState.Ready) {
  Column(
    modifier = GlanceModifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Hero(state, timeSize = 24)
    Spacer(GlanceModifier.height(6.dp))
    Text(state.hijriDate, style = style(GlanceTheme.colors.onSurfaceVariant, 12), maxLines = 1)
  }
}

/** Square 2x2: the next prayer on top, the ones after it in a tonal card below. */
@Composable
private fun Tall(state: WidgetState.Ready) {
  Column(modifier = GlanceModifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 12.dp)) {
    Hero(state, timeSize = 30, modifier = GlanceModifier.padding(horizontal = 4.dp))
    Spacer(GlanceModifier.defaultWeight())
    Upcoming(state.upcoming.take(3))
  }
}

/** Wide 3x2 and 4x2: the next prayer beside the ones after it. */
@Composable
private fun Split(state: WidgetState.Ready, wide: Boolean) {
  Row(
    modifier = GlanceModifier.fillMaxSize().padding(horizontal = if (wide) 20.dp else 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = GlanceModifier.defaultWeight()) {
      Hero(state, timeSize = if (wide) 36 else 26)
      Spacer(GlanceModifier.height(4.dp))
      Text(state.hijriDate, style = style(GlanceTheme.colors.onSurfaceVariant, 12), maxLines = 1)
    }
    Spacer(GlanceModifier.width(12.dp))
    Upcoming(
      state.upcoming,
      modifier = GlanceModifier.width(if (wide) 160.dp else 124.dp),
      textSize = if (wide) 14 else 13,
      rowPadding = if (wide) 4.dp else 2.dp,
    )
  }
}

@Composable
private fun Hero(state: WidgetState.Ready, timeSize: Int, modifier: GlanceModifier = GlanceModifier, align: TextAlign = TextAlign.Start) {
  val horizontal = if (align == TextAlign.Center) Alignment.CenterHorizontally else Alignment.Start
  Column(modifier = modifier, horizontalAlignment = horizontal) {
    Text(state.nextName, style = style(GlanceTheme.colors.primary, 14, FontWeight.Medium, align), maxLines = 1)
    Text(state.nextTime, style = style(GlanceTheme.colors.onSurface, timeSize, align = align), maxLines = 1)
    Text(state.countdown, style = style(GlanceTheme.colors.onSurfaceVariant, 13, align = align), maxLines = 1)
  }
}

@Composable
private fun Upcoming(
  rows: List<WidgetState.Row>,
  modifier: GlanceModifier = GlanceModifier.fillMaxWidth(),
  textSize: Int = 13,
  rowPadding: Dp = 2.dp,
) {
  if (rows.isEmpty()) return
  Column(
    modifier = modifier
      .background(GlanceTheme.colors.secondaryContainer)
      .cornerRadius(16.dp)
      .padding(horizontal = 12.dp, vertical = 4.dp),
  ) {
    for (row in rows) {
      Row(modifier = GlanceModifier.fillMaxWidth().padding(vertical = rowPadding), verticalAlignment = Alignment.CenterVertically) {
        Text(row.name, style = style(GlanceTheme.colors.onSecondaryContainer, textSize), maxLines = 1)
        Spacer(GlanceModifier.defaultWeight())
        Text(row.time, style = style(GlanceTheme.colors.onSecondaryContainer, textSize, FontWeight.Medium, TextAlign.End), maxLines = 1)
      }
    }
  }
}

@Composable
private fun Large(state: WidgetState.Ready) {
  val context = LocalContext.current
  Column(modifier = GlanceModifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 14.dp)) {
    Column(modifier = GlanceModifier.fillMaxWidth().padding(horizontal = 8.dp)) {
      Text(state.locationName, style = style(GlanceTheme.colors.onSurface, 16, FontWeight.Medium), maxLines = 1)
      val subtitle = if (state.isTomorrow) {
        "${context.getString(R.string.widget_tomorrow)} · ${state.hijriDate}"
      } else {
        state.hijriDate
      }
      Text(subtitle, style = style(GlanceTheme.colors.onSurfaceVariant, 12), maxLines = 1)
    }
    Spacer(GlanceModifier.defaultWeight())
    for (row in state.rows) {
      PrayerRow(row, if (row.isNext) state.countdown else null)
    }
    Spacer(GlanceModifier.defaultWeight())
  }
}

@Composable
private fun PrayerRow(row: WidgetState.Row, countdown: String?) {
  val content = if (row.isNext) GlanceTheme.colors.onPrimaryContainer else GlanceTheme.colors.onSurface
  val weight = if (row.isNext) FontWeight.Medium else FontWeight.Normal
  var modifier = GlanceModifier.fillMaxWidth()
  if (row.isNext) modifier = modifier.background(GlanceTheme.colors.primaryContainer).cornerRadius(16.dp)
  Row(modifier = modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
    // The countdown sits under the name so the row still fits a two-column-wide widget.
    Column(modifier = GlanceModifier.defaultWeight()) {
      Text(row.name, style = style(content, 14, weight), maxLines = 1)
      if (countdown != null) Text(countdown, style = style(content, 12), maxLines = 1)
    }
    Text(row.time, style = style(content, 14, weight, TextAlign.End), maxLines = 1)
  }
}
