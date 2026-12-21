package com.habibium.prayerfirst.platform

import android.content.Context
import android.text.format.DateFormat
import androidx.annotation.StringRes
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.core.HijriDate
import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.data.DayPeriod
import java.time.Duration
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.temporal.TemporalAccessor
import java.util.Locale

/** Formatting shared by notifications and the widget; follows the system 12/24 hour setting. */
internal class PlatformFormat(private val context: Context) {
  private val locale: Locale get() = context.resources.configuration.locales[0]

  fun prayerName(prayer: Prayer): String = context.getString(prayerNameRes(prayer))

  fun periodName(period: DayPeriod): String =
    context.getString(period.prayer?.let(::prayerNameRes) ?: R.string.platform_period_last_third)

  fun time(time: TemporalAccessor): String {
    val skeleton = if (DateFormat.is24HourFormat(context)) "Hm" else "hm"
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
      .withDecimalStyle(DecimalStyle.of(locale))
      .format(time)
  }

  fun hijriDate(date: HijriDate): String {
    val month = if (locale.language == "ar") date.hijriMonth.arabicName else date.hijriMonth.transliteration
    return String.format(locale, "%d %s %d", date.day, month, date.year)
  }

  /** Rounded up to the minute so "in 0 min" never shows before the prayer starts. */
  fun relative(until: Duration): String {
    val totalMinutes = (until.toSeconds() + 59) / 60
    val hours = (totalMinutes / 60).toInt()
    val minutes = (totalMinutes % 60).toInt()
    return when {
      totalMinutes <= 0 -> context.getString(R.string.widget_next_now)
      hours == 0 -> context.getString(R.string.widget_next_in_minutes, minutes)
      minutes == 0 -> context.getString(R.string.widget_next_in_hours, hours)
      else -> context.getString(R.string.widget_next_in_hours_minutes, hours, minutes)
    }
  }

  companion object {
    @StringRes
    fun prayerNameRes(prayer: Prayer): Int = when (prayer) {
      Prayer.Fajr -> R.string.platform_prayer_fajr
      Prayer.Sunrise -> R.string.platform_prayer_sunrise
      Prayer.Dhuhr -> R.string.platform_prayer_dhuhr
      Prayer.Asr -> R.string.platform_prayer_asr
      Prayer.Sunset -> R.string.platform_prayer_sunset
      Prayer.Maghrib -> R.string.platform_prayer_maghrib
      Prayer.Isha -> R.string.platform_prayer_isha
      Prayer.Midnight -> R.string.platform_prayer_midnight
    }
  }
}
