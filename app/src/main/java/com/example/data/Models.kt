package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BlueInfo
import com.example.ui.theme.GoldWarn
import com.example.ui.theme.MintSafe
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class ActiveSheet {
    NONE,
    SOS,
    CRASH,
    HISTORY,
    ALERTS,
    AI,
    PLAN,
    LAYERS,
    INSTALL
}

enum class ThemeMode(val label: String) {
    AUTO("Avto"),
    DAY("Gündüz"),
    NIGHT("Gecə")
}

fun isNightHourNow(): Boolean {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return hour >= 22 || hour < 6
}

fun resolveIsDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.AUTO -> isNightHourNow()
    ThemeMode.DAY -> false
    ThemeMode.NIGHT -> true
}

data class RadarCamera(
    val id: String,
    val name: String,
    val limitKmh: Int,
    val lat: Double,
    val lon: Double
)

val BAKU_RADARS = listOf(
    RadarCamera("r1", "Heydər Əliyev pr. (Koroğlu)", 90, 40.4205, 49.9145),
    RadarCamera("r2", "Heydər Əliyev pr. (Aeroport şossesi)", 110, 40.4480, 49.9880),
    RadarCamera("r3", "Babək pr. (Xətai)", 80, 40.3910, 49.9120),
    RadarCamera("r4", "Babək pr. (Neftçilər yönü)", 80, 40.3985, 49.9480),
    RadarCamera("r5", "Zığ şossesi", 90, 40.3675, 49.9780),
    RadarCamera("r6", "Neftçilər pr. (Bulvar)", 60, 40.3685, 49.8450),
    RadarCamera("r7", "Tbilisi pr. (20 Yanvar)", 60, 40.3965, 49.8180),
    RadarCamera("r8", "Ziya Bünyadov pr.", 80, 40.4150, 49.8780)
)

enum class TravelMode(val label: String, val avgSpeedKmh: Double) {
    CAR("Avtomobil", 42.0),
    WALK("Piyada", 5.0),
    BIKE("Velosiped", 16.0)
}

enum class VehicleProfile(
    val label: String,
    val windThresholdMs: Int,
    val iceThresholdC: Int,
    val riskBonus: Int
) {
    SEDAN("Sedan", 16, 2, 0),
    SUV("SUV", 19, 1, -6),
    MOTO("Motosiklet", 10, 4, 22),
    TRUCK("Yük maşını", 12, 2, 12)
}

data class BakuPlace(
    val id: String,
    val name: String,
    val category: String,
    val lat: Double,
    val lon: Double,
    val pinNumber: Int? = null
)

data class RouteOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val color: Color,
    val distanceKm: Double,
    val durationMin: Int,
    val riskScore: Int,
    val pathOffset: Float,
    val nextTurn: String,
    val turnDistanceM: Int,
    val geometry: List<GeoPoint> = emptyList()
)

data class WeatherState(
    val tempC: Int = 7,
    val humidityPct: Int = 80,
    val windMs: Int = 7,
    val windDir: String = "Şm-Q",
    val condition: String = "Buludlu",
    val visibilityM: Int = 10000,
    val precipMm: Double = 0.0,
    val updatedAt: String = "İndi"
)

data class RiskInfo(
    val score: Int,
    val level: String,
    val summary: String,
    val factors: List<String>
)

data class HazardEvent(
    val id: String,
    val type: String,
    val location: String,
    val timeLabel: String,
    val lat: Double,
    val lon: Double,
    val active: Boolean = true
)

data class MapLayerState(
    val traffic: Boolean = true,
    val weatherRadar: Boolean = false,
    val wind: Boolean = true,
    val hazards: Boolean = true,
    val cameras: Boolean = true
)

data class NotificationLogItem(
    val id: String,
    val title: String,
    val body: String,
    val timeLabel: String,
    val severity: String
)

data class AlertSettings(
    val windThresholdMs: Int = 14,
    val rainThresholdMm: Int = 5,
    val voiceEnabled: Boolean = true,
    val nightMode: Boolean = true,
    val bannerEnabled: Boolean = true
)

val BAKU_PLACES = listOf(
    BakuPlace("baku", "Bakı", "Mərkəz", 40.4093, 49.8671, pinNumber = 1),
    BakuPlace("bine", "Binə", "Qəsəbə", 40.4510, 50.0885),
    BakuPlace("ahmedli", "Əhmədli", "Metro / Qəsəbə", 40.3860, 49.9540),
    BakuPlace("zig", "Zığ", "Sahil yolu", 40.3600, 50.0050),
    BakuPlace("28may", "28 May", "Metro / Mərkəz", 40.3792, 49.8489),
    BakuPlace("ev", "Ev", "Yadda saxlanılmış", 40.4150, 49.8520),
    BakuPlace("is", "İş", "Yadda saxlanılmış", 40.3735, 49.8430),
    BakuPlace("narimanov", "Nərimanov", "Metro", 40.4028, 49.8706),
    BakuPlace("genclik", "Gənclik", "Metro", 40.4002, 49.8524),
    BakuPlace("koroglu", "Koroğlu", "Nəqliyyat qovşağı", 40.4209, 49.9182),
    BakuPlace("neftchilar", "Neftçilər", "Metro", 40.4108, 49.9419),
    BakuPlace("qaraqarayev", "Qara Qarayev", "Metro", 40.4173, 49.9348),
    BakuPlace("nizami", "Nizami", "Metro", 40.3791, 49.8299),
    BakuPlace("elmler", "Elmlər Akademiyası", "Metro", 40.3756, 49.8152),
    BakuPlace("yasamal", "Yasamal", "Rayon", 40.3870, 49.8050),
    BakuPlace("bulvar", "Bakı Bulvarı", "Sahil", 40.3652, 49.8390),
    BakuPlace("aeroport", "Heydər Əliyev Hava Limanı", "Aeroport", 40.4675, 50.0467)
)

