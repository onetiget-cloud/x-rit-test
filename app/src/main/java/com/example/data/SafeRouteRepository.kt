package com.example.data

import kotlinx.coroutines.flow.Flow

class SafeRouteRepository(private val dao: SafeRouteDao) {
    val trips: Flow<List<TripEntity>> = dao.observeTrips()
    val plans: Flow<List<TripPlanEntity>> = dao.observePlans()
    val crashes: Flow<List<CrashIncidentEntity>> = dao.observeCrashes()
    val offlineMap: Flow<OfflineMapEntity?> = dao.observeBakuOfflineMap()

    suspend fun pruneTripsOlderThan72h() {
        val cutoff = System.currentTimeMillis() - (72L * 60L * 60L * 1000L)
        dao.pruneOldTrips(cutoff)
    }

    suspend fun saveTrip(trip: TripEntity) {
        dao.insertTrip(trip)
        pruneTripsOlderThan72h()
    }

    suspend fun deleteTrip(id: Long) = dao.deleteTrip(id)

    suspend fun clearAllTrips() = dao.clearAllTrips()

    suspend fun addPlan(destination: String, departureTime: String, note: String) {
        dao.insertPlan(
            TripPlanEntity(
                destinationName = destination,
                departureTime = departureTime,
                createdAtMs = System.currentTimeMillis(),
                statusNote = note
            )
        )
    }

    suspend fun deletePlan(id: Long) = dao.deletePlan(id)

    suspend fun updatePlanStatus(id: Long, status: String) = dao.updatePlanStatus(id, status)

    suspend fun reportCrash(type: String, location: String, lat: Double, lon: Double) {
        dao.insertCrash(
            CrashIncidentEntity(
                type = type,
                location = location,
                status = "Davam edir",
                helperCount = 0,
                lat = lat,
                lon = lon,
                timestampMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun helpOnCrash(id: Long) = dao.incrementHelper(id)

    suspend fun markCrashCleared(id: Long) = dao.markCrashCleared(id)

    suspend fun setBakuOfflineDownloaded(downloaded: Boolean) {
        dao.saveOfflineMap(
            OfflineMapEntity(
                regionId = "baku",
                regionName = "Bakı və Abşeron",
                isDownloaded = downloaded,
                sizeMb = 48,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }
}
