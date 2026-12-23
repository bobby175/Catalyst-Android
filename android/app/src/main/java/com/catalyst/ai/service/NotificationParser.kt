package com.catalyst.ai.service

import android.util.Log
import com.catalyst.ai.data.TransactionType

/**
 * Parser teks transaksi (bukti transfer / SMS bank yang ditempel atau dibagikan user).
 * Mendeteksi jumlah uang, tipe transaksi (masuk/keluar), kategori, dan merchant.
 * Aplikasi tidak lagi membaca notifikasi aplikasi lain; parser ini hanya dipakai
 * lewat [ScreenTextExtractor] untuk teks yang diberikan user sendiri.
 */
object NotificationParser {

    private const val TAG = "NotifParser"

    // ============================== Regex pattern uang ==============================

    /**
     * Mendeteksi format:
     * - Rp 1.000.000
     * - Rp1.000.000
     * - Rp1,000,000
     * - Rp 1.000.000,00
     * - IDR 1.000.000
     * - Rp. 1.000.000
     * - 1.000.000 (tanpa prefix, fallback)
     */
    private val AMOUNT_PATTERNS = listOf(
        // Rp / IDR dengan separator titik dan/atau koma
        Regex("""(?:Rp\.?\s*|IDR\s*)([\d.,]+)""", RegexOption.IGNORE_CASE),
        // Angka besar tanpa prefix — fallback (≥ 4 digit dengan separator)
        Regex("""(\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{1,2})?)"""),
        // Angka plain besar tanpa separator (fallback terakhir)
        Regex("""(\d{4,})""")
    )

    // ============================== Keyword tipe transaksi ==============================

    /** Keyword yang menandakan uang masuk (PEMASUKAN). */
    private val INCOME_KEYWORDS = listOf(
        "masuk", "terima", "received", "credit", "cr",
        "transfer masuk", "dana masuk", "saldo masuk",
        "diterima", "incoming", "top up berhasil",
        "cashback", "refund", "pengembalian",
        "bonus", "hadiah", "reward"
    )

    /** Keyword yang menandakan uang keluar (PENGELUARAN). */
    private val EXPENSE_KEYWORDS = listOf(
        "keluar", "bayar", "payment", "debit", "db",
        "transfer keluar", "kirim", "sent",
        "pembelian", "pembelanjaan", "purchase",
        "tarik tunai", "withdraw", "penarikan",
        "berhasil dibayar", "pembayaran", "pay",
        "trx berhasil", "transaksi berhasil"
    )

    // ==================================================================================
    //  DETAIL PARSERS
    // ==================================================================================

    /**
     * Ekstrak jumlah uang dari teks notifikasi.
     * Return null jika tidak ditemukan.
     */
    fun parseAmount(text: String): Double? {
        if (text.isBlank()) return null
        for (pattern in AMOUNT_PATTERNS) {
            val match = pattern.find(text) ?: continue
            val raw = match.groupValues[1]
            val parsed = normalizeAmount(raw)
            if (parsed != null && parsed > 0) {
                Log.d(TAG, "parseAmount hit pattern=${pattern.pattern} raw=$raw -> $parsed")
                return parsed
            }
        }
        Log.d(TAG, "parseAmount: tidak ditemukan jumlah di teks")
        return null
    }

