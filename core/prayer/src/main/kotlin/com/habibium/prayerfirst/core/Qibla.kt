package com.habibium.prayerfirst.core

import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object Qibla {
  val Kaaba = Coordinates(latitude = 21.422487, longitude = 39.826206)

  /** IUGG mean Earth radius. */
  private const val EarthRadiusKm = 6371.0088

  /** Initial great-circle bearing, clockwise from true north, in [0, 360). */
  fun bearingDegrees(from: Coordinates): Double {
    val phi1 = Math.toRadians(from.latitude)
    val phi2 = Math.toRadians(Kaaba.latitude)
    val dLambda = Math.toRadians(Kaaba.longitude - from.longitude)
    val y = sin(dLambda) * cos(phi2)
    val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
    return (Math.toDegrees(atan2(y, x)) + 360) % 360
  }

  fun distanceKm(from: Coordinates): Double {
    val phi1 = Math.toRadians(from.latitude)
    val phi2 = Math.toRadians(Kaaba.latitude)
    val dPhi = phi2 - phi1
    val dLambda = Math.toRadians(Kaaba.longitude - from.longitude)
    val a = sin(dPhi / 2).let { it * it } + cos(phi1) * cos(phi2) * sin(dLambda / 2).let { it * it }
    return 2 * EarthRadiusKm * asin(sqrt(a.coerceAtMost(1.0)))
  }
}
