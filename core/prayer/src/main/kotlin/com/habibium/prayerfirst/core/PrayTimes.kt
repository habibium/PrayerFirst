package com.habibium.prayerfirst.core

import java.time.LocalDate
import java.time.ZoneId

/** Port of the praytimes.org v3.2 algorithm (see reference/praytime.js). */
object PrayTimes {
  fun compute(
    date: LocalDate,
    coordinates: Coordinates,
    zone: ZoneId,
    params: CalculationParams,
  ): PrayerTimes = TODO("engine agent")
}
