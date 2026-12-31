package com.catalyst.ai.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.util.Locale

/** Mode menu utama pada layar Investasi & pilihan ticker berjalan di Beranda. */
enum class InvestmentMarketMode(val id: String, val label: String) {
    CRYPTO("crypto", "Crypto"),
    NON_CRYPTO("non_crypto", "Non-Crypto");

    companion object {
        fun fromId(raw: String?): InvestmentMarketMode = when (raw?.trim()?.lowercase()) {
            "non_crypto", "noncrypto", "non-crypto", "saham", "emas" -> NON_CRYPTO
            else -> CRYPTO
        }
    }
}

enum class NonCryptoCategory(val id: String, val prefix: String, val label: String, val defaultUnit: String) {
    ALL("all", "", "Semua", "unit"),
    GOLD("gold", "gold", "Emas & Perak", "gr"),
    IDX("idx", "idx", "Saham IDX", "lbr"),
    US("us", "us", "Saham AS", "lbr"),
    MUTUAL_FUND("mf", "mf", "Reksa Dana", "unit"),
    BOND("bond", "bond", "Obligasi/SBN", "unit"),
    CUSTOM("custom", "nc", "Lainnya", "unit");

    companion object {
        val selectableCategories: List<NonCryptoCategory> = listOf(GOLD, IDX, US, MUTUAL_FUND, BOND, CUSTOM)
    }
}

data class NonCryptoAssetMeta(
    val assetId: String,
    val symbol: String,
    val name: String,
    val category: NonCryptoCategory,
    val unit: String = category.defaultUnit,
    val yahooTicker: String = "",
    val coingeckoMetalId: String = "",
    val metalSpreadMultiplier: Double = 1.0,
    val accentHex: Long = 0xFF0EA5E9
) {
    val hasLiveMarketPrice: Boolean get() = yahooTicker.isNotBlank() || coingeckoMetalId.isNotBlank()

    fun toCoinMeta(): CryptoCoinMeta = CryptoCoinMeta(
        coinId = assetId,
        symbol = symbol,
        name = name,
        indodaxPair = "",
        accentHex = accentHex
    )
}

/**
 * Katalog instrumen Investasi Non-Crypto (Emas/Perak per gram, Saham IDX, Saham AS/ETF,
 * Reksa Dana, Obligasi/SBN) + parser harga live Yahoo Finance v8 & logam mulia CoinGecko.
 * Menggunakan konvensi prefix `coinId` (`gold:`, `idx:`, `us:`, `mf:`, `bond:`, `nc:`)
 * sehingga otomatis sinkron 2 arah ke Google Sheets tanpa perlu deploy ulang Apps Script.
 */
object PopularNonCryptoCatalog {
    const val GRAMS_PER_TROY_OZ = 31.1034768

