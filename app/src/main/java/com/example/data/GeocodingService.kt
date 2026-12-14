package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class OsrmRouteResult(
    val points: List<GeoPoint>,
    val distanceKm: Double,
    val durationMin: Int,
    val firstInstruction: String,
    val firstTurnDistanceM: Int
)

object GeocodingService {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    // Descriptive User-Agent required by OpenStreetMap tile & Nominatim policies
    private const val USER_AGENT = "SafeRouteMidnight/1.0 (contact@saferoute.app)"

    private val tileCache = object : LruCache<String, Bitmap>(180) {}

    /**
     * Searches any address globally with ZERO API key required.
     * Tries Photon (Komoot, fast & typo-tolerant) first, then OpenStreetMap Nominatim as fallback.
     */
    suspend fun searchAddresses(
        query: String,
        biasLat: Double = 40.4093,
        biasLon: Double = 49.8671
    ): List<BakuPlace> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()

        // 1. Try Photon (Komoot) — free, fast, no API key, no strict rate limits
        val photonResults = searchPhoton(clean, biasLat, biasLon)
        if (photonResults.isNotEmpty()) return@withContext photonResults

        // 2. Fallback to OpenStreetMap Nominatim — free, no API key
        searchNominatim(clean)
    }

    private fun searchPhoton(query: String, biasLat: Double, biasLon: Double): List<BakuPlace> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://photon.komoot.io/api/?q=$encoded&limit=10&lat=$biasLat&lon=$biasLon"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string() ?: return emptyList()
                parsePhotonJson(body)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun searchNominatim(query: String): List<BakuPlace> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&q=$encoded&limit=10&addressdetails=1&accept-language=az,en,ru"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string() ?: return emptyList()
                parseNominatimJson(body)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun parsePhotonJson(json: String): List<BakuPlace> {
        val out = mutableListOf<BakuPlace>()
        val root = JSONObject(json)
        val features = root.optJSONArray("features") ?: return out
        for (i in 0 until features.length()) {
            val feat = features.optJSONObject(i) ?: continue
            val geom = feat.optJSONObject("geometry") ?: continue
            val coords = geom.optJSONArray("coordinates") ?: continue
            if (coords.length() < 2) continue
            val lon = coords.optDouble(0, Double.NaN)
            val lat = coords.optDouble(1, Double.NaN)
            if (lat.isNaN() || lon.isNaN()) continue

            val props = feat.optJSONObject("properties") ?: continue
            val name = props.optString("name").trim()
                .ifBlank { props.optString("street").trim() }
                .ifBlank { props.optString("city").trim() }
            if (name.isBlank()) continue

            val subtitleParts = listOfNotNull(
                props.optString("street").takeIf { it.isNotBlank() && it != name },
                props.optString("housenumber").takeIf { it.isNotBlank() },
                props.optString("district").takeIf { it.isNotBlank() },
                props.optString("city").takeIf { it.isNotBlank() && it != name },
                props.optString("country").takeIf { it.isNotBlank() }
            )
            val subtitle = subtitleParts.joinToString(", ").ifBlank {
                props.optString("osm_value").replaceFirstChar { it.uppercase() }
            }
            val osmId = props.optLong("osm_id", i.toLong())
            out.add(
                BakuPlace(
                    id = "osm_ph_${osmId}_$i",
                    name = name,
                    category = subtitle,
                    lat = lat,
                    lon = lon
                )
            )
        }
        return out
    }

    fun parseNominatimJson(json: String): List<BakuPlace> {
        val out = mutableListOf<BakuPlace>()
        val arr = JSONArray(json)
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val lat = obj.optString("lat").toDoubleOrNull() ?: continue
            val lon = obj.optString("lon").toDoubleOrNull() ?: continue
            val displayName = obj.optString("display_name").trim()
            val name = obj.optString("name").trim().ifBlank {
                displayName.substringBefore(",").trim()
            }
            if (name.isBlank()) continue
            val subtitle = displayName
                .split(",")
                .drop(1)
                .take(3)
                .joinToString(", ") { it.trim() }
                .ifBlank { obj.optString("type").replaceFirstChar { it.uppercase() } }
            val placeId = "osm_nm_${obj.optLong("place_id", i.toLong())}_$i"
            out.add(
                BakuPlace(
                    id = placeId,
                    name = name,
                    category = subtitle,
                    lat = lat,
                    lon = lon
                )
            )
        }
        return out
    }

    suspend fun reverseGeocode(lat: Double, lon: Double): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val url = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&accept-language=az,en,ru"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val body = resp.body?.string() ?: return@withContext null
                val obj = JSONObject(body)
                val displayName = obj.optString("display_name").trim()
                val name = obj.optString("name").trim()
                    .ifBlank { displayName.substringBefore(",").trim() }
                    .ifBlank { return@withContext null }
                val subtitle = displayName
                    .split(",")
                    .drop(1)
                    .take(3)
                    .joinToString(", ") { it.trim() }
                    .ifBlank { String.format(java.util.Locale.US, "%.5f, %.5f", lat, lon) }
                name to subtitle
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchRoadRoute(
        originLat: Double,
        originLon: Double,
        destLat: Double,
        destLon: Double,
        mode: TravelMode
    ): OsrmRouteResult? = withContext(Dispatchers.IO) {
        val profile = when (mode) {
            TravelMode.CAR -> "driving"
            TravelMode.WALK -> "foot"
            TravelMode.BIKE -> "bike"
        }
        val url = "https://router.project-osrm.org/route/v1/$profile/" +
            "$originLon,$originLat;$destLon,$destLat?overview=full&geometries=geojson&steps=true"
        try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val body = resp.body?.string() ?: return@withContext null
                parseOsrmRouteJson(body)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun parseOsrmRouteJson(json: String): OsrmRouteResult? {
        val root = JSONObject(json)
        if (root.optString("code") != "Ok") return null
        val routes = root.optJSONArray("routes") ?: return null
        val first = routes.optJSONObject(0) ?: return null
        val distanceKm = first.optDouble("distance", 0.0) / 1000.0
        val durationMin = (first.optDouble("duration", 0.0) / 60.0).toInt().coerceAtLeast(1)

        val coords = first.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return null
        val pts = mutableListOf<GeoPoint>()
        for (i in 0 until coords.length()) {
            val pair = coords.optJSONArray(i) ?: continue
            if (pair.length() < 2) continue
            val lon = pair.optDouble(0)
            val lat = pair.optDouble(1)
            pts.add(GeoPoint(lat, lon))
        }
        if (pts.size < 2) return null

        var instruction = "Marşrut üzrə düz davam et"
        var turnDist = 250
        val legs = first.optJSONArray("legs")
        val steps = legs?.optJSONObject(0)?.optJSONArray("steps")
        if (steps != null && steps.length() > 1) {
            val step = steps.optJSONObject(1) ?: steps.optJSONObject(0)
            val roadName = step?.optString("name").orEmpty().trim()
            val maneuverType = step?.optJSONObject("maneuver")?.optString("type").orEmpty()
            val modifier = step?.optJSONObject("maneuver")?.optString("modifier").orEmpty()
            turnDist = step?.optDouble("distance", 250.0)?.toInt()?.coerceAtLeast(20) ?: 250
            val dirAz = when {
                modifier.contains("right") -> "sağa dön"
                modifier.contains("left") -> "sola dön"
                maneuverType == "roundabout" -> "dairədən çıx"
                else -> "düz davam et"
            }
            instruction = if (roadName.isNotBlank()) "$roadName ilə $dirAz" else dirAz.replaceFirstChar { it.uppercase() }
        }

        return OsrmRouteResult(
            points = pts,
            distanceKm = distanceKm,
            durationMin = durationMin,
            firstInstruction = instruction,
            firstTurnDistanceM = turnDist
        )
    }

    fun getCachedTile(z: Int, x: Int, y: Int): Bitmap? {
        return tileCache.get("$z/$x/$y")
    }

    /**
     * Fetches 100% free, ZERO-API-KEY map tiles (OpenStreetMap & Esri World Street Map fallback).
     * Never uses CartoDB or any service that requires an API key.
     */
    suspend fun fetchTileBitmap(z: Int, x: Int, y: Int): Bitmap? = withContext(Dispatchers.IO) {
        val key = "$z/$x/$y"
        tileCache.get(key)?.let { return@withContext it }

        val urls = listOf(
            // OpenStreetMap Standard (no API key)
            "https://tile.openstreetmap.org/$z/$x/$y.png",
            // OpenStreetMap Humanitarian (no API key)
            "https://a.tile.openstreetmap.fr/hot/$z/$x/$y.png",
            // Esri World Street Map (free public tiles, no API key — note z/y/x order)
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/$z/$y/$x"
        )
        for (url in urls) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val contentType = resp.header("Content-Type").orEmpty()
                        if (contentType.contains("image") || contentType.isBlank()) {
                            val bytes = resp.body?.bytes()
                            if (bytes != null && bytes.size > 1000) {
                                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                if (bmp != null) {
                                    tileCache.put(key, bmp)
                                    return@withContext bmp
                                }
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Try next free mirror
            }
        }
        null
    }
}
