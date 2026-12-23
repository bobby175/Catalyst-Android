package com.catalyst.ai.util

import com.catalyst.ai.data.BankPocketEntity
import com.catalyst.ai.data.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BankVaultCalculatorTest {

    private fun tx(
        date: String,
        account: String,
        amount: Double,
        type: String = "Pemasukan"
    ) = TransactionEntity(
        tanggal = date,
        tipe = type,
        kategori = "Transfer",
        merchant = "Test",
        deskripsi = "",
        jumlah = amount,
        sumber = "test",
        akun = account
    )

    @Test
    fun parentBankOfExtractsCanonicalBankName() {
        assertEquals("Krom Bank", BankVaultCalculator.parentBankOf("Krom Bank"))
        assertEquals("Krom Bank", BankVaultCalculator.parentBankOf("Krom Bank · Emergency"))
        assertEquals("Krom Bank", BankVaultCalculator.parentBankOf("Krom Bank · Dep. Nikah 3 Bln"))
        assertTrue(BankVaultCalculator.isSubAccount("Krom Bank · Extra"))
        assertFalse(BankVaultCalculator.isSubAccount("Krom Bank"))
    }

    @Test
    fun estimateMonthlyInterestAppliesTwentyPercentTax() {
        // Kantong Extra Rp 1.000.000 @ 20% p.a., 30 hari, pajak 20%
        // Gross = 1_000_000 * 0.20 * 30 / 365 = 16438.356 → 16438
        // Tax 20% = 3287.67 → 3288
        // Net = 13150.68 → 13151
        val b = BankVaultCalculator.estimateMonthlyInterest(
            balance = 1_000_000.0,
            interestRatePa = 20.0,
            taxRate = 20.0,
            days = 30
        )
        assertEquals(16438.0, b.gross, 1.0)
        assertEquals(3288.0, b.tax, 1.0)
        assertEquals(13151.0, b.net, 1.0)
    }

    @Test
    fun periodInterestTracksDailyBalanceChangesMidMonth() {
        // Periode tgl 28 Des 2026 = 29 Nov 2026 s/d 28 Des 2026 (30 hari)
        // Saldo awal 20 Nov = Rp 10.000.000 (mengendap 15 hari pertama: 29 Nov - 13 Des)
        // Tgl 14 Des top-up Rp 10.000.000 → saldo Rp 20.000.000 (mengendap 15 hari berikutnya: 14 Des - 28 Des)
        // Rata-rata saldo 30 hari = Rp 15.000.000 @ 6.25% p.a., pajak 20%
        // Gross = 15_000_000 * 0.0625 * 30 / 365 = 77054.7945 → 77055
        // Net = gross * 0.8 = 61643.8356 → 61644
        val list = listOf(
            tx("2026-11-20", "Krom Bank · Tabungan Nikah", 10_000_000.0, "Pemasukan"),
            tx("2026-12-14", "Krom Bank · Tabungan Nikah", 10_000_000.0, "Pemasukan"),
            // Transaksi di akun lain tidak boleh ikut dihitung
            tx("2026-11-20", "BCA", 50_000_000.0, "Pemasukan")
        )
        val b = BankVaultCalculator.calculatePeriodInterest(
            accountName = "Krom Bank · Tabungan Nikah",
            allTransactions = list,
            interestRatePa = 6.25,
            taxRate = 20.0,
            payoutDay = 28,
            targetYm = "2026-12"
        )
        assertEquals(30, b.days)
        assertEquals(77055.0, b.gross, 1.0)
        assertEquals(15411.0, b.tax, 1.0)
        assertEquals(61644.0, b.net, 1.0)
    }

    @Test
    fun depositYieldCalculatesTenorAndTaxCorrectly() {
        // Rp 15.000.000 @ 8.25% p.a., 90 hari, pajak 20%
        // Gross = 15_000_000 * 0.0825 * 90 / 365 = 305136.986 → 305137
        // Tax 20% = 61027.397 → 61027
        // Net = 244109.589 → 244110
        val mat = BankVaultCalculator.computeMaturityDate("2026-10-01", 90)
        assertEquals("2026-12-30", mat)

        val summary = BankVaultCalculator.calculateDepositYield(
            principal = 15_000_000.0,
            interestRatePa = 8.25,
            taxRate = 20.0,
            tenorDays = 90,
            startDate = "2026-10-01",
            maturityDate = mat,
            today = "2026-11-15"
        )
        assertEquals(305137.0, summary.grossInterest, 1.0)
        assertEquals(61027.0, summary.taxAmount, 1.0)
        assertEquals(244110.0, summary.netInterest, 1.0)
        assertEquals(15_244_110.0, summary.totalAtMaturity, 1.0)
        assertEquals(45, summary.daysRemaining)
        assertEquals(0.5f, summary.progress, 0.01f)
    }

    @Test
    fun kromPresetsContainAllFourRequestedPockets() {
        val presets = BankVaultCalculator.kromDefaultPresets("2026-12")
        assertEquals(4, presets.size)

        val main = presets.first { it.pocketType == BankPocketEntity.TYPE_MAIN }
        assertEquals("Krom Bank", main.accountName())
        assertEquals(6.0, main.interestRatePa, 0.001)
        assertEquals(20.0, main.taxRate, 0.001)
        assertEquals(28, main.payoutDay)

        val extra = presets.first { it.pocketType == BankPocketEntity.TYPE_EXTRA }
        assertEquals("Krom Bank · Extra", extra.accountName())
        assertEquals(20.0, extra.interestRatePa, 0.001)
        assertTrue(extra.autoRouteCashback)

        val emergency = presets.first { it.name == "Emergency" }
        assertEquals("Krom Bank · Emergency", emergency.accountName())
        assertEquals(6.25, emergency.interestRatePa, 0.001)
        assertTrue(emergency.autoTransferEnabled)
        assertEquals(150_000.0, emergency.autoTransferAmount, 0.01)

        val nikah = presets.first { it.name == "Tabungan Nikah" }
        assertEquals("Krom Bank · Tabungan Nikah", nikah.accountName())
        assertEquals(6.25, nikah.interestRatePa, 0.001)
        assertTrue(nikah.autoTransferEnabled)
        assertEquals(3_000_000.0, nikah.autoTransferAmount, 0.01)
    }
}
