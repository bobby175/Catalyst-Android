package com.catalyst.ai.data

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.catalyst.ai.ui.CategorySlice
import com.catalyst.ai.ui.StatsState
import com.catalyst.ai.ui.WalletStat
import com.catalyst.ai.util.BusinessPnlSummary
import com.catalyst.ai.util.XlsxWriter
import com.catalyst.ai.util.XlsxWriter.Cell
import com.catalyst.ai.util.XlsxWriter.CellStyle
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil

/** Opsi kustomisasi ekspor PDF Catalyst (Opsi 1: Private Banking / Editorial Statement). */
data class ExportOptions(
    val inkSaver: Boolean = false,
    val summaryOnly: Boolean = false,
    val themePaletteId: String? = null
)

/** Palet warna dokumen PDF yang sinkron dengan 6 tema aplikasi + mode Hemat Tinta. */
data class ExportPdfPalette(
    val primary: Int,
    val secondary: Int,
    val softFill: Int,
    val softInk: Int,
    val ink: Int,
    val muted: Int,
    val border: Int,
    val tableHeaderBg: Int,
    val green: Int,
    val red: Int,
    val donutColors: List<Int>
)

object ExportPdfTheme {
    private fun rgb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    private val defaultDonut = listOf(
        rgb(225, 29, 72),   // rose
        rgb(245, 158, 11),  // amber
        rgb(2, 132, 199),   // sky
        rgb(139, 92, 246),  // violet
        rgb(16, 185, 129),  // emerald
        rgb(100, 116, 139)  // slate
    )
    private val monoDonut = listOf(
        rgb(15, 23, 42),
        rgb(51, 65, 85),
        rgb(100, 116, 139),
        rgb(148, 163, 184),
        rgb(203, 213, 225),
        rgb(226, 232, 240)
    )

    fun resolve(paletteId: String?, inkSaver: Boolean): ExportPdfPalette {
        val ink = rgb(15, 23, 42)
        val muted = rgb(100, 116, 139)
        val border = rgb(226, 232, 240)
        val tableHeaderBg = rgb(241, 245, 249)

        if (inkSaver) {
            return ExportPdfPalette(
                primary = rgb(15, 23, 42),
                secondary = rgb(71, 85, 105),
                softFill = rgb(248, 250, 252),
                softInk = rgb(15, 23, 42),
                ink = ink,
                muted = muted,
                border = rgb(203, 213, 225),
                tableHeaderBg = tableHeaderBg,
                green = rgb(15, 23, 42),
                red = rgb(71, 85, 105),
                donutColors = monoDonut
            )
        }

        val green = rgb(5, 150, 105)
        val red = rgb(225, 29, 72)

        return when (paletteId?.lowercase()) {
            "ocean" -> ExportPdfPalette(
                primary = rgb(2, 132, 199),
                secondary = rgb(79, 70, 229),
                softFill = rgb(240, 249, 255),
                softInk = rgb(12, 74, 110),
                ink = ink, muted = muted, border = border, tableHeaderBg = tableHeaderBg,
                green = green, red = red, donutColors = defaultDonut
            )
            "emerald" -> ExportPdfPalette(
                primary = rgb(5, 150, 105),
                secondary = rgb(8, 145, 178),
                softFill = rgb(236, 253, 245),
                softInk = rgb(6, 78, 59),
                ink = ink, muted = muted, border = border, tableHeaderBg = tableHeaderBg,
                green = green, red = red, donutColors = defaultDonut
            )
            "sunset" -> ExportPdfPalette(
                primary = rgb(234, 88, 12),
                secondary = rgb(225, 29, 72),
                softFill = rgb(255, 247, 237),
                softInk = rgb(124, 45, 18),
                ink = ink, muted = muted, border = border, tableHeaderBg = tableHeaderBg,
                green = green, red = red, donutColors = defaultDonut
            )
            "royal" -> ExportPdfPalette(
                primary = rgb(79, 70, 229),
                secondary = rgb(147, 51, 234),
                softFill = rgb(238, 242, 255),
                softInk = rgb(49, 46, 129),
                ink = ink, muted = muted, border = border, tableHeaderBg = tableHeaderBg,
                green = green, red = red, donutColors = defaultDonut
            )
            "obsidian" -> ExportPdfPalette(
                primary = rgb(30, 41, 59),
                secondary = rgb(180, 83, 9),
                softFill = rgb(248, 250, 252),
                softInk = rgb(15, 23, 42),
                ink = ink, muted = muted, border = border, tableHeaderBg = tableHeaderBg,
                green = green, red = red, donutColors = defaultDonut
            )
            "neko" -> ExportPdfPalette(
                primary = rgb(219, 39, 119),
                secondary = rgb(234, 88, 12),
                softFill = rgb(255, 247, 237),
                softInk = rgb(131, 24, 67),
                ink = ink, muted = muted, border = border, tableHeaderBg = tableHeaderBg,
                green = green, red = red, donutColors = defaultDonut
            )
            "shiba" -> ExportPdfPalette(
                primary = rgb(217, 119, 6),
                secondary = rgb(225, 29, 72),
                softFill = rgb(254, 249, 195),
                softInk = rgb(120, 53, 15),
                ink = ink, muted = muted, border = border, tableHeaderBg = tableHeaderBg,
                green = green, red = red, donutColors = defaultDonut
            )
            "sakura" -> ExportPdfPalette(
                primary = rgb(219, 39, 119),
                secondary = rgb(147, 51, 234),
                softFill = rgb(253, 242, 248),
                softInk = rgb(131, 24, 67),
                ink = ink, muted = muted, border = border, tableHeaderBg = tableHeaderBg,
                green = green, red = red, donutColors = defaultDonut
            )
            "astronaut" -> ExportPdfPalette(
                primary = rgb(67, 56, 202),
                secondary = rgb(8, 145, 178),
                softFill = rgb(238, 242, 255),
                softInk = rgb(30, 27, 75),
                ink = ink, muted = muted, border = border, tableHeaderBg = tableHeaderBg,
                green = green, red = red, donutColors = defaultDonut
            )
            "aquarium" -> ExportPdfPalette(
                primary = rgb(2, 132, 199),
                secondary = rgb(13, 148, 136),
                softFill = rgb(240, 249, 255),
                softInk = rgb(12, 74, 110),
                ink = ink, muted = muted, border = border, tableHeaderBg = tableHeaderBg,
                green = green, red = red, donutColors = defaultDonut
            )
            else -> ExportPdfPalette(
                primary = rgb(201, 54, 122),
                secondary = rgb(111, 91, 234),
                softFill = rgb(253, 242, 248),
                softInk = rgb(131, 24, 67),
                ink = ink, muted = muted, border = border, tableHeaderBg = tableHeaderBg,
                green = green, red = red, donutColors = defaultDonut
            )
        }
    }

    fun formatDocNumber(prefix: String, ym: String): String {
        val cleanYm = ym.replace("-", "").filter { it.isDigit() }.ifBlank {
            SimpleDateFormat("yyyyMM", Locale.US).format(Date())
        }
        return "CAT-$prefix-$cleanYm"
    }
}

