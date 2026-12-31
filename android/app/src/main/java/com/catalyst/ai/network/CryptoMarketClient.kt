package com.catalyst.ai.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

data class CryptoCoinMeta(
    val coinId: String,
    val symbol: String,
    val name: String,
    val indodaxPair: String = "${symbol.lowercase()}_idr",
    val accentHex: Long = 0xFF8E5BD8
)

data class CryptoMarketQuote(
    val coinId: String,
    val symbol: String,
    val name: String,
    val priceIdr: Double,
    val priceUsd: Double,
    val change24hPct: Double,
    val high24hIdr: Double = 0.0,
    val low24hIdr: Double = 0.0,
    val marketCapRank: Int = 0,
    val sparkline7d: List<Double> = emptyList(),
    val source: String = "CoinGecko"
)

data class CryptoChartPoint(
    val timestampMs: Long,
    val priceIdr: Double
)

data class MarketFetchResult(
    val quotes: Map<String, CryptoMarketQuote>,
    val usdToIdr: Double,
    val source: String
)

object PopularCryptoCatalog {
    val items: List<CryptoCoinMeta> = listOf(
        CryptoCoinMeta("bitcoin", "BTC", "Bitcoin", "btc_idr", 0xFFF7931A),
        CryptoCoinMeta("ethereum", "ETH", "Ethereum", "eth_idr", 0xFF627EEA),
        CryptoCoinMeta("solana", "SOL", "Solana", "sol_idr", 0xFF9945FF),
        CryptoCoinMeta("tether", "USDT", "Tether", "usdt_idr", 0xFF26A17B),
        CryptoCoinMeta("binancecoin", "BNB", "BNB", "bnb_idr", 0xFFF3BA2F),
        CryptoCoinMeta("ripple", "XRP", "XRP", "xrp_idr", 0xFF2563EB),
        CryptoCoinMeta("dogecoin", "DOGE", "Dogecoin", "doge_idr", 0xFFC2A633),
        CryptoCoinMeta("cardano", "ADA", "Cardano", "ada_idr", 0xFF0033AD),
        CryptoCoinMeta("the-open-network", "TON", "Toncoin", "ton_idr", 0xFF0098EA),
        CryptoCoinMeta("sui", "SUI", "Sui", "sui_idr", 0xFF4DA2FF),
        CryptoCoinMeta("tron", "TRX", "TRON", "trx_idr", 0xFFEB0029),
        CryptoCoinMeta("avalanche-2", "AVAX", "Avalanche", "avax_idr", 0xFFE84142),
        CryptoCoinMeta("polkadot", "DOT", "Polkadot", "dot_idr", 0xFFE6007A),
        CryptoCoinMeta("chainlink", "LINK", "Chainlink", "link_idr", 0xFF2A5ADA),
        CryptoCoinMeta("polygon-ecosystem-token", "POL", "Polygon (POL)", "pol_idr", 0xFF8247E5),
        CryptoCoinMeta("pepe", "PEPE", "Pepe", "pepe_idr", 0xFF16A34A),
        CryptoCoinMeta("shiba-inu", "SHIB", "Shiba Inu", "shib_idr", 0xFFE11D48),
        CryptoCoinMeta("litecoin", "LTC", "Litecoin", "ltc_idr", 0xFF345D9D),
        CryptoCoinMeta("bitcoin-cash", "BCH", "Bitcoin Cash", "bch_idr", 0xFF0AC18E),
        CryptoCoinMeta("uniswap", "UNI", "Uniswap", "uni_idr", 0xFFFF007A)
    )

    val defaultStarterIds: List<Pair<String, String>> = items.take(4).map { it.coinId to it.symbol }

    fun findMeta(coinId: String, symbol: String = ""): CryptoCoinMeta? {
        val cleanId = coinId.trim().lowercase()
        val cleanSym = symbol.trim().uppercase()
        return items.firstOrNull { it.coinId == cleanId }
            ?: items.firstOrNull { cleanSym.isNotBlank() && it.symbol.equals(cleanSym, ignoreCase = true) }
    }
}

/**
 * Klien harga crypto 100% gratis tanpa API key:
 * 1. CoinGecko Public API (IDR + %24j + sparkline 7H + grafik historis + pencarian)
 * 2. Auto-fallback ke Indodax Public API (`indodax.com/api/summaries`) bila CoinGecko limit/gagal.
 */
