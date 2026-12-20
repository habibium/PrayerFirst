package com.habibium.prayerfirst.platform.geo

import com.habibium.prayerfirst.data.SavedLocation
import com.habibium.prayerfirst.platform.GeocodingService
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class OfflineGeocodingService(private val cities: CityRepository) : GeocodingService {
  override suspend fun search(query: String): List<SavedLocation> {
    if (query.isBlank()) return emptyList()
    val database = cities.database()
    return withContext(Dispatchers.Default) {
      CityNames.toSavedLocations(database.search(query, ResultLimit), Locale.getDefault())
    }
  }

  private companion object {
    const val ResultLimit = 20
  }
}