class StatsExporter(
    private val context: Context,
    private val settingsRepository: SettingsRepository? = null
) {

    private val prefStore by lazy {
        context.getSharedPreferences("catalyst_export_prefs", Context.MODE_PRIVATE)
    }

    fun loadSavedOptions(): ExportOptions = ExportOptions(
        inkSaver = prefStore.getBoolean("ink_saver", false),
        summaryOnly = prefStore.getBoolean("summary_only", false),
        themePaletteId = settingsRepository?.settings?.value?.themePalette
    )

    fun saveOptions(options: ExportOptions) {
        prefStore.edit()
            .putBoolean("ink_saver", options.inkSaver)
            .putBoolean("summary_only", options.summaryOnly)
            .apply()
    }

    private fun resolveOptions(options: ExportOptions?): ExportOptions {
        val base = options ?: loadSavedOptions()
        return if (base.themePaletteId != null) base
        else base.copy(themePaletteId = settingsRepository?.settings?.value?.themePalette)
    }

    /** Format rupiah manual (hindari non-breaking space yang jadi kotak di PDF). */
    private fun fmt(v: Double): String {
        val sign = if (v < 0) "-" else ""
        val absVal = abs(v).toLong()
        val grouped = "%,d".format(Locale.US, absVal).replace(",", ".")
        return "Rp $sign$grouped"
    }

    private fun fmtSigned(v: Double): String {
        val sign = when {
            v > 0 -> "+"
            v < 0 -> "-"
            else -> ""
        }
        val absVal = abs(v).toLong()
        val grouped = "%,d".format(Locale.US, absVal).replace(",", ".")
        return "${sign}Rp $grouped"
    }

    private fun nowPrintedLabel(): String =
        SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("id", "ID")).format(Date())

    private fun exportsDir(): File = File(context.cacheDir, "exports").apply { mkdirs() }

    // ---------------------------------------------------------------- CSV (Standar Seragam)

    fun exportCsv(state: StatsState): Intent {
        val file = File(exportsDir(), "catalyst-laporan-${state.ym}.csv")
        val net = state.totalIncome - state.totalExpense
        val savingsRate = if (state.totalIncome > 0.0) (net / state.totalIncome * 100.0) else 0.0
        val categories = deriveCategories(state)
        val wallets = deriveWallets(state)

        file.bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("\uFEFF")
            w.write("CATALYST · LAPORAN KEUANGAN BULANAN;${csv(state.monthLabel)}\n")
            w.write("No. Dokumen;${ExportPdfTheme.formatDocNumber("FIN", state.ym)}\n")
            w.write("Dicetak;${csv(nowPrintedLabel())}\n\n")
            w.write("RINGKASAN\n")
            w.write("Total Pemasukan;${state.totalIncome.toLong()}\n")
            w.write("Total Pengeluaran;${state.totalExpense.toLong()}\n")
            w.write("Surplus / Selisih;${net.toLong()}\n")
            w.write("Rasio Tabungan;${"%.1f".format(Locale.US, savingsRate)}%\n")
            w.write("Rata-rata Pengeluaran Harian;${state.avgDaily.toLong()}\n")
            w.write("Total Transaksi;${state.totalTransactions}\n\n")

            if (wallets.isNotEmpty()) {
                w.write("RINGKASAN PER DOMPET\n")
                w.write("Dompet;Pemasukan;Pengeluaran;Mutasi Bersih;Jumlah Transaksi\n")
                wallets.forEach { wl ->
                    val wNet = wl.income - wl.expense
                    w.write("${csv(wl.akun)};${wl.income.toLong()};${wl.expense.toLong()};${wNet.toLong()};${wl.txCount}\n")
                }
                w.write("\n")
            }

            if (categories.isNotEmpty()) {
                w.write("KOMPOSISI KATEGORI PENGELUARAN\n")
                w.write("Kategori;Jumlah;Persentase\n")
                categories.forEach { s ->
                    w.write("${csv(s.name)};${s.amount.toLong()};${(s.percent * 100).toInt()}%\n")
                }
                w.write("\n")
            }

            w.write("DAFTAR TRANSAKSI\n")
            w.write("Tanggal;Jam;Tipe;Kategori;Dompet;Merchant;Catatan;Pemasukan;Pengeluaran\n")
            state.transactions
                .sortedWith(compareBy({ it.tanggal }, { it.jam }))
                .forEach { t ->
                    val isIncome = t.tipe.equals("Pemasukan", true)
                    val income = if (isIncome) t.jumlah.toLong().toString() else ""
                    val expense = if (!isIncome) t.jumlah.toLong().toString() else ""
                    w.write(
                        listOf(
                            csv(t.tanggal),
                            csv(t.jam.take(5)),
                            csv(t.tipe),
                            csv(t.kategori),
                            csv(t.akun),
                            csv(t.merchant),
                            csv(t.deskripsi),
                            income,
                            expense
                        ).joinToString(";")
                    )
                    w.write("\n")
                }
        }
        return shareIntent(file, "text/csv", "Laporan ${state.monthLabel}")
    }

    // ---------------------------------------------------------------- EXCEL (.xlsx Multi-Sheet)

    fun exportXlsx(state: StatsState): Intent {
        val file = File(exportsDir(), "catalyst-laporan-${state.ym}.xlsx")
        val net = state.totalIncome - state.totalExpense
        val savingsRate = if (state.totalIncome > 0.0) (net / state.totalIncome) else 0.0
        val categories = deriveCategories(state)
        val wallets = deriveWallets(state)
        val docNo = ExportPdfTheme.formatDocNumber("FIN", state.ym)

        val summarySheet = XlsxWriter.Sheet(
            name = "Ringkasan",
            rows = listOf(
                listOf(Cell.Text("CATALYST · LAPORAN KEUANGAN BULANAN", CellStyle.HEADER), Cell.Text(state.monthLabel, CellStyle.HEADER), Cell.Text(docNo, CellStyle.HEADER)),
                listOf(Cell.Text("Dicetak", CellStyle.BOLD), Cell.Text(nowPrintedLabel()), Cell.Text("")),
                emptyList(),
                listOf(Cell.Text("Metrik Utama", CellStyle.SECTION), Cell.Text("Nilai (Rp)", CellStyle.SECTION), Cell.Text("Keterangan", CellStyle.SECTION)),
                listOf(Cell.Text("Total Pemasukan"), Cell.Num(state.totalIncome, CellStyle.NUMBER_GREEN), Cell.Text("Pemasukan tercatat")),
                listOf(Cell.Text("Total Pengeluaran"), Cell.Num(state.totalExpense, CellStyle.NUMBER_RED), Cell.Text("Pengeluaran tercatat")),
                listOf(Cell.Text("Surplus / Selisih", CellStyle.TOTAL_LABEL), Cell.Formula("B5-B6", CellStyle.TOTAL_NUMBER), Cell.Text("Otomatis (Pemasukan - Pengeluaran)", CellStyle.TOTAL_LABEL)),
                listOf(Cell.Text("Rasio Tabungan"), Cell.Num(savingsRate, CellStyle.PERCENT), Cell.Text(if (savingsRate >= 0.2) "Sehat (>= 20%)" else "Perlu perhatian")),
                listOf(Cell.Text("Rata-rata Pengeluaran Harian"), Cell.Num(state.avgDaily, CellStyle.NUMBER), Cell.Text(if (state.busiestDayIso.isNotBlank()) "Hari terboros: ${state.busiestDayIso}" else "")),
                listOf(Cell.Text("Total Transaksi"), Cell.Num(state.totalTransactions.toDouble(), CellStyle.NUMBER_BOLD), Cell.Text("Catatan pada periode ${state.monthLabel}"))
            )
        )

        val sortedTx = state.transactions.sortedWith(compareByDescending<TransactionEntity> { it.tanggal }.thenByDescending { it.jam })
        val txRows = mutableListOf<List<Cell>>()
        txRows += listOf(
            Cell.Text("Tanggal", CellStyle.HEADER),
            Cell.Text("Jam", CellStyle.HEADER),
            Cell.Text("Tipe", CellStyle.HEADER),
            Cell.Text("Kategori", CellStyle.HEADER),
            Cell.Text("Dompet", CellStyle.HEADER),
            Cell.Text("Merchant", CellStyle.HEADER),
            Cell.Text("Catatan", CellStyle.HEADER),
            Cell.Text("Pemasukan", CellStyle.HEADER),
            Cell.Text("Pengeluaran", CellStyle.HEADER)
        )
        sortedTx.forEach { t ->
            val isInc = t.tipe.equals("Pemasukan", true)
            txRows += listOf(
                Cell.Text(t.tanggal),
                Cell.Text(t.jam.take(5)),
                Cell.Text(t.tipe),
                Cell.Text(t.kategori),
                Cell.Text(t.akun),
                Cell.Text(t.merchant),
                Cell.Text(t.deskripsi),
                if (isInc) Cell.Num(t.jumlah, CellStyle.NUMBER_GREEN) else Cell.Text(""),
                if (!isInc) Cell.Num(t.jumlah, CellStyle.NUMBER_RED) else Cell.Text("")
            )
        }
        if (sortedTx.isNotEmpty()) {
            val lastRow = sortedTx.size + 1
            txRows += listOf(
                Cell.Text("TOTAL", CellStyle.TOTAL_LABEL),
                Cell.Text("", CellStyle.TOTAL_LABEL),
                Cell.Text("", CellStyle.TOTAL_LABEL),
                Cell.Text("", CellStyle.TOTAL_LABEL),
                Cell.Text("", CellStyle.TOTAL_LABEL),
                Cell.Text("", CellStyle.TOTAL_LABEL),
                Cell.Text("${sortedTx.size} transaksi", CellStyle.TOTAL_LABEL),
                Cell.Formula("SUM(H2:H$lastRow)", CellStyle.TOTAL_NUMBER),
                Cell.Formula("SUM(I2:I$lastRow)", CellStyle.TOTAL_NUMBER)
            )
        }
        val txSheet = XlsxWriter.Sheet("Transaksi", txRows, freezeTopRow = true)

        val catRows = mutableListOf<List<Cell>>(
            listOf(Cell.Text("Kategori Pengeluaran", CellStyle.HEADER), Cell.Text("Total (Rp)", CellStyle.HEADER), Cell.Text("Porsi (%)", CellStyle.HEADER))
        )
        categories.forEach { s ->
            catRows += listOf(Cell.Text(s.name), Cell.Num(s.amount, CellStyle.NUMBER_RED), Cell.Num(s.percent.toDouble(), CellStyle.PERCENT))
        }
        val catSheet = XlsxWriter.Sheet("Kategori", catRows, freezeTopRow = true)

        val walletRows = mutableListOf<List<Cell>>(
            listOf(
                Cell.Text("Dompet / Akun", CellStyle.HEADER),
                Cell.Text("Pemasukan (Rp)", CellStyle.HEADER),
                Cell.Text("Pengeluaran (Rp)", CellStyle.HEADER),
                Cell.Text("Mutasi Bersih (Rp)", CellStyle.HEADER),
                Cell.Text("Jumlah Transaksi", CellStyle.HEADER)
            )
        )
        wallets.forEach { w ->
            walletRows += listOf(
                Cell.Text(w.akun),
                Cell.Num(w.income, CellStyle.NUMBER_GREEN),
                Cell.Num(w.expense, CellStyle.NUMBER_RED),
                Cell.Num(w.income - w.expense, if (w.income - w.expense >= 0) CellStyle.NUMBER_GREEN else CellStyle.NUMBER_RED),
                Cell.Num(w.txCount.toDouble(), CellStyle.NUMBER)
            )
        }
        val walletSheet = XlsxWriter.Sheet("Dompet", walletRows, freezeTopRow = true)

        FileOutputStream(file).use { out ->
            XlsxWriter.write(listOf(summarySheet, txSheet, catSheet, walletSheet), out)
        }
        return shareIntent(
            file,
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "Laporan Excel ${state.monthLabel}"
        )
    }

    // ---------------------------------------------------------------- PDF CORE (Opsi 1: Private Banking)

    private val pageWidth = 595   // A4 portrait @ 72 dpi
    private val pageHeight = 842
    private val margin = 38f
    private val contentW = pageWidth - 2 * margin
    private val footerReserve = 42f
    private val bottomLimit = pageHeight - footerReserve

    private data class PdfCtx(
        val doc: PdfDocument,
        val pal: ExportPdfPalette,
        val docNo: String,
        val printedAt: String,
        var totalPages: Int,
        var page: PdfDocument.Page,
        var canvas: Canvas,
        var y: Float,
        var pageIndex: Int
    )

    private fun paint(
        color: Int,
        size: Float,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT
    ) = Paint().apply {
        this.color = color
        this.textSize = size
        this.isFakeBoldText = bold
        this.isAntiAlias = true
        this.textAlign = align
    }

    private fun fillPaint(color: Int) = Paint().apply {
        this.color = color
        this.style = Paint.Style.FILL
        this.isAntiAlias = true
    }

    private fun strokePaint(color: Int, width: Float = 0.75f) = Paint().apply {
        this.color = color
        this.style = Paint.Style.STROKE
        this.strokeWidth = width
        this.isAntiAlias = true
    }

    private fun startPdf(
        pal: ExportPdfPalette,
        docNo: String,
        estimatedTotalPages: Int
    ): PdfCtx {
        val doc = PdfDocument()
        val first = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val ctx = PdfCtx(
            doc = doc,
            pal = pal,
            docNo = docNo,
            printedAt = nowPrintedLabel(),
            totalPages = estimatedTotalPages.coerceAtLeast(1),
            page = first,
            canvas = first.canvas,
            y = 0f,
            pageIndex = 1
        )
        drawTopAccentBar(ctx)
        ctx.y = 26f
        return ctx
    }

    private fun drawTopAccentBar(ctx: PdfCtx) {
        val barPaint = Paint().apply {
            isAntiAlias = true
            shader = LinearGradient(0f, 0f, pageWidth.toFloat(), 0f, ctx.pal.primary, ctx.pal.secondary, Shader.TileMode.CLAMP)
        }
        ctx.canvas.drawRect(0f, 0f, pageWidth.toFloat(), 5f, barPaint)
    }

    private fun drawPageFooter(ctx: PdfCtx) {
        val c = ctx.canvas
        val lineY = pageHeight - 30f
        c.drawLine(margin, lineY, pageWidth - margin, lineY, strokePaint(ctx.pal.border, 0.7f))
        val textY = pageHeight - 16f
        c.drawText("Catalyst Finance  ·  ${ctx.docNo}", margin, textY, paint(ctx.pal.muted, 8f, bold = false))
        c.drawText("Dicetak ${ctx.printedAt}", pageWidth / 2f, textY, paint(ctx.pal.muted, 8f, align = Paint.Align.CENTER))
        val total = maxOf(ctx.totalPages, ctx.pageIndex)
        c.drawText("Halaman ${ctx.pageIndex} dari $total", pageWidth - margin, textY, paint(ctx.pal.ink, 8f, bold = true, align = Paint.Align.RIGHT))
    }

    private fun nextPage(ctx: PdfCtx, onNewPageHeader: (() -> Unit)? = null) {
        drawPageFooter(ctx)
        ctx.doc.finishPage(ctx.page)
        ctx.pageIndex += 1
        ctx.page = ctx.doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, ctx.pageIndex).create())
        ctx.canvas = ctx.page.canvas
        drawTopAccentBar(ctx)
        ctx.y = 28f
        onNewPageHeader?.invoke()
    }

    private fun ensureSpace(ctx: PdfCtx, needed: Float, onNewPageHeader: (() -> Unit)? = null) {
        if (ctx.y + needed > bottomLimit) {
            nextPage(ctx, onNewPageHeader)
        }
    }

    private fun finishPdf(ctx: PdfCtx, file: File) {
        drawPageFooter(ctx)
        ctx.doc.finishPage(ctx.page)
        FileOutputStream(file).use { out -> ctx.doc.writeTo(out) }
        ctx.doc.close()
    }

    /** Header Opsi 1 (Private Banking): Logo minimalis kiri + kotak metadata kanan + garis bawah tipis. */
    private fun drawBankingHeader(
        ctx: PdfCtx,
        brandTag: String,
        title: String,
        subtitle: String,
        metaLines: List<Pair<String, String>>
    ) {
        val c = ctx.canvas
        val top = ctx.y

        // Logo badge "C"
        val badgeRect = RectF(margin, top, margin + 20f, top + 20f)
        val badgePaint = Paint().apply {
            isAntiAlias = true
            shader = LinearGradient(badgeRect.left, badgeRect.top, badgeRect.right, badgeRect.bottom, ctx.pal.primary, ctx.pal.secondary, Shader.TileMode.CLAMP)
        }
        c.drawRoundRect(badgeRect, 5f, 5f, badgePaint)
        c.drawText("C", margin + 10f, top + 14.5f, paint(AndroidColor.WHITE, 12f, bold = true, align = Paint.Align.CENTER))
        c.drawText(brandTag, margin + 27f, top + 14f, paint(ctx.pal.primary, 9.5f, bold = true))

        // Judul & subjudul
        c.drawText(title, margin, top + 40f, paint(ctx.pal.ink, 19f, bold = true))
        c.drawText(subtitle, margin, top + 55f, paint(ctx.pal.muted, 9.5f))

        // Metadata box kanan
        val boxW = 186f
        val boxH = (metaLines.size * 14f + 14f).coerceAtLeast(48f)
        val boxLeft = pageWidth - margin - boxW
        val boxRect = RectF(boxLeft, top, pageWidth - margin, top + boxH)
        c.drawRoundRect(boxRect, 8f, 8f, fillPaint(AndroidColor.rgb(248, 250, 252)))
        c.drawRoundRect(boxRect, 8f, 8f, strokePaint(ctx.pal.border, 0.8f))

        var my = top + 16f
        metaLines.forEach { (k, v) ->
            c.drawText(k, boxLeft + 10f, my, paint(ctx.pal.muted, 8f))
            c.drawText(ellipsize(v, 22), boxRect.right - 10f, my, paint(ctx.pal.ink, 8f, bold = true, align = Paint.Align.RIGHT))
            my += 14f
        }

        val headerBottom = maxOf(top + 64f, top + boxH + 6f)
        c.drawLine(margin, headerBottom, pageWidth - margin, headerBottom, strokePaint(ctx.pal.border, 1f))
        ctx.y = headerBottom + 14f
    }

    private data class KpiCell(
        val label: String,
        val value: String,
        val sub: String,
        val valueColor: Int,
        val tinted: Boolean = false
    )

    /** 4-Column Horizontal KPI Strip ala Rekening Koran Bank Digital. */
    private fun drawKpiStrip(ctx: PdfCtx, cells: List<KpiCell>) {
        val c = ctx.canvas
        val stripH = 56f
        val rect = RectF(margin, ctx.y, pageWidth - margin, ctx.y + stripH)
        val colW = contentW / cells.size.coerceAtLeast(1)

        c.drawRoundRect(rect, 9f, 9f, fillPaint(AndroidColor.WHITE))
        cells.forEachIndexed { idx, item ->
            val left = margin + idx * colW
            val right = left + colW
            if (item.tinted) {
                val clipRect = RectF(left, rect.top, right, rect.bottom)
                c.drawRoundRect(clipRect, if (idx == cells.lastIndex) 9f else 0f, if (idx == cells.lastIndex) 9f else 0f, fillPaint(ctx.pal.softFill))
                if (idx == cells.lastIndex) {
                    c.drawRect(left, rect.top, left + 9f, rect.bottom, fillPaint(ctx.pal.softFill))
                }
            }
            if (idx > 0) {
                c.drawLine(left, rect.top, left, rect.bottom, strokePaint(ctx.pal.border, 0.7f))
            }
            val labelCol = if (item.tinted) ctx.pal.softInk else ctx.pal.muted
            c.drawText(item.label, left + 10f, rect.top + 16f, paint(labelCol, 8f, bold = item.tinted))
            val valSize = if (item.value.length > 14) 10.5f else 12f
            c.drawText(item.value, left + 10f, rect.top + 34f, paint(item.valueColor, valSize, bold = true))
            if (item.sub.isNotBlank()) {
                c.drawText(ellipsize(item.sub, 20), left + 10f, rect.top + 47f, paint(ctx.pal.muted, 7.5f))
            }
        }
        c.drawRoundRect(rect, 9f, 9f, strokePaint(ctx.pal.border, 0.85f))
        ctx.y = rect.bottom + 14f
    }

    // ---------------------------------------------------------------- PDF: KEUANGAN BULANAN (PERSONAL)

    fun exportPdf(state: StatsState, options: ExportOptions? = null): Intent {
        val opts = resolveOptions(options)
        val pal = ExportPdfTheme.resolve(opts.themePaletteId, opts.inkSaver)
        val docNo = ExportPdfTheme.formatDocNumber("FIN", state.ym)
        val file = File(exportsDir(), "catalyst-laporan-${state.ym}.pdf")

        val categories = deriveCategories(state)
        val wallets = deriveWallets(state)
        val sortedTx = state.transactions.sortedWith(
            compareByDescending<TransactionEntity> { it.tanggal }.thenByDescending { it.jam }
        )

        // Estimasi total halaman akurat untuk footer "Halaman X dari Y"
        val hasAnalytics = categories.isNotEmpty() || wallets.isNotEmpty()
        val firstPageAfterSummaryY = 26f + 78f + 70f + (if (hasAnalytics) 152f else 0f)
        val estPages = if (opts.summaryOnly || sortedTx.isEmpty()) {
            1
        } else {
            val rowH = 26f
            val tableStartFirstPage = firstPageAfterSummaryY + 42f
            val firstPageCapacity = ((bottomLimit - tableStartFirstPage) / rowH).toInt().coerceAtLeast(0)
            val remaining = (sortedTx.size - firstPageCapacity).coerceAtLeast(0)
            val perNextPage = ((bottomLimit - (28f + 36f)) / rowH).toInt().coerceAtLeast(1)
            1 + ceil(remaining.toDouble() / perNextPage.toDouble()).toInt()
        }

        val ctx = startPdf(pal, docNo, estPages)
        val net = state.totalIncome - state.totalExpense
        val savingsPct = if (state.totalIncome > 0.0) (net / state.totalIncome * 100.0) else 0.0
        val momText = state.expenseMoMPct?.let { pct ->
            val arrow = if (pct <= 0) "Turun" else "Naik"
            "$arrow ${abs(pct).toInt()}% vs bln lalu"
        } ?: "${state.totalTransactions} transaksi"

        drawBankingHeader(
            ctx = ctx,
            brandTag = "CATALYST",
            title = "Laporan Keuangan Bulanan",
            subtitle = "${state.monthLabel}  ·  Rekening & Arus Kas Terpadu",
            metaLines = listOf(
                "Periode" to state.monthLabel,
                "No. Dokumen" to docNo,
                "Total Transaksi" to "${state.totalTransactions} catatan"
            )
        )

        drawKpiStrip(
            ctx,
            listOf(
                KpiCell("Surplus / Net", fmtSigned(net), momText, if (net >= 0) pal.ink else pal.red),
                KpiCell("Total Pemasukan", fmt(state.totalIncome), "Arus kas masuk", pal.green),
                KpiCell("Total Pengeluaran", fmt(state.totalExpense), if (state.avgDaily > 0) "Avg ${fmt(state.avgDaily)}/hr" else "Arus kas keluar", pal.red),
                KpiCell("Rasio Tabungan", "${"%.1f".format(Locale.US, savingsPct)}%", if (savingsPct >= 20.0) "Sehat (>= 20%)" else "Di bawah 20%", pal.primary, tinted = true)
            )
        )

        if (hasAnalytics) {
            drawPersonalAnalyticsRow(ctx, categories, wallets)
        }

        if (opts.summaryOnly) {
            drawSummaryOnlyNotice(ctx, "Mode Ringkasan Eksekutif 1 Halaman", "Daftar rincian ${sortedTx.size} transaksi disembunyikan agar laporan ringkas dalam 1 halaman A4.")
        } else {
            drawPersonalTransactionTable(ctx, sortedTx)
        }

        finishPdf(ctx, file)
        return shareIntent(file, "application/pdf", "Laporan ${state.monthLabel}")
    }

    private fun drawPersonalAnalyticsRow(
        ctx: PdfCtx,
        categories: List<CategorySlice>,
        wallets: List<WalletStat>
    ) {
        val c = ctx.canvas
        val gap = 12f
        val boxW = (contentW - gap) / 2f
        val boxH = 136f
        ensureSpace(ctx, boxH + 14f)
        val top = ctx.y

        // LEFT CARD: Donut + Top 5 Categories
        val leftRect = RectF(margin, top, margin + boxW, top + boxH)
        c.drawRoundRect(leftRect, 9f, 9f, fillPaint(AndroidColor.WHITE))
        c.drawRoundRect(leftRect, 9f, 9f, strokePaint(ctx.pal.border, 0.8f))
        c.drawText("KOMPOSISI PENGELUARAN", leftRect.left + 12f, top + 17f, paint(ctx.pal.muted, 8f, bold = true))
        c.drawText("Top 5", leftRect.right - 12f, top + 17f, paint(ctx.pal.muted, 7.5f, align = Paint.Align.RIGHT))

        if (categories.isEmpty()) {
            c.drawText("Belum ada data pengeluaran.", leftRect.left + 12f, top + 68f, paint(ctx.pal.muted, 9f))
        } else {
            // Donut Chart
            val cx = leftRect.left + 48f
            val cy = top + 76f
            val radius = 29f
            val arcRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
            val trackPaint = Paint().apply {
                color = ctx.pal.tableHeaderBg
                style = Paint.Style.STROKE
                strokeWidth = 10f
                isAntiAlias = true
            }
            c.drawOval(arcRect, trackPaint)

            var startAngle = -90f
            val topCats = categories.take(5)
            topCats.forEachIndexed { idx, slice ->
                val sweep = (slice.percent * 360f).coerceAtLeast(3f)
                val segPaint = Paint().apply {
                    color = ctx.pal.donutColors[idx % ctx.pal.donutColors.size]
                    style = Paint.Style.STROKE
                    strokeWidth = 10f
                    isAntiAlias = true
                }
                c.drawArc(arcRect, startAngle, sweep - 1.5f, false, segPaint)
                startAngle += sweep
            }
            c.drawText("${topCats.size} Kat.", cx, cy + 1f, paint(ctx.pal.ink, 8.5f, bold = true, align = Paint.Align.CENTER))
            c.drawText("100%", cx, cy + 11f, paint(ctx.pal.muted, 7f, align = Paint.Align.CENTER))

            // Legend kanan donut
            var ly = top + 38f
            val legLeft = leftRect.left + 92f
            topCats.forEachIndexed { idx, slice ->
                val dotCol = ctx.pal.donutColors[idx % ctx.pal.donutColors.size]
                c.drawCircle(legLeft + 3f, ly - 3f, 3f, fillPaint(dotCol))
                c.drawText(ellipsize(slice.name, 16), legLeft + 10f, ly, paint(ctx.pal.ink, 8.5f))
                c.drawText("${(slice.percent * 100).toInt()}%", leftRect.right - 12f, ly, paint(ctx.pal.ink, 8.5f, bold = true, align = Paint.Align.RIGHT))
                ly += 18f
            }
        }

        // RIGHT CARD: Ringkasan Per Dompet
        val rightRect = RectF(margin + boxW + gap, top, pageWidth - margin, top + boxH)
        c.drawRoundRect(rightRect, 9f, 9f, fillPaint(AndroidColor.WHITE))
        c.drawRoundRect(rightRect, 9f, 9f, strokePaint(ctx.pal.border, 0.8f))
        c.drawText("AKTIVITAS PER DOMPET", rightRect.left + 12f, top + 17f, paint(ctx.pal.muted, 8f, bold = true))
        c.drawText("${wallets.size} Akun", rightRect.right - 12f, top + 17f, paint(ctx.pal.muted, 7.5f, align = Paint.Align.RIGHT))

        if (wallets.isEmpty()) {
            c.drawText("Belum ada mutasi dompet.", rightRect.left + 12f, top + 68f, paint(ctx.pal.muted, 9f))
        } else {
            var wy = top + 36f
            wallets.take(4).forEachIndexed { idx, w ->
                val wNet = w.income - w.expense
                c.drawText(ellipsize(w.akun, 18), rightRect.left + 12f, wy, paint(ctx.pal.ink, 8.5f, bold = true))
                c.drawText(fmtSigned(wNet), rightRect.right - 12f, wy, paint(if (wNet >= 0) ctx.pal.green else ctx.pal.red, 8.5f, bold = true, align = Paint.Align.RIGHT))
                c.drawText("${w.txCount} trx · Keluar ${fmt(w.expense)}", rightRect.left + 12f, wy + 10f, paint(ctx.pal.muted, 7.2f))
                if (idx < minOf(wallets.size, 4) - 1) {
                    c.drawLine(rightRect.left + 12f, wy + 15f, rightRect.right - 12f, wy + 15f, strokePaint(ctx.pal.border, 0.5f))
                }
                wy += 25f
            }
        }

        ctx.y = top + boxH + 16f
    }

    private fun drawPersonalTransactionTable(ctx: PdfCtx, txs: List<TransactionEntity>) {
        val c = ctx.canvas
        val colTanggal = margin + 6f
        val colMerchant = margin + 74f
        val colKategori = margin + 266f
        val colDompet = margin + 356f
        val colJumlah = pageWidth - margin - 6f

        fun drawTableHead(isContinuation: Boolean) {
            val canvas = ctx.canvas
            val title = if (isContinuation) "RINCIAN MUTASI TRANSAKSI (LANJUTAN)" else "RINCIAN MUTASI TRANSAKSI (${txs.size})"
            canvas.drawText(title, margin, ctx.y + 9f, paint(ctx.pal.muted, 8.5f, bold = true))
            ctx.y += 16f

            val hRect = RectF(margin, ctx.y, pageWidth - margin, ctx.y + 20f)
            canvas.drawRect(hRect, fillPaint(ctx.pal.tableHeaderBg))
            canvas.drawLine(margin, hRect.top, pageWidth - margin, hRect.top, strokePaint(ctx.pal.border, 0.8f))
            canvas.drawLine(margin, hRect.bottom, pageWidth - margin, hRect.bottom, strokePaint(ctx.pal.border, 0.8f))

            val ty = ctx.y + 13f
            val pHead = paint(ctx.pal.muted, 8f, bold = true)
            canvas.drawText("Tanggal", colTanggal, ty, pHead)
            canvas.drawText("Merchant & Catatan", colMerchant, ty, pHead)
            canvas.drawText("Kategori", colKategori, ty, pHead)
            canvas.drawText("Dompet", colDompet, ty, pHead)
            canvas.drawText("Nominal", colJumlah, ty, paint(ctx.pal.muted, 8f, bold = true, align = Paint.Align.RIGHT))
            ctx.y += 22f
        }

        ensureSpace(ctx, 56f)
        drawTableHead(isContinuation = false)

        if (txs.isEmpty()) {
            c.drawText("Belum ada transaksi tercatat pada periode ini.", margin + 6f, ctx.y + 14f, paint(ctx.pal.muted, 9.5f))
            ctx.y += 24f
            return
        }

        val rowH = 26f
        txs.forEach { t ->
            ensureSpace(ctx, rowH) { drawTableHead(isContinuation = true) }
            val canvas = ctx.canvas
            val top = ctx.y
            val isInc = t.tipe.equals("Pemasukan", true)
            val sign = if (isInc) "+ " else "- "

            // Tanggal & jam
            canvas.drawText(t.tanggal.takeLast(5).replace("-", "/"), colTanggal, top + 11f, paint(ctx.pal.ink, 8.5f, bold = true))
            canvas.drawText(t.jam.take(5).ifBlank { "-" }, colTanggal, top + 20.5f, paint(ctx.pal.muted, 7.3f))

            // Merchant & catatan
            val primaryText = t.merchant.ifBlank { t.kategori }.ifBlank { "-" }
            val subText = t.deskripsi.ifBlank { t.tipe }
            canvas.drawText(ellipsize(primaryText, 30), colMerchant, top + 11f, paint(ctx.pal.ink, 8.8f, bold = true))
            canvas.drawText(ellipsize(subText, 34), colMerchant, top + 20.5f, paint(ctx.pal.muted, 7.3f))

            // Pill Kategori lembut
            val catLabel = ellipsize(t.kategori.ifBlank { "Lainnya" }, 13)
            val pCat = paint(ctx.pal.softInk, 7.6f, bold = true)
            val pillW = (pCat.measureText(catLabel) + 12f).coerceAtMost(82f)
            val pillRect = RectF(colKategori, top + 5f, colKategori + pillW, top + 19f)
            canvas.drawRoundRect(pillRect, 4f, 4f, fillPaint(ctx.pal.softFill))
            canvas.drawText(catLabel, colKategori + 6f, top + 14.5f, pCat)

            // Dompet
            canvas.drawText(ellipsize(t.akun.ifBlank { "-" }, 14), colDompet, top + 14.5f, paint(ctx.pal.muted, 8.2f))

            // Nominal rata kanan
            canvas.drawText(
                sign + fmt(t.jumlah),
                colJumlah,
                top + 14.5f,
                paint(if (isInc) ctx.pal.green else ctx.pal.red, 8.8f, bold = true, align = Paint.Align.RIGHT)
            )

            // Hairline divider
            canvas.drawLine(margin, top + rowH, pageWidth - margin, top + rowH, strokePaint(ctx.pal.border, 0.5f))
            ctx.y = top + rowH
        }
    }

    private fun drawSummaryOnlyNotice(ctx: PdfCtx, title: String, subtitle: String) {
        ensureSpace(ctx, 56f)
        val rect = RectF(margin, ctx.y + 4f, pageWidth - margin, ctx.y + 52f)
        ctx.canvas.drawRoundRect(rect, 9f, 9f, fillPaint(AndroidColor.rgb(248, 250, 252)))
        ctx.canvas.drawRoundRect(rect, 9f, 9f, strokePaint(ctx.pal.border, 0.9f))
        ctx.canvas.drawText(title, pageWidth / 2f, rect.top + 21f, paint(ctx.pal.ink, 10f, bold = true, align = Paint.Align.CENTER))
        ctx.canvas.drawText(subtitle, pageWidth / 2f, rect.top + 36f, paint(ctx.pal.muted, 8.3f, align = Paint.Align.CENTER))
        ctx.y = rect.bottom + 12f
    }

    // ---------------------------------------------------------------- AMPLOP & KADO RESEPSI (CSV, XLSX, PDF)

    fun exportEnvelopesCsv(items: List<ReceptionEnvelopeEntity>): Intent {
        val file = File(exportsDir(), "catalyst-amplop-resepsi.csv")
        val total = items.sumOf { it.amount }
        file.bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("\uFEFF")
            w.write("CATALYST · REKAP AMPLOP MASUK RESEPSI\n")
            w.write("Dicetak;${csv(nowPrintedLabel())}\n")
            w.write("Total Pemberi;${items.size}\n")
            w.write("Sudah Dibalas;${items.count { it.isReplied }}\n")
            w.write("Total Nominal;${total.toLong()}\n\n")
            w.write("No;Nama;Alamat;Nominal;StatusBalas;Tanggal;Jam;Catatan\n")
            items.forEachIndexed { idx, e ->
                w.write(
                    listOf(
                        (idx + 1).toString(),
                        csv(e.personName),
                        csv(e.address),
                        e.amount.toLong().toString(),
                        csv(if (e.isReplied) "Sudah" else "Belum"),
                        csv(e.tanggal),
                        csv(e.jam.take(5)),
                        csv(e.catatan)
                    ).joinToString(";")
                )
                w.write("\n")
            }
        }
        return shareIntent(file, "text/csv", "Rekap Amplop Resepsi")
    }

    fun exportEnvelopesXlsx(items: List<ReceptionEnvelopeEntity>): Intent {
        val file = File(exportsDir(), "catalyst-amplop-resepsi.xlsx")
        val total = items.sumOf { it.amount }
        val replied = items.count { it.isReplied }
        val avg = if (items.isNotEmpty()) total / items.size else 0.0

        val summarySheet = XlsxWriter.Sheet(
            "Ringkasan",
            listOf(
                listOf(Cell.Text("CATALYST · REKAP AMPLOP MASUK RESEPSI", CellStyle.HEADER), Cell.Text(nowPrintedLabel(), CellStyle.HEADER)),
                emptyList(),
                listOf(Cell.Text("Total Pemberi"), Cell.Num(items.size.toDouble(), CellStyle.NUMBER_BOLD)),
                listOf(Cell.Text("Sudah Dibalas"), Cell.Num(replied.toDouble(), CellStyle.NUMBER_GREEN)),
                listOf(Cell.Text("Belum Dibalas"), Cell.Num((items.size - replied).toDouble(), CellStyle.NUMBER)),
                listOf(Cell.Text("Rata-rata Nominal"), Cell.Num(avg, CellStyle.NUMBER)),
                listOf(Cell.Text("Total Nominal Terkumpul", CellStyle.TOTAL_LABEL), Cell.Num(total, CellStyle.TOTAL_NUMBER))
            )
        )
        val rows = mutableListOf<List<Cell>>(
            listOf(
                Cell.Text("No", CellStyle.HEADER),
                Cell.Text("Nama Tamu", CellStyle.HEADER),
                Cell.Text("Alamat", CellStyle.HEADER),
                Cell.Text("Nominal (Rp)", CellStyle.HEADER),
                Cell.Text("Status Balas", CellStyle.HEADER),
                Cell.Text("Tanggal", CellStyle.HEADER),
                Cell.Text("Catatan", CellStyle.HEADER)
            )
        )
        items.forEachIndexed { idx, e ->
            rows += listOf(
                Cell.Num((idx + 1).toDouble(), CellStyle.NUMBER),
                Cell.Text(e.personName),
                Cell.Text(e.address),
                Cell.Num(e.amount, CellStyle.NUMBER_GREEN),
                Cell.Text(if (e.isReplied) "Sudah" else "Belum"),
                Cell.Text(e.tanggal),
                Cell.Text(e.catatan)
            )
        }
        if (items.isNotEmpty()) {
            rows += listOf(
                Cell.Text("", CellStyle.TOTAL_LABEL),
                Cell.Text("GRAND TOTAL", CellStyle.TOTAL_LABEL),
                Cell.Text("${items.size} tamu", CellStyle.TOTAL_LABEL),
                Cell.Formula("SUM(D2:D${items.size + 1})", CellStyle.TOTAL_NUMBER),
                Cell.Text("$replied sudah balas", CellStyle.TOTAL_LABEL),
                Cell.Text("", CellStyle.TOTAL_LABEL),
                Cell.Text("", CellStyle.TOTAL_LABEL)
            )
        }
        FileOutputStream(file).use { XlsxWriter.write(listOf(summarySheet, XlsxWriter.Sheet("Amplop Masuk", rows, freezeTopRow = true)), it) }
        return shareIntent(file, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "Rekap Excel Amplop Resepsi")
    }

    fun exportEnvelopesPdf(items: List<ReceptionEnvelopeEntity>, options: ExportOptions? = null): Intent {
        val file = File(exportsDir(), "catalyst-amplop-resepsi.pdf")
        val total = items.sumOf { it.amount }
        val repliedCount = items.count { it.isReplied }
        val avg = if (items.isNotEmpty()) total / items.size else 0.0
        val pct = if (items.isNotEmpty()) repliedCount * 100.0 / items.size else 0.0
        return renderReceptionBankingPdf(
            file = file,
            options = resolveOptions(options),
            shareTitle = "Rekap Amplop Resepsi",
            docPrefix = "RSP",
            title = "Rekap Amplop Masuk Resepsi",
            subtitle = "Buku tamu & status balas kondangan siap cetak",
            kpis = listOf(
                Triple("Jumlah Pemberi", "${items.size} Tamu", "Total tercatat"),
                Triple("Progress Balas", "$repliedCount Sudah", "${"%.1f".format(Locale.US, pct)}% terbalas"),
                Triple("Rata-rata Nominal", fmt(avg), "Per tamu"),
                Triple("Total Terkumpul", fmt(total), "Grand total")
            ),
            colRightHeader = "Nominal",
            grandTotalText = fmt(total),
            rows = items.map { e ->
                ReceptionPdfRow(
                    title = e.personName,
                    subtitle = e.address.ifBlank { "-" },
                    statusDone = e.isReplied,
                    statusLabel = if (e.isReplied) "Sudah" else "Belum",
                    rightValue = fmt(e.amount)
                )
            }
        )
    }

    fun exportGiftsCsv(items: List<ReceptionGiftEntity>): Intent {
        val file = File(exportsDir(), "catalyst-kasih-kado.csv")
        val total = items.sumOf { it.amount }
        file.bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("\uFEFF")
            w.write("CATALYST · REKAP KASIH KADO & KONDANGAN\n")
            w.write("Dicetak;${csv(nowPrintedLabel())}\n")
            w.write("Total Acara;${items.size}\n")
            w.write("Membalas Amplop Dulu;${items.count { it.isReply }}\n")
            w.write("Total Nominal;${total.toLong()}\n\n")
            w.write("No;NamaPenerima;Alamat;Acara;Jenis;Nominal;DetailKado;StatusBalas;Tanggal;Catatan\n")
            items.forEachIndexed { idx, g ->
                w.write(
                    listOf(
                        (idx + 1).toString(),
                        csv(g.recipientName),
                        csv(g.address),
                        csv(g.eventName),
                        csv(GiftType.label(g.giftType)),
                        g.amount.toLong().toString(),
                        csv(g.giftDetail),
                        csv(if (g.isReply) "Sudah (Balas)" else "Baru"),
                        csv(g.tanggal),
                        csv(g.catatan)
                    ).joinToString(";")
                )
                w.write("\n")
            }
        }
        return shareIntent(file, "text/csv", "Rekap Kasih Kado Resepsi")
    }

    fun exportGiftsXlsx(items: List<ReceptionGiftEntity>): Intent {
        val file = File(exportsDir(), "catalyst-kasih-kado.xlsx")
        val total = items.sumOf { it.amount }
        val replyCount = items.count { it.isReply }
        val summarySheet = XlsxWriter.Sheet(
            "Ringkasan",
            listOf(
                listOf(Cell.Text("CATALYST · REKAP KASIH KADO & KONDANGAN", CellStyle.HEADER), Cell.Text(nowPrintedLabel(), CellStyle.HEADER)),
                emptyList(),
                listOf(Cell.Text("Total Acara"), Cell.Num(items.size.toDouble(), CellStyle.NUMBER_BOLD)),
                listOf(Cell.Text("Balas Amplop Dulu"), Cell.Num(replyCount.toDouble(), CellStyle.NUMBER_GREEN)),
                listOf(Cell.Text("Total Nominal", CellStyle.TOTAL_LABEL), Cell.Num(total, CellStyle.TOTAL_NUMBER))
            )
        )
        val rows = mutableListOf<List<Cell>>(
            listOf(
                Cell.Text("No", CellStyle.HEADER),
                Cell.Text("Nama Penerima", CellStyle.HEADER),
                Cell.Text("Alamat", CellStyle.HEADER),
                Cell.Text("Acara", CellStyle.HEADER),
                Cell.Text("Nominal (Rp)", CellStyle.HEADER),
                Cell.Text("Detail Kado", CellStyle.HEADER),
                Cell.Text("Status", CellStyle.HEADER),
                Cell.Text("Tanggal", CellStyle.HEADER)
            )
        )
        items.forEachIndexed { idx, g ->
            rows += listOf(
                Cell.Num((idx + 1).toDouble(), CellStyle.NUMBER),
                Cell.Text(g.recipientName),
                Cell.Text(g.address),
                Cell.Text(g.eventName),
                Cell.Num(g.amount, CellStyle.NUMBER),
                Cell.Text(g.giftDetail),
                Cell.Text(if (g.isReply) "Balas" else "Baru"),
                Cell.Text(g.tanggal)
            )
        }
        FileOutputStream(file).use { XlsxWriter.write(listOf(summarySheet, XlsxWriter.Sheet("Kasih Kado", rows, freezeTopRow = true)), it) }
        return shareIntent(file, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "Rekap Excel Kasih Kado")
    }

    fun exportGiftsPdf(items: List<ReceptionGiftEntity>, options: ExportOptions? = null): Intent {
        val file = File(exportsDir(), "catalyst-kasih-kado.pdf")
        val total = items.sumOf { it.amount }
        val replyCount = items.count { it.isReply }
        val avg = if (items.isNotEmpty()) total / items.size else 0.0
        return renderReceptionBankingPdf(
            file = file,
            options = resolveOptions(options),
            shareTitle = "Rekap Kasih Kado Resepsi",
            docPrefix = "KDO",
            title = "Rekap Kasih Kado & Kondangan",
            subtitle = "Catatan pemberian amplop & kado keluar",
            kpis = listOf(
                Triple("Total Acara", "${items.size} Catatan", "Tercatat"),
                Triple("Balas Amplop", "$replyCount Acara", "Membalas tamu"),
                Triple("Rata-rata", fmt(avg), "Per acara"),
                Triple("Total Diberikan", fmt(total), "Grand total")
            ),
            colRightHeader = "Nominal / Kado",
            grandTotalText = fmt(total),
            rows = items.map { g ->
                val right = when {
                    g.amount > 0 && g.giftDetail.isNotBlank() -> "${fmt(g.amount)} + ${g.giftDetail}"
                    g.amount > 0 -> fmt(g.amount)
                    g.giftDetail.isNotBlank() -> g.giftDetail
                    else -> GiftType.label(g.giftType)
                }
                val sub = listOfNotNull(
                    g.address.takeIf { it.isNotBlank() },
                    g.eventName.takeIf { it.isNotBlank() }
                ).joinToString(" · ").ifBlank { "-" }
                ReceptionPdfRow(
                    title = g.recipientName,
                    subtitle = sub,
                    statusDone = g.isReply,
                    statusLabel = if (g.isReply) "Balas" else "Baru",
                    rightValue = right
                )
            }
        )
    }

    private data class ReceptionPdfRow(
        val title: String,
        val subtitle: String,
        val statusDone: Boolean,
        val statusLabel: String,
        val rightValue: String
    )

    private fun renderReceptionBankingPdf(
        file: File,
        options: ExportOptions,
        shareTitle: String,
        docPrefix: String,
        title: String,
        subtitle: String,
        kpis: List<Triple<String, String, String>>,
        colRightHeader: String,
        grandTotalText: String,
        rows: List<ReceptionPdfRow>
    ): Intent {
        val pal = ExportPdfTheme.resolve(options.themePaletteId, options.inkSaver)
        val docNo = ExportPdfTheme.formatDocNumber(docPrefix, SimpleDateFormat("yyyyMM", Locale.US).format(Date()))
        val rowH = 22f
        val estPages = if (options.summaryOnly || rows.isEmpty()) 1 else {
            val firstCap = ((bottomLimit - 210f) / rowH).toInt().coerceAtLeast(1)
            val rem = (rows.size - firstCap).coerceAtLeast(0)
            val nextCap = ((bottomLimit - 70f) / rowH).toInt().coerceAtLeast(1)
            1 + ceil(rem.toDouble() / nextCap.toDouble()).toInt()
        }
        val ctx = startPdf(pal, docNo, estPages)

        drawBankingHeader(
            ctx = ctx,
            brandTag = "CATALYST · BUKU TAMU",
            title = title,
            subtitle = subtitle,
            metaLines = listOf(
                "Dokumen" to docNo,
                "Jumlah Data" to "${rows.size} catatan",
                "Total" to grandTotalText
            )
        )

        drawKpiStrip(
            ctx,
            kpis.mapIndexed { idx, (lbl, v, sub) ->
                KpiCell(
                    label = lbl,
                    value = v,
                    sub = sub,
                    valueColor = when (idx) {
                        1 -> pal.green
                        3 -> pal.primary
                        else -> pal.ink
                    },
                    tinted = idx == 3
                )
            }
        )

        if (options.summaryOnly) {
            drawSummaryOnlyNotice(ctx, "Mode Ringkasan 1 Halaman", "Daftar ${rows.size} nama tamu disembunyikan sesuai pilihan cetak ringkas.")
        } else {
            val colNo = margin + 6f
            val colNama = margin + 30f
            val colAlamat = margin + 188f
            val colStatus = margin + 356f
            val colRight = pageWidth - margin - 6f

            fun drawHead(cont: Boolean) {
                val c = ctx.canvas
                c.drawText(if (cont) "DAFTAR TAMU (LANJUTAN)" else "DAFTAR TAMU (${rows.size})", margin, ctx.y + 9f, paint(ctx.pal.muted, 8.5f, bold = true))
                ctx.y += 16f
                val hRect = RectF(margin, ctx.y, pageWidth - margin, ctx.y + 20f)
                c.drawRect(hRect, fillPaint(ctx.pal.tableHeaderBg))
                c.drawLine(margin, hRect.top, pageWidth - margin, hRect.top, strokePaint(ctx.pal.border, 0.8f))
                c.drawLine(margin, hRect.bottom, pageWidth - margin, hRect.bottom, strokePaint(ctx.pal.border, 0.8f))
                val ty = ctx.y + 13f
                val pH = paint(ctx.pal.muted, 8f, bold = true)
                c.drawText("No", colNo, ty, pH)
                c.drawText("Nama", colNama, ty, pH)
                c.drawText("Alamat / Keterangan", colAlamat, ty, pH)
                c.drawText("Status", colStatus, ty, pH)
                c.drawText(colRightHeader, colRight, ty, paint(ctx.pal.muted, 8f, bold = true, align = Paint.Align.RIGHT))
                ctx.y += 22f
            }

            ensureSpace(ctx, 56f)
            drawHead(false)

            rows.forEachIndexed { idx, r ->
                ensureSpace(ctx, rowH) { drawHead(true) }
                val c = ctx.canvas
                val top = ctx.y
                c.drawText("${idx + 1}", colNo, top + 14f, paint(ctx.pal.muted, 8.2f))
                c.drawText(ellipsize(r.title, 25), colNama, top + 14f, paint(ctx.pal.ink, 8.6f, bold = true))
                c.drawText(ellipsize(r.subtitle, 26), colAlamat, top + 14f, paint(ctx.pal.muted, 8.2f))

                // Status badge
                val badgeBg = if (r.statusDone && !options.inkSaver) AndroidColor.rgb(236, 253, 245) else ctx.pal.tableHeaderBg
                val badgeFg = if (r.statusDone) ctx.pal.green else ctx.pal.muted
                val statusText = if (r.statusDone) "[v] ${r.statusLabel}" else "[ ] ${r.statusLabel}"
                val pSt = paint(badgeFg, 7.6f, bold = true)
                val bw = pSt.measureText(statusText) + 10f
                c.drawRoundRect(RectF(colStatus, top + 4f, colStatus + bw, top + 17.5f), 4f, 4f, fillPaint(badgeBg))
                c.drawText(statusText, colStatus + 5f, top + 13.5f, pSt)

                c.drawText(ellipsize(r.rightValue, 22), colRight, top + 14f, paint(ctx.pal.ink, 8.6f, bold = true, align = Paint.Align.RIGHT))
                c.drawLine(margin, top + rowH, pageWidth - margin, top + rowH, strokePaint(ctx.pal.border, 0.5f))
                ctx.y = top + rowH
            }

            // Grand Total Row
            ensureSpace(ctx, 28f)
            val totRect = RectF(margin, ctx.y, pageWidth - margin, ctx.y + 24f)
            ctx.canvas.drawRect(totRect, fillPaint(ctx.pal.tableHeaderBg))
            ctx.canvas.drawLine(margin, totRect.top, pageWidth - margin, totRect.top, strokePaint(ctx.pal.ink, 1f))
            ctx.canvas.drawText("GRAND TOTAL (${rows.size} catatan)", colStatus - 10f, totRect.top + 15.5f, paint(ctx.pal.ink, 8.8f, bold = true, align = Paint.Align.RIGHT))
            ctx.canvas.drawText(grandTotalText, colRight, totRect.top + 15.5f, paint(ctx.pal.primary, 9.5f, bold = true, align = Paint.Align.RIGHT))
            ctx.y = totRect.bottom + 8f
        }

        finishPdf(ctx, file)
        return shareIntent(file, "application/pdf", shareTitle)
    }

    // ---------------------------------------------------------------- LAPORAN BISNIS (CSV, XLSX, PDF)

    fun exportBusinessCsv(
        summary: BusinessPnlSummary,
        monthTransactions: List<BusinessTransactionEntity>
    ): Intent {
        val file = File(exportsDir(), "catalyst-bisnis-${summary.ym}.csv")
        file.bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("\uFEFF")
            w.write("CATALYST MODE BISNIS · LAPORAN LABA RUGI;${csv(summary.monthLabel)}\n")
            w.write("No. Dokumen;${ExportPdfTheme.formatDocNumber("BIZ", summary.ym)}\n")
            w.write("Dicetak;${csv(nowPrintedLabel())}\n\n")
            w.write("RINGKASAN LABA RUGI\n")
            w.write("Omzet Penjualan;${summary.omzet.toLong()}\n")
            w.write("Bahan Baku / HPP;${summary.hpp.toLong()}\n")
            w.write("Laba Kotor;${summary.labaKotor.toLong()}\n")
            w.write("Biaya Operasional;${summary.biayaOperasional.toLong()}\n")
            w.write("Total Biaya Usaha;${summary.totalBiaya.toLong()}\n")
            w.write("Laba Bersih;${summary.labaBersih.toLong()}\n")
            w.write("Margin Laba (%);${"%.1f".format(Locale.US, summary.marginPct)}%\n")
            w.write("Modal Masuk;${summary.modalMasuk.toLong()}\n")
            w.write("Tarik Prive;${summary.tarikPrive.toLong()}\n")
            w.write("Arus Kas Bersih Bulan Ini;${summary.arusKasBersihBulanIni.toLong()}\n")
            w.write("Total Saldo Kas Usaha;${summary.totalSaldoKasUsaha.toLong()}\n\n")

            if (summary.cashBalances.isNotEmpty()) {
                w.write("SALDO KAS USAHA PER AKUN\n")
                w.write("Akun Kas;Saldo\n")
                summary.cashBalances.forEach { cb ->
                    w.write("${csv(cb.akunKas)};${cb.balance.toLong()}\n")
                }
                w.write("\n")
            }

            w.write("DAFTAR TRANSAKSI BISNIS\n")
            w.write("Tanggal;Jam;Jenis;Kategori;Deskripsi;Pelanggan/Supplier;Akun Kas;Jumlah\n")
            monthTransactions
                .sortedWith(compareBy({ it.tanggal }, { it.jam }))
                .forEach { t ->
                    w.write(
                        listOf(
                            csv(t.tanggal),
                            csv(t.jam.take(5)),
                            csv(t.txType.label),
                            csv(t.kategori),
                            csv(t.deskripsi),
                            csv(t.pihak),
                            csv(t.akunKas),
                            t.jumlah.toLong().toString()
                        ).joinToString(";")
                    )
                    w.write("\n")
                }
        }
        return shareIntent(file, "text/csv", "Laporan Bisnis ${summary.monthLabel}")
    }

    fun exportBusinessXlsx(
        summary: BusinessPnlSummary,
        monthTransactions: List<BusinessTransactionEntity>
    ): Intent {
        val file = File(exportsDir(), "catalyst-bisnis-${summary.ym}.xlsx")
        val docNo = ExportPdfTheme.formatDocNumber("BIZ", summary.ym)

        val pnlSheet = XlsxWriter.Sheet(
            "Laba Rugi",
            listOf(
                listOf(Cell.Text("CATALYST MODE BISNIS · LAPORAN LABA RUGI", CellStyle.HEADER), Cell.Text(summary.monthLabel, CellStyle.HEADER), Cell.Text(docNo, CellStyle.HEADER)),
                listOf(Cell.Text("Dicetak", CellStyle.BOLD), Cell.Text(nowPrintedLabel()), Cell.Text("")),
                emptyList(),
                listOf(Cell.Text("I. Struktur Laba Rugi", CellStyle.SECTION), Cell.Text("Jumlah (Rp)", CellStyle.SECTION), Cell.Text("Catatan", CellStyle.SECTION)),
                listOf(Cell.Text("Pendapatan / Omzet Penjualan", CellStyle.BOLD), Cell.Num(summary.omzet, CellStyle.NUMBER_GREEN), Cell.Text("")),
                listOf(Cell.Text("(-) Harga Pokok Penjualan (HPP)"), Cell.Num(summary.hpp, CellStyle.NUMBER_RED), Cell.Text("Bahan baku & modal barang")),
                listOf(Cell.Text("= Laba Kotor", CellStyle.BOLD), Cell.Formula("B5-B6", CellStyle.NUMBER_BOLD), Cell.Text("Omzet - HPP")),
                listOf(Cell.Text("(-) Biaya Operasional"), Cell.Num(summary.biayaOperasional, CellStyle.NUMBER_RED), Cell.Text("Operasional usaha")),
                listOf(Cell.Text("= LABA BERSIH", CellStyle.TOTAL_LABEL), Cell.Formula("B7-B8", CellStyle.TOTAL_NUMBER), Cell.Text("Margin ${"%.1f".format(Locale.US, summary.marginPct)}%", CellStyle.TOTAL_LABEL)),
                emptyList(),
                listOf(Cell.Text("II. Arus Kas & Posisi Kas Usaha", CellStyle.SECTION), Cell.Text("Jumlah (Rp)", CellStyle.SECTION), Cell.Text("", CellStyle.SECTION)),
                listOf(Cell.Text("(+) Modal Masuk"), Cell.Num(summary.modalMasuk, CellStyle.NUMBER_GREEN), Cell.Text("")),
                listOf(Cell.Text("(-) Tarik Prive"), Cell.Num(summary.tarikPrive, CellStyle.NUMBER_RED), Cell.Text("")),
                listOf(Cell.Text("= Arus Kas Bersih Bulan Ini", CellStyle.BOLD), Cell.Num(summary.arusKasBersihBulanIni, CellStyle.NUMBER_BOLD), Cell.Text("")),
                listOf(Cell.Text("Total Saldo Kas Usaha Saat Ini", CellStyle.TOTAL_LABEL), Cell.Num(summary.totalSaldoKasUsaha, CellStyle.TOTAL_NUMBER), Cell.Text("", CellStyle.TOTAL_LABEL))
            )
        )

        val txRows = mutableListOf<List<Cell>>(
            listOf(
                Cell.Text("Tanggal", CellStyle.HEADER),
                Cell.Text("Jam", CellStyle.HEADER),
                Cell.Text("Jenis", CellStyle.HEADER),
                Cell.Text("Kategori", CellStyle.HEADER),
                Cell.Text("Deskripsi", CellStyle.HEADER),
                Cell.Text("Pihak", CellStyle.HEADER),
                Cell.Text("Akun Kas", CellStyle.HEADER),
                Cell.Text("Jumlah (Rp)", CellStyle.HEADER)
            )
        )
        monthTransactions
            .sortedWith(compareByDescending<BusinessTransactionEntity> { it.tanggal }.thenByDescending { it.jam })
            .forEach { t ->
                val style = if (t.txType.cashSign > 0) CellStyle.NUMBER_GREEN else CellStyle.NUMBER_RED
                txRows += listOf(
                    Cell.Text(t.tanggal),
                    Cell.Text(t.jam.take(5)),
                    Cell.Text(t.txType.label),
                    Cell.Text(t.kategori),
                    Cell.Text(t.deskripsi),
                    Cell.Text(t.pihak),
                    Cell.Text(t.akunKas),
                    Cell.Num(t.jumlah * t.txType.cashSign, style)
                )
            }

        val kasRows = mutableListOf<List<Cell>>(
            listOf(Cell.Text("Akun Kas Usaha", CellStyle.HEADER), Cell.Text("Saldo Akhir (Rp)", CellStyle.HEADER))
        )
        summary.cashBalances.forEach { cb ->
            kasRows += listOf(Cell.Text(cb.akunKas), Cell.Num(cb.balance, CellStyle.NUMBER_BOLD))
        }

        FileOutputStream(file).use {
            XlsxWriter.write(
                listOf(
                    pnlSheet,
                    XlsxWriter.Sheet("Transaksi Bisnis", txRows, freezeTopRow = true),
                    XlsxWriter.Sheet("Kas Usaha", kasRows, freezeTopRow = true)
                ),
                it
            )
        }
        return shareIntent(
            file,
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "Laporan Excel Bisnis ${summary.monthLabel}"
        )
    }

    fun exportBusinessPdf(
        summary: BusinessPnlSummary,
        monthTransactions: List<BusinessTransactionEntity>,
        options: ExportOptions? = null
    ): Intent {
        val opts = resolveOptions(options)
        val pal = ExportPdfTheme.resolve(opts.themePaletteId, opts.inkSaver)
        val docNo = ExportPdfTheme.formatDocNumber("BIZ", summary.ym)
        val file = File(exportsDir(), "catalyst-bisnis-${summary.ym}.pdf")

        val sortedTx = monthTransactions.sortedWith(
            compareByDescending<BusinessTransactionEntity> { it.tanggal }.thenByDescending { it.jam }
        )
        val rowH = 24f
        val estPages = if (opts.summaryOnly || sortedTx.isEmpty()) 1 else {
            val firstCap = ((bottomLimit - 420f) / rowH).toInt().coerceAtLeast(0)
            val rem = (sortedTx.size - firstCap).coerceAtLeast(0)
            val nextCap = ((bottomLimit - 70f) / rowH).toInt().coerceAtLeast(1)
            1 + ceil(rem.toDouble() / nextCap.toDouble()).toInt()
        }

        val ctx = startPdf(pal, docNo, estPages)

        drawBankingHeader(
            ctx = ctx,
            brandTag = "CATALYST · MODE BISNIS",
            title = "Laporan Laba Rugi & Arus Kas",
            subtitle = "Periode ${summary.monthLabel}  ·  Margin Laba ${"%.1f".format(Locale.US, summary.marginPct)}%",
            metaLines = listOf(
                "Periode" to summary.monthLabel,
                "No. Dokumen" to docNo,
                "Margin Laba" to "${"%.1f".format(Locale.US, summary.marginPct)}%"
            )
        )

        // I. Structured Income Statement Card
        ensureSpace(ctx, 152f)
        val pnlTop = ctx.y
        val pnlRows = listOf(
            Triple("Pendapatan / Omzet Penjualan", fmt(summary.omzet), pal.green),
            Triple("    (-) Harga Pokok Penjualan (HPP / Bahan Baku)", "(${fmt(summary.hpp)})", pal.red),
            Triple("= Laba Kotor (Gross Profit)", fmt(summary.labaKotor), pal.ink),
            Triple("    (-) Biaya Operasional Usaha", "(${fmt(summary.biayaOperasional)})", pal.red),
            Triple("= LABA BERSIH (MARGIN ${"%.1f".format(Locale.US, summary.marginPct)}%)", fmt(summary.labaBersih), if (summary.labaBersih >= 0) pal.green else pal.red)
        )
        val pnlHeaderH = 22f
        val pnlRowH = 22f
        val pnlTotalH = pnlHeaderH + pnlRows.size * pnlRowH + 4f
        val pnlRect = RectF(margin, pnlTop, pageWidth - margin, pnlTop + pnlTotalH)
        ctx.canvas.drawRoundRect(pnlRect, 9f, 9f, fillPaint(AndroidColor.WHITE))
        ctx.canvas.drawRect(margin, pnlTop, pageWidth - margin, pnlTop + pnlHeaderH, fillPaint(pal.tableHeaderBg))
        ctx.canvas.drawText("I. LAPORAN LABA RUGI (PROFIT & LOSS)", margin + 12f, pnlTop + 14.5f, paint(pal.muted, 8.2f, bold = true))

        var py = pnlTop + pnlHeaderH
        pnlRows.forEachIndexed { idx, (lbl, vStr, col) ->
            val isGross = idx == 2
            val isNet = idx == 4
            if (isGross) {
                ctx.canvas.drawRect(margin, py, pageWidth - margin, py + pnlRowH, fillPaint(AndroidColor.rgb(248, 250, 252)))
            } else if (isNet) {
                ctx.canvas.drawRect(margin, py, pageWidth - margin, py + pnlRowH + 4f, fillPaint(pal.softFill))
            }
            val textColor = if (isNet) pal.softInk else pal.ink
            ctx.canvas.drawText(lbl, margin + 12f, py + 14.5f, paint(textColor, if (isNet) 9.2f else 8.8f, bold = idx == 0 || isGross || isNet))
            ctx.canvas.drawText(vStr, pageWidth - margin - 12f, py + 14.5f, paint(col, if (isNet) 9.8f else 8.8f, bold = true, align = Paint.Align.RIGHT))
            if (!isNet) {
                ctx.canvas.drawLine(margin, py + pnlRowH, pageWidth - margin, py + pnlRowH, strokePaint(pal.border, 0.5f))
            }
            py += pnlRowH
        }
        ctx.canvas.drawRoundRect(pnlRect, 9f, 9f, strokePaint(pal.border, 0.85f))
        ctx.y = pnlRect.bottom + 14f

        // Cashflow Bridge 4-column Strip
        drawKpiStrip(
            ctx,
            listOf(
                KpiCell("(+) Modal Masuk", fmt(summary.modalMasuk), "Setoran modal", pal.ink),
                KpiCell("(-) Tarik Prive", fmt(summary.tarikPrive), "Penarikan owner", pal.muted),
                KpiCell("Arus Kas Bulan Ini", fmtSigned(summary.arusKasBersihBulanIni), "Net cashflow", if (summary.arusKasBersihBulanIni >= 0) pal.green else pal.red),
                KpiCell("Saldo Kas Usaha", fmt(summary.totalSaldoKasUsaha), "${summary.cashBalances.size} akun kas", pal.primary, tinted = true)
            )
        )

        if (opts.summaryOnly) {
            drawSummaryOnlyNotice(ctx, "Mode Ringkasan Laba Rugi 1 Halaman", "Daftar ${sortedTx.size} transaksi bisnis disembunyikan untuk presentasi ringkas.")
        } else {
            val colTgl = margin + 6f
            val colJenis = margin + 74f
            val colKet = margin + 150f
            val colKas = margin + 350f
            val colJml = pageWidth - margin - 6f

            fun drawBizHead(cont: Boolean) {
                val c = ctx.canvas
                c.drawText(if (cont) "II. JURNAL TRANSAKSI BISNIS (LANJUTAN)" else "II. JURNAL TRANSAKSI BISNIS (${sortedTx.size})", margin, ctx.y + 9f, paint(pal.muted, 8.5f, bold = true))
                ctx.y += 16f
                val hRect = RectF(margin, ctx.y, pageWidth - margin, ctx.y + 20f)
                c.drawRect(hRect, fillPaint(pal.tableHeaderBg))
                c.drawLine(margin, hRect.top, pageWidth - margin, hRect.top, strokePaint(pal.border, 0.8f))
                c.drawLine(margin, hRect.bottom, pageWidth - margin, hRect.bottom, strokePaint(pal.border, 0.8f))
                val ty = ctx.y + 13f
                val pH = paint(pal.muted, 8f, bold = true)
                c.drawText("Tanggal", colTgl, ty, pH)
                c.drawText("Jenis", colJenis, ty, pH)
                c.drawText("Keterangan & Pihak", colKet, ty, pH)
                c.drawText("Akun Kas", colKas, ty, pH)
                c.drawText("Jumlah", colJml, ty, paint(pal.muted, 8f, bold = true, align = Paint.Align.RIGHT))
                ctx.y += 22f
            }

            ensureSpace(ctx, 56f)
            drawBizHead(false)

            if (sortedTx.isEmpty()) {
                ctx.canvas.drawText("Belum ada transaksi bisnis di bulan ini.", margin + 6f, ctx.y + 14f, paint(pal.muted, 9f))
                ctx.y += 24f
            } else {
                sortedTx.forEach { t ->
                    ensureSpace(ctx, rowH) { drawBizHead(true) }
                    val c = ctx.canvas
                    val top = ctx.y
                    val sign = if (t.txType.cashSign > 0) "+ " else "- "
                    val amtCol = when (t.txType) {
                        BusinessTxType.PENJUALAN -> pal.green
                        BusinessTxType.BIAYA -> pal.red
                        BusinessTxType.MODAL -> pal.primary
                        BusinessTxType.PRIVE -> pal.muted
                    }
                    val note = listOf(t.kategori, t.deskripsi.ifBlank { t.pihak }).filter { it.isNotBlank() }.joinToString(" · ")
                    c.drawText(t.tanggal.takeLast(5).replace("-", "/"), colTgl, top + 14f, paint(pal.ink, 8.2f, bold = true))
                    c.drawText(ellipsize(t.txType.shortLabel, 12), colJenis, top + 14f, paint(pal.ink, 8.2f, bold = true))
                    c.drawText(ellipsize(note.ifBlank { "-" }, 34), colKet, top + 14f, paint(pal.muted, 8.2f))
                    c.drawText(ellipsize(t.akunKas.ifBlank { "-" }, 13), colKas, top + 14f, paint(pal.muted, 8.2f))
                    c.drawText(sign + fmt(t.jumlah), colJml, top + 14f, paint(amtCol, 8.5f, bold = true, align = Paint.Align.RIGHT))
                    c.drawLine(margin, top + rowH, pageWidth - margin, top + rowH, strokePaint(pal.border, 0.5f))
                    ctx.y = top + rowH
                }
            }
        }

        finishPdf(ctx, file)
        return shareIntent(file, "application/pdf", "Laporan Bisnis ${summary.monthLabel}")
    }

    // ---------------------------------------------------------------- Helpers

    private fun deriveCategories(state: StatsState): List<CategorySlice> {
        if (state.categoryBreakdown.isNotEmpty()) return state.categoryBreakdown
        val expenses = state.transactions.filter { !it.tipe.equals("Pemasukan", true) }
        val total = expenses.sumOf { it.jumlah }.takeIf { it > 0.0 } ?: return emptyList()
        return expenses.groupBy { it.kategori.ifBlank { "Lainnya" } }
            .map { (name, list) ->
                val sum = list.sumOf { it.jumlah }
                CategorySlice(
                    name = name,
                    amount = sum,
                    color = androidx.compose.ui.graphics.Color.Unspecified,
                    percent = (sum / total).toFloat()
                )
            }
            .sortedByDescending { it.amount }
    }

    private fun deriveWallets(state: StatsState): List<WalletStat> {
        if (state.walletBreakdown.isNotEmpty()) return state.walletBreakdown
        if (state.transactions.isEmpty()) return emptyList()
        val totalExp = state.transactions.filter { !it.tipe.equals("Pemasukan", true) }.sumOf { it.jumlah }.coerceAtLeast(1.0)
        return state.transactions.groupBy { it.akun.ifBlank { "Lainnya" } }
            .map { (akun, list) ->
                val inc = list.filter { it.tipe.equals("Pemasukan", true) }.sumOf { it.jumlah }
                val exp = list.filter { !it.tipe.equals("Pemasukan", true) }.sumOf { it.jumlah }
                WalletStat(
                    akun = akun,
                    expense = exp,
                    income = inc,
                    txCount = list.size,
                    expensePercent = (exp / totalExp).toFloat()
                )
            }
            .sortedByDescending { it.income + it.expense }
    }

    private fun ellipsize(s: String, max: Int): String =
        if (s.length <= max) s else s.take(max - 1) + "…"

    private fun shareIntent(file: File, mime: String, subject: String): Intent {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, "$subject - Catalyst")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(intent, "Bagikan $subject")
    }

    private fun csv(s: String): String {
        if (s.contains(';') || s.contains(',') || s.contains('"') || s.contains('\n')) {
            return "\"" + s.replace("\"", "\"\"") + "\""
        }
        return s
    }
}
