package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val destinationName: String,
    val modeName: String,
    val distanceKm: Double,
    val durationSec: Int,
    val maxSpeedKmh: Int,
    val riskScore: Int,
    val timestampMs: Long
)

@Entity(tableName = "trip_plans")
data class TripPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val destinationName: String,
    val departureTime: String,
    val createdAtMs: Long,
    val statusNote: String
)

@Entity(tableName = "crash_incidents")
data class CrashIncidentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val location: String,
    val status: String, // "Davam edir" or "Təmizləndi"
    val helperCount: Int,
    val lat: Double,
    val lon: Double,
    val timestampMs: Long
)

@Entity(tableName = "offline_map_state")
data class OfflineMapEntity(
    @PrimaryKey val regionId: String,
    val regionName: String,
    val isDownloaded: Boolean,
    val sizeMb: Int,
    val updatedAtMs: Long
)

@Dao
interface SafeRouteDao {
    // Trips (72h retention)
    @Query("SELECT * FROM trips ORDER BY timestampMs DESC")
    fun observeTrips(): Flow<List<TripEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrip(trip: TripEntity)

    @Query("DELETE FROM trips WHERE id = :id")
    suspend fun deleteTrip(id: Long)

    @Query("DELETE FROM trips")
    suspend fun clearAllTrips()

    @Query("DELETE FROM trips WHERE timestampMs < :cutoffMs")
    suspend fun pruneOldTrips(cutoffMs: Long)

    // Trip Plans
    @Query("SELECT * FROM trip_plans ORDER BY createdAtMs DESC")
    fun observePlans(): Flow<List<TripPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: TripPlanEntity)

    @Query("DELETE FROM trip_plans WHERE id = :id")
    suspend fun deletePlan(id: Long)

    @Query("UPDATE trip_plans SET statusNote = :status WHERE id = :id")
    suspend fun updatePlanStatus(id: Long, status: String)

    // Crash Incidents
    @Query("SELECT * FROM crash_incidents ORDER BY timestampMs DESC")
    fun observeCrashes(): Flow<List<CrashIncidentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrash(incident: CrashIncidentEntity)

    @Query("UPDATE crash_incidents SET helperCount = helperCount + 1 WHERE id = :id")
    suspend fun incrementHelper(id: Long)

    @Query("UPDATE crash_incidents SET status = 'Təmizləndi' WHERE id = :id")
    suspend fun markCrashCleared(id: Long)

    // Offline Map
    @Query("SELECT * FROM offline_map_state WHERE regionId = 'baku' LIMIT 1")
    fun observeBakuOfflineMap(): Flow<OfflineMapEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveOfflineMap(entity: OfflineMapEntity)
}

@Database(
    entities = [
        TripEntity::class,
        TripPlanEntity::class,
        CrashIncidentEntity::class,
        OfflineMapEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun safeRouteDao(): SafeRouteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "saferoute_midnight.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