    val items: List<NonCryptoAssetMeta> = listOf(
        // Emas & Logam Mulia (live via CoinGecko pax-gold / kinesis-silver dibagi 31.1034768 gram)
        NonCryptoAssetMeta(
            assetId = "gold:xau_gram",
            symbol = "EMAS",
            name = "Emas Dunia (per gram)",
            category = NonCryptoCategory.GOLD,
            unit = "gr",
            coingeckoMetalId = "pax-gold",
            metalSpreadMultiplier = 1.0,
            accentHex = 0xFFD97706
        ),
        NonCryptoAssetMeta(
            assetId = "gold:antam",
            symbol = "ANTAM",
            name = "Emas Antam LM (estimasi/gr)",
            category = NonCryptoCategory.GOLD,
            unit = "gr",
            coingeckoMetalId = "pax-gold",
            metalSpreadMultiplier = 1.035,
            accentHex = 0xFFB45309
        ),
        NonCryptoAssetMeta(
            assetId = "gold:xag_gram",
            symbol = "PERAK",
            name = "Perak Dunia (per gram)",
            category = NonCryptoCategory.GOLD,
            unit = "gr",
            coingeckoMetalId = "kinesis-silver",
            metalSpreadMultiplier = 1.0,
            accentHex = 0xFF64748B
        ),

        // Saham Indonesia (IDX) — live IDR via Yahoo Finance v8
        NonCryptoAssetMeta("idx:ihsg", "IHSG", "Indeks Harga Saham Gabungan", NonCryptoCategory.IDX, "poin", yahooTicker = "^JKSE", accentHex = 0xFF0F766E),
        NonCryptoAssetMeta("idx:bbca", "BBCA", "Bank Central Asia", NonCryptoCategory.IDX, "lbr", yahooTicker = "BBCA.JK", accentHex = 0xFF0060AF),
        NonCryptoAssetMeta("idx:bbri", "BBRI", "Bank Rakyat Indonesia", NonCryptoCategory.IDX, "lbr", yahooTicker = "BBRI.JK", accentHex = 0xFF00529B),
        NonCryptoAssetMeta("idx:bmri", "BMRI", "Bank Mandiri", NonCryptoCategory.IDX, "lbr", yahooTicker = "BMRI.JK", accentHex = 0xFF003D79),
        NonCryptoAssetMeta("idx:bbni", "BBNI", "Bank Negara Indonesia", NonCryptoCategory.IDX, "lbr", yahooTicker = "BBNI.JK", accentHex = 0xFF005E6A),
        NonCryptoAssetMeta("idx:tlkm", "TLKM", "Telkom Indonesia", NonCryptoCategory.IDX, "lbr", yahooTicker = "TLKM.JK", accentHex = 0xFFDC2626),
        NonCryptoAssetMeta("idx:asii", "ASII", "Astra International", NonCryptoCategory.IDX, "lbr", yahooTicker = "ASII.JK", accentHex = 0xFF1D4ED8),
        NonCryptoAssetMeta("idx:antm", "ANTM", "Aneka Tambang", NonCryptoCategory.IDX, "lbr", yahooTicker = "ANTM.JK", accentHex = 0xFFB45309),
        NonCryptoAssetMeta("idx:icbp", "ICBP", "Indofood CBP", NonCryptoCategory.IDX, "lbr", yahooTicker = "ICBP.JK", accentHex = 0xFF2563EB),
        NonCryptoAssetMeta("idx:goto", "GOTO", "GoTo Gojek Tokopedia", NonCryptoCategory.IDX, "lbr", yahooTicker = "GOTO.JK", accentHex = 0xFF16A34A),
        NonCryptoAssetMeta("idx:bren", "BREN", "Barito Renewables", NonCryptoCategory.IDX, "lbr", yahooTicker = "BREN.JK", accentHex = 0xFF059669),
        NonCryptoAssetMeta("idx:unvr", "UNVR", "Unilever Indonesia", NonCryptoCategory.IDX, "lbr", yahooTicker = "UNVR.JK", accentHex = 0xFF0284C7),
        NonCryptoAssetMeta("idx:adro", "ADRO", "Alamtri Resources", NonCryptoCategory.IDX, "lbr", yahooTicker = "ADRO.JK", accentHex = 0xFF334155),

        // Saham AS & ETF Global — live USD→IDR via Yahoo Finance v8
        NonCryptoAssetMeta("us:aapl", "AAPL", "Apple Inc.", NonCryptoCategory.US, "lbr", yahooTicker = "AAPL", accentHex = 0xFF334155),
        NonCryptoAssetMeta("us:nvda", "NVDA", "NVIDIA Corp.", NonCryptoCategory.US, "lbr", yahooTicker = "NVDA", accentHex = 0xFF16A34A),
        NonCryptoAssetMeta("us:msft", "MSFT", "Microsoft Corp.", NonCryptoCategory.US, "lbr", yahooTicker = "MSFT", accentHex = 0xFF0284C7),
        NonCryptoAssetMeta("us:googl", "GOOGL", "Alphabet (Google)", NonCryptoCategory.US, "lbr", yahooTicker = "GOOGL", accentHex = 0xFF2563EB),
        NonCryptoAssetMeta("us:tsla", "TSLA", "Tesla Inc.", NonCryptoCategory.US, "lbr", yahooTicker = "TSLA", accentHex = 0xFFDC2626),
        NonCryptoAssetMeta("us:spy", "SPY", "S&P 500 ETF", NonCryptoCategory.US, "unit", yahooTicker = "SPY", accentHex = 0xFF4F46E5),
        NonCryptoAssetMeta("us:qqq", "QQQ", "Nasdaq 100 ETF", NonCryptoCategory.US, "unit", yahooTicker = "QQQ", accentHex = 0xFF7C3AED),

        // Reksa Dana (harga/NAV dapat diperbarui manual kapan saja)
        NonCryptoAssetMeta("mf:rdpu", "RDPU", "Reksa Dana Pasar Uang", NonCryptoCategory.MUTUAL_FUND, "unit", accentHex = 0xFF0D9488),
        NonCryptoAssetMeta("mf:rdpt", "RDPT", "Reksa Dana Pendapatan Tetap", NonCryptoCategory.MUTUAL_FUND, "unit", accentHex = 0xFF0284C7),
        NonCryptoAssetMeta("mf:rds", "RDS", "Reksa Dana Saham", NonCryptoCategory.MUTUAL_FUND, "unit", accentHex = 0xFF7C3AED),
        NonCryptoAssetMeta("mf:rdc", "RDC", "Reksa Dana Campuran", NonCryptoCategory.MUTUAL_FUND, "unit", accentHex = 0xFFEA580C),

        // Obligasi & SBN
        NonCryptoAssetMeta("bond:sbn", "SBN", "SBN Ritel (ORI/SR/SBR/ST)", NonCryptoCategory.BOND, "unit", accentHex = 0xFF059669),
        NonCryptoAssetMeta("bond:fr", "FR", "Obligasi Negara FR", NonCryptoCategory.BOND, "unit", accentHex = 0xFF1E40AF)
    )

