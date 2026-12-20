package com.habibium.prayerfirst.platform.geo

import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Loads the bundled city table on first use and drops it once the app leaves the foreground. */
class CityRepository(private val context: Context) : ComponentCallbacks2 {
  private val mutex = Mutex()

  @Volatile private var cached: CityDatabase? = null

  suspend fun database(): CityDatabase = cached ?: mutex.withLock {
    cached ?: withContext(Dispatchers.IO) {
      context.assets.open(AssetName).use(CityDatabase::parse)
    }.also { cached = it }
  }

  override fun onTrimMemory(level: Int) {
    if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) cached = null
  }

  override fun onConfigurationChanged(newConfig: Configuration) = Unit

  @Deprecated("Deprecated in Java")
  override fun onLowMemory() {
    cached = null
  }

  private companion object {
    const val AssetName = "cities.tsv"
  }
}
