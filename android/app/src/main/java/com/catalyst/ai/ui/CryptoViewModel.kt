package com.catalyst.ai.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.CryptoAssetEntity
import com.catalyst.ai.data.CryptoRepository
import com.catalyst.ai.data.SettingsRepository
import com.catalyst.ai.network.CryptoChartPoint
import com.catalyst.ai.network.CryptoCoinMeta
import com.catalyst.ai.network.CryptoMarketClient
import com.catalyst.ai.network.CryptoMarketQuote
import com.catalyst.ai.network.InvestmentMarketMode
import com.catalyst.ai.network.NonCryptoCategory
import com.catalyst.ai.network.PopularCryptoCatalog
import com.catalyst.ai.network.PopularNonCryptoCatalog
import com.catalyst.ai.worker.CryptoAlertWorker
import com.catalyst.ai.worker.Scheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CryptoCurrencyDisplay(val code: String) { IDR("IDR"), USD("USD") }
enum class CryptoHubTab(val label: String) { PORTFOLIO("Portofolio"), WATCHLIST("Watchlist") }

data class CryptoUiState(
    val marketMode: InvestmentMarketMode = InvestmentMarketMode.CRYPTO,
    val nonCryptoCategory: NonCryptoCategory = NonCryptoCategory.ALL,
    val homeTickerMode: InvestmentMarketMode = InvestmentMarketMode.CRYPTO,
    val allCoins: List<CryptoAssetEntity> = emptyList(),
    val holdings: List<CryptoAssetEntity> = emptyList(),
    val watchlist: List<CryptoAssetEntity> = emptyList(),
    val popularPreview: List<CryptoMarketQuote> = emptyList(),
    val cryptoAllCoins: List<CryptoAssetEntity> = emptyList(),
    val cryptoHoldingsCount: Int = 0,
    val cryptoTotalAssetIdr: Double = 0.0,
    val cryptoTotalCostIdr: Double = 0.0,
    val cryptoTotalProfitIdr: Double = 0.0,
    val cryptoTotalProfitPct: Double = 0.0,
    val cryptoPopularPreview: List<CryptoMarketQuote> = emptyList(),
    val nonCryptoAllAssets: List<CryptoAssetEntity> = emptyList(),
    val nonCryptoHoldingsCount: Int = 0,
    val nonCryptoTotalAssetIdr: Double = 0.0,
    val nonCryptoTotalCostIdr: Double = 0.0,
    val nonCryptoTotalProfitIdr: Double = 0.0,
    val nonCryptoTotalProfitPct: Double = 0.0,
    val nonCryptoPopularPreview: List<CryptoMarketQuote> = emptyList(),
    val combinedTotalAssetIdr: Double = 0.0,
    val quotesByCoinId: Map<String, CryptoMarketQuote> = emptyMap(),
    val currency: CryptoCurrencyDisplay = CryptoCurrencyDisplay.IDR,
    val tab: CryptoHubTab = CryptoHubTab.PORTFOLIO,
    val query: String = "",
    val totalAssetIdr: Double = 0.0,
    val totalAssetUsd: Double = 0.0,
    val totalCostIdr: Double = 0.0,
    val totalProfitIdr: Double = 0.0,
    val totalProfitPct: Double = 0.0,
    val totalChange24hIdr: Double = 0.0,
    val totalChange24hPct: Double = 0.0,
    val priceSource: String = "CoinGecko",
    val usdToIdr: Double = 16_000.0,
    val hideBalance: Boolean = false,
    val refreshing: Boolean = false,
    val lastError: String? = null
)

data class CryptoDetailUiState(
    val asset: CryptoAssetEntity? = null,
    val quote: CryptoMarketQuote? = null,
    val rangeDays: String = "7",
    val chartPoints: List<CryptoChartPoint> = emptyList(),
    val chartLoading: Boolean = false
)