    /** Instrumen starter yang otomatis diambil harga live-nya untuk pratinjau & ticker Beranda Non-Crypto. */
    val defaultLiveStarters: List<NonCryptoAssetMeta> = listOf(
        "gold:xau_gram", "gold:antam", "gold:xag_gram",
        "idx:ihsg", "idx:bbca", "idx:bbri", "idx:bmri", "idx:tlkm", "idx:asii",
        "us:aapl", "us:nvda", "us:spy"
    ).mapNotNull { id -> items.firstOrNull { it.assetId == id } }

    fun isNonCryptoId(coinId: String?): Boolean {
        val clean = coinId?.trim()?.lowercase().orEmpty()
        if (clean.isBlank()) return false
        return clean.startsWith("gold:") ||
            clean.startsWith("idx:") ||
            clean.startsWith("us:") ||
            clean.startsWith("mf:") ||
            clean.startsWith("bond:") ||
            clean.startsWith("nc:")
    }

    fun categoryOf(coinId: String?): NonCryptoCategory {
        val clean = coinId?.trim()?.lowercase().orEmpty()
        return when {
            clean.startsWith("gold:") -> NonCryptoCategory.GOLD
            clean.startsWith("idx:") -> NonCryptoCategory.IDX
            clean.startsWith("us:") -> NonCryptoCategory.US
            clean.startsWith("mf:") -> NonCryptoCategory.MUTUAL_FUND
            clean.startsWith("bond:") -> NonCryptoCategory.BOND
            else -> NonCryptoCategory.CUSTOM
        }
    }

    fun findMeta(assetId: String?, symbol: String = ""): NonCryptoAssetMeta? {
        val cleanId = assetId?.trim()?.lowercase().orEmpty()
        val cleanSym = symbol.trim().uppercase()
        items.firstOrNull { it.assetId == cleanId }?.let { return it }
        if (cleanId.startsWith("idx:") && cleanId.length > 4) {
            val ticker = cleanId.removePrefix("idx:").uppercase()
            return NonCryptoAssetMeta(
                assetId = cleanId,
                symbol = cleanSym.ifBlank { ticker },
                name = cleanSym.ifBlank { ticker },
                category = NonCryptoCategory.IDX,
                unit = "lbr",
                yahooTicker = if (ticker.startsWith("^")) ticker else "$ticker.JK",
                accentHex = 0xFF0F766E
            )
        }
        if (cleanId.startsWith("us:") && cleanId.length > 3) {
            val ticker = cleanId.removePrefix("us:").uppercase()
            return NonCryptoAssetMeta(
                assetId = cleanId,
                symbol = cleanSym.ifBlank { ticker },
                name = cleanSym.ifBlank { ticker },
                category = NonCryptoCategory.US,
                unit = "lbr",
                yahooTicker = ticker,
                accentHex = 0xFF2563EB
            )
        }
        return items.firstOrNull { cleanSym.isNotBlank() && it.symbol.equals(cleanSym, ignoreCase = true) }
    }

