package com.habibium.prayerfirst.core

import java.time.LocalDate
import java.time.ZoneId
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Compares against output of reference/praytime.js produced by reference/generate-golden.mjs. */
class PrayTimesGoldenTest {
  private val golden = javaClass.getResource("/golden/praytimes.json")!!.readText()
    .let { MiniJson.parse(it) as Map<*, *> }

  @Test
  fun `matches praytime js for every golden case`() {
    val prayers = (golden["prayers"] as List<*>).map { name ->
      Prayer.entries.single { it.name.equals(name as String, ignoreCase = true) }
    }
    val cities = (golden["cities"] as List<*>).map { it as Map<*, *> }
    val configs = (golden["configs"] as List<*>).map { it as Map<*, *> }
    val cases = golden["cases"] as List<*>
    val params = configs.map(::paramsOf)
    val mismatches = ArrayList<String>()

    for (case in cases) {
      val (cityIndex, configIndex, date, expected) = case as List<*>
      val city = cities[(cityIndex as Double).toInt()]
      val config = params[(configIndex as Double).toInt()]
      val times = PrayTimes.compute(
        LocalDate.parse(date as String),
        Coordinates(city["lat"] as Double, city["lng"] as Double),
        ZoneId.of(city["zone"] as String),
        config,
      )
      val unit = if (config.rounding == Rounding.None) 1L else 60_000L
      prayers.forEachIndexed { index, prayer ->
        val want = ((expected as List<*>)[index] as Double?)?.toLong()?.times(unit)
        val got = times[prayer]?.toInstant()?.toEpochMilli()
        if (want != got) {
          mismatches += "${city["name"]} $date ${configs[configIndex.toInt()]} $prayer: want $want got $got"
        }
      }
    }

    assertTrue(cases.size > 14_000, "golden data looks truncated: ${cases.size} cases")
    assertTrue(mismatches.isEmpty()) {
      "${mismatches.size} mismatches:\n" + mismatches.take(40).joinToString("\n")
    }
  }

  private fun paramsOf(config: Map<*, *>): CalculationParams {
    val tune = (config["tune"] as Map<*, *>).entries.associate { (key, value) ->
      Prayer.entries.single { it.name.equals(key as String, ignoreCase = true) } to value as Double
    }
    return CalculationMethod.valueOf(config["method"] as String).params.copy(
      asr = AsrMethod.valueOf(config["asr"] as String),
      midnight = when (val midnight = config["midnight"] as String) {
        "Standard" -> MidnightMode.Standard
        "Jafari" -> MidnightMode.SunsetToFajr
        else -> error("unknown midnight $midnight")
      },
      highLatitudeRule = HighLatitudeRule.valueOf(config["highLats"] as String),
      dhuhrOffsetMinutes = config["dhuhr"] as Double,
      tuneMinutes = tune,
      rounding = Rounding.entries.single { it.name.equals(config["rounding"] as String, ignoreCase = true) },
    )
  }
}
