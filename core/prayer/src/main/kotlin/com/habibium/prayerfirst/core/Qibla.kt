package com.habibium.prayerfirst.core

object Qibla {
  val Kaaba = Coordinates(latitude = 21.4225, longitude = 39.8262)

  /** Initial great-circle bearing, clockwise from true north, in [0, 360). */
  fun bearingDegrees(from: Coordinates): Double = TODO("engine agent")

  fun distanceKm(from: Coordinates): Double = TODO("engine agent")
}
