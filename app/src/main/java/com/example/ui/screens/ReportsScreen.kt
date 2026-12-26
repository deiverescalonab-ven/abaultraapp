package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLog
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOnu
import com.example.data.NetworkArea
import com.example.data.ReportPeriod
import com.example.data.SupportTicket
import com.example.data.SupportType
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaMagenta
import com.example.ui.theme.AbaNavy
import com.example.ui.theme.AbaSuccess
import com.example.ui.theme.AbaTextSecondary
import com.example.util.ExportHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ReportsScreen(
    ownerName: String,
    centrals: List<FiberCentral>,
    onus: List<FiberOnu>,
    fats: List<FatTerminal>,
    tickets: List<SupportTicket>,
    logs: List<ActivityLog>,
    onReportGenerated: (type: String, detail: String) -> Unit,
    onInfoMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }

    val existingDays = remember(centrals, onus, fats, tickets, logs) {
        buildSet {
            add(todayKey)
            centrals.forEach { add(ExportHelper.dayKey(it.createdAt)) }
            onus.forEach { add(ExportHelper.dayKey(it.createdAt)) }
            fats.forEach { add(ExportHelper.dayKey(it.createdAt)) }
            tickets.forEach { add(ExportHelper.dayKey(it.createdAt)) }
            logs.forEach { add(ExportHelper.dayKey(it.createdAt)) }
        }.sortedDescending()
    }

    var selectedPeriod by remember { mutableStateOf(ReportPeriod.HOY) }
    var selectedSpecificDay by remember { mutableStateOf(existingDays.firstOrNull() ?: todayKey) }

    val fCentrals = remember(selectedPeriod, selectedSpecificDay, centrals) {
        centrals.filter {
            when (selectedPeriod) {
                ReportPeriod.HOY -> ExportHelper.dayKey(it.createdAt) == todayKey
                ReportPeriod.DIA_ESPECIFICO -> ExportHelper.dayKey(it.createdAt) == selectedSpecificDay
                ReportPeriod.SEMANAL -> ExportHelper.isWithinLastDays(it.createdAt, 7)
                ReportPeriod.MENSUAL -> ExportHelper.isWithinLastDays(it.createdAt, 30)
            }
        }
    }
    val fOnus = remember(selectedPeriod, selectedSpecificDay, onus) {
        onus.filter {
            when (selectedPeriod) {
                ReportPeriod.HOY -> ExportHelper.dayKey(it.createdAt) == todayKey
                ReportPeriod.DIA_ESPECIFICO -> ExportHelper.dayKey(it.createdAt) == selectedSpecificDay
                ReportPeriod.SEMANAL -> ExportHelper.isWithinLastDays(it.createdAt, 7)
                ReportPeriod.MENSUAL -> ExportHelper.isWithinLastDays(it.createdAt, 30)
            }
        }
    }
    val fFats = remember(selectedPeriod, selectedSpecificDay, fats) {
        fats.filter {
            when (selectedPeriod) {
                ReportPeriod.HOY -> ExportHelper.dayKey(it.createdAt) == todayKey
                ReportPeriod.DIA_ESPECIFICO -> ExportHelper.dayKey(it.createdAt) == selectedSpecificDay
                ReportPeriod.SEMANAL -> ExportHelper.isWithinLastDays(it.createdAt, 7)
                ReportPeriod.MENSUAL -> ExportHelper.isWithinLastDays(it.createdAt, 30)
            }
        }
    }
    val fTickets = remember(selectedPeriod, selectedSpecificDay, tickets) {
        tickets.filter {
            when (selectedPeriod) {
                ReportPeriod.HOY -> ExportHelper.dayKey(it.createdAt) == todayKey
                ReportPeriod.DIA_ESPECIFICO -> ExportHelper.dayKey(it.createdAt) == selectedSpecificDay
                ReportPeriod.SEMANAL -> ExportHelper.isWithinLastDays(it.createdAt, 7)
                ReportPeriod.MENSUAL -> ExportHelper.isWithinLastDays(it.createdAt, 30)
            }
        }
    }
    val fLogs = remember(selectedPeriod, selectedSpecificDay, logs) {
        logs.filter {
            when (selectedPeriod) {
                ReportPeriod.HOY -> ExportHelper.dayKey(it.createdAt) == todayKey
                ReportPeriod.DIA_ESPECIFICO -> ExportHelper.dayKey(it.createdAt) == selectedSpecificDay
                ReportPeriod.SEMANAL -> ExportHelper.isWithinLastDays(it.createdAt, 7)
                ReportPeriod.MENSUAL -> ExportHelper.isWithinLastDays(it.createdAt, 30)
            }
        }
    }

    val periodTitle = when (selectedPeriod) {
        ReportPeriod.HOY -> "Reporte del día ($todayKey)"
        ReportPeriod.DIA_ESPECIFICO -> "Reporte del $selectedSpecificDay"
        ReportPeriod.SEMANAL -> "Cierre Semanal (7 días)"
        ReportPeriod.MENSUAL -> "Cierre Mensual (30 días)"
    }

    fun buildAndOpenPdf(shareOnly: Boolean) {
        ExportHelper.generatePeriodPdfReport(
            context = context,
            periodTitle = periodTitle,
            ownerName = ownerName,
            centrals = fCentrals,
            onus = fOnus,
            fats = fFats,
            tickets = fTickets,
            logs = fLogs
        ).onSuccess { file ->
            onReportGenerated(
                "PDF",
                "$periodTitle · ${fCentrals.size} cent., ${fOnus.size} ONU, ${fFats.size} FAT, ${fTickets.size} sop."
            )
            if (shareOnly) {
                ExportHelper.shareFile(context, file, "application/pdf", "Compartir $periodTitle")
            } else {
                ExportHelper.viewPdfFile(context, file)
            }
        }.onFailure { onInfoMessage("Error generando PDF: ${it.localizedMessage}") }
    }

    fun downloadAllExcel() {
        ExportHelper.generateFullCsvExcel(
            context = context,
            centrals = centrals,
            onus = onus,
            fats = fats,
            tickets = tickets,
            logs = logs
        ).onSuccess { file ->
            onReportGenerated(
                "Excel CSV",
                "Exportación total (${centrals.size + onus.size + fats.size + tickets.size + logs.size} filas)."
            )
            ExportHelper.shareFile(context, file, "text/csv", "Descargar Excel (CSV) aba ultra")
        }.onFailure { onInfoMessage("Error exportando Excel: ${it.localizedMessage}") }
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Period Selector Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Tipo de reporte PDF",
                        style = MaterialTheme.typography.titleSmall.copy(color = AbaNavy, fontWeight = FontWeight.Bold)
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
                                    selectedContainerColor = AbaCobalt,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("report_period_${period.name.lowercase()}")
                            )
                        }
                    }

                    if (selectedPeriod == ReportPeriod.DIA_ESPECIFICO) {
                        Text(
                            "Fechas con registros disponibles:",
                            style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary)
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            existingDays.forEach { day ->
                                FilterChip(
                                    selected = selectedSpecificDay == day,
                                    onClick = { selectedSpecificDay = day },
                                    label = { Text(day) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AbaMagenta,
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

        // Preview Card
        item {
            val installs = fTickets.count { it.type == SupportType.INSTALACION.name }
            val repairs = fTickets.count { it.type == SupportType.REPARACION.name }
            val areaCounts = NetworkArea.entries.map { area ->
                area to (
                    fCentrals.count { it.area == area.name } +
                        fOnus.count { it.area == area.name } +
                        fFats.count { it.area == area.name } +
                        fTickets.count { it.area == area.name }
                    )
            }
            val maxBar = (areaCounts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        periodTitle,
                        style = MaterialTheme.typography.titleMedium.copy(color = AbaNavy, fontWeight = FontWeight.Bold)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ReportKpi("Centrales", fCentrals.size.toString(), AbaCobalt)
                        ReportKpi("ONUs", fOnus.size.toString(), AbaMagenta)
                        ReportKpi("FATs", fFats.size.toString(), AbaNavy)
                        ReportKpi("Inst / Rep", "$installs/$repairs", AbaSuccess)
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(AbaIceBg)
                            .padding(12.dp)
                    ) {
                        val slot = size.width / areaCounts.size
                        val barW = slot * 0.48f
                        areaCounts.forEachIndexed { idx, (area, count) ->
                            val frac = count.toFloat() / maxBar.toFloat()
                            val h = (size.height * frac).coerceAtLeast(6f)
                            val x = idx * slot + (slot - barW) / 2f
                            drawRoundRect(
                                color = areaColor(area.name),
                                topLeft = Offset(x, size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        areaCounts.forEach { (area, value) ->
                            Text(
                                "${area.shortLabel}: $value",
                                style = MaterialTheme.typography.labelSmall.copy(color = areaColor(area.name), fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Text(
                        "Eventos en bitácora incluidos: ${fLogs.size}",
                        style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { buildAndOpenPdf(shareOnly = false) },
                            colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("btn_view_pdf")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ver PDF")
                        }
                        OutlinedButton(
                            onClick = { buildAndOpenPdf(shareOnly = true) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("btn_share_pdf")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compartir")
                        }
                    }
                }
            }
        }

        // Full Excel Export Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Exportación completa a Excel",
                        style = MaterialTheme.typography.titleSmall.copy(color = AbaNavy, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        "Descarga todas las actividades (${centrals.size} centrales, ${onus.size} ONUs, ${fats.size} FATs, ${tickets.size} soporte y ${logs.size} eventos) en un archivo CSV UTF-8 compatible con Excel.",
                        style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary)
                    )
                    Button(
                        onClick = ::downloadAllExcel,
                        colors = ButtonDefaults.buttonColors(containerColor = AbaSuccess),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("btn_download_excel")
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Descargar todas las actividades (Excel)")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportKpi(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(color = color, fontWeight = FontWeight.ExtraBold))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary))
    }
}
