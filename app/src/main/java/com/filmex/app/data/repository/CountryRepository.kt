package com.filmex.app.data.repository

import com.filmex.app.data.model.Country
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

class CountryRepository : BaseRepository() {
    private val BASE_URL = "https://server-hi-speed-iran.info/api/country/all"
    
    private companion object {
        val mutex = kotlinx.coroutines.sync.Mutex()
        var last = 0L
        var countries = emptyList<Country>()
    }

    suspend fun getAllCountries(): List<Country> = mutex.withLock {
        if (countries.isNotEmpty() && android.os.SystemClock.elapsedRealtime() - last < 300000L)
            return@withLock countries
        fetch().also {
            if (it.isNotEmpty()) {
                countries = it
                last = android.os.SystemClock.elapsedRealtime()
            }
        }
    }

    private suspend fun fetch(): List<Country> {
        return withContext(Dispatchers.IO) {
            try {
                val url = "$BASE_URL/$API_KEY/"
                val jsonData = executeRequest(url) { Request.Builder().url(it).build() }
                parseCountries(jsonData)
            } catch (e: Exception) {
                throw Exception("Error fetching countries: ${e.message}")
            }
        }
    }
    
    private fun parseCountries(jsonData: String): List<Country> {
        val jsonArray = JSONArray(jsonData)
        val countries = mutableListOf<Country>()
        
        for (i in 0 until jsonArray.length()) {
            try {
                val countryObj = jsonArray.getJSONObject(i)
                countries.add(
                    Country(
                        id = countryObj.optInt("id", 0),
                        title = countryObj.optString("title", "Unknown"),
                        image = countryObj.optString("image", "")
                    )
                )
            } catch (e: Exception) {
                // Skip countries that fail to parse
                continue
            }
        }
        
        return countries
    }
}