    fun unitOf(assetId: String?, fallbackSymbol: String = ""): String {
        if (!isNonCryptoId(assetId)) return fallbackSymbol.ifBlank { "koin" }
        return findMeta(assetId, fallbackSymbol)?.unit ?: categoryOf(assetId).defaultUnit
    }

    fun accentHexOf(assetId: String?, symbol: String = ""): Long {
        if (!isNonCryptoId(assetId)) {
            return PopularCryptoCatalog.findMeta(assetId.orEmpty(), symbol)?.accentHex ?: 0xFF8E5BD8
        }
        return findMeta(assetId, symbol)?.accentHex ?: when (categoryOf(assetId)) {
            NonCryptoCategory.GOLD -> 0xFFD97706
            NonCryptoCategory.IDX -> 0xFF0F766E
            NonCryptoCategory.US -> 0xFF2563EB
            NonCryptoCategory.MUTUAL_FUND -> 0xFF0D9488
            NonCryptoCategory.BOND -> 0xFF059669
            else -> 0xFF6366F1
        }
    }

    fun buildCustomAssetMeta(
        name: String,
        symbol: String,
        category: NonCryptoCategory,
        unit: String = ""
    ): NonCryptoAssetMeta {
        val cleanName = name.trim().ifBlank { symbol.trim().ifBlank { "Aset Investasi" } }
        val cleanSym = symbol.trim().uppercase()
            .replace(Regex("""[^A-Z0-9._-]"""), "")
            .take(8)
            .ifBlank {
                cleanName.uppercase(Locale.US)
                    .replace(Regex("""[^A-Z0-9]"""), "")
                    .take(5)
                    .ifBlank { "ASET" }
            }
        val effectiveCat = if (category == NonCryptoCategory.ALL) NonCryptoCategory.CUSTOM else category
        val slug = cleanSym.lowercase(Locale.US)
            .ifBlank { cleanName.lowercase(Locale.US).replace(Regex("""[^a-z0-9]+"""), "-").trim('-') }
        val assetId = "${effectiveCat.prefix}:$slug"
        val yahoo = when (effectiveCat) {
            NonCryptoCategory.IDX -> if (cleanSym.startsWith("^")) cleanSym else "$cleanSym.JK"
            NonCryptoCategory.US -> cleanSym
            else -> ""
        }
        return NonCryptoAssetMeta(
            assetId = assetId,
            symbol = cleanSym,
            name = cleanName,
            category = effectiveCat,
            unit = unit.trim().ifBlank { effectiveCat.defaultUnit },
            yahooTicker = yahoo,
            accentHex = accentHexOf(assetId, cleanSym)
        )
    }

    fun computeMetalGramPriceIdr(ozPriceIdr: Double, spreadMultiplier: Double = 1.0): Double {
        if (!ozPriceIdr.isFinite() || ozPriceIdr <= 0.0) return 0.0
        return (ozPriceIdr / GRAMS_PER_TROY_OZ) * spreadMultiplier.coerceAtLeast(0.1)
    }

