package com.catalyst.ai.util

import com.catalyst.ai.data.AccountPrefsDto
import com.catalyst.ai.data.CustomCategoryDto
import com.catalyst.ai.data.DashboardDataResponse
import com.catalyst.ai.network.AppVersionComparator
import com.catalyst.ai.network.CryptoChartPoint
import com.catalyst.ai.network.CryptoMarketClient
import com.catalyst.ai.ui.CustomCategoryRegistry
import com.catalyst.ai.ui.allCategoryNames
import com.catalyst.ai.ui.generateCategoryIconLocally
import com.catalyst.ai.ui.isSafeSvgPathSyntax
import com.catalyst.ai.ui.normalizeCustomCategories
import com.catalyst.ai.ui.sanitizeCustomCategory
import com.catalyst.ai.ui.screen.formatChartTimestamp
import com.catalyst.ai.ui.styleForCategory
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomCategoryAndChartTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        encodeDefaults = true
    }

    @After
    fun tearDown() {
        CustomCategoryRegistry.update(emptyList())
    }

    @Test
    fun isSafeSvgPathSyntax_acceptsValidVectorPathsAndRejectsUnsafeInput() {
        assertTrue(isSafeSvgPathSyntax("M4 6h12v7a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5V6z"))
        assertTrue(isSafeSvgPathSyntax("m12 2 3.09 6.26L22 9.27l-5 4.87z"))

        assertFalse(isSafeSvgPathSyntax(""))
        assertFalse(isSafeSvgPathSyntax("L10 10")) // must start with M/m
        assertFalse(isSafeSvgPathSyntax("M0 0<script>alert(1)</script>"))
        assertFalse(isSafeSvgPathSyntax("M0 0\" onclick=\"evil()\""))
        assertFalse(isSafeSvgPathSyntax("M" + "1 2 ".repeat(400))) // exceeds 1200 chars
    }

    @Test
    fun sanitizeAndNormalizeCustomCategories_deduplicatesAndSanitizesFields() {
        assertNull(sanitizeCustomCategory(CustomCategoryDto(name = "   ")))

        val dirty = listOf(
            CustomCategoryDto(
                name = "  Kopi   Harian  ",
                svgPath = "M4 6h12v7a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5V6z",
                iconKey = "Coffee!",
                emoji = "☕",
                tintHex = "#92400e",
                bgHex = "invalid",
                createdAt = 1_798_000_000_000L
            ),
            CustomCategoryDto(
                name = "kopi harian", // duplicate case-insensitively
                svgPath = "M1 1L20 20",
                iconKey = "star",
                emoji = "⭐"
            ),
            CustomCategoryDto(
                name = "Kucing",
                svgPath = "<svg>bad</svg>", // unsafe SVG stripped cleanly
                iconKey = "pets",
                emoji = "🐾",
                tintHex = "#C2410C",
                bgHex = "#FFEDD5"
            )
        )

        val cleaned = normalizeCustomCategories(dirty)
        assertEquals(2, cleaned.size)

        val kopi = cleaned[0]
        assertEquals("Kopi Harian", kopi.name)
        assertEquals("coffee", kopi.iconKey)
        assertTrue(kopi.svgPath.startsWith("M4 6"))
        assertEquals("#92400E", kopi.tintHex)
        assertEquals("#EDE9FE", kopi.bgHex)

        val kucing = cleaned[1]
        assertEquals("Kucing", kucing.name)
        assertEquals("", kucing.svgPath)
        assertEquals("pets", kucing.iconKey)
    }

    @Test
    fun generateCategoryIconLocally_matchesIndonesianKeywordsDeterministically() {
        val kopi = generateCategoryIconLocally("Ngopi Sore")
        assertEquals("coffee", kopi.iconKey)
        assertEquals("☕", kopi.emoji)

        val pet = generateCategoryIconLocally("Pakan Kucing")
        assertEquals("pets", pet.iconKey)

        val bbm = generateCategoryIconLocally("Bensin Pertamax")
        assertEquals("fuel", bbm.iconKey)

        val skincare = generateCategoryIconLocally("Skincare Rutin")
        assertEquals("spa", skincare.iconKey)

        val fallback1 = generateCategoryIconLocally("Hobi Unik XYZ")
        val fallback2 = generateCategoryIconLocally("Hobi Unik XYZ")
        assertEquals(fallback1.iconKey, fallback2.iconKey)
        assertEquals(fallback1.tintHex, fallback2.tintHex)
    }

    @Test
    fun customCategoryRegistry_resolvesStyleAndMergesCategoryOptionsBeforeLainnya() {
        val custom = CustomCategoryDto(
            name = "Kopi",
            svgPath = "M4 6h12v7a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5V6z",
            iconKey = "coffee",
            emoji = "☕",
            tintHex = "#92400E",
            bgHex = "#FEF3C7",
            createdAt = 1_798_100_000_000L
        )
        CustomCategoryRegistry.update(listOf(custom))

        val names = allCategoryNames()
        assertTrue(names.contains("Kopi"))
        assertEquals("Lainnya", names.last())
        assertTrue(names.indexOf("Kopi") < names.indexOf("Lainnya"))

        val style = styleForCategory("kopi")
        assertTrue(style.isCustom)
        assertEquals(custom.svgPath, style.svgPath)
        assertEquals("☕", style.emoji)
    }

    @Test
    fun dashboardDataResponse_v13SerializesAndDeserializesCustomCategoriesBackwardCompatibly() {
        val v13 = json.decodeFromString(
            DashboardDataResponse.serializer(),
            """
            {
              "ok": true,
              "apiVersion": 13,
              "accountPrefs": {
                "accountOrder": ["Krom Bank", "DANA"],
                "addedAccounts": ["Krom Bank"],
                "customAccountGroups": {},
                "moneyOrder": ["vault", "crypto"],
                "hiddenMoneySections": [],
                "customCategories": [
                  {
                    "name": "Kopi",
                    "svgPath": "M4 6h12v7a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5V6z",
                    "iconKey": "coffee",
                    "emoji": "☕",
                    "tintHex": "#92400E",
                    "bgHex": "#FEF3C7",
                    "createdAt": 1798123000000
                  }
                ],
                "updatedAt": 1798123000000
              }
            }
            """.trimIndent()
        )
        assertEquals(13, v13.apiVersion)
        val cats = v13.accountPrefs?.customCategories.orEmpty()
        assertEquals(1, cats.size)
        assertEquals("Kopi", cats[0].name)
        assertEquals("coffee", cats[0].iconKey)

        // Round-trip encode
        val prefs = AccountPrefsDto(
            accountOrder = listOf("Tunai"),
            customCategories = cats,
            updatedAt = 1_798_123_000_000L
        )
        val encoded = json.encodeToString(AccountPrefsDto.serializer(), prefs)
        assertTrue(encoded.contains(""""customCategories""""))
        assertTrue(encoded.contains(""""Kopi""""))

        // Backward compatible with v11 payload lacking customCategories
        val v11 = json.decodeFromString(
            DashboardDataResponse.serializer(),
            """{"ok":true,"apiVersion":11,"accountPrefs":{"accountOrder":["Tunai"],"updatedAt":1797900000000}}"""
        )
        assertNotNull(v11.accountPrefs)
        assertEquals(emptyList<CustomCategoryDto>(), v11.accountPrefs?.customCategories)
    }

    @Test
    fun parseCoinGeckoChartPoints_preservesTimestampsAndDownsamplesLongSeries() {
        val rawTuples = (0 until 200).joinToString(",") { i ->
            val ts = 1_798_000_000_000L + i * 300_000L
            val price = 1_500_000_000.0 + i * 1_000_000.0
            "[$ts,$price]"
        }
        val payload = """{"prices":[$rawTuples]}"""

        val points = CryptoMarketClient.parseCoinGeckoChartPoints(json, payload)
        assertEquals(96, points.size)
        assertEquals(1_798_000_000_000L, points.first().timestampMs)
        assertEquals(1_500_000_000.0, points.first().priceIdr, 0.1)
        assertEquals(1_798_000_000_000L + 199 * 300_000L, points.last().timestampMs)
        assertEquals(1_500_000_000.0 + 199 * 1_000_000.0, points.last().priceIdr, 0.1)

        // Strictly increasing timestamps
        for (i in 1 until points.size) {
            assertTrue(points[i].timestampMs > points[i - 1].timestampMs)
        }
    }

    @Test
    fun synthesizeSparklineChartPoints_andFormatChartTimestamp_workForScrubbing() {
        val endMs = 1_798_120_000_000L
        val spanMs = 7L * 24L * 60L * 60L * 1000L
        val pts: List<CryptoChartPoint> = CryptoMarketClient.synthesizeSparklineChartPoints(
            prices = listOf(100.0, 110.0, 125.0, 120.0),
            endTimestampMs = endMs,
            spanMs = spanMs
        )
        assertEquals(4, pts.size)
        assertEquals(endMs - spanMs, pts.first().timestampMs)
        assertEquals(endMs, pts.last().timestampMs)

        val intradayLabel = formatChartTimestamp(endMs, "1")
        assertTrue("Expected time separator ':' in $intradayLabel", intradayLabel.contains(":"))
        assertTrue("Expected dot separator in $intradayLabel", intradayLabel.contains("·"))

        val yearlyLabel = formatChartTimestamp(endMs, "365")
        assertFalse("Yearly label should show date without HH:mm, got $yearlyLabel", yearlyLabel.contains(":"))
        assertEquals("", formatChartTimestamp(0L, "1"))
    }

    @Test
    fun appVersionComparator_detects385UpdateOver384() {
        assertTrue(AppVersionComparator.isUpdateAvailable(23, "3.8.4", 24, "3.8.5"))
        assertFalse(AppVersionComparator.isUpdateAvailable(24, "3.8.5", 24, "3.8.5"))
    }
}
