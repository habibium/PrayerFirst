package com.habibium.prayerfirst.ui.common

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.TextUnit
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.temporal.TemporalAccessor
import java.util.Locale

/** Locale-aware formatters; UI thread only (NumberFormat is not thread-safe). */
@Stable
class AppFormatters(val locale: Locale, val is24Hour: Boolean) {
  private fun pattern(skeleton: String): DateTimeFormatter =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
      .withDecimalStyle(DecimalStyle.of(locale))

  private val timeFormatter = pattern(if (is24Hour) "Hm" else "hma")
  private val amPmFormatter = DateTimeFormatter.ofPattern("a", locale)
  private val fullDateFormatter = pattern("EEEEdMMMM")
  private val longDateFormatter = pattern("EEEEdMMMMy")
  private val dayMonthFormatter = pattern("dMMM")
  private val monthDayFormatter = pattern("dMMMM")
  private val weekdayFormatter = DateTimeFormatter.ofPattern("EEEE", locale)
  private val monthFormatter = pattern("MMMM")
  private val monthYearFormatter = pattern("MMMMy")
  private val shortMonthYearFormatter = pattern("MMMy")
  private val weekdayNarrowFormatter = DateTimeFormatter.ofPattern("EEEEE", locale)
  private val numberFormat = NumberFormat.getIntegerInstance(locale).apply { isGroupingUsed = false }
  private val groupedNumberFormat = NumberFormat.getIntegerInstance(locale)
  private val signedNumberFormat = (NumberFormat.getIntegerInstance(locale) as? java.text.DecimalFormat)
    ?.apply {
      isGroupingUsed = false
      positivePrefix = "+"
    } ?: numberFormat

  fun time(value: TemporalAccessor): String = timeFormatter.format(value)

  /** [time] with the day-period marker (AM/PM) shrunk to [markerSize], for display-size numerals. */
  fun time(value: TemporalAccessor, markerSize: TextUnit): AnnotatedString {
    val text = time(value)
    val marker = if (is24Hour) null else amPmFormatter.format(value)
    val start = marker?.let { text.indexOf(it) } ?: -1
    return buildAnnotatedString {
      append(text)
      if (start >= 0) addStyle(SpanStyle(fontSize = markerSize), start, start + marker!!.length)
    }
  }

  fun fullDate(value: TemporalAccessor): String = fullDateFormatter.format(value)

  fun longDate(value: TemporalAccessor): String = longDateFormatter.format(value)

  fun dayMonth(value: TemporalAccessor): String = dayMonthFormatter.format(value)

  fun monthDay(value: TemporalAccessor): String = monthDayFormatter.format(value)

  fun weekday(value: TemporalAccessor): String = weekdayFormatter.format(value)

  fun month(value: TemporalAccessor): String = monthFormatter.format(value)

  fun monthYear(value: TemporalAccessor): String = monthYearFormatter.format(value)

  fun shortMonthYear(value: TemporalAccessor): String = shortMonthYearFormatter.format(value)

  fun narrowWeekday(value: TemporalAccessor): String = weekdayNarrowFormatter.format(value)

  fun number(value: Number): String = numberFormat.format(value)

  fun groupedNumber(value: Number): String = groupedNumberFormat.format(value)

  fun signedNumber(value: Int): String = if (value == 0) number(0) else signedNumberFormat.format(value)
}

val LocalFormatters = staticCompositionLocalOf<AppFormatters> { error("AppFormatters not provided") }

/** Re-reads the 12/24-hour preference on every resume, since toggling it is not a config change. */
@Composable
fun ProvideFormatters(content: @Composable () -> Unit) {
  val context = LocalContext.current
  val locale = LocalConfiguration.current.locales[0]
  var is24Hour by remember { mutableStateOf(DateFormat.is24HourFormat(context)) }
  LifecycleResumeEffect(context) {
    is24Hour = DateFormat.is24HourFormat(context)
    onPauseOrDispose {}
  }
  val formatters = remember(locale, is24Hour) { AppFormatters(locale, is24Hour) }
  CompositionLocalProvider(LocalFormatters provides formatters, content = content)
}
