package com.habibium.prayerfirst.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
  @get:Rule
  val rule = BaselineProfileRule()

  @Test
  fun startup() = rule.collect(packageName = PackageName, includeInStartupProfile = true) {
    startOnToday()
  }

  @Test
  fun criticalJourneys() = rule.collect(packageName = PackageName) {
    startOnToday()
    scrollToday()
    browseCalendar()
    openQibla()
    browseSettings()
  }
}
