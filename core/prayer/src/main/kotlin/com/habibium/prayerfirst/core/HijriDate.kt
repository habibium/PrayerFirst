package com.habibium.prayerfirst.core

/** [month] and [day] are 1-based. */
data class HijriDate(val year: Int, val month: Int, val day: Int) : Comparable<HijriDate> {
  val hijriMonth: HijriMonth get() = HijriMonth.of(month)

  override fun compareTo(other: HijriDate): Int =
    compareValuesBy(this, other, HijriDate::year, HijriDate::month, HijriDate::day)
}
