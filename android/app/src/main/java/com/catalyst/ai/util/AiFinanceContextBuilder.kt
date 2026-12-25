package com.catalyst.ai.util

import com.catalyst.ai.data.BankDepositEntity
import com.catalyst.ai.data.BankPocketEntity
import com.catalyst.ai.data.BudgetEntity
import com.catalyst.ai.data.CreditCardEntity
import com.catalyst.ai.data.CreditInstallmentEntity
import com.catalyst.ai.data.CryptoAssetEntity
import com.catalyst.ai.data.DebtEntity
import com.catalyst.ai.data.DebtType
import com.catalyst.ai.data.GoalEntity
import com.catalyst.ai.data.TransactionEntity
import com.catalyst.ai.ui.isBalanceAdjustmentCategory
import kotlin.math.max
import kotlin.math.roundToInt

data class FinancialHealthSnapshot(
    val currentMonth: String,
    val totalCashAsset: Double,
    val totalDepositLocked: Double,
    val totalCryptoValue: Double,
    val totalNetWorth: Double,
    val monthIncome: Double,
    val monthExpense: Double,
    val prevMonthExpense: Double,
    val savingsRatePct: Double,
    val topExpenseCategories: List<Pair<String, Double>>,
    val budgetWarnings: List<String>,
    val totalDebtOwed: Double,
    val totalReceivable: Double,
    val creditLimitTotal: Double,
    val creditUsedTotal: Double,
    val creditUtilizationPct: Double,
    val healthScore: Int,
    val healthLabel: String,
    val promptContext: String
)

object AiFinanceContextBuilder {

