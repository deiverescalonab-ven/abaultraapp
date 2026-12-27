package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOdn
import com.example.data.NetworkArea
import com.example.data.SupportTicket
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaDanger
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaMagenta
import com.example.ui.theme.AbaNavy
import com.example.ui.theme.AbaOutline
import com.example.ui.theme.AbaSuccess
import com.example.ui.theme.AbaTextSecondary
import com.example.ui.theme.AbaWarning
import com.example.util.GpsCoordinate
import com.example.util.LocationHelper
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import java.io.File
import java.util.Locale

private val DEFAULT_FALLBACK_POINT = GeoPoint(10.4806, -66.9036)

private data class SelectedMapElement(
    val title: String,
    val typeLabel: String,
    val areaLabel: String,
    val detail: String,
    val latitude: Double,
    val longitude: Double,
    val color: Color
)

@SuppressLint("ClickableViewAccessibility")
@Composable
fun CoverageMapScreen(
    centrals: List<FiberCentral>,
    odns: List<FiberOdn>,
    fats: List<FatTerminal>,
    tickets: List<SupportTicket>,
    selectedArea: NetworkArea?,
    onSelectArea: (NetworkArea?) -> Unit,
    canAddNetwork: Boolean = true,
    onAddNetworkClick: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasLocationPermission by remember {
        mutableStateOf(LocationHelper.hasLocationPermission(context))
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }
    var userLocation by remember { mutableStateOf<GpsCoordinate?>(null) }
    var isLocating by remember { mutableStateOf(false) }
    var gpsErrorMessage by remember { mutableStateOf<String?>(null) }
    var followUser by remember { mutableStateOf(true) }
    var hasCenteredInitial by remember { mutableStateOf(false) }
    var useTopoLayer by remember { mutableStateOf(false) }
    var selectedElement by remember { mutableStateOf<SelectedMapElement?>(null) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    val fCentrals = remember(centrals, selectedArea) {
        centrals.filter { (selectedArea == null || it.area == selectedArea.name) && (it.latitude != 0.0 || it.longitude != 0.0) }
    }
    val fOdns = remember(odns, selectedArea) {
        odns.filter { (selectedArea == null || it.area == selectedArea.name) && (it.latitude != 0.0 || it.longitude != 0.0) }
    }
    val fFats = remember(fats, selectedArea) {
        fats.filter { (selectedArea == null || it.area == selectedArea.name) && (it.latitude != 0.0 || it.longitude != 0.0) }
    }
    val fTickets = remember(tickets, selectedArea) {
        tickets.filter { (selectedArea == null || it.area == selectedArea.name) && (it.latitude != 0.0 || it.longitude != 0.0) }
    }

    // Configure osmdroid once using internal cache (no storage permissions needed)
    remember(context) {
        val cfg = Configuration.getInstance()
        val baseDir = File(context.cacheDir, "osmdroid")
        val tileCache = File(baseDir, "tiles")
        if (!tileCache.exists()) tileCache.mkdirs()
        cfg.userAgentValue = context.packageName
        cfg.osmdroidBasePath = baseDir
        cfg.osmdroidTileCache = tileCache
        true
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (!granted) {
            gpsErrorMessage = "Activa el permiso de ubicación para centrar el mapa en tu posición actual."
            isLocating = false
        } else {
            gpsErrorMessage = null
            followUser = true
        }
    }

    // Automatically request location permission once on screen entry
    LaunchedEffect(Unit) {
        if (!hasLocationPermission && !permissionRequestedOnce) {
            permissionRequestedOnce = true
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Stream live GPS updates when permission is granted
    LaunchedEffect(hasLocationPermission) {
        if (!hasLocationPermission) return@LaunchedEffect
        isLocating = true
        gpsErrorMessage = null
        try {
            LocationHelper.observeLocationUpdates(context).collect { coord ->
                userLocation = coord
                isLocating = false
                gpsErrorMessage = null
                val map = mapViewRef
                if (map != null && (!hasCenteredInitial || followUser)) {
                    val target = GeoPoint(coord.latitude, coord.longitude)
                    if (!hasCenteredInitial) {
                        hasCenteredInitial = true
                        map.controller.setZoom(16.0)
                        map.controller.setCenter(target)
                    } else {
                        map.controller.animateTo(target)
                    }
                }
            }
        } catch (e: Exception) {
            isLocating = false
            gpsErrorMessage = e.localizedMessage ?: "No se pudo obtener tu ubicación GPS."
        }
    }

    // Fallback initial center if GPS is unavailable or denied
    LaunchedEffect(mapViewRef, hasLocationPermission, fCentrals, fOdns, fFats, fTickets) {
        val map = mapViewRef ?: return@LaunchedEffect
        if (hasCenteredInitial || userLocation != null) return@LaunchedEffect
        if (!hasLocationPermission) {
            val firstPoint = fCentrals.firstOrNull()?.let { GeoPoint(it.latitude, it.longitude) }
                ?: fOdns.firstOrNull()?.let { GeoPoint(it.latitude, it.longitude) }
                ?: fFats.firstOrNull()?.let { GeoPoint(it.latitude, it.longitude) }
                ?: fTickets.firstOrNull()?.let { GeoPoint(it.latitude, it.longitude) }
            if (firstPoint != null) {
                map.controller.setZoom(14.5)
                map.controller.setCenter(firstPoint)
            } else {
                map.controller.setZoom(12.0)
                map.controller.setCenter(DEFAULT_FALLBACK_POINT)
            }
        }
    }

    // Proper lifecycle handling for osmdroid MapView
    DisposableEffect(lifecycleOwner, mapViewRef) {
        val map = mapViewRef
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> map?.onResume()
                Lifecycle.Event.ON_PAUSE -> map?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun recenterOnUser() {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
            return
        }
        followUser = true
        val existing = userLocation
        if (existing != null) {
            mapViewRef?.controller?.animateTo(GeoPoint(existing.latitude, existing.longitude), 16.5, 500L)
        }
        scope.launch {
            isLocating = true
            LocationHelper.getCurrentLocation(context)
                .onSuccess { coord ->
                    userLocation = coord
                    gpsErrorMessage = null
                    hasCenteredInitial = true
                    mapViewRef?.controller?.animateTo(
                        GeoPoint(coord.latitude, coord.longitude),
                        16.5,
                        500L
                    )
                }
                .onFailure { err ->
                    gpsErrorMessage = err.localizedMessage ?: "Activa el GPS del dispositivo."
                }
            isLocating = false
        }
    }

    fun fitAllPoints() {
        val map = mapViewRef ?: return
        val pts = buildList {
            userLocation?.let { add(GeoPoint(it.latitude, it.longitude)) }
            fCentrals.forEach { add(GeoPoint(it.latitude, it.longitude)) }
            fOdns.forEach { add(GeoPoint(it.latitude, it.longitude)) }
            fFats.forEach { add(GeoPoint(it.latitude, it.longitude)) }
            fTickets.forEach { add(GeoPoint(it.latitude, it.longitude)) }
        }
        if (pts.isEmpty()) return
        followUser = false
        if (pts.size == 1) {
            map.controller.animateTo(pts.first(), 16.0, 500L)
            return
        }
        val bbox = BoundingBox.fromGeoPoints(pts)
        map.zoomToBoundingBox(bbox, true, 120)
    }

    val totalNetworkPoints = fCentrals.size + fOdns.size + fFats.size + fTickets.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AbaIceBg)
            .padding(horizontal = 12.dp)
            .testTag("coverage_map_screen")
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        AreaFilterStrip(selectedArea = selectedArea, onSelect = onSelectArea)
        Spacer(modifier = Modifier.height(8.dp))

        // Permission or GPS status banner when needed
        AnimatedVisibility(visible = !hasLocationPermission || gpsErrorMessage != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AbaWarning.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AbaWarning.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GpsOff,
                        contentDescription = null,
                        tint = AbaWarning,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = gpsErrorMessage ?: "Permite acceso al GPS para centrar el mapa en tu ubicación.",
                        style = MaterialTheme.typography.bodySmall.copy(color = AbaNavy),
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!hasLocationPermission) {
                        Button(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("map_enable_gps_button")
                        ) {
                            Text("Permitir", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            shadowElevation = 5.dp,
            border = BorderStroke(1.dp, AbaOutline),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(bottom = 80.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("live_osm_map_view"),
                    factory = { ctx ->
                        MapView(ctx).apply {
                            setTileSource(TileSourceFactory.MAPNIK)
                            setMultiTouchControls(true)
                            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                            minZoomLevel = 3.0
                            maxZoomLevel = 20.0
                            controller.setZoom(12.5)
                            controller.setCenter(DEFAULT_FALLBACK_POINT)

                            setOnTouchListener { _, event ->
                                if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
                                    followUser = false
                                }
                                false
                            }

                            addMapListener(object : MapListener {
                                override fun onScroll(event: ScrollEvent?): Boolean = false
                                override fun onZoom(event: ZoomEvent?): Boolean = false
                            })

                            mapViewRef = this
                        }
                    },
                    update = { map ->
                        val desiredSource = if (useTopoLayer) TileSourceFactory.OpenTopo else TileSourceFactory.MAPNIK
                        if (map.tileProvider.tileSource.name() != desiredSource.name()) {
                            map.setTileSource(desiredSource)
                        }

                        map.overlays.clear()

                        val centralGeo = fCentrals.associate { it.id to GeoPoint(it.latitude, it.longitude) }
                        val odnGeo = fOdns.associate { it.id to GeoPoint(it.latitude, it.longitude) }
                        val fatGeo = fFats.associate { it.id to GeoPoint(it.latitude, it.longitude) }

                        // Fiber trunk lines: Central -> ODN
                        fOdns.forEach { odn ->
                            val start = centralGeo[odn.centralId]
                            val end = odnGeo[odn.id]
                            if (start != null && end != null) {
                                val line = Polyline().apply {
                                    setPoints(listOf(start, end))
                                    outlinePaint.color = AbaCobalt.toArgb()
                                    outlinePaint.strokeWidth = 7f
                                    outlinePaint.strokeCap = Paint.Cap.ROUND
                                }
                                map.overlays.add(line)
                            }
                        }

                        // Distribution lines: ODN -> FAT (fallback Central -> FAT)
                        fFats.forEach { fat ->
                            val start = odnGeo[fat.odnId] ?: centralGeo[fat.centralId]
                            val end = fatGeo[fat.id]
                            if (start != null && end != null) {
                                val line = Polyline().apply {
                                    setPoints(listOf(start, end))
                                    outlinePaint.color = AbaNavy.copy(alpha = 0.72f).toArgb()
                                    outlinePaint.strokeWidth = 5f
                                    outlinePaint.pathEffect = DashPathEffect(floatArrayOf(16f, 10f), 0f)
                                }
                                map.overlays.add(line)
                            }
                        }

                        // Support tickets markers
                        val ticketIcon = createDotMarkerDrawable(context, AbaWarning.toArgb(), 14, true)
                        fTickets.forEach { t ->
                            val marker = Marker(map).apply {
                                position = GeoPoint(t.latitude, t.longitude)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = ticketIcon
                                title = t.clientName.ifBlank { t.ticketCode }
                                setOnMarkerClickListener { _, _ ->
                                    selectedElement = SelectedMapElement(
                                        title = t.clientName.ifBlank { "Orden ${t.ticketCode}" },
                                        typeLabel = t.typeEnum.label,
                                        areaLabel = t.areaEnum.shortLabel,
                                        detail = "${t.statusEnum.label} · ${t.fatCode.ifBlank { "Sin FAT" }}",
                                        latitude = t.latitude,
                                        longitude = t.longitude,
                                        color = AbaWarning
                                    )
                                    true
                                }
                            }
                            map.overlays.add(marker)
                        }

                        // ODN markers
                        val odnIcon = createDotMarkerDrawable(context, AbaMagenta.toArgb(), 16, true)
                        fOdns.forEach { odn ->
                            val marker = Marker(map).apply {
                                position = GeoPoint(odn.latitude, odn.longitude)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = odnIcon
                                title = odn.code
                                setOnMarkerClickListener { _, _ ->
                                    selectedElement = SelectedMapElement(
                                        title = "${odn.code} · ${odn.name}",
                                        typeLabel = "ODN",
                                        areaLabel = odn.areaEnum.shortLabel,
                                        detail = "Central ${odn.centralCode} · Splitter ${odn.splitterRatio}",
                                        latitude = odn.latitude,
                                        longitude = odn.longitude,
                                        color = AbaMagenta
                                    )
                                    true
                                }
                            }
                            map.overlays.add(marker)
                        }

                        // FAT markers
                        fFats.forEach { fat ->
                            val color = areaColor(fat.area)
                            val marker = Marker(map).apply {
                                position = GeoPoint(fat.latitude, fat.longitude)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = createDotMarkerDrawable(context, color.toArgb(), 15, true, innerDotWhite = true)
                                title = fat.code
                                setOnMarkerClickListener { _, _ ->
                                    selectedElement = SelectedMapElement(
                                        title = "${fat.code} · ${fat.name}",
                                        typeLabel = "FAT",
                                        areaLabel = fat.areaEnum.shortLabel,
                                        detail = "${fat.usedPorts}/${fat.totalPorts} puertos · ${fat.statusEnum.label}",
                                        latitude = fat.latitude,
                                        longitude = fat.longitude,
                                        color = color
                                    )
                                    true
                                }
                            }
                            map.overlays.add(marker)
                        }

                        // Central markers
                        fCentrals.forEach { cen ->
                            val color = areaColor(cen.area)
                            val marker = Marker(map).apply {
                                position = GeoPoint(cen.latitude, cen.longitude)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = createDotMarkerDrawable(context, color.toArgb(), 22, true, innerDotWhite = true)
                                title = cen.code
                                setOnMarkerClickListener { _, _ ->
                                    selectedElement = SelectedMapElement(
                                        title = "${cen.code} · ${cen.name}",
                                        typeLabel = "Central",
                                        areaLabel = cen.areaEnum.shortLabel,
                                        detail = "${cen.capacityPorts} puertos · ${cen.statusEnum.label}",
                                        latitude = cen.latitude,
                                        longitude = cen.longitude,
                                        color = color
                                    )
                                    true
                                }
                            }
                            map.overlays.add(marker)
                        }

                        // Live user GPS position + accuracy halo
                        userLocation?.let { loc ->
                            val geo = GeoPoint(loc.latitude, loc.longitude)
                            if (loc.accuracyMeters > 3f) {
                                val circle = Polygon(map).apply {
                                    points = Polygon.pointsAsCircle(geo, loc.accuracyMeters.toDouble().coerceAtMost(250.0))
                                    fillPaint.color = AbaCobalt.copy(alpha = 0.14f).toArgb()
                                    outlinePaint.color = AbaCobalt.copy(alpha = 0.45f).toArgb()
                                    outlinePaint.strokeWidth = 2f
                                }
                                map.overlays.add(circle)
                            }
                            val userMarker = Marker(map).apply {
                                position = geo
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = createUserGpsDrawable(context)
                                title = "Mi ubicación actual"
                                setOnMarkerClickListener { _, _ ->
                                    val acc = if (loc.accuracyMeters > 0f) " · Precisión ±${loc.accuracyMeters.toInt()} m" else ""
                                    selectedElement = SelectedMapElement(
                                        title = "Tu ubicación en vivo",
                                        typeLabel = "GPS",
                                        areaLabel = "Tiempo real",
                                        detail = "Posicionamiento activo$acc",
                                        latitude = loc.latitude,
                                        longitude = loc.longitude,
                                        color = AbaCobalt
                                    )
                                    true
                                }
                            }
                            map.overlays.add(userMarker)
                        }

                        map.invalidate()
                    }
                )

                // Top-left live GPS status chip
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when {
                            isLocating -> CircularProgressIndicator(
                                color = AbaCobalt,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(12.dp)
                            )
                            userLocation != null -> Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(AbaSuccess)
                            )
                            else -> Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(AbaDanger)
                            )
                        }
                        val statusText = when {
                            isLocating && userLocation == null -> "Buscando GPS..."
                            userLocation != null -> {
                                val u = userLocation!!
                                String.format(Locale.US, "GPS · %.5f, %.5f", u.latitude, u.longitude)
                            }
                            else -> "GPS inactivo"
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = AbaNavy,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp
                            ),
                            maxLines = 1
                        )
                    }
                }

                // Right-side map control column (layer toggle, zoom +/-, fit all, my location)
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MapControlButton(
                        onClick = { useTopoLayer = !useTopoLayer },
                        containerColor = if (useTopoLayer) AbaCobalt else Color.White,
                        contentColor = if (useTopoLayer) Color.White else AbaNavy,
                        contentDescription = "Cambiar tipo de mapa",
                        testTag = "map_layer_button"
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    MapControlButton(
                        onClick = { mapViewRef?.controller?.zoomIn() },
                        contentDescription = "Acercar mapa",
                        testTag = "map_zoom_in_button"
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    MapControlButton(
                        onClick = { mapViewRef?.controller?.zoomOut() },
                        contentDescription = "Alejar mapa",
                        testTag = "map_zoom_out_button"
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    if (totalNetworkPoints > 0) {
                        MapControlButton(
                            onClick = { fitAllPoints() },
                            contentDescription = "Ver toda la red",
                            testTag = "map_fit_all_button"
                        ) {
                            Icon(Icons.Rounded.FitScreen, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    }
                    MapControlButton(
                        onClick = { recenterOnUser() },
                        containerColor = if (followUser && userLocation != null) AbaCobalt else Color.White,
                        contentColor = if (followUser && userLocation != null) Color.White else AbaCobalt,
                        contentDescription = "Centrar en mi ubicación",
                        testTag = "map_my_location_button"
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(21.dp))
                    }
                }

                // Bottom overlay stack: selected marker card + compact legend
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedVisibility(
                        visible = selectedElement != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        selectedElement?.let { el ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                shadowElevation = 6.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(el.color)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = el.title,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    color = AbaNavy,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            StatusPill(el.typeLabel, el.color.copy(alpha = 0.14f), el.color)
                                        }
                                        Text(
                                            text = "${el.areaLabel} · ${el.detail}",
                                            style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.6f, %.6f", el.latitude, el.longitude),
                                            style = MaterialTheme.typography.labelSmall.copy(color = AbaCobalt)
                                        )
                                    }
                                    IconButton(onClick = { selectedElement = null }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar detalle", tint = AbaTextSecondary)
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AbaNavy.copy(alpha = 0.90f),
                            shadowElevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LegendDot(AbaCobalt, "Cen (${fCentrals.size})")
                                LegendDot(AbaMagenta, "ODN (${fOdns.size})")
                                LegendDot(Color.White, "FAT (${fFats.size})")
                                LegendDot(AbaWarning, "Sop (${fTickets.size})")
                            }
                        }

                        if (canAddNetwork && totalNetworkPoints == 0) {
                            Button(
                                onClick = onAddNetworkClick,
                                colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Agregar", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapControlButton(
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    containerColor: Color = Color.White,
    contentColor: Color = AbaNavy,
    content: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = containerColor.copy(alpha = 0.95f),
        shadowElevation = 4.dp,
        modifier = Modifier.size(48.dp)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .testTag(testTag)
                .semantics { this.contentDescription = contentDescription }
        ) {
            Box(contentAlignment = Alignment.Center) {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalContentColor provides contentColor
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = Color.White,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp
            )
        )
    }
}

private fun createDotMarkerDrawable(
    context: Context,
    fillColor: Int,
    radiusDp: Int,
    whiteBorder: Boolean,
    innerDotWhite: Boolean = false
): Drawable {
    val density = context.resources.displayMetrics.density
    val r = radiusDp * density * 0.65f
    val borderW = if (whiteBorder) 2.5f * density else 0f
    val sizePx = ((r + borderW + 2f * density) * 2f).toInt().coerceAtLeast(24)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f

    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    // Soft shadow halo
    paint.color = android.graphics.Color.argb(65, 10, 32, 92)
    canvas.drawCircle(cx, cy + density, r + borderW, paint)

    if (whiteBorder) {
        paint.color = android.graphics.Color.WHITE
        canvas.drawCircle(cx, cy, r + borderW * 0.7f, paint)
    }

    paint.color = fillColor
    canvas.drawCircle(cx, cy, r, paint)

    if (innerDotWhite) {
        paint.color = android.graphics.Color.WHITE
        canvas.drawCircle(cx, cy, r * 0.36f, paint)
    }

    return BitmapDrawable(context.resources, bitmap)
}

private fun createUserGpsDrawable(context: Context): Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (40f * density).toInt().coerceAtLeast(48)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f

    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    // Outer translucent blue pulse halo
    paint.color = android.graphics.Color.argb(60, 20, 82, 226)
    canvas.drawCircle(cx, cy, 16f * density, paint)

    // White ring
    paint.color = android.graphics.Color.WHITE
    canvas.drawCircle(cx, cy, 9.5f * density, paint)

    // Solid Cobalt core dot
    paint.color = android.graphics.Color.rgb(20, 82, 226)
    canvas.drawCircle(cx, cy, 6.8f * density, paint)

    return BitmapDrawable(context.resources, bitmap)
}
