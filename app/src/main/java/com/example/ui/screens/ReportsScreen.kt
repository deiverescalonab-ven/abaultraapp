package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SettingsInputComponent
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.data.ActivityLog
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOdn
import com.example.data.NetworkArea
import com.example.data.Reparacion
import com.example.data.ReportPeriod
import com.example.data.SupportTicket
import com.example.data.SupportType
import com.example.data.TicketStatus
import com.example.ui.theme.AbaArea2
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaCyanGlow
import com.example.ui.theme.AbaDanger
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaMagenta
import com.example.ui.theme.AbaNavy
import com.example.ui.theme.AbaOutline
import com.example.ui.theme.AbaRoyalDeep
import com.example.ui.theme.AbaSuccess
import com.example.ui.theme.AbaSurfaceTint
import com.example.ui.theme.AbaTextSecondary
import com.example.ui.theme.AbaWarning
import com.example.util.ExportHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ReportsScreen(
    ownerName: String,
    centrals: List<FiberCentral>,
    odns: List<FiberOdn>,
    fats: List<FatTerminal>,
    tickets: List<SupportTicket>,
    repairs: List<Reparacion> = emptyList(),
    logs: List<ActivityLog>,
    onReportGenerated: (type: String, detail: String) -> Unit,
    onInfoMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    var isExportingPdf by remember { mutableStateOf(false) }
    var isExportingExcel by remember { mutableStateOf(false) }
    var isExportingInstallationsExcel by remember { mutableStateOf(false) }

    val existingDays = remember(centrals, odns, fats, tickets, repairs, logs) {
        buildSet {
            add(todayKey)
            centrals.forEach { add(ExportHelper.dayKey(it.createdAt)) }
            odns.forEach { add(ExportHelper.dayKey(it.createdAt)) }
            fats.forEach { add(ExportHelper.dayKey(it.createdAt)) }
            tickets.forEach { add(ExportHelper.dayKey(it.createdAt)) }
            repairs.forEach { add(it.repairDate.ifBlank { ExportHelper.dayKey(it.createdAt) }) }
            logs.forEach { add(ExportHelper.dayKey(it.createdAt)) }
        }.sortedDescending()
    }

    // Scope: null = Reporte General, otherwise specific Area
    var selectedScopeArea by remember { mutableStateOf<NetworkArea?>(null) }
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.SEMANAL) }
    var selectedSpecificDay by remember { mutableStateOf(existingDays.firstOrNull() ?: todayKey) }
    var expandedSection by remember { mutableStateOf<String?>("inst") }

    val scopeSubtitle = remember(selectedScopeArea) {
        selectedScopeArea?.label ?: "Reporte General"
    }

    fun matchesPeriod(ts: com.google.firebase.Timestamp?, dateOverride: String = ""): Boolean {
        return when (selectedPeriod) {
            ReportPeriod.HOY -> (dateOverride.ifBlank { ExportHelper.dayKey(ts) }) == todayKey
            ReportPeriod.DIA_ESPECIFICO -> (dateOverride.ifBlank { ExportHelper.dayKey(ts) }) == selectedSpecificDay
            ReportPeriod.SEMANAL -> ExportHelper.isWithinLastDays(ts, 7)
            ReportPeriod.MENSUAL -> ExportHelper.isWithinLastDays(ts, 30)
        }
    }

    fun matchesArea(areaRaw: String): Boolean =
        selectedScopeArea == null || areaRaw == selectedScopeArea?.name

    val fCentrals = remember(selectedPeriod, selectedSpecificDay, selectedScopeArea, centrals) {
        centrals.filter { matchesPeriod(it.createdAt) && matchesArea(it.area) }
    }
    val fOdns = remember(selectedPeriod, selectedSpecificDay, selectedScopeArea, odns) {
        odns.filter { matchesPeriod(it.createdAt) && matchesArea(it.area) }
    }
    val fFats = remember(selectedPeriod, selectedSpecificDay, selectedScopeArea, fats) {
        fats.filter { matchesPeriod(it.createdAt) && matchesArea(it.area) }
    }
    val fTickets = remember(selectedPeriod, selectedSpecificDay, selectedScopeArea, tickets) {
        tickets.filter { matchesPeriod(it.createdAt) && matchesArea(it.area) }
    }
    val fInstalls = remember(fTickets) {
        fTickets.filter { it.type == SupportType.INSTALACION.name }
    }
    val fRepairs = remember(selectedPeriod, selectedSpecificDay, selectedScopeArea, repairs) {
        repairs.filter { matchesPeriod(it.createdAt, it.repairDate) && matchesArea(it.area) }
    }
    val fLogs = remember(selectedPeriod, selectedSpecificDay, selectedScopeArea, logs) {
        logs.filter {
            matchesPeriod(it.createdAt) &&
                (selectedScopeArea == null || it.area == "TODAS" || it.area == selectedScopeArea?.name)
        }
    }

    val periodTitle = when (selectedPeriod) {
        ReportPeriod.HOY -> "Día actual ($todayKey)"
        ReportPeriod.DIA_ESPECIFICO -> "Fecha $selectedSpecificDay"
        ReportPeriod.SEMANAL -> "Cierre semanal (7 días)"
        ReportPeriod.MENSUAL -> "Cierre mensual (30 días)"
    }

    val totalPorts = fFats.sumOf { it.totalPorts }.coerceAtLeast(0L)
    val usedPorts = fFats.sumOf { it.usedPorts }.coerceAtLeast(0L)
    val freePorts = (totalPorts - usedPorts).coerceAtLeast(0L)
    val occRatio = if (totalPorts > 0L) (usedPorts.toFloat() / totalPorts.toFloat()).coerceIn(0f, 1f) else 0f
    val totalDropMeters = fInstalls.sumOf { it.dropMeters } + fRepairs.sumOf { it.dropMeters }
    val allPowers = (fInstalls.map { it.rosetaPowerDbm } + fRepairs.map { it.rosetaPowerDbm }).filter { it < 0.0 }
    val avgPower = if (allPowers.isNotEmpty()) allPowers.average() else 0.0

    fun buildAndOpenPdf(shareOnly: Boolean) {
        if (isExportingPdf) return
        isExportingPdf = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                ExportHelper.generatePeriodPdfReport(
                    context = context,
                    periodTitle = periodTitle,
                    scopeSubtitle = scopeSubtitle,
                    selectedArea = selectedScopeArea,
                    ownerName = ownerName,
                    centrals = fCentrals,
                    odns = fOdns,
                    fats = fFats,
                    tickets = fTickets,
                    repairs = fRepairs,
                    logs = fLogs
                )
            }
            isExportingPdf = false
            result.onSuccess { file ->
                onReportGenerated(
                    "PDF",
                    "$scopeSubtitle · $periodTitle (${fCentrals.size} cent., ${fOdns.size} ODN, ${fFats.size} FAT, ${fInstalls.size} inst., ${fRepairs.size} rep.)"
                )
                if (shareOnly) {
                    ExportHelper.shareFile(context, file, "application/pdf", "Compartir PDF · $scopeSubtitle")
                } else {
                    ExportHelper.viewPdfFile(context, file)
                }
            }.onFailure { onInfoMessage("Error generando PDF: ${it.localizedMessage}") }
        }
    }

    fun downloadAllExcel() {
        if (isExportingExcel) return
        isExportingExcel = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                ExportHelper.downloadAllActivitiesXlsx(
                    context = context,
                    centrals = centrals,
                    odns = odns,
                    fats = fats,
                    tickets = tickets,
                    repairs = repairs,
                    logs = logs
                )
            }
            isExportingExcel = false
            result.onSuccess { saved ->
                onReportGenerated(
                    "Excel XLSX",
                    "Descarga directa: ${saved.fileName} (${centrals.size + odns.size + fats.size + tickets.size + repairs.size + logs.size} registros)."
                )
                onInfoMessage("Descargado en ${saved.locationLabel}")
            }.onFailure { onInfoMessage("Error descargando Excel (.xlsx): ${it.localizedMessage}") }
        }
    }

    fun downloadInstallationsByFatExcel() {
        if (isExportingInstallationsExcel) return
        val totalInstallations = tickets.count { it.typeEnum == SupportType.INSTALACION }
        if (totalInstallations == 0) {
            onInfoMessage("Aún no hay instalaciones registradas para descargar.")
            return
        }
        isExportingInstallationsExcel = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                ExportHelper.downloadInstallationsByFatXlsx(
                    context = context,
                    tickets = tickets
                )
            }
            isExportingInstallationsExcel = false
            result.onSuccess { saved ->
                onReportGenerated(
                    "Excel XLSX Instalaciones",
                    "Descarga directa: ${saved.fileName} ($totalInstallations instalaciones por FAT y puerto)."
                )
                onInfoMessage("Descargado en ${saved.locationLabel}")
            }.onFailure { onInfoMessage("Error descargando instalaciones (.xlsx): ${it.localizedMessage}") }
        }
    }

    fun openDatePicker() {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                selectedSpecificDay = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AbaIceBg)
            .testTag("reports_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live PDF Hero Banner Preview (with user's attached banner + aba mascot)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 6.dp,
                color = AbaNavy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .testTag("report_hero_preview")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = R.drawable.report_banner,
                        contentDescription = "Banner de reporte aba ultra",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Brand gradient scrim for sharp legibility
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        AbaNavy.copy(alpha = 0.90f),
                                        AbaCobalt.copy(alpha = 0.78f),
                                        AbaRoyalDeep.copy(alpha = 0.56f)
                                    )
                                )
                            )
                    )
                    // Bottom cyan-magenta accent line matching PDF
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(5.dp)
                            .background(Brush.horizontalGradient(listOf(AbaMagenta, AbaCyanGlow)))
                    )
                    // Mascot on right side
                    AsyncImage(
                        model = R.drawable.aba_mascot,
                        contentDescription = "Mascota aba ultra",
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomEnd,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 6.dp, bottom = 4.dp)
                            .size(width = 118.dp, height = 142.dp)
                    )
                    // Dynamic Title + Subtitle badge
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 18.dp, end = 122.dp, top = 12.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = AbaMagenta
                        ) {
                            Text(
                                text = "VISTA PREVIA PDF",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                ),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "Reporte Operativo",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.94f)
                        ) {
                            Text(
                                text = scopeSubtitle,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = selectedScopeArea?.let { areaColor(it.name) } ?: AbaCobalt,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = periodTitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.90f)
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 2. Scope (General vs Área) & Period Controls Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Alcance del reporte (Subtítulo PDF)",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = AbaNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedScopeArea == null,
                            onClick = { selectedScopeArea = null },
                            label = { Text("Reporte General", maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AbaCobalt,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("report_scope_general")
                        )
                        NetworkArea.entries.forEach { area ->
                            val c = areaColor(area.name)
                            FilterChip(
                                selected = selectedScopeArea == area,
                                onClick = { selectedScopeArea = area },
                                label = { Text(area.shortLabel, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = c,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("report_scope_${area.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = AbaOutline.copy(alpha = 0.6f))

                    Text(
                        text = "Período",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = AbaNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReportPeriod.entries.forEach { period ->
                            FilterChip(
                                selected = selectedPeriod == period,
                                onClick = { selectedPeriod = period },
                                label = { Text(period.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AbaMagenta,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("report_period_${period.name.lowercase()}")
                            )
                        }
                    }

                    AnimatedVisibility(visible = selectedPeriod == ReportPeriod.DIA_ESPECIFICO) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                existingDays.take(10).forEach { day ->
                                    FilterChip(
                                        selected = selectedSpecificDay == day,
                                        onClick = { selectedSpecificDay = day },
                                        label = { Text(day) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AbaNavy,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = ::openDatePicker,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Elegir otra fecha ($selectedSpecificDay)")
                            }
                        }
                    }
                }
            }
        }

        // 3. Visual 2x2 KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportKpiCard(
                        title = "Centrales",
                        value = fCentrals.size.toString(),
                        subtitle = "${fOdns.size} ODNs vinculadas",
                        accent = AbaCobalt,
                        icon = Icons.Rounded.Hub,
                        modifier = Modifier.weight(1f)
                    )
                    ReportKpiCard(
                        title = "FATs y puertos",
                        value = fFats.size.toString(),
                        subtitle = "$freePorts libres de $totalPorts",
                        accent = AbaArea2,
                        icon = Icons.Rounded.Router,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportKpiCard(
                        title = "Instalaciones",
                        value = fInstalls.size.toString(),
                        subtitle = "${fInstalls.count { it.status == TicketStatus.COMPLETADA.name }} completadas",
                        accent = AbaSuccess,
                        icon = Icons.Rounded.Build,
                        modifier = Modifier.weight(1f)
                    )
                    ReportKpiCard(
                        title = "Reparaciones",
                        value = fRepairs.size.toString(),
                        subtitle = "${fRepairs.count { it.status == TicketStatus.PENDIENTE.name }} pendientes",
                        accent = AbaMagenta,
                        icon = Icons.Rounded.SettingsInputComponent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Interactive Bar Chart + FAT Occupancy Donut
        item {
            val allInScope = selectedScopeArea == null
            val areaCounts = NetworkArea.entries.map { area ->
                val count = fCentrals.count { it.area == area.name } +
                    fOdns.count { it.area == area.name } +
                    fFats.count { it.area == area.name } +
                    fInstalls.count { it.area == area.name } +
                    fRepairs.count { it.area == area.name }
                Triple(area.shortLabel, count, areaColor(area.name))
            }
            val areaComp = listOf(
                Triple("Cent.", fCentrals.size, AbaCobalt),
                Triple("ODNs", fOdns.size, AbaArea2),
                Triple("FATs", fFats.size, AbaRoyalDeep),
                Triple("Inst.", fInstalls.size, AbaSuccess),
                Triple("Rep.", fRepairs.size, AbaMagenta)
            )
            val bars = if (allInScope) areaCounts else areaComp
            val maxBar = (bars.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (allInScope) "Actividad por Área" else "Resumen · ${selectedScopeArea?.shortLabel}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = AbaNavy,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        if (allInScope) {
                            Text(
                                text = "Toca un área para filtrar",
                                style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Bar Chart
                        Column(modifier = Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(112.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AbaIceBg)
                                    .padding(horizontal = 10.dp, vertical = 12.dp)
                            ) {
                                val slot = size.width / bars.size
                                val barW = (slot * 0.54f).coerceAtMost(28.dp.toPx())
                                bars.forEachIndexed { idx, (_, count, color) ->
                                    val frac = count.toFloat() / maxBar.toFloat()
                                    val h = if (count == 0) 6f else (size.height * frac).coerceAtLeast(12f)
                                    val x = idx * slot + (slot - barW) / 2f
                                    drawRoundRect(
                                        color = color,
                                        topLeft = Offset(x, size.height - h),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(10f, 10f)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                bars.forEachIndexed { idx, (label, count, color) ->
                                    val clickModifier = if (allInScope) {
                                        Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedScopeArea = NetworkArea.entries[idx] }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    } else {
                                        Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = clickModifier
                                    ) {
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = color,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = AbaTextSecondary,
                                                fontSize = 10.sp
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Right: FAT Port Occupancy Donut
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(0.8f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(AbaSurfaceTint)
                                .padding(vertical = 12.dp, horizontal = 8.dp)
                        ) {
                            Text(
                                text = "Puertos FAT",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = AbaNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(76.dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                    drawArc(
                                        color = AbaSuccess.copy(alpha = 0.25f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = stroke
                                    )
                                    if (occRatio > 0f) {
                                        drawArc(
                                            color = AbaCobalt,
                                            startAngle = -90f,
                                            sweepAngle = (occRatio * 360f).coerceAtLeast(12f),
                                            useCenter = false,
                                            style = stroke
                                        )
                                    }
                                }
                                Text(
                                    text = "${(occRatio * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = AbaNavy,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                            }
                            Text(
                                text = "$usedPorts ocup. · $freePorts libres",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = AbaTextSecondary,
                                    fontSize = 10.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    // Support Status Distribution Bar
                    val statusCounts = listOf(
                        Triple("Complet.", fInstalls.count { it.status == TicketStatus.COMPLETADA.name } + fRepairs.count { it.status == TicketStatus.COMPLETADA.name }, AbaSuccess),
                        Triple("Proceso", fInstalls.count { it.status == TicketStatus.EN_PROCESO.name } + fRepairs.count { it.status == TicketStatus.EN_PROCESO.name }, AbaCobalt),
                        Triple("Pend.", fInstalls.count { it.status == TicketStatus.PENDIENTE.name } + fRepairs.count { it.status == TicketStatus.PENDIENTE.name }, AbaWarning),
                        Triple("Cancel.", fInstalls.count { it.status == TicketStatus.CANCELADA.name } + fRepairs.count { it.status == TicketStatus.CANCELADA.name }, AbaDanger)
                    )
                    val totalOrders = statusCounts.sumOf { it.second }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Estado de órdenes (Instalaciones + Reparaciones): $totalOrders",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = AbaNavy,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(AbaIceBg)
                        ) {
                            if (totalOrders > 0) {
                                statusCounts.forEach { (_, count, color) ->
                                    if (count > 0) {
                                        Box(
                                            modifier = Modifier
                                                .weight(count.toFloat())
                                                .fillMaxSize()
                                                .background(color)
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            statusCounts.forEach { (label, count, color) ->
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
                                        text = "$label $count",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = AbaTextSecondary,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Key Technical Highlights Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(AbaIceBg)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Drop acumulado", style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary))
                            Text(
                                String.format(Locale.US, "%.0f m", totalDropMeters),
                                style = MaterialTheme.typography.labelLarge.copy(color = AbaNavy, fontWeight = FontWeight.ExtraBold)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Prom. Roseta", style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary))
                            Text(
                                if (avgPower < 0.0) String.format(Locale.US, "%.1f dBm", avgPower) else "—",
                                style = MaterialTheme.typography.labelLarge.copy(color = AbaCobalt, fontWeight = FontWeight.ExtraBold)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Bitácora", style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary))
                            Text(
                                "${fLogs.size} eventos",
                                style = MaterialTheme.typography.labelLarge.copy(color = AbaMagenta, fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    }

                    // Primary PDF Actions
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { buildAndOpenPdf(shareOnly = false) },
                            enabled = !isExportingPdf,
                            colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .height(48.dp)
                                .testTag("btn_view_pdf")
                        ) {
                            if (isExportingPdf) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Generando...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Descargar PDF", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = { buildAndOpenPdf(shareOnly = true) },
                            enabled = !isExportingPdf,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.95f)
                                .height(48.dp)
                                .testTag("btn_share_pdf")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compartir")
                        }
                    }
                }
            }
        }

        // 5. Interactive Expandable Preview Sections
        item {
            Text(
                text = "Contenido interactivo incluido en el PDF",
                style = MaterialTheme.typography.titleSmall.copy(
                    color = AbaNavy,
                    fontWeight = FontWeight.ExtraBold
                ),
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        item {
            ExpandableReportSection(
                title = "Instalaciones",
                count = fInstalls.size,
                accent = AbaSuccess,
                expanded = expandedSection == "inst",
                onToggle = { expandedSection = if (expandedSection == "inst") null else "inst" },
                lines = fInstalls.map {
                    "${it.clientName} · ${it.fatCode.ifBlank { "-" }}${if (it.portNumber > 0) " P#${it.portNumber}" else ""}" to it.statusEnum.label
                }
            )
        }
        item {
            ExpandableReportSection(
                title = "Reparaciones (ID reporte)",
                count = fRepairs.size,
                accent = AbaMagenta,
                expanded = expandedSection == "rep",
                onToggle = { expandedSection = if (expandedSection == "rep") null else "rep" },
                lines = fRepairs.map {
                    "#${it.reportId} · ${it.clientName} (${it.repairDate})" to it.statusEnum.label
                }
            )
        }
        item {
            ExpandableReportSection(
                title = "Centrales",
                count = fCentrals.size,
                accent = AbaCobalt,
                expanded = expandedSection == "cen",
                onToggle = { expandedSection = if (expandedSection == "cen") null else "cen" },
                lines = fCentrals.map {
                    "${it.code} · ${it.name} (${it.areaEnum.shortLabel})" to it.statusEnum.label
                }
            )
        }
        item {
            ExpandableReportSection(
                title = "ODNs y FATs",
                count = fOdns.size + fFats.size,
                accent = AbaArea2,
                expanded = expandedSection == "net",
                onToggle = { expandedSection = if (expandedSection == "net") null else "net" },
                lines = fOdns.map { "ODN ${it.code} · ${it.name}" to it.splitterRatio } +
                    fFats.map { "FAT ${it.code} · ${it.freePorts}/${it.totalPorts} libres" to it.statusEnum.label }
            )
        }

        // 6. Full Excel Export Card
        item {
            val totalInstallations = remember(tickets) {
                tickets.count { it.typeEnum == SupportType.INSTALACION }
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Descargas a Excel",
                        style = MaterialTheme.typography.titleSmall.copy(color = AbaNavy, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        "Descarga archivos Excel (.xlsx) directamente en la carpeta Descargas del dispositivo: todas las actividades (${centrals.size} centrales, ${odns.size} ODNs, ${fats.size} FATs, $totalInstallations instalaciones, ${repairs.size} reparaciones y ${logs.size} eventos) o únicamente las instalaciones agrupadas por FAT y puerto ascendente.",
                        style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary)
                    )
                    Button(
                        onClick = ::downloadAllExcel,
                        enabled = !isExportingExcel,
                        colors = ButtonDefaults.buttonColors(containerColor = AbaSuccess),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_download_excel")
                    ) {
                        if (isExportingExcel) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Descargando .xlsx...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Descargar todas las actividades (.xlsx)", fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = ::downloadInstallationsByFatExcel,
                        enabled = !isExportingInstallationsExcel,
                        colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_download_installations_excel")
                    ) {
                        if (isExportingInstallationsExcel) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Descargando .xlsx...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.Hub, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Instalaciones por FAT y puerto (.xlsx)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportKpiCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(color = AbaTextSecondary),
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    color = accent,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(color = AbaNavy),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExpandableReportSection(
    title: String,
    count: Int,
    accent: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    lines: List<Pair<String, String>>
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = AbaNavy,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = accent,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Contraer" else "Expandir",
                    tint = AbaTextSecondary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AbaIceBg.copy(alpha = 0.6f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (lines.isEmpty()) {
                        Text(
                            text = "Sin registros en este alcance y período.",
                            style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary)
                        )
                    } else {
                        lines.take(12).forEach { (left, right) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = left,
                                    style = MaterialTheme.typography.bodySmall.copy(color = AbaNavy),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = accent.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = right,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = accent,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (lines.size > 12) {
                            Text(
                                text = "…y ${lines.size - 12} registros más incluidos en el PDF.",
                                style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary)
                            )
                        }
                    }
                }
            }
        }
    }
}
