package com.habibium.prayerfirst.platform.geo

import com.habibium.prayerfirst.data.LocationSource
import com.habibium.prayerfirst.data.SavedLocation
import com.habibium.prayerfirst.platform.bidiIsolated
import java.util.IllformedLocaleException
import java.util.Locale

internal object CityNames {

  fun localName(city: City, locale: Locale): String =
    if (locale.language == "ar") city.arabicName ?: city.name else city.name

  fun countryName(countryCode: String, locale: Locale): String = try {
    Locale.Builder().setRegion(countryCode).build().getDisplayCountry(locale).ifEmpty { countryCode }
  } catch (_: IllformedLocaleException) {
    countryCode
  }

  /** "City, Region, Country"; the region is dropped when redundant or when [withRegion] is false. */
  fun displayName(city: City, locale: Locale, withRegion: Boolean = true): String {
    val local = localName(city, locale)
    val country = countryName(city.countryCode, locale)
    val parts = ArrayList<String>(3)
    parts += local
    val region = city.region
    if (withRegion && region != null && !region.startsWith(city.name) && region != country) parts += region
    if (country != local) parts += country
    // Arabic labels can mix scripts (Latin place names, English regions); isolate each part.
    return if (locale.language == "ar") parts.joinToString("، ") { it.bidiIsolated() } else parts.joinToString(", ")
  }

  /**
   * Admin regions are English-only in GeoNames, so Arabic labels show them only when two results
   * would otherwise read the same.
   */
  fun toSavedLocations(cities: List<City>, locale: Locale): List<SavedLocation> {
    val regionAlways = locale.language != "ar"
    val ambiguous = if (regionAlways) {
      emptySet()
    } else {
      cities.groupingBy { localName(it, locale) to it.countryCode }.eachCount().filterValues { it > 1 }.keys
    }
    return cities.map { city ->
      val withRegion = regionAlways || (localName(city, locale) to city.countryCode) in ambiguous
      city.toSavedLocation(displayName(city, locale, withRegion), localName(city, locale), city.zoneId, LocationSource.Manual)
    }
  }
}

internal fun City.toSavedLocation(name: String, shortName: String, zoneId: String, source: LocationSource) =
  SavedLocation(name = name, latitude = latitude, longitude = longitude, zoneId = zoneId, source = source, shortName = shortName)
