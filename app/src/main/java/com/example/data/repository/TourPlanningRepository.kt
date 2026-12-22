package com.example.data.repository

import android.net.Uri
import com.example.data.remote.OpenMeteoGeocodingApi
import com.example.domain.model.PlaceGeoPoint
import com.example.domain.model.RouteLeg
import com.example.domain.model.TourRoutePlan
import com.example.domain.model.VisitingPlace
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class OsrmRouteResponse(
    val code: String? = null,
    val routes: List<OsrmRouteDto>? = null
)

data class OsrmRouteDto(
    val distance: Double = 0.0,
    val duration: Double = 0.0,
    val legs: List<OsrmLegDto> = emptyList()
)

data class OsrmLegDto(
    val distance: Double = 0.0,
    val duration: Double = 0.0
)

class TourPlanningRepository {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "TripBuddyAndroid/1.0 (HolidayTourPlanner)")
                .build()
            chain.proceed(req)
        }
        .build()

    private val geocodingApi: OpenMeteoGeocodingApi = Retrofit.Builder()
        .baseUrl("https://geocoding-api.open-meteo.com/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoGeocodingApi::class.java)

    private val geoCache = ConcurrentHashMap<String, PlaceGeoPoint>()
    private val imageCache = ConcurrentHashMap<String, String>()

    suspend fun resolveGeoPoint(place: VisitingPlace): PlaceGeoPoint? = withContext(Dispatchers.IO) {
        val key = place.name.trim().lowercase()
        if (key.isBlank()) return@withContext null
        geoCache[key]?.let { cached ->
            return@withContext cached.copy(placeId = place.id, placeName = place.name)
        }
        try {
            val res = geocodingApi.searchLocation(place.name.trim(), count = 1)
            val loc = res.results?.firstOrNull() ?: return@withContext null
            val resolvedName = listOfNotNull(loc.name, loc.admin1, loc.country)
                .distinct()
                .joinToString(", ")
            val point = PlaceGeoPoint(
                placeId = place.id,
                placeName = place.name,
                resolvedName = resolvedName,
                latitude = loc.latitude,
                longitude = loc.longitude
            )
            geoCache[key] = point
            point
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchDestinationImageUrl(placeName: String): String? = withContext(Dispatchers.IO) {
        val clean = placeName.trim()
        if (clean.isBlank()) return@withContext null
        val cacheKey = clean.lowercase()
        imageCache[cacheKey]?.let { return@withContext it }

        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url =
                "https://en.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrlimit=4&prop=pageimages&pithumbsize=1280&pilicense=any&format=json"
            val request = Request.Builder().url(url).build()
            okHttp.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val root = JSONObject(body)
                val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return@withContext null

                var bestThumb: String? = null
                var bestIndex = Int.MAX_VALUE
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val page = pages.optJSONObject(keys.next()) ?: continue
                    val index = page.optInt("index", Int.MAX_VALUE)
                    val thumb = page.optJSONObject("thumbnail")?.optString("source")
                    if (!thumb.isNullOrBlank() && index < bestIndex) {
                        bestIndex = index
                        bestThumb = thumb
                    }
                }
                if (!bestThumb.isNullOrBlank()) {
                    imageCache[cacheKey] = bestThumb
                }
                bestThumb
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun buildRoutePlan(
        places: List<VisitingPlace>,
        startingPoint: String = "",
        endingPoint: String = ""
    ): TourRoutePlan = withContext(Dispatchers.IO) {
        val cleanStart = startingPoint.trim()
        val cleanEnd = endingPoint.trim()
        val routeNodes = buildRouteSequence(
            places = places,
            startingPoint = cleanStart,
            endingPoint = cleanEnd,
            tourId = places.firstOrNull()?.tourId ?: 0L
        )
        if (routeNodes.isEmpty()) {
            return@withContext TourRoutePlan(
                startingPoint = cleanStart,
                endingPoint = cleanEnd,
                hasExplicitStart = cleanStart.isNotBlank(),
                hasExplicitEnd = cleanEnd.isNotBlank()
            )
        }
        val geoMap = mutableMapOf<Long, PlaceGeoPoint>()
        routeNodes.forEach { node ->
            resolveGeoPoint(node)?.let { geoMap[node.id] = it }
        }

        val legs = computeLegs(routeNodes, geoMap)
        val optimizedNodes = optimizeBestRoute(
            places = routeNodes,
            geoMap = geoMap,
            lockEnd = cleanEnd.isNotBlank()
        )
        val optimizedRealPlaces = optimizedNodes.filter { it.id >= 0L }
        val canOptimize = optimizedRealPlaces.map { it.id } != places.map { it.id }
        val totalKm = (legs.sumOf { it.distanceKm } * 10.0).roundToInt() / 10.0
        val totalMins = legs.sumOf { it.durationMinutes }
        val mapsUrl = buildGoogleMapsDirectionsUrl(routeNodes, geoMap)

        TourRoutePlan(
            orderedPlaces = routeNodes,
            optimizedPlaces = optimizedRealPlaces,
            legs = legs,
            totalDistanceKm = totalKm,
            totalDurationMinutes = totalMins,
            googleMapsUrl = mapsUrl,
            canOptimizeOrder = canOptimize,
            isLoading = false,
            errorMessage = null,
            startingPoint = cleanStart,
            endingPoint = cleanEnd,
            hasExplicitStart = cleanStart.isNotBlank(),
            hasExplicitEnd = cleanEnd.isNotBlank()
        )
    }

    private fun computeLegs(
        places: List<VisitingPlace>,
        geoMap: Map<Long, PlaceGeoPoint>
    ): List<RouteLeg> {
        if (places.size < 2) return emptyList()

        // Try OSRM multi-waypoint driving route first
        val allHaveCoords = places.all { geoMap.containsKey(it.id) }
        if (allHaveCoords) {
            val osrmLegs = fetchOsrmLegs(places, geoMap)
            if (osrmLegs != null && osrmLegs.size == places.size - 1) {
                return osrmLegs
            }
        }

        // Reliable Haversine + road-winding-factor fallback
        return (0 until places.size - 1).map { i ->
            val from = places[i]
            val to = places[i + 1]
            val p1 = geoMap[from.id]
            val p2 = geoMap[to.id]
            if (p1 != null && p2 != null) {
                val straightKm = haversineKm(p1.latitude, p1.longitude, p2.latitude, p2.longitude)
                val roadKm = ((straightKm * 1.28) * 10.0).roundToInt() / 10.0
                val estMinutes = ((roadKm / 46.0) * 60.0).roundToInt().coerceAtLeast(if (roadKm > 0.2) 5 else 0)
                RouteLeg(
                    fromPlace = from,
                    toPlace = to,
                    distanceKm = roadKm,
                    durationMinutes = estMinutes,
                    isRoadRouted = false
                )
            } else {
                RouteLeg(
                    fromPlace = from,
                    toPlace = to,
                    distanceKm = 0.0,
                    durationMinutes = 0,
                    isRoadRouted = false
                )
            }
        }
    }

    private fun fetchOsrmLegs(
        places: List<VisitingPlace>,
        geoMap: Map<Long, PlaceGeoPoint>
    ): List<RouteLeg>? {
        return try {
            val coordString = places.joinToString(";") { place ->
                val g = geoMap[place.id]!!
                "${g.longitude},${g.latitude}"
            }
            val url = "https://router.project-osrm.org/route/v1/driving/$coordString?overview=false"
            val request = Request.Builder().url(url).build()
            okHttp.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = resp.body?.string() ?: return null
                val parsed = moshi.adapter(OsrmRouteResponse::class.java).fromJson(json) ?: return null
                val route = parsed.routes?.firstOrNull() ?: return null
                if (route.legs.size != places.size - 1) return null

                route.legs.mapIndexed { idx, leg ->
                    val km = ((leg.distance / 1000.0) * 10.0).roundToInt() / 10.0
                    val mins = (leg.duration / 60.0).roundToInt().coerceAtLeast(1)
                    RouteLeg(
                        fromPlace = places[idx],
                        toPlace = places[idx + 1],
                        distanceKm = km,
                        durationMinutes = mins,
                        isRoadRouted = true
                    )
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        const val STARTING_POINT_ID = -1001L
        const val ENDING_POINT_ID = -1002L

        /**
         * Builds the full ordered route sequence by optionally prepending a synthetic starting
         * point and appending a synthetic end point without duplicating matching boundary stops.
         */
        fun buildRouteSequence(
            places: List<VisitingPlace>,
            startingPoint: String,
            endingPoint: String,
            tourId: Long = 0L
        ): List<VisitingPlace> {
            val cleanStart = startingPoint.trim()
            val cleanEnd = endingPoint.trim()
            val result = mutableListOf<VisitingPlace>()

            val firstMatchesStart = cleanStart.isNotBlank() &&
                places.firstOrNull()?.name?.trim()?.equals(cleanStart, ignoreCase = true) == true
            if (cleanStart.isNotBlank() && !firstMatchesStart) {
                result.add(
                    VisitingPlace(
                        id = STARTING_POINT_ID,
                        tourId = tourId,
                        name = cleanStart,
                        startDayOffset = 0,
                        endDayOffset = 0,
                        notes = "Starting point",
                        sortOrder = -1
                    )
                )
            }

            result.addAll(places)

            val lastMatchesEnd = cleanEnd.isNotBlank() &&
                places.lastOrNull()?.name?.trim()?.equals(cleanEnd, ignoreCase = true) == true
            val singleSameRoundTrip = places.isEmpty() &&
                cleanStart.isNotBlank() &&
                cleanEnd.equals(cleanStart, ignoreCase = true)
            val singlePlaceMatchesBoth = places.size == 1 &&
                places.first().name.trim().equals(cleanStart, ignoreCase = true) &&
                cleanEnd.equals(cleanStart, ignoreCase = true)

            if (cleanEnd.isNotBlank() && !lastMatchesEnd && !singleSameRoundTrip && !singlePlaceMatchesBoth) {
                val endDay = places.maxOfOrNull { it.endDayOffset } ?: 0
                result.add(
                    VisitingPlace(
                        id = ENDING_POINT_ID,
                        tourId = tourId,
                        name = cleanEnd,
                        startDayOffset = endDay,
                        endDayOffset = endDay,
                        notes = "End point",
                        sortOrder = Int.MAX_VALUE
                    )
                )
            }

            return result
        }

        fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6371.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return r * c
        }

        /**
         * Plans the shortest visiting order keeping the starting destination anchored at index 0
         * (and optionally the ending destination anchored at the last index when [lockEnd] is true),
         * using nearest-neighbor + 2-opt improvement over resolved coordinates.
         */
        fun optimizeBestRoute(
            places: List<VisitingPlace>,
            geoMap: Map<Long, PlaceGeoPoint>,
            lockEnd: Boolean = false
        ): List<VisitingPlace> {
            if (places.size <= 2) return places
            val withCoords = places.filter { geoMap.containsKey(it.id) }
            if (withCoords.size <= 2) return places
            val withoutCoords = places.filterNot { geoMap.containsKey(it.id) }

            val effectiveLockEnd = lockEnd && withCoords.size >= 3
            val fixedEnd = if (effectiveLockEnd) withCoords.last() else null
            val remaining = (if (effectiveLockEnd) withCoords.subList(1, withCoords.lastIndex) else withCoords.drop(1))
                .toMutableList()
            val route = mutableListOf(withCoords.first())
            while (remaining.isNotEmpty()) {
                val last = geoMap[route.last().id]!!
                val nextIdx = remaining.indices.minByOrNull { idx ->
                    val candidate = geoMap[remaining[idx].id]!!
                    haversineKm(last.latitude, last.longitude, candidate.latitude, candidate.longitude)
                } ?: 0
                route.add(remaining.removeAt(nextIdx))
            }
            if (fixedEnd != null) {
                route.add(fixedEnd)
            }

            // 2-opt pass keeping route[0] anchored (and route.last() anchored when effectiveLockEnd is true)
            val upperExclusive = if (effectiveLockEnd) route.size - 1 else route.size
            val minSizeForTwoOpt = if (effectiveLockEnd) 5 else 4
            var improved = true
            while (improved && route.size >= minSizeForTwoOpt) {
                improved = false
                for (i in 1 until upperExclusive - 1) {
                    for (j in i + 1 until upperExclusive) {
                        val a = geoMap[route[i - 1].id]!!
                        val b = geoMap[route[i].id]!!
                        val c = geoMap[route[j].id]!!
                        val currentDist = haversineKm(a.latitude, a.longitude, b.latitude, b.longitude) +
                            if (j + 1 < route.size) {
                                val d = geoMap[route[j + 1].id]!!
                                haversineKm(c.latitude, c.longitude, d.latitude, d.longitude)
                            } else 0.0
                        val newDist = haversineKm(a.latitude, a.longitude, c.latitude, c.longitude) +
                            if (j + 1 < route.size) {
                                val d = geoMap[route[j + 1].id]!!
                                haversineKm(b.latitude, b.longitude, d.latitude, d.longitude)
                            } else 0.0
                        if (newDist + 0.1 < currentDist) {
                            route.subList(i, j + 1).reverse()
                            improved = true
                        }
                    }
                }
            }

            return route + withoutCoords
        }

        fun buildGoogleMapsDirectionsUrl(
            places: List<VisitingPlace>,
            geoMap: Map<Long, PlaceGeoPoint> = emptyMap()
        ): String? {
            if (places.isEmpty()) return null
            fun queryFor(p: VisitingPlace): String {
                val g = geoMap[p.id]
                return if (g != null) "${g.latitude},${g.longitude}" else p.name.trim()
            }

            if (places.size == 1) {
                val q = Uri.encode(queryFor(places.first()))
                return "https://www.google.com/maps/search/?api=1&query=$q"
            }

            val origin = Uri.encode(queryFor(places.first()))
            val destination = Uri.encode(queryFor(places.last()))
            val waypoints = if (places.size > 2) {
                places.subList(1, places.size - 1)
                    .joinToString("|") { queryFor(it) }
                    .let { Uri.encode(it) }
            } else null

            return buildString {
                append("https://www.google.com/maps/dir/?api=1")
                append("&origin=").append(origin)
                append("&destination=").append(destination)
                if (!waypoints.isNullOrBlank()) {
                    append("&waypoints=").append(waypoints)
                }
                append("&travelmode=driving")
            }
        }

        fun formatDuration(minutes: Int): String {
            if (minutes <= 0) return "--"
            val h = minutes / 60
            val m = minutes % 60
            return when {
                h > 0 && m > 0 -> "${h}h ${m}m"
                h > 0 -> "${h}h"
                else -> "${m}m"
            }
        }
    }
}
