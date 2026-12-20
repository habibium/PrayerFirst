package com.habibium.prayerfirst.core

import java.time.LocalDate

/**
 * Umm al-Qura based Hijri calendar. `adjustmentDays` (-2..2) is the user's moon-sighting
 * correction: the Hijri date shown for a Gregorian date is that of `date + adjustmentDays`.
 */
object HijriCalendar {
  fun fromGregorian(date: LocalDate, adjustmentDays: Int = 0): HijriDate = TODO("engine agent")

  fun toGregorian(hijri: HijriDate, adjustmentDays: Int = 0): LocalDate = TODO("engine agent")

  fun lengthOfMonth(year: Int, month: Int): Int = TODO("engine agent")

  fun eventsOn(hijri: HijriDate): List<IslamicEvent> = TODO("engine agent")
}