    /** Parse respons JSON Yahoo Finance v8 chart menjadi [CryptoMarketQuote] (IDR + USD + sparkline). */
    fun parseYahooChartQuote(
        json: Json,
        rawText: String,
        meta: NonCryptoAssetMeta,
        usdToIdr: Double
    ): CryptoMarketQuote? {
        val root = runCatching { json.parseToJsonElement(rawText).jsonObject }.getOrNull() ?: return null
        val result = (root["chart"] as? JsonObject)
            ?.get("result")
            ?.let { it as? JsonArray }
            ?.firstOrNull() as? JsonObject ?: return null
        val m = result["meta"] as? JsonObject ?: return null
        val rawPrice = m["regularMarketPrice"]?.jsonPrimitive?.doubleOrNull ?: return null
        if (!rawPrice.isFinite() || rawPrice <= 0.0) return null

        val currency = m["currency"]?.jsonPrimitive?.content?.trim()?.uppercase().orEmpty()
        val fx = if (usdToIdr > 0.0) usdToIdr else 16_000.0
        val toIdr = if (currency == "IDR" || meta.category == NonCryptoCategory.IDX) 1.0 else fx

        val rawPrev = m["previousClose"]?.jsonPrimitive?.doubleOrNull
            ?: m["chartPreviousClose"]?.jsonPrimitive?.doubleOrNull
            ?: rawPrice
        val rawHigh = m["regularMarketDayHigh"]?.jsonPrimitive?.doubleOrNull ?: rawPrice
        val rawLow = m["regularMarketDayLow"]?.jsonPrimitive?.doubleOrNull ?: rawPrice
        val changePct = if (rawPrev > 0.0) ((rawPrice - rawPrev) / rawPrev) * 100.0 else 0.0

        val closes = (result["indicators"] as? JsonObject)
            ?.get("quote")
            ?.let { it as? JsonArray }
            ?.firstOrNull()
            ?.let { it as? JsonObject }
            ?.get("close")
            ?.let { it as? JsonArray }
            ?.mapNotNull { it.jsonPrimitive.doubleOrNull?.takeIf { v -> v.isFinite() && v > 0.0 }?.times(toIdr) }
            .orEmpty()

        val priceIdr = rawPrice * toIdr
        val priceUsd = if (currency == "USD") rawPrice else (priceIdr / fx)

        return CryptoMarketQuote(
            coinId = meta.assetId,
            symbol = meta.symbol,
            name = meta.name,
            priceIdr = priceIdr,
            priceUsd = priceUsd,
            change24hPct = changePct,
            high24hIdr = rawHigh * toIdr,
            low24hIdr = rawLow * toIdr,
            sparkline7d = closes.takeLast(28),
            source = "Yahoo Finance"
        )
    }

    /** Parse array timestamp & close dari Yahoo Finance v8 chart menjadi titik grafik interaktif. */
    fun parseYahooChartPoints(
        json: Json,
        rawText: String,
        meta: NonCryptoAssetMeta,
        usdToIdr: Double
    ): List<CryptoChartPoint> {
        val root = runCatching { json.parseToJsonElement(rawText).jsonObject }.getOrNull() ?: return emptyList()
        val result = (root["chart"] as? JsonObject)
            ?.get("result")
            ?.let { it as? JsonArray }
            ?.firstOrNull() as? JsonObject ?: return emptyList()
        val m = result["meta"] as? JsonObject
        val currency = m?.get("currency")?.jsonPrimitive?.content?.trim()?.uppercase().orEmpty()
        val fx = if (usdToIdr > 0.0) usdToIdr else 16_000.0
        val toIdr = if (currency == "IDR" || meta.category == NonCryptoCategory.IDX) 1.0 else fx

        val timestamps = (result["timestamp"] as? JsonArray)
            ?.mapNotNull { it.jsonPrimitive.longOrNull }
            .orEmpty()
        val closes = (result["indicators"] as? JsonObject)
            ?.get("quote")
            ?.let { it as? JsonArray }
            ?.firstOrNull()
            ?.let { it as? JsonObject }
            ?.get("close")
            ?.let { it as? JsonArray }
            ?.map { it.jsonPrimitive.doubleOrNull }
            .orEmpty()

        val n = minOf(timestamps.size, closes.size)
        if (n == 0) return emptyList()
        val pts = ArrayList<CryptoChartPoint>(n)
        for (i in 0 until n) {
            val c = closes[i]
            if (c != null && c.isFinite() && c > 0.0) {
                pts.add(CryptoChartPoint(timestampMs = timestamps[i] * 1000L, priceIdr = c * toIdr))
            }
        }
        return if (pts.size <= 96) pts else {
            val step = (pts.size - 1).toDouble() / 95.0
            (0 until 96).map { idx -> pts[(idx * step).toInt().coerceIn(0, pts.lastIndex)] }
        }
    }
}
