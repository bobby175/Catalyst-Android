package com.catalyst.ai.util

import com.catalyst.ai.data.TransactionEntity
import com.catalyst.ai.data.TransactionType
import com.catalyst.ai.ui.INITIAL_BALANCE_CATEGORY
import com.catalyst.ai.ui.INITIAL_BALANCE_SOURCE
import com.catalyst.ai.ui.canonicalAccountName
import java.util.UUID

data class InitialBalanceEntry(
    val wallet: String,
    val amount: Double
)

object InitialBalanceHelper {

    val QUICK_WALLETS: List<String> = listOf(
        "Tunai", "DANA", "GoPay", "OVO", "ShopeePay",
        "BCA", "Mandiri", "BRI", "BNI",
        "Krom Bank", "Bank Jago", "SeaBank"
    )

    /** Parse angka nominal dari input teks (mengabaikan Rp, titik ribuan, spasi). */
    fun parseAmountInput(raw: String): Double {
        val digitsOnly = raw.filter(Char::isDigit)
        if (digitsOnly.isEmpty()) return 0.0
        return digitsOnly.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
    }

    /** Format string digit menjadi pemisah ribuan Indonesia (mis. "1500000" -> "1.500.000"). */
    fun formatThousandsInput(raw: String): String {
        val digits = raw.filter(Char::isDigit).trimStart('0')
        if (digits.isEmpty()) return if (raw.any { it == '0' }) "0" else ""
        val sb = StringBuilder()
        val len = digits.length
        for (i in 0 until len) {
            if (i > 0 && (len - i) % 3 == 0) sb.append('.')
            sb.append(digits[i])
        }
        return sb.toString()
    }

    /** Gabungkan dompet duplikat (case-insensitive) dengan nama kanonik yang bersih. */
    fun sanitizeEntries(entries: List<InitialBalanceEntry>): List<InitialBalanceEntry> {
        val merged = LinkedHashMap<String, InitialBalanceEntry>()
        entries.forEach { entry ->
            val canon = canonicalAccountName(entry.wallet).trim()
            if (canon.isBlank()) return@forEach
            val safeAmt = if (entry.amount.isFinite() && entry.amount > 0.0) entry.amount else 0.0
            val key = canon.lowercase()
            val prev = merged[key]
            merged[key] = if (prev == null) {
                InitialBalanceEntry(canon, safeAmt)
            } else {
                InitialBalanceEntry(prev.wallet, prev.amount + safeAmt)
            }
        }
        return merged.values.toList()
    }

    /** Ubah daftar saldo awal (> 0) menjadi transaksi kategori "Saldo Awal" yang sinkron ke Sheet & Web. */
    fun buildTransactions(
        entries: List<InitialBalanceEntry>,
        tanggal: String = todayIso(),
        jam: String = nowHHmm()
    ): List<TransactionEntity> {
        val cleanDate = sanitizeIsoDate(tanggal, todayIso())
        return sanitizeEntries(entries)
            .filter { it.amount > 0.0 }
            .map { entry ->
                TransactionEntity(
                    id = UUID.randomUUID().toString(),
                    tanggal = cleanDate,
                    jam = jam,
                    tipe = TransactionType.PEMASUKAN.display,
                    kategori = INITIAL_BALANCE_CATEGORY,
                    merchant = "Saldo Awal ${entry.wallet}",
                    deskripsi = "Penyesuaian saldo awal saat pendaftaran",
                    jumlah = entry.amount,
                    sumber = INITIAL_BALANCE_SOURCE,
                    akun = entry.wallet,
                    synced = false
                )
            }
    }
}
