package com.example.data.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class WeatherInfo(
    val temperatureC: Int,
    val weatherCode: Int,
    val conditionText: String,
    val emoji: String,
    val cityName: String,
    val isAutoLocation: Boolean,
    val updatedAtMillis: Long
)

data class CitySearchResult(
    val name: String,
    val country: String,
    val admin1: String,
    val latitude: Double,
    val longitude: Double
) {
    val displayLabel: String
        get() = listOf(name, admin1, country).filter { it.isNotBlank() }.distinct().joinToString(", ")
}

sealed class WeatherUiState {
    object Loading : WeatherUiState()
    data class Ready(val weather: WeatherInfo) : WeatherUiState()
    object NeedsLocationOrCity : WeatherUiState()
    data class Error(val message: String) : WeatherUiState()
}

class WeatherRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("tablics_prefs", Context.MODE_PRIVATE)
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    companion object {
        private const val KEY_MODE_AUTO = "weather_mode_auto"
        private const val KEY_CITY_NAME = "weather_city_name"
        private const val KEY_LAT = "weather_lat"
        private const val KEY_LON = "weather_lon"
        private const val KEY_CACHED_TEMP = "weather_cached_temp"
        private const val KEY_CACHED_CODE = "weather_cached_code"
        private const val KEY_CACHED_CITY = "weather_cached_city"
        private const val KEY_CACHED_TIME = "weather_cached_time"
        private const val CACHE_TTL_MS = 30 * 60 * 1000L

        val PRESET_CITIES = listOf(
            CitySearchResult("Москва", "Россия", "Москва", 55.7558, 37.6173),
            CitySearchResult("Санкт-Петербург", "Россия", "Санкт-Петербург", 59.9343, 30.3351),
            CitySearchResult("Баку", "Азербайджан", "Баку", 40.4093, 49.8671),
            CitySearchResult("Алматы", "Казахстан", "Алматы", 43.2220, 76.8512),
            CitySearchResult("Астана", "Казахстан", "Астана", 51.1694, 71.4491),
            CitySearchResult("Минск", "Беларусь", "Минск", 53.9006, 27.5590),
            CitySearchResult("Ташкент", "Узбекистан", "Ташкент", 41.2995, 69.2401),
            CitySearchResult("Казань", "Россия", "Татарстан", 55.7961, 49.1064),
            CitySearchResult("Новосибирск", "Россия", "Новосибирская обл.", 55.0084, 82.9357),
            CitySearchResult("Екатеринбург", "Россия", "Свердловская обл.", 56.8389, 60.6057)
        )
    }

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    }

    fun isAutoLocationEnabled(): Boolean {
        return prefs.getBoolean(KEY_MODE_AUTO, hasLocationPermission())
    }

    fun getSavedCityName(): String {
        return prefs.getString(KEY_CITY_NAME, "") ?: ""
    }

    fun getCachedWeatherOrNull(): WeatherInfo? {
        val cachedTime = prefs.getLong(KEY_CACHED_TIME, 0L)
        if (cachedTime <= 0L) return null
        val temp = prefs.getInt(KEY_CACHED_TEMP, Int.MIN_VALUE)
        if (temp == Int.MIN_VALUE) return null
        val code = prefs.getInt(KEY_CACHED_CODE, 0)
        val city = prefs.getString(KEY_CACHED_CITY, "") ?: ""
        val lang = Strings.currentLanguage(context)
        val (emoji, condition) = mapWmoCode(code, isDay = true, lang = lang)
        return WeatherInfo(
            temperatureC = temp,
            weatherCode = code,
            conditionText = condition,
            emoji = emoji,
            cityName = city,
            isAutoLocation = isAutoLocationEnabled(),
            updatedAtMillis = cachedTime
        )
    }

    fun saveManualCity(city: CitySearchResult) {
        prefs.edit()
            .putBoolean(KEY_MODE_AUTO, false)
            .putString(KEY_CITY_NAME, city.name)
            .putString(KEY_LAT, city.latitude.toString())
            .putString(KEY_LON, city.longitude.toString())
            .remove(KEY_CACHED_TIME)
            .apply()
    }

    fun enableAutoLocationMode() {
        prefs.edit()
            .putBoolean(KEY_MODE_AUTO, true)
            .remove(KEY_CACHED_TIME)
            .apply()
    }

    suspend fun loadWeather(forceRefresh: Boolean = false): WeatherUiState = withContext(Dispatchers.IO) {
        val lang = Strings.currentLanguage(context)
        val cached = getCachedWeatherOrNull()
        val now = System.currentTimeMillis()
        if (!forceRefresh && cached != null && (now - cached.updatedAtMillis) < CACHE_TTL_MS) {
            return@withContext WeatherUiState.Ready(cached)
        }

        val hasPerm = hasLocationPermission()
        val preferAuto = prefs.getBoolean(KEY_MODE_AUTO, hasPerm)
        var targetLat: Double? = null
        var targetLon: Double? = null
        var resolvedCity = getSavedCityName()
        var usedAuto = false

        if (preferAuto && hasPerm) {
            val loc = getDeviceLocation()
            if (loc != null) {
                targetLat = loc.latitude
                targetLon = loc.longitude
                usedAuto = true
                resolvedCity = resolveCityFromCoordinates(loc.latitude, loc.longitude, lang)
                    .ifBlank { resolvedCity.ifBlank { AppL10nServices.weatherNearYou(lang) } }
                prefs.edit()
                    .putBoolean(KEY_MODE_AUTO, true)
                    .putString(KEY_LAT, targetLat.toString())
                    .putString(KEY_LON, targetLon.toString())
                    .putString(KEY_CITY_NAME, resolvedCity)
                    .apply()
            }
        }

        if (targetLat == null || targetLon == null) {
            val savedLat = prefs.getString(KEY_LAT, null)?.toDoubleOrNull()
            val savedLon = prefs.getString(KEY_LON, null)?.toDoubleOrNull()
            if (savedLat != null && savedLon != null) {
                targetLat = savedLat
                targetLon = savedLon
                usedAuto = preferAuto && hasPerm
                if (resolvedCity.isBlank()) resolvedCity = AppL10nServices.weatherSelectedCity(lang)
            }
        }

        if (targetLat == null || targetLon == null) {
            return@withContext if (cached != null) {
                WeatherUiState.Ready(cached)
            } else {
                WeatherUiState.NeedsLocationOrCity
            }
        }

        val fetched = fetchOpenMeteo(targetLat, targetLon, resolvedCity, usedAuto, lang)
        if (fetched != null) {
            prefs.edit()
                .putInt(KEY_CACHED_TEMP, fetched.temperatureC)
                .putInt(KEY_CACHED_CODE, fetched.weatherCode)
                .putString(KEY_CACHED_CITY, fetched.cityName)
                .putLong(KEY_CACHED_TIME, fetched.updatedAtMillis)
                .apply()
            WeatherUiState.Ready(fetched)
        } else if (cached != null) {
            WeatherUiState.Ready(cached)
        } else {
            WeatherUiState.Error(AppL10nServices.weatherUpdateError(lang))
        }
    }

    suspend fun searchCities(query: String): List<CitySearchResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val apiLang = Strings.currentLanguage(context).code
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=$apiLang&format=json"
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string() ?: return@withContext emptyList()
                val json = JSONObject(body)
                val results = json.optJSONArray("results") ?: return@withContext emptyList()
                val list = mutableListOf<CitySearchResult>()
                for (i in 0 until results.length()) {
                    val item = results.optJSONObject(i) ?: continue
                    val name = item.optString("name", "")
                    val lat = item.optDouble("latitude", Double.NaN)
                    val lon = item.optDouble("longitude", Double.NaN)
                    if (name.isBlank() || lat.isNaN() || lon.isNaN()) continue
                    list.add(
                        CitySearchResult(
                            name = name,
                            country = item.optString("country", ""),
                            admin1 = item.optString("admin1", ""),
                            latitude = lat,
                            longitude = lon
                        )
                    )
                }
                list
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fetchOpenMeteo(
        lat: Double,
        lon: Double,
        cityName: String,
        isAutoLocation: Boolean,
        lang: AppLanguage
    ): WeatherInfo? {
        return try {
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code,is_day&timezone=auto"
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string() ?: return null
                val json = JSONObject(body)
                val current = json.optJSONObject("current") ?: return null
                val temp = current.optDouble("temperature_2m", Double.NaN)
                if (temp.isNaN()) return null
                val code = current.optInt("weather_code", 0)
                val isDay = current.optInt("is_day", 1) == 1
                val (emoji, condition) = mapWmoCode(code, isDay, lang)
                WeatherInfo(
                    temperatureC = temp.roundToInt(),
                    weatherCode = code,
                    conditionText = condition,
                    emoji = emoji,
                    cityName = cityName,
                    isAutoLocation = isAutoLocation,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getDeviceLocation(): Location? {
        if (!hasLocationPermission()) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }.filter {
            try {
                lm.isProviderEnabled(it) || it == LocationManager.PASSIVE_PROVIDER
            } catch (_: Exception) {
                false
            }
        }

        var bestLast: Location? = null
        for (provider in providers) {
            val loc = try {
                lm.getLastKnownLocation(provider)
            } catch (_: Exception) {
                null
            }
            if (loc != null && (bestLast == null || loc.time > bestLast.time)) {
                bestLast = loc
            }
        }

        val twoHoursMs = 2 * 60 * 60 * 1000L
        if (bestLast != null && (System.currentTimeMillis() - bestLast.time) < twoHoursMs) {
            return bestLast
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val freshProvider = providers.firstOrNull { it != LocationManager.PASSIVE_PROVIDER }
            if (freshProvider != null) {
                val fresh = withTimeoutOrNull(4500L) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        val signal = CancellationSignal()
                        cont.invokeOnCancellation { signal.cancel() }
                        try {
                            lm.getCurrentLocation(
                                freshProvider,
                                signal,
                                context.mainExecutor
                            ) { location ->
                                if (cont.isActive) cont.resume(location)
                            }
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
                if (fresh != null) return fresh
            }
        }

        return bestLast
    }

    @Suppress("DEPRECATION")
    private fun resolveCityFromCoordinates(lat: Double, lon: Double, lang: AppLanguage): String {
        if (!Geocoder.isPresent()) return ""
        return try {
            val geocoder = Geocoder(context, Strings.localeFor(lang))
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            val addr = addresses?.firstOrNull()
            addr?.locality
                ?: addr?.subAdminArea
                ?: addr?.adminArea
                ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    private fun mapWmoCode(code: Int, isDay: Boolean, lang: AppLanguage): Pair<String, String> {
        val emoji = when (code) {
            0 -> if (isDay) "☀️" else "🌙"
            1 -> if (isDay) "🌤️" else "🌙"
            2 -> "⛅"
            3 -> "☁️"
            45, 48 -> "🌫️"
            51, 53, 55, 56, 57 -> "🌦️"
            61, 63, 65, 66, 67, 80, 81, 82 -> "🌧️"
            71, 73, 75, 77, 85, 86 -> "🌨️"
            95, 96, 99 -> "⛈️"
            else -> "🌡️"
        }
        return emoji to AppL10nServices.weatherCondition(code, lang)
    }
}
