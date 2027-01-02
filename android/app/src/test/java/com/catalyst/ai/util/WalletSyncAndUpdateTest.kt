package com.catalyst.ai.util

import com.catalyst.ai.data.AccountPrefsDto
import com.catalyst.ai.data.DEFAULT_MONEY_ORDER
import com.catalyst.ai.data.DashboardDataResponse
import com.catalyst.ai.data.ResetAllDataRequest
import com.catalyst.ai.data.ResetAllDataResponse
import com.catalyst.ai.data.TransactionEntity
import com.catalyst.ai.data.normalizeHiddenMoneySections
import com.catalyst.ai.data.normalizeMoneyOrder
import com.catalyst.ai.network.AppUpdateDownloader
import com.catalyst.ai.network.AppUpdateInfo
import com.catalyst.ai.network.AppVersionComparator
import com.catalyst.ai.network.UpdateDownloadState
import com.catalyst.ai.ui.BALANCE_ADJUSTMENT_CATEGORY
import com.catalyst.ai.ui.HistoryViewModel
import com.catalyst.ai.ui.HomeFilter
import com.catalyst.ai.ui.INITIAL_BALANCE_CATEGORY
import com.catalyst.ai.ui.INITIAL_BALANCE_SOURCE
import com.catalyst.ai.ui.Summary
import com.catalyst.ai.ui.isBalanceAdjustmentCategory
import com.catalyst.ai.ui.screen.MoneyDragMath
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WalletSyncAndUpdateTest {

    @Test
    fun `matchesAccountFilter filters strictly per wallet and includes sub-pockets only for parent bank`() {
        val txs = listOf(
            TransactionEntity(id = "1", tanggal = "2026-12-09", tipe = "Pengeluaran", kategori = "Makanan", merchant = "Kopi", deskripsi = "", jumlah = 20000.0, sumber = "manual", akun = "DANA"),
            TransactionEntity(id = "2", tanggal = "2026-12-09", tipe = "Pengeluaran", kategori = "Makanan", merchant = "Sate", deskripsi = "", jumlah = 30000.0, sumber = "manual", akun = "GoPay"),
            TransactionEntity(id = "3", tanggal = "2026-12-09", tipe = "Pengeluaran", kategori = "Belanja", merchant = "QRIS", deskripsi = "", jumlah = 14000.0, sumber = "macrodroid", akun = "Krom Bank"),
            TransactionEntity(id = "4", tanggal = "2026-12-09", tipe = "Pemasukan", kategori = "Bonus", merchant = "Cashback", deskripsi = "", jumlah = 14.0, sumber = "macrodroid", akun = "Krom Bank · Kantong Extra"),
            TransactionEntity(id = "5", tanggal = "2026-12-09", tipe = "Transfer", kategori = "Transfer", merchant = "Auto", deskripsi = "", jumlah = 150000.0, sumber = "pocket-auto", akun = "Krom Bank · Emergency")
        )

        val danaOnly = HistoryViewModel.applyHistoryFilter(txs, HomeFilter(akun = "DANA"))
        assertEquals(listOf("1"), danaOnly.map { it.id })

        val kromAll = HistoryViewModel.applyHistoryFilter(txs, HomeFilter(akun = "Krom Bank"))
        assertEquals(setOf("3", "4", "5"), kromAll.map { it.id }.toSet())

        val extraOnly = HistoryViewModel.applyHistoryFilter(txs, HomeFilter(akun = "Krom Bank · Kantong Extra"))
        assertEquals(listOf("4"), extraOnly.map { it.id })
    }

    @Test
    fun `AppVersionComparator detects newer versionCode and semver accurately`() {
        assertTrue(AppVersionComparator.isUpdateAvailable(3, "3.4.1", 4, "3.4.2"))
        assertTrue(AppVersionComparator.isUpdateAvailable(3, "3.4.1", 3, "3.4.2"))
        assertTrue(AppVersionComparator.isUpdateAvailable(3, "3.4.9", 3, "3.5.0"))
        assertFalse(AppVersionComparator.isUpdateAvailable(3, "3.4.1", 3, "3.4.1"))
        assertFalse(AppVersionComparator.isUpdateAvailable(3, "3.4.1", 2, "3.4.0"))
    }

    @Test
    fun `AccountPrefsDto and AppUpdateInfo serialize cleanly with v8 DashboardDataResponse`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val resp = json.decodeFromString(
            DashboardDataResponse.serializer(),
            """{"ok":true,"apiVersion":8,"accountPrefs":{"accountOrder":["Krom Bank","DANA","GoPay"],"addedAccounts":["Krom Bank","DANA"],"customAccountGroups":{},"updatedAt":1796815000000}}"""
        )
        assertEquals(8, resp.apiVersion)
        assertEquals(listOf("Krom Bank", "DANA", "GoPay"), resp.accountPrefs?.accountOrder)
        assertEquals(listOf("Krom Bank", "DANA"), resp.accountPrefs?.addedAccounts)

        val upd = json.decodeFromString(
            AppUpdateInfo.serializer(),
            """{"versionCode":4,"versionName":"3.4.2","apkUrl":"https://bobby175.github.io/Dashboard/downloads/Catalyst-v3.4.2-release.apk","releaseNotes":"Fitur baru","publishedAt":"2026-12-10"}"""
        )
        assertEquals(4, upd.versionCode)
        assertEquals("3.4.2", upd.versionName)
    }

    @Test
    fun `normalizeMoneyOrder deduplicates, ignores unknown ids, and appends missing defaults`() {
        assertEquals(DEFAULT_MONEY_ORDER, normalizeMoneyOrder(emptyList()))
        assertEquals(
            listOf("vault", "crypto", "debt", "credit", "budget", "goal", "recurring", "envelope"),
            normalizeMoneyOrder(listOf("VAULT", "crypto", "vault", "unknown_card"))
        )
    }

    @Test
    fun `AccountPrefsDto deserializes v9 moneyOrder and remains backward-compatible with v8`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val v9 = json.decodeFromString(
            DashboardDataResponse.serializer(),
            """{"ok":true,"apiVersion":9,"accountPrefs":{"accountOrder":["Krom Bank"],"addedAccounts":["Krom Bank"],"customAccountGroups":{},"moneyOrder":["vault","goal","debt","crypto","budget","recurring","envelope"],"updatedAt":1796999000000}}"""
        )
        assertEquals(9, v9.apiVersion)
        assertEquals(
            listOf("vault", "goal", "debt", "crypto", "budget", "recurring", "envelope"),
            v9.accountPrefs?.moneyOrder
        )

        val v8 = json.decodeFromString(
            DashboardDataResponse.serializer(),
            """{"ok":true,"apiVersion":8,"accountPrefs":{"accountOrder":["DANA"],"addedAccounts":[],"customAccountGroups":{},"updatedAt":1796815000000}}"""
        )
        assertEquals(emptyList<String>(), v8.accountPrefs?.moneyOrder)
    }

    @Test
    fun `AppUpdateDownloader validates APK header, fallback URLs, and progress formatting`() {
        assertTrue(AppUpdateDownloader.isValidApkHeader(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14), 5))
        assertFalse(AppUpdateDownloader.isValidApkHeader("<html".toByteArray(), 5))
        assertFalse(AppUpdateDownloader.isValidApkHeader(byteArrayOf(0x50, 0x4B), 2))

        val urls = AppUpdateDownloader.candidateDownloadUrls(
            "https://www.catalist.cv/downloads/Catalyst-v3.4.4-release.apk"
        )
        assertEquals(
            listOf(
                "https://www.catalist.cv/downloads/Catalyst-v3.4.4-release.apk",
                "https://raw.githubusercontent.com/bobby175/Dashboard/main/downloads/Catalyst-v3.4.4-release.apk"
            ),
            urls
        )

        val legacyUrls = AppUpdateDownloader.candidateDownloadUrls(
            "https://dashboard-catat-keuangan.vercel.app/downloads/Catalyst-v3.4.4-release.apk"
        )
        assertEquals(
            listOf(
                "https://dashboard-catat-keuangan.vercel.app/downloads/Catalyst-v3.4.4-release.apk",
                "https://raw.githubusercontent.com/bobby175/Dashboard/main/downloads/Catalyst-v3.4.4-release.apk"
            ),
            legacyUrls
        )

        val fileApkUrls = AppUpdateDownloader.candidateDownloadUrls(
            "https://raw.githubusercontent.com/bobby175/FileApk/main/Catalyst/Catalyst-v3.9.8-release.apk"
        )
        assertEquals(
            listOf(
                "https://raw.githubusercontent.com/bobby175/FileApk/main/Catalyst/Catalyst-v3.9.8-release.apk",
                "https://github.com/bobby175/FileApk/raw/main/Catalyst/Catalyst-v3.9.8-release.apk"
            ),
            fileApkUrls
        )
        assertTrue(
            com.catalyst.ai.network.AppUpdateChecker.MANIFEST_URLS.first()
                .contains("bobby175/FileApk/main/Catalyst/version.json")
        )

        val dl = UpdateDownloadState.Downloading(
            versionName = "3.4.4",
            downloadedBytes = 10L * 1024L * 1024L,
            totalBytes = 20L * 1024L * 1024L
        )
        assertEquals(50, dl.percent)
        assertTrue(dl.progressLabel().startsWith("50%"))
    }

    @Test
    fun `shouldDeleteCachedUpdateFile removes installed, older, and partial APKs while keeping newer pending APK`() {
        assertTrue(AppUpdateDownloader.shouldDeleteCachedUpdateFile("Catalyst-v3.4.6-release.apk", "3.4.6"))
        assertTrue(AppUpdateDownloader.shouldDeleteCachedUpdateFile("Catalyst-v3.4.5-release.apk", "3.4.6"))
        assertTrue(AppUpdateDownloader.shouldDeleteCachedUpdateFile("Catalyst-v3.4.7-release.apk.part", "3.4.6"))
        assertFalse(AppUpdateDownloader.shouldDeleteCachedUpdateFile("Catalyst-v3.4.7-release.apk", "3.4.6"))
    }

    @Test
    fun `MoneyDragMath supports continuous bottom-to-top and top-to-bottom drag without premature jitter`() {
        val tops = (0 until 7).associateWith { it * 100f }
        val heights = (0 until 7).associateWith { 92f }
        // Bottom item (index 6, center 646): slight 10px upward nudge stays on slot 6
        assertEquals(6, MoneyDragMath.computeDragTargetIndex(636f, 7, tops, heights, 100f, 92f))
        // Dragging directly from bottom (6) straight to top (0)
        assertEquals(0, MoneyDragMath.computeDragTargetIndex(40f, 7, tops, heights, 100f, 92f))
        // Dragging directly from top (0) straight to bottom (6)
        assertEquals(6, MoneyDragMath.computeDragTargetIndex(650f, 7, tops, heights, 100f, 92f))
        // Middle slot (index 2, center 246)
        assertEquals(2, MoneyDragMath.computeDragTargetIndex(245f, 7, tops, heights, 100f, 92f))

        val lastIdx = DEFAULT_MONEY_ORDER.lastIndex
        val movedUp = MoneyDragMath.moveItem(DEFAULT_MONEY_ORDER, lastIdx, 0)
        assertEquals("envelope", movedUp.first())
        assertEquals(DEFAULT_MONEY_ORDER.size, movedUp.size)
        val movedDown = MoneyDragMath.moveItem(movedUp, 0, lastIdx)
        assertEquals(DEFAULT_MONEY_ORDER, movedDown)
    }

    @Test
    fun `InitialBalanceHelper formats input, merges duplicate wallets, builds Saldo Awal transactions, and excludes from flow`() {
        assertEquals("1.500.000", InitialBalanceHelper.formatThousandsInput("1500000"))
        assertEquals(1500000.0, InitialBalanceHelper.parseAmountInput("Rp 1.500.000"), 0.01)
        assertEquals(0.0, InitialBalanceHelper.parseAmountInput(""), 0.01)

        val entries = listOf(
            InitialBalanceEntry("bca", 5_000_000.0),
            InitialBalanceEntry("BCA", 250_000.0),
            InitialBalanceEntry("DANA", 0.0),
            InitialBalanceEntry("Tunai", 300_000.0)
        )
        val sanitized = InitialBalanceHelper.sanitizeEntries(entries)
        assertEquals(3, sanitized.size)
        assertEquals(5_250_000.0, sanitized.first { it.wallet == "BCA" }.amount, 0.01)

        val txs = InitialBalanceHelper.buildTransactions(sanitized, tanggal = "2026-12-21", jam = "08:15")
        assertEquals(2, txs.size)
        assertTrue(txs.all { it.kategori == INITIAL_BALANCE_CATEGORY && it.sumber == INITIAL_BALANCE_SOURCE && it.tipe == "Pemasukan" })
        assertEquals(5_250_000.0, txs.first { it.akun == "BCA" }.jumlah, 0.01)
        assertEquals(300_000.0, txs.first { it.akun == "Tunai" }.jumlah, 0.01)

        assertTrue(isBalanceAdjustmentCategory("Saldo Awal"))
        assertTrue(isBalanceAdjustmentCategory("Transfer"))
        assertFalse(isBalanceAdjustmentCategory("Gaji"))
    }

    @Test
    fun `formatMonthlyAssetGrowth reflects positive green, negative red, zero neutral, and hidden state`() {
        val posSummary = Summary(balance = 12_450_000.0, income = 5_200_000.0, expense = 3_350_000.0)
        assertEquals(1_850_000.0, posSummary.monthlyGrowth, 0.01)
        val pos = formatMonthlyAssetGrowth(posSummary.monthlyGrowth)
        assertEquals(AssetGrowthTrend.POSITIVE, pos.trend)
        assertTrue(pos.text.startsWith("▲ +Rp "))
        assertTrue(pos.text.contains("1.850.000"))

        val negSummary = Summary(balance = 12_450_000.0, income = 3_100_000.0, expense = 3_520_000.0)
        assertEquals(-420_000.0, negSummary.monthlyGrowth, 0.01)
        val neg = formatMonthlyAssetGrowth(negSummary.monthlyGrowth)
        assertEquals(AssetGrowthTrend.NEGATIVE, neg.trend)
        assertTrue(neg.text.startsWith("▼ -Rp "))
        assertTrue(neg.text.contains("420.000"))

        val zero = formatMonthlyAssetGrowth(0.0)
        assertEquals(AssetGrowthTrend.NEUTRAL, zero.trend)
        assertEquals("Rp 0", zero.text)

        val nan = formatMonthlyAssetGrowth(Double.NaN)
        assertEquals(AssetGrowthTrend.NEUTRAL, nan.trend)

        val hidden = formatMonthlyAssetGrowth(1_850_000.0, hidden = true)
        assertEquals(AssetGrowthTrend.NEUTRAL, hidden.trend)
        assertEquals("••••", hidden.text)

        // Dengan currentBalance: tampilkan persentase pertumbuhan di dalam pil
        val withStartAsset = formatMonthlyAssetGrowth(growth = 1_850_000.0, currentBalance = 11_850_000.0)
        assertEquals(AssetGrowthTrend.POSITIVE, withStartAsset.trend)
        assertEquals("+19%", withStartAsset.percentText)
        assertTrue(withStartAsset.text.contains("(+19%)"))

        val firstMonthFallback = formatMonthlyAssetGrowth(growth = 31_908_871.0, currentBalance = 30_532_527.0)
        assertEquals(AssetGrowthTrend.POSITIVE, firstMonthFallback.trend)
        assertEquals("+105%", firstMonthFallback.percentText)

        // Perbandingan bulan ini vs bulan lalu (MoM)
        val momUp = formatMomDelta(current = 11_200_000.0, previous = 10_000_000.0)
        assertEquals(AssetGrowthTrend.POSITIVE, momUp.trend)
        assertEquals("+12% dari bln lalu", momUp.text)

        val momDown = formatMomDelta(current = 2_400_000.0, previous = 2_500_000.0)
        assertEquals(AssetGrowthTrend.NEGATIVE, momDown.trend)
        assertEquals("-4% dari bln lalu", momDown.text)

        val momNoPrev = formatMomDelta(current = 5_000_000.0, previous = 0.0)
        assertEquals(AssetGrowthTrend.NEUTRAL, momNoPrev.trend)
        assertEquals("Bulan ini", momNoPrev.text)

        val momHidden = formatMomDelta(current = 5_000_000.0, previous = 4_000_000.0, hidden = true)
        assertEquals("••••", momHidden.text)
    }

    @Test
    fun `ResetAllDataRequest and ResetAllDataResponse serialize cleanly for Code gs v10`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val req = ResetAllDataRequest(secret = "secret1234", includeReception = false)
        val encoded = json.encodeToString(ResetAllDataRequest.serializer(), req)
        assertTrue(encoded.contains(""""action":"resetAllData""""))
        assertTrue(encoded.contains(""""includeReception":false"""))

        val v10 = json.decodeFromString(
            ResetAllDataResponse.serializer(),
            """{"ok":true,"apiVersion":10,"includeReception":false,"totalCleared":42}"""
        )
        assertTrue(v10.ok)
        assertEquals(10, v10.apiVersion)
        assertEquals(42, v10.totalCleared)
        assertFalse(v10.includeReception)

        val v9LegacyErr = json.decodeFromString(
            ResetAllDataResponse.serializer(),
            """{"ok":false,"error":"Missing transaction"}"""
        )
        assertFalse(v9LegacyErr.ok)
        assertEquals("Missing transaction", v9LegacyErr.error)
    }

    @Test
    fun `normalizeHiddenMoneySections keeps at least one card visible and Penyesuaian Saldo is excluded from flow`() {
        assertEquals(emptyList<String>(), normalizeHiddenMoneySections(emptyList()))
        assertEquals(
            listOf("crypto", "envelope"),
            normalizeHiddenMoneySections(listOf("CRYPTO", "crypto", "unknown", "envelope"))
        )
        // Trying to hide all 7 cards keeps at least 1 visible
        assertEquals(DEFAULT_MONEY_ORDER.size - 1, normalizeHiddenMoneySections(DEFAULT_MONEY_ORDER).size)

        assertTrue(isBalanceAdjustmentCategory(BALANCE_ADJUSTMENT_CATEGORY))
        assertTrue(isBalanceAdjustmentCategory("Penyesuaian Saldo"))

        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val v11 = json.decodeFromString(
            DashboardDataResponse.serializer(),
            """{"ok":true,"apiVersion":11,"accountPrefs":{"accountOrder":["Krom Bank"],"addedAccounts":["Krom Bank"],"customAccountGroups":{},"moneyOrder":["debt","vault"],"hiddenMoneySections":["crypto","envelope"],"updatedAt":1797900000000}}"""
        )
        assertEquals(11, v11.apiVersion)
        assertEquals(listOf("crypto", "envelope"), v11.accountPrefs?.hiddenMoneySections)
    }
}