val HAZARD_TYPES = listOf("Qəza", "Polis", "Kamera", "Tıxac", "Çala", "Duman", "Buz")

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

fun buildRouteOptions(
    originLat: Double,
    originLon: Double,
    dest: BakuPlace,
    mode: TravelMode,
    weather: WeatherState,
    profile: VehicleProfile
): List<RouteOption> {
    val straight = haversineKm(originLat, originLon, dest.lat, dest.lon).coerceAtLeast(1.8)
    val roadBase = straight * 1.28
    val speed = mode.avgSpeedKmh
    val baseRisk = calculateRisk(weather, profile, 0).score

    return listOf(
        RouteOption(
            id = "blue_calm",
            title = "Mavi Sakit",
            subtitle = "Ən sabit və az küləkli",
            color = BlueInfo,
            distanceKm = roadBase * 1.04,
            durationMin = ((roadBase * 1.04 / speed) * 60).toInt().coerceAtLeast(4),
            riskScore = (baseRisk - 6).coerceIn(5, 95),
            pathOffset = -0.08f,
            nextTurn = "Heydər Əliyev prospektinə sağa dön",
            turnDistanceM = 450
        ),
        RouteOption(
            id = "green_safe",
            title = "Yaşıl Təhlükəsiz",
            subtitle = "Təhlükəsizlik balansı yüksək",
            color = MintSafe,
            distanceKm = roadBase,
            durationMin = ((roadBase / speed) * 60).toInt().coerceAtLeast(3),
            riskScore = (baseRisk - 12).coerceIn(4, 90),
            pathOffset = 0.0f,
            nextTurn = "Babək prospekti ilə düz davam et",
            turnDistanceM = 620
        ),
        RouteOption(
            id = "gold_fast",
            title = "Qızılı Sürətli",
            subtitle = "Ən qısa vaxt, yüksək sürət",
            color = GoldWarn,
            distanceKm = roadBase * 0.94,
            durationMin = ((roadBase * 0.94 / (speed * 1.15)) * 60).toInt().coerceAtLeast(3),
            riskScore = (baseRisk + 10).coerceIn(10, 98),
            pathOffset = 0.09f,
            nextTurn = "Koroğlu körpüsünə çıx",
            turnDistanceM = 300
        )
    )
}

fun calculateRisk(
    weather: WeatherState,
    profile: VehicleProfile,
    speedKmh: Int,
    activeCrashNearby: Boolean = false
): RiskInfo {
    var score = 16
    val factors = mutableListOf<String>()

    if (weather.windMs >= profile.windThresholdMs) {
        score += 28
        factors.add("Güclü külək (${weather.windMs} m/s)")
    } else if (weather.windMs >= 7) {
        score += 10
        factors.add("Orta külək (${weather.windMs} m/s)")
    }

    if (weather.precipMm >= 5.0) {
        score += 22
        factors.add("Güclü yağış (${weather.precipMm} mm)")
    } else if (weather.precipMm > 0.0) {
        score += 10
        factors.add("Yüngül yağıntı")
    }

    if (weather.tempC <= profile.iceThresholdC) {
        score += 22
        factors.add("Buzlaşma riski (${weather.tempC}°C)")
    }

    if (weather.visibilityM < 2000) {
        score += 18
        factors.add("Aşağı görmə (${weather.visibilityM} m)")
    }

    if (speedKmh > 60) {
        score += 18
        factors.add("Yüksək sürət ($speedKmh km/s)")
    }

    if (activeCrashNearby) {
        score += 15
        factors.add("Yaxınlıqda aktiv qəza")
    }

    score = (score + profile.riskBonus).coerceIn(5, 99)

    val level = when {
        score < 35 -> "Aşağı"
        score < 65 -> "Orta"
        else -> "Yüksək"
    }

    val summary = when {
        score < 35 -> "Yol şəraiti sakitdir. Standart diqqətlə hərəkət edə bilərsiniz."
        score < 65 -> "Külək və hava şəraitinə görə sürəti bir qədər azaltmaq tövsiyə olunur."
        else -> "Yüksək risk! Təhlükəsiz məsafə saxlayın və sürəti ciddi azaldın."
    }

    if (factors.isEmpty()) {
        factors.add("Görünüş yaxşıdır (${weather.visibilityM / 1000} km)")
    }

    return RiskInfo(score, level, summary, factors)
}
