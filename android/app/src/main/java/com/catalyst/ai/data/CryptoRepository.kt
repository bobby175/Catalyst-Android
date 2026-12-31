package com.catalyst.ai.data

import com.catalyst.ai.network.CryptoChartPoint
import com.catalyst.ai.network.CryptoCoinMeta
import com.catalyst.ai.network.CryptoMarketClient
import com.catalyst.ai.network.CryptoMarketQuote
import com.catalyst.ai.network.MarketFetchResult
import com.catalyst.ai.network.PopularCryptoCatalog
import com.catalyst.ai.network.PopularNonCryptoCatalog
import com.catalyst.ai.network.WebhookClient
import com.catalyst.ai.util.nowHHmm
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.Flow

class CryptoRepository(
    private val dao: CryptoDao,
    private val marketClient: CryptoMarketClient,
    private val txRepo: TransactionRepository,
    private val webhook: WebhookClient,
    private val pendingUpload: PendingIdStore
) {
    fun observeAll(): Flow<List<CryptoAssetEntity>> = dao.observeAll()

    suspend fun getAll(): List<CryptoAssetEntity> = dao.getAll()

    suspend fun findById(id: String): CryptoAssetEntity? = dao.findById(id)

    suspend fun findByCoinId(coinId: String): CryptoAssetEntity? = dao.findByCoinId(coinId.trim().lowercase())

    suspend fun getAlertEnabled(): List<CryptoAssetEntity> = dao.getAlertEnabled()

    suspend fun markAlerted(id: String, ts: Long = System.currentTimeMillis()) {
        dao.updateLastAlerted(id, ts)
    }

    suspend fun upsertWatchlistCoin(meta: CryptoCoinMeta, quote: CryptoMarketQuote? = null): CryptoAssetEntity {
        val cleanId = meta.coinId.trim().lowercase()
        val existing = dao.findByCoinId(cleanId)
        val now = System.currentTimeMillis()
        val updated = if (existing != null) {
            existing.copy(
                symbol = meta.symbol.trim().uppercase().ifBlank { existing.symbol },
                name = meta.name.trim().ifBlank { existing.name },
                lastPriceIdr = quote?.priceIdr ?: existing.lastPriceIdr,
                lastPriceUsd = quote?.priceUsd ?: existing.lastPriceUsd,
                change24hPct = quote?.change24hPct ?: existing.change24hPct,
                high24hIdr = quote?.high24hIdr ?: existing.high24hIdr,
                low24hIdr = quote?.low24hIdr ?: existing.low24hIdr,
                marketCapRank = quote?.marketCapRank ?: existing.marketCapRank,
                sparklineCsv = quote?.sparkline7d?.takeIf { it.isNotEmpty() }?.joinToString(",") ?: existing.sparklineCsv,
                priceSource = quote?.source ?: existing.priceSource,
                priceUpdatedAt = if (quote != null) now else existing.priceUpdatedAt,
                updatedAt = now
            )
        } else {
            CryptoAssetEntity(
                coinId = cleanId,
                symbol = meta.symbol.trim().uppercase(),
                name = meta.name.trim(),
                lastPriceIdr = quote?.priceIdr ?: 0.0,
                lastPriceUsd = quote?.priceUsd ?: 0.0,
                change24hPct = quote?.change24hPct ?: 0.0,
                high24hIdr = quote?.high24hIdr ?: 0.0,
                low24hIdr = quote?.low24hIdr ?: 0.0,
                marketCapRank = quote?.marketCapRank ?: 0,
                sparklineCsv = quote?.sparkline7d?.joinToString(",").orEmpty(),
                priceSource = quote?.source.orEmpty(),
                priceUpdatedAt = if (quote != null) now else 0L
            )
        }
        dao.upsert(updated)
        pushToCloud(updated)
        return updated
    }

    suspend fun recordBuy(
        meta: CryptoCoinMeta,
        buyQty: Double,
        buyPriceIdr: Double,
        catatan: String = "",
        recordWalletTx: Boolean = false,
        akun: String = "Lainnya",
        quote: CryptoMarketQuote? = null
    ): Result<CryptoAssetEntity> = runCatching {
        require(buyQty > 0.0) { "Jumlah koin harus lebih dari 0" }
        require(buyPriceIdr >= 0.0) { "Harga beli tidak valid" }

        val cleanId = meta.coinId.trim().lowercase()
        val existing = dao.findByCoinId(cleanId)
        val oldQty = existing?.quantity ?: 0.0
        val oldAvg = existing?.avgBuyPriceIdr ?: 0.0
        val newQty = oldQty + buyQty
        val newAvg = computeWeightedAvgBuyPrice(oldQty, oldAvg, buyQty, buyPriceIdr)
        val now = System.currentTimeMillis()
        val effectiveNote = catatan.trim().ifBlank { existing?.catatan.orEmpty() }

        val updated = if (existing != null) {
            existing.copy(
                symbol = meta.symbol.trim().uppercase().ifBlank { existing.symbol },
                name = meta.name.trim().ifBlank { existing.name },
                quantity = newQty,
                avgBuyPriceIdr = newAvg,
                catatan = effectiveNote,
                lastPriceIdr = quote?.priceIdr ?: existing.lastPriceIdr.takeIf { it > 0 } ?: buyPriceIdr,
                lastPriceUsd = quote?.priceUsd ?: existing.lastPriceUsd,
                change24hPct = quote?.change24hPct ?: existing.change24hPct,
                high24hIdr = quote?.high24hIdr ?: existing.high24hIdr,
                low24hIdr = quote?.low24hIdr ?: existing.low24hIdr,
                marketCapRank = quote?.marketCapRank ?: existing.marketCapRank,
                sparklineCsv = quote?.sparkline7d?.takeIf { it.isNotEmpty() }?.joinToString(",") ?: existing.sparklineCsv,
                priceSource = quote?.source ?: existing.priceSource,
                priceUpdatedAt = if (quote != null) now else existing.priceUpdatedAt,
                updatedAt = now
            )
        } else {
            CryptoAssetEntity(
                coinId = cleanId,
                symbol = meta.symbol.trim().uppercase(),
                name = meta.name.trim(),
                quantity = newQty,
                avgBuyPriceIdr = newAvg,
                catatan = effectiveNote,
                lastPriceIdr = quote?.priceIdr ?: buyPriceIdr,
                lastPriceUsd = quote?.priceUsd ?: 0.0,
                change24hPct = quote?.change24hPct ?: 0.0,
                high24hIdr = quote?.high24hIdr ?: 0.0,
                low24hIdr = quote?.low24hIdr ?: 0.0,
                marketCapRank = quote?.marketCapRank ?: 0,
                sparklineCsv = quote?.sparkline7d?.joinToString(",").orEmpty(),
                priceSource = quote?.source.orEmpty(),
                priceUpdatedAt = if (quote != null) now else 0L
            )
        }

        dao.upsert(updated)
        pushToCloud(updated)

        val totalIdr = buyQty * buyPriceIdr
        if (recordWalletTx && totalIdr > 0.0) {
            val tx = TransactionEntity(
                tanggal = todayIso(),
                jam = nowHHmm(),
                tipe = "Pengeluaran",
                kategori = "Investasi",
                akun = akun.ifBlank { "Lainnya" },
                merchant = "Beli ${updated.symbol}",
                deskripsi = effectiveNote.ifBlank { "Beli ${formatQtyText(buyQty)} ${updated.symbol} @ Rp ${buyPriceIdr.toLong()}" },
                jumlah = totalIdr,
                sumber = "crypto:${updated.id}"
            )
            txRepo.saveAndSync(tx)
        }
        updated
    }

    suspend fun recordSell(
        id: String,
        sellQty: Double,
        sellPriceIdr: Double,
        catatan: String = "",
        recordWalletTx: Boolean = false,
        akun: String = "Lainnya"
    ): Result<CryptoAssetEntity> = runCatching {
        val current = dao.findById(id) ?: error("Aset crypto tidak ditemukan")
        require(sellQty > 0.0) { "Jumlah jual harus lebih dari 0" }
        require(current.quantity > 0.0) { "Kamu belum memiliki ${current.symbol}" }
        val effectiveSell = sellQty.coerceAtMost(current.quantity)
        val remaining = (current.quantity - effectiveSell).let { if (it < 1e-10) 0.0 else it }

        val updated = current.copy(
            quantity = remaining,
            avgBuyPriceIdr = if (remaining == 0.0) 0.0 else current.avgBuyPriceIdr,
            catatan = catatan.trim().ifBlank { current.catatan },
            updatedAt = System.currentTimeMillis()
        )
        dao.upsert(updated)
        pushToCloud(updated)

        val totalProceeds = effectiveSell * sellPriceIdr.coerceAtLeast(0.0)
        if (recordWalletTx && totalProceeds > 0.0) {
            val tx = TransactionEntity(
                tanggal = todayIso(),
                jam = nowHHmm(),
                tipe = "Pemasukan",
                kategori = "Investasi",
                akun = akun.ifBlank { "Lainnya" },
                merchant = "Jual ${current.symbol}",
                deskripsi = "Jual ${formatQtyText(effectiveSell)} ${current.symbol} @ Rp ${sellPriceIdr.toLong()}",
                jumlah = totalProceeds,
                sumber = "crypto:${current.id}"
            )
            txRepo.saveAndSync(tx)
        }
        updated
    }

    suspend fun updateHoldingAndAlert(
        id: String,
        quantity: Double,
        avgBuyPriceIdr: Double,
        catatan: String,
        alertHighIdr: Double,
        alertLowIdr: Double,
        alertEnabled: Boolean
    ): Result<CryptoAssetEntity> = runCatching {
        val current = dao.findById(id) ?: error("Aset tidak ditemukan")
        val cleanQty = quantity.coerceAtLeast(0.0).let { if (it < 1e-10) 0.0 else it }
        val updated = current.copy(
            quantity = cleanQty,
            avgBuyPriceIdr = if (cleanQty == 0.0) 0.0 else avgBuyPriceIdr.coerceAtLeast(0.0),
            catatan = catatan.trim(),
            alertHighIdr = alertHighIdr.coerceAtLeast(0.0),
            alertLowIdr = alertLowIdr.coerceAtLeast(0.0),
            alertEnabled = alertEnabled && (alertHighIdr > 0.0 || alertLowIdr > 0.0),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsert(updated)
        pushToCloud(updated)
        updated
    }

    suspend fun updateManualPrice(
        id: String,
        currentPriceIdr: Double
    ): Result<CryptoAssetEntity> = runCatching {
        val current = dao.findById(id) ?: error("Aset tidak ditemukan")
        require(currentPriceIdr > 0.0) { "Harga pasar harus lebih dari 0" }
        val prev = current.lastPriceIdr.takeIf { it > 0.0 } ?: current.avgBuyPriceIdr
        val changePct = if (prev > 0.0) ((currentPriceIdr - prev) / prev) * 100.0 else 0.0
        val now = System.currentTimeMillis()
        val updated = current.copy(
            lastPriceIdr = currentPriceIdr,
            change24hPct = changePct,
            priceSource = "Manual",
            priceUpdatedAt = now,
            updatedAt = now
        )
        dao.upsert(updated)
        updated
    }

    suspend fun delete(id: String) {
        dao.delete(id)
        pendingUpload.remove(id)
        if (webhook.isConfigured) {
            runCatching { webhook.deleteCrypto(id) }
        }
    }

    suspend fun refreshPrices(forceRefresh: Boolean = false): Result<MarketFetchResult> = runCatching {
        val saved = dao.getAll()
        val savedCrypto = saved.filterNot { PopularNonCryptoCatalog.isNonCryptoId(it.coinId) }
        val savedNonCryptoMetas = saved
            .filter { PopularNonCryptoCatalog.isNonCryptoId(it.coinId) }
            .mapNotNull { PopularNonCryptoCatalog.findMeta(it.coinId, it.symbol) }

        val requestCoins = (savedCrypto.map { it.coinId to it.symbol } + PopularCryptoCatalog.defaultStarterIds)
            .distinctBy { it.first.lowercase() }
        val requestNonCrypto = (savedNonCryptoMetas + PopularNonCryptoCatalog.defaultLiveStarters)
            .distinctBy { it.assetId.lowercase() }

        val cryptoRes = runCatching {
            marketClient.fetchMarketQuotes(requestCoins, forceRefresh = forceRefresh)
        }
        val nonCryptoRes = runCatching {
            marketClient.fetchNonCryptoMarketQuotes(requestNonCrypto, forceRefresh = forceRefresh)
        }

        val combinedQuotes = linkedMapOf<String, CryptoMarketQuote>()
        cryptoRes.getOrNull()?.quotes?.let { combinedQuotes.putAll(it) }
        nonCryptoRes.getOrNull()?.quotes?.let { combinedQuotes.putAll(it) }

        if (combinedQuotes.isEmpty() && cryptoRes.isFailure) {
            throw cryptoRes.exceptionOrNull()!!
        }

        val usdToIdr = cryptoRes.getOrNull()?.usdToIdr
            ?: nonCryptoRes.getOrNull()?.usdToIdr
            ?: 16_000.0
        val combinedSource = listOfNotNull(
            cryptoRes.getOrNull()?.source?.takeIf { it.isNotBlank() },
            nonCryptoRes.getOrNull()?.source?.takeIf { it.isNotBlank() }
        ).distinct().joinToString(" · ").ifBlank { "CoinGecko" }

        val fetched = MarketFetchResult(
            quotes = combinedQuotes,
            usdToIdr = usdToIdr,
            source = combinedSource
        )
        val now = System.currentTimeMillis()

        if (saved.isNotEmpty()) {
            val updatedList = saved.mapNotNull { asset ->
                val q = fetched.quotes[asset.coinId.lowercase()] ?: fetched.quotes[asset.coinId] ?: return@mapNotNull null
                asset.copy(
                    symbol = q.symbol.ifBlank { asset.symbol },
                    name = q.name.ifBlank { asset.name },
                    lastPriceIdr = q.priceIdr,
                    lastPriceUsd = q.priceUsd,
                    change24hPct = q.change24hPct,
                    high24hIdr = q.high24hIdr,
                    low24hIdr = q.low24hIdr,
                    marketCapRank = if (q.marketCapRank > 0) q.marketCapRank else asset.marketCapRank,
                    sparklineCsv = if (q.sparkline7d.isNotEmpty()) q.sparkline7d.joinToString(",") else asset.sparklineCsv,
                    priceSource = q.source,
                    priceUpdatedAt = now
                )
            }
            if (updatedList.isNotEmpty()) {
                dao.upsertAll(updatedList)
            }
        }
        fetched
    }

    suspend fun fetchChart(coinId: String, days: String): Result<List<CryptoChartPoint>> = runCatching {
        marketClient.fetchPriceChart(coinId, days)
    }

    suspend fun searchCoins(query: String): List<CryptoCoinMeta> = marketClient.searchCoins(query)

    private suspend fun pushToCloud(item: CryptoAssetEntity): Boolean {
        val ok = webhook.isConfigured &&
            runCatching { webhook.syncCrypto(item.toDto()) }.getOrDefault(false)
        if (ok) pendingUpload.remove(item.id) else pendingUpload.add(item.id)
        return ok
    }

    suspend fun clearLocal() {
        pendingUpload.resetForNewBackend()
        dao.deleteAll()
    }

    suspend fun pushPending(): Int {
        if (!webhook.isConfigured) return 0
        pendingUpload.seedOnce(dao.getAll().map { it.id })
        var pushed = 0
        for (id in pendingUpload.all()) {
            val local = dao.findById(id)
            if (local == null) {
                pendingUpload.remove(id)
            } else if (pushToCloud(local)) {
                pushed++
            }
        }
        return pushed
    }

    suspend fun pullFromCloud(): Int {
        if (!webhook.isConfigured) return 0
        pushPending()
        return applyRemote(webhook.fetchCrypto())
    }

    suspend fun applyRemote(remote: List<CryptoAssetDto>): Int {
        val valid = remote
            .map { it.copy(id = it.id.trim(), coinId = it.coinId.trim().lowercase()) }
            .filter { it.id.isNotBlank() && it.coinId.isNotBlank() }
        val remoteIds = valid.mapTo(HashSet()) { it.id }
        val stillPending = pendingUpload.all()
        dao.getAll()
            .filter { it.id !in remoteIds && it.id !in stillPending }
            .forEach { dao.delete(it.id) }

        var added = 0
        for (dto in valid) {
            val existing = dao.findById(dto.id) ?: dao.findByCoinId(dto.coinId)
            if (existing == null) {
                dao.upsert(dto.toEntity())
                added++
            } else {
                dao.upsert(
                    dto.toEntity().copy(
                        id = existing.id,
                        lastAlertedAt = existing.lastAlertedAt,
                        lastPriceIdr = existing.lastPriceIdr,
                        lastPriceUsd = existing.lastPriceUsd,
                        change24hPct = existing.change24hPct,
                        high24hIdr = existing.high24hIdr,
                        low24hIdr = existing.low24hIdr,
                        marketCapRank = existing.marketCapRank,
                        sparklineCsv = existing.sparklineCsv,
                        priceSource = existing.priceSource,
                        priceUpdatedAt = existing.priceUpdatedAt,
                        createdAt = existing.createdAt
                    )
                )
            }
        }
        return added
    }

    private fun formatQtyText(v: Double): String =
        java.math.BigDecimal.valueOf(v).stripTrailingZeros().toPlainString()
}
