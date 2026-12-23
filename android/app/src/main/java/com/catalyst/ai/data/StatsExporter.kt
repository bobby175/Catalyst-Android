package com.catalyst.ai.data

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.catalyst.ai.ui.StatsState
import com.catalyst.ai.util.BusinessPnlSummary
import java.io.File
import java.io.FileOutputStream

class StatsExporter(private val context: Context) {

    /** Format rupiah manual (hindari non-breaking space yang jadi kotak di PDF). */
    private fun fmt(v: Double): String {
        val sign = if (v < 0) "-" else ""
        val abs = kotlin.math.abs(v).toLong()
        val grouped = "%,d".format(abs).replace(",", ".")
        return "Rp $sign$grouped"
    }

    // ---------------------------------------------------------------- CSV

    /** Generate CSV (Excel-compatible) untuk transaksi bulan ini. */
    fun exportCsv(state: StatsState): Intent {
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(cacheDir, "catalyst-${state.ym}.csv")
        file.bufferedWriter(Charsets.UTF_8).use { w ->
            // BOM agar Excel auto-detect UTF-8
            w.write("\uFEFF")
            w.write("Laporan Keuangan - ${state.monthLabel}\n")
            w.write("\n")
            w.write("Tanggal;Jam;Tipe;Kategori;Akun;Merchant;Catatan;Pemasukan;Pengeluaran\n")
            state.transactions
                .sortedWith(compareBy({ it.tanggal }, { it.jam }))
                .forEach { t ->
                    val isIncome = t.tipe.equals("Pemasukan", true)
                    val income = if (isIncome) t.jumlah.toLong().toString() else ""
                    val expense = if (!isIncome) t.jumlah.toLong().toString() else ""
                    w.write(
                        listOf(
                            csv(t.tanggal),
                            csv(t.jam),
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
            w.write("\n")
            w.write("RINGKASAN\n")
            w.write("Total Pemasukan;;;;;;;${state.totalIncome.toLong()};\n")
            w.write("Total Pengeluaran;;;;;;;;${state.totalExpense.toLong()}\n")
            w.write("Selisih (Saldo Bulan Ini);${(state.totalIncome - state.totalExpense).toLong()}\n")
            w.write("Rata-rata Pengeluaran Harian;${state.avgDaily.toLong()}\n")
            w.write("Total Transaksi;${state.totalTransactions}\n")
            if (state.categoryBreakdown.isNotEmpty()) {
                w.write("\n")
                w.write("TOP KATEGORI PENGELUARAN\n")
                w.write("Kategori;Jumlah;Persentase\n")
                state.categoryBreakdown.forEach { s ->
                    w.write("${csv(s.name)};${s.amount.toLong()};${(s.percent * 100).toInt()}%\n")
                }
            }
        }
        // Pakai mime generik agar muncul WhatsApp/Drive/Email di chooser
        return shareIntent(file, "text/csv", "Laporan ${state.monthLabel}")
    }

    // ---------------------------------------------------------------- PDF

    private val pageWidth = 595   // A4 portrait @ 72 dpi
    private val pageHeight = 842
    private val margin = 42f

    private data class PdfCtx(
        val doc: PdfDocument,
        var page: PdfDocument.Page,
        var canvas: android.graphics.Canvas,
        var y: Float,
        var pageIndex: Int
    )

    // Palet
    // Mengikuti tema "Candy Pastel" aplikasi (berry → periwinkle, teks plum)
    private val cBrand = AndroidColor.rgb(201, 54, 122)
    private val cBrandEnd = AndroidColor.rgb(111, 91, 234)
    private val cSlate = AndroidColor.rgb(122, 92, 114)
    private val cInk = AndroidColor.rgb(61, 42, 63)
    private val cLine = AndroidColor.rgb(240, 220, 231)
    private val cGreen = AndroidColor.rgb(16, 185, 129)
    private val cRed = AndroidColor.rgb(244, 63, 94)
    private val cCardBg = AndroidColor.rgb(255, 244, 248)

    private val pTitle = Paint().apply { color = AndroidColor.WHITE; textSize = 22f; isFakeBoldText = true; isAntiAlias = true }
    private val pSub = Paint().apply { color = AndroidColor.argb(220, 255, 255, 255); textSize = 12f; isAntiAlias = true }
    private val pSection = Paint().apply { color = cBrand; textSize = 14f; isFakeBoldText = true; isAntiAlias = true }
    private val pLabel = Paint().apply { color = cSlate; textSize = 10f; isAntiAlias = true }
    private val pBody = Paint().apply { color = cInk; textSize = 11f; isAntiAlias = true }
    private val pBodyBold = Paint().apply { color = cInk; textSize = 11f; isFakeBoldText = true; isAntiAlias = true }
    private val pTable = Paint().apply { color = cInk; textSize = 9.5f; isAntiAlias = true }
    private val pRule = Paint().apply { color = cLine; strokeWidth = 1f; isAntiAlias = true }

    fun exportPdf(state: StatsState): Intent {
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(cacheDir, "catalyst-${state.ym}.pdf")

        val doc = PdfDocument()
        val first = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val ctx = PdfCtx(doc, first, first.canvas, margin, 1)

        drawHeaderBanner(ctx, state)
        drawSummaryCards(ctx, state)
        drawCategorySection(ctx, state)
        drawTransactionTable(ctx, state)
        drawFooter(ctx)

        doc.finishPage(ctx.page)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()

        return shareIntent(file, "application/pdf", "Laporan ${state.monthLabel}")
    }

    private fun newPage(ctx: PdfCtx) {
        ctx.doc.finishPage(ctx.page)
        ctx.pageIndex += 1
        ctx.page = ctx.doc.startPage(
            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, ctx.pageIndex).create()
        )
        ctx.canvas = ctx.page.canvas
        ctx.y = margin
    }

    private fun ensureSpace(ctx: PdfCtx, needed: Float) {
        if (ctx.y + needed > pageHeight - margin) newPage(ctx)
    }

    private fun drawHeaderBanner(ctx: PdfCtx, state: StatsState) {
        val c = ctx.canvas
        val h = 76f
        val rect = RectF(margin, margin, pageWidth - margin, margin + h)
        val bg = Paint().apply {
            isAntiAlias = true
            shader = android.graphics.LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                cBrand, cBrandEnd, android.graphics.Shader.TileMode.CLAMP
            )
        }
        c.drawRoundRect(rect, 16f, 16f, bg)
        c.drawText("Catalyst", margin + 18, margin + 30, pTitle)
        c.drawText("Laporan Keuangan - ${state.monthLabel}", margin + 18, margin + 52, pSub)
        ctx.y = margin + h + 18
    }

    private fun drawSummaryCards(ctx: PdfCtx, state: StatsState) {
        val c = ctx.canvas
        val gap = 12f
        val cardW = (pageWidth - 2 * margin - gap) / 2f
        val cardH = 52f

        data class Item(val label: String, val value: String, val color: Int)
        val items = listOf(
            Item("Pemasukan", fmt(state.totalIncome), cGreen),
            Item("Pengeluaran", fmt(state.totalExpense), cRed),
            Item("Saldo Bulan Ini", fmt(state.totalIncome - state.totalExpense), cBrand),
            Item("Total Transaksi", state.totalTransactions.toString(), cInk)
        )

        var i = 0
        while (i < items.size) {
            ensureSpace(ctx, cardH + gap)
            val rowTop = ctx.y
            for (col in 0..1) {
                val idx = i + col
                if (idx >= items.size) break
                val left = margin + col * (cardW + gap)
                val rect = RectF(left, rowTop, left + cardW, rowTop + cardH)
                c.drawRoundRect(rect, 12f, 12f, Paint().apply { color = cCardBg; isAntiAlias = true })
                // garis aksen kiri
                c.drawRoundRect(
                    RectF(left, rowTop, left + 5f, rowTop + cardH), 4f, 4f,
                    Paint().apply { color = items[idx].color; isAntiAlias = true }
                )
                c.drawText(items[idx].label, left + 16, rowTop + 20, pLabel)
                c.drawText(
                    items[idx].value, left + 16, rowTop + 40,
                    Paint().apply { color = items[idx].color; textSize = 14f; isFakeBoldText = true; isAntiAlias = true }
                )
            }
            ctx.y = rowTop + cardH + gap
            i += 2
        }
        ctx.y += 6
    }

    private fun drawCategorySection(ctx: PdfCtx, state: StatsState) {
        if (state.categoryBreakdown.isEmpty()) return
        val c = ctx.canvas
        ensureSpace(ctx, 40f)
        c.drawText("Top Kategori Pengeluaran", margin, ctx.y + 12, pSection)
        ctx.y += 24

        val barLeft = margin
        val barRight = pageWidth - margin
        val barFullW = barRight - barLeft
        state.categoryBreakdown.take(6).forEach { slice ->
            ensureSpace(ctx, 30f)
            c.drawText(slice.name, barLeft, ctx.y + 10, pBody)
            c.drawText(
                "${fmt(slice.amount)}  (${(slice.percent * 100).toInt()}%)",
                barRight - 170, ctx.y + 10, pBody.also { it.textAlign = Paint.Align.LEFT }
            )
            ctx.y += 16
            // track
            val trackTop = ctx.y
            c.drawRoundRect(
                RectF(barLeft, trackTop, barRight, trackTop + 6f), 3f, 3f,
                Paint().apply { color = cLine; isAntiAlias = true }
            )
            val fillW = (barFullW * slice.percent).coerceIn(0f, barFullW)
            if (fillW > 0f) {
                c.drawRoundRect(
                    RectF(barLeft, trackTop, barLeft + fillW, trackTop + 6f), 3f, 3f,
                    Paint().apply { color = cBrand; isAntiAlias = true }
                )
            }
            ctx.y += 16
        }
        ctx.y += 8
    }

    private fun drawTransactionTable(ctx: PdfCtx, state: StatsState) {
        val c = ctx.canvas
        ensureSpace(ctx, 48f)
        c.drawText("Daftar Transaksi", margin, ctx.y + 12, pSection)
        ctx.y += 24

        val colTanggal = margin
        val colKategori = margin + 110f
        val colAkun = margin + 215f
        val colMerchant = margin + 300f
        val colJumlah = pageWidth - margin

        fun header() {
            c.drawText("Tanggal", colTanggal, ctx.y + 10, pLabel)
            c.drawText("Kategori", colKategori, ctx.y + 10, pLabel)
            c.drawText("Akun", colAkun, ctx.y + 10, pLabel)
            c.drawText("Merchant", colMerchant, ctx.y + 10, pLabel)
            val pRight = Paint(pLabel).apply { textAlign = Paint.Align.RIGHT }
            c.drawText("Jumlah", colJumlah, ctx.y + 10, pRight)
            ctx.y += 16
            c.drawLine(margin, ctx.y, pageWidth - margin, ctx.y, pRule)
            ctx.y += 6
        }
        header()

        if (state.transactions.isEmpty()) {
            c.drawText("Belum ada transaksi pada periode ini.", margin, ctx.y + 12, pBody)
            ctx.y += 18
            return
        }

        state.transactions
            .sortedWith(compareByDescending<TransactionEntity> { it.tanggal }.thenByDescending { it.jam })
            .forEachIndexed { idx, t ->
                if (ctx.y > pageHeight - margin - 24) {
                    newPage(ctx)
                    header()
                }
                // zebra background
                if (idx % 2 == 1) {
                    c.drawRect(
                        margin - 4, ctx.y - 2, pageWidth - margin + 4, ctx.y + 14,
                        Paint().apply { color = cCardBg; isAntiAlias = true }
                    )
                }
                val isIncome = t.tipe.equals("Pemasukan", true)
                val tanda = if (isIncome) "+ " else "- "
                c.drawText("${t.tanggal} ${t.jam.take(5)}", colTanggal, ctx.y + 10, pTable)
                c.drawText(ellipsize(t.kategori, 14), colKategori, ctx.y + 10, pTable)
                c.drawText(ellipsize(t.akun, 11), colAkun, ctx.y + 10, pTable)
                c.drawText(ellipsize(t.merchant.ifBlank { "-" }, 22), colMerchant, ctx.y + 10, pTable)
                val pAmt = Paint(pTable).apply {
                    textAlign = Paint.Align.RIGHT
                    color = if (isIncome) cGreen else cRed
                    isFakeBoldText = true
                }
                c.drawText(tanda + fmt(t.jumlah), colJumlah, ctx.y + 10, pAmt)
                ctx.y += 16
            }
        ctx.y += 8
    }

    private fun drawFooter(ctx: PdfCtx) {
        val c = ctx.canvas
        val pFoot = Paint().apply { color = cSlate; textSize = 8f; isAntiAlias = true; textAlign = Paint.Align.CENTER }
        c.drawText(
            "Dibuat oleh aplikasi Catalyst",
            pageWidth / 2f, pageHeight - 24f, pFoot
        )
    }

    private fun ellipsize(s: String, max: Int): String =
        if (s.length <= max) s else s.take(max - 1) + "…"

    // ---------------------------------------------------------------- shared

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
        // Pakai pemisah ';' jadi escape ';' juga
        if (s.contains(';') || s.contains(',') || s.contains('"') || s.contains('\n')) {
            return "\"" + s.replace("\"", "\"\"") + "\""
        }
        return s
    }

