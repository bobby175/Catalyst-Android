package com.catalyst.ai.util

import com.catalyst.ai.data.BankDepositEntity
import com.catalyst.ai.data.BankPocketEntity
import com.catalyst.ai.data.TransactionEntity
import kotlin.math.roundToLong

data class InterestBreakdown(
    val gross: Double,
    val tax: Double,
    val net: Double,
    val days: Int
)

data class DepositYieldSummary(
    val principal: Double,
    val grossInterest: Double,
    val taxAmount: Double,
    val netInterest: Double,
    val totalAtMaturity: Double,
    val daysRemaining: Int,
    val progress: Float
)

/**
 * Kalkulator murni untuk:
 * 1. Bunga kantong bulanan (dihitung dari histori saldo harian periode tgl (payoutDay+1) bln lalu s/d payoutDay bln ini)
 * 2. Estimasi bunga 30 hari dari saldo saat ini
 * 3. Simulasi hasil, pajak 20%, sisa hari & jatuh tempo deposito berjangka
 * 4. Pengelompokan nama sub-akun ("Krom Bank · Emergency" → "Krom Bank")
 */
object BankVaultCalculator {

    const val SUB_ACCOUNT_SEPARATOR = " · "

    /** Ambil nama bank induk dari nama akun (mis. "Krom Bank · Emergency" → "Krom Bank"). */
    fun parentBankOf(accountName: String): String {
        val clean = accountName.trim()
        val idx = clean.indexOf(SUB_ACCOUNT_SEPARATOR)
        return if (idx > 0) clean.substring(0, idx).trim() else clean
    }

    fun isSubAccount(accountName: String): Boolean = accountName.contains(SUB_ACCOUNT_SEPARATOR)

    /** Estimasi cepat bunga 1 periode (default 30 hari) dari saldo saat ini. */
    fun estimateMonthlyInterest(
        balance: Double,
        interestRatePa: Double,
        taxRate: Double = 20.0,
        days: Int = 30
    ): InterestBreakdown {
        if (balance <= 0.0 || interestRatePa <= 0.0 || days <= 0) {
            return InterestBreakdown(0.0, 0.0, 0.0, days.coerceAtLeast(0))
        }
        val gross = balance * (interestRatePa / 100.0) * (days.toDouble() / 365.0)
        val clampedTax = taxRate.coerceIn(0.0, 100.0)
        val tax = gross * (clampedTax / 100.0)
        val net = (gross - tax).coerceAtLeast(0.0)
        return InterestBreakdown(
            gross = gross.roundToLong().toDouble(),
            tax = tax.roundToLong().toDouble(),
            net = net.roundToLong().toDouble(),
            days = days
        )
    }

    /**
     * Hitung bunga akurat berbasis saldo harian selama 1 siklus bulanan yang berakhir pada [targetYm] tanggal [payoutDay].
     * Contoh payoutDay=28, targetYm="2026-12" → periode 2026-11-29 s/d 2026-12-28 (30 hari).
     */
    fun calculatePeriodInterest(
        accountName: String,
        allTransactions: List<TransactionEntity>,
        interestRatePa: Double,
        taxRate: Double,
        payoutDay: Int,
        targetYm: String
    ): InterestBreakdown {
        if (interestRatePa <= 0.0) return InterestBreakdown(0.0, 0.0, 0.0, 0)
        val safeDay = payoutDay.coerceIn(1, 28)
        val prevYm = addMonths(targetYm, -1)
        val endIso = "$targetYm-%02d".format(safeDay)
        val prevEndIso = "$prevYm-%02d".format(safeDay)
        val endEpoch = StreakCalculator.isoToEpochDay(endIso) ?: return InterestBreakdown(0.0, 0.0, 0.0, 0)
        val prevEndEpoch = StreakCalculator.isoToEpochDay(prevEndIso) ?: return InterestBreakdown(0.0, 0.0, 0.0, 0)
        val startEpoch = prevEndEpoch + 1L
        if (startEpoch > endEpoch) return InterestBreakdown(0.0, 0.0, 0.0, 0)

        val accountTxs = allTransactions.filter { it.akun.equals(accountName, ignoreCase = true) }
        var runningBalance = 0.0
        val dailyDelta = HashMap<Long, Double>()

        for (tx in accountTxs) {
            val epoch = StreakCalculator.isoToEpochDay(tx.tanggal) ?: continue
            val signed = if (tx.tipe.equals("Pemasukan", ignoreCase = true)) tx.jumlah else -tx.jumlah
            when {
                epoch < startEpoch -> runningBalance += signed
                epoch <= endEpoch -> dailyDelta[epoch] = (dailyDelta[epoch] ?: 0.0) + signed
            }
        }

        var gross = 0.0
        var dayCount = 0
        var d = startEpoch
        while (d <= endEpoch) {
            runningBalance += dailyDelta[d] ?: 0.0
            if (runningBalance > 0.0) {
                gross += runningBalance * (interestRatePa / 100.0) / 365.0
            }
            dayCount++
            d++
        }

        val clampedTax = taxRate.coerceIn(0.0, 100.0)
        val tax = gross * (clampedTax / 100.0)
        val net = (gross - tax).coerceAtLeast(0.0)
        return InterestBreakdown(
            gross = gross.roundToLong().toDouble(),
            tax = tax.roundToLong().toDouble(),
            net = net.roundToLong().toDouble(),
            days = dayCount
        )
    }

