package com.habibium.prayerfirst.platform.geo

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test

class CityDatabaseTest {
  companion object {
    private lateinit var db: CityDatabase
    private var loadMillis = 0L

    @BeforeClass
    @JvmStatic
    fun load() {
      val start = System.nanoTime()
      db = File("src/main/assets/cities.tsv").inputStream().use(CityDatabase::parse)
      loadMillis = (System.nanoTime() - start) / 1_000_000
    }
  }

  private fun first(query: String) = db.search(query).first()

  @Test
  fun loadsWholeTable() {
    assertTrue(db.cities.size > 30_000)
    assertTrue("load took $loadMillis ms", loadMillis < 3_000)
  }

  @Test
  fun citiesAreOrderedByPopulation() {
    assertTrue(db.cities.zipWithNext().all { (a, b) -> a.population >= b.population })
  }

  @Test
  fun prefixMatchRanksByPopulation() {
    val results = db.search("lon")
    assertEquals("London", results.first().name)
    assertTrue(results.map { it.population }.zipWithNext().all { (a, b) -> a >= b })
  }

  @Test
  fun exactMatchBeatsLargerPrefixMatch() {
    assertEquals("Cairo", first("cairo").name)
    assertEquals("Paris", first("Paris").name)
  }

  @Test
  fun matchIsCaseAndDiacriticInsensitive() {
    assertEquals("São Paulo", first("SAO PAULO").name)
    assertEquals("São Paulo", first("são p").name)
    assertEquals("Zürich", first("zurich").name)
    assertEquals("Zürich", first("Zür").name)
  }

  @Test
  fun englishAliasMatches() {
    assertEquals("Makkah", first("mecca").name)
    assertEquals("SA", first("Medina").countryCode)
  }

  @Test
  fun arabicMatchesWithOrWithoutArticleAndHamza() {
    assertEquals("Riyadh", first("الرياض").name)
    assertEquals("Riyadh", first("رياض").name)
    assertEquals("Makkah", first("مكة").name)
    assertEquals("Cairo", first("القاهره").name)
  }

  @Test
  fun wordPrefixMatchesAfterNamePrefixes() {
    val results = db.search("york")
    assertEquals("York", results.first().name)
    assertTrue(results.any { it.name == "New York City" })
  }

  @Test
  fun blankQueryReturnsNothing() {
    assertTrue(db.search("   ").isEmpty())
  }

  @Test
  fun resultsAreLimited() {
    assertEquals(20, db.search("s").size)
    assertEquals(5, db.search("s", limit = 5).size)
  }

  @Test
  fun searchIsFast() {
    val queries = listOf("a", "lon", "new y", "sao", "الر", "mecca", "xyzzy", "san francisco")
    repeat(20) { queries.forEach(db::search) }
    val start = System.nanoTime()
    val rounds = 50
    repeat(rounds) { queries.forEach(db::search) }
    val perQueryMillis = (System.nanoTime() - start) / 1e6 / (rounds * queries.size)
    assertTrue("search took $perQueryMillis ms per query", perQueryMillis < 20.0)
  }

  @Test
  fun nearestFindsCityAtItsOwnCoordinates() {
    assertEquals("Dhaka", db.nearest(23.7104, 90.4074)!!.name)
    assertEquals("Makkah", db.nearest(21.4266, 39.8256)!!.name)
  }

  @Test
  fun nearestFindsCityFromNearbyFix() {
    assertEquals("SA", db.nearest(21.40, 39.85)!!.countryCode)
    assertEquals("Reykjavík", db.nearest(64.14, -21.93)!!.name)
  }

  @Test
  fun nearestWorksFarFromAnyCity() {
    assertTrue(db.nearest(-89.0, 0.0) != null)
    assertTrue(db.nearest(0.0, -140.0) != null)
  }

  @Test
  fun nearestIsFast() {
    repeat(100) { db.nearest(it * 1.7 - 85, it * 3.5 - 175) }
    val start = System.nanoTime()
    repeat(1000) { db.nearest((it % 170) - 85.0, (it * 7 % 360) - 180.0) }
    val perLookupMillis = (System.nanoTime() - start) / 1e6 / 1000
    assertTrue("nearest took $perLookupMillis ms", perLookupMillis < 20.0)
  }
}
