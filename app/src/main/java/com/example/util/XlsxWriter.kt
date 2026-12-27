package com.example.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max
import kotlin.math.min

sealed class XlsxCell {
    data class Text(val value: String) : XlsxCell()
    data class Number(val value: Double) : XlsxCell()
    data class Integer(val value: Long) : XlsxCell()

    companion object {
        fun of(value: String): XlsxCell = Text(value)
        fun of(value: Long): XlsxCell = Integer(value)
        fun of(value: Int): XlsxCell = Integer(value.toLong())
        fun of(value: Double): XlsxCell = if (value.isFinite()) Number(value) else Text("")
    }
}

data class XlsxSheet(
    val name: String,
    val headers: List<String>,
    val rows: List<List<XlsxCell>>
)

data class SavedDownload(
    val fileName: String,
    val uri: Uri,
    val locationLabel: String
)

object XlsxWriter {
    const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    fun writeWorkbookBytes(sheets: List<XlsxSheet>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            putEntry(zos, "[Content_Types].xml", buildContentTypes(sheets.size))
            putEntry(zos, "_rels/.rels", buildRootRels())
            putEntry(zos, "xl/workbook.xml", buildWorkbookXml(sheets))
            putEntry(zos, "xl/_rels/workbook.xml.rels", buildWorkbookRels(sheets.size))
            putEntry(zos, "xl/styles.xml", buildStylesXml())
            sheets.forEachIndexed { index, sheet ->
                putEntry(zos, "xl/worksheets/sheet${index + 1}.xml", buildSheetXml(sheet))
            }
        }
        return baos.toByteArray()
    }

    fun saveXlsxToDownloads(
        context: Context,
        fileName: String,
        sheets: List<XlsxSheet>
    ): Result<SavedDownload> = runCatching {
        val safeName = if (fileName.endsWith(".xlsx", ignoreCase = true)) fileName else "$fileName.xlsx"
        val bytes = writeWorkbookBytes(sheets)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, MIME_XLSX)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val uri = resolver.insert(collection, values)
                ?: throw IllegalStateException("No se pudo crear el archivo en Descargas.")
            try {
                resolver.openOutputStream(uri)?.use { out: OutputStream ->
                    out.write(bytes)
                    out.flush()
                } ?: throw IllegalStateException("No se pudo abrir el archivo para escritura.")

                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            SavedDownload(
                fileName = safeName,
                uri = uri,
                locationLabel = "Descargas/$safeName"
            )
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.cacheDir, "downloads").apply { mkdirs() }
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, safeName)
            FileOutputStream(file).use {
                it.write(bytes)
                it.flush()
            }
            SavedDownload(
                fileName = safeName,
                uri = Uri.fromFile(file),
                locationLabel = file.absolutePath
            )
        }
    }

    private fun putEntry(zos: ZipOutputStream, name: String, content: String) {
        val entry = ZipEntry(name)
        zos.putNextEntry(entry)
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun buildContentTypes(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("</Types>")
    }

    private fun buildRootRels(): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""")
        append("</Relationships>")
    }

    private fun buildWorkbookXml(sheets: List<XlsxSheet>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("<sheets>")
        val usedNames = mutableSetOf<String>()
        sheets.forEachIndexed { index, sheet ->
            val clean = sanitizeSheetName(sheet.name, usedNames, index + 1)
            append("""<sheet name="${escapeXml(clean)}" sheetId="${index + 1}" r:id="rId${index + 1}"/>""")
        }
        append("</sheets></workbook>")
    }

    private fun buildWorkbookRels(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    /**
     * Cell style indexes (cellXfs):
     * 0 = default
     * 1 = header (Cobalt #1452E2 fill, bold white text, centered/left, thin borders)
     * 2 = data odd row text (white fill, dark navy text, thin light border)
     * 3 = data even row text (ice #F3F6FC fill, dark navy text, thin light border)
     * 4 = data odd row integer
     * 5 = data even row integer
     * 6 = data odd row decimal (0.00)
     * 7 = data even row decimal (0.00)
     */
    private fun buildStylesXml(): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<numFmts count="1"><numFmt numFmtId="164" formatCode="0.00"/></numFmts>""")
        append("""<fonts count="3">""")
        append("""<font><sz val="10"/><color rgb="FF0A205C"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>""")
        append("""<font><sz val="10"/><color rgb="FF0A205C"/><name val="Calibri"/></font>""")
        append("""</fonts>""")
        append("""<fills count="4">""")
        append("""<fill><patternFill patternType="none"/></fill>""")
        append("""<fill><patternFill patternType="gray125"/></fill>""")
        append("""<fill><patternFill patternType="solid"><fgColor rgb="FF1452E2"/><bgColor indexed="64"/></patternFill></fill>""")
        append("""<fill><patternFill patternType="solid"><fgColor rgb="FFF3F6FC"/><bgColor indexed="64"/></patternFill></fill>""")
        append("""</fills>""")
        append("""<borders count="2">""")
        append("""<border><left/><right/><top/><bottom/><diagonal/></border>""")
        append("""<border>""")
        append("""<left style="thin"><color rgb="FFD5E1F5"/></left>""")
        append("""<right style="thin"><color rgb="FFD5E1F5"/></right>""")
        append("""<top style="thin"><color rgb="FFD5E1F5"/></top>""")
        append("""<bottom style="thin"><color rgb="FFD5E1F5"/></bottom>""")
        append("""<diagonal/>""")
        append("""</border>""")
        append("""</borders>""")
        append("""<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""")
        append("""<cellXfs count="8">""")
        append("""<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>""")
        append("""<xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" wrapText="1"/></xf>""")
        append("""<xf numFmtId="0" fontId="2" fillId="0" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>""")
        append("""<xf numFmtId="0" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>""")
        append("""<xf numFmtId="1" fontId="2" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>""")
        append("""<xf numFmtId="1" fontId="2" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>""")
        append("""<xf numFmtId="164" fontId="2" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>""")
        append("""<xf numFmtId="164" fontId="2" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>""")
        append("""</cellXfs>""")
        append("""<cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>""")
        append("""</styleSheet>""")
    }

    private fun buildSheetXml(sheet: XlsxSheet): String = buildString {
        val colCount = max(1, sheet.headers.size)
        val lastCol = colLetter(colCount - 1)
        val lastRow = max(1, sheet.rows.size + 1)

        // Compute readable column widths
        val widths = IntArray(colCount) { idx ->
            var maxLen = sheet.headers.getOrNull(idx)?.length ?: 10
            sheet.rows.take(200).forEach { row ->
                val cellLen = when (val c = row.getOrNull(idx)) {
                    is XlsxCell.Text -> c.value.length
                    is XlsxCell.Integer -> c.value.toString().length
                    is XlsxCell.Number -> String.format(java.util.Locale.US, "%.2f", c.value).length
                    null -> 0
                }
                if (cellLen > maxLen) maxLen = cellLen
            }
            min(44, max(12, maxLen + 4))
        }

        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        append("<cols>")
        widths.forEachIndexed { idx, w ->
            append("""<col min="${idx + 1}" max="${idx + 1}" width="$w" customWidth="1"/>""")
        }
        append("</cols>")
        append("<sheetData>")

        // Header row (row 1)
        append("""<row r="1" ht="24" customHeight="1">""")
        sheet.headers.forEachIndexed { cIdx, title ->
            val ref = "${colLetter(cIdx)}1"
            append("""<c r="$ref" t="inlineStr" s="1"><is><t>${escapeXml(title)}</t></is></c>""")
        }
        append("</row>")

        // Data rows
        sheet.rows.forEachIndexed { rIdx, row ->
            val excelRow = rIdx + 2
            val isEven = (rIdx % 2 == 1)
            append("""<row r="$excelRow" ht="19" customHeight="1">""")
            for (cIdx in 0 until colCount) {
                val ref = "${colLetter(cIdx)}$excelRow"
                when (val cell = row.getOrNull(cIdx)) {
                    is XlsxCell.Integer -> {
                        val s = if (isEven) 5 else 4
                        append("""<c r="$ref" s="$s"><v>${cell.value}</v></c>""")
                    }
                    is XlsxCell.Number -> {
                        val s = if (isEven) 7 else 6
                        val numStr = if (cell.value.isFinite()) cell.value.toString() else "0"
                        append("""<c r="$ref" s="$s"><v>$numStr</v></c>""")
                    }
                    is XlsxCell.Text -> {
                        val s = if (isEven) 3 else 2
                        append("""<c r="$ref" t="inlineStr" s="$s"><is><t>${escapeXml(cell.value)}</t></is></c>""")
                    }
                    null -> {
                        val s = if (isEven) 3 else 2
                        append("""<c r="$ref" t="inlineStr" s="$s"><is><t></t></is></c>""")
                    }
                }
            }
            append("</row>")
        }

        append("</sheetData>")
        append("""<autoFilter ref="A1:$lastCol$lastRow"/>""")
        append("</worksheet>")
    }

    private fun colLetter(zeroBasedIndex: Int): String {
        var idx = zeroBasedIndex
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.insert(0, ('A'.code + (idx % 26)).toChar())
            idx = (idx / 26) - 1
        }
        return sb.toString()
    }

    private fun sanitizeSheetName(raw: String, used: MutableSet<String>, fallbackNum: Int): String {
        val cleaned = raw
            .replace(Regex("""[\\/*?:\[\]]"""), " ")
            .trim()
            .ifBlank { "Hoja $fallbackNum" }
            .take(31)
        var candidate = cleaned
        var suffix = 2
        while (!used.add(candidate.lowercase())) {
            val tail = " $suffix"
            candidate = cleaned.take(31 - tail.length) + tail
            suffix++
        }
        return candidate
    }

    private fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when {
                ch == '&' -> sb.append("&amp;")
                ch == '<' -> sb.append("&lt;")
                ch == '>' -> sb.append("&gt;")
                ch == '"' -> sb.append("&quot;")
                ch == '\'' -> sb.append("&apos;")
                ch == '\t' || ch == '\n' || ch == '\r' || ch.code >= 0x20 -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
