package com.example.viewmodel

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveSheet
import com.example.data.AlertSettings
import com.example.data.AppDatabase
import com.example.data.BAKU_PLACES
import com.example.data.BAKU_RADARS
import com.example.data.BakuPlace
import com.example.data.CrashIncidentEntity
import com.example.data.GeocodingService
import com.example.data.HazardEvent
import com.example.data.MapLayerState
import com.example.data.NotificationLogItem
import com.example.data.RadarCamera
import com.example.data.RiskInfo
import com.example.data.RouteOption
import com.example.data.SafeRouteRepository
import com.example.data.ThemeMode
import com.example.data.TravelMode
import com.example.data.TripEntity
import com.example.data.TripPlanEntity
import com.example.data.VehicleProfile
import com.example.data.WeatherState
import com.example.data.buildRouteOptions
import com.example.data.calculateRisk
import com.example.data.haversineKm
import com.example.data.resolveIsDarkTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

data class AltRouteSuggestion(
    val routeId: String,
    val routeTitle: String,
    val reason: String,
    val savedMinutes: Int
)

data class SafeRouteUiState(
    val currentLat: Double = 40.4093,
    val currentLon: Double = 49.8671,
    val gpsAccuracyM: Int = 18,
    val hasGpsFix: Boolean = false,
    val locationPermissionGranted: Boolean = false,
    val notificationPermissionGranted: Boolean = false,
    val speedKmh: Int = 0,
    val maxSpeedKmh: Int = 0,
    val distanceKm: Double = 0.0,
    val elapsedSec: Int = 0,
    val isTracking: Boolean = false,
    val isDriverMode: Boolean = false,
    val isNav3D: Boolean = true,
    val isPinDropMode: Boolean = false,
    val isTelemetryExpanded: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val isDarkTheme: Boolean = resolveIsDarkTheme(ThemeMode.AUTO),
    val radars: List<RadarCamera> = BAKU_RADARS,
    val currentSpeedLimitKmh: Int = 60,
    val nearbyRadarWarning: String? = null,
    val trafficStatusLabel: String = "Orta sıxlıq • 40 km/s",
    val altRouteSuggestion: AltRouteSuggestion? = null,
    val liveRouteConditionsNote: String? = null,
    val trackPoints: List<com.example.data.GeoPoint> = emptyList(),
    val selectedPlace: BakuPlace = BAKU_PLACES.first(),
    val destination: BakuPlace? = null,
    val searchQuery: String = "",
    val isSearchExpanded: Boolean = false,
    val remoteSearchResults: List<BakuPlace> = emptyList(),
    val isSearchingAddresses: Boolean = false,
    val isHazardPickerOpen: Boolean = false,
    val travelMode: TravelMode = TravelMode.CAR,
    val vehicleProfile: VehicleProfile = VehicleProfile.SEDAN,
    val routes: List<RouteOption> = emptyList(),
    val selectedRouteId: String = "green_safe",
    val weather: WeatherState = WeatherState(),
    val risk: RiskInfo = calculateRisk(WeatherState(), VehicleProfile.SEDAN, 0),
    val aiAnalysisText: String = "",
    val layers: MapLayerState = MapLayerState(),
    val alertSettings: AlertSettings = AlertSettings(),
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val hazards: List<HazardEvent> = defaultHazards(),
    val notificationLogs: List<NotificationLogItem> = defaultNotificationLogs(),
    val trips: List<TripEntity> = emptyList(),
    val plans: List<TripPlanEntity> = emptyList(),
    val crashes: List<CrashIncidentEntity> = emptyList(),
    val crashCountdownActive: Boolean = false,
    val crashCountdownSec: Int = 10,
    val statusBannerMessage: String? = null,
    val hasUnreadAlert: Boolean = true,
    val recenterTrigger: Int = 0,
    val cameraFitTrigger: Int = 0
) {
    val selectedRoute: RouteOption?
        get() = routes.find { it.id == selectedRouteId } ?: routes.firstOrNull()
    val isOnline: Boolean
        get() = true
    val isSpeeding: Boolean
        get() = speedKmh > currentSpeedLimitKmh
    val activeCrashCount: Int
        get() = crashes.count { it.status == "Davam edir" }
}