    fun build(
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        goals: List<GoalEntity>,
        debts: List<DebtEntity>,
        crypto: List<CryptoAssetEntity>,
        pockets: List<BankPocketEntity>,
        deposits: List<BankDepositEntity>,
        creditCards: List<CreditCardEntity>,
        creditInstallments: List<CreditInstallmentEntity>,
        currentYm: String = com.catalyst.ai.util.todayIso().take(7),
        todayIso: String = com.catalyst.ai.util.todayIso()
    ): FinancialHealthSnapshot {
        val prevYm = addMonths(currentYm, -1)

        // Saldo per akun & total kas
        val balByAccount = LinkedHashMap<String, Double>()
        var totalCash = 0.0
        transactions.forEach { tx ->
            val delta = when {
                tx.tipe.equals("Pemasukan", true) -> tx.jumlah
                tx.tipe.equals("Pengeluaran", true) -> -tx.jumlah
                else -> 0.0
            }
            val acc = tx.akun.ifBlank { "Tunai" }
            balByAccount[acc] = (balByAccount[acc] ?: 0.0) + delta
            totalCash += delta
        }

        // Arus kas bulan ini & bulan lalu (kecuali Transfer & Penyesuaian/Saldo Awal)
        var curIncome = 0.0
        var curExpense = 0.0
        var prevExpense = 0.0
        val catMap = LinkedHashMap<String, Double>()
        transactions.forEach { tx ->
            if (isBalanceAdjustmentCategory(tx.kategori)) return@forEach
            val ym = tx.tanggal.take(7)
            val isInc = tx.tipe.equals("Pemasukan", true)
            val isExp = tx.tipe.equals("Pengeluaran", true)
            if (ym == currentYm) {
                if (isInc) curIncome += tx.jumlah
                if (isExp) {
                    curExpense += tx.jumlah
                    val k = tx.kategori.ifBlank { "Lainnya" }
                    catMap[k] = (catMap[k] ?: 0.0) + tx.jumlah
                }
            } else if (ym == prevYm && isExp) {
                prevExpense += tx.jumlah
            }
        }
        val topCats = catMap.entries.sortedByDescending { it.value }.take(6).map { it.key to it.value }

        val savingsRate = if (curIncome > 0.0) {
            ((curIncome - curExpense) / curIncome) * 100.0
        } else 0.0

        // Budget bulan ini
        val activeBudgets = budgets.filter { it.enabled && it.bulan == currentYm }
        val budgetWarnings = activeBudgets.mapNotNull { b ->
            val spent = catMap.entries.firstOrNull { it.key.equals(b.kategori, true) }?.value ?: 0.0
            val pct = if (b.limitAmount > 0.0) (spent / b.limitAmount) * 100.0 else 0.0
            if (pct >= 80.0) {
                "${b.kategori}: ${pct.roundToInt()}% (${formatRupiah(spent)} / ${formatRupiah(b.limitAmount)})"
            } else null
        }

        // Deposito & Crypto
        val lockedDeposits = deposits.filter { it.status == BankDepositEntity.STATUS_ACTIVE }.sumOf { it.principal }
        val cryptoTotal = crypto.filter { it.isHolding }.sumOf { it.currentValueIdr }
        val netWorth = totalCash + lockedDeposits + cryptoTotal

        // Hutang & Piutang
        val activeDebts = debts.filter { !it.settled }
        val totalDebt = activeDebts.filter { it.tipe.equals(DebtType.HUTANG.code, true) }
            .sumOf { (it.amount - it.paidAmount).coerceAtLeast(0.0) }
        val totalReceivable = activeDebts.filter { it.tipe.equals(DebtType.PIUTANG.code, true) }
            .sumOf { (it.amount - it.paidAmount).coerceAtLeast(0.0) }

        // Kartu Kredit & PayLater
        val cardSummaries = creditCards.filter { it.active }.map {
            CreditCardCalculator.summarizeCard(it, transactions, creditInstallments, todayIso)
        }
        val totalCreditLimit = cardSummaries.sumOf { it.card.creditLimit }
        val totalCreditUsed = cardSummaries.sumOf { it.totalUsed }
        val creditUtilPct = if (totalCreditLimit > 0.0) (totalCreditUsed / totalCreditLimit) * 100.0 else 0.0

        // Skor Kesehatan Keuangan (0..100)
        var score = 60
        score += when {
            curIncome <= 0.0 && curExpense <= 0.0 -> 0
            savingsRate >= 30.0 -> 25
            savingsRate >= 20.0 -> 18
            savingsRate >= 10.0 -> 10
            savingsRate >= 0.0 -> 4
            else -> -15
        }
        score -= (budgetWarnings.size * 6).coerceAtMost(18)
        score += when {
            totalCreditLimit <= 0.0 -> 5
            creditUtilPct <= 30.0 -> 10
            creditUtilPct <= 60.0 -> 2
            else -> -12
        }
        if (totalDebt <= 0.0) score += 5
        val finalScore = score.coerceIn(10, 100)
        val healthLabel = when {
            finalScore >= 80 -> "Sangat Sehat"
            finalScore >= 65 -> "Sehat"
            finalScore >= 45 -> "Perlu Perhatian"
            else -> "Rawan Defisit"
        }

        // Ringkasan teks terstruktur untuk prompt Gemini AI
        val ctx = buildString {
            appendLine("=== RINGKASAN KEUANGAN PENGGUNA CATALYST ===")
            appendLine("Tanggal hari ini: $todayIso (Bulan aktif: ${monthLabel(currentYm)})")
            appendLine("Total Aset Bersih: ${formatRupiah(netWorth)} (Kas & Bank: ${formatRupiah(totalCash)}, Deposito: ${formatRupiah(lockedDeposits)}, Crypto: ${formatRupiah(cryptoTotal)})")
            appendLine("Arus Kas ${monthLabel(currentYm)}: Pemasukan ${formatRupiah(curIncome)}, Pengeluaran ${formatRupiah(curExpense)}, Selisih ${formatRupiah(curIncome - curExpense)}, Rasio Tabungan ${"%.1f".format(savingsRate)}%")
            if (prevExpense > 0.0) {
                val diffPct = ((curExpense - prevExpense) / prevExpense) * 100.0
                appendLine("Pengeluaran bulan lalu (${monthLabel(prevYm)}): ${formatRupiah(prevExpense)} (perubahan ${if (diffPct >= 0) "+" else ""}${"%.1f".format(diffPct)}%)")
            }
            if (topCats.isNotEmpty()) {
                appendLine("Kategori Pengeluaran Terbesar Bulan Ini:")
                topCats.forEach { (cat, amt) ->
                    val share = if (curExpense > 0.0) (amt / curExpense) * 100.0 else 0.0
                    appendLine("- $cat: ${formatRupiah(amt)} (${share.roundToInt()}%)")
                }
            }
            if (activeBudgets.isNotEmpty()) {
                appendLine("Status Budget Bulan Ini:")
                activeBudgets.forEach { b ->
                    val spent = catMap.entries.firstOrNull { it.key.equals(b.kategori, true) }?.value ?: 0.0
                    val pct = if (b.limitAmount > 0.0) (spent / b.limitAmount) * 100.0 else 0.0
                    appendLine("- ${b.kategori}: ${formatRupiah(spent)} / ${formatRupiah(b.limitAmount)} (${pct.roundToInt()}%)")
                }
            }
            val activeGoals = goals.filter { it.enabled }
            if (activeGoals.isNotEmpty()) {
                appendLine("Goal Tabungan:")
                activeGoals.take(6).forEach { g ->
                    val bal = max(g.currentAmount, balByAccount[g.goalAkun] ?: 0.0)
                    val pct = if (g.targetAmount > 0.0) (bal / g.targetAmount) * 100.0 else 0.0
                    appendLine("- ${g.name}: ${formatRupiah(bal)} / ${formatRupiah(g.targetAmount)} (${pct.roundToInt()}%)${if (g.deadline.isNotBlank()) " deadline ${g.deadline}" else ""}")
                }
            }
            if (pockets.any { it.active }) {
                appendLine("Kantong Bank (${pockets.count { it.active }} aktif):")
                pockets.filter { it.active }.take(6).forEach { p ->
                    val acc = if (p.pocketType == BankPocketEntity.TYPE_MAIN) p.bankName else "${p.bankName} · ${p.name}"
                    val b = balByAccount[acc] ?: 0.0
                    appendLine("- $acc: ${formatRupiah(b)} (bunga ${p.interestRatePa}% p.a.${if (p.autoTransferEnabled && p.autoTransferAmount > 0) ", auto-debit ${formatRupiah(p.autoTransferAmount)}/bln" else ""})")
                }
            }
            if (cardSummaries.isNotEmpty()) {
                appendLine("Kartu Kredit & PayLater (Total terpakai ${formatRupiah(totalCreditUsed)} / Limit ${formatRupiah(totalCreditLimit)} = ${creditUtilPct.roundToInt()}%):")
                cardSummaries.forEach { cs ->
                    appendLine("- ${cs.card.name}: terpakai ${formatRupiah(cs.totalUsed)} / ${formatRupiah(cs.card.creditLimit)} (${cs.utilizationPct.roundToInt()}%), estimasi tagihan ${formatRupiah(cs.estimatedCurrentBill)}, jatuh tempo ${cs.nextDueDate} (${cs.daysUntilDue} hari lagi), ${cs.activeInstallments.size} cicilan aktif")
                }
            }
            if (totalDebt > 0.0 || totalReceivable > 0.0) {
                appendLine("Hutang aktif: ${formatRupiah(totalDebt)} | Piutang aktif: ${formatRupiah(totalReceivable)}")
            }
            appendLine("Skor Kesehatan Keuangan: $finalScore/100 ($healthLabel)")
        }

        return FinancialHealthSnapshot(
            currentMonth = currentYm,
            totalCashAsset = totalCash,
            totalDepositLocked = lockedDeposits,
            totalCryptoValue = cryptoTotal,
            totalNetWorth = netWorth,
            monthIncome = curIncome,
            monthExpense = curExpense,
            prevMonthExpense = prevExpense,
            savingsRatePct = savingsRate,
            topExpenseCategories = topCats,
            budgetWarnings = budgetWarnings,
            totalDebtOwed = totalDebt,
            totalReceivable = totalReceivable,
            creditLimitTotal = totalCreditLimit,
            creditUsedTotal = totalCreditUsed,
            creditUtilizationPct = creditUtilPct,
            healthScore = finalScore,
            healthLabel = healthLabel,
            promptContext = ctx
        )
    }

