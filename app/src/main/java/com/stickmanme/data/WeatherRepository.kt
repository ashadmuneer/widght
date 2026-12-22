package com.stickmanme.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Uses Open-Meteo's free no-API-key endpoint to check for rain (WMO codes 51–99).
 */
object WeatherRepository {

    suspend fun isRaining(context: Context, lat: Double, lon: Double): Boolean =
        withContext(Dispatchers.IO) {
            val prefs = StickmanPreferences.read(context)
            if (!prefs.enableRainyState) return@withContext false

            runCatching {
                val endpoint =
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=weather_code"
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5_000
                    readTimeout = 5_000
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()

                val code = JSONObject(body).getJSONObject("current").optInt("weather_code", 0)
                val raining = code in 51..67 || code in 80..99
                StickmanPreferences.saveRainCache(context, raining)
                raining
            }.getOrElse { prefs.cachedIsRaining }
        }
}
