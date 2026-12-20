package com.habibium.prayerfirst.platform.geo

import java.io.BufferedReader
import java.io.InputStream
import java.text.Normalizer
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

class City(
  val name: String,
  val asciiName: String,
  val englishAlias: String?,
  val arabicName: String?,
  val countryCode: String,
  val region: String?,
  val latitude: Double,
  val longitude: Double,
  val zoneId: String,
  val population: Int,
)

/** In-memory GeoNames city table; [cities] is ordered by population, largest first. */
class CityDatabase(val cities: List<City>) {
  private val asciiKeys = Array(cities.size) { cities[it].asciiName.lowercase() }
  private val nameKeys = Array(cities.size) { i ->
    foldForSearch(cities[i].name).takeIf { it != asciiKeys[i] }
  }
  private val aliasKeys = Array(cities.size) { i -> cities[i].englishAlias?.let(::foldForSearch) }
  private val arabicKeys = Array(cities.size) { i -> cities[i].arabicName?.let(::foldForSearch) }
  private val byLatitude: IntArray = cities.indices.sortedBy { cities[it].latitude }.toIntArray()

  /** Exact-name matches first, then name prefixes, then word prefixes; population order within each. */
  fun search(query: String, limit: Int = 20): List<City> {
    val q = foldForSearch(query.trim())
    if (q.isEmpty()) return emptyList()
    val exact = ArrayList<City>()
    val prefix = ArrayList<City>()
    val word = ArrayList<City>()
    for (i in cities.indices) {
      val match = matchTier(q, asciiKeys[i])
        .better(matchTier(q, nameKeys[i]))
        .better(matchTier(q, aliasKeys[i]))
        .better(matchTier(q, arabicKeys[i]))
      when (match) {
        Tier.Exact -> exact += cities[i]
        Tier.Prefix -> if (prefix.size < limit) prefix += cities[i]
        Tier.Word -> if (word.size < limit) word += cities[i]
        Tier.None -> Unit
      }
    }
    val result = ArrayList<City>(limit)
    for (list in arrayOf(exact, prefix, word)) {
      for (city in list) {
        if (result.size == limit) return result
        result += city
      }
    }
    return result
  }

  fun nearest(latitude: Double, longitude: Double): City? {
    if (cities.isEmpty()) return null
    var band = 1.0
    while (true) {
      var best: City? = null
      var bestKm = Double.MAX_VALUE
      var i = lowerBound(latitude - band)
      while (i < byLatitude.size) {
        val city = cities[byLatitude[i]]
        if (city.latitude > latitude + band) break
        val km = haversineKm(latitude, longitude, city.latitude, city.longitude)
        if (km < bestKm) {
          bestKm = km
          best = city
        }
        i++
      }
      // Anything outside the band is at least band * KmPerDegree away, so a closer hit is final.
      if (band >= 180.0 || (best != null && bestKm <= band * KmPerDegree)) return best
      band = min(band * 2, 180.0)
    }
  }

  private fun lowerBound(latitude: Double): Int {
    var lo = 0
    var hi = byLatitude.size
    while (lo < hi) {
      val mid = (lo + hi) ushr 1
      if (cities[byLatitude[mid]].latitude < latitude) lo = mid + 1 else hi = mid
    }
    return lo
  }

  private enum class Tier {
    Exact, Prefix, Word, None;

    fun better(other: Tier): Tier = if (other.ordinal < ordinal) other else this
  }

  private fun matchTier(query: String, key: String?): Tier = when {
    key == null || key.length < query.length -> Tier.None
    key.startsWith(query) -> if (key.length == query.length) Tier.Exact else Tier.Prefix
    key.startsWith(ArabicArticle) && key.startsWith(query, ArabicArticle.length) -> Tier.Prefix
    hasWordStartingWith(key, query) -> Tier.Word
    else -> Tier.None
  }

  private fun hasWordStartingWith(key: String, query: String): Boolean {
    var from = 0
    while (true) {
      val at = key.indexOf(query, from)
      if (at <= 0) return at == 0
      val before = key[at - 1]
      if (before == ' ' || before == '-' || before == '\'') return true
      from = at + 1
    }
  }

  companion object {
    private const val KmPerDegree = 111.19
    private const val EarthRadiusKm = 6371.0088
    private const val ArabicArticle = "ال"

    fun parse(input: InputStream): CityDatabase =
      input.bufferedReader(Charsets.UTF_8).use { parse(it) }

    private fun parse(reader: BufferedReader): CityDatabase {
      val header = reader.readLine()?.split('\t')
      require(header != null && header.size == 4 && header[0] == "PFC1") { "Unknown city table format" }
      val zones = Array(header[1].toInt()) { reader.readLine() }
      val regions = Array(header[2].toInt()) { reader.readLine() }
      val count = header[3].toInt()
      val cities = ArrayList<City>(count)
      val fields = arrayOfNulls<String>(10)
      repeat(count) {
        val line = reader.readLine() ?: return@repeat
        splitTabs(line, fields)
        val name = fields[0]!!
        cities += City(
          name = name,
          asciiName = fields[1]!!.ifEmpty { name },
          englishAlias = fields[2]!!.ifEmpty { null },
          arabicName = fields[3]!!.ifEmpty { null },
          countryCode = fields[4]!!,
          region = fields[5]!!.ifEmpty { null }?.let { regions[it.toInt()] },
          latitude = fields[6]!!.toDouble(),
          longitude = fields[7]!!.toDouble(),
          zoneId = zones[fields[8]!!.toInt()],
          population = fields[9]!!.toInt(),
        )
      }
      return CityDatabase(cities)
    }

    private fun splitTabs(line: String, into: Array<String?>) {
      var start = 0
      for (i in into.indices) {
        val end = line.indexOf('\t', start).let { if (it < 0) line.length else it }
        into[i] = line.substring(start, end)
        start = end + 1
      }
    }

    fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
      val dLat = Math.toRadians(lat2 - lat1)
      val dLng = Math.toRadians(lng2 - lng1)
      val a = sin(dLat / 2).let { it * it } +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).let { it * it }
      return 2 * EarthRadiusKm * asin(sqrt(a.coerceAtMost(1.0)))
    }
  }
}

/** Lowercases, strips diacritics and Arabic tashkeel/tatweel, and unifies Arabic letter variants. */
internal fun foldForSearch(text: String): String {
  val decomposed = if (text.all { it.code < 0x80 }) text else Normalizer.normalize(text, Normalizer.Form.NFD)
  val out = StringBuilder(decomposed.length)
  for (ch in decomposed) {
    when {
      Character.getType(ch) == Character.NON_SPACING_MARK.toInt() -> Unit
      ch == '\u0640' -> Unit
      ch == '\u0671' -> out.append('\u0627')
      ch == '\u0649' -> out.append('\u064A')
      ch == '\u0629' -> out.append('\u0647')
      ch == '\u2019' || ch == '`' -> out.append('\'')
      else -> out.append(ch.lowercaseChar())
    }
  }
  return out.toString()
}
