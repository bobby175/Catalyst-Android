package com.catalyst.ai.util

import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generator file Excel (.xlsx / Office Open XML) ringan tanpa dependency pihak ketiga.
 * Mendukung multi-sheet, tipe data angka asli (currency/integer/percent), rumus Excel,
 * header bergaya, dan auto-width kolom sehingga langsung rapi di Excel, Google Sheets, & WPS.
 */
object XlsxWriter {

    enum class CellStyle(val id: Int) {
        NORMAL(0),
        HEADER(1),       // Dark slate fill, bold white
        SECTION(2),      // Soft tint fill, bold dark
        BOLD(3),         // Bold normal
        NUMBER(4),       // #,##0
        NUMBER_BOLD(5),  // Bold #,##0
        NUMBER_GREEN(6), // Emerald #,##0
        NUMBER_RED(7),   // Rose #,##0
        PERCENT(8),      // 0.0%
        TOTAL_LABEL(9),  // Top border + soft gray fill + bold
        TOTAL_NUMBER(10) // Top border + soft gray fill + bold #,##0
    }

    sealed class Cell {
        abstract val style: CellStyle
        abstract fun displayLength(): Int

        data class Text(val value: String, override val style: CellStyle = CellStyle.NORMAL) : Cell() {
            override fun displayLength(): Int = value.length
        }

        data class Num(val value: Double, override val style: CellStyle = CellStyle.NUMBER) : Cell() {
            override fun displayLength(): Int = kotlin.math.abs(value).toLong().toString().length + 4
        }

        data class Formula(val expr: String, override val style: CellStyle = CellStyle.NUMBER_BOLD) : Cell() {
            override fun displayLength(): Int = 14
        }
    }

    data class Sheet(
        val name: String,
        val rows: List<List<Cell>>,
        val freezeTopRow: Boolean = false
    )

    fun write(sheets: List<Sheet>, output: OutputStream) {
        val safeSheets = sheets.ifEmpty { listOf(Sheet("Data", emptyList())) }
        ZipOutputStream(output).use { zip ->
            putXml(zip, "[Content_Types].xml", contentTypesXml(safeSheets.size))
            putXml(zip, "_rels/.rels", rootRelsXml())
            putXml(zip, "xl/workbook.xml", workbookXml(safeSheets))
            putXml(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml(safeSheets.size))
            putXml(zip, "xl/styles.xml", stylesXml())
            safeSheets.forEachIndexed { idx, sheet ->
                putXml(zip, "xl/worksheets/sheet${idx + 1}.xml", sheetXml(sheet))
            }
        }
    }

    fun toByteArray(sheets: List<Sheet>): ByteArray {
        val baos = ByteArrayOutputStream()
        write(sheets, baos)
        return baos.toByteArray()
    }

    fun sanitizeSheetName(raw: String): String {
        val cleaned = raw.replace(Regex("[\\[\\]:*?/\\\\]"), " ").trim()
        return (if (cleaned.isBlank()) "Sheet" else cleaned).take(31)
    }

    private fun putXml(zip: ZipOutputStream, path: String, xml: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(xml.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun contentTypesXml(sheetCount: Int): String = buildString {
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

    private fun rootRelsXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
            """</Relationships>"""

    private fun workbookXml(sheets: List<Sheet>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("<sheets>")
        val used = mutableSetOf<String>()
        sheets.forEachIndexed { idx, s ->
            var name = sanitizeSheetName(s.name)
            var suffix = 2
            while (!used.add(name.lowercase())) {
                name = "${sanitizeSheetName(s.name).take(27)} $suffix"
                suffix++
            }
            append("""<sheet name="${escXml(name)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
        }
        append("</sheets></workbook>")
    }

    private fun workbookRelsXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="2">
    <numFmt numFmtId="164" formatCode="#,##0"/>
    <numFmt numFmtId="165" formatCode="0.0%"/>
  </numFmts>
  <fonts count="5">
    <font><sz val="10"/><color rgb="FF0F172A"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FF0F172A"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FF059669"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FFE11D48"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF1E293B"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF1F5F9"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border><left/><right/><top style="thin"><color rgb="FF94A3B8"/></top><bottom style="double"><color rgb="FF334155"/></bottom><diagonal/></border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="11">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
    <xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1"/>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
    <xf numFmtId="164" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1" applyNumberFormat="1"/>
    <xf numFmtId="164" fontId="3" fillId="0" borderId="0" xfId="0" applyFont="1" applyNumberFormat="1"/>
    <xf numFmtId="164" fontId="4" fillId="0" borderId="0" xfId="0" applyFont="1" applyNumberFormat="1"/>
    <xf numFmtId="165" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1" applyNumberFormat="1"/>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="164" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyNumberFormat="1"/>
  </cellXfs>
</styleSheet>"""

    private fun sheetXml(sheet: Sheet): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")

        if (sheet.freezeTopRow) {
            append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        }

        // Hitung auto-width tiap kolom
        val maxCols = sheet.rows.maxOfOrNull { it.size } ?: 0
        if (maxCols > 0) {
            append("<cols>")
            for (c in 0 until maxCols) {
                var best = 10
                sheet.rows.forEach { row ->
                    if (c < row.size) {
                        val len = row[c].displayLength() + 3
                        if (len > best) best = len
                    }
                }
                val width = best.coerceIn(10, 44)
                append("""<col min="${c + 1}" max="${c + 1}" width="$width" customWidth="1"/>""")
            }
            append("</cols>")
        }

        append("<sheetData>")
        sheet.rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            if (row.isEmpty()) {
                append("""<row r="$rNum"/>""")
            } else {
                append("""<row r="$rNum">""")
                row.forEachIndexed { cIdx, cell ->
                    val ref = "${colLetter(cIdx)}$rNum"
                    val sAttr = if (cell.style.id != 0) """ s="${cell.style.id}"""" else ""
                    when (cell) {
                        is Cell.Text -> {
                            append("""<c r="$ref" t="inlineStr"$sAttr><is><t xml:space="preserve">${escXml(cell.value)}</t></is></c>""")
                        }
                        is Cell.Num -> {
                            val numStr = if (cell.value.isFinite()) {
                                if (cell.style == CellStyle.PERCENT) "%.4f".format(java.util.Locale.US, cell.value)
                                else kotlin.math.round(cell.value).toLong().toString()
                            } else "0"
                            append("""<c r="$ref"$sAttr><v>$numStr</v></c>""")
                        }
                        is Cell.Formula -> {
                            val expr = cell.expr.removePrefix("=")
                            append("""<c r="$ref"$sAttr><f>${escXml(expr)}</f></c>""")
                        }
                    }
                }
                append("</row>")
            }
        }
        append("</sheetData></worksheet>")
    }

    private fun colLetter(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, ('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    private fun escXml(raw: String): String = buildString(raw.length + 8) {
        raw.forEach { ch ->
            when {
                ch == '&' -> append("&amp;")
                ch == '<' -> append("&lt;")
                ch == '>' -> append("&gt;")
                ch == '"' -> append("&quot;")
                ch == '\'' -> append("&apos;")
                ch.code < 0x20 && ch != '\t' && ch != '\n' && ch != '\r' -> Unit
                else -> append(ch)
            }
        }
    }
}
