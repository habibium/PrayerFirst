package com.habibium.prayerfirst.core

enum class Prayer(val isObligatory: Boolean) {
  Fajr(true),
  Sunrise(false),
  Dhuhr(true),
  Asr(true),
  Sunset(false),
  Maghrib(true),
  Isha(true),
  Midnight(false),
}
