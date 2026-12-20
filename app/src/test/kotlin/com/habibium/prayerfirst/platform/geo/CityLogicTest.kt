package com.habibium.prayerfirst.platform.geo

import com.habibium.prayerfirst.data.LocationSource
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class CityLogicTest {
  private fun city(
    name: String,
    lat: Double,
    lng: Double,
    region: String? = null,
    cc: String = "US",
    arabic: String? = null,
    population: Int = 100_000,
  ) = City(name, name, null, arabic, cc, region, lat, lng, "UTC", population)

  @Test
  fun nearestHandlesAntimeridian() {
    val db = CityDatabase(listOf(city("East", 0.0, 179.9), city("West", 0.0, -170.0)))
    assertEquals("East", db.nearest(0.0, -179.95)!!.name)
  }

  @Test
  fun nearestWidensBandUntilGuaranteed() {
    // The in-band candidate is far east; a closer city sits just outside the first 1 degree band.
    val db = CityDatabase(listOf(city("FarEast", 10.5, 60.0), city("North", 11.6, 0.0)))
    assertEquals("North", db.nearest(10.0, 0.0)!!.name)
  }

  @Test
  fun displayNameIncludesRegionAndCountry() {
    val springfield = city("Springfield", 39.8, -89.6, region = "Illinois")
    assertEquals("Springfield, Illinois, United States", CityNames.displayName(springfield, Locale.US))
  }

  @Test
  fun displayNameDropsRedundantRegionAndCountry() {
    val dhaka = city("Dhaka", 23.7, 90.4, region = "Dhaka Division", cc = "BD")
    assertEquals("Dhaka, Bangladesh", CityNames.displayName(dhaka, Locale.US))
    val singapore = city("Singapore", 1.29, 103.85, region = null, cc = "SG")
    assertEquals("Singapore", CityNames.displayName(singapore, Locale.US))
  }

  @Test
  fun arabicLabelsUseArabicNameAndOnlyDisambiguateWithRegion() {
    val arabic = Locale.forLanguageTag("ar")
    val cities = listOf(
      city("Portland", 45.5, -122.7, region = "Oregon", arabic = "بورتلاند"),
      city("Portland", 43.7, -70.3, region = "Maine", arabic = "بورتلاند"),
      city("Riyadh", 24.7, 46.7, region = "Riyadh Region", cc = "SA", arabic = "الرياض"),
    )
    val saved = CityNames.toSavedLocations(cities, arabic)
    val country = CityNames.countryName("US", arabic)
    fun iso(text: String) = "\u2068$text\u2069"
    assertEquals("${iso("بورتلاند")}، ${iso("Oregon")}، ${iso(country)}", saved[0].name)
    assertEquals("${iso("بورتلاند")}، ${iso("Maine")}، ${iso(country)}", saved[1].name)
    assertEquals("${iso("الرياض")}، ${iso(CityNames.countryName("SA", arabic))}", saved[2].name)
    assertEquals("الرياض", saved[2].shortName)
    assertEquals(LocationSource.Manual, saved[2].source)
    assertEquals("UTC", saved[2].zoneId)
  }

  @Test
  fun foldUnifiesArabicVariantsAndLatinDiacritics() {
    assertEquals(foldForSearch("القاهرة"), foldForSearch("القاهره"))
    assertEquals(foldForSearch("إسطنبول"), foldForSearch("اسطنبول"))
    assertEquals(foldForSearch("مُحَمَّد"), foldForSearch("محمد"))
    assertEquals("sao paulo", foldForSearch("São Paulo"))
  }
}
