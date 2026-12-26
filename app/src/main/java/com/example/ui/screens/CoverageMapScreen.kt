package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOdn
import com.example.data.NetworkArea
import com.example.data.SupportTicket
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaCyanGlow
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaMagenta
import com.example.ui.theme.AbaNavy
import com.example.ui.theme.AbaTextSecondary
import com.example.ui.theme.AbaWarning

private data class MapPoint(
    val id: String,
    val type: String,
    val lat: Double,
    val lng: Double,
    val area: String
)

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
    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val fCentrals = centrals.filter { (selectedArea == null || it.area == selectedArea.name) && (it.latitude != 0.0 || it.longitude != 0.0) }
    val fOdns = odns.filter { (selectedArea == null || it.area == selectedArea.name) && (it.latitude != 0.0 || it.longitude != 0.0) }
    val fFats = fats.filter { (selectedArea == null || it.area == selectedArea.name) && (it.latitude != 0.0 || it.longitude != 0.0) }
    val fTickets = tickets.filter { (selectedArea == null || it.area == selectedArea.name) && (it.latitude != 0.0 || it.longitude != 0.0) }

    val allPoints = remember(fCentrals, fOdns, fFats, fTickets) {
        buildList {
            fCentrals.forEach { add(MapPoint(it.id, "CENTRAL", it.latitude, it.longitude, it.area)) }
            fOdns.forEach { add(MapPoint(it.id, "ODN", it.latitude, it.longitude, it.area)) }
            fFats.forEach { add(MapPoint(it.id, "FAT", it.latitude, it.longitude, it.area)) }
            fTickets.forEach { add(MapPoint(it.id, "SOPORTE", it.latitude, it.longitude, it.area)) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AbaIceBg)
            .padding(horizontal = 16.dp)
            .testTag("coverage_map_screen")
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        AreaFilterStrip(selectedArea = selectedArea, onSelect = onSelectArea)
        Spacer(modifier = Modifier.height(10.dp))

        if (allPoints.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(AbaCobalt.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = null, tint = AbaCobalt, modifier = Modifier.size(32.dp))
                    }
                    Text(
                        "Mapa de cobertura listo",
                        style = MaterialTheme.typography.titleLarge.copy(color = AbaNavy),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Registra centrales, ODNs, FATs o soporte con coordenadas GPS reales para visualizar las rutas de fibra óptica y la cobertura de las 4 áreas.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = AbaTextSecondary),
                        textAlign = TextAlign.Center
                    )
                    if (canAddNetwork) {
                        Button(
                            onClick = onAddNetworkClick,
                            colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Registrar en Red")
                        }
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0A1D4D),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 12.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(0.8f, 4.5f)
                                    panOffset += pan
                                }
                            }
                    ) {
                        val pad = 56f
                        val gridColor = Color.White.copy(alpha = 0.08f)
                        for (i in 1..6) {
                            val x = size.width * i / 7f
                            val y = size.height * i / 7f
                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        }

                        val minLat = allPoints.minOf { it.lat }
                        val maxLat = allPoints.maxOf { it.lat }
                        val minLng = allPoints.minOf { it.lng }
                        val maxLng = allPoints.maxOf { it.lng }
                        val latSpan = (maxLat - minLat).coerceAtLeast(0.002)
                        val lngSpan = (maxLng - minLng).coerceAtLeast(0.002)
                        val center = Offset(size.width / 2f, size.height / 2f)

                        fun project(lat: Double, lng: Double): Offset {
                            val nx = ((lng - minLng) / lngSpan).toFloat()
                            val ny = (1.0 - (lat - minLat) / latSpan).toFloat()
                            val raw = Offset(
                                pad + nx * (size.width - pad * 2f),
                                pad + ny * (size.height - pad * 2f)
                            )
                            return center + (raw - center) * scale + panOffset
                        }

                        val centralPos = fCentrals.associate { it.id to project(it.latitude, it.longitude) }
                        val odnPos = fOdns.associate { it.id to project(it.latitude, it.longitude) }
                        val fatPos = fFats.associate { it.id to project(it.latitude, it.longitude) }

                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        // Fiber trunk: Central -> ODN
                        fOdns.forEach { o ->
                            val start = centralPos[o.centralId]
                            val end = odnPos[o.id]
                            if (start != null && end != null) {
                                drawLine(
                                    color = AbaCyanGlow.copy(alpha = 0.7f),
                                    start = start,
                                    end = end,
                                    strokeWidth = 3.2f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        // Distribution: ODN -> FAT (fallback Central -> FAT)
                        fFats.forEach { f ->
                            val start = odnPos[f.odnId] ?: centralPos[f.centralId]
                            val end = fatPos[f.id]
                            if (start != null && end != null) {
                                drawLine(
                                    color = Color.White.copy(alpha = 0.55f),
                                    start = start,
                                    end = end,
                                    strokeWidth = 2.2f,
                                    pathEffect = dashEffect
                                )
                            }
                        }

                        // ODN nodes
                        fOdns.forEach { o ->
                            val p = odnPos[o.id] ?: return@forEach
                            drawCircle(color = AbaMagenta.copy(alpha = 0.28f), radius = 22f, center = p)
                            drawCircle(color = AbaMagenta, radius = 10f, center = p)
                        }

                        // Support tickets
                        fTickets.forEach { t ->
                            val p = project(t.latitude, t.longitude)
                            drawCircle(color = AbaWarning.copy(alpha = 0.30f), radius = 16f, center = p)
                            drawCircle(color = AbaWarning, radius = 7f, center = p)
                        }

                        // FAT points
                        fFats.forEach { f ->
                            val p = fatPos[f.id] ?: return@forEach
                            drawCircle(color = areaColor(f.area).copy(alpha = 0.25f), radius = 18f, center = p)
                            drawCircle(color = Color.White, radius = 8.5f, center = p)
                        }

                        // Central hubs
                        fCentrals.forEach { c ->
                            val p = centralPos[c.id] ?: return@forEach
                            drawCircle(color = areaColor(c.area).copy(alpha = 0.35f), radius = 30f, center = p)
                            drawCircle(color = areaColor(c.area), radius = 15f, center = p)
                            drawCircle(color = Color.White, radius = 6f, center = p)
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        IconButton(onClick = {
                            scale = 1f
                            panOffset = Offset.Zero
                        }) {
                            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Centrar mapa", tint = Color.White)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AbaNavy.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LegendDot(AbaCobalt, "Central (${fCentrals.size})")
                            LegendDot(AbaMagenta, "ODN (${fOdns.size})")
                            LegendDot(Color.White, "FAT (${fFats.size})")
                            LegendDot(AbaWarning, "Sop. (${fTickets.size})")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(88.dp))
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
                fontWeight = FontWeight.Medium
            )
        )
    }
}
