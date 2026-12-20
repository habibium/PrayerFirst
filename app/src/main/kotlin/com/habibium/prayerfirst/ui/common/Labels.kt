package com.habibium.prayerfirst.ui.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.core.HighLatitudeRule
import com.habibium.prayerfirst.core.HijriDate
import com.habibium.prayerfirst.core.IslamicEvent
import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.data.AsrSetting

@get:StringRes
val Prayer.labelRes: Int
  get() = when (this) {
    Prayer.Fajr -> R.string.prayer_fajr
    Prayer.Sunrise -> R.string.prayer_sunrise
    Prayer.Dhuhr -> R.string.prayer_dhuhr
    Prayer.Asr -> R.string.prayer_asr
    Prayer.Sunset -> R.string.prayer_sunset
    Prayer.Maghrib -> R.string.prayer_maghrib
    Prayer.Isha -> R.string.prayer_isha
    Prayer.Midnight -> R.string.prayer_midnight
  }

@get:StringRes
val IslamicEvent.labelRes: Int
  get() = when (this) {
    IslamicEvent.IslamicNewYear -> R.string.event_islamic_new_year
    IslamicEvent.Ashura -> R.string.event_ashura
    IslamicEvent.MawlidAnNabi -> R.string.event_mawlid
    IslamicEvent.IsraMiraj -> R.string.event_isra_miraj
    IslamicEvent.MidShaban -> R.string.event_mid_shaban
    IslamicEvent.RamadanStart -> R.string.event_ramadan_start
    IslamicEvent.LaylatAlQadr -> R.string.event_laylat_al_qadr
    IslamicEvent.EidAlFitr -> R.string.event_eid_al_fitr
    IslamicEvent.DayOfArafah -> R.string.event_day_of_arafah
    IslamicEvent.EidAlAdha -> R.string.event_eid_al_adha
  }

@get:StringRes
val CalculationMethod.nameRes: Int
  get() = when (this) {
    CalculationMethod.MWL -> R.string.method_mwl
    CalculationMethod.ISNA -> R.string.method_isna
    CalculationMethod.Egypt -> R.string.method_egypt
    CalculationMethod.Makkah -> R.string.method_makkah
    CalculationMethod.Karachi -> R.string.method_karachi
    CalculationMethod.Tehran -> R.string.method_tehran
    CalculationMethod.Jafari -> R.string.method_jafari
    CalculationMethod.France -> R.string.method_france
    CalculationMethod.Russia -> R.string.method_russia
    CalculationMethod.Singapore -> R.string.method_singapore
  }

@get:StringRes
val CalculationMethod.regionRes: Int
  get() = when (this) {
    CalculationMethod.MWL -> R.string.method_mwl_region
    CalculationMethod.ISNA -> R.string.method_isna_region
    CalculationMethod.Egypt -> R.string.method_egypt_region
    CalculationMethod.Makkah -> R.string.method_makkah_region
    CalculationMethod.Karachi -> R.string.method_karachi_region
    CalculationMethod.Tehran -> R.string.method_tehran_region
    CalculationMethod.Jafari -> R.string.method_jafari_region
    CalculationMethod.France -> R.string.method_france_region
    CalculationMethod.Russia -> R.string.method_russia_region
    CalculationMethod.Singapore -> R.string.method_singapore_region
  }

@get:StringRes
val AsrSetting.labelRes: Int
  get() = when (this) {
    AsrSetting.Standard -> R.string.asr_standard
    AsrSetting.Hanafi -> R.string.asr_hanafi
    AsrSetting.Both -> R.string.asr_both
  }

@get:StringRes
val AsrSetting.summaryRes: Int
  get() = when (this) {
    AsrSetting.Standard -> R.string.asr_standard_summary
    AsrSetting.Hanafi -> R.string.asr_hanafi_summary
    AsrSetting.Both -> R.string.asr_both_summary
  }

@get:StringRes
val HighLatitudeRule.labelRes: Int
  get() = when (this) {
    HighLatitudeRule.None -> R.string.high_latitude_none
    HighLatitudeRule.NightMiddle -> R.string.high_latitude_night_middle
    HighLatitudeRule.OneSeventh -> R.string.high_latitude_one_seventh
    HighLatitudeRule.AngleBased -> R.string.high_latitude_angle_based
  }

@Composable
fun hijriMonthName(month: Int): String = stringArrayResource(R.array.hijri_months)[month - 1]

@Composable
fun hijriDateText(date: HijriDate): String {
  val formatters = LocalFormatters.current
  return stringResource(
    R.string.hijri_date,
    formatters.number(date.day),
    hijriMonthName(date.month),
    formatters.number(date.year),
  )
}

/** "1 hr 23 min", "23 min" or "1 hr"; [totalMinutes] must be positive. */
@Composable
fun durationText(totalMinutes: Long): String {
  val formatters = LocalFormatters.current
  val hours = (totalMinutes / 60).toInt()
  val minutes = (totalMinutes % 60).toInt()
  val hoursText = pluralStringResource(R.plurals.duration_hours, hours, formatters.number(hours))
  val minutesText = pluralStringResource(R.plurals.duration_minutes, minutes, formatters.number(minutes))
  return when {
    hours == 0 -> minutesText
    minutes == 0 -> hoursText
    else -> stringResource(R.string.duration_hours_minutes, hoursText, minutesText)
  }
}

@Composable
fun countdownText(totalMinutes: Long): String =
  if (totalMinutes <= 0) stringResource(R.string.countdown_now) else stringResource(R.string.countdown_in, durationText(totalMinutes))

@Composable
fun daysUntilText(days: Long): String = when (days) {
  0L -> stringResource(R.string.days_until_today)
  1L -> stringResource(R.string.days_until_tomorrow)
  else -> pluralStringResource(R.plurals.days_until, days.toInt(), LocalFormatters.current.number(days))
}
