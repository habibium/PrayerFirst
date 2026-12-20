package com.habibium.prayerfirst

import android.app.Application

class PrayerFirstApplication : Application() {
  val container: AppContainer by lazy { AppContainer(this) }
}