    // ---------------------------------------------------------------- Amplop Resepsi CSV / PDF

    fun exportEnvelopesCsv(items: List<ReceptionEnvelopeEntity>): Intent {
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(cacheDir, "catalyst-amplop-resepsi.csv")
        val total = items.sumOf { it.amount }
        file.bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("\uFEFF")
            w.write("Rekap Amplop Resepsi - Catalyst\n")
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
                        csv(e.jam),
                        csv(e.catatan)
                    ).joinToString(";")
                )
                w.write("\n")
            }
        }
        return shareIntent(file, "text/csv", "Rekap Amplop Resepsi")
    }

    fun exportEnvelopesPdf(items: List<ReceptionEnvelopeEntity>): Intent {
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(cacheDir, "catalyst-amplop-resepsi.pdf")
        val total = items.sumOf { it.amount }
        val repliedCount = items.count { it.isReplied }
        return renderReceptionTablePdf(
            file = file,
            shareTitle = "Rekap Amplop Resepsi",
            bannerTitle = "Rekap Amplop Masuk",
            bannerSub = "${items.size} tamu ($repliedCount sudah dibalas) · Total ${fmt(total)}",
            col3Header = "Nominal",
            rows = items.map { e ->
                ReceptionPdfRow(
                    title = if (e.isReplied) "✓ ${e.personName}" else e.personName,
                    subtitle = e.address.ifBlank { "-" },
                    rightValue = fmt(e.amount),
                    highlightGreen = e.isReplied
                )
            }
        )
    }

    fun exportGiftsCsv(items: List<ReceptionGiftEntity>): Intent {
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(cacheDir, "catalyst-kasih-kado.csv")
        val total = items.sumOf { it.amount }
        file.bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("\uFEFF")
            w.write("Rekap Kasih Kado & Kondangan - Catalyst\n")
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

    fun exportGiftsPdf(items: List<ReceptionGiftEntity>): Intent {
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(cacheDir, "catalyst-kasih-kado.pdf")
        val total = items.sumOf { it.amount }
        val replyCount = items.count { it.isReply }
        return renderReceptionTablePdf(
            file = file,
            shareTitle = "Rekap Kasih Kado Resepsi",
            bannerTitle = "Rekap Kasih Kado & Kondangan",
            bannerSub = "${items.size} catatan ($replyCount balas amplop) · Total ${fmt(total)}",
            col3Header = "Nominal / Kado",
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
                    title = if (g.isReply) "✓ ${g.recipientName}" else g.recipientName,
                    subtitle = sub,
                    rightValue = right,
                    highlightGreen = g.isReply
                )
            }
        )
    }

    private data class ReceptionPdfRow(
        val title: String,
        val subtitle: String,
        val rightValue: String,
        val highlightGreen: Boolean
    )

    private fun renderReceptionTablePdf(
        file: File,
        shareTitle: String,
        bannerTitle: String,
        bannerSub: String,
        col3Header: String,
        rows: List<ReceptionPdfRow>
    ): Intent {
        val doc = PdfDocument()
        val first = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        var page = first
        var c = first.canvas
        var y = margin
        var pageIdx = 1

        fun drawBanner() {
            val banner = Paint().apply {
                shader = android.graphics.LinearGradient(
                    0f, 0f, pageWidth.toFloat(), 96f,
                    cBrand, cBrandEnd, android.graphics.Shader.TileMode.CLAMP
                )
                isAntiAlias = true
            }
            c.drawRect(0f, 0f, pageWidth.toFloat(), 96f, banner)
            c.drawText(bannerTitle, margin, 42f, pTitle)
            c.drawText(bannerSub, margin, 68f, pSub)
            y = 118f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 48f) {
                doc.finishPage(page)
                pageIdx += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIdx).create())
                c = page.canvas
                drawBanner()
            }
        }

        drawBanner()
        val colNo = margin
        val colNama = margin + 26f
        val colAlamat = margin + 185f
        val colRight = pageWidth - margin
        c.drawText("No", colNo, y, pBodyBold)
        c.drawText("Nama", colNama, y, pBodyBold)
        c.drawText("Alamat / Keterangan", colAlamat, y, pBodyBold)
        c.drawText(col3Header, colRight, y, Paint(pBodyBold).apply { textAlign = Paint.Align.RIGHT })
        y += 8f
        c.drawLine(margin, y, pageWidth - margin, y, pRule)
        y += 14f

        rows.forEachIndexed { idx, r ->
            ensureSpace(22f)
            if (idx % 2 == 1) {
                c.drawRect(
                    margin - 4, y - 10, pageWidth - margin + 4, y + 8,
                    Paint().apply { color = cCardBg; isAntiAlias = true }
                )
            }
            c.drawText("${idx + 1}.", colNo, y, pTable)
            c.drawText(ellipsize(r.title, 24), colNama, y, pTable)
            c.drawText(ellipsize(r.subtitle, 28), colAlamat, y, pTable)
            val pAmt = Paint(pTable).apply {
                textAlign = Paint.Align.RIGHT
                color = if (r.highlightGreen) cGreen else cInk
                isFakeBoldText = true
            }
            c.drawText(ellipsize(r.rightValue, 24), colRight, y, pAmt)
            y += 18f
        }

        val pFoot = Paint().apply { color = cSlate; textSize = 8f; isAntiAlias = true; textAlign = Paint.Align.CENTER }
        c.drawText("Dibuat oleh aplikasi Catalyst", pageWidth / 2f, pageHeight - 24f, pFoot)
        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return shareIntent(file, "application/pdf", shareTitle)
    }

    // ---------------------------------------------------------------- Laporan Bisnis (Laba Rugi CSV / PDF)

    fun exportBusinessCsv(
        summary: BusinessPnlSummary,
        monthTransactions: List<BusinessTransactionEntity>
    ): Intent {
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(cacheDir, "catalyst-bisnis-${summary.ym}.csv")
        file.bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("\uFEFF")
            w.write("Laporan Laba Rugi Bisnis - ${summary.monthLabel}\n\n")
            w.write("RINGKASAN LABA RUGI\n")
            w.write("Omzet Penjualan;${summary.omzet.toLong()}\n")
            w.write("Bahan Baku / HPP;${summary.hpp.toLong()}\n")
            w.write("Laba Kotor;${summary.labaKotor.toLong()}\n")
            w.write("Biaya Operasional;${summary.biayaOperasional.toLong()}\n")
            w.write("Total Biaya Usaha;${summary.totalBiaya.toLong()}\n")
            w.write("Laba Bersih;${summary.labaBersih.toLong()}\n")
            w.write("Margin Laba (%);${"%.1f".format(summary.marginPct)}%\n")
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
                            csv(t.jam),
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

    fun exportBusinessPdf(
        summary: BusinessPnlSummary,
        monthTransactions: List<BusinessTransactionEntity>
    ): Intent {
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(cacheDir, "catalyst-bisnis-${summary.ym}.pdf")
        val doc = PdfDocument()
        val first = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val ctx = PdfCtx(doc, first, first.canvas, margin, 1)

        // Banner
        val h = 76f
        val rect = RectF(margin, margin, pageWidth - margin, margin + h)
        val bg = Paint().apply {
            isAntiAlias = true
            shader = android.graphics.LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                cBrand, cBrandEnd, android.graphics.Shader.TileMode.CLAMP
            )
        }
        ctx.canvas.drawRoundRect(rect, 16f, 16f, bg)
        ctx.canvas.drawText("Laporan Laba Rugi Bisnis", margin + 18, margin + 30, pTitle)
        ctx.canvas.drawText("Catalyst Mode Bisnis · ${summary.monthLabel}", margin + 18, margin + 52, pSub)
        ctx.y = margin + h + 18

        // 4 Summary cards
        val gap = 12f
        val cardW = (pageWidth - 2 * margin - gap) / 2f
        val cardH = 52f
        val items = listOf(
            Triple("Omzet Penjualan", fmt(summary.omzet), cGreen),
            Triple("Total Biaya Usaha", fmt(summary.totalBiaya), cRed),
            Triple("Laba Bersih (${"%.1f".format(summary.marginPct)}%)", fmt(summary.labaBersih), if (summary.labaBersih >= 0) cGreen else cRed),
            Triple("Total Saldo Kas Usaha", fmt(summary.totalSaldoKasUsaha), cBrand)
        )
        var i = 0
        while (i < items.size) {
            ensureSpace(ctx, cardH + gap)
            val rowTop = ctx.y
            for (col in 0..1) {
                val idx = i + col
                if (idx >= items.size) break
                val (lbl, value, color) = items[idx]
                val left = margin + col * (cardW + gap)
                ctx.canvas.drawRoundRect(RectF(left, rowTop, left + cardW, rowTop + cardH), 12f, 12f, Paint().apply { this.color = cCardBg; isAntiAlias = true })
                ctx.canvas.drawRoundRect(RectF(left, rowTop, left + 5f, rowTop + cardH), 4f, 4f, Paint().apply { this.color = color; isAntiAlias = true })
                ctx.canvas.drawText(lbl, left + 16, rowTop + 20, pLabel)
                ctx.canvas.drawText(value, left + 16, rowTop + 40, Paint().apply { this.color = color; textSize = 14f; isFakeBoldText = true; isAntiAlias = true })
            }
            ctx.y = rowTop + cardH + gap
            i += 2
        }
        ctx.y += 6

        // Laporan Laba Rugi terstruktur
        ensureSpace(ctx, 130f)
        ctx.canvas.drawText("Struktur Laba Rugi & Arus Kas", margin, ctx.y + 12, pSection)
        ctx.y += 24
        val pRight = Paint(pBodyBold).apply { textAlign = Paint.Align.RIGHT }
        val pnlRows = listOf(
            Triple("Omzet Penjualan", fmt(summary.omzet), cGreen),
            Triple("(-) Bahan Baku / HPP", fmt(-summary.hpp), cRed),
            Triple("= Laba Kotor", fmt(summary.labaKotor), cInk),
            Triple("(-) Biaya Operasional", fmt(-summary.biayaOperasional), cRed),
            Triple("= Laba Bersih Bulan Ini", fmt(summary.labaBersih), if (summary.labaBersih >= 0) cGreen else cRed),
            Triple("(+) Modal Masuk", fmt(summary.modalMasuk), cBrand),
            Triple("(-) Tarik Prive", fmt(-summary.tarikPrive), cSlate),
            Triple("= Arus Kas Bersih Bulan Ini", fmt(summary.arusKasBersihBulanIni), cInk)
        )
        pnlRows.forEach { (lbl, valStr, color) ->
            ensureSpace(ctx, 18f)
            val isTotal = lbl.startsWith("=")
            ctx.canvas.drawText(lbl, margin, ctx.y + 10, if (isTotal) pBodyBold else pBody)
            ctx.canvas.drawText(valStr, pageWidth - margin, ctx.y + 10, Paint(pRight).apply { this.color = color })
            ctx.y += 16
            if (isTotal) {
                ctx.canvas.drawLine(margin, ctx.y - 2, pageWidth - margin, ctx.y - 2, pRule)
                ctx.y += 4
            }
        }
        ctx.y += 8

        // Komposisi Biaya
        if (summary.expenseByCategory.isNotEmpty()) {
            ensureSpace(ctx, 40f)
            ctx.canvas.drawText("Komposisi Biaya per Kategori", margin, ctx.y + 12, pSection)
            ctx.y += 24
            val barFullW = pageWidth - 2 * margin
            summary.expenseByCategory.take(6).forEach { row ->
                ensureSpace(ctx, 28f)
                ctx.canvas.drawText(row.name, margin, ctx.y + 10, pBody)
                ctx.canvas.drawText("${fmt(row.amount)} (${(row.share * 100).toInt()}%)", pageWidth - margin, ctx.y + 10, Paint(pBody).apply { textAlign = Paint.Align.RIGHT })
                ctx.y += 15
                ctx.canvas.drawRoundRect(RectF(margin, ctx.y, pageWidth - margin, ctx.y + 5f), 3f, 3f, Paint().apply { color = cLine; isAntiAlias = true })
                val fillW = (barFullW * row.share).coerceIn(0f, barFullW)
                if (fillW > 0f) {
                    ctx.canvas.drawRoundRect(RectF(margin, ctx.y, margin + fillW, ctx.y + 5f), 3f, 3f, Paint().apply { color = cRed; isAntiAlias = true })
                }
                ctx.y += 14
            }
            ctx.y += 6
        }

        // Tabel Transaksi Bisnis
        ensureSpace(ctx, 44f)
        ctx.canvas.drawText("Daftar Transaksi Bisnis (${monthTransactions.size})", margin, ctx.y + 12, pSection)
        ctx.y += 24
        val colTgl = margin
        val colJenis = margin + 96f
        val colKet = margin + 170f
        val colAkun = margin + 330f
        val colJml = pageWidth - margin

        fun drawTableHead() {
            ctx.canvas.drawText("Tanggal", colTgl, ctx.y + 10, pLabel)
            ctx.canvas.drawText("Jenis", colJenis, ctx.y + 10, pLabel)
            ctx.canvas.drawText("Kategori / Catatan", colKet, ctx.y + 10, pLabel)
            ctx.canvas.drawText("Kas", colAkun, ctx.y + 10, pLabel)
            ctx.canvas.drawText("Jumlah", colJml, ctx.y + 10, Paint(pLabel).apply { textAlign = Paint.Align.RIGHT })
            ctx.y += 16
            ctx.canvas.drawLine(margin, ctx.y, pageWidth - margin, ctx.y, pRule)
            ctx.y += 6
        }
        drawTableHead()

        if (monthTransactions.isEmpty()) {
            ctx.canvas.drawText("Belum ada transaksi bisnis di bulan ini.", margin, ctx.y + 10, pBody)
            ctx.y += 18
        } else {
            monthTransactions
                .sortedWith(compareByDescending<BusinessTransactionEntity> { it.tanggal }.thenByDescending { it.jam })
                .forEachIndexed { idx, t ->
                    if (ctx.y > pageHeight - margin - 24) {
                        newPage(ctx)
                        drawTableHead()
                    }
                    if (idx % 2 == 1) {
                        ctx.canvas.drawRect(margin - 4, ctx.y - 2, pageWidth - margin + 4, ctx.y + 14, Paint().apply { color = cCardBg; isAntiAlias = true })
                    }
                    val sign = if (t.txType.cashSign > 0) "+ " else "- "
                    val amtColor = when (t.txType) {
                        BusinessTxType.PENJUALAN -> cGreen
                        BusinessTxType.BIAYA -> cRed
                        BusinessTxType.MODAL -> cBrandEnd
                        BusinessTxType.PRIVE -> cBrand
                    }
                    val note = listOf(t.kategori, t.deskripsi.ifBlank { t.pihak }).filter { it.isNotBlank() }.joinToString(" · ")
                    ctx.canvas.drawText("${t.tanggal} ${t.jam.take(5)}", colTgl, ctx.y + 10, pTable)
                    ctx.canvas.drawText(ellipsize(t.txType.shortLabel, 11), colJenis, ctx.y + 10, pTable)
                    ctx.canvas.drawText(ellipsize(note, 26), colKet, ctx.y + 10, pTable)
                    ctx.canvas.drawText(ellipsize(t.akunKas, 14), colAkun, ctx.y + 10, pTable)
                    ctx.canvas.drawText(
                        sign + fmt(t.jumlah),
                        colJml,
                        ctx.y + 10,
                        Paint(pTable).apply { textAlign = Paint.Align.RIGHT; color = amtColor; isFakeBoldText = true }
                    )
                    ctx.y += 16
                }
        }

        drawFooter(ctx)
        doc.finishPage(ctx.page)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return shareIntent(file, "application/pdf", "Laporan Bisnis ${summary.monthLabel}")
    }
}
