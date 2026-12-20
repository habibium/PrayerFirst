package com.habibium.prayerfirst.ui.onboarding

import com.habibium.prayerfirst.core.CalculationMethod

private val MakkahZones = setOf("Asia/Riyadh", "Asia/Aden", "Asia/Kuwait", "Asia/Bahrain", "Asia/Qatar", "Asia/Dubai", "Asia/Muscat")
private val EgyptZones = setOf("Asia/Damascus", "Asia/Beirut", "Asia/Amman", "Asia/Baghdad", "Asia/Gaza", "Asia/Hebron")
private val KarachiZones = setOf("Asia/Karachi", "Asia/Kabul", "Asia/Dhaka", "Asia/Kolkata", "Asia/Calcutta", "Asia/Kathmandu", "Asia/Colombo")
private val SingaporeZones = setOf(
  "Asia/Singapore", "Asia/Kuala_Lumpur", "Asia/Kuching", "Asia/Brunei",
  "Asia/Jakarta", "Asia/Pontianak", "Asia/Makassar", "Asia/Jayapura",
)
private val RussiaZones = setOf(
  "Europe/Moscow", "Europe/Kirov", "Europe/Samara", "Europe/Ulyanovsk", "Europe/Volgograd", "Europe/Saratov",
  "Europe/Astrakhan", "Europe/Simferopol", "Asia/Yekaterinburg", "Asia/Omsk", "Asia/Novosibirsk",
)
private val NorthAmericaPrefixes = listOf("America/", "Canada/", "US/")
private val SouthAmericaZones = setOf(
  "America/Sao_Paulo", "America/Argentina/Buenos_Aires", "America/Bogota", "America/Lima", "America/Santiago",
  "America/Caracas", "America/Montevideo", "America/La_Paz", "America/Asuncion", "America/Guayaquil",
)

// TODO: switch to CalculationMethod.suggestedFor once the engine provides it.
internal fun suggestedMethodFor(zoneId: String): CalculationMethod = when {
  zoneId in MakkahZones -> CalculationMethod.Makkah
  zoneId in KarachiZones -> CalculationMethod.Karachi
  zoneId in SingaporeZones -> CalculationMethod.Singapore
  zoneId in RussiaZones -> CalculationMethod.Russia
  zoneId == "Asia/Tehran" -> CalculationMethod.Tehran
  zoneId == "Europe/Paris" -> CalculationMethod.France
  zoneId in EgyptZones || zoneId.startsWith("Africa/") -> CalculationMethod.Egypt
  zoneId in SouthAmericaZones -> CalculationMethod.MWL
  NorthAmericaPrefixes.any(zoneId::startsWith) -> CalculationMethod.ISNA
  else -> CalculationMethod.MWL
}
