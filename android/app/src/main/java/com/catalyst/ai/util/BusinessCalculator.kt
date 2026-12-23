package com.catalyst.ai.util

import com.catalyst.ai.data.BusinessCashAccounts
import com.catalyst.ai.data.BusinessCategories
import com.catalyst.ai.data.BusinessTransactionEntity
import com.catalyst.ai.data.BusinessTxType

data class BusinessCategoryBreakdown(
    val name: String,
    val amount: Double,
    val share: Float,
    val count: Int
)

data class BusinessCashBalance(
    val akunKas: String,
    val balance: Double,
    val txCount: Int
)

data class BusinessPnlSummary(
    val ym: String,
    val monthLabel: String,
    val omzet: Double,
    val hpp: Double,
    val labaKotor: Double,
    val biayaOperasional: Double,
    val totalBiaya: Double,
    val labaBersih: Double,
    val marginPct: Double,
    val modalMasuk: Double,
    val tarikPrive: Double,
    val arusKasBersihBulanIni: Double,
    val totalSaldoKasUsaha: Double,
    val txCount: Int,
    val salesCount: Int,
    val expenseCount: Int,
    val prevOmzet: Double,
    val prevTotalBiaya: Double,
    val prevLabaBersih: Double,
    val revenueByCategory: List<BusinessCategoryBreakdown>,
    val expenseByCategory: List<BusinessCategoryBreakdown>,
    val cashBalances: List<BusinessCashBalance>
)

object BusinessCalculator {

    fun computeSummary(
        allItems: List<BusinessTransactionEntity>,
        ym: String
    ): BusinessPnlSummary {
        val monthItems = allItems.filter { it.tanggal.startsWith(ym) }
        val prevYm = addMonthsYm(ym, -1)
        val prevItems = allItems.filter { it.tanggal.startsWith(prevYm) }

        var omzet = 0.0
        var hpp = 0.0
        var biayaOp = 0.0
        var modal = 0.0
        var prive = 0.0
        var salesCount = 0
        var expenseCount = 0

        val revCatMap = linkedMapOf<String, Pair<Double, Int>>()
        val expCatMap = linkedMapOf<String, Pair<Double, Int>>()

        monthItems.forEach { tx ->
            val amt = tx.jumlah.coerceAtLeast(0.0)
            val cat = tx.kategori.trim().ifBlank { BusinessCategories.defaultFor(tx.txType) }
            when (tx.txType) {
                BusinessTxType.PENJUALAN -> {
                    omzet += amt
                    salesCount++
                    val cur = revCatMap[cat] ?: (0.0 to 0)
                    revCatMap[cat] = (cur.first + amt) to (cur.second + 1)
                }
                BusinessTxType.BIAYA -> {
                    if (BusinessCategories.isHppCategory(cat)) hpp += amt else biayaOp += amt
                    expenseCount++
                    val cur = expCatMap[cat] ?: (0.0 to 0)
                    expCatMap[cat] = (cur.first + amt) to (cur.second + 1)
                }
                BusinessTxType.MODAL -> modal += amt
                BusinessTxType.PRIVE -> prive += amt
            }
        }

        val totalBiaya = hpp + biayaOp
        val labaKotor = omzet - hpp
        val labaBersih = omzet - totalBiaya
        val marginPct = if (omzet > 0.0) (labaBersih / omzet) * 100.0 else 0.0
        val arusKasBulanIni = labaBersih + modal - prive

        var prevOmzet = 0.0
        var prevBiaya = 0.0
        prevItems.forEach { tx ->
            val amt = tx.jumlah.coerceAtLeast(0.0)
            when (tx.txType) {
                BusinessTxType.PENJUALAN -> prevOmzet += amt
                BusinessTxType.BIAYA -> prevBiaya += amt
                else -> Unit
            }
        }
        val prevLabaBersih = prevOmzet - prevBiaya

        // Saldo Kas Usaha kumulatif sepanjang waktu per akun kas
        val cashMap = linkedMapOf<String, Pair<Double, Int>>()
        BusinessCashAccounts.defaults.forEach { cashMap[it] = 0.0 to 0 }
        allItems.forEach { tx ->
            val acc = tx.akunKas.trim().ifBlank { BusinessCashAccounts.defaults.first() }
            val signed = tx.jumlah.coerceAtLeast(0.0) * tx.txType.cashSign
            val cur = cashMap[acc] ?: (0.0 to 0)
            cashMap[acc] = (cur.first + signed) to (cur.second + 1)
        }
        val cashBalances = cashMap.entries
            .map { (name, pair) -> BusinessCashBalance(name, pair.first, pair.second) }
            .filter { it.txCount > 0 || it.akunKas in BusinessCashAccounts.defaults }
            .sortedWith(
                compareByDescending<BusinessCashBalance> { it.txCount > 0 }
                    .thenByDescending { kotlin.math.abs(it.balance) }
            )
        val totalSaldoKas = cashBalances.sumOf { it.balance }

        val revBreakdown = revCatMap.entries
            .sortedByDescending { it.value.first }
            .map { (name, pair) ->
                BusinessCategoryBreakdown(
                    name = name,
                    amount = pair.first,
                    share = if (omzet > 0.0) (pair.first / omzet).toFloat().coerceIn(0f, 1f) else 0f,
                    count = pair.second
                )
            }

        val expBreakdown = expCatMap.entries
            .sortedByDescending { it.value.first }
            .map { (name, pair) ->
                BusinessCategoryBreakdown(
                    name = name,
                    amount = pair.first,
                    share = if (totalBiaya > 0.0) (pair.first / totalBiaya).toFloat().coerceIn(0f, 1f) else 0f,
                    count = pair.second
                )
            }

        return BusinessPnlSummary(
            ym = ym,
            monthLabel = formatYearMonthLabel(ym),
            omzet = omzet,
            hpp = hpp,
            labaKotor = labaKotor,
            biayaOperasional = biayaOp,
            totalBiaya = totalBiaya,
            labaBersih = labaBersih,
            marginPct = marginPct,
            modalMasuk = modal,
            tarikPrive = prive,
            arusKasBersihBulanIni = arusKasBulanIni,
            totalSaldoKasUsaha = totalSaldoKas,
            txCount = monthItems.size,
            salesCount = salesCount,
            expenseCount = expenseCount,
            prevOmzet = prevOmzet,
            prevTotalBiaya = prevBiaya,
            prevLabaBersih = prevLabaBersih,
            revenueByCategory = revBreakdown,
            expenseByCategory = expBreakdown,
            cashBalances = cashBalances
        )
    }

    fun addMonthsYm(ym: String, delta: Int): String {
        val parts = ym.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val total = (y * 12 + (m - 1)) + delta
        val ny = total / 12
        val nm = (total % 12) + 1
        return "%04d-%02d".format(ny, nm)
    }

    fun formatYearMonthLabel(ym: String): String {
        val months = listOf(
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
        )
        val parts = ym.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: return ym
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return ym
        val name = months.getOrNull(m - 1) ?: return ym
        return "$name $y"
    }
}
