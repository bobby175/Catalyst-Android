package com.catalyst.ai.util

import com.catalyst.ai.data.CryptoAssetEntity
import com.catalyst.ai.data.DashboardDataResponse
import com.catalyst.ai.data.computeWeightedAvgBuyPrice
import com.catalyst.ai.network.CryptoMarketClient
import com.catalyst.ai.ui.screen.formatDetailedTickerRupiah
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CryptoLogicTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    @Test
    fun weightedAverageBuyPrice_computesAccurately() {
        val avg1 = computeWeightedAvgBuyPrice(0.0, 0.0, 0.01, 1_400_000_000.0)
        assertEquals(1_400_000_000.0, avg1, 0.1)

        val avg2 = computeWeightedAvgBuyPrice(0.01, 1_400_000_000.0, 0.01, 1_600_000_000.0)
        assertEquals(1_500_000_000.0, avg2, 0.1)
    }

    @Test
    fun cryptoEntity_computesValuePnlAndSparkline() {
        val entity = CryptoAssetEntity(
            coinId = "bitcoin",
            symbol = "BTC",
            name = "Bitcoin",
            quantity = 0.01,
            avgBuyPriceIdr = 1_400_000_000.0,
            lastPriceIdr = 1_540_000_000.0,
            lastPriceUsd = 96_250.0,
            sparklineCsv = "1400, 1450, 1500, 1540"
        )
        assertTrue(entity.isHolding)
        assertEquals(15_400_000.0, entity.currentValueIdr, 0.1)
        assertEquals(14_000_000.0, entity.costBasisIdr, 0.1)
        assertEquals(1_400_000.0, entity.profitLossIdr, 0.1)
        assertEquals(10.0, entity.profitLossPct, 0.01)
        assertEquals(listOf(1400.0, 1450.0, 1500.0, 1540.0), entity.sparklinePoints())
    }

    @Test
    fun parseCoinGeckoMarkets_extractsPricesAndSparklines() {
        val sample = """
            [
              {
                "id": "bitcoin",
                "symbol": "btc",
                "name": "Bitcoin",
                "current_price": 1542800000,
                "market_cap_rank": 1,
                "high_24h": 1560000000,
                "low_24h": 1490000000,
                "price_change_percentage_24h": 3.42,
                "sparkline_in_7d": { "price": [1480000000, 1500000000, 1542800000] }
              },
              {
                "id": "solana",
                "symbol": "sol",
                "name": "Solana",
                "current_price": 3686000,
                "market_cap_rank": 5,
                "price_change_percentage_24h": -1.24,
                "sparkline_in_7d": { "price": [3800000, 3720000, 3686000] }
              }
            ]
        """.trimIndent()
        val quotes = CryptoMarketClient.parseCoinGeckoMarkets(json, sample, 16_000.0)
        assertEquals(2, quotes.size)
        val btc = quotes[0]
        assertEquals("bitcoin", btc.coinId)
        assertEquals("BTC", btc.symbol)
        assertEquals(1_542_800_000.0, btc.priceIdr, 0.1)
        assertEquals(3.42, btc.change24hPct, 0.01)
        assertEquals(3, btc.sparkline7d.size)
        assertEquals("CoinGecko", btc.source)
    }

    @Test
    fun parseIndodaxSummaries_parsesFallbackPricesAnd24hChange() {
        val sample = """
            {
              "tickers": {
                "btc_idr": { "last": "1550000000", "high": "1570000000", "low": "1500000000", "name": "Bitcoin" },
                "sol_idr": { "last": "3500000", "high": "3600000", "low": "3450000", "name": "Solana" }
              },
              "prices_24h": {
                "btcidr": "1500000000",
                "solidr": "3600000"
              }
            }
        """.trimIndent()
        val quotes = CryptoMarketClient.parseIndodaxSummaries(
            json = json,
            text = sample,
            requestedCoins = listOf("bitcoin" to "BTC", "solana" to "SOL"),
            usdToIdr = 16_000.0
        )
        assertEquals(2, quotes.size)
        assertEquals("Indodax", quotes[0].source)
        assertEquals(1_550_000_000.0, quotes[0].priceIdr, 0.1)
        assertTrue(quotes[0].change24hPct > 3.0)
        assertTrue(quotes[1].change24hPct < 0.0)
    }

    @Test
    fun dashboardDataResponse_handlesOptionalAndPopulatedCryptoField() {
        val withoutCrypto = json.decodeFromString<DashboardDataResponse>("""{"ok":true,"apiVersion":4}""")
        assertTrue(withoutCrypto.ok)
        assertNull(withoutCrypto.crypto)

        val withCrypto = json.decodeFromString<DashboardDataResponse>(
            """{"ok":true,"apiVersion":5,"crypto":[{"id":"c1","coinId":"bitcoin","symbol":"BTC","name":"Bitcoin","quantity":0.01,"avgBuyPriceIdr":1400000000}]}"""
        )
        assertEquals(1, withCrypto.crypto?.size)
        assertEquals("BTC", withCrypto.crypto?.firstOrNull()?.symbol)
    }

    @Test
    fun formatDetailedTickerRupiah_formatsExactRupiahWithoutAbbreviation() {
        val btc = formatDetailedTickerRupiah(1_524_850_000.0)
        assertTrue("Expected full BTC Rupiah, got $btc", btc.contains("1.524.850.000"))
        assertFalse(btc.contains("M"))
        assertFalse(btc.contains("jt"))

        val usdt = formatDetailedTickerRupiah(16_452.0)
        assertTrue("Expected exact USDT Rupiah, got $usdt", usdt.contains("16.452"))

        val micro = formatDetailedTickerRupiah(0.1525)
        assertTrue("Expected micro coin decimals, got $micro", micro.contains("0,1525"))
    }
}
