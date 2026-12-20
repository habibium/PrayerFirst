package com.habibium.prayerfirst.core

/** The method conventionally used in the region of the IANA [zoneId]; [CalculationMethod.MWL] if unknown. */
fun CalculationMethod.Companion.suggestedFor(zoneId: String): CalculationMethod =
  MethodSuggestion.byZone[zoneId]
    ?: MethodSuggestion.byPrefix.firstOrNull { zoneId.startsWith(it.first) }?.second
    ?: CalculationMethod.MWL

internal object MethodSuggestion {
  // Canonical zones per country from tzdata zone.tab, plus common backward-compatible aliases.
  val byZone: Map<String, CalculationMethod> = buildMap {
    fun put(method: CalculationMethod, vararg zones: String) = zones.forEach { put(it, method) }

    put(
      CalculationMethod.ISNA,
      // United States
      "America/New_York", "America/Detroit", "America/Chicago", "America/Menominee", "America/Denver",
      "America/Boise", "America/Phoenix", "America/Los_Angeles", "America/Anchorage", "America/Juneau",
      "America/Sitka", "America/Metlakatla", "America/Yakutat", "America/Nome", "America/Adak",
      "Pacific/Honolulu", "America/Fort_Wayne", "America/Indianapolis", "America/Louisville",
      "America/Knox_IN", "America/Shiprock", "America/Atka", "Navajo",
      // Canada
      "America/St_Johns", "America/Halifax", "America/Glace_Bay", "America/Moncton", "America/Goose_Bay",
      "America/Blanc-Sablon", "America/Toronto", "America/Iqaluit", "America/Atikokan", "America/Winnipeg",
      "America/Resolute", "America/Rankin_Inlet", "America/Regina", "America/Swift_Current",
      "America/Edmonton", "America/Cambridge_Bay", "America/Inuvik", "America/Vancouver", "America/Creston",
      "America/Dawson_Creek", "America/Fort_Nelson", "America/Whitehorse", "America/Dawson",
      "America/Montreal", "America/Nipigon", "America/Thunder_Bay", "America/Rainy_River",
      "America/Pangnirtung", "America/Yellowknife", "America/Coral_Harbour",
      // Mexico
      "America/Mexico_City", "America/Cancun", "America/Merida", "America/Monterrey", "America/Matamoros",
      "America/Chihuahua", "America/Ciudad_Juarez", "America/Ojinaga", "America/Mazatlan",
      "America/Bahia_Banderas", "America/Hermosillo", "America/Tijuana", "America/Ensenada",
      "America/Santa_Isabel",
    )
    put(CalculationMethod.Egypt, "Egypt", "Libya", "Asia/Damascus", "Asia/Beirut")
    put(CalculationMethod.MWL, "Africa/Algiers", "Africa/Tunis")
    put(
      CalculationMethod.Makkah,
      "Asia/Riyadh", "Asia/Aden", "Asia/Kuwait", "Asia/Bahrain", "Asia/Qatar", "Asia/Dubai", "Asia/Muscat",
    )
    put(
      CalculationMethod.Karachi,
      "Asia/Karachi", "Asia/Kolkata", "Asia/Calcutta", "Asia/Dhaka", "Asia/Dacca", "Asia/Kabul",
    )
    put(CalculationMethod.Tehran, "Asia/Tehran", "Iran")
    put(
      CalculationMethod.Singapore,
      "Asia/Singapore", "Singapore", "Asia/Kuala_Lumpur", "Asia/Kuching", "Asia/Jakarta", "Asia/Pontianak",
      "Asia/Makassar", "Asia/Ujung_Pandang", "Asia/Jayapura", "Asia/Brunei",
    )
    put(CalculationMethod.France, "Europe/Paris")
    put(
      CalculationMethod.Russia,
      "Europe/Kaliningrad", "Europe/Moscow", "Europe/Kirov", "Europe/Volgograd", "Europe/Astrakhan",
      "Europe/Saratov", "Europe/Ulyanovsk", "Europe/Samara", "Asia/Yekaterinburg", "Asia/Omsk",
      "Asia/Novosibirsk", "Asia/Barnaul", "Asia/Tomsk", "Asia/Novokuznetsk", "Asia/Krasnoyarsk",
      "Asia/Irkutsk", "Asia/Chita", "Asia/Yakutsk", "Asia/Khandyga", "Asia/Vladivostok", "Asia/Ust-Nera",
      "Asia/Magadan", "Asia/Sakhalin", "Asia/Srednekolymsk", "Asia/Kamchatka", "Asia/Anadyr", "W-SU",
    )
  }

  val byPrefix: List<Pair<String, CalculationMethod>> = listOf(
    "America/Indiana/" to CalculationMethod.ISNA,
    "America/Kentucky/" to CalculationMethod.ISNA,
    "America/North_Dakota/" to CalculationMethod.ISNA,
    "US/" to CalculationMethod.ISNA,
    "Canada/" to CalculationMethod.ISNA,
    "Mexico/" to CalculationMethod.ISNA,
    "Africa/" to CalculationMethod.Egypt,
  )
}
