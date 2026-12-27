package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.ActivityLog
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOdn
import com.example.data.NetworkArea
import com.example.data.Reparacion
import com.example.data.SupportTicket
import com.example.data.SupportType
import com.example.data.TicketStatus
import com.google.firebase.Timestamp
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object ExportHelper {
    private val timestampFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    private val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val fileStampFormat = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault())

    // aba ultra exact palette
    private val C_COBALT = Color.parseColor("#1452E2")
    private val C_COBALT_BRIGHT = Color.parseColor("#2066FF")
    private val C_ROYAL_DEEP = Color.parseColor("#0C3499")
    private val C_NAVY = Color.parseColor("#0A205C")
    private val C_CYAN = Color.parseColor("#39D2FF")
    private val C_MAGENTA = Color.parseColor("#E82B91")
    private val C_MAGENTA_SOFT = Color.parseColor("#FCE7F3")
    private val C_ICE = Color.parseColor("#F3F6FC")
    private val C_SURFACE_TINT = Color.parseColor("#EBF2FF")
    private val C_OUTLINE = Color.parseColor("#D5E1F5")
    private val C_MUTED = Color.parseColor("#566789")
    private val C_SUCCESS = Color.parseColor("#10B981")
    private val C_SUCCESS_BG = Color.parseColor("#D1FAE5")
    private val C_WARNING = Color.parseColor("#F59E0B")
    private val C_WARNING_BG = Color.parseColor("#FEF3C7")
    private val C_DANGER = Color.parseColor("#EF4444")
    private val C_DANGER_BG = Color.parseColor("#FEE2E2")
    private val C_AREA_1 = Color.parseColor("#1452E2")
    private val C_AREA_2 = Color.parseColor("#06B6D4")
    private val C_AREA_3 = Color.parseColor("#E82B91")
    private val C_AREA_4 = Color.parseColor("#7C3AED")

    private fun areaHex(area: String): Int = when (area) {
        NetworkArea.AREA_1.name -> C_AREA_1
        NetworkArea.AREA_2.name -> C_AREA_2
        NetworkArea.AREA_3.name -> C_AREA_3
        NetworkArea.AREA_4.name -> C_AREA_4
        else -> C_COBALT
    }

    private fun statusColors(status: String): Pair<Int, Int> = when (status) {
        TicketStatus.COMPLETADA.name, "ACTIVA", "OPERATIVO" -> C_SUCCESS to C_SUCCESS_BG
        TicketStatus.EN_PROCESO.name, "PARCIAL", "EN_OBRA" -> C_COBALT to C_SURFACE_TINT
        TicketStatus.PENDIENTE.name, "MANTENIMIENTO" -> C_WARNING to C_WARNING_BG
        TicketStatus.CANCELADA.name, "SATURADA" -> C_DANGER to C_DANGER_BG
        else -> C_MUTED to C_ICE
    }

    fun dayKey(ts: Timestamp?): String {
        val date = ts?.toDate() ?: return dayFormat.format(Date())
        return dayFormat.format(date)
    }

    fun isWithinLastDays(ts: Timestamp?, days: Int): Boolean {
        val millis = ts?.toDate()?.time ?: return false
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return millis >= cal.timeInMillis
    }

    private fun exportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun generateFullCsvExcel(
        context: Context,
        centrals: List<FiberCentral>,
        odns: List<FiberOdn>,
        fats: List<FatTerminal>,
        tickets: List<SupportTicket>,
        repairs: List<Reparacion> = emptyList(),
        logs: List<ActivityLog>
    ): Result<File> = runCatching {
        val file = File(exportDir(context), "aba_ultra_actividades_${fileStampFormat.format(Date())}.csv")
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("FECHA,TIPO,AREA,CODIGO_O_ID,NOMBRE_O_CLIENTE,REFERENCIA,ESTADO,DETALLE,POTENCIA_DBM,DROP_M,TECNICO_O_DIRECCION,NOTAS")

        fun esc(v: Any?): String = "\"${(v?.toString() ?: "").replace("\"", "\"\"")}\""

        centrals.forEach { c ->
            sb.appendLine(listOf(dayKey(c.createdAt), "CENTRAL", c.areaEnum.shortLabel, c.code, c.name, "-", c.statusEnum.label, "${c.capacityPorts} pts", "-", "-", c.address, c.notes).joinToString(",") { esc(it) })
        }
        odns.forEach { o ->
            sb.appendLine(listOf(dayKey(o.createdAt), "ODN", o.areaEnum.shortLabel, o.code, o.name, o.centralCode, o.statusEnum.label, "${o.capacityFats} FATs · ${o.splitterRatio}", "-", "-", "${o.latitude},${o.longitude}", o.notes).joinToString(",") { esc(it) })
        }
        fats.forEach { f ->
            sb.appendLine(listOf(dayKey(f.createdAt), "FAT", f.areaEnum.shortLabel, f.code, f.name, f.odnCode.ifBlank { f.nodeCode }, f.statusEnum.label, "${f.usedPorts}/${f.totalPorts} pts", "${f.opticalPowerDbm}", "-", "${f.latitude},${f.longitude}", f.notes).joinToString(",") { esc(it) })
        }
        tickets.forEach { t ->
            sb.appendLine(
                listOf(
                    dayKey(t.createdAt),
                    t.typeEnum.label.uppercase(),
                    t.areaEnum.shortLabel,
                    t.ticketCode,
                    t.clientName,
                    "${t.fatCode}${if (t.portNumber > 0) " P#${t.portNumber}" else ""}",
                    t.statusEnum.label,
                    "${t.installationKindEnum.label} · CI ${t.clientIdNumber}",
                    "${t.fatPowerDbm} / ${t.rosetaPowerDbm}",
                    "${t.dropMeters}",
                    t.address.ifBlank { t.technicianName },
                    t.crew.ifBlank { t.notes }
                ).joinToString(",") { esc(it) }
            )
        }
        repairs.forEach { r ->
            sb.appendLine(
                listOf(
                    r.repairDate.ifBlank { dayKey(r.createdAt) },
                    "REPARACION",
                    r.areaEnum.shortLabel,
                    r.reportId,
                    r.clientName,
                    "${r.fatCode}${if (r.portNumber > 0) " P#${r.portNumber}" else ""}",
                    r.statusEnum.label,
                    "CI ${r.clientIdNumber} · Tel ${r.clientPhone}",
                    "${r.fatPowerDbm} / ${r.rosetaPowerDbm}",
                    "${r.dropMeters}",
                    r.address.ifBlank { r.technicianName },
                    r.repairComments
                ).joinToString(",") { esc(it) }
            )
        }
        logs.forEach { l ->
            sb.appendLine(listOf(dayKey(l.createdAt), "BITACORA_${l.category}", l.area, "-", l.title, "-", if (l.read) "LEIDO" else "NUEVO", l.message, "-", "-", "-", "").joinToString(",") { esc(it) })
        }

        FileOutputStream(file).use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
        file
    }

    fun generateInstallationsByFatCsvExcel(
        context: Context,
        tickets: List<SupportTicket>
    ): Result<File> = runCatching {
        val installations = tickets
            .filter { it.typeEnum == SupportType.INSTALACION }
            .sortedWith(
                compareBy<SupportTicket>(
                    { if (it.fatCode.isBlank()) 1 else 0 },
                    { it.fatCode.trim().uppercase(Locale.ROOT) },
                    { if (it.portNumber <= 0L) Long.MAX_VALUE else it.portNumber },
                    { it.clientName.trim().lowercase(Locale.ROOT) }
                )
            )

        val file = File(
            exportDir(context),
            "aba_ultra_instalaciones_por_fat_${fileStampFormat.format(Date())}.csv"
        )
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("FAT,PUERTO,AREA,CENTRAL,ODN,CLIENTE,CEDULA,TELEFONO,TIPO_INSTALACION,ESTADO,FECHA_VISITA,POTENCIA_FAT_DBM,POTENCIA_ROSETA_DBM,DROP_M,DIRECCION,COORDENADAS,TECNICO,CUADRILLA,NOTAS")

        fun esc(v: Any?): String = "\"${(v?.toString() ?: "").replace("\"", "\"\"")}\""

        installations.forEach { t ->
            val fatLabel = t.fatCode.trim().ifBlank { "SIN FAT" }.uppercase(Locale.ROOT)
            val portLabel = if (t.portNumber > 0L) t.portNumber.toString() else "SIN PUERTO"
            val coords = if (t.latitude != 0.0 || t.longitude != 0.0) {
                String.format(Locale.US, "%.6f, %.6f", t.latitude, t.longitude)
            } else {
                ""
            }
            val visitLabel = t.visitDate.ifBlank { dayKey(t.createdAt) }
            sb.appendLine(
                listOf(
                    fatLabel,
                    portLabel,
                    t.areaEnum.shortLabel,
                    t.centralCode,
                    t.odnCode,
                    t.clientName,
                    t.clientIdNumber,
                    t.clientPhone,
                    t.installationKindEnum.label,
                    t.statusEnum.label,
                    visitLabel,
                    t.fatPowerDbm,
                    t.rosetaPowerDbm,
                    t.dropMeters,
                    t.address,
                    coords,
                    t.technicianName,
                    t.crew,
                    t.notes
                ).joinToString(",") { esc(it) }
            )
        }

        FileOutputStream(file).use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
        file
    }

    fun downloadAllActivitiesXlsx(
        context: Context,
        centrals: List<FiberCentral>,
        odns: List<FiberOdn>,
        fats: List<FatTerminal>,
        tickets: List<SupportTicket>,
        repairs: List<Reparacion> = emptyList(),
        logs: List<ActivityLog>
    ): Result<SavedDownload> {
        val sortedInstalls = tickets
            .filter { it.typeEnum == SupportType.INSTALACION }
            .sortedWith(
                compareBy<SupportTicket>(
                    { if (it.fatCode.isBlank()) 1 else 0 },
                    { it.fatCode.trim().uppercase(Locale.ROOT) },
                    { if (it.portNumber <= 0L) Long.MAX_VALUE else it.portNumber },
                    { it.clientName.trim().lowercase(Locale.ROOT) }
                )
            )

        val summarySheet = XlsxSheet(
            name = "Resumen",
            headers = listOf("MÓDULO", "CANTIDAD", "FECHA GENERACIÓN"),
            rows = listOf(
                listOf(XlsxCell.of("Centrales"), XlsxCell.of(centrals.size), XlsxCell.of(timestampFormat.format(Date()))),
                listOf(XlsxCell.of("ODNs"), XlsxCell.of(odns.size), XlsxCell.of("")),
                listOf(XlsxCell.of("FATs"), XlsxCell.of(fats.size), XlsxCell.of("")),
                listOf(XlsxCell.of("Instalaciones"), XlsxCell.of(sortedInstalls.size), XlsxCell.of("")),
                listOf(XlsxCell.of("Reparaciones"), XlsxCell.of(repairs.size), XlsxCell.of("")),
                listOf(XlsxCell.of("Eventos bitácora"), XlsxCell.of(logs.size), XlsxCell.of(""))
            )
        )

        val centralsSheet = XlsxSheet(
            name = "Centrales",
            headers = listOf("FECHA", "ÁREA", "CÓDIGO", "NOMBRE", "CAPACIDAD PUERTOS", "ESTADO", "DIRECCIÓN", "LAT", "LNG", "NOTAS"),
            rows = centrals.map { c ->
                listOf(
                    XlsxCell.of(dayKey(c.createdAt)),
                    XlsxCell.of(c.areaEnum.shortLabel),
                    XlsxCell.of(c.code),
                    XlsxCell.of(c.name),
                    XlsxCell.of(c.capacityPorts),
                    XlsxCell.of(c.statusEnum.label),
                    XlsxCell.of(c.address),
                    XlsxCell.of(c.latitude),
                    XlsxCell.of(c.longitude),
                    XlsxCell.of(c.notes)
                )
            }
        )

        val odnsSheet = XlsxSheet(
            name = "ODNs",
            headers = listOf("FECHA", "ÁREA", "CENTRAL", "CÓDIGO", "NOMBRE", "SPLITTER", "CAPACIDAD FATs", "ESTADO", "LAT", "LNG", "NOTAS"),
            rows = odns.map { o ->
                listOf(
                    XlsxCell.of(dayKey(o.createdAt)),
                    XlsxCell.of(o.areaEnum.shortLabel),
                    XlsxCell.of(o.centralCode),
                    XlsxCell.of(o.code),
                    XlsxCell.of(o.name),
                    XlsxCell.of(o.splitterRatio),
                    XlsxCell.of(o.capacityFats),
                    XlsxCell.of(o.statusEnum.label),
                    XlsxCell.of(o.latitude),
                    XlsxCell.of(o.longitude),
                    XlsxCell.of(o.notes)
                )
            }
        )

        val fatsSheet = XlsxSheet(
            name = "FATs",
            headers = listOf("FECHA", "ÁREA", "ODN / NODO", "CÓDIGO", "NOMBRE", "PUERTOS USADOS", "TOTAL PUERTOS", "POTENCIA (dBm)", "ESTADO", "LAT", "LNG", "NOTAS"),
            rows = fats.map { f ->
                listOf(
                    XlsxCell.of(dayKey(f.createdAt)),
                    XlsxCell.of(f.areaEnum.shortLabel),
                    XlsxCell.of(f.odnCode.ifBlank { f.nodeCode }),
                    XlsxCell.of(f.code),
                    XlsxCell.of(f.name),
                    XlsxCell.of(f.usedPorts),
                    XlsxCell.of(f.totalPorts),
                    XlsxCell.of(f.opticalPowerDbm),
                    XlsxCell.of(f.statusEnum.label),
                    XlsxCell.of(f.latitude),
                    XlsxCell.of(f.longitude),
                    XlsxCell.of(f.notes)
                )
            }
        )

        val installationsSheet = buildInstallationsByFatSheet(sortedInstalls)

        val repairsSheet = XlsxSheet(
            name = "Reparaciones",
            headers = listOf("FECHA REP.", "ID REPORTE", "ÁREA", "FAT", "PUERTO", "CLIENTE", "CÉDULA", "TELÉFONO", "POT. FAT (dBm)", "POT. ROSETA (dBm)", "DROP (m)", "ESTADO", "TÉCNICO", "COMENTARIOS"),
            rows = repairs.map { r ->
                listOf(
                    XlsxCell.of(r.repairDate.ifBlank { dayKey(r.createdAt) }),
                    XlsxCell.of(r.reportId),
                    XlsxCell.of(r.areaEnum.shortLabel),
                    XlsxCell.of(r.fatCode.trim().ifBlank { "SIN FAT" }.uppercase(Locale.ROOT)),
                    if (r.portNumber > 0L) XlsxCell.of(r.portNumber) else XlsxCell.of("SIN PUERTO"),
                    XlsxCell.of(r.clientName),
                    XlsxCell.of(r.clientIdNumber),
                    XlsxCell.of(r.clientPhone),
                    XlsxCell.of(r.fatPowerDbm),
                    XlsxCell.of(r.rosetaPowerDbm),
                    XlsxCell.of(r.dropMeters),
                    XlsxCell.of(r.statusEnum.label),
                    XlsxCell.of(r.technicianName),
                    XlsxCell.of(r.repairComments)
                )
            }
        )

        val logsSheet = XlsxSheet(
            name = "Bitácora",
            headers = listOf("FECHA", "CATEGORÍA", "ÁREA", "TÍTULO", "MENSAJE", "ESTADO"),
            rows = logs.map { l ->
                listOf(
                    XlsxCell.of(dayKey(l.createdAt)),
                    XlsxCell.of(l.category),
                    XlsxCell.of(l.area),
                    XlsxCell.of(l.title),
                    XlsxCell.of(l.message),
                    XlsxCell.of(if (l.read) "LEÍDO" else "NUEVO")
                )
            }
        )

        val fileName = "aba_ultra_actividades_${fileStampFormat.format(Date())}.xlsx"
        return XlsxWriter.saveXlsxToDownloads(
            context = context,
            fileName = fileName,
            sheets = listOf(summarySheet, centralsSheet, odnsSheet, fatsSheet, installationsSheet, repairsSheet, logsSheet)
        )
    }

    fun downloadInstallationsByFatXlsx(
        context: Context,
        tickets: List<SupportTicket>
    ): Result<SavedDownload> {
        val sortedInstalls = tickets
            .filter { it.typeEnum == SupportType.INSTALACION }
            .sortedWith(
                compareBy<SupportTicket>(
                    { if (it.fatCode.isBlank()) 1 else 0 },
                    { it.fatCode.trim().uppercase(Locale.ROOT) },
                    { if (it.portNumber <= 0L) Long.MAX_VALUE else it.portNumber },
                    { it.clientName.trim().lowercase(Locale.ROOT) }
                )
            )

        val detailSheet = buildInstallationsByFatSheet(sortedInstalls)

        val groupedSummaryRows = sortedInstalls
            .groupBy { it.fatCode.trim().ifBlank { "SIN FAT" }.uppercase(Locale.ROOT) }
            .entries
            .sortedWith(compareBy({ if (it.key == "SIN FAT") 1 else 0 }, { it.key }))
            .map { (fatKey, items) ->
                val sample = items.first()
                val portsList = items
                    .mapNotNull { if (it.portNumber > 0L) it.portNumber else null }
                    .sorted()
                    .distinct()
                    .joinToString(", ") { "#$it" }
                    .ifBlank { "-" }
                val totalDrop = items.sumOf { it.dropMeters }
                listOf(
                    XlsxCell.of(fatKey),
                    XlsxCell.of(sample.areaEnum.shortLabel),
                    XlsxCell.of(sample.centralCode),
                    XlsxCell.of(sample.odnCode),
                    XlsxCell.of(items.size),
                    XlsxCell.of(portsList),
                    XlsxCell.of(totalDrop)
                )
            }

        val summarySheet = XlsxSheet(
            name = "Resumen por FAT",
            headers = listOf("FAT", "ÁREA", "CENTRAL", "ODN", "CANT. INSTALACIONES", "PUERTOS OCUPADOS", "DROP TOTAL (m)"),
            rows = groupedSummaryRows
        )

        val fileName = "aba_ultra_instalaciones_por_fat_${fileStampFormat.format(Date())}.xlsx"
        return XlsxWriter.saveXlsxToDownloads(
            context = context,
            fileName = fileName,
            sheets = listOf(detailSheet, summarySheet)
        )
    }

    private fun buildInstallationsByFatSheet(installations: List<SupportTicket>): XlsxSheet {
        return XlsxSheet(
            name = "Instalaciones por FAT",
            headers = listOf(
                "FAT",
                "PUERTO",
                "ÁREA",
                "CENTRAL",
                "ODN",
                "CLIENTE",
                "CÉDULA",
                "TELÉFONO",
                "TIPO INSTALACIÓN",
                "ESTADO",
                "FECHA VISITA",
                "POT. FAT (dBm)",
                "POT. ROSETA (dBm)",
                "DROP (m)",
                "DIRECCIÓN",
                "COORDENADAS",
                "TÉCNICO",
                "CUADRILLA",
                "NOTAS"
            ),
            rows = installations.map { t ->
                val fatLabel = t.fatCode.trim().ifBlank { "SIN FAT" }.uppercase(Locale.ROOT)
                val portCell = if (t.portNumber > 0L) XlsxCell.of(t.portNumber) else XlsxCell.of("SIN PUERTO")
                val coords = if (t.latitude != 0.0 || t.longitude != 0.0) {
                    String.format(Locale.US, "%.6f, %.6f", t.latitude, t.longitude)
                } else {
                    ""
                }
                listOf(
                    XlsxCell.of(fatLabel),
                    portCell,
                    XlsxCell.of(t.areaEnum.shortLabel),
                    XlsxCell.of(t.centralCode),
                    XlsxCell.of(t.odnCode),
                    XlsxCell.of(t.clientName),
                    XlsxCell.of(t.clientIdNumber),
                    XlsxCell.of(t.clientPhone),
                    XlsxCell.of(t.installationKindEnum.label),
                    XlsxCell.of(t.statusEnum.label),
                    XlsxCell.of(t.visitDate.ifBlank { dayKey(t.createdAt) }),
                    XlsxCell.of(t.fatPowerDbm),
                    XlsxCell.of(t.rosetaPowerDbm),
                    XlsxCell.of(t.dropMeters),
                    XlsxCell.of(t.address),
                    XlsxCell.of(coords),
                    XlsxCell.of(t.technicianName),
                    XlsxCell.of(t.crew),
                    XlsxCell.of(t.notes)
                )
            }
        )
    }

    fun generatePeriodPdfReport(
        context: Context,
        periodTitle: String,
        scopeSubtitle: String,
        selectedArea: NetworkArea?,
        ownerName: String,
        centrals: List<FiberCentral>,
        odns: List<FiberOdn>,
        fats: List<FatTerminal>,
        tickets: List<SupportTicket>,
        repairs: List<Reparacion> = emptyList(),
        logs: List<ActivityLog>
    ): Result<File> = runCatching {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 28f
        val contentWidth = pageWidth - margin * 2f

        val bannerBmp = decodeSampledBitmap(context, R.drawable.report_banner, 1200, 420)
        val mascotBmp = decodeSampledBitmap(context, R.drawable.aba_mascot, 360, 480)

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val normalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        fun drawCropCenter(c: Canvas, bmp: Bitmap, dst: RectF) {
            val srcRatio = bmp.width.toFloat() / bmp.height.toFloat()
            val dstRatio = dst.width() / dst.height()
            val srcRect = if (srcRatio > dstRatio) {
                val newW = (bmp.height * dstRatio).toInt()
                val xOff = (bmp.width - newW) / 2
                Rect(xOff, 0, xOff + newW, bmp.height)
            } else {
                val newH = (bmp.width / dstRatio).toInt()
                val yOff = (bmp.height - newH) / 2
                Rect(0, yOff, bmp.width, yOff + newH)
            }
            c.drawBitmap(bmp, srcRect, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        fun drawFitInside(c: Canvas, bmp: Bitmap, dst: RectF, alignBottom: Boolean = true) {
            val scale = minOf(dst.width() / bmp.width.toFloat(), dst.height() / bmp.height.toFloat())
            val w = bmp.width * scale
            val h = bmp.height * scale
            val left = dst.left + (dst.width() - w) / 2f
            val top = if (alignBottom) dst.bottom - h else dst.top + (dst.height() - h) / 2f
            c.drawBitmap(bmp, null, RectF(left, top, left + w, top + h), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        fun fitText(text: String, paint: Paint, maxW: Float): String {
            if (paint.measureText(text) <= maxW) return text
            var trimmed = text
            while (trimmed.isNotEmpty() && paint.measureText("$trimmed…") > maxW) {
                trimmed = trimmed.dropLast(1)
            }
            return if (trimmed.isEmpty()) "" else "$trimmed…"
        }

        fun drawFooter(c: Canvas, num: Int) {
            val footerY = pageHeight - 24f
            bgPaint.color = C_OUTLINE
            c.drawLine(margin, footerY - 12f, pageWidth - margin, footerY - 12f, strokePaint.apply { color = C_OUTLINE; strokeWidth = 0.8f })
            normalPaint.color = C_MUTED
            normalPaint.textSize = 7.5f
            c.drawText("aba ultra · $scopeSubtitle · $periodTitle", margin, footerY, normalPaint)
            val rightLabel = "Página $num"
            val tw = boldPaint.apply { textSize = 7.5f; color = C_COBALT }.measureText(rightLabel)
            c.drawText(rightLabel, pageWidth - margin - tw, footerY, boldPaint)
        }

        fun drawHeroBanner(c: Canvas) {
            val heroH = 148f
            val heroRect = RectF(0f, 0f, pageWidth.toFloat(), heroH)
            if (bannerBmp != null) {
                drawCropCenter(c, bannerBmp, heroRect)
            } else {
                bgPaint.shader = LinearGradient(0f, 0f, pageWidth.toFloat(), heroH, C_COBALT, C_NAVY, Shader.TileMode.CLAMP)
                c.drawRect(heroRect, bgPaint)
                bgPaint.shader = null
            }

            // Brand gradient overlay so text and mascot stand out crisply
            bgPaint.shader = LinearGradient(
                0f, 0f, pageWidth.toFloat(), heroH,
                intArrayOf(
                    Color.argb(228, 10, 32, 92),
                    Color.argb(190, 20, 82, 226),
                    Color.argb(150, 12, 52, 153)
                ),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawRect(heroRect, bgPaint)
            bgPaint.shader = null

            // Subtle decorative cyan/magenta bottom stripe
            bgPaint.shader = LinearGradient(0f, 0f, pageWidth.toFloat(), 0f, C_MAGENTA, C_CYAN, Shader.TileMode.CLAMP)
            c.drawRect(0f, heroH - 5f, pageWidth.toFloat(), heroH, bgPaint)
            bgPaint.shader = null

            // Mascot rising on right edge of hero
            if (mascotBmp != null) {
                drawFitInside(c, mascotBmp, RectF(pageWidth - 142f, 12f, pageWidth - 14f, heroH - 5f), alignBottom = true)
            }

            // Brand pill badge
            bgPaint.color = C_MAGENTA
            c.drawRoundRect(margin, 20f, margin + 88f, 38f, 9f, 9f, bgPaint)
            boldPaint.color = Color.WHITE
            boldPaint.textSize = 9.2f
            c.drawText("aba ultra · PDF", margin + 10f, 32.5f, boldPaint)

            // Main Title
            boldPaint.color = Color.WHITE
            boldPaint.textSize = 23f
            c.drawText("Reporte Operativo", margin, 68f, boldPaint)

            // Explicit Dynamic Subtitle ("Reporte General" or "Área X · ...")
            val subBgW = boldPaint.apply { textSize = 11.5f }.measureText(scopeSubtitle) + 22f
            bgPaint.color = Color.argb(235, 255, 255, 255)
            c.drawRoundRect(margin, 78f, margin + subBgW, 99f, 10f, 10f, bgPaint)
            boldPaint.color = if (selectedArea != null) areaHex(selectedArea.name) else C_COBALT
            c.drawText(scopeSubtitle, margin + 11f, 92.5f, boldPaint)

            // Period & meta line
            normalPaint.color = Color.parseColor("#E0ECFF")
            normalPaint.textSize = 9.2f
            c.drawText("$periodTitle   •   ${timestampFormat.format(Date())}", margin, 118f, normalPaint)
            normalPaint.color = Color.parseColor("#BFDBFE")
            normalPaint.textSize = 8.4f
            c.drawText("Responsable: $ownerName", margin, 132f, normalPaint)
        }

        fun drawContinuationHeader(c: Canvas) {
            val h = 62f
            bgPaint.shader = LinearGradient(0f, 0f, pageWidth.toFloat(), 0f, C_NAVY, C_COBALT, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, pageWidth.toFloat(), h, bgPaint)
            bgPaint.shader = null
            bgPaint.color = C_MAGENTA
            c.drawRect(0f, h - 3.5f, pageWidth.toFloat(), h, bgPaint)

            boldPaint.color = Color.WHITE
            boldPaint.textSize = 13f
            c.drawText("aba ultra · Reporte Operativo", margin, 26f, boldPaint)
            normalPaint.color = Color.parseColor("#DBEAFE")
            normalPaint.textSize = 9f
            c.drawText("$scopeSubtitle  |  $periodTitle", margin, 44f, normalPaint)
        }

        drawHeroBanner(canvas)
        var y = 166f

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 44f) {
                drawFooter(canvas, pageNumber)
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                drawContinuationHeader(canvas)
                y = 80f
            }
        }

        val installs = tickets.filter { it.type == SupportType.INSTALACION.name }
        val totalPorts = fats.sumOf { it.totalPorts }.coerceAtLeast(0L)
        val usedPorts = fats.sumOf { it.usedPorts }.coerceAtLeast(0L)
        val freePorts = (totalPorts - usedPorts).coerceAtLeast(0L)
        val occPct = if (totalPorts > 0L) (usedPorts * 100f / totalPorts).toInt() else 0
        val totalDropMeters = installs.sumOf { it.dropMeters } + repairs.sumOf { it.dropMeters }
        val allPowerReadings = (installs.map { it.rosetaPowerDbm } + repairs.map { it.rosetaPowerDbm }).filter { it < 0.0 }
        val avgPower = if (allPowerReadings.isNotEmpty()) allPowerReadings.average() else 0.0

        // --- KPI Cards Row (4 cards with colored top accent) ---
        val cardGap = 9f
        val kpiW = (contentWidth - cardGap * 3f) / 4f
        val kpiH = 60f
        data class KpiSpec(val title: String, val value: String, val sub: String, val accent: Int)
        val kpis = listOf(
            KpiSpec("Centrales", centrals.size.toString(), "${odns.size} ODNs activas", C_COBALT),
            KpiSpec("FATs · Puertos", fats.size.toString(), "$freePorts libres / $totalPorts tot", C_ROYAL_DEEP),
            KpiSpec("Instalaciones", installs.size.toString(), "${installs.count { it.status == TicketStatus.COMPLETADA.name }} completadas", C_SUCCESS),
            KpiSpec("Reparaciones", repairs.size.toString(), "${repairs.count { it.status == TicketStatus.PENDIENTE.name }} pendientes", C_MAGENTA)
        )
        kpis.forEachIndexed { idx, spec ->
            val x = margin + idx * (kpiW + cardGap)
            // Soft shadow
            bgPaint.color = Color.argb(18, 10, 32, 92)
            canvas.drawRoundRect(x + 1f, y + 2f, x + kpiW + 1f, y + kpiH + 2f, 10f, 10f, bgPaint)
            // Card bg
            bgPaint.color = Color.WHITE
            canvas.drawRoundRect(x, y, x + kpiW, y + kpiH, 10f, 10f, bgPaint)
            strokePaint.color = C_OUTLINE
            strokePaint.strokeWidth = 0.8f
            canvas.drawRoundRect(x, y, x + kpiW, y + kpiH, 10f, 10f, strokePaint)
            // Top accent pill bar
            bgPaint.color = spec.accent
            canvas.drawRoundRect(x + 10f, y, x + kpiW - 10f, y + 4f, 3f, 3f, bgPaint)

            normalPaint.color = C_MUTED
            normalPaint.textSize = 7.6f
            canvas.drawText(spec.title, x + 10f, y + 18f, normalPaint)

            boldPaint.color = spec.accent
            boldPaint.textSize = 18.5f
            canvas.drawText(spec.value, x + 10f, y + 39f, boldPaint)

            normalPaint.color = C_NAVY
            normalPaint.textSize = 7.2f
            canvas.drawText(fitText(spec.sub, normalPaint, kpiW - 20f), x + 10f, y + 52f, normalPaint)
        }
        y += kpiH + 14f

        // --- Visual Charts Row (Left: Bars, Right: FAT Occupancy Donut) ---
        val chartH = 132f
        val leftW = contentWidth * 0.60f
        val rightW = contentWidth - leftW - 10f
        val rightX = margin + leftW + 10f

        // Left Chart Card
        bgPaint.color = C_ICE
        canvas.drawRoundRect(margin, y, margin + leftW, y + chartH, 12f, 12f, bgPaint)
        strokePaint.color = C_OUTLINE
        strokePaint.strokeWidth = 0.8f
        canvas.drawRoundRect(margin, y, margin + leftW, y + chartH, 12f, 12f, strokePaint)

        boldPaint.color = C_NAVY
        boldPaint.textSize = 9.5f
        val barChartTitle = if (selectedArea == null) "Actividad por Área (1–4)" else "Composición · ${selectedArea.shortLabel}"
        canvas.drawText(barChartTitle, margin + 12f, y + 18f, boldPaint)

        val bars: List<Triple<String, Int, Int>> = if (selectedArea == null) {
            NetworkArea.entries.map { area ->
                val count = centrals.count { it.area == area.name } +
                    odns.count { it.area == area.name } +
                    fats.count { it.area == area.name } +
                    installs.count { it.area == area.name } +
                    repairs.count { it.area == area.name }
                Triple(area.shortLabel, count, areaHex(area.name))
            }
        } else {
            listOf(
                Triple("Cent.", centrals.size, C_COBALT),
                Triple("ODNs", odns.size, C_CYAN),
                Triple("FATs", fats.size, C_ROYAL_DEEP),
                Triple("Inst.", installs.size, C_SUCCESS),
                Triple("Rep.", repairs.size, C_MAGENTA)
            )
        }
        val maxVal = (bars.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
        val plotLeft = margin + 18f
        val plotRight = margin + leftW - 18f
        val plotTop = y + 36f
        val plotBottom = y + chartH - 28f
        val plotH = plotBottom - plotTop
        // Subtle baseline
        strokePaint.color = C_OUTLINE
        strokePaint.strokeWidth = 0.8f
        canvas.drawLine(plotLeft, plotBottom, plotRight, plotBottom, strokePaint)
        val slot = (plotRight - plotLeft) / bars.size
        val barW = (slot * 0.52f).coerceAtMost(36f)
        bars.forEachIndexed { idx, (lbl, count, color) ->
            val cx = plotLeft + idx * slot + slot / 2f
            val h = if (count == 0) 4f else (plotH * count.toFloat() / maxVal.toFloat()).coerceAtLeast(8f)
            bgPaint.color = color
            canvas.drawRoundRect(cx - barW / 2f, plotBottom - h, cx + barW / 2f, plotBottom, 6f, 6f, bgPaint)
            boldPaint.color = C_NAVY
            boldPaint.textSize = 8.2f
            val vText = count.toString()
            canvas.drawText(vText, cx - boldPaint.measureText(vText) / 2f, plotBottom - h - 4f, boldPaint)
            normalPaint.color = C_MUTED
            normalPaint.textSize = 7.6f
            canvas.drawText(lbl, cx - normalPaint.measureText(lbl) / 2f, plotBottom + 12f, normalPaint)
        }

        // Right Chart Card: FAT Occupancy Donut
        bgPaint.color = C_ICE
        canvas.drawRoundRect(rightX, y, rightX + rightW, y + chartH, 12f, 12f, bgPaint)
        strokePaint.color = C_OUTLINE
        canvas.drawRoundRect(rightX, y, rightX + rightW, y + chartH, 12f, 12f, strokePaint)

        boldPaint.color = C_NAVY
        boldPaint.textSize = 9.5f
        canvas.drawText("Ocupación Puertos FAT", rightX + 12f, y + 18f, boldPaint)

        val ringSize = 68f
        val ringCx = rightX + rightW / 2f
        val ringCy = y + 65f
        val arcRect = RectF(ringCx - ringSize / 2f, ringCy - ringSize / 2f, ringCx + ringSize / 2f, ringCy + ringSize / 2f)
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeWidth = 10f
        strokePaint.color = C_SUCCESS.let { Color.argb(65, Color.red(it), Color.green(it), Color.blue(it)) }
        canvas.drawArc(arcRect, 0f, 360f, false, strokePaint)
        if (usedPorts > 0L && totalPorts > 0L) {
            strokePaint.color = C_COBALT
            val sweep = (usedPorts.toFloat() / totalPorts.toFloat() * 360f).coerceIn(6f, 360f)
            canvas.drawArc(arcRect, -90f, sweep, false, strokePaint)
        }
        strokePaint.strokeCap = Paint.Cap.BUTT

        boldPaint.color = C_NAVY
        boldPaint.textSize = 13f
        val pctTxt = "$occPct%"
        canvas.drawText(pctTxt, ringCx - boldPaint.measureText(pctTxt) / 2f, ringCy + 4.5f, boldPaint)

        // Legend under donut
        val legY = y + chartH - 18f
        bgPaint.color = C_COBALT
        canvas.drawCircle(rightX + 20f, legY - 3f, 3.5f, bgPaint)
        normalPaint.color = C_NAVY
        normalPaint.textSize = 7.4f
        canvas.drawText("Ocup.: $usedPorts", rightX + 27f, legY, normalPaint)

        val freeX = rightX + rightW / 2f + 4f
        bgPaint.color = C_SUCCESS
        canvas.drawCircle(freeX, legY - 3f, 3.5f, bgPaint)
        canvas.drawText("Libres: $freePorts", freeX + 7f, legY, normalPaint)

        y += chartH + 12f

        // --- Support Status Stacked Progress Bar ---
        val statusItems = listOf(
            Triple("Completadas", installs.count { it.status == TicketStatus.COMPLETADA.name } + repairs.count { it.status == TicketStatus.COMPLETADA.name }, C_SUCCESS),
            Triple("En proceso", installs.count { it.status == TicketStatus.EN_PROCESO.name } + repairs.count { it.status == TicketStatus.EN_PROCESO.name }, C_COBALT),
            Triple("Pendientes", installs.count { it.status == TicketStatus.PENDIENTE.name } + repairs.count { it.status == TicketStatus.PENDIENTE.name }, C_WARNING),
            Triple("Canceladas", installs.count { it.status == TicketStatus.CANCELADA.name } + repairs.count { it.status == TicketStatus.CANCELADA.name }, C_DANGER)
        )
        val totalOrders = statusItems.sumOf { it.second }
        val stripH = 42f
        bgPaint.color = Color.WHITE
        canvas.drawRoundRect(margin, y, margin + contentWidth, y + stripH, 10f, 10f, bgPaint)
        strokePaint.color = C_OUTLINE
        strokePaint.strokeWidth = 0.8f
        canvas.drawRoundRect(margin, y, margin + contentWidth, y + stripH, 10f, 10f, strokePaint)

        boldPaint.color = C_NAVY
        boldPaint.textSize = 8.4f
        canvas.drawText("Estado de órdenes (Instalaciones + Reparaciones): $totalOrders", margin + 12f, y + 14f, boldPaint)
        val barX = margin + 12f
        val barTotalW = contentWidth - 24f
        val barY = y + 20f
        bgPaint.color = C_ICE
        canvas.drawRoundRect(barX, barY, barX + barTotalW, barY + 8f, 4f, 4f, bgPaint)
        if (totalOrders > 0) {
            var curX = barX
            val clipPath = Path().apply {
                addRoundRect(barX, barY, barX + barTotalW, barY + 8f, 4f, 4f, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            statusItems.forEach { (_, count, color) ->
                if (count > 0) {
                    val segW = barTotalW * count.toFloat() / totalOrders.toFloat()
                    bgPaint.color = color
                    canvas.drawRect(curX, barY, curX + segW, barY + 8f, bgPaint)
                    curX += segW
                }
            }
            canvas.restore()
        }
        var lx = barX
        statusItems.forEach { (label, count, color) ->
            bgPaint.color = color
            canvas.drawCircle(lx + 3f, y + 34.5f, 2.8f, bgPaint)
            normalPaint.color = C_MUTED
            normalPaint.textSize = 7.2f
            val txt = "$label: $count"
            canvas.drawText(txt, lx + 9f, y + 37f, normalPaint)
            lx += normalPaint.measureText(txt) + 24f
        }
        y += stripH + 12f

        // --- Executive Mascot Callout Card ---
        val calloutH = 58f
        bgPaint.color = C_SURFACE_TINT
        canvas.drawRoundRect(margin, y, margin + contentWidth, y + calloutH, 12f, 12f, bgPaint)
        bgPaint.color = C_COBALT
        canvas.drawRoundRect(margin, y + 6f, margin + 4f, y + calloutH - 6f, 2f, 2f, bgPaint)
        if (mascotBmp != null) {
            drawFitInside(c = canvas, bmp = mascotBmp, dst = RectF(margin + 10f, y + 4f, margin + 52f, y + calloutH - 2f), alignBottom = true)
        }
        val msgX = if (mascotBmp != null) margin + 60f else margin + 16f
        boldPaint.color = C_COBALT
        boldPaint.textSize = 8.8f
        canvas.drawText("Resumen ejecutivo aba ultra · $scopeSubtitle", msgX, y + 18f, boldPaint)
        normalPaint.color = C_NAVY
        normalPaint.textSize = 8f
        val powerStr = if (avgPower < 0.0) String.format(Locale.US, "%.1f dBm prom.", avgPower) else "sin lecturas dBm"
        val summary1 = String.format(
            Locale.US,
            "Cable drop acumulado: %.0f m   •   Potencia en roseta: %s   •   Capacidad libre: %d puertos.",
            totalDropMeters,
            powerStr,
            freePorts
        )
        canvas.drawText(fitText(summary1, normalPaint, contentWidth - (msgX - margin) - 12f), msgX, y + 33f, normalPaint)
        val summary2 = "Eventos registrados en bitácora para este filtro: ${logs.size}. Todos los datos provienen de Firebase en tiempo real."
        normalPaint.color = C_MUTED
        canvas.drawText(fitText(summary2, normalPaint, contentWidth - (msgX - margin) - 12f), msgX, y + 46f, normalPaint)
        y += calloutH + 16f

        // --- Styled Zebra Table Renderer ---
        data class Col(val label: String, val weight: Float)

        fun drawTableSection(
            title: String,
            accent: Int,
            cols: List<Col>,
            rows: List<List<String>>,
            statusColIdx: Int = -1
        ) {
            ensureSpace(56f)
            // Section header bar with count pill
            bgPaint.color = accent
            canvas.drawRoundRect(margin, y, margin + contentWidth, y + 22f, 7f, 7f, bgPaint)
            boldPaint.color = Color.WHITE
            boldPaint.textSize = 9.5f
            canvas.drawText(title, margin + 10f, y + 14.5f, boldPaint)
            val countStr = "${rows.size} reg."
            val pillW = boldPaint.apply { textSize = 7.8f }.measureText(countStr) + 14f
            bgPaint.color = Color.argb(65, 255, 255, 255)
            canvas.drawRoundRect(margin + contentWidth - pillW - 6f, y + 4f, margin + contentWidth - 6f, y + 18f, 7f, 7f, bgPaint)
            boldPaint.color = Color.WHITE
            canvas.drawText(countStr, margin + contentWidth - pillW + 1f, y + 13.8f, boldPaint)
            y += 26f

            if (rows.isEmpty()) {
                bgPaint.color = C_ICE
                canvas.drawRoundRect(margin, y, margin + contentWidth, y + 20f, 6f, 6f, bgPaint)
                normalPaint.color = C_MUTED
                normalPaint.textSize = 8f
                canvas.drawText("Sin registros para este alcance y período.", margin + 10f, y + 13f, normalPaint)
                y += 28f
                return
            }

            val totalWeight = cols.sumOf { it.weight.toDouble() }.toFloat()
            val colWidths = cols.map { contentWidth * (it.weight / totalWeight) }

            // Column headers
            bgPaint.color = C_SURFACE_TINT
            canvas.drawRect(margin, y, margin + contentWidth, y + 16f, bgPaint)
            boldPaint.color = C_NAVY
            boldPaint.textSize = 7.3f
            var hx = margin
            cols.forEachIndexed { i, col ->
                canvas.drawText(col.label, hx + 6f, y + 11f, boldPaint)
                hx += colWidths[i]
            }
            y += 16f

            val rowH = 18f
            rows.forEachIndexed { rIdx, row ->
                if (y + rowH > pageHeight - 44f) {
                    drawFooter(canvas, pageNumber)
                    pdf.finishPage(page)
                    pageNumber++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    drawContinuationHeader(canvas)
                    y = 80f
                    // Re-draw column header strip
                    bgPaint.color = C_SURFACE_TINT
                    canvas.drawRect(margin, y, margin + contentWidth, y + 16f, bgPaint)
                    boldPaint.color = C_NAVY
                    boldPaint.textSize = 7.3f
                    var rx = margin
                    cols.forEachIndexed { i, col ->
                        canvas.drawText("$title · ${col.label}", rx + 6f, y + 11f, boldPaint)
                        rx += colWidths[i]
                    }
                    y += 16f
                }

                bgPaint.color = if (rIdx % 2 == 0) Color.WHITE else C_ICE
                canvas.drawRect(margin, y, margin + contentWidth, y + rowH, bgPaint)
                var cx = margin
                row.forEachIndexed { cIdx, cell ->
                    val cw = colWidths[cIdx]
                    if (cIdx == statusColIdx) {
                        val (fg, bg) = statusColors(cell)
                        val label = cell.replace("_", " ").take(12)
                        val bw = (boldPaint.apply { textSize = 6.6f }.measureText(label) + 10f).coerceAtMost(cw - 8f)
                        bgPaint.color = bg
                        canvas.drawRoundRect(cx + 4f, y + 3.5f, cx + 4f + bw, y + rowH - 3.5f, 5f, 5f, bgPaint)
                        boldPaint.color = fg
                        canvas.drawText(fitText(label, boldPaint, bw - 6f), cx + 9f, y + 11.4f, boldPaint)
                    } else {
                        normalPaint.color = if (cIdx == 0) C_COBALT else C_NAVY
                        normalPaint.textSize = 7.4f
                        val paintToUse = if (cIdx == 0) boldPaint.apply { color = C_NAVY; textSize = 7.3f } else normalPaint
                        canvas.drawText(fitText(cell, paintToUse, cw - 10f), cx + 6f, y + 11.8f, paintToUse)
                    }
                    cx += cw
                }
                strokePaint.color = Color.parseColor("#E5ECF8")
                strokePaint.strokeWidth = 0.5f
                canvas.drawLine(margin, y + rowH, margin + contentWidth, y + rowH, strokePaint)
                y += rowH
            }
            y += 14f
        }

        drawTableSection(
            title = "Centrales de Fibra",
            accent = C_COBALT,
            cols = listOf(Col("CÓDIGO", 1.0f), Col("NOMBRE", 2.0f), Col("ÁREA", 0.9f), Col("CAP.", 0.8f), Col("ESTADO", 1.1f)),
            rows = centrals.map { listOf(it.code, it.name, it.areaEnum.shortLabel, "${it.capacityPorts} pts", it.status) },
            statusColIdx = 4
        )

        drawTableSection(
            title = "Redes ODN",
            accent = C_ROYAL_DEEP,
            cols = listOf(Col("CÓDIGO", 1.0f), Col("NOMBRE", 1.9f), Col("CENTRAL", 1.0f), Col("SPLITTER", 0.8f), Col("ESTADO", 1.1f)),
            rows = odns.map { listOf(it.code, it.name, it.centralCode, it.splitterRatio, it.status) },
            statusColIdx = 4
        )

        drawTableSection(
            title = "Terminales FAT y Puertos",
            accent = C_AREA_2,
            cols = listOf(Col("CÓDIGO", 1.0f), Col("ODN", 1.0f), Col("ÁREA", 0.8f), Col("LIBRES/TOT", 1.0f), Col("POTENCIA", 0.9f), Col("ESTADO", 1.1f)),
            rows = fats.map { listOf(it.code, it.odnCode.ifBlank { "-" }, it.areaEnum.shortLabel, "${it.freePorts}/${it.totalPorts}", String.format(Locale.US, "%.1f dBm", it.opticalPowerDbm), it.status) },
            statusColIdx = 5
        )

        drawTableSection(
            title = "Soporte · Instalaciones",
            accent = C_SUCCESS,
            cols = listOf(Col("CLIENTE", 1.8f), Col("TIPO", 1.0f), Col("FAT / PTO", 1.1f), Col("POT. FAT/ROS", 1.1f), Col("DROP", 0.7f), Col("ESTADO", 1.1f)),
            rows = installs.map {
                listOf(
                    it.clientName,
                    it.installationKindEnum.label.replace("Instalación ", ""),
                    "${it.fatCode.ifBlank { "-" }}${if (it.portNumber > 0) " P#${it.portNumber}" else ""}",
                    if (it.fatPowerDbm != 0.0 || it.rosetaPowerDbm != 0.0) String.format(Locale.US, "%.1f/%.1f", it.fatPowerDbm, it.rosetaPowerDbm) else "-",
                    if (it.dropMeters > 0) String.format(Locale.US, "%.0fm", it.dropMeters) else "-",
                    it.status
                )
            },
            statusColIdx = 5
        )

        drawTableSection(
            title = "Soporte · Reparaciones (tabla reparaciones)",
            accent = C_MAGENTA,
            cols = listOf(Col("ID REPORTE", 1.0f), Col("CLIENTE", 1.6f), Col("FAT / PTO", 1.0f), Col("FECHA", 0.9f), Col("COMENTARIOS", 1.7f), Col("ESTADO", 1.0f)),
            rows = repairs.map {
                listOf(
                    it.reportId,
                    it.clientName,
                    "${it.fatCode.ifBlank { "-" }}${if (it.portNumber > 0) " P#${it.portNumber}" else ""}",
                    it.repairDate,
                    it.repairComments.ifBlank { "-" },
                    it.status
                )
            },
            statusColIdx = 5
        )

        drawTableSection(
            title = "Bitácora de Actividades",
            accent = C_NAVY,
            cols = listOf(Col("FECHA", 1.0f), Col("EVENTO", 1.7f), Col("DETALLE", 2.9f)),
            rows = logs.take(40).map { listOf(dayKey(it.createdAt), it.title, it.message) }
        )

        drawFooter(canvas, pageNumber)
        pdf.finishPage(page)

        val safeScope = scopeSubtitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val safePeriod = periodTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val file = File(exportDir(context), "aba_ultra_${safeScope}_${safePeriod}_${fileStampFormat.format(Date())}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        file
    }

    private fun decodeSampledBitmap(context: Context, resId: Int, reqW: Int, reqH: Int): Bitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, opts)
            var inSample = 1
            if (opts.outHeight > reqH || opts.outWidth > reqW) {
                val halfH = opts.outHeight / 2
                val halfW = opts.outWidth / 2
                while (halfH / inSample >= reqH && halfW / inSample >= reqW) {
                    inSample *= 2
                }
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
            BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
        }.getOrNull()
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun viewPdfFile(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { shareFile(context, file, "application/pdf", "Abrir / Compartir PDF") }
    }
}
