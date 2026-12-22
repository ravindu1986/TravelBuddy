package com.example.data.repository

import com.example.data.remote.OpenMeteoForecastApi
import com.example.data.remote.OpenMeteoGeocodingApi
import com.example.domain.model.DayWeather
import com.example.domain.model.PlaceWeatherState
import com.example.domain.model.VisitingPlace
import com.example.util.TripDateUtil
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class WeatherRepository {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val geocodingApi: OpenMeteoGeocodingApi = Retrofit.Builder()
        .baseUrl("https://geocoding-api.open-meteo.com/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoGeocodingApi::class.java)

    private val forecastApi: OpenMeteoForecastApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoForecastApi::class.java)

    suspend fun fetchPlaceWeather(
        place: VisitingPlace,
        tourStartDate: String
    ): PlaceWeatherState = withContext(Dispatchers.IO) {
        try {
            val geo = geocodingApi.searchLocation(place.name.trim(), count = 1)
            val loc = geo.results?.firstOrNull()
                ?: return@withContext PlaceWeatherState(
                    placeId = place.id,
                    placeName = place.name,
                    isLoading = false,
                    errorMessage = "Location not found for weather lookup"
                )

            val resolvedLabel = listOfNotNull(loc.name, loc.admin1, loc.country)
                .distinct()
                .joinToString(", ")

            val placeStartIso = TripDateUtil.addDaysIso(tourStartDate, place.startDayOffset)
            val placeEndIso = TripDateUtil.addDaysIso(tourStartDate, place.endDayOffset)

            val startDiff = TripDateUtil.daysFromToday(placeStartIso)
            val endDiff = TripDateUtil.daysFromToday(placeEndIso)

            // Open-Meteo supports forecast up to ~15 days ahead and ~5 past days reliably on /v1/forecast
            val withinForecastWindow = endDiff >= -2 && startDiff <= 15

            val queryStart: String
            val queryEnd: String
            val exactDatesMatched: Boolean
            val note: String?

            if (withinForecastWindow) {
                val clampedStartOffset = startDiff.coerceIn(-2, 15)
                val clampedEndOffset = endDiff.coerceIn(clampedStartOffset, 15)
                val today = TripDateUtil.todayIso()
                queryStart = TripDateUtil.addDaysIso(today, clampedStartOffset)
                queryEnd = TripDateUtil.addDaysIso(today, clampedEndOffset)
                exactDatesMatched = (startDiff == clampedStartOffset && endDiff == clampedEndOffset)
                note = if (exactDatesMatched) null else "Partial live forecast shown (16-day window)"
            } else {
                val today = TripDateUtil.todayIso()
                val span = (place.endDayOffset - place.startDayOffset).coerceIn(0, 4)
                queryStart = today
                queryEnd = TripDateUtil.addDaysIso(today, span)
                exactDatesMatched = false
                note = if (startDiff > 15) {
                    "Tour dates >16 days ahead — showing current outlook"
                } else {
                    "Past tour dates — showing current local weather"
                }
            }

            val response = forecastApi.getDailyForecast(
                latitude = loc.latitude,
                longitude = loc.longitude,
                startDate = queryStart,
                endDate = queryEnd
            )

            val daily = response.daily
            if (daily == null || daily.time.isEmpty()) {
                return@withContext PlaceWeatherState(
                    placeId = place.id,
                    placeName = place.name,
                    resolvedLocationName = resolvedLabel,
                    isLoading = false,
                    errorMessage = "No forecast data returned"
                )
            }

            val days = daily.time.indices.map { idx ->
                val code = daily.weatherCode.getOrElse(idx) { 0 }
                val relativeDay = if (exactDatesMatched) {
                    place.startDayOffset + idx
                } else {
                    place.startDayOffset + idx
                }
                DayWeather(
                    isoDate = daily.time[idx],
                    dayOffset = relativeDay,
                    weatherCode = code,
                    conditionLabel = weatherCodeToLabel(code),
                    tempMinC = daily.tempMin.getOrElse(idx) { 20.0 },
                    tempMaxC = daily.tempMax.getOrElse(idx) { 26.0 },
                    rainProbabilityPct = daily.rainProb.getOrElse(idx) { 0 } ?: 0,
                    windMaxKmh = daily.windMax.getOrElse(idx) { 10.0 } ?: 10.0
                )
            }

            PlaceWeatherState(
                placeId = place.id,
                placeName = place.name,
                resolvedLocationName = resolvedLabel,
                isLoading = false,
                errorMessage = null,
                isForecastAvailable = exactDatesMatched,
                note = note,
                dailyForecasts = days
            )
        } catch (e: Exception) {
            PlaceWeatherState(
                placeId = place.id,
                placeName = place.name,
                isLoading = false,
                errorMessage = e.localizedMessage ?: "Unable to fetch weather"
            )
        }
    }

    companion object {
        fun weatherCodeToLabel(code: Int): String = when (code) {
            0 -> "Clear Sky"
            1 -> "Mainly Clear"
            2 -> "Partly Cloudy"
            3 -> "Overcast"
            45, 48 -> "Foggy Mist"
            51, 53, 55 -> "Drizzle"
            56, 57 -> "Freezing Drizzle"
            61, 63, 65 -> "Rain"
            66, 67 -> "Freezing Rain"
            71, 73, 75, 77 -> "Snow"
            80, 81, 82 -> "Rain Showers"
            85, 86 -> "Snow Showers"
            95, 96, 99 -> "Thunderstorm"
            else -> "Fair"
        }
    }
}
