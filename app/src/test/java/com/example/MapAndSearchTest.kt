package com.example

import com.example.data.GeoPoint
import com.example.data.MapMath
import com.example.data.haversineKm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MapAndSearchTest {

    @Test
    fun mercatorRoundTrip_isAccurateForBaku() {
        val lat = 40.4093
        val lon = 49.8671
        val zoom = 14.0

        val px = MapMath.latLonToWorldPixel(lat, lon, zoom)
        val back = MapMath.worldPixelToLatLon(px.x, px.y, zoom)

        assertEquals(lat, back.lat, 0.0001)
        assertEquals(lon, back.lon, 0.0001)
    }

    @Test
    fun mercatorRoundTrip_isAccurateForInternationalCity() {
        val lat = 41.0082 // Istanbul
        val lon = 28.9784
        val zoom = 12.0

        val px = MapMath.latLonToWorldPixel(lat, lon, zoom)
        val back = MapMath.worldPixelToLatLon(px.x, px.y, zoom)

        assertEquals(lat, back.lat, 0.0001)
        assertEquals(lon, back.lon, 0.0001)
    }

    @Test
    fun tileCoordinates_areWithinBounds() {
        val zoom = 13
        val tile = MapMath.latLonToTile(40.4093, 49.8671, zoom)
        val maxTile = (1 shl zoom) - 1
        assertEquals(zoom, tile.z)
        assertTrue(tile.x in 0..maxTile)
        assertTrue(tile.y in 0..maxTile)
    }

    @Test
    fun fitCameraToBounds_centersBetweenOriginAndDestination() {
        val baku = GeoPoint(40.4093, 49.8671)
        val airport = GeoPoint(40.4675, 50.0467)
        val cam = MapMath.fitCameraToBounds(listOf(baku, airport), 1080f, 1920f)

        assertEquals((baku.lat + airport.lat) / 2.0, cam.centerLat, 0.001)
        assertEquals((baku.lon + airport.lon) / 2.0, cam.centerLon, 0.001)
        assertTrue(cam.zoom in 9.0f..14.0f)
    }

    @Test
    fun haversineDistance_bakuToAirport_isRealistic() {
        val dist = haversineKm(40.4093, 49.8671, 40.4675, 50.0467)
        assertTrue("Expected ~16.5 km straight-line, got $dist", dist in 14.0..20.0)
    }

    @Test
    fun metersPerPixel_decreasesAsZoomIncreases() {
        val mppLow = MapMath.metersPerPixel(40.4093, 10.0)
        val mppHigh = MapMath.metersPerPixel(40.4093, 15.0)
        assertTrue(mppHigh < mppLow)
        assertTrue(mppHigh in 2.0..10.0)
    }
}