private fun defaultHazards(): List<HazardEvent> = listOf(
    HazardEvent("h1", "Tıxac", "Heydər Əliyev pr., Koroğlu yönü", "5 dəq əvvəl", 40.4150, 49.9000),
    HazardEvent("h2", "Kamera", "Babək pr., sürət 80 km/s", "Aktiv", 40.3910, 49.9200),
    HazardEvent("h3", "Polis", "Zığ şossesi postu", "12 dəq əvvəl", 40.3710, 49.9780),
    HazardEvent("h4", "Duman", "Sahil zolağı boyunca", "18 dəq əvvəl", 40.3652, 49.8550)
)

private fun defaultNotificationLogs(): List<NotificationLogItem> = listOf(
    NotificationLogItem(
        id = "n1",
        title = "Külək Xəbərdarlığı",
        body = "Abşeron yarımadasında şimal-qərb küləyi 7 m/s sürətlə əsir.",
        timeLabel = "İndi",
        severity = "Orta"
    ),
    NotificationLogItem(
        id = "n2",
        title = "Yol Vəziyyəti",
        body = "Heydər Əliyev prospektində sıxlıq müşahidə olunur.",
        timeLabel = "5 dəq əvvəl",
        severity = "Məlumat"
    )
)

class SafeRouteViewModel(application: Application) : AndroidViewModel(application),
    TextToSpeech.OnInitListener, SensorEventListener {

    private val repo = SafeRouteRepository(AppDatabase.getInstance(application).safeRouteDao())
    private val _uiState = MutableStateFlow(SafeRouteUiState())
    val uiState: StateFlow<SafeRouteUiState> = _uiState.asStateFlow()

    private val locationManager =
        application.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val sensorManager =
        application.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val notificationManager =
        application.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var trackingJob: Job? = null
    private var countdownJob: Job? = null
    private var bannerJob: Job? = null
    private var searchJob: Job? = null
    private var routeJob: Job? = null
    private var lastLocation: Location? = null
    private var lastImpactMs = 0L

    private val locationListener = LocationListener { loc ->
        onNewLocation(loc)
    }

    init {
        createNotificationChannel()
        tts = TextToSpeech(application, this)
        checkPermissions()
        observeDatabase()
        viewModelScope.launch { repo.pruneTripsOlderThan72h() }
        refreshAiAnalysis(speak = false)
    }

    private fun observeDatabase() {
        viewModelScope.launch {
            repo.trips.collect { list ->
                _uiState.update { it.copy(trips = list) }
            }
        }
        viewModelScope.launch {
            repo.plans.collect { list ->
                _uiState.update { it.copy(plans = list) }
            }
        }
        viewModelScope.launch {
            repo.crashes.collect { list ->
                _uiState.update { state ->
                    val hasActive = list.any { it.status == "Davam edir" }
                    val risk = calculateRisk(state.weather, state.vehicleProfile, state.speedKmh, hasActive)
                    state.copy(crashes = list, risk = risk)
                }
            }
        }
    }

    private fun checkPermissions() {
        val ctx = getApplication<Application>()
        val locGranted = ContextCompat.checkSelfPermission(
            ctx, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            ctx, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                ctx, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true

        _uiState.update {
            it.copy(
                locationPermissionGranted = locGranted,
                notificationPermissionGranted = notifGranted
            )
        }
        if (locGranted) startLocationUpdates()
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(locationPermissionGranted = granted) }
        if (granted) {
            startLocationUpdates()
            showBanner("GPS aktivləşdirildi")
        } else {
            showBanner("GPS icazəsi verilmədi — Bakı mərkəzi göstərilir")
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(notificationPermissionGranted = granted) }
        if (granted) {
            sendTestNotification()
        } else {
            showBanner("Bildiriş icazəsi bağlıdır")
        }
    }

    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
        val state = _uiState.value
        if (!state.locationPermissionGranted) return
        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER, 2000L, 2f, locationListener
                )
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER, 4000L, 5f, locationListener
                )
            }
            val last = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            if (last != null) onNewLocation(last)
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    private fun onNewLocation(loc: Location) {
        val speedKmh = if (loc.hasSpeed()) (loc.speed * 3.6f).toInt().coerceAtLeast(0) else 0
        val prev = lastLocation
        var addedKm = 0.0
        if (_uiState.value.isTracking && prev != null) {
            val d = haversineKm(prev.latitude, prev.longitude, loc.latitude, loc.longitude)
            if (d in 0.002..2.0) addedKm = d
        }
        lastLocation = loc
        _uiState.update { s ->
            val newDist = s.distanceKm + addedKm
            val newMax = maxOf(s.maxSpeedKmh, speedKmh)
            val risk = calculateRisk(s.weather, s.vehicleProfile, speedKmh, s.activeCrashCount > 0)
            val newTrack = if (s.isTracking) {
                val pt = com.example.data.GeoPoint(loc.latitude, loc.longitude)
                val lastPt = s.trackPoints.lastOrNull()
                if (lastPt == null || haversineKm(lastPt.lat, lastPt.lon, pt.lat, pt.lon) >= 0.005) {
                    (s.trackPoints + pt).takeLast(500)
                } else s.trackPoints
            } else s.trackPoints

            // Check nearest speed radar/camera for live warning
            val closestRadar = s.radars.minByOrNull { haversineKm(loc.latitude, loc.longitude, it.lat, it.lon) }
            val closestDistM = closestRadar?.let {
                (haversineKm(loc.latitude, loc.longitude, it.lat, it.lon) * 1000.0).toInt()
            } ?: Int.MAX_VALUE
            val limit = if (closestRadar != null && closestDistM <= 1500) closestRadar.limitKmh else 60
            val radarMsg = if (closestRadar != null && closestDistM <= 700) {
                "RADAR: ${closestRadar.name} • ${closestDistM} m • Limit ${closestRadar.limitKmh} km/s"
            } else null

            s.copy(
                currentLat = loc.latitude,
                currentLon = loc.longitude,
                gpsAccuracyM = loc.accuracy.toInt().coerceIn(3, 120),
                hasGpsFix = true,
                speedKmh = speedKmh,
                maxSpeedKmh = newMax,
                distanceKm = newDist,
                trackPoints = newTrack,
                currentSpeedLimitKmh = limit,
                nearbyRadarWarning = radarMsg,
                risk = risk
            )
        }
    }

    fun recenterOnMe() {
        _uiState.update { it.copy(recenterTrigger = it.recenterTrigger + 1) }
        if (!_uiState.value.hasGpsFix) {
            showBanner("Bakı mərkəzinə fokuslandı")
        }
    }

    fun openSheet(sheet: ActiveSheet) {
        _uiState.update {
            it.copy(
                activeSheet = sheet,
                isSearchExpanded = false,
                isHazardPickerOpen = false,
                hasUnreadAlert = if (sheet == ActiveSheet.ALERTS) false else it.hasUnreadAlert
            )
        }
    }

    fun closeSheet() {
        _uiState.update { it.copy(activeSheet = ActiveSheet.NONE) }
    }

    fun setSearchExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isSearchExpanded = expanded) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2 || !_uiState.value.isOnline) {
            _uiState.update { it.copy(remoteSearchResults = emptyList(), isSearchingAddresses = false) }
            return
        }
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingAddresses = true) }
            delay(280L)
            val s = _uiState.value
            val results = GeocodingService.searchAddresses(trimmed, s.currentLat, s.currentLon)
            _uiState.update {
                it.copy(remoteSearchResults = results, isSearchingAddresses = false)
            }
        }
    }

    fun searchAddressesNow() {
        val trimmed = _uiState.value.searchQuery.trim()
        if (trimmed.length < 2) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingAddresses = true) }
            val s = _uiState.value
            val results = GeocodingService.searchAddresses(trimmed, s.currentLat, s.currentLon)
            _uiState.update {
                it.copy(remoteSearchResults = results, isSearchingAddresses = false)
            }
        }
    }

    fun selectPlaceChip(place: BakuPlace) {
        _uiState.update { s ->
            val dest = if (place.id == "baku") s.destination else place
            val routes = if (dest != null) {
                buildRouteOptions(s.currentLat, s.currentLon, dest, s.travelMode, s.weather, s.vehicleProfile)
            } else s.routes
            s.copy(
                selectedPlace = place,
                destination = dest,
                routes = routes,
                selectedRouteId = if (routes.any { it.id == s.selectedRouteId }) s.selectedRouteId else "green_safe",
                recenterTrigger = s.recenterTrigger + 1,
                cameraFitTrigger = if (dest != null) s.cameraFitTrigger + 1 else s.cameraFitTrigger
            )
        }
        val activeDest = _uiState.value.destination
        if (place.id != "baku" && activeDest != null) {
            fetchAndApplyRoadRoute(activeDest)
        }
    }

    fun selectDestination(place: BakuPlace) {
        searchJob?.cancel()
        _uiState.update { s ->
            val routes = buildRouteOptions(
                s.currentLat, s.currentLon, place, s.travelMode, s.weather, s.vehicleProfile
            )
            s.copy(
                destination = place,
                selectedPlace = place,
                searchQuery = place.name,
                isSearchExpanded = false,
                isSearchingAddresses = false,
                isPinDropMode = false,
                routes = routes,
                selectedRouteId = "green_safe",
                cameraFitTrigger = s.cameraFitTrigger + 1
            )
        }
        fetchAndApplyRoadRoute(place)
        showBanner("${place.name} üçün canlı vəziyyətə görə marşrut hesablanır")
    }

    fun togglePinDropMode() {
        val next = !_uiState.value.isPinDropMode
        _uiState.update { it.copy(isPinDropMode = next, isSearchExpanded = false) }
        if (next) {
            showBanner("Xəritədə gedəcəyiniz nöqtəyə toxunun")
        }
    }

    fun dropPinAtCoordinate(lat: Double, lon: Double) {
        val coordLabel = String.format(Locale.US, "%.4f, %.4f", lat, lon)
        val pinId = "pin_${System.currentTimeMillis()}"
        val manualPlace = BakuPlace(
            id = pinId,
            name = "Seçilmiş nöqtə",
            category = coordLabel,
            lat = lat,
            lon = lon
        )
        selectDestination(manualPlace)

        // Reverse geocode asynchronously to replace generic label with real street/district name
        if (_uiState.value.isOnline) {
            viewModelScope.launch {
                val resolved = GeocodingService.reverseGeocode(lat, lon) ?: return@launch
                _uiState.update { cur ->
                    if (cur.destination?.id != pinId) return@update cur
                    val updated = cur.destination.copy(
                        name = resolved.first,
                        category = "${resolved.second} • $coordLabel"
                    )
                    cur.copy(destination = updated, selectedPlace = updated, searchQuery = resolved.first)
                }
            }
        }
    }

    private fun computeLiveRouteNoteAndDelay(
        s: SafeRouteUiState,
        dest: BakuPlace
    ): Triple<Int, Int, String> {
        var extraMin = 0
        var extraRisk = 0
        val notes = mutableListOf<String>()

        val activeCrashes = s.crashes.count { crash ->
            crash.status == "Davam edir" && (
                haversineKm(s.currentLat, s.currentLon, crash.lat, crash.lon) <= 12.0 ||
                    haversineKm(dest.lat, dest.lon, crash.lat, crash.lon) <= 12.0
                )
        }
        if (activeCrashes > 0) {
            extraMin += activeCrashes * 5
            extraRisk += 18
            notes.add("$activeCrashes aktiv qəza")
        }

        val trafficCount = s.hazards.count { it.type == "Tıxac" }
        if (trafficCount > 0) {
            extraMin += trafficCount * 3
            extraRisk += 10
            notes.add("$trafficCount tıxac")
        }

        val weatherHazards = s.hazards.count { it.type == "Duman" || it.type == "Buz" }
        if (weatherHazards > 0) {
            extraMin += 2
            extraRisk += 10
            notes.add("hava təhlükəsi")
        }

        if (s.weather.windMs >= s.vehicleProfile.windThresholdMs) {
            extraMin += 2
            extraRisk += 14
            notes.add("güclü külək (${s.weather.windMs} m/s)")
        }

        val note = if (notes.isEmpty()) {
            "Canlı vəziyyət: yol açıqdır"
        } else {
            "Canlı vəziyyət: ${notes.joinToString(" + ")} (+$extraMin dəq)"
        }
        return Triple(extraMin, extraRisk, note)
    }

    private fun fetchAndApplyRoadRoute(dest: BakuPlace) {
        routeJob?.cancel()
        val s = _uiState.value
        val (extraMin, extraRisk, liveNote) = computeLiveRouteNoteAndDelay(s, dest)
        _uiState.update { it.copy(liveRouteConditionsNote = liveNote) }

        if (!s.isOnline) {
            _uiState.update { cur ->
                val adjusted = cur.routes.map { r ->
                    r.copy(
                        durationMin = (r.durationMin + extraMin).coerceAtLeast(2),
                        riskScore = (r.riskScore + extraRisk).coerceIn(5, 99)
                    )
                }
                cur.copy(routes = adjusted)
            }
            return
        }

        routeJob = viewModelScope.launch {
            val osrm = GeocodingService.fetchRoadRoute(
                originLat = s.currentLat,
                originLon = s.currentLon,
                destLat = dest.lat,
                destLon = dest.lon,
                mode = s.travelMode
            ) ?: return@launch
            _uiState.update { current ->
                if (current.destination?.id != dest.id) return@update current
                val updatedRoutes = current.routes.map { r ->
                    val factor = when (r.id) {
                        "blue_calm" -> 1.04
                        "gold_fast" -> 0.96
                        else -> 1.0
                    }
                    val routeRiskBonus = when (r.id) {
                        "green_safe" -> (extraRisk * 0.6).toInt()
                        "blue_calm" -> (extraRisk * 0.7).toInt()
                        else -> extraRisk
                    }
                    r.copy(
                        distanceKm = osrm.distanceKm * factor,
                        durationMin = ((osrm.durationMin * factor).toInt() + extraMin).coerceAtLeast(1),
                        riskScore = (r.riskScore + routeRiskBonus).coerceIn(5, 99),
                        nextTurn = osrm.firstInstruction,
                        turnDistanceM = osrm.firstTurnDistanceM,
                        geometry = osrm.points
                    )
                }
                val bestSafeId = updatedRoutes.minByOrNull { it.riskScore }?.id ?: "green_safe"
                current.copy(
                    routes = updatedRoutes,
                    selectedRouteId = if (extraRisk >= 15) bestSafeId else current.selectedRouteId,
                    liveRouteConditionsNote = liveNote
                )
            }
            showBanner("${dest.name}: ${String.format(Locale.US, "%.1f", osrm.distanceKm)} km • ${osrm.durationMin + extraMin} dəq")
        }
    }

    fun clearDestination() {
        routeJob?.cancel()
        _uiState.update {
            it.copy(
                destination = null,
                routes = emptyList(),
                searchQuery = "",
                remoteSearchResults = emptyList(),
                isSearchingAddresses = false,
                isPinDropMode = false,
                liveRouteConditionsNote = null
            )
        }
    }

    fun selectRoute(routeId: String) {
        _uiState.update { it.copy(selectedRouteId = routeId) }
    }

    fun selectTravelMode(mode: TravelMode) {
        _uiState.update { s ->
            val routes = s.destination?.let {
                buildRouteOptions(s.currentLat, s.currentLon, it, mode, s.weather, s.vehicleProfile)
            } ?: s.routes
            s.copy(travelMode = mode, routes = routes)
        }
        _uiState.value.destination?.let { fetchAndApplyRoadRoute(it) }
    }

    fun selectVehicleProfile(profile: VehicleProfile) {
        _uiState.update { s ->
            val risk = calculateRisk(s.weather, profile, s.speedKmh, s.activeCrashCount > 0)
            val routes = s.destination?.let {
                buildRouteOptions(s.currentLat, s.currentLon, it, s.travelMode, s.weather, profile)
            } ?: s.routes
            s.copy(vehicleProfile = profile, risk = risk, routes = routes)
        }
        refreshAiAnalysis(speak = false)
    }

    fun toggleTracking() {
        if (_uiState.value.isTracking) {
            stopAndSaveTrip()
        } else {
            startTracking()
        }
    }

    fun startTracking() {
        if (_uiState.value.isTracking) return
        _uiState.update {
            it.copy(
                isTracking = true,
                elapsedSec = 0,
                distanceKm = 0.0,
                maxSpeedKmh = it.speedKmh,
                trackPoints = listOf(com.example.data.GeoPoint(it.currentLat, it.currentLon))
            )
        }
        registerAccelerometer()
        trackingJob?.cancel()
        trackingJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { s ->
                    s.copy(elapsedSec = s.elapsedSec + 1)
                }
            }
        }
        showBanner("İzləmə başladı")
    }

    fun stopAndSaveTrip() {
        trackingJob?.cancel()
        unregisterAccelerometer()
        val s = _uiState.value
        val destName = s.destination?.name ?: s.selectedPlace.name
        val trip = TripEntity(
            destinationName = destName,
            modeName = s.travelMode.label,
            distanceKm = s.distanceKm.coerceAtLeast(0.1),
            durationSec = s.elapsedSec.coerceAtLeast(1),
            maxSpeedKmh = s.maxSpeedKmh,
            riskScore = s.risk.score,
            timestampMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repo.saveTrip(trip)
        }
        _uiState.update {
            it.copy(
                isTracking = false,
                isDriverMode = false
            )
        }
        showBanner("Səfər tarixçəyə yadda saxlanıldı (72 saat)")
    }

    fun startDriverMode() {
        if (!_uiState.value.isTracking) {
            startTracking()
        }
        if (_uiState.value.destination == null) {
            val defaultDest = BAKU_PLACES.firstOrNull { it.id == "ahmedli" } ?: BAKU_PLACES.first()
            selectDestination(defaultDest)
        }
        _uiState.update {
            it.copy(
                isDriverMode = true,
                isNav3D = true,
                activeSheet = ActiveSheet.NONE,
                cameraFitTrigger = it.cameraFitTrigger + 1
            )
        }
        evaluateAlternativeRouteSuggestion(speak = true)
        speakText("Üç D naviqasiya başladı. Yol və tıxac vəziyyəti canlı izlənilir.")
    }

    fun evaluateAlternativeRouteSuggestion(speak: Boolean = false) {
        val s = _uiState.value
        val routes = s.routes
        if (routes.size < 2) return
        val current = s.selectedRoute ?: return
        val better = routes
            .filter { it.id != current.id }
            .minByOrNull { it.durationMin * 2 + it.riskScore / 10 }
            ?: return

        val savedMin = (current.durationMin - better.durationMin).coerceAtLeast(0)
        val saferBy = current.riskScore - better.riskScore
        val trafficLabel = when {
            s.activeCrashCount > 0 -> "Ağır tıxac (Qəza) • 20 km/s"
            s.hazards.count { it.type == "Tıxac" } >= 2 -> "Sıx tıxac • 25 km/s"
            s.hazards.any { it.type == "Tıxac" } -> "Orta sıxlıq • 40 km/s"
            else -> "Yol açıqdır • 70 km/s"
        }

        if (savedMin >= 1 || saferBy >= 8) {
            val reason = when {
                savedMin >= 1 && saferBy >= 5 -> "$savedMin dəq qənaət • Daha təhlükəsiz"
                savedMin >= 1 -> "$savedMin dəq daha sürətli • Az tıxac"
                else -> "Daha az riskli marşrut"
            }
            val suggestion = AltRouteSuggestion(
                routeId = better.id,
                routeTitle = better.title,
                reason = reason,
                savedMinutes = savedMin
            )
            _uiState.update { it.copy(altRouteSuggestion = suggestion, trafficStatusLabel = trafficLabel) }
            if (speak) {
                speakText("Alternativ yol tapıldı: ${better.title}. $reason.")
            }
        } else {
            _uiState.update { it.copy(altRouteSuggestion = null, trafficStatusLabel = trafficLabel) }
        }
    }

    fun acceptAltRouteSuggestion() {
        val suggestion = _uiState.value.altRouteSuggestion ?: return
        _uiState.update {
            it.copy(
                selectedRouteId = suggestion.routeId,
                altRouteSuggestion = null
            )
        }
        showBanner("${suggestion.routeTitle} seçildi")
        speakText("${suggestion.routeTitle} marşrutuna keçildi.")
    }

    fun dismissAltRouteSuggestion() {
        _uiState.update { it.copy(altRouteSuggestion = null) }
    }

    fun toggleNav3D() {
        _uiState.update { it.copy(isNav3D = !it.isNav3D) }
    }

    fun exitDriverMode() {
        _uiState.update { it.copy(isDriverMode = false, altRouteSuggestion = null) }
    }

    fun toggleHazardPicker() {
        _uiState.update { it.copy(isHazardPickerOpen = !it.isHazardPickerOpen) }
    }

    fun reportHazard(type: String) {
        val s = _uiState.value
        val nowTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val event = HazardEvent(
            id = "h_${System.currentTimeMillis()}",
            type = type,
            location = s.selectedPlace.name,
            timeLabel = nowTime,
            lat = s.currentLat,
            lon = s.currentLon
        )
        _uiState.update {
            it.copy(
                hazards = listOf(event) + it.hazards,
                isHazardPickerOpen = false
            )
        }
        if (type == "Qəza") {
            viewModelScope.launch {
                repo.reportCrash("Yol qəzası", s.selectedPlace.name, s.currentLat, s.currentLon)
            }
        }
        showBanner("$type bildirildi")
    }

    fun reportCrash(type: String, location: String) {
        val s = _uiState.value
        val locText = location.ifBlank { s.selectedPlace.name }
        viewModelScope.launch {
            repo.reportCrash(type, locText, s.currentLat, s.currentLon)
        }
        val nowTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        _uiState.update {
            it.copy(
                notificationLogs = listOf(
                    NotificationLogItem(
                        id = "n_${System.currentTimeMillis()}",
                        title = "SOS Qəza Bildirişi",
                        body = "$type — $locText",
                        timeLabel = nowTime,
                        severity = "Kritik"
                    )
                ) + it.notificationLogs,
                hasUnreadAlert = true
            )
        }
        postLocalNotification("SafeRoute SOS", "$type: $locText")
        showBanner("SOS bildirişi göndərildi")
    }

    fun helpOnCrash(id: Long) {
        viewModelScope.launch { repo.helpOnCrash(id) }
        showBanner("Köməyə gedirəm qeydi əlavə edildi")
    }

    fun markCrashCleared(id: Long) {
        viewModelScope.launch { repo.markCrashCleared(id) }
        showBanner("Yol təmizləndi kimi işarələndi")
    }

    fun triggerCrashCountdown() {
        countdownJob?.cancel()
        _uiState.update {
            it.copy(
                crashCountdownActive = true,
                crashCountdownSec = 10,
                activeSheet = ActiveSheet.NONE
            )
        }
        speakText("Qəza aşkarlandı! Yaxşısan? On saniyə ərzində ləğv etməsəniz SOS göndəriləcək.")
        countdownJob = viewModelScope.launch {
            for (sec in 10 downTo 1) {
                _uiState.update { it.copy(crashCountdownSec = sec) }
                delay(1000L)
            }
            sendEmergencyFromCountdown()
        }
    }

    fun cancelCrashCountdown() {
        countdownJob?.cancel()
        _uiState.update { it.copy(crashCountdownActive = false, crashCountdownSec = 10) }
        showBanner("Qəza xəbərdarlığı ləğv edildi")
    }

    fun sendEmergencyFromCountdown() {
        countdownJob?.cancel()
        _uiState.update { it.copy(crashCountdownActive = false, crashCountdownSec = 10) }
        reportCrash("Avtomatik Qəza Aşkarlanması", _uiState.value.selectedPlace.name)
        openSheet(ActiveSheet.SOS)
    }

    fun deleteTrip(id: Long) {
        viewModelScope.launch { repo.deleteTrip(id) }
    }

    fun clearAllTrips() {
        viewModelScope.launch { repo.clearAllTrips() }
        showBanner("Bütün səfər tarixçəsi silindi")
    }

    fun addTripPlan(destination: String, departureTime: String) {
        val risk = _uiState.value.risk
        val note = "Risk: ${risk.level} (${risk.score}) • Külək ${_uiState.value.weather.windMs} m/s"
        viewModelScope.launch {
            repo.addPlan(destination, departureTime, note)
        }
        showBanner("$destination üçün xəbərdarlıq quruldu ($departureTime)")
    }

    fun checkTripPlan(plan: TripPlanEntity) {
        val s = _uiState.value
        val updated = "Yoxlanıldı • ${s.weather.tempC}°C, ${s.weather.windMs} m/s, Risk: ${s.risk.level}"
        viewModelScope.launch {
            repo.updatePlanStatus(plan.id, updated)
        }
        showBanner("${plan.destinationName}: $updated")
    }

    fun deleteTripPlan(id: Long) {
        viewModelScope.launch { repo.deletePlan(id) }
    }

    fun toggleLayer(layerName: String) {
        _uiState.update { s ->
            val l = s.layers
            val next = when (layerName) {
                "traffic" -> l.copy(traffic = !l.traffic)
                "radar" -> l.copy(weatherRadar = !l.weatherRadar)
                "wind" -> l.copy(wind = !l.wind)
                "hazards" -> l.copy(hazards = !l.hazards)
                "cameras" -> l.copy(cameras = !l.cameras)
                else -> l
            }
            s.copy(layers = next)
        }
    }

    fun updateAlertSettings(transform: (AlertSettings) -> AlertSettings) {
        _uiState.update { it.copy(alertSettings = transform(it.alertSettings)) }
    }

    fun cycleThemeMode() {
        val nextMode = when (_uiState.value.themeMode) {
            ThemeMode.AUTO -> ThemeMode.DAY
            ThemeMode.DAY -> ThemeMode.NIGHT
            ThemeMode.NIGHT -> ThemeMode.AUTO
        }
        val nextDark = resolveIsDarkTheme(nextMode)
        _uiState.update { it.copy(themeMode = nextMode, isDarkTheme = nextDark) }
        val desc = when (nextMode) {
            ThemeMode.AUTO -> "Avto rejim (22:00-dan sonra qaranlıq)"
            ThemeMode.DAY -> "Gündüz rejimi aktivdir"
            ThemeMode.NIGHT -> "Qaranlıq rejim aktivdir"
        }
        showBanner(desc)
    }

    fun toggleTelemetryExpanded() {
        _uiState.update { it.copy(isTelemetryExpanded = !it.isTelemetryExpanded) }
    }

    fun refreshFallbackWeather() {
        val nowTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        _uiState.update { s ->
            val w = s.weather.copy(updatedAt = nowTime)
            val risk = calculateRisk(w, s.vehicleProfile, s.speedKmh, s.activeCrashCount > 0)
            s.copy(weather = w, risk = risk)
        }
        refreshAiAnalysis(speak = false)
        showBanner("Hava məlumatı yeniləndi ($nowTime)")
    }

    fun refreshAiAnalysis(speak: Boolean) {
        val s = _uiState.value
        val w = s.weather
        val risk = calculateRisk(w, s.vehicleProfile, s.speedKmh, s.activeCrashCount > 0)
        val routeText = s.selectedRoute?.let {
            "Seçilmiş marşrut: ${it.title} (${String.format(Locale.US, "%.1f", it.distanceKm)} km, ~${it.durationMin} dəq)."
        } ?: "Marşrut seçilməyib — sərbəst izləmə rejimi."
        val advice = buildString {
            append("Profil: ${s.vehicleProfile.label}. ")
            append("Hava: ${w.tempC}°C, ${w.condition}, külək ${w.windMs} m/s (${w.windDir}), görmə ${w.visibilityM / 1000} km. ")
            append("Risk səviyyəsi: ${risk.level} (${risk.score}/100). ")
            append(risk.summary)
            append(" ")
            append(routeText)
        }
        _uiState.update { it.copy(risk = risk, aiAnalysisText = advice) }
        if (speak) speakText(advice)
    }

    fun speakAllAlerts() {
        val text = _uiState.value.notificationLogs.joinToString(". ") { "${it.title}: ${it.body}" }
        speakText(text.ifBlank { "Aktiv xəbərdarlıq yoxdur." })
    }

    fun speakText(text: String) {
        if (!_uiState.value.alertSettings.voiceEnabled) return
        if (ttsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "saferoute_${System.currentTimeMillis()}")
        }
    }

    fun sendTestNotification() {
        postLocalNotification(
            "SafeRoute Test Xəbərdarlığı",
            "Bakıda külək ${_uiState.value.weather.windMs} m/s. Risk: ${_uiState.value.risk.level}."
        )
        showBanner("Test bildirişi göndərildi")
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "SafeRoute Xəbərdarlıqlar",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Yol, hava və SOS təhlükəsizlik bildirişləri"
            }
            notificationManager.createNotificationChannel(ch)
        }
    }

    private fun postLocalNotification(title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !_uiState.value.notificationPermissionGranted
        ) {
            return
        }
        val notif = NotificationCompat.Builder(getApplication(), CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        notificationManager.notify((System.currentTimeMillis() % 10000).toInt(), notif)
    }

    private fun registerAccelerometer() {
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accel != null) {
            sensorManager.registerListener(this, accel, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    private fun unregisterAccelerometer() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || !_uiState.value.isTracking || _uiState.value.crashCountdownActive) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val gForce = sqrt((x * x + y * y + z * z).toDouble()) / SensorManager.GRAVITY_EARTH
        val now = System.currentTimeMillis()
        if (gForce > 3.8 && (now - lastImpactMs) > 15_000L) {
            lastImpactMs = now
            triggerCrashCountdown()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val azResult = tts?.setLanguage(Locale("az", "AZ"))
            if (azResult == TextToSpeech.LANG_MISSING_DATA || azResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale("tr", "TR"))
            }
            ttsReady = true
        }
    }

    private fun showBanner(message: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBannerMessage = message) }
        bannerJob = viewModelScope.launch {
            delay(3000L)
            _uiState.update { it.copy(statusBannerMessage = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            locationManager.removeUpdates(locationListener)
        } catch (_: Exception) {
        }
        unregisterAccelerometer()
        tts?.stop()
        tts?.shutdown()
    }

    companion object {
        private const val CHANNEL_ID = "saferoute_alerts"
    }
}
