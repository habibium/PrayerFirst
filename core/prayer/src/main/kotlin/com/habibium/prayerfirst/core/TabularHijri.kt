package com.habibium.prayerfirst.core

import java.time.LocalDate

/** Arithmetical Islamic calendar, civil epoch, leap years 2, 5, 7, 10, 13, 16, 18, 21, 24, 26, 29. */
internal object TabularHijri {
  // 1 Muharram 1 AH = 16 July 622 Julian.
  private val Epoch = LocalDate.of(622, 7, 19).toEpochDay()

  fun isLeapYear(year: Int): Boolean = Math.floorMod(14 + 11 * year, 30) < 11

  fun lengthOfMonth(year: Int, month: Int): Int = when {
    month % 2 == 1 -> 30
    month == 12 && isLeapYear(year) -> 30
    else -> 29
  }

  fun toEpochDay(year: Int, month: Int, day: Int): Long =
    Epoch + (year - 1) * 354L + Math.floorDiv(3 + 11L * year, 30L) + (59 * (month - 1) + 1) / 2 + day - 1

  fun fromEpochDay(epochDay: Long): HijriDate {
    var year = Math.floorDiv(30 * (epochDay - Epoch) + 10646, 10631L).toInt()
    while (toEpochDay(year + 1, 1, 1) <= epochDay) year++
    while (toEpochDay(year, 1, 1) > epochDay) year--
    var month = 1
    while (month < 12 && toEpochDay(year, month + 1, 1) <= epochDay) month++
    return HijriDate(year, month, (epochDay - toEpochDay(year, month, 1)).toInt() + 1)
  }
}
