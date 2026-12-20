package com.habibium.prayerfirst.core

import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * Umm al-Qura based Hijri calendar. `adjustmentDays` (-2..2) is the user's moon-sighting
 * correction: the Hijri date shown for a Gregorian date is that of `date + adjustmentDays`.
 * Outside Umm al-Qura's range (1300–1600 AH) the tabular Islamic calendar is used.
 */
object HijriCalendar {
  private val ummAlQura: UmmAlQura? = runCatching { UmmAlQura() }.getOrNull()

  private val eventsByDay: Map<Int, List<IslamicEvent>> =
    IslamicEvent.entries.groupBy { it.month * 100 + it.day }

  fun fromGregorian(date: LocalDate, adjustmentDays: Int = 0): HijriDate {
    val shifted = date.plusDays(adjustmentDays.toLong())
    val epochDay = shifted.toEpochDay()
    val uq = ummAlQura
    if (uq == null || epochDay !in uq.epochDays) return TabularHijri.fromEpochDay(epochDay)
    val h = HijrahDate.from(shifted)
    return HijriDate(h.get(ChronoField.YEAR), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.DAY_OF_MONTH))
  }

  fun toGregorian(hijri: HijriDate, adjustmentDays: Int = 0): LocalDate {
    require(hijri.month in 1..12 && hijri.day in 1..lengthOfMonth(hijri.year, hijri.month)) {
      "Invalid Hijri date $hijri"
    }
    val uq = ummAlQura
    val date = if (uq != null && hijri.year in uq.years) {
      LocalDate.from(uq.chronology.date(hijri.year, hijri.month, hijri.day))
    } else {
      LocalDate.ofEpochDay(TabularHijri.toEpochDay(hijri.year, hijri.month, hijri.day))
    }
    return date.minusDays(adjustmentDays.toLong())
  }

  fun lengthOfMonth(year: Int, month: Int): Int {
    require(month in 1..12) { "Invalid Hijri month $month" }
    val uq = ummAlQura
    return if (uq != null && year in uq.years) {
      uq.chronology.date(year, month, 1).lengthOfMonth()
    } else {
      TabularHijri.lengthOfMonth(year, month)
    }
  }

  fun eventsOn(hijri: HijriDate): List<IslamicEvent> =
    eventsByDay[hijri.month * 100 + hijri.day].orEmpty()

  /** The Hijri date at [moment], where the Islamic day begins at [maghrib] on moment's local date. */
  fun forMoment(moment: ZonedDateTime, maghrib: ZonedDateTime?, adjustmentDays: Int = 0): HijriDate {
    val date = moment.toLocalDate()
    val afterMaghrib = maghrib != null && !moment.toInstant().isBefore(maghrib.toInstant())
    return fromGregorian(if (afterMaghrib) date.plusDays(1) else date, adjustmentDays)
  }

  private class UmmAlQura {
    val chronology: HijrahChronology = HijrahChronology.INSTANCE
    val years: IntRange = chronology.range(ChronoField.YEAR).let {
      it.minimum.toInt()..it.maximum.toInt()
    }
    val epochDays: LongRange = run {
      val last = chronology.date(years.last, 12, 1)
      chronology.date(years.first, 1, 1).toEpochDay()..(last.toEpochDay() + last.lengthOfMonth() - 1)
    }
  }
}
