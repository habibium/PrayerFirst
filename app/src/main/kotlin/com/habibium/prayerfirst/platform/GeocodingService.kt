package com.habibium.prayerfirst.platform

import com.habibium.prayerfirst.data.SavedLocation

interface GeocodingService {
  suspend fun search(query: String): List<SavedLocation>
}