    /** Hitung tanggal jatuh tempo dari [startDateIso] + [tenorDays] hari. */
    fun computeMaturityDate(startDateIso: String, tenorDays: Int): String {
        val startEpoch = StreakCalculator.isoToEpochDay(startDateIso)
            ?: StreakCalculator.isoToEpochDay(todayIso())
            ?: 0L
        return StreakCalculator.epochDayToIso(startEpoch + tenorDays.coerceAtLeast(1).toLong())
    }

    /** Hitung bunga kotor, pajak 20%, bunga bersih, total cair, dan progress hari deposito. */
    fun calculateDepositYield(
        principal: Double,
        interestRatePa: Double,
        taxRate: Double = 20.0,
        tenorDays: Int,
        startDate: String = todayIso(),
        maturityDate: String = computeMaturityDate(startDate, tenorDays),
        today: String = todayIso()
    ): DepositYieldSummary {
        val safePrincipal = principal.coerceAtLeast(0.0)
        val safeDays = tenorDays.coerceAtLeast(1)
        val gross = safePrincipal * (interestRatePa.coerceAtLeast(0.0) / 100.0) * (safeDays.toDouble() / 365.0)
        val tax = gross * (taxRate.coerceIn(0.0, 100.0) / 100.0)
        val net = (gross - tax).coerceAtLeast(0.0)
        val grossRounded = gross.roundToLong().toDouble()
        val taxRounded = tax.roundToLong().toDouble()
        val netRounded = net.roundToLong().toDouble()

        val startEp = StreakCalculator.isoToEpochDay(startDate) ?: 0L
        val matEp = StreakCalculator.isoToEpochDay(maturityDate) ?: (startEp + safeDays)
        val todayEp = StreakCalculator.isoToEpochDay(today) ?: startEp
        val totalSpan = (matEp - startEp).coerceAtLeast(1L)
        val elapsed = (todayEp - startEp).coerceIn(0L, totalSpan)
        val remaining = (matEp - todayEp).coerceAtLeast(0L).toInt()
        val progress = (elapsed.toFloat() / totalSpan.toFloat()).coerceIn(0f, 1f)

        return DepositYieldSummary(
            principal = safePrincipal,
            grossInterest = grossRounded,
            taxAmount = taxRounded,
            netInterest = netRounded,
            totalAtMaturity = safePrincipal + netRounded,
            daysRemaining = remaining,
            progress = progress
        )
    }

    fun calculateDepositYield(deposit: BankDepositEntity, today: String = todayIso()): DepositYieldSummary =
        calculateDepositYield(
            principal = deposit.principal,
            interestRatePa = deposit.interestRatePa,
            taxRate = deposit.taxRate,
            tenorDays = deposit.tenorDays,
            startDate = deposit.startDate,
            maturityDate = deposit.maturityDate,
            today = today
        )

    /** Preset 4 Kantong resmi Krom Bank (bisa langsung dipasang 1-klik lalu diedit bebas). */
    fun kromDefaultPresets(currentYm: String = currentMonthYM()): List<BankPocketEntity> = listOf(
        BankPocketEntity(
            bankName = "Krom Bank",
            name = "Utama",
            pocketType = BankPocketEntity.TYPE_MAIN,
            icon = "💳",
            interestRatePa = 6.0,
            taxRate = 20.0,
            payoutDay = 28,
            autoPostInterest = true
        ),
        BankPocketEntity(
            bankName = "Krom Bank",
            name = "Extra",
            pocketType = BankPocketEntity.TYPE_EXTRA,
            icon = "⚡",
            interestRatePa = 20.0,
            taxRate = 20.0,
            payoutDay = 28,
            autoPostInterest = true,
            autoRouteCashback = true
        ),
        BankPocketEntity(
            bankName = "Krom Bank",
            name = "Emergency",
            pocketType = BankPocketEntity.TYPE_CUSTOM,
            icon = "🛡️",
            interestRatePa = 6.25,
            taxRate = 20.0,
            payoutDay = 28,
            autoPostInterest = true,
            autoTransferEnabled = true,
            autoTransferAmount = 150_000.0,
            autoTransferDay = 1,
            autoTransferSourceAccount = "Krom Bank",
            lastAutoTransferMonth = currentYm,
            targetAmount = 20_000_000.0
        ),
        BankPocketEntity(
            bankName = "Krom Bank",
            name = "Tabungan Nikah",
            pocketType = BankPocketEntity.TYPE_CUSTOM,
            icon = "💍",
            interestRatePa = 6.25,
            taxRate = 20.0,
            payoutDay = 28,
            autoPostInterest = true,
            autoTransferEnabled = true,
            autoTransferAmount = 3_000_000.0,
            autoTransferDay = 25,
            autoTransferSourceAccount = "Krom Bank",
            lastAutoTransferMonth = currentYm,
            targetAmount = 100_000_000.0
        )
    )
}