    /**
     * Deteksi apakah transaksi pemasukan atau pengeluaran berdasarkan keyword.
     * Return null jika tidak dapat dideteksi.
     */
    fun detectTransactionType(text: String): TransactionType? {
        val lower = text.lowercase()

        // Cek income dulu (prioritas: keyword lebih spesifik)
        val hasIncome = INCOME_KEYWORDS.any { lower.contains(it) }
        val hasExpense = EXPENSE_KEYWORDS.any { lower.contains(it) }

        return when {
            hasIncome && !hasExpense -> TransactionType.PEMASUKAN
            hasExpense && !hasIncome -> TransactionType.PENGELUARAN
            hasIncome && hasExpense  -> {
                // Jika dua-duanya muncul, cari mana yang muncul duluan → konteks utama
                val incomeIdx = INCOME_KEYWORDS.mapNotNull {
                    val idx = lower.indexOf(it); if (idx >= 0) idx else null
                }.minOrNull() ?: Int.MAX_VALUE
                val expenseIdx = EXPENSE_KEYWORDS.mapNotNull {
                    val idx = lower.indexOf(it); if (idx >= 0) idx else null
                }.minOrNull() ?: Int.MAX_VALUE
                if (incomeIdx <= expenseIdx) TransactionType.PEMASUKAN
                else TransactionType.PENGELUARAN
            }
            else -> {
                Log.d(TAG, "detectTransactionType: tidak bisa menentukan tipe")
                null
            }
        }
    }

    /**
     * Tebak kategori berdasarkan keyword cerdas di teks notifikasi/bukti transfer.
     */
    fun detectCategory(text: String, type: TransactionType? = null): String {
        val category = CategoryClassifier.classify(text, type ?: TransactionType.PENGELUARAN)
        Log.d(TAG, "detectCategory: '$category'")
        return category
    }

    /**
     * Ekstrak nama merchant dari judul dan teks notifikasi.
     * Prioritas: judul notifikasi → keyword di teks → fallback.
     */
    fun extractMerchant(title: String, text: String): String {
        // Biasanya title notifikasi bank = nama app bank, jadi kurang berguna.
        // Coba cari merchant dari teks (contoh: "Pembayaran ke TOKOPEDIA berhasil")
        val merchantFromText = MERCHANT_REGEX.find(text)?.groupValues?.getOrNull(1)?.trim()
        if (!merchantFromText.isNullOrBlank() && merchantFromText.length > 1) {
            Log.d(TAG, "extractMerchant dari teks: $merchantFromText")
            return merchantFromText.take(50)
        }

        // Jika title bukan generic bank name, gunakan title
        val genericTitles = setOf(
            "bca", "bri", "bni", "mandiri", "dana", "gopay", "ovo",
            "shopeepay", "gojek", "shopee", "bank jago", "seabank",
            "cimb niaga", "octo mobile", "livin", "blu", "brimo",
            "notification", "notifikasi", "transaksi"
        )
        val lowerTitle = title.lowercase().trim()
        if (lowerTitle.isNotBlank() && genericTitles.none { lowerTitle.contains(it) }) {
            Log.d(TAG, "extractMerchant dari title: $title")
            return title.take(50)
        }

        return ""
    }

    // ==================================================================================
    //  PRIVATE HELPERS
    // ==================================================================================

    /** Regex untuk menangkap merchant dari teks notifikasi umum. */
    private val MERCHANT_REGEX = Regex(
        """(?:(?:ke|di|dari|at|to|from|merchant)\s+)([A-Z][A-Za-z0-9 ._\-]{1,49})""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Normalisasi string angka ke Double.
     * Menangani format Indonesia (titik=ribuan, koma=desimal) dan internasional.
     */
    private fun normalizeAmount(raw: String): Double? {
        if (raw.isBlank()) return null
        return try {
            val trimmed = raw.trim()

            // Deteksi format: jika ada koma diikuti tepat 2 digit di akhir → koma = desimal
            val hasDecimalComma = trimmed.matches(Regex(""".*,\d{2}$"""))

            val cleaned = if (hasDecimalComma) {
                // Format ID: 1.000.000,50 → hapus titik, ganti koma → dot
                trimmed.replace(".", "").replace(",", ".")
            } else {
                // Hapus semua separator (titik dan koma) → angka bulat
                trimmed.replace(".", "").replace(",", "")
            }

            cleaned.toDoubleOrNull()
        } catch (e: Exception) {
            Log.w(TAG, "normalizeAmount gagal: $raw", e)
            null
        }
    }
}
