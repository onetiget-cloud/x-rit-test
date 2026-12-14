package com.example.data

import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

data class GeoPoint(val lat: Double, val lon: Double)

data class WorldPixel(val x: Double, val y: Double)

data class TileCoord(val z: Int, val x: Int, val y: Int)

data class MapCamera(
    val centerLat: Double = 40.4093,
    val centerLon: Double = 49.8671,
    val zoom: Float = 12.2f
)

object MapMath {
    const val TILE_SIZE = 256.0
    const val MIN_LAT = -85.05112878
    const val MAX_LAT = 85.05112878

    fun clampLat(lat: Double): Double = lat.coerceIn(MIN_LAT, MAX_LAT)

    fun wrapLon(lon: Double): Double {
        var wrapped = lon
        while (wrapped < -180.0) wrapped += 360.0
        while (wrapped > 180.0) wrapped -= 360.0
        return wrapped
    }

    fun latLonToWorldPixel(lat: Double, lon: Double, zoom: Double): WorldPixel {
        val cLat = clampLat(lat)
        val cLon = wrapLon(lon)
        val scale = TILE_SIZE * 2.0.pow(zoom)
        val x = (cLon + 180.0) / 360.0 * scale
        val latRad = Math.toRadians(cLat)
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * scale
        return WorldPixel(x, y)
    }

    fun worldPixelToLatLon(px: Double, py: Double, zoom: Double): GeoPoint {
        val scale = TILE_SIZE * 2.0.pow(zoom)
        val lon = px / scale * 360.0 - 180.0
        val n = PI - 2.0 * PI * py / scale
        val lat = Math.toDegrees(atan(sinh(n)))
        return GeoPoint(clampLat(lat), wrapLon(lon))
    }

    fun latLonToTile(lat: Double, lon: Double, zoom: Int): TileCoord {
        val world = latLonToWorldPixel(lat, lon, zoom.toDouble())
        val maxTile = (1 shl zoom) - 1
        val tx = (world.x / TILE_SIZE).toInt().coerceIn(0, maxTile)
        val ty = (world.y / TILE_SIZE).toInt().coerceIn(0, maxTile)
        return TileCoord(zoom, tx, ty)
    }

    fun fitCameraToBounds(
        points: List<GeoPoint>,
        widthPx: Float,
        heightPx: Float,
        paddingRatio: Float = 0.28f
    ): MapCamera {
        if (points.isEmpty()) return MapCamera()
        if (points.size == 1) {
            return MapCamera(points.first().lat, points.first().lon, 15.0f)
        }
        val minLat = points.minOf { it.lat }
        val maxLat = points.maxOf { it.lat }
        val minLon = points.minOf { it.lon }
        val maxLon = points.maxOf { it.lon }
        val centerLat = (minLat + maxLat) / 2.0
        val centerLon = (minLon + maxLon) / 2.0

        val usableW = max(120f, widthPx * (1f - paddingRatio))
        val usableH = max(120f, heightPx * (1f - paddingRatio * 1.4f))

        // Estimate zoom level in Web Mercator
        val lonFraction = max(0.0002, (maxLon - minLon) / 360.0)
        val latRadMax = Math.toRadians(clampLat(maxLat))
        val latRadMin = Math.toRadians(clampLat(minLat))
        val mercMax = asinh(tan(latRadMax))
        val mercMin = asinh(tan(latRadMin))
        val latFraction = max(0.0002, (mercMax - mercMin) / (2.0 * PI))

        val zoomX = ln(usableW / (TILE_SIZE * lonFraction)) / ln(2.0)
        val zoomY = ln(usableH / (TILE_SIZE * latFraction)) / ln(2.0)
        val zoom = min(zoomX, zoomY).coerceIn(3.5, 16.5).toFloat()

        return MapCamera(centerLat, centerLon, zoom)
    }

    fun metersPerPixel(lat: Double, zoom: Double): Double {
        val earthCircumferenceM = 40_075_016.686
        return cos(Math.toRadians(clampLat(lat))) * earthCircumferenceM / (TILE_SIZE * 2.0.pow(zoom))
    }
}
