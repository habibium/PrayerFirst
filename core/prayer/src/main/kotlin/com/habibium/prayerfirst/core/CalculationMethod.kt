package com.habibium.prayerfirst.core

import com.habibium.prayerfirst.core.TwilightParam.Angle
import com.habibium.prayerfirst.core.TwilightParam.Minutes

enum class CalculationMethod(
  val displayName: String,
  val region: String,
  val params: CalculationParams,
) {
  MWL(
    displayName = "Muslim World League",
    region = "Europe, Far East, parts of America",
    params = CalculationParams(fajr = 18.0, isha = Angle(17.0)),
  ),
  ISNA(
    displayName = "Islamic Society of North America",
    region = "North America",
    params = CalculationParams(fajr = 15.0, isha = Angle(15.0)),
  ),
  Egypt(
    displayName = "Egyptian General Authority of Survey",
    region = "Africa, Syria, Lebanon, Malaysia",
    params = CalculationParams(fajr = 19.5, isha = Angle(17.5)),
  ),
  Makkah(
    displayName = "Umm al-Qura University, Makkah",
    region = "Arabian Peninsula",
    params = CalculationParams(fajr = 18.5, isha = Minutes(90.0)),
  ),
  Karachi(
    displayName = "University of Islamic Sciences, Karachi",
    region = "Pakistan, Afghanistan, Bangladesh, India",
    params = CalculationParams(fajr = 18.0, isha = Angle(18.0)),
  ),
  France(
    displayName = "Union des Organisations Islamiques de France",
    region = "France",
    params = CalculationParams(fajr = 12.0, isha = Angle(12.0)),
  ),
  Russia(
    displayName = "Spiritual Administration of Muslims of Russia",
    region = "Russia",
    params = CalculationParams(fajr = 16.0, isha = Angle(15.0)),
  ),
  Singapore(
    displayName = "Majlis Ugama Islam Singapura",
    region = "Singapore, Malaysia, Indonesia",
    params = CalculationParams(fajr = 20.0, isha = Angle(18.0)),
  ),
  ;

  companion object
}