    /** Jawaban lokal cerdas ketika Gemini API Key belum diatur atau sedang offline. */
    fun buildLocalFallbackReply(snapshot: FinancialHealthSnapshot, question: String): String {
        val low = question.lowercase()
        return buildString {
            when {
                low.contains("boros") || low.contains("pengeluaran") || low.contains("kategori") -> {
                    appendLine("Ringkasan pengeluaran bulan ${monthLabel(snapshot.currentMonth)}:")
                    appendLine("• Total pengeluaran: ${formatRupiah(snapshot.monthExpense)}")
                    if (snapshot.topExpenseCategories.isEmpty()) {
                        appendLine("• Belum ada transaksi pengeluaran bulan ini.")
                    } else {
                        snapshot.topExpenseCategories.take(4).forEachIndexed { idx, (cat, amt) ->
                            val pct = if (snapshot.monthExpense > 0) (amt / snapshot.monthExpense * 100).roundToInt() else 0
                            appendLine("${idx + 1}. $cat — ${formatRupiah(amt)} ($pct%)")
                        }
                    }
                    if (snapshot.prevMonthExpense > 0) {
                        val diff = snapshot.monthExpense - snapshot.prevMonthExpense
                        val tag = if (diff > 0) "naik ${formatRupiah(diff)}" else "lebih hemat ${formatRupiah(-diff)}"
                        appendLine("• Dibanding bulan lalu: $tag.")
                    }
                }
                low.contains("budget") || low.contains("jebol") || low.contains("batas") -> {
                    if (snapshot.budgetWarnings.isEmpty()) {
                        appendLine("Semua budget bulan ${monthLabel(snapshot.currentMonth)} masih aman di bawah 80%.")
                    } else {
                        appendLine("Budget yang perlu diwaspadai (≥ 80%):")
                        snapshot.budgetWarnings.forEach { appendLine("• $it") }
                    }
                }
                low.contains("kredit") || low.contains("hutang") || low.contains("cicil") || low.contains("paylater") -> {
                    appendLine("Ringkasan kewajiban & kartu kredit:")
                    appendLine("• Hutang aktif: ${formatRupiah(snapshot.totalDebtOwed)}")
                    appendLine("• Piutang orang ke kamu: ${formatRupiah(snapshot.totalReceivable)}")
                    if (snapshot.creditLimitTotal > 0) {
                        appendLine("• Kartu Kredit/PayLater terpakai: ${formatRupiah(snapshot.creditUsedTotal)} dari ${formatRupiah(snapshot.creditLimitTotal)} (${snapshot.creditUtilizationPct.roundToInt()}%).")
                        if (snapshot.creditUtilizationPct > 30.0) {
                            appendLine("• Saran: jaga pemakaian kartu kredit di bawah 30% limit agar arus kas tetap longgar.")
                        }
                    } else {
                        appendLine("• Belum ada Kartu Kredit / PayLater yang terdaftar.")
                    }
                }
                else -> {
                    appendLine("Evaluasi cepat ${monthLabel(snapshot.currentMonth)} (Skor ${snapshot.healthScore}/100 · ${snapshot.healthLabel}):")
                    appendLine("• Total Aset Bersih: ${formatRupiah(snapshot.totalNetWorth)}")
                    appendLine("• Pemasukan: ${formatRupiah(snapshot.monthIncome)} | Pengeluaran: ${formatRupiah(snapshot.monthExpense)}")
                    appendLine("• Rasio Tabungan: ${"%.1f".format(snapshot.savingsRatePct)}%")
                    if (snapshot.topExpenseCategories.isNotEmpty()) {
                        val top = snapshot.topExpenseCategories.first()
                        appendLine("• Pos terbesar: ${top.first} (${formatRupiah(top.second)})")
                    }
                    if (snapshot.budgetWarnings.isNotEmpty()) {
                        appendLine("• Peringatan budget: ${snapshot.budgetWarnings.joinToString("; ")}")
                    }
                }
            }
            appendLine()
            append("💡 Mode analisis lokal aktif. Isi Gemini API Key di Pengaturan untuk diskusi keuangan bebas & rekomendasi lebih mendalam.")
        }
    }
}
