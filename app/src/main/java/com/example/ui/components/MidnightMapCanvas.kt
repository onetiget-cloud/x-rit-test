package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BAKU_PLACES
import com.example.data.GeoPoint
import com.example.data.GeocodingService
import com.example.data.MapMath
import com.example.ui.theme.BlueInfo
import com.example.ui.theme.CaspianEdge
import com.example.ui.theme.CaspianSea
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.GoldWarn
import com.example.ui.theme.MapRoadMajor
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MidnightGlassStrong
import com.example.ui.theme.MintSafe
import com.example.viewmodel.SafeRouteUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
fun MidnightMapCanvas(
    state: SafeRouteUiState,
    onDropPin: (Double, Double) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var centerLat by remember { mutableDoubleStateOf(state.currentLat) }
    var centerLon by remember { mutableDoubleStateOf(state.currentLon) }
    var zoom by remember { mutableFloatStateOf(12.5f) }
    var canvasWidth by remember { mutableFloatStateOf(1080f) }
    var canvasHeight by remember { mutableFloatStateOf(1920f) }
    var tileVersion by remember { mutableIntStateOf(0) }

    val visibleTiles = remember { mutableStateMapOf<String, Bitmap>() }
    val requestedKeys = remember { mutableSetOf<String>() }

    // Behind-the-car drone chase camera when in Driver Mode
    LaunchedEffect(state.currentLat, state.currentLon, state.isDriverMode, state.isNav3D) {
        if (state.isDriverMode) {
            centerLat = state.currentLat
            centerLon = state.currentLon
            zoom = if (state.isNav3D) 16.8f else 15.0f
        }
    }

    LaunchedEffect(state.recenterTrigger, state.destination?.id, state.cameraFitTrigger) {
        val dest = state.destination
        if (state.isDriverMode) {
            centerLat = state.currentLat
            centerLon = state.currentLon
            zoom = if (state.isNav3D) 16.8f else 15.0f
        } else if (state.cameraFitTrigger > 0 && dest != null) {
            val cam = MapMath.fitCameraToBounds(
                points = listOf(GeoPoint(state.currentLat, state.currentLon), GeoPoint(dest.lat, dest.lon)),
                widthPx = canvasWidth,
                heightPx = canvasHeight
            )
            centerLat = cam.centerLat
            centerLon = cam.centerLon
            zoom = cam.zoom
        } else if (state.recenterTrigger > 0) {
            centerLat = state.currentLat
            centerLon = state.currentLon
            zoom = 14.2f
        }
    }

    // Load dark OpenStreetMap / CARTO tiles for the current viewport when online
    val intZoom = zoom.roundToInt().coerceIn(3, 18)
    val tileBounds = remember(centerLat, centerLon, intZoom, canvasWidth, canvasHeight) {
        val centerWorld = MapMath.latLonToWorldPixel(centerLat, centerLon, intZoom.toDouble())
        val halfW = (canvasWidth / 2f) * (2.0.pow((intZoom - zoom).toDouble()))
        val halfH = (canvasHeight / 2f) * (2.0.pow((intZoom - zoom).toDouble()))
        val maxTile = (1 shl intZoom) - 1
        val minTx = floor((centerWorld.x - halfW) / MapMath.TILE_SIZE).toInt().coerceIn(0, maxTile)
        val maxTx = ceil((centerWorld.x + halfW) / MapMath.TILE_SIZE).toInt().coerceIn(0, maxTile)
        val minTy = floor((centerWorld.y - halfH) / MapMath.TILE_SIZE).toInt().coerceIn(0, maxTile)
        val maxTy = ceil((centerWorld.y + halfH) / MapMath.TILE_SIZE).toInt().coerceIn(0, maxTile)
        listOf(minTx, maxTx, minTy, maxTy)
    }

    LaunchedEffect(tileBounds, intZoom, state.isOnline) {
        if (!state.isOnline) return@LaunchedEffect
        val (minTx, maxTx, minTy, maxTy) = tileBounds
        val maxCount = 36
        var count = 0
        for (tx in minTx..maxTx) {
            for (ty in minTy..maxTy) {
                if (count >= maxCount) break
                count++
                val key = "$intZoom/$tx/$ty"
                if (visibleTiles.containsKey(key)) continue
                GeocodingService.getCachedTile(intZoom, tx, ty)?.let {
                    visibleTiles[key] = it
                    tileVersion++
                    continue
                }
                if (requestedKeys.add(key)) {
                    val bmp = withContext(Dispatchers.IO) {
                        GeocodingService.fetchTileBitmap(intZoom, tx, ty)
                    }
                    if (bmp != null) {
                        visibleTiles[key] = bmp
                        tileVersion++
                    } else {
                        requestedKeys.remove(key)
                    }
                }
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "gps_pulse")
    val pulseRadius by pulseTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )
    val windShift by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wind_shift"
    )

    val midnightFilter = remember {
        androidx.compose.ui.graphics.ColorFilter.colorMatrix(
            androidx.compose.ui.graphics.ColorMatrix(
                floatArrayOf(
                    -0.78f,  0.00f,  0.00f, 0f, 200f,
                     0.00f, -0.74f,  0.00f, 0f, 206f,
                     0.00f,  0.00f, -0.58f, 0f, 198f,
                     0.00f,  0.00f,  0.00f, 1f,   0f
                )
            )
        )
    }

    // Compute Waze heading angle toward next waypoint along selected route
    val targetHeadingDeg = remember(state.currentLat, state.currentLon, state.selectedRouteId, state.routes, state.destination) {
        val route = state.selectedRoute
        val dest = state.destination
        val target = when {
            route != null && route.geometry.size >= 2 -> route.geometry[1]
            dest != null -> GeoPoint(dest.lat, dest.lon)
            else -> null
        }
        if (target == null) 0f
        else {
            val p1 = MapMath.latLonToWorldPixel(state.currentLat, state.currentLon, 14.0)
            val p2 = MapMath.latLonToWorldPixel(target.lat, target.lon, 14.0)
            Math.toDegrees(kotlin.math.atan2(p2.x - p1.x, -(p2.y - p1.y))).toFloat()
        }
    }

    val tiltAngle by animateFloatAsState(
        targetValue = if (state.isDriverMode && state.isNav3D) 58f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "nav_tilt"
    )
    val navScale by animateFloatAsState(
        targetValue = if (state.isDriverMode && state.isNav3D) 1.42f else 1f,
        animationSpec = tween(durationMillis = 500),
        label = "nav_scale"
    )
    val mapRotationZ by animateFloatAsState(
        targetValue = if (state.isDriverMode && state.isNav3D) -targetHeadingDeg else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "nav_heading"
    )
    val navOffsetYRatio by animateFloatAsState(
        targetValue = if (state.isDriverMode && state.isNav3D) 0.22f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "nav_offset_y"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightBg)
            .onSizeChanged { sz ->
                if (sz.width > 0 && sz.height > 0) {
                    canvasWidth = sz.width.toFloat()
                    canvasHeight = sz.height.toFloat()
                }
            }
            .pointerInput(state.isPinDropMode, centerLat, centerLon, zoom, canvasWidth, canvasHeight) {
                detectTapGestures(
                    onTap = { tapOffset ->
                        if (state.isPinDropMode) {
                            val cw = MapMath.latLonToWorldPixel(centerLat, centerLon, zoom.toDouble())
                            val tapped = MapMath.worldPixelToLatLon(
                                px = cw.x + (tapOffset.x - canvasWidth / 2f),
                                py = cw.y + (tapOffset.y - canvasHeight / 2f),
                                zoom = zoom.toDouble()
                            )
                            onDropPin(tapped.lat, tapped.lon)
                        }
                    },
                    onLongPress = { pressOffset ->
                        val cw = MapMath.latLonToWorldPixel(centerLat, centerLon, zoom.toDouble())
                        val tapped = MapMath.worldPixelToLatLon(
                            px = cw.x + (pressOffset.x - canvasWidth / 2f),
                            py = cw.y + (pressOffset.y - canvasHeight / 2f),
                            zoom = zoom.toDouble()
                        )
                        onDropPin(tapped.lat, tapped.lon)
                    }
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    val newZoom = (zoom + kotlin.math.ln(zoomChange.coerceIn(0.5f, 2f)) / kotlin.math.ln(2f))
                        .coerceIn(3.5f, 18.0f)
                    zoom = newZoom
                    val centerWorld = MapMath.latLonToWorldPixel(centerLat, centerLon, zoom.toDouble())
                    val newWorldX = centerWorld.x - pan.x
                    val newWorldY = centerWorld.y - pan.y
                    val nextCenter = MapMath.worldPixelToLatLon(newWorldX, newWorldY, zoom.toDouble())
                    centerLat = nextCenter.lat
                    centerLon = nextCenter.lon
                }
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationX = tiltAngle
                    rotationZ = mapRotationZ
                    scaleX = navScale
                    scaleY = navScale
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.72f)
                    cameraDistance = 12f * density
                }
        ) {
            val w = size.width
            val h = size.height
            // Keep reference to tileVersion so Compose redraws when tiles arrive
            val _v = tileVersion
            val centerWorld = MapMath.latLonToWorldPixel(centerLat, centerLon, zoom.toDouble())
            val anchorY = h * (0.5f + navOffsetYRatio)

            fun project(lat: Double, lon: Double): Offset {
                val wp = MapMath.latLonToWorldPixel(lat, lon, zoom.toDouble())
                return Offset(
                    x = (wp.x - centerWorld.x + w / 2.0).toFloat(),
                    y = (wp.y - centerWorld.y + anchorY).toFloat()
                )
            }

            // Day / Night background fallback
            drawRect(
                brush = Brush.radialGradient(
                    colors = if (state.isDarkTheme) {
                        listOf(Color(0xFF101C3F), MidnightBg)
                    } else {
                        listOf(Color(0xFFF3F6FB), Color(0xFFE1E9F4))
                    },
                    center = Offset(w * 0.4f, h * 0.38f),
                    radius = w * 0.9f
                )
            )

            // Draw real free OpenStreetMap / Esri tiles (Day = crisp normal colors, Night >=22:00 = dark Midnight filter)
            var drewAnyTile = false
            val scaleFactor = 2.0.pow((zoom - intZoom).toDouble())
            val drawTileSize = (MapMath.TILE_SIZE * scaleFactor).toFloat()
            val (minTx, maxTx, minTy, maxTy) = tileBounds
            for (tx in minTx..maxTx) {
                for (ty in minTy..maxTy) {
                    val bmp = visibleTiles["$intZoom/$tx/$ty"] ?: continue
                    drewAnyTile = true
                    val tileWorldX = tx * MapMath.TILE_SIZE * scaleFactor
                    val tileWorldY = ty * MapMath.TILE_SIZE * scaleFactor
                    val screenX = (tileWorldX - centerWorld.x + w / 2.0).toFloat()
                    val screenY = (tileWorldY - centerWorld.y + anchorY).toFloat()
                    drawImage(
                        image = bmp.asImageBitmap(),
                        dstOffset = IntOffset(screenX.roundToInt(), screenY.roundToInt()),
                        dstSize = IntSize(ceil(drawTileSize + 1f).toInt(), ceil(drawTileSize + 1f).toInt()),
                        colorFilter = if (state.isDarkTheme) midnightFilter else null
                    )
                }
            }

            // Offline fallback stylized Baku coastlines & major roads when tiles aren't loaded yet
            if (!drewAnyTile) {
                val seaPath = Path().apply {
                    val p0 = project(40.350, 49.760)
                    val p1 = project(40.362, 49.828)
                    val p2 = project(40.365, 49.855)
                    val p3 = project(40.371, 49.890)
                    val p4 = project(40.355, 49.945)
                    val p5 = project(40.352, 50.005)
                    val p6 = project(40.385, 50.095)
                    val p7 = project(40.425, 50.140)
                    moveTo(p0.x, h + 120f)
                    lineTo(p0.x, p0.y)
                    lineTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    lineTo(p3.x, p3.y)
                    lineTo(p4.x, p4.y)
                    lineTo(p5.x, p5.y)
                    lineTo(p6.x, p6.y)
                    lineTo(p7.x, p7.y)
                    lineTo(w + 200f, h + 120f)
                    close()
                }
                drawPath(seaPath, color = CaspianSea)
                drawPath(seaPath, color = CaspianEdge, style = Stroke(width = 3f))

                val heydar = listOf(40.398 to 49.825, 40.409 to 49.867, 40.421 to 49.918, 40.445 to 49.985, 40.467 to 50.047)
                val babek = listOf(40.379 to 49.849, 40.389 to 49.895, 40.395 to 49.945, 40.410 to 50.010, 40.451 to 50.088)
                drawRoadPolyline(heydar.map { project(it.first, it.second) }, MapRoadMajor, 7f)
                drawRoadPolyline(babek.map { project(it.first, it.second) }, MapRoadMajor, 6f)
            }

            // All-roads live traffic & speed corridors overlay across Baku
            if (state.layers.traffic || state.isDriverMode) {
                val corridors = listOf(
                    Triple(listOf(40.409 to 49.867, 40.421 to 49.918), GoldWarn to "40 km/s", 5.5f),
                    Triple(listOf(40.421 to 49.918, 40.467 to 50.047), MintSafe to "90 km/s", 5.0f),
                    Triple(listOf(40.379 to 49.849, 40.389 to 49.895), CrimsonDanger to "20 km/s", 6.0f),
                    Triple(listOf(40.389 to 49.895, 40.410 to 50.010), MintSafe to "70 km/s", 5.0f),
                    Triple(listOf(40.371 to 49.925, 40.360 to 50.005), MintSafe to "80 km/s", 5.0f),
                    Triple(listOf(40.396 to 49.818, 40.415 to 49.878), GoldWarn to "35 km/s", 5.5f)
                )
                val speedPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = 20f
                    isFakeBoldText = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    isAntiAlias = true
                }
                val bgPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.argb(200, 10, 17, 40)
                    isAntiAlias = true
                }
                corridors.forEach { (pts, styleInfo, strokeW) ->
                    val (col, label) = styleInfo
                    val projected = pts.map { project(it.first, it.second) }
                    drawRoadPolyline(projected, col.copy(alpha = 0.72f), strokeW)
                    if (zoom >= 11.4f && projected.size >= 2) {
                        val mid = Offset(
                            (projected.first().x + projected.last().x) / 2f,
                            (projected.first().y + projected.last().y) / 2f
                        )
                        if (mid.x in 0f..w && mid.y in 0f..h) {
                            drawContext.canvas.nativeCanvas.drawRoundRect(
                                mid.x - 42f, mid.y - 16f, mid.x + 42f, mid.y + 12f,
                                12f, 12f, bgPaint
                            )
                            drawContext.canvas.nativeCanvas.drawText(label, mid.x, mid.y + 5f, speedPaint)
                        }
                    }
                }
            }

            // Weather radar overlay
            if (state.layers.weatherRadar) {
                val center = project(40.42, 49.92)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(BlueInfo.copy(alpha = 0.28f), Color.Transparent),
                        center = center,
                        radius = 180f
                    ),
                    center = center,
                    radius = 180f
                )
            }

            // Wind streamlines
            if (state.layers.wind) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(18f, 22f), windShift * 40f)
                for (i in 0..3) {
                    val y = h * (0.24f + i * 0.16f)
                    drawLine(
                        color = MintSafe.copy(alpha = 0.14f),
                        start = Offset(0f, y),
                        end = Offset(w, y + 40f),
                        strokeWidth = 2f,
                        pathEffect = dash
                    )
                }
            }

            // Driven GPS trajectory trail behind the car
            if (state.trackPoints.size >= 2) {
                val drivenPath = Path().apply {
                    val first = project(state.trackPoints.first().lat, state.trackPoints.first().lon)
                    moveTo(first.x, first.y)
                    for (i in 1 until state.trackPoints.size) {
                        val p = project(state.trackPoints[i].lat, state.trackPoints[i].lon)
                        lineTo(p.x, p.y)
                    }
                }
                drawPath(
                    path = drivenPath,
                    color = BlueInfo.copy(alpha = 0.35f),
                    style = Stroke(width = 12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = drivenPath,
                    color = BlueInfo,
                    style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Selected destination route polylines (glowing animated trajectory in both 2D & 3D!)
            val dest = state.destination
            val userPos = project(state.currentLat, state.currentLon)
            var headingDeg = 0f
            if (dest != null) {
                val destPos = project(dest.lat, dest.lon)
                state.routes.forEach { route ->
                    val isSelected = route.id == state.selectedRouteId
                    val routePath = if (route.geometry.size >= 2) {
                        Path().apply {
                            val first = project(route.geometry.first().lat, route.geometry.first().lon)
                            moveTo(first.x, first.y)
                            for (i in 1 until route.geometry.size) {
                                val p = project(route.geometry[i].lat, route.geometry[i].lon)
                                lineTo(p.x, p.y)
                            }
                        }
                    } else {
                        val mid = Offset(
                            x = (userPos.x + destPos.x) / 2f + route.pathOffset * w * 0.35f,
                            y = (userPos.y + destPos.y) / 2f - route.pathOffset * h * 0.18f
                        )
                        Path().apply {
                            moveTo(userPos.x, userPos.y)
                            quadraticTo(mid.x, mid.y, destPos.x, destPos.y)
                        }
                    }
                    if (isSelected) {
                        val targetPt = if (route.geometry.size >= 2) {
                            project(route.geometry[1].lat, route.geometry[1].lon)
                        } else destPos
                        val dx = targetPt.x - userPos.x
                        val dy = targetPt.y - userPos.y
                        headingDeg = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), (-dy).toDouble())).toFloat()

                        drawPath(
                            path = routePath,
                            color = route.color.copy(alpha = 0.32f),
                            style = Stroke(width = if (state.isDriverMode) 22f else 16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    drawPath(
                        path = routePath,
                        color = if (isSelected) route.color else route.color.copy(alpha = 0.38f),
                        style = Stroke(
                            width = if (isSelected) (if (state.isDriverMode) 10f else 6.5f) else 3.5f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    // Animated flowing direction dashes along the active car trajectory
                    if (isSelected) {
                        val flowDash = PathEffect.dashPathEffect(floatArrayOf(18f, 24f), -windShift * 84f)
                        drawPath(
                            path = routePath,
                            color = Color.White.copy(alpha = 0.85f),
                            style = Stroke(
                                width = if (state.isDriverMode) 3.6f else 2.4f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                                pathEffect = flowDash
                            )
                        )
                    }
                }

                // Destination pin
                drawCircle(GoldWarn.copy(alpha = 0.30f), radius = 24f, center = destPos)
                drawCircle(GoldWarn, radius = 11f, center = destPos)
                drawCircle(MidnightBg, radius = 5f, center = destPos)
            }

            // Hazard & Camera markers
            if (state.layers.hazards || state.layers.cameras) {
                state.hazards.forEach { hItem ->
                    val show = when (hItem.type) {
                        "Kamera" -> state.layers.cameras
                        else -> state.layers.hazards
                    }
                    if (show) {
                        val hp = project(hItem.lat, hItem.lon)
                        val dotColor = when (hItem.type) {
                            "Qəza" -> CrimsonDanger
                            "Polis" -> BlueInfo
                            "Kamera" -> GoldWarn
                            "Tıxac" -> Color(0xFFFF7A00)
                            else -> MintSafe
                        }
                        drawCircle(dotColor.copy(alpha = 0.25f), radius = 14f, center = hp)
                        drawCircle(dotColor, radius = 6.5f, center = hp)
                        drawCircle(Color.White, radius = 2.2f, center = hp)
                    }
                }
            }

            // Speed limit Radar / Camera signs on the map
            if (state.layers.cameras) {
                val paint = android.graphics.Paint().apply {
                    color = android.graphics.Color.BLACK
                    textSize = 22f
                    isFakeBoldText = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    isAntiAlias = true
                }
                state.radars.forEach { radar ->
                    val rp = project(radar.lat, radar.lon)
                    if (rp.x in -40f..(w + 40f) && rp.y in -40f..(h + 40f)) {
                        drawCircle(CrimsonDanger.copy(alpha = 0.24f), radius = 24f, center = rp)
                        drawCircle(Color.White, radius = 17f, center = rp)
                        drawCircle(CrimsonDanger, radius = 17f, center = rp, style = Stroke(width = 3.5f))
                        drawContext.canvas.nativeCanvas.drawText(
                            "${radar.limitKmh}",
                            rp.x,
                            rp.y + 7.5f,
                            paint
                        )
                    }
                }
            }

            // Baku center marker
            val baku = BAKU_PLACES.first()
            val bakuPos = project(baku.lat, baku.lon)
            drawCircle(MintSafe.copy(alpha = 0.22f), radius = 16f, center = bakuPos)
            drawCircle(MintSafe, radius = 8f, center = bakuPos)

            // User live GPS dot OR rotating directional car navigation arrow in Driver Mode
            val mpp = MapMath.metersPerPixel(state.currentLat, zoom.toDouble()).coerceAtLeast(0.5)
            val accuracyPx = (state.gpsAccuracyM / mpp).toFloat().coerceIn(20f, 96f)
            drawCircle(BlueInfo.copy(alpha = 0.14f), radius = accuracyPx, center = userPos)
            drawCircle(
                color = BlueInfo.copy(alpha = 0.4f),
                radius = accuracyPx,
                center = userPos,
                style = Stroke(width = 1.5f)
            )
            drawCircle(
                color = MintSafe.copy(alpha = pulseAlpha),
                radius = 18f * pulseRadius,
                center = userPos
            )
            if (state.isDriverMode) {
                rotate(degrees = headingDeg, pivot = userPos) {
                    val arrow = Path().apply {
                        moveTo(userPos.x, userPos.y - 22f)
                        lineTo(userPos.x + 15f, userPos.y + 15f)
                        lineTo(userPos.x, userPos.y + 7f)
                        lineTo(userPos.x - 15f, userPos.y + 15f)
                        close()
                    }
                    drawPath(arrow, color = Color.White)
                    drawPath(arrow, color = MintSafe, style = Stroke(width = 4f, join = StrokeJoin.Round))
                    drawCircle(MintSafe, radius = 4.5f, center = userPos)
                }
            } else {
                drawCircle(Color.White, radius = 9.5f, center = userPos)
                drawCircle(BlueInfo, radius = 6.5f, center = userPos)
            }
        }

        // Soft horizon blend in 3D drone chase mode
        if (state.isDriverMode && state.isNav3D) {
            val horizonColor = if (state.isDarkTheme) MidnightBg else Color(0xFFDCE6F4)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(horizonColor, horizonColor.copy(alpha = 0.55f), Color.Transparent)
                        )
                    )
            )
        }

        // Active crash road-closed badge
        if (state.activeCrashCount > 0) {
            Surface(
                color = CrimsonDanger,
                shape = RoundedCornerShape(999.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 186.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = "Yol bağlıdır",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${state.activeCrashCount} aktiv qəza • Yol məhduddur",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }

        // Floating ETA pill when destination route selected
        val route = state.selectedRoute
        if (route != null) {
            Surface(
                color = MidnightGlassStrong,
                shape = RoundedCornerShape(999.dp),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 110.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(route.color)
                    )
                    Icon(
                        imageVector = Icons.Default.Route,
                        contentDescription = "Marşrut",
                        tint = GoldWarn,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${route.durationMin} dəq • ${String.format(Locale.US, "%.1f", route.distanceKm)} km",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        color = GoldWarn
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawRoadPolyline(
    points: List<Offset>,
    color: Color,
    strokeWidth: Float
) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
            lineTo(points[i].x, points[i].y)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
