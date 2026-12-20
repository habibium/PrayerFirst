package com.habibium.prayerfirst.ui.calendar

import androidx.compose.runtime.Immutable
import com.habibium.prayerfirst.core.HijriCalendar
import com.habibium.prayerfirst.core.HijriDate
import com.habibium.prayerfirst.core.IslamicEvent
import com.habibium.prayerfirst.core.PrayerTimes
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

@Immutable
data class CalendarDay(
  val hijri: HijriDate,
  val gregorian: LocalDate,
  val events: List<IslamicEvent>,
  val isToday: Boolean,
)

@Immutable
data class CalendarMonth(
  val year: Int,
  val month: Int,
  /** Empty cells before day 1 so the grid starts on the locale's first day of week. */
  val leadingBlanks: Int,
  val days: List<CalendarDay>,
) {
  val firstGregorian: LocalDate get() = days.first().gregorian
  val lastGregorian: LocalDate get() = days.last().gregorian
  val eventDays: List<CalendarDay> get() = days.filter { it.events.isNotEmpty() }
}

@Immutable
data class UpcomingEvent(
  val event: IslamicEvent,
  val hijri: HijriDate,
  val date: LocalDate,
  val daysUntil: Long,
)

@Immutable
data class DayDetails(
  val date: LocalDate,
  val hijri: HijriDate,
  val events: List<IslamicEvent>,
  /** Null when no location is set. */
  val times: PrayerTimes?,
  val hanafiAsr: ZonedDateTime? = null,
)

/** Hijri (year, month) [offset] months away from [base]. */
fun shiftMonth(base: HijriDate, offset: Int): Pair<Int, Int> {
  val index = base.year * 12 + (base.month - 1) + offset
  return Math.floorDiv(index, 12) to Math.floorMod(index, 12) + 1
}

fun buildCalendarMonth(
  year: Int,
  month: Int,
  adjustmentDays: Int,
  today: LocalDate,
  firstDayOfWeek: DayOfWeek,
): CalendarMonth {
  val first = HijriCalendar.toGregorian(HijriDate(year, month, 1), adjustmentDays)
  val length = HijriCalendar.lengthOfMonth(year, month)
  val days = (1..length).map { day ->
    val hijri = HijriDate(year, month, day)
    val gregorian = first.plusDays((day - 1).toLong())
    CalendarDay(hijri, gregorian, HijriCalendar.eventsOn(hijri), gregorian == today)
  }
  val leading = Math.floorMod(first.dayOfWeek.value - firstDayOfWeek.value, 7)
  return CalendarMonth(year, month, leading, days)
}

fun upcomingEvents(today: LocalDate, adjustmentDays: Int, limit: Int, horizonDays: Long = 400): List<UpcomingEvent> {
  val result = ArrayList<UpcomingEvent>(limit)
  var date = today
  val end = today.plusDays(horizonDays)
  while (date.isBefore(end) && result.size < limit) {
    val hijri = HijriCalendar.fromGregorian(date, adjustmentDays)
    for (event in HijriCalendar.eventsOn(hijri)) {
      if (result.size < limit) result += UpcomingEvent(event, hijri, date, ChronoUnit.DAYS.between(today, date))
    }
    date = date.plusDays(1)
  }
  return result
}
