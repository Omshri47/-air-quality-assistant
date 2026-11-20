package com.example.data.remote

import android.util.Log
import com.example.data.model.AirQualitySnapshot
import com.example.data.model.AirQualityState
import com.example.data.model.CityOption
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "AirQualityRemote"

@JsonClass(generateAdapter = true)
data class GeocodingResponse(
    val results: List<GeocodingResult>? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingResult(
    val name: String = "",
    val admin1: String? = null,
    val country: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class AirQualityResponse(
    val current: CurrentAirQuality? = null
)

@JsonClass(generateAdapter = true)
data class CurrentAirQuality(
    val time: String? = null,
    @Json(name = "us_aqi") val usAqi: Int? = null,
    @Json(name = "pm2_5") val pm25: Double? = null,
    val pm10: Double? = null,
    @Json(name = "nitrogen_dioxide") val no2: Double? = null
)

@JsonClass(generateAdapter = true)
data class WeatherResponse(
    val current: CurrentWeather? = null
)

@JsonClass(generateAdapter = true)
data class CurrentWeather(
    @Json(name = "temperature_2m") val temperatureC: Double? = null,
    @Json(name = "wind_speed_10m") val windSpeedKmh: Double? = null
)

interface GeocodingApi {
    @GET("v1/search")
    suspend fun searchCities(
        @Query("name") query: String,
        @Query("count") count: Int = 8,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): GeocodingResponse
}

interface OpenMeteoAirApi {
    @GET("v1/air-quality")
    suspend fun getCurrentAirQuality(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "us_aqi,pm2_5,pm10,nitrogen_dioxide"
    ): AirQualityResponse
}

interface OpenMeteoWeatherApi {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,wind_speed_10m"
    ): WeatherResponse
}

class AirQualityRemoteRepository {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val geocodingApi: GeocodingApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeocodingApi::class.java)
    }

    private val airApi: OpenMeteoAirApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://air-quality-api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoAirApi::class.java)
    }

    private val weatherApi: OpenMeteoWeatherApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoWeatherApi::class.java)
    }

    val presetCities: List<CityOption> = listOf(
        CityOption("Salt Lake City", "Utah", "USA", 40.7608, -111.8910),
        CityOption("New Delhi", "Delhi", "India", 28.6139, 77.2090),
        CityOption("Lahore", "Punjab", "Pakistan", 31.5204, 74.3587),
        CityOption("Krakow", "Lesser Poland", "Poland", 50.0647, 19.9450),
        CityOption("Milan", "Lombardy", "Italy", 45.4642, 9.1900),
        CityOption("Beijing", "Beijing", "China", 39.9042, 116.4074),
        CityOption("Santiago", "Metropolitan", "Chile", -33.4489, -70.6693),
        CityOption("Fairbanks", "Alaska", "USA", 64.8378, -147.7164)
    )

    suspend fun searchCities(query: String): List<CityOption> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return presetCities
        return try {
            val response = geocodingApi.searchCities(trimmed)
            response.results.orEmpty()
                .filter { it.name.isNotBlank() }
                .map {
                    CityOption(
                        name = it.name,
                        region = it.admin1.orEmpty(),
                        country = it.country.orEmpty(),
                        latitude = it.latitude,
                        longitude = it.longitude
                    )
                }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "City search failed for '$trimmed': ${e.message}")
            presetCities.filter {
                it.displayName.contains(trimmed, ignoreCase = true)
            }
        }
    }

    suspend fun fetchLiveAirQuality(
        cityName: String,
        latitude: Double,
        longitude: Double
    ): AirQualityState = coroutineScope {
        try {
            val airDeferred = async { airApi.getCurrentAirQuality(latitude, longitude) }
            val weatherDeferred = async {
                runCatching { weatherApi.getCurrentWeather(latitude, longitude) }.getOrNull()
            }

            val airCurrent = airDeferred.await().current
            val weatherCurrent = weatherDeferred.await()?.current

            val aqi = airCurrent?.usAqi
            val pm25 = airCurrent?.pm25
            if (aqi == null || pm25 == null) {
                return@coroutineScope AirQualityState.Unavailable(
                    cityName = cityName,
                    reason = "Live air-quality telemetry was missing for $cityName. Showing general readiness guidance instead of guessing conditions."
                )
            }

            val tempC = weatherCurrent?.temperatureC
            val windKmh = weatherCurrent?.windSpeedKmh
            val inversionNote = when {
                tempC != null && windKmh != null && tempC <= 4.0 && windKmh <= 8.0 ->
                    "Cold, calm air (${String.format(Locale.US, "%.1f", tempC)}°C, ${String.format(Locale.US, "%.0f", windKmh)} km/h wind) — winter temperature inversion can trap wood smoke and traffic exhaust near ground level."
                windKmh != null && windKmh <= 8.0 ->
                    "Light winds (${String.format(Locale.US, "%.0f", windKmh)} km/h) — local pollutants may disperse slowly."
                windKmh != null && windKmh >= 18.0 ->
                    "Breezy conditions (${String.format(Locale.US, "%.0f", windKmh)} km/h) — stronger air mixing may help disperse stagnant smog."
                else ->
                    "Check local municipal monitors alongside model estimates for street-level accuracy."
            }

            val timeLabel = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
            AirQualityState.Live(
                AirQualitySnapshot(
                    cityName = cityName,
                    usAqi = aqi,
                    pm25 = pm25,
                    pm10 = airCurrent.pm10 ?: 0.0,
                    no2 = airCurrent.no2 ?: 0.0,
                    temperatureC = tempC,
                    windSpeedKmh = windKmh,
                    inversionRiskNote = inversionNote,
                    fetchedAtLabel = "Updated $timeLabel"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Live AQI fetch failed for $cityName", e)
            AirQualityState.Unavailable(
                cityName = cityName,
                reason = "Could not reach live air-quality monitors (${e.localizedMessage ?: "network unavailable"}). Never guessing AQI—check local official alerts."
            )
        }
    }
}
