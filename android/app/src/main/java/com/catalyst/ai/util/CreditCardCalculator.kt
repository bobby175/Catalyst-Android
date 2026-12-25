package com.catalyst.ai.util

import com.catalyst.ai.data.CreditCardEntity
import com.catalyst.ai.data.CreditInstallmentEntity
import com.catalyst.ai.data.TransactionEntity
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.max

data class CreditCardSummary(
    val card: CreditCardEntity,
    /** Saldo berjalan dari transaksi di linkedAccount (jika negatif berarti tagihan berjalan positif). */
    val revolvingUsed: Double,
    /** Sisa pokok dari seluruh cicilan aktif pada kartu ini. */
    val installmentRemaining: Double,
    /** Total cicilan jatuh tempo per bulan dari seluruh cicilan aktif. */
    val monthlyInstallmentDue: Double,
    /** Total limit yang sedang terpakai (revolving + sisa cicilan). */
    val totalUsed: Double,
    /** Sisa limit yang masih tersedia. */
    val availableLimit: Double,
    /** Persentase pemakaian limit (0..100+). */
    val utilizationPct: Double,
    /** Tanggal cetak tagihan berikutnya (yyyy-MM-dd). */
    val nextBillingDate: String,
    /** Tanggal jatuh tempo berikutnya (yyyy-MM-dd). */
    val nextDueDate: String,
    /** Sisa hari menuju jatuh tempo berikutnya (0 = hari ini). */
    val daysUntilDue: Int,
    /** Daftar cicilan aktif untuk kartu ini. */
    val activeInstallments: List<CreditInstallmentEntity>
) {
    val estimatedCurrentBill: Double get() = revolvingUsed + monthlyInstallmentDue
}

object CreditCardCalculator {

    /**
     * Hitung ringkasan lengkap satu kartu kredit / PayLater berdasarkan transaksi pada `linkedAccount`
     * dan daftar cicilan aktifnya.
     */
    fun summarizeCard(
        card: CreditCardEntity,
        transactions: List<TransactionEntity>,
        installments: List<CreditInstallmentEntity>,
        todayIso: String = com.catalyst.ai.util.todayIso()
    ): CreditCardSummary {
        val acc = card.effectiveAccount
        val accBalance = transactions
            .filter { it.akun.equals(acc, ignoreCase = true) }
            .sumOf { tx ->
                when {
                    tx.tipe.equals("Pemasukan", ignoreCase = true) -> tx.jumlah
                    tx.tipe.equals("Pengeluaran", ignoreCase = true) -> -tx.jumlah
                    else -> 0.0
                }
            }
        // Di Catalyst, pengeluaran pakai akun kartu kredit membuat saldo akun minus → tagihan berjalan = max(0, -saldo)
        val revolvingUsed = max(0.0, -accBalance)
        val activeInst = installments.filter {
            it.cardId == card.id && it.active && !it.isCompleted
        }
        val instRemaining = activeInst.sumOf { it.remainingPrincipal }
        val monthlyInstDue = activeInst.sumOf { it.effectiveMonthly }
        val totalUsed = revolvingUsed + instRemaining
        val available = (card.creditLimit - totalUsed).coerceAtLeast(0.0)
        val utilPct = if (card.creditLimit > 0.0) (totalUsed / card.creditLimit) * 100.0 else 0.0

        val nextBilling = nextOccurrenceOfDay(card.billingDay, todayIso)
        val nextDue = nextOccurrenceOfDay(card.dueDay, todayIso)
        val daysDue = daysBetweenIso(todayIso, nextDue).coerceAtLeast(0)

        return CreditCardSummary(
            card = card,
            revolvingUsed = revolvingUsed,
            installmentRemaining = instRemaining,
            monthlyInstallmentDue = monthlyInstDue,
            totalUsed = totalUsed,
            availableLimit = available,
            utilizationPct = utilPct,
            nextBillingDate = nextBilling,
            nextDueDate = nextDue,
            daysUntilDue = daysDue,
            activeInstallments = activeInst
        )
    }

    /** Hitung tanggal kemunculan berikutnya untuk [dayOfMonth] (1..28) >= [todayIso]. */
    fun nextOccurrenceOfDay(dayOfMonth: Int, todayIso: String = com.catalyst.ai.util.todayIso()): String {
        val safeDay = dayOfMonth.coerceIn(1, 28)
        val parts = todayIso.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 12)
        val d = (parts.getOrNull(2)?.toIntOrNull() ?: 1).coerceIn(1, 31)

        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, safeDay)
        }
        if (safeDay < d) {
            cal.add(Calendar.MONTH, 1)
        }
        val ry = cal.get(Calendar.YEAR)
        val rm = cal.get(Calendar.MONTH) + 1
        val rd = cal.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(ry, rm, rd)
    }

    fun daysBetweenIso(fromIso: String, toIso: String): Int {
        val c1 = isoToCalendar(fromIso) ?: return 0
        val c2 = isoToCalendar(toIso) ?: return 0
        val diffMs = c2.timeInMillis - c1.timeInMillis
        return (diffMs / (24L * 60L * 60L * 1000L)).toInt()
    }

    fun calculateMonthlyInstallment(
        totalAmount: Double,
        tenorMonths: Int,
        interestRateMonthlyPct: Double = 0.0
    ): Double {
        val safeTenor = tenorMonths.coerceAtLeast(1)
        val safeAmt = totalAmount.coerceAtLeast(0.0)
        val baseMonthly = safeAmt / safeTenor
        val interest = safeAmt * (interestRateMonthlyPct.coerceAtLeast(0.0) / 100.0)
        return kotlin.math.round(baseMonthly + interest)
    }

    private fun isoToCalendar(iso: String): Calendar? {
        val parts = iso.trim().split("-")
        if (parts.size < 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, (m - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, d.coerceIn(1, 31))
        }
    }
}
