package com.catalyst.ai.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private val rupiah: NumberFormat = NumberFormat.getCurrencyInstance(Locale("in", "ID")).apply {
    maximumFractionDigits = 0
}

fun formatRupiah(value: Double): String =
    rupiah.format(value).replace("Rp", "Rp ")

/** Format angka rupiah tanpa prefix "Rp " (untuk tampilan tipografi "Rp" terpisah di Hero). */
fun formatRupiahDigitsOnly(value: Double): String =
    formatRupiah(value).removePrefix("Rp ").removePrefix("Rp").trim()

enum class AssetGrowthTrend {
    POSITIVE,
    NEGATIVE,
    NEUTRAL
}

data class AssetGrowthDisplay(
    val text: String,
    val trend: AssetGrowthTrend,
    val percentText: String? = null
)

data class MomDeltaDisplay(
    val text: String,
    val trend: AssetGrowthTrend
)

private fun formatCompactSignedPercent(pct: Double): String {
    val clamped = pct.coerceIn(-999.0, 999.0)
    val sign = if (clamped > 0.0) "+" else if (clamped < 0.0) "-" else ""
    val mag = abs(clamped)
    val num = if (mag >= 10.0) {
        mag.roundToInt().toString()
    } else {
        val rounded1 = (mag * 10.0).roundToInt() / 10.0
        if (rounded1 % 1.0 == 0.0) rounded1.toInt().toString()
        else String.format(Locale("in", "ID"), "%.1f", rounded1)
    }
    return "$sign$num%"
}

/**
 * Format nominal pertumbuhan aset bulanan (pemasukan - pengeluaran bulan berjalan).
 * Jika [currentBalance] diberikan, juga menghitung persentase pertumbuhan secara aman
 * (menggunakan aset awal bulan bila > 0, atau total aset saat ini bila baru mulai mencatat bulan ini).
 */
fun formatMonthlyAssetGrowth(
    growth: Double,
    hidden: Boolean = false,
    currentBalance: Double = Double.NaN
): AssetGrowthDisplay {
    if (hidden) return AssetGrowthDisplay("••••", AssetGrowthTrend.NEUTRAL, null)
    val rounded = if (growth.isFinite()) growth.roundToLong() else 0L
    val pctText: String? = if (rounded != 0L && currentBalance.isFinite()) {
        val startAsset = currentBalance - growth
        val base = when {
            startAsset > 0.0 -> startAsset
            currentBalance > 0.0 -> currentBalance
            else -> 0.0
        }
        if (base > 0.0) {
            val pct = (growth / base) * 100.0
            if (pct.isFinite() && abs(pct) >= 0.05) formatCompactSignedPercent(pct) else null
        } else null
    } else null

    val pctSuffix = if (pctText != null) " ($pctText)" else ""
    return when {
        rounded > 0L -> AssetGrowthDisplay(
            text = "▲ +${formatRupiah(rounded.toDouble())}$pctSuffix",
            trend = AssetGrowthTrend.POSITIVE,
            percentText = pctText
        )
        rounded < 0L -> AssetGrowthDisplay(
            text = "▼ -${formatRupiah(abs(rounded).toDouble())}$pctSuffix",
            trend = AssetGrowthTrend.NEGATIVE,
            percentText = pctText
        )
        else -> AssetGrowthDisplay(
            text = formatRupiah(0.0),
            trend = AssetGrowthTrend.NEUTRAL,
            percentText = null
        )
    }
}

/** Format perbandingan bulan ini vs bulan lalu untuk kartu Pemasukan & Pengeluaran. */
fun formatMomDelta(
    current: Double,
    previous: Double,
    hidden: Boolean = false
): MomDeltaDisplay {
    if (hidden) return MomDeltaDisplay("••••", AssetGrowthTrend.NEUTRAL)
    if (!current.isFinite() || !previous.isFinite() || previous <= 0.0) {
        return MomDeltaDisplay("Bulan ini", AssetGrowthTrend.NEUTRAL)
    }
    val pct = ((current - previous) / previous) * 100.0
    if (!pct.isFinite()) return MomDeltaDisplay("Bulan ini", AssetGrowthTrend.NEUTRAL)
    val rounded = pct.coerceIn(-999.0, 999.0).roundToInt()
    return when {
        rounded > 0 -> MomDeltaDisplay("+$rounded% dari bln lalu", AssetGrowthTrend.POSITIVE)
        rounded < 0 -> MomDeltaDisplay("$rounded% dari bln lalu", AssetGrowthTrend.NEGATIVE)
        else -> MomDeltaDisplay("Sama dgn bln lalu", AssetGrowthTrend.NEUTRAL)
    }
}

fun todayIso(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun nowHHmm(): String =
    SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

fun formatTanggalReadable(iso: String): String = runCatching {
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val out = SimpleDateFormat("dd MMM yyyy", Locale("in", "ID"))
    out.format(parser.parse(iso)!!)
}.getOrDefault(iso)

/** Label tanggal panjang ala web (mis. "Rabu, 25 November 2026"). */
fun longTanggalReadable(iso: String): String = runCatching {
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val out = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("in", "ID"))
    out.format(parser.parse(iso)!!).replaceFirstChar { it.uppercase() }
}.getOrDefault(iso)

/** Label tanggal ringkas ala web (mis. "Rab, 25 Nov"). */
fun shortTanggalReadable(iso: String): String = runCatching {
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val out = SimpleDateFormat("EEE, d MMM", Locale("in", "ID"))
    out.format(parser.parse(iso)!!).replaceFirstChar { it.uppercase() }
}.getOrDefault(iso)
