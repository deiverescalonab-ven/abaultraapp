package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.ActivityLog
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOdn
import com.example.data.NetworkArea
import com.example.data.SupportTicket
import com.example.data.SupportType
import com.google.firebase.Timestamp
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object ExportHelper {
    private val timestampFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    private val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val fileStampFormat = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault())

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
        logs: List<ActivityLog>
    ): Result<File> = runCatching {
        val file = File(exportDir(context), "aba_ultra_actividades_${fileStampFormat.format(Date())}.csv")
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("FECHA,TIPO,AREA,CODIGO,NOMBRE_O_TITULO,REFERENCIA,ESTADO,DETALLE,POTENCIA_O_PRIORIDAD,TECNICO_O_DIRECCION,NOTAS")

        fun esc(v: Any?): String = "\"${(v?.toString() ?: "").replace("\"", "\"\"")}\""

        centrals.forEach { c ->
            sb.appendLine(listOf(dayKey(c.createdAt), "CENTRAL", c.areaEnum.shortLabel, c.code, c.name, "-", c.statusEnum.label, "${c.capacityPorts} pts", "${c.latitude},${c.longitude}", c.address, c.notes).joinToString(",") { esc(it) })
        }
        odns.forEach { o ->
            sb.appendLine(listOf(dayKey(o.createdAt), "ODN", o.areaEnum.shortLabel, o.code, o.name, o.centralCode, o.statusEnum.label, "${o.capacityFats} FATs", o.splitterRatio, "${o.latitude},${o.longitude}", o.notes).joinToString(",") { esc(it) })
        }
        fats.forEach { f ->
            sb.appendLine(listOf(dayKey(f.createdAt), "FAT", f.areaEnum.shortLabel, f.code, f.name, f.odnCode.ifBlank { f.nodeCode }, f.statusEnum.label, "${f.usedPorts}/${f.totalPorts} pts", "${f.opticalPowerDbm} dBm", "${f.latitude},${f.longitude}", f.notes).joinToString(",") { esc(it) })
        }
        tickets.forEach { t ->
            sb.appendLine(listOf(dayKey(t.createdAt), t.typeEnum.label.uppercase(), t.areaEnum.shortLabel, t.ticketCode, t.title, t.fatCode, t.statusEnum.label, "${t.clientName} (${t.contractNumber})", t.priorityEnum.label, t.technicianName, t.notes).joinToString(",") { esc(it) })
        }
        logs.forEach { l ->
            sb.appendLine(listOf(dayKey(l.createdAt), "BITACORA_${l.category}", l.area, "-", l.title, "-", if (l.read) "LEIDO" else "NUEVO", l.message, "-", "-", "").joinToString(",") { esc(it) })
        }

        FileOutputStream(file).use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
        file
    }

    fun generatePeriodPdfReport(
        context: Context,
        periodTitle: String,
        ownerName: String,
        centrals: List<FiberCentral>,
        odns: List<FiberOdn>,
        fats: List<FatTerminal>,
        tickets: List<SupportTicket>,
        logs: List<ActivityLog>
    ): Result<File> = runCatching {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        val brandBlue = Color.parseColor("#1452E2")
        val navy = Color.parseColor("#0A205C")
        val magenta = Color.parseColor("#E82B91")
        val muted = Color.parseColor("#566789")
        val surface = Color.parseColor("#F3F6FC")

        val bgPaint = Paint()
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DBEAFE")
            textSize = 10.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 9.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 9f
        }

        fun drawHeader(p: PdfDocument.Page) {
            bgPaint.color = brandBlue
            p.canvas.drawRect(0f, 0f, pageWidth.toFloat(), 92f, bgPaint)
            bgPaint.color = magenta
            p.canvas.drawRect(0f, 88f, pageWidth.toFloat(), 92f, bgPaint)
            p.canvas.drawText("aba ultra · $periodTitle", 32f, 44f, titlePaint)
            p.canvas.drawText("Generado: ${timestampFormat.format(Date())}   |   Responsable: $ownerName", 32f, 68f, subtitlePaint)
        }

        drawHeader(page)
        var y = 118f

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 48f) {
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                drawHeader(page)
                y = 118f
            }
        }

        val installs = tickets.filter { it.type == SupportType.INSTALACION.name }
        val repairs = tickets.filter { it.type == SupportType.REPARACION.name }

        bgPaint.color = surface
        canvas.drawRoundRect(32f, y, (pageWidth - 32).toFloat(), y + 58f, 10f, 10f, bgPaint)
        val kpis = listOf(
            "Centrales" to centrals.size.toString(),
            "ODNs / FATs" to "${odns.size} / ${fats.size}",
            "Instalaciones" to installs.size.toString(),
            "Reparaciones" to repairs.size.toString()
        )
        val colW = (pageWidth - 64f) / 4f
        kpis.forEachIndexed { idx, (label, value) ->
            val x = 44f + idx * colW
            canvas.drawText(label, x, y + 22f, mutedPaint)
            canvas.drawText(value, x, y + 42f, sectionPaint)
        }
        y += 80f

        canvas.drawText("Resumen por Área (1–4)", 32f, y, sectionPaint)
        y += 16f
        NetworkArea.entries.forEach { area ->
            ensureSpace(20f)
            val c = centrals.count { it.area == area.name }
            val o = odns.count { it.area == area.name }
            val f = fats.count { it.area == area.name }
            val t = tickets.count { it.area == area.name }
            canvas.drawText("${area.label}: $c centrales · $o ODNs · $f FATs · $t órdenes soporte", 36f, y, bodyPaint)
            y += 14f
        }
        y += 12f

        fun drawSection(header: String, lines: List<String>) {
            ensureSpace(36f)
            canvas.drawText("$header (${lines.size})", 32f, y, sectionPaint)
            y += 15f
            if (lines.isEmpty()) {
                canvas.drawText("Sin registros para este período.", 36f, y, mutedPaint)
                y += 14f
            } else {
                lines.forEach { line ->
                    ensureSpace(16f)
                    canvas.drawText(line.take(96), 36f, y, bodyPaint)
                    y += 13.5f
                }
            }
            y += 10f
        }

        drawSection("Centrales", centrals.map { "${it.code} | ${it.name} | ${it.areaEnum.shortLabel} | ${it.capacityPorts} pts | ${it.statusEnum.label}" })
        drawSection("ODNs", odns.map { "${it.code} | ${it.name} | Cen: ${it.centralCode} | ${it.splitterRatio} | ${it.statusEnum.label}" })
        drawSection("Terminales FAT", fats.map { "${it.code} | ${it.name} | ${it.freePorts} libres / ${it.totalPorts} pts | ${it.opticalPowerDbm} dBm | ${it.statusEnum.label}" })
        drawSection("Soporte · Instalaciones", installs.map { "${it.ticketCode} | ${it.clientName} | ${it.fatCode} | ${it.statusEnum.label} | ${it.technicianName}" })
        drawSection("Soporte · Reparaciones", repairs.map { "${it.ticketCode} | ${it.clientName} | ${it.title} | ${it.statusEnum.label}" })
        drawSection("Bitácora de Actividades", logs.map { "${dayKey(it.createdAt)} | ${it.title} — ${it.message}" })

        pdf.finishPage(page)
        val safeName = periodTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_")
        val file = File(exportDir(context), "aba_ultra_${safeName}_${fileStampFormat.format(Date())}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        file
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