class CryptoViewModel(
    private val appContext: Context,
    private val repo: CryptoRepository,
    private val settings: SettingsRepository
) : ViewModel() {

    private val _marketMode = MutableStateFlow(InvestmentMarketMode.CRYPTO)
    private val _nonCryptoCategory = MutableStateFlow(NonCryptoCategory.ALL)
    private val _currency = MutableStateFlow(CryptoCurrencyDisplay.IDR)
    private val _tab = MutableStateFlow(CryptoHubTab.PORTFOLIO)
    private val _query = MutableStateFlow("")
    private val _refreshing = MutableStateFlow(false)
    private val _lastError = MutableStateFlow<String?>(null)
    private val _popularQuotes = MutableStateFlow<Map<String, CryptoMarketQuote>>(emptyMap())
    private val _usdToIdr = MutableStateFlow(16_000.0)
    private val _priceSource = MutableStateFlow("CoinGecko")
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
    fun consumeMessage() { _message.value = null }

    private val _searchResults = MutableStateFlow<List<CryptoCoinMeta>>(PopularCryptoCatalog.items)
    val searchResults: StateFlow<List<CryptoCoinMeta>> = _searchResults
    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching
    private var searchJob: Job? = null

    private val _detailCoinId = MutableStateFlow("")
    private val _detailRangeDays = MutableStateFlow("1")
    private val _chartPoints = MutableStateFlow<List<CryptoChartPoint>>(emptyList())
    private val _chartLoading = MutableStateFlow(false)

    private data class PrefsTuple(
        val marketMode: InvestmentMarketMode,
        val nonCryptoCategory: NonCryptoCategory,
        val currency: CryptoCurrencyDisplay,
        val tab: CryptoHubTab,
        val query: String,
        val hideBalance: Boolean,
        val homeTickerMode: InvestmentMarketMode
    )

    private data class MarketTuple(
        val quotes: Map<String, CryptoMarketQuote>,
        val usdToIdr: Double,
        val source: String,
        val refreshing: Boolean,
        val error: String?
    )

    private val modeFlow = combine(_marketMode, _nonCryptoCategory) { mode, cat -> mode to cat }

    private val prefsFlow = combine(modeFlow, _currency, _tab, _query, settings.settings) { modeCat, cur, tab, q, cfg ->
        PrefsTuple(
            marketMode = modeCat.first,
            nonCryptoCategory = modeCat.second,
            currency = cur,
            tab = tab,
            query = q,
            hideBalance = cfg.hideBalance,
            homeTickerMode = InvestmentMarketMode.fromId(cfg.homeTickerMode)
        )
    }

    private val marketFlow = combine(_popularQuotes, _usdToIdr, _priceSource, _refreshing, _lastError) { quotes, fx, src, ref, err ->
        MarketTuple(quotes, fx, src, ref, err)
    }

    val uiState: StateFlow<CryptoUiState> = combine(
        repo.observeAll(),
        prefsFlow,
        marketFlow
    ) { all, prefs, mkt ->
        val q = prefs.query.trim()
        val matchFilter: (CryptoAssetEntity) -> Boolean = { c ->
            q.isBlank() ||
                c.name.contains(q, ignoreCase = true) ||
                c.symbol.contains(q, ignoreCase = true) ||
                c.coinId.contains(q, ignoreCase = true)
        }
        val cryptoAll = all.filterNot { PopularNonCryptoCatalog.isNonCryptoId(it.coinId) }
        val nonCryptoAll = all.filter { PopularNonCryptoCatalog.isNonCryptoId(it.coinId) }

        val nonCryptoCatFilter: (CryptoAssetEntity) -> Boolean = { c ->
            prefs.nonCryptoCategory == NonCryptoCategory.ALL ||
                PopularNonCryptoCatalog.categoryOf(c.coinId) == prefs.nonCryptoCategory
        }

        val cryptoHoldingsAll = cryptoAll.filter { it.isHolding }
        val nonCryptoHoldingsAll = nonCryptoAll.filter { it.isHolding }

        val fx = mkt.usdToIdr.takeIf { it > 0.0 } ?: 16_000.0

        val cryptoTotalAssetIdr = cryptoHoldingsAll.sumOf { it.currentValueIdr }
        val cryptoTotalCostIdr = cryptoHoldingsAll.sumOf { it.costBasisIdr }
        val cryptoTotalProfitIdr = if (cryptoTotalCostIdr > 0.0) cryptoTotalAssetIdr - cryptoTotalCostIdr else 0.0
        val cryptoTotalProfitPct = if (cryptoTotalCostIdr > 0.0) (cryptoTotalProfitIdr / cryptoTotalCostIdr) * 100.0 else 0.0

        val nonCryptoTotalAssetIdr = nonCryptoHoldingsAll.sumOf { it.currentValueIdr }
        val nonCryptoTotalCostIdr = nonCryptoHoldingsAll.sumOf { it.costBasisIdr }
        val nonCryptoTotalProfitIdr = if (nonCryptoTotalCostIdr > 0.0) nonCryptoTotalAssetIdr - nonCryptoTotalCostIdr else 0.0
        val nonCryptoTotalProfitPct = if (nonCryptoTotalCostIdr > 0.0) (nonCryptoTotalProfitIdr / nonCryptoTotalCostIdr) * 100.0 else 0.0

        val activeAll = if (prefs.marketMode == InvestmentMarketMode.CRYPTO) {
            cryptoAll
        } else {
            nonCryptoAll.filter(nonCryptoCatFilter)
        }
        val activeHoldingsAll = if (prefs.marketMode == InvestmentMarketMode.CRYPTO) cryptoHoldingsAll else nonCryptoHoldingsAll
        val holdings = activeAll.filter { it.isHolding }.filter(matchFilter)
        val watchlist = activeAll.filter(matchFilter)

        val totalAssetIdr = activeHoldingsAll.sumOf { it.currentValueIdr }
        val totalAssetUsd = if (fx > 0.0) totalAssetIdr / fx else activeHoldingsAll.sumOf { it.currentValueUsd }
        val totalCostIdr = activeHoldingsAll.sumOf { it.costBasisIdr }
        val hasCost = totalCostIdr > 0.0
        val totalProfitIdr = if (hasCost) totalAssetIdr - totalCostIdr else 0.0
        val totalProfitPct = if (hasCost) (totalProfitIdr / totalCostIdr) * 100.0 else 0.0

        val totalPrev24hIdr = activeHoldingsAll.sumOf { c ->
            val denom = 1.0 + (c.change24hPct / 100.0)
            if (denom > 0.05) c.currentValueIdr / denom else c.currentValueIdr
        }
        val totalChange24hIdr = totalAssetIdr - totalPrev24hIdr
        val totalChange24hPct = if (totalPrev24hIdr > 0.0) (totalChange24hIdr / totalPrev24hIdr) * 100.0 else 0.0

        val cryptoStarters = PopularCryptoCatalog.defaultStarterIds.mapNotNull { (id, _) -> mkt.quotes[id] }
            .ifEmpty { mkt.quotes.values.filterNot { PopularNonCryptoCatalog.isNonCryptoId(it.coinId) }.take(6) }
        val nonCryptoStarters = PopularNonCryptoCatalog.defaultLiveStarters.mapNotNull { meta ->
            mkt.quotes[meta.assetId]
        }.ifEmpty { mkt.quotes.values.filter { PopularNonCryptoCatalog.isNonCryptoId(it.coinId) }.take(8) }

        val activePreview = if (prefs.marketMode == InvestmentMarketMode.CRYPTO) {
            cryptoStarters.filter { quote ->
                q.isBlank() ||
                    quote.name.contains(q, ignoreCase = true) ||
                    quote.symbol.contains(q, ignoreCase = true)
            }
        } else {
            nonCryptoStarters.filter { quote ->
                val catOk = prefs.nonCryptoCategory == NonCryptoCategory.ALL ||
                    PopularNonCryptoCatalog.categoryOf(quote.coinId) == prefs.nonCryptoCategory
                val qOk = q.isBlank() ||
                    quote.name.contains(q, ignoreCase = true) ||
                    quote.symbol.contains(q, ignoreCase = true)
                catOk && qOk
            }
        }

        CryptoUiState(
            marketMode = prefs.marketMode,
            nonCryptoCategory = prefs.nonCryptoCategory,
            homeTickerMode = prefs.homeTickerMode,
            allCoins = activeAll,
            holdings = holdings,
            watchlist = watchlist,
            popularPreview = activePreview,
            cryptoAllCoins = cryptoAll,
            cryptoHoldingsCount = cryptoHoldingsAll.size,
            cryptoTotalAssetIdr = cryptoTotalAssetIdr,
            cryptoTotalCostIdr = cryptoTotalCostIdr,
            cryptoTotalProfitIdr = cryptoTotalProfitIdr,
            cryptoTotalProfitPct = cryptoTotalProfitPct,
            cryptoPopularPreview = cryptoStarters,
            nonCryptoAllAssets = nonCryptoAll,
            nonCryptoHoldingsCount = nonCryptoHoldingsAll.size,
            nonCryptoTotalAssetIdr = nonCryptoTotalAssetIdr,
            nonCryptoTotalCostIdr = nonCryptoTotalCostIdr,
            nonCryptoTotalProfitIdr = nonCryptoTotalProfitIdr,
            nonCryptoTotalProfitPct = nonCryptoTotalProfitPct,
            nonCryptoPopularPreview = nonCryptoStarters,
            combinedTotalAssetIdr = cryptoTotalAssetIdr + nonCryptoTotalAssetIdr,
            quotesByCoinId = mkt.quotes,
            currency = prefs.currency,
            tab = prefs.tab,
            query = prefs.query,
            totalAssetIdr = totalAssetIdr,
            totalAssetUsd = totalAssetUsd,
            totalCostIdr = totalCostIdr,
            totalProfitIdr = totalProfitIdr,
            totalProfitPct = totalProfitPct,
            totalChange24hIdr = totalChange24hIdr,
            totalChange24hPct = totalChange24hPct,
            priceSource = activeAll.firstOrNull { it.priceSource.isNotBlank() }?.priceSource
                ?: if (prefs.marketMode == InvestmentMarketMode.NON_CRYPTO) "Yahoo Finance · Emas" else mkt.source,
            usdToIdr = fx,
            hideBalance = prefs.hideBalance,
            refreshing = mkt.refreshing,
            lastError = mkt.error
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CryptoUiState())

    val detailState: StateFlow<CryptoDetailUiState> = combine(
        repo.observeAll(),
        _detailCoinId,
        _detailRangeDays,
        _chartPoints,
        _chartLoading
    ) { all, coinId, range, pts, loading ->
        val found = all.firstOrNull { it.coinId.equals(coinId, ignoreCase = true) }
        val quote = _popularQuotes.value[coinId.lowercase()]
        val effectivePts = when {
            pts.isNotEmpty() -> pts
            found?.sparklinePoints()?.isNotEmpty() == true ->
                CryptoMarketClient.synthesizeSparklineChartPoints(
                    prices = found.sparklinePoints(),
                    endTimestampMs = found.priceUpdatedAt
                )
            quote?.sparkline7d?.isNotEmpty() == true ->
                CryptoMarketClient.synthesizeSparklineChartPoints(prices = quote.sparkline7d)
            else -> emptyList()
        }
        CryptoDetailUiState(
            asset = found,
            quote = quote,
            rangeDays = range,
            chartPoints = effectivePts,
            chartLoading = loading
        )
    }.combine(_popularQuotes) { state, quotes ->
        val q = state.quote ?: quotes[state.asset?.coinId.orEmpty().lowercase()]
        state.copy(quote = q)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CryptoDetailUiState())

    init {
        refreshPrices(force = false)
    }

    fun setMarketMode(mode: InvestmentMarketMode) {
        _marketMode.value = mode
        _query.value = ""
    }

    fun setNonCryptoCategory(category: NonCryptoCategory) {
        _nonCryptoCategory.value = category
    }

    fun setHomeTickerMode(mode: InvestmentMarketMode) {
        settings.setHomeTickerMode(mode.id)
        _message.value = "Ticker Beranda diatur ke ${mode.label}"
    }

    fun toggleHomeTickerMode() {
        val current = InvestmentMarketMode.fromId(settings.get().homeTickerMode)
        val next = if (current == InvestmentMarketMode.CRYPTO) {
            InvestmentMarketMode.NON_CRYPTO
        } else {
            InvestmentMarketMode.CRYPTO
        }
        settings.setHomeTickerMode(next.id)
    }

    fun updateManualPrice(id: String, currentPriceIdr: Double, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.updateManualPrice(id, currentPriceIdr)
                .onSuccess { saved ->
                    _message.value = "Harga pasar ${saved.symbol} diperbarui ✓"
                    onDone()
                }
                .onFailure { err ->
                    _message.value = "Gagal: ${err.message}"
                }
        }
    }

    fun toggleCurrency() {
        _currency.value = if (_currency.value == CryptoCurrencyDisplay.IDR) {
            CryptoCurrencyDisplay.USD
        } else {
            CryptoCurrencyDisplay.IDR
        }
    }

    fun setTab(tab: CryptoHubTab) {
        _tab.value = tab
    }

    fun setQuery(q: String) {
        _query.value = q
    }

    fun toggleHideBalance() {
        settings.setHideBalance(!settings.get().hideBalance)
    }

    fun refreshPrices(force: Boolean = true) {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            _lastError.value = null
            repo.refreshPrices(forceRefresh = force)
                .onSuccess { res ->
                    _popularQuotes.value = res.quotes
                    _usdToIdr.value = res.usdToIdr
                    _priceSource.value = res.source
                    runCatching {
                        val alerts = repo.getAlertEnabled()
                        if (alerts.isNotEmpty()) {
                            CryptoAlertWorker.checkAndNotify(appContext, alerts)
                        }
                    }
                }
                .onFailure { err ->
                    _lastError.value = err.message ?: "Gagal memperbarui harga"
                }
            _refreshing.value = false
        }
    }

    fun searchCoins(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (query.trim().length >= 2) delay(280)
            _searching.value = true
            _searchResults.value = repo.searchCoins(query)
            _searching.value = false
        }
    }

    fun addToWatchlist(meta: CryptoCoinMeta, openDetail: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            val quote = _popularQuotes.value[meta.coinId.lowercase()]
            val saved = repo.upsertWatchlistCoin(meta, quote)
            _message.value = "${saved.symbol} ditambahkan ke Watchlist"
            refreshPrices(force = true)
            openDetail?.invoke(saved.coinId)
        }
    }

    fun recordBuy(
        meta: CryptoCoinMeta,
        buyQty: Double,
        buyPriceIdr: Double,
        catatan: String,
        recordWalletTx: Boolean,
        akun: String,
        manualPriceIdr: Double = 0.0,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val marketQuote = _popularQuotes.value[meta.coinId.lowercase()]
            val effectiveQuote = if (marketQuote != null) {
                marketQuote
            } else if (manualPriceIdr > 0.0) {
                CryptoMarketQuote(
                    coinId = meta.coinId,
                    symbol = meta.symbol,
                    name = meta.name,
                    priceIdr = manualPriceIdr,
                    priceUsd = manualPriceIdr / _usdToIdr.value.coerceAtLeast(1.0),
                    change24hPct = 0.0,
                    source = "Manual"
                )
            } else {
                null
            }
            repo.recordBuy(
                meta = meta,
                buyQty = buyQty,
                buyPriceIdr = buyPriceIdr,
                catatan = catatan,
                recordWalletTx = recordWalletTx,
                akun = akun,
                quote = effectiveQuote
            ).onSuccess { saved ->
                _message.value = "Pembelian ${saved.symbol} tersimpan ✨"
                refreshPrices(force = false)
                onDone()
            }.onFailure { err ->
                _message.value = "Gagal: ${err.message}"
            }
        }
    }

    fun recordSell(
        id: String,
        sellQty: Double,
        sellPriceIdr: Double,
        catatan: String,
        recordWalletTx: Boolean,
        akun: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.recordSell(
                id = id,
                sellQty = sellQty,
                sellPriceIdr = sellPriceIdr,
                catatan = catatan,
                recordWalletTx = recordWalletTx,
                akun = akun
            ).onSuccess { saved ->
                _message.value = "Penjualan ${saved.symbol} tercatat ✓"
                onDone()
            }.onFailure { err ->
                _message.value = "Gagal: ${err.message}"
            }
        }
    }

    fun updateHoldingAndAlert(
        id: String,
        quantity: Double,
        avgBuyPriceIdr: Double,
        catatan: String,
        alertHighIdr: Double,
        alertLowIdr: Double,
        alertEnabled: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.updateHoldingAndAlert(
                id = id,
                quantity = quantity,
                avgBuyPriceIdr = avgBuyPriceIdr,
                catatan = catatan,
                alertHighIdr = alertHighIdr,
                alertLowIdr = alertLowIdr,
                alertEnabled = alertEnabled
            ).onSuccess { saved ->
                if (saved.alertEnabled) {
                    Scheduler.scheduleCryptoAlerts(appContext)
                }
                _message.value = if (saved.alertEnabled) {
                    "Perubahan & alert harga ${saved.symbol} disimpan 🔔"
                } else {
                    "Data ${saved.symbol} diperbarui ✓"
                }
                onDone()
            }.onFailure { err ->
                _message.value = "Gagal: ${err.message}"
            }
        }
    }

    fun deleteCoin(id: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.delete(id)
            _message.value = "Koin dihapus dari daftar"
            onDone()
        }
    }

    fun openDetail(coinId: String) {
        val clean = coinId.trim().lowercase()
        if (_detailCoinId.value != clean) {
            _chartPoints.value = emptyList()
        }
        _detailCoinId.value = clean
        if (clean.isNotBlank() && _popularQuotes.value[clean] == null) {
            refreshPrices(force = false)
        }
        loadChart(clean, _detailRangeDays.value)
    }

    fun loadChart(coinId: String, days: String) {
        val clean = coinId.trim().lowercase()
        _detailCoinId.value = clean
        _detailRangeDays.value = days
        viewModelScope.launch {
            _chartLoading.value = true
            repo.fetchChart(clean, days)
                .onSuccess { pts ->
                    if (pts.isNotEmpty() && _detailCoinId.value == clean && _detailRangeDays.value == days) {
                        _chartPoints.value = pts
                    }
                }
            _chartLoading.value = false
        }
    }

    fun accountOptions(): List<String> =
        buildActiveAccountList(
            addedAccounts = settings.get().addedAccounts,
            txAccounts = emptyList(),
            accountOrder = settings.get().accountOrder,
            fallbackToStarterIfEmpty = true
        )

    companion object {
        fun factory(container: AppContainer, appContext: Context) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CryptoViewModel(
                    appContext = appContext.applicationContext,
                    repo = container.cryptoRepository,
                    settings = container.settingsRepository
                ) as T
        }
    }
}