class CryptoMarketClient(
    private val http: OkHttpClient,
    private val json: Json,
    private val fxClient: ExchangeRateClient
) {
    private val quoteCache = ConcurrentHashMap<String, Pair<Long, CryptoMarketQuote>>()
    private val chartCache = ConcurrentHashMap<String, Pair<Long, List<CryptoChartPoint>>>()
    @Volatile private var cachedUsdToIdr: Double = DEFAULT_USD_IDR

    suspend fun fetchMarketQuotes(
        coins: List<Pair<String, String>>,
        forceRefresh: Boolean = false
    ): MarketFetchResult = withContext(Dispatchers.IO) {
        val normalized = coins
            .map { it.first.trim().lowercase() to it.second.trim().uppercase() }
            .filter { it.first.isNotBlank() && !PopularNonCryptoCatalog.isNonCryptoId(it.first) }
            .distinctBy { it.first }

        val usdToIdr = runCatching { fxClient.fetchUsdToIdr().usdToIdr }
            .getOrNull()?.takeIf { it > 0.0 }
            ?.also { cachedUsdToIdr = it }
            ?: cachedUsdToIdr

        if (normalized.isEmpty()) {
            return@withContext MarketFetchResult(emptyMap(), usdToIdr, "CoinGecko")
        }

        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            val fromCache = normalized.mapNotNull { (id, _) ->
                quoteCache[id]?.takeIf { now - it.first < QUOTE_CACHE_MS }?.second
            }
            if (fromCache.size == normalized.size) {
                val src = fromCache.map { it.source }.distinct().joinToString(" · ")
                return@withContext MarketFetchResult(fromCache.associateBy { it.coinId }, usdToIdr, src)
            }
        }

        val merged = linkedMapOf<String, CryptoMarketQuote>()
        var primaryError: Throwable? = null

        val idsCsv = normalized.joinToString(",") { it.first }
        runCatching {
            val url = "https://api.coingecko.com/api/v3/coins/markets" +
                "?vs_currency=idr&ids=${URLEncoder.encode(idsCsv, "UTF-8")}" +
                "&order=market_cap_desc&per_page=100&page=1&sparkline=true&price_change_percentage=24h"
            val raw = executeGet(url)
            parseCoinGeckoMarkets(json, raw, usdToIdr)
        }.onSuccess { list ->
            list.forEach { q ->
                merged[q.coinId] = q
                quoteCache[q.coinId] = now to q
            }
        }.onFailure { err ->
            primaryError = err
            Log.w(LOG_TAG, "CoinGecko fallback triggered: ${err.message}")
        }

        val missing = normalized.filter { it.first !in merged }
        if (missing.isNotEmpty()) {
            runCatching {
                val raw = executeGet("https://indodax.com/api/summaries")
                parseIndodaxSummaries(json, raw, missing, usdToIdr)
            }.onSuccess { fallbackList ->
                fallbackList.forEach { q ->
                    merged[q.coinId] = q
                    quoteCache[q.coinId] = now to q
                }
            }.onFailure { err ->
                if (merged.isEmpty()) {
                    val stale = normalized.mapNotNull { quoteCache[it.first]?.second }
                    if (stale.isNotEmpty()) {
                        return@withContext MarketFetchResult(stale.associateBy { it.coinId }, usdToIdr, "Cache")
                    }
                    throw IOException(primaryError?.message ?: err.message ?: "Gagal mengambil harga crypto")
                }
            }
        }

        if (merged.isEmpty()) {
            val stale = normalized.mapNotNull { quoteCache[it.first]?.second }
            if (stale.isNotEmpty()) {
                return@withContext MarketFetchResult(stale.associateBy { it.coinId }, usdToIdr, "Cache")
            }
            throw IOException(primaryError?.message ?: "Data harga crypto tidak tersedia")
        }

        val sources = merged.values.map { it.source }.distinct().joinToString(" · ")
        MarketFetchResult(merged, usdToIdr, sources.ifBlank { "CoinGecko" })
    }

    suspend fun fetchPriceChart(coinId: String, days: String): List<CryptoChartPoint> = withContext(Dispatchers.IO) {
        val cleanId = coinId.trim().lowercase()
        if (PopularNonCryptoCatalog.isNonCryptoId(cleanId)) {
            return@withContext fetchNonCryptoPriceChart(cleanId, days)
        }
        val key = "$cleanId|$days"
        val now = System.currentTimeMillis()
        chartCache[key]?.takeIf { now - it.first < CHART_CACHE_MS }?.let { return@withContext it.second }

        val url = "https://api.coingecko.com/api/v3/coins/${URLEncoder.encode(cleanId, "UTF-8")}" +
            "/market_chart?vs_currency=idr&days=${URLEncoder.encode(days, "UTF-8")}"
        val raw = executeGet(url)
        val points = parseCoinGeckoChartPoints(json, raw)
        if (points.isNotEmpty()) {
            chartCache[key] = now to points
        }
        points
    }

    /**
     * Ambil harga pasar live instrumen Non-Crypto (Emas/Perak per gram via CoinGecko PAXG/KAG
     * + Saham IDX/AS/ETF via Yahoo Finance v8) 100% gratis tanpa API key.
     */
    suspend fun fetchNonCryptoMarketQuotes(
        items: List<NonCryptoAssetMeta>,
        forceRefresh: Boolean = false
    ): MarketFetchResult = withContext(Dispatchers.IO) {
        val uniqueItems = items
            .filter { it.assetId.isNotBlank() && it.hasLiveMarketPrice }
            .distinctBy { it.assetId.lowercase() }

        val usdToIdr = runCatching { fxClient.fetchUsdToIdr().usdToIdr }
            .getOrNull()?.takeIf { it > 0.0 }
            ?.also { cachedUsdToIdr = it }
            ?: cachedUsdToIdr

        if (uniqueItems.isEmpty()) {
            return@withContext MarketFetchResult(emptyMap(), usdToIdr, "Pasar")
        }

        val now = System.currentTimeMillis()
        val merged = linkedMapOf<String, CryptoMarketQuote>()
        val pending = mutableListOf<NonCryptoAssetMeta>()

        for (meta in uniqueItems) {
            val cached = if (!forceRefresh) {
                quoteCache[meta.assetId]?.takeIf { now - it.first < QUOTE_CACHE_MS }?.second
            } else null
            if (cached != null) merged[meta.assetId] = cached else pending.add(meta)
        }

        // 1. Logam mulia (Emas & Perak) via CoinGecko PAXG/KAG (troy oz -> gram)
        val metalItems = pending.filter { it.coingeckoMetalId.isNotBlank() }
        if (metalItems.isNotEmpty()) {
            val metalIds = metalItems.map { it.coingeckoMetalId }.distinct().joinToString(",")
            runCatching {
                val url = "https://api.coingecko.com/api/v3/coins/markets" +
                    "?vs_currency=idr&ids=${URLEncoder.encode(metalIds, "UTF-8")}" +
                    "&order=market_cap_desc&per_page=10&page=1&sparkline=true&price_change_percentage=24h"
                parseCoinGeckoMarkets(json, executeGet(url), usdToIdr)
            }.onSuccess { cgList ->
                val byCgId = cgList.associateBy { it.coinId.lowercase() }
                metalItems.forEach { meta ->
                    val base = byCgId[meta.coingeckoMetalId.lowercase()] ?: return@forEach
                    val gramIdr = PopularNonCryptoCatalog.computeMetalGramPriceIdr(base.priceIdr, meta.metalSpreadMultiplier)
                    val gramHigh = PopularNonCryptoCatalog.computeMetalGramPriceIdr(base.high24hIdr, meta.metalSpreadMultiplier)
                    val gramLow = PopularNonCryptoCatalog.computeMetalGramPriceIdr(base.low24hIdr, meta.metalSpreadMultiplier)
                    val sparkGram = base.sparkline7d.map {
                        PopularNonCryptoCatalog.computeMetalGramPriceIdr(it, meta.metalSpreadMultiplier)
                    }
                    val q = CryptoMarketQuote(
                        coinId = meta.assetId,
                        symbol = meta.symbol,
                        name = meta.name,
                        priceIdr = gramIdr,
                        priceUsd = if (usdToIdr > 0.0) gramIdr / usdToIdr else 0.0,
                        change24hPct = base.change24hPct,
                        high24hIdr = gramHigh,
                        low24hIdr = gramLow,
                        sparkline7d = sparkGram,
                        source = "Spot Emas"
                    )
                    merged[meta.assetId] = q
                    quoteCache[meta.assetId] = now to q
                }
            }.onFailure { err ->
                Log.w(LOG_TAG, "Metal quote error: ${err.message}")
            }
        }

        // 2. Saham IDX, IHSG, Saham AS & ETF via Yahoo Finance v8 (paralel)
        val yahooItems = pending.filter { it.yahooTicker.isNotBlank() }
        if (yahooItems.isNotEmpty()) {
            val fetchedYahoo = coroutineScope {
                yahooItems.map { meta ->
                    async(Dispatchers.IO) {
                        runCatching {
                            val enc = URLEncoder.encode(meta.yahooTicker, "UTF-8")
                            val raw = executeYahooGet("https://query1.finance.yahoo.com/v8/finance/chart/$enc?interval=1d&range=5d")
                            PopularNonCryptoCatalog.parseYahooChartQuote(json, raw, meta, usdToIdr)
                        }.getOrNull()
                    }
                }.awaitAll().filterNotNull()
            }
            fetchedYahoo.forEach { q ->
                merged[q.coinId] = q
                quoteCache[q.coinId] = now to q
            }
        }

        // Fallback ke cache lama untuk item yang gagal diambil
        uniqueItems.forEach { meta ->
            if (meta.assetId !in merged) {
                quoteCache[meta.assetId]?.second?.let { merged[meta.assetId] = it }
            }
        }

        val sources = merged.values.map { it.source }.distinct().joinToString(" · ")
        MarketFetchResult(merged, usdToIdr, sources.ifBlank { "Yahoo Finance · Emas" })
    }

    private suspend fun fetchNonCryptoPriceChart(assetId: String, days: String): List<CryptoChartPoint> {
        val meta = PopularNonCryptoCatalog.findMeta(assetId) ?: return emptyList()
        if (!meta.hasLiveMarketPrice) return emptyList()
        val key = "$assetId|$days"
        val now = System.currentTimeMillis()
        chartCache[key]?.takeIf { now - it.first < CHART_CACHE_MS }?.let { return it.second }

        val usdToIdr = cachedUsdToIdr.takeIf { it > 0.0 } ?: DEFAULT_USD_IDR
        val points = when {
            meta.coingeckoMetalId.isNotBlank() -> {
                val url = "https://api.coingecko.com/api/v3/coins/${URLEncoder.encode(meta.coingeckoMetalId, "UTF-8")}" +
                    "/market_chart?vs_currency=idr&days=${URLEncoder.encode(days, "UTF-8")}"
                parseCoinGeckoChartPoints(json, executeGet(url)).map { pt ->
                    pt.copy(priceIdr = PopularNonCryptoCatalog.computeMetalGramPriceIdr(pt.priceIdr, meta.metalSpreadMultiplier))
                }
            }
            meta.yahooTicker.isNotBlank() -> {
                val (range, interval) = when (days) {
                    "1" -> "1d" to "15m"
                    "7" -> "5d" to "60m"
                    "30" -> "1mo" to "1d"
                    "90" -> "3mo" to "1d"
                    else -> "1y" to "1wk"
                }
                val enc = URLEncoder.encode(meta.yahooTicker, "UTF-8")
                val raw = executeYahooGet("https://query1.finance.yahoo.com/v8/finance/chart/$enc?range=$range&interval=$interval")
                PopularNonCryptoCatalog.parseYahooChartPoints(json, raw, meta, usdToIdr)
            }
            else -> emptyList()
        }
        if (points.isNotEmpty()) {
            chartCache[key] = now to points
        }
        return points
    }

    private fun executeYahooGet(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
            .get()
            .build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IOException("Yahoo HTTP ${resp.code}")
            }
            return text
        }
    }

    suspend fun searchCoins(query: String): List<CryptoCoinMeta> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        val localMatches = if (clean.isBlank()) {
            PopularCryptoCatalog.items
        } else {
            PopularCryptoCatalog.items.filter {
                it.name.contains(clean, ignoreCase = true) ||
                    it.symbol.contains(clean, ignoreCase = true) ||
                    it.coinId.contains(clean, ignoreCase = true)
            }
        }
        if (clean.length < 2) return@withContext localMatches

        val remoteMatches = runCatching {
            val url = "https://api.coingecko.com/api/v3/search?query=${URLEncoder.encode(clean, "UTF-8")}"
            parseCoinGeckoSearch(json, executeGet(url))
        }.getOrDefault(emptyList())

        (localMatches + remoteMatches).distinctBy { it.coinId }.take(30)
    }

    private fun executeGet(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "CatalystAndroid/1.1")
            .get()
            .build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val hint = if (resp.code == 429) "Batas request API tercapai" else "HTTP ${resp.code}"
                throw IOException(hint)
            }
            return text
        }
    }

    companion object {
        private const val LOG_TAG = "CatalystCrypto"
        private const val QUOTE_CACHE_MS = 60_000L
        private const val CHART_CACHE_MS = 180_000L
        private const val DEFAULT_USD_IDR = 16_000.0

        fun parseCoinGeckoMarkets(json: Json, text: String, usdToIdr: Double): List<CryptoMarketQuote> {
            val arr = runCatching { json.parseToJsonElement(text).jsonArray }.getOrNull() ?: return emptyList()
            val fx = if (usdToIdr > 0.0) usdToIdr else DEFAULT_USD_IDR
            return arr.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val coinId = obj["id"]?.jsonPrimitive?.content?.trim()?.lowercase().orEmpty()
                val symbol = obj["symbol"]?.jsonPrimitive?.content?.trim()?.uppercase().orEmpty()
                val name = obj["name"]?.jsonPrimitive?.content?.trim().orEmpty()
                val priceIdr = obj["current_price"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                if (coinId.isBlank() || priceIdr <= 0.0) return@mapNotNull null

                val change24h = obj["price_change_percentage_24h"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val high24h = obj["high_24h"]?.jsonPrimitive?.doubleOrNull ?: priceIdr
                val low24h = obj["low_24h"]?.jsonPrimitive?.doubleOrNull ?: priceIdr
                val rank = obj["market_cap_rank"]?.jsonPrimitive?.intOrNull ?: 0

                val sparkRaw = (obj["sparkline_in_7d"] as? JsonObject)
                    ?.get("price")
                    ?.let { it as? JsonArray }
                    ?.mapNotNull { pt -> pt.jsonPrimitive.doubleOrNull?.takeIf { it.isFinite() && it > 0.0 } }
                    .orEmpty()
                val sparkSampled = downsamplePoints(sparkRaw, 28)

                CryptoMarketQuote(
                    coinId = coinId,
                    symbol = symbol,
                    name = name.ifBlank { symbol },
                    priceIdr = priceIdr,
                    priceUsd = priceIdr / fx,
                    change24hPct = change24h,
                    high24hIdr = high24h,
                    low24hIdr = low24h,
                    marketCapRank = rank,
                    sparkline7d = sparkSampled,
                    source = "CoinGecko"
                )
            }
        }

        fun parseIndodaxSummaries(
            json: Json,
            text: String,
            requestedCoins: List<Pair<String, String>>,
            usdToIdr: Double
        ): List<CryptoMarketQuote> {
            val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return emptyList()
            val tickers = root["tickers"] as? JsonObject ?: return emptyList()
            val prices24h = root["prices_24h"] as? JsonObject
            val fx = if (usdToIdr > 0.0) usdToIdr else DEFAULT_USD_IDR

            return requestedCoins.mapNotNull { (coinId, rawSymbol) ->
                val meta = PopularCryptoCatalog.findMeta(coinId, rawSymbol)
                val symbol = rawSymbol.ifBlank { meta?.symbol.orEmpty() }.uppercase()
                if (symbol.isBlank()) return@mapNotNull null

                val pairKey = meta?.indodaxPair ?: "${symbol.lowercase()}_idr"
                val ticker = tickers[pairKey] as? JsonObject ?: return@mapNotNull null
                val last = ticker["last"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: 0.0
                if (last <= 0.0) return@mapNotNull null

                val high = ticker["high"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: last
                val low = ticker["low"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: last
                val prevKey = "${symbol.lowercase()}idr"
                val prev24h = prices24h?.get(prevKey)?.jsonPrimitive?.content?.toDoubleOrNull() ?: 0.0
                val changePct = if (prev24h > 0.0) ((last - prev24h) / prev24h) * 100.0 else 0.0

                CryptoMarketQuote(
                    coinId = coinId,
                    symbol = symbol,
                    name = meta?.name ?: ticker["name"]?.jsonPrimitive?.content ?: symbol,
                    priceIdr = last,
                    priceUsd = last / fx,
                    change24hPct = changePct,
                    high24hIdr = high,
                    low24hIdr = low,
                    marketCapRank = 0,
                    sparkline7d = emptyList(),
                    source = "Indodax"
                )
            }
        }

        fun parseCoinGeckoChartPoints(json: Json, text: String): List<CryptoChartPoint> {
            val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return emptyList()
            val prices = root["prices"] as? JsonArray ?: return emptyList()
            val raw = prices.mapNotNull { pt ->
                val tuple = pt as? JsonArray ?: return@mapNotNull null
                val ts = tuple.getOrNull(0)?.jsonPrimitive?.longOrNull
                    ?: tuple.getOrNull(0)?.jsonPrimitive?.doubleOrNull?.toLong()
                    ?: return@mapNotNull null
                val price = tuple.getOrNull(1)?.jsonPrimitive?.doubleOrNull
                    ?.takeIf { it.isFinite() && it > 0.0 }
                    ?: return@mapNotNull null
                CryptoChartPoint(timestampMs = ts, priceIdr = price)
            }
            return downsampleChartPoints(raw, 96)
        }

        fun parseCoinGeckoChart(json: Json, text: String): List<Double> =
            parseCoinGeckoChartPoints(json, text).map { it.priceIdr }

        fun downsampleChartPoints(points: List<CryptoChartPoint>, maxPoints: Int): List<CryptoChartPoint> {
            if (points.size <= maxPoints || maxPoints < 2) return points
            val step = (points.size - 1).toDouble() / (maxPoints - 1).toDouble()
            return (0 until maxPoints).map { idx ->
                val srcIdx = (idx * step).toInt().coerceIn(0, points.lastIndex)
                points[srcIdx]
            }
        }

        fun synthesizeSparklineChartPoints(
            prices: List<Double>,
            endTimestampMs: Long = System.currentTimeMillis(),
            spanMs: Long = 7L * 24L * 60L * 60L * 1000L
        ): List<CryptoChartPoint> {
            val clean = prices.filter { it.isFinite() && it > 0.0 }
            if (clean.isEmpty()) return emptyList()
            val endTs = if (endTimestampMs > 0L) endTimestampMs else System.currentTimeMillis()
            if (clean.size == 1) return listOf(CryptoChartPoint(endTs, clean[0]))
            val startTs = endTs - spanMs
            val step = spanMs.toDouble() / (clean.size - 1).toDouble()
            return clean.mapIndexed { idx, price ->
                CryptoChartPoint(
                    timestampMs = startTs + (idx * step).toLong(),
                    priceIdr = price
                )
            }
        }

        fun parseCoinGeckoSearch(json: Json, text: String): List<CryptoCoinMeta> {
            val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return emptyList()
            val coins = root["coins"] as? JsonArray ?: return emptyList()
            return coins.take(20).mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val id = obj["id"]?.jsonPrimitive?.content?.trim()?.lowercase().orEmpty()
                val sym = obj["symbol"]?.jsonPrimitive?.content?.trim()?.uppercase().orEmpty()
                val name = obj["name"]?.jsonPrimitive?.content?.trim().orEmpty()
                if (id.isBlank() || sym.isBlank() || name.isBlank()) return@mapNotNull null
                val known = PopularCryptoCatalog.findMeta(id, sym)
                CryptoCoinMeta(
                    coinId = id,
                    symbol = sym,
                    name = name,
                    indodaxPair = known?.indodaxPair ?: "${sym.lowercase()}_idr",
                    accentHex = known?.accentHex ?: 0xFF8E5BD8
                )
            }
        }

        fun downsamplePoints(points: List<Double>, maxPoints: Int): List<Double> {
            if (points.size <= maxPoints || maxPoints < 2) return points
            val step = (points.size - 1).toDouble() / (maxPoints - 1).toDouble()
            return (0 until maxPoints).map { idx ->
                val srcIdx = (idx * step).toInt().coerceIn(0, points.lastIndex)
                points[srcIdx]
            }
        }
    }
}
