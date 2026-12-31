package com.catalyst.ai.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.data.CryptoAssetEntity
import com.catalyst.ai.network.CryptoChartPoint
import com.catalyst.ai.network.CryptoCoinMeta
import com.catalyst.ai.network.CryptoMarketQuote
import com.catalyst.ai.network.InvestmentMarketMode
import com.catalyst.ai.network.NonCryptoAssetMeta
import com.catalyst.ai.network.NonCryptoCategory
import com.catalyst.ai.network.PopularCryptoCatalog
import com.catalyst.ai.network.PopularNonCryptoCatalog
import com.catalyst.ai.ui.AccountLogoBadge
import com.catalyst.ai.ui.CatalystSnackbarHost
import com.catalyst.ai.ui.CryptoCurrencyDisplay
import com.catalyst.ai.ui.CryptoHubTab
import com.catalyst.ai.ui.CryptoUiState
import com.catalyst.ai.ui.CryptoViewModel
import com.catalyst.ai.ui.theme.Amber500
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Rose500
import com.catalyst.ai.ui.theme.Rose600
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.ui.theme.brandHeaderBackground
import com.catalyst.ai.util.InitialBalanceHelper
import com.catalyst.ai.util.formatRupiah
import java.math.BigDecimal
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val MarketUpGreen = Color(0xFF10B981)
private val MarketUpGreenDark = Color(0xFF34D399)
private val MarketDownRed = Color(0xFFEF4444)
private val MarketDownRedDark = Color(0xFFF87171)

@Composable
private fun marketDeltaColor(isUp: Boolean): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when {
        isUp && isDark -> MarketUpGreenDark
        isUp -> Emerald700
        isDark -> MarketDownRedDark
        else -> Rose600
    }
}

@Composable
private fun marketLineColor(isUp: Boolean): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when {
        isUp && isDark -> MarketUpGreenDark
        isUp -> MarketUpGreen
        isDark -> MarketDownRedDark
        else -> MarketDownRed
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CryptoScreen(
    vm: CryptoViewModel,
    initialMode: InvestmentMarketMode = InvestmentMarketMode.CRYPTO,
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit
) {
    val state by vm.uiState.collectAsState()
    val message by vm.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var showAddSheet by remember { mutableStateOf(false) }
    var buyMetaTarget by remember { mutableStateOf<CryptoCoinMeta?>(null) }
    var buyDefaultPrice by remember { mutableStateOf(0.0) }

    LaunchedEffect(initialMode) {
        vm.setMarketMode(initialMode)
    }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    val isNonCrypto = state.marketMode == InvestmentMarketMode.NON_CRYPTO

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { CatalystSnackbarHost(snackbar, aboveFloatingBar = false) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            // Header bertema Catalyst (lembut, membulat, mengikuti tema aktif & animasi)
            InvestmentHeroHeader(
                state = state,
                onBack = onBack,
                onToggleCurrency = vm::toggleCurrency,
                onToggleHide = vm::toggleHideBalance,
                onRefresh = { vm.refreshPrices(force = true) },
                onSelectMode = vm::setMarketMode
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                item(key = "home-ticker-picker") {
                    HomeTickerPreferenceBar(
                        selected = state.homeTickerMode,
                        onSelect = vm::setHomeTickerMode
                    )
                }

                if (isNonCrypto) {
                    item(key = "non-crypto-category-chips") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            NonCryptoCategory.entries.forEach { cat ->
                                val active = state.nonCryptoCategory == cat
                                Surface(
                                    onClick = { vm.setNonCryptoCategory(cat) },
                                    shape = CircleShape,
                                    color = if (active) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    shadowElevation = if (active) 2.dp else 0.dp,
                                    border = if (active) null else BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f)
                                    )
                                ) {
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "tabs") {
                    CryptoCleanTabs(
                        selected = state.tab,
                        portfolioCount = state.holdings.size,
                        watchlistCount = state.watchlist.size,
                        onSelect = vm::setTab
                    )
                }

                item(key = "search-row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SoftSearchPill(
                            query = state.query,
                            onQueryChange = vm::setQuery,
                            placeholder = if (isNonCrypto) {
                                "Cari EMAS, BBCA, AAPL, RDPU..."
                            } else {
                                "Cari BTC, ETH, SOL..."
                            },
                            showClear = state.query.isNotBlank(),
                            onClear = { vm.setQuery("") },
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (!isNonCrypto) vm.searchCoins("")
                                showAddSheet = true
                            },
                            modifier = Modifier.height(44.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (isNonCrypto) "Aset" else "Koin",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                state.lastError?.let { err ->
                    item(key = "error-banner") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                        ) {
                            Text(
                                text = "Info harga: $err (menampilkan cache terakhir)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                val list = if (state.tab == CryptoHubTab.PORTFOLIO) state.holdings else state.watchlist
                if (list.isEmpty()) {
                    item(key = "empty-info") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            shadowElevation = 0.5.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isNonCrypto) "📈" else "₿",
                                        fontSize = 22.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = if (state.tab == CryptoHubTab.PORTFOLIO) {
                                        if (isNonCrypto) "Belum ada posisi Non-Crypto" else "Belum ada posisi aset"
                                    } else {
                                        "Watchlist masih kosong"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (isNonCrypto) {
                                        "Tambahkan Emas, Saham IDX/AS, Reksa Dana, atau Obligasi untuk memantau nilai & profit."
                                    } else {
                                        "Tambahkan koin untuk memantau grafik live atau mencatat pembelian."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        if (!isNonCrypto) vm.searchCoins("")
                                        showAddSheet = true
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (isNonCrypto) "Tambah Aset Non-Crypto" else "Tambah Koin",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (state.popularPreview.isNotEmpty()) {
                        item(key = "popular-header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isNonCrypto) "Pasar Non-Crypto Populer" else "Pasar Crypto Populer",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = state.priceSource,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        items(state.popularPreview, key = { "pop-${it.coinId}" }) { quote ->
                            val ncMeta = if (isNonCrypto) PopularNonCryptoCatalog.findMeta(quote.coinId, quote.symbol) else null
                            val meta = ncMeta?.toCoinMeta()
                                ?: PopularCryptoCatalog.findMeta(quote.coinId, quote.symbol)
                                ?: CryptoCoinMeta(quote.coinId, quote.symbol, quote.name)
                            CryptoMarketPreviewRow(
                                quote = quote,
                                currency = state.currency,
                                accentColor = Color(PopularNonCryptoCatalog.accentHexOf(quote.coinId, quote.symbol)),
                                onOpen = { onOpenDetail(quote.coinId) },
                                onWatch = { vm.addToWatchlist(meta) },
                                onBuy = {
                                    buyMetaTarget = meta
                                    buyDefaultPrice = quote.priceIdr
                                }
                            )
                        }
                    }
                } else {
                    items(list, key = { it.id }) { asset ->
                        CryptoAssetRow(
                            asset = asset,
                            currency = state.currency,
                            usdToIdr = state.usdToIdr,
                            hideBalance = state.hideBalance,
                            onClick = { onOpenDetail(asset.coinId) }
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        if (isNonCrypto) {
            AddNonCryptoAssetSheet(
                existingIds = state.nonCryptoAllAssets.mapTo(HashSet()) { it.coinId.lowercase() },
                quotesByCoinId = state.quotesByCoinId,
                onDismiss = { showAddSheet = false },
                onAddWatchlist = { ncMeta ->
                    vm.addToWatchlist(ncMeta.toCoinMeta())
                    showAddSheet = false
                },
                onRecordBuy = { ncMeta ->
                    showAddSheet = false
                    buyMetaTarget = ncMeta.toCoinMeta()
                    buyDefaultPrice = state.quotesByCoinId[ncMeta.assetId.lowercase()]?.priceIdr ?: 0.0
                },
                onAddCustom = { ncMeta, qty, buyPrice, currentPrice, note ->
                    showAddSheet = false
                    if (qty > 0.0) {
                        vm.recordBuy(
                            meta = ncMeta.toCoinMeta(),
                            buyQty = qty,
                            buyPriceIdr = buyPrice,
                            catatan = note,
                            recordWalletTx = false,
                            akun = "Lainnya",
                            manualPriceIdr = if (currentPrice > 0.0) currentPrice else buyPrice
                        )
                    } else {
                        vm.addToWatchlist(ncMeta.toCoinMeta())
                    }
                }
            )
        } else {
            AddCryptoCoinSheet(
                vm = vm,
                existingCoinIds = state.cryptoAllCoins.mapTo(HashSet()) { it.coinId.lowercase() },
                onDismiss = { showAddSheet = false },
                onAddWatchlist = { meta ->
                    vm.addToWatchlist(meta)
                    showAddSheet = false
                },
                onRecordBuy = { meta ->
                    showAddSheet = false
                    buyMetaTarget = meta
                    buyDefaultPrice = state.quotesByCoinId[meta.coinId.lowercase()]?.priceIdr ?: 0.0
                }
            )
        }
    }

    buyMetaTarget?.let { meta ->
        BuySellCryptoDialog(
            isSell = false,
            symbol = meta.symbol,
            name = meta.name,
            unitLabel = PopularNonCryptoCatalog.unitOf(meta.coinId, meta.symbol),
            accentHex = PopularNonCryptoCatalog.accentHexOf(meta.coinId, meta.symbol),
            defaultPriceIdr = buyDefaultPrice,
            maxQty = Double.MAX_VALUE,
            accounts = vm.accountOptions(),
            onDismiss = { buyMetaTarget = null },
            onConfirm = { qty, priceIdr, note, recordTx, akun ->
                vm.recordBuy(meta, qty, priceIdr, note, recordTx, akun) {
                    buyMetaTarget = null
                }
            }
        )
    }
}

@Composable
private fun InvestmentHeroHeader(
    state: CryptoUiState,
    onBack: () -> Unit,
    onToggleCurrency: () -> Unit,
    onToggleHide: () -> Unit,
    onRefresh: () -> Unit,
    onSelectMode: (InvestmentMarketMode) -> Unit
) {
    val statusBars = WindowInsets.statusBars.asPaddingValues()
    val headerShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    val displayTotal = when {
        state.hideBalance && state.currency == CryptoCurrencyDisplay.IDR -> "Rp ••••••"
        state.hideBalance -> "$ ••••••"
        state.currency == CryptoCurrencyDisplay.IDR -> formatRupiah(state.totalAssetIdr)
        else -> formatUsd(state.totalAssetUsd)
    }
    val is24hUp = state.totalChange24hPct >= 0.0
    val change24hAmt = if (state.currency == CryptoCurrencyDisplay.IDR) {
        formatSignedRupiah(state.totalChange24hIdr)
    } else {
        formatSignedUsd(state.totalChange24hIdr / state.usdToIdr.coerceAtLeast(1.0))
    }
    val pnlUp = state.totalProfitIdr >= 0.0
    val costText = if (state.hideBalance) "••••" else formatDisplayAmount(
        state.totalCostIdr,
        state.totalCostIdr / state.usdToIdr.coerceAtLeast(1.0),
        state.currency
    )
    val pnlText = when {
        state.hideBalance -> "••••"
        state.totalCostIdr <= 0.0 -> "—"
        else -> {
            val amt = if (state.currency == CryptoCurrencyDisplay.IDR) {
                formatSignedRupiah(state.totalProfitIdr)
            } else {
                formatSignedUsd(state.totalProfitIdr / state.usdToIdr.coerceAtLeast(1.0))
            }
            "$amt (${formatSignedPct(state.totalProfitPct)})"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(headerShape)
            .brandHeaderBackground(headerShape)
    ) {
        // Lingkaran aksen transparan lembut agar selaras dengan header Home/Stats/Vault
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(168.dp)
                .offset(x = 34.dp, y = (-32).dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.09f))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusBars.calculateTopPadding() + 4.dp, start = 14.dp, end = 14.dp, bottom = 16.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Investasi",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "${state.priceSource} · 1 USD ${formatRupiah(state.usdToIdr)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Pill switcher IDR/USD transparan halus
                Surface(
                    onClick = onToggleCurrency,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.18f)
                ) {
                    Row(
                        modifier = Modifier.padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CryptoCurrencyDisplay.entries.forEach { cur ->
                            val active = cur == state.currency
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) Color.White else Color.Transparent)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = cur.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleHide),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (hideBalanceIcon(state.hideBalance)) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Sembunyikan",
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !state.refreshing, onClick = onRefresh),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.refreshing) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Segarkan",
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Switcher glassy Crypto / Non-Crypto langsung di dalam header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf(
                    Triple(InvestmentMarketMode.CRYPTO, "₿ Crypto", state.cryptoHoldingsCount),
                    Triple(InvestmentMarketMode.NON_CRYPTO, "📈 Non-Crypto", state.nonCryptoHoldingsCount)
                ).forEach { (mode, title, count) ->
                    val active = state.marketMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (active) Color.White else Color.Transparent)
                            .clickable { onSelectMode(mode) }
                            .padding(vertical = 8.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (count > 0) "$title ($count)" else title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Nominal portofolio besar & bersih
            Text(
                text = if (state.marketMode == InvestmentMarketMode.NON_CRYPTO) {
                    "Total Investasi Non-Crypto"
                } else {
                    "Total Portofolio Crypto"
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.82f),
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = displayTotal,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 31.sp,
                    lineHeight = 36.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = if (state.hideBalance) "•••• 24 jam"
                        else "${if (is24hUp) "▲" else "▼"} $change24hAmt (${formatSignedPct(state.totalChange24hPct)})",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = if (is24hUp) Color(0xFFBBF7D0) else Color(0xFFFECACA),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "24 jam",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }

            Spacer(Modifier.height(12.dp))

            // Ringkasan Modal & PnL lembut tanpa garis pembatas kaku
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.13f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Modal Beli",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.76f)
                    )
                    Text(
                        text = costText,
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Untung / Rugi",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.76f)
                    )
                    Text(
                        text = pnlText,
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = when {
                            state.hideBalance || state.totalCostIdr <= 0.0 -> Color.White
                            pnlUp -> Color(0xFFBBF7D0)
                            else -> Color(0xFFFECACA)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun hideBalanceIcon(hidden: Boolean): Boolean = hidden

@Composable
private fun CryptoCleanTabs(
    selected: CryptoHubTab,
    portfolioCount: Int,
    watchlistCount: Int,
    onSelect: (CryptoHubTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f))
            .padding(3.dp)
    ) {
        listOf(
            CryptoHubTab.PORTFOLIO to "Portofolio ($portfolioCount)",
            CryptoHubTab.WATCHLIST to "Watchlist ($watchlistCount)"
        ).forEach { (tab, title) ->
            val active = tab == selected
            Surface(
                onClick = { onSelect(tab) },
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                shadowElevation = if (active) 1.5.dp else 0.dp
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun CryptoAssetRow(
    asset: CryptoAssetEntity,
    currency: CryptoCurrencyDisplay,
    usdToIdr: Double,
    hideBalance: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(PopularNonCryptoCatalog.accentHexOf(asset.coinId, asset.symbol))
    val unitLabel = PopularNonCryptoCatalog.unitOf(asset.coinId, asset.symbol)
    val isUp = asset.change24hPct >= 0.0
    val unitPriceUsd = asset.lastPriceUsd.takeIf { it > 0.0 } ?: (asset.lastPriceIdr / usdToIdr.coerceAtLeast(1.0))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.5.dp,
        shadowElevation = 1.dp,
        onClick = onClick
    ) {
        Column(Modifier.padding(horizontal = 15.dp, vertical = 13.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoinBadgeCircle(symbol = asset.symbol, accent = accent, sizeDp = 38)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = asset.symbol,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (asset.alertEnabled) {
                            Icon(
                                Icons.Default.NotificationsActive,
                                contentDescription = "Alert aktif",
                                tint = Amber500,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Text(
                        text = asset.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SparklineMiniChart(
                    points = asset.sparklinePoints(),
                    positive = isUp,
                    modifier = Modifier
                        .width(56.dp)
                        .height(24.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (asset.lastPriceIdr > 0) {
                            formatDisplayAmount(asset.lastPriceIdr, unitPriceUsd, currency)
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${if (isUp) "+" else ""}${String.format(Locale.forLanguageTag("id-ID"), "%.2f%%", asset.change24hPct)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = marketDeltaColor(isUp)
                    )
                }
            }

            if (asset.isHolding) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(Modifier.height(8.dp))
                val pnlUp = asset.profitLossIdr >= 0.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hideBalance) "•••• $unitLabel"
                        else "${formatCoinQty(asset.quantity)} $unitLabel · Avg ${shortRupiahCompact(asset.avgBuyPriceIdr)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (hideBalance) {
                            "••••"
                        } else {
                            val valText = formatDisplayAmount(
                                asset.currentValueIdr,
                                asset.currentValueIdr / usdToIdr.coerceAtLeast(1.0),
                                currency
                            )
                            if (asset.costBasisIdr > 0.0) "$valText (${formatSignedPct(asset.profitLossPct)})" else valText
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = if (asset.costBasisIdr > 0.0) marketDeltaColor(pnlUp) else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun CryptoMarketPreviewRow(
    quote: CryptoMarketQuote,
    currency: CryptoCurrencyDisplay,
    accentColor: Color,
    onOpen: () -> Unit,
    onWatch: () -> Unit,
    onBuy: () -> Unit
) {
    val isUp = quote.change24hPct >= 0.0
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.5.dp,
        shadowElevation = 1.dp,
        onClick = onOpen
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoinBadgeCircle(symbol = quote.symbol, accent = accentColor, sizeDp = 36)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(quote.symbol, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = quote.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SparklineMiniChart(
                    points = quote.sparkline7d,
                    positive = isUp,
                    modifier = Modifier
                        .width(54.dp)
                        .height(24.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatDisplayAmount(quote.priceIdr, quote.priceUsd, currency),
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatSignedPct(quote.change24hPct),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = marketDeltaColor(isUp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onWatch,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(Icons.Default.StarBorder, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pantau", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onBuy,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    contentPadding = PaddingValues(vertical = 8.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Catat Beli", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CryptoDetailScreen(
    coinId: String,
    vm: CryptoViewModel,
    onBack: () -> Unit
) {
    val state by vm.uiState.collectAsState()
    val detail by vm.detailState.collectAsState()
    val message by vm.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    var showBuyDialog by remember { mutableStateOf(false) }
    var showSellDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var scrubbedIndex by remember(coinId, detail.rangeDays, detail.chartPoints.size) { mutableStateOf<Int?>(null) }

    LaunchedEffect(coinId) {
        vm.openDetail(coinId)
    }
    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    val asset = detail.asset
    val quote = detail.quote
    val isNonCrypto = PopularNonCryptoCatalog.isNonCryptoId(coinId)
    val ncMeta = if (isNonCrypto) PopularNonCryptoCatalog.findMeta(coinId, asset?.symbol ?: quote?.symbol.orEmpty()) else null
    val meta = ncMeta?.toCoinMeta() ?: PopularCryptoCatalog.findMeta(coinId, asset?.symbol ?: quote?.symbol.orEmpty())
    val accent = Color(PopularNonCryptoCatalog.accentHexOf(coinId, asset?.symbol ?: quote?.symbol.orEmpty()))
    val symbol = asset?.symbol ?: quote?.symbol ?: meta?.symbol ?: coinId.uppercase()
    val unitLabel = PopularNonCryptoCatalog.unitOf(coinId, symbol)
    val name = asset?.name ?: quote?.name ?: meta?.name ?: coinId
    val livePriceIdr = asset?.lastPriceIdr?.takeIf { it > 0 } ?: quote?.priceIdr ?: asset?.avgBuyPriceIdr ?: 0.0
    var showUpdatePriceDialog by remember { mutableStateOf(false) }
    val liveChange24h = asset?.change24hPct ?: quote?.change24hPct ?: 0.0
    val high24h = asset?.high24hIdr?.takeIf { it > 0 } ?: quote?.high24hIdr ?: livePriceIdr
    val low24h = asset?.low24hIdr?.takeIf { it > 0 } ?: quote?.low24hIdr ?: livePriceIdr
    val source = asset?.priceSource?.ifBlank { null } ?: quote?.source ?: state.priceSource

    val pts = detail.chartPoints
    val activePoint = scrubbedIndex?.let { idx -> pts.getOrNull(idx) }
    val firstPointPrice = pts.firstOrNull()?.priceIdr ?: livePriceIdr
    val lastPointPrice = pts.lastOrNull()?.priceIdr ?: livePriceIdr

    val shownPriceIdr = activePoint?.priceIdr ?: livePriceIdr
    val shownPriceUsd = shownPriceIdr / state.usdToIdr.coerceAtLeast(1.0)
    val rangeDeltaIdr = if (activePoint != null) {
        activePoint.priceIdr - firstPointPrice
    } else if (pts.size >= 2 && detail.rangeDays != "1") {
        lastPointPrice - firstPointPrice
    } else {
        val denom = 1.0 + (liveChange24h / 100.0)
        if (denom > 0.05) livePriceIdr - (livePriceIdr / denom) else 0.0
    }
    val shownDeltaPct = if (activePoint != null) {
        if (firstPointPrice > 0.0) ((activePoint.priceIdr - firstPointPrice) / firstPointPrice) * 100.0 else 0.0
    } else if (pts.size >= 2 && detail.rangeDays != "1") {
        if (firstPointPrice > 0.0) ((lastPointPrice - firstPointPrice) / firstPointPrice) * 100.0 else liveChange24h
    } else {
        liveChange24h
    }
    val trendPositive = shownDeltaPct >= 0.0
    val rangeLabel = when (detail.rangeDays) {
        "1" -> "24 jam"
        "7" -> "7 hari"
        "30" -> "30 hari"
        else -> "1 tahun"
    }

    var alertEnabled by remember(asset?.id) { mutableStateOf(asset?.alertEnabled ?: false) }
    var alertHighText by remember(asset?.id) {
        mutableStateOf(asset?.alertHighIdr?.takeIf { it > 0 }?.toLong()?.toString().orEmpty())
    }
    var alertLowText by remember(asset?.id) {
        mutableStateOf(asset?.alertLowIdr?.takeIf { it > 0 }?.toLong()?.toString().orEmpty())
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { CatalystSnackbarHost(snackbar, aboveFloatingBar = false) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
        ) {
            val statusBars = WindowInsets.statusBars.asPaddingValues()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = statusBars.calculateTopPadding() + 4.dp, start = 8.dp, end = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
                CoinBadgeCircle(symbol = symbol, accent = accent, sizeDp = 32)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$symbol · $source",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (asset == null) {
                    IconButton(onClick = {
                        vm.addToWatchlist(meta ?: CryptoCoinMeta(coinId, symbol, name))
                    }) {
                        Icon(Icons.Default.StarBorder, contentDescription = "Watchlist", tint = Amber500)
                    }
                } else {
                    Icon(Icons.Default.Star, contentDescription = "Watchlist", tint = Amber500, modifier = Modifier.size(20.dp))
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = {
                    scrubbedIndex = null
                    vm.refreshPrices(force = true)
                    vm.loadChart(coinId, detail.rangeDays)
                }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Segarkan")
                }
            }

            // Live / Scrubbed Price Header (edge-to-edge clean layout, no heavy card clutter)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (shownPriceIdr > 0) {
                            formatDisplayAmount(shownPriceIdr, shownPriceUsd, state.currency)
                        } else {
                            "Memuat..."
                        },
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 29.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (activePoint != null) {
                        Surface(
                            onClick = { scrubbedIndex = null },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "Live",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val deltaAmtText = if (state.currency == CryptoCurrencyDisplay.IDR) {
                        formatSignedRupiah(rangeDeltaIdr)
                    } else {
                        formatSignedUsd(rangeDeltaIdr / state.usdToIdr.coerceAtLeast(1.0))
                    }
                    Text(
                        text = "${if (trendPositive) "▲" else "▼"} $deltaAmtText (${formatSignedPct(shownDeltaPct)})",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = marketDeltaColor(trendPositive)
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (activePoint != null) {
                        "Waktu: ${formatChartTimestamp(activePoint.timestampMs, detail.rangeDays)}"
                    } else {
                        "Periode $rangeLabel · Geser atau sentuh grafik untuk melihat jam & harga"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = if (activePoint != null) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (activePoint != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(6.dp))

            // Interactive Scrubbable Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (detail.chartLoading && pts.isEmpty()) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
                } else if (pts.size < 2) {
                    Text(
                        text = "Grafik historis belum tersedia untuk koin ini",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    ScrubbablePriceChart(
                        points = pts,
                        rangeDays = detail.rangeDays,
                        positive = trendPositive,
                        selectedIndex = scrubbedIndex,
                        onSelectIndex = { scrubbedIndex = it },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Timeframe selector (soft pill segmented bar)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf("1" to "24J", "7" to "7H", "30" to "30H", "365" to "1T").forEach { (days, label) ->
                    val active = detail.rangeDays == days
                    Surface(
                        onClick = {
                            scrubbedIndex = null
                            vm.loadChart(coinId, days)
                        },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (active) 1.5.dp else 0.dp
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Market Stats Grid (soft tonal tiles, zero harsh borders)
                val rangeHigh = pts.maxOfOrNull { it.priceIdr } ?: high24h
                val rangeLow = pts.minOfOrNull { it.priceIdr } ?: low24h
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.5.dp,
                    shadowElevation = 1.dp
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatCell(
                                modifier = Modifier.weight(1f),
                                label = "Tertinggi ($rangeLabel)",
                                value = if (rangeHigh > 0) formatRupiah(rangeHigh) else "—"
                            )
                            StatCell(
                                modifier = Modifier.weight(1f),
                                label = "Terendah ($rangeLabel)",
                                value = if (rangeLow > 0) formatRupiah(rangeLow) else "—"
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatCell(
                                modifier = Modifier.weight(1f),
                                label = "Tertinggi 24j",
                                value = if (high24h > 0) formatRupiah(high24h) else "—"
                            )
                            StatCell(
                                modifier = Modifier.weight(1f),
                                label = "Terendah 24j",
                                value = if (low24h > 0) formatRupiah(low24h) else "—"
                            )
                        }
                    }
                }

                // Posisi Aset
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.5.dp,
                    shadowElevation = 1.dp
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Posisi $symbol",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (asset != null && asset.isHolding && asset.costBasisIdr > 0.0) {
                                val profitUp = asset.profitLossIdr >= 0.0
                                Surface(
                                    shape = CircleShape,
                                    color = (if (profitUp) Emerald500 else Rose500).copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${if (profitUp) "▲" else "▼"} ${formatSignedPct(asset.profitLossPct)}",
                                        color = marketDeltaColor(profitUp),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        val qty = asset?.quantity ?: 0.0
                        val currentVal = asset?.currentValueIdr ?: 0.0
                        val avgBuy = asset?.avgBuyPriceIdr ?: 0.0
                        val pnl = asset?.profitLossIdr ?: 0.0

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatCell(
                                modifier = Modifier.weight(1f),
                                label = "Jumlah",
                                value = "${formatCoinQty(qty)} $unitLabel"
                            )
                            StatCell(
                                modifier = Modifier.weight(1f),
                                label = "Nilai Saat Ini",
                                value = formatRupiah(currentVal)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatCell(
                                modifier = Modifier.weight(1f),
                                label = "Harga Rata-rata",
                                value = if (avgBuy > 0) formatRupiah(avgBuy) else "—"
                            )
                            StatCell(
                                modifier = Modifier.weight(1f),
                                label = "Untung / Rugi",
                                value = if (asset != null && asset.costBasisIdr > 0) formatSignedRupiah(pnl) else "—",
                                valueColor = if (asset != null && asset.costBasisIdr > 0) marketDeltaColor(pnl >= 0) else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showBuyDialog = true },
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(16.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MarketUpGreen,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Catat Beli", fontWeight = FontWeight.Bold)
                            }
                            if (asset != null && asset.isHolding) {
                                Button(
                                    onClick = { showSellDialog = true },
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    Text("Catat Jual", fontWeight = FontWeight.Bold)
                                }
                            } else if (asset != null) {
                                Button(
                                    onClick = { showEditDialog = true },
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    Text("Edit Posisi", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (asset != null && (asset.isHolding || isNonCrypto)) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (isNonCrypto) {
                                    TextButton(onClick = { showUpdatePriceDialog = true }) {
                                        Text("Update harga pasar", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Spacer(Modifier.width(1.dp))
                                }
                                if (asset.isHolding) {
                                    TextButton(onClick = { showEditDialog = true }) {
                                        Text("Edit posisi manual", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Alert Target Harga (soft inputs + quick target chips)
                if (asset != null) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.5.dp,
                        shadowElevation = 1.dp
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Notifications,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "Alert Target Harga",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Notifikasi saat harga menyentuh target",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = alertEnabled,
                                    onCheckedChange = { alertEnabled = it }
                                )
                            }

                            if (alertEnabled) {
                                SoftCryptoField(
                                    label = "Target Naik",
                                    value = alertHighText,
                                    onValueChange = { alertHighText = InitialBalanceHelper.formatThousandsInput(it) },
                                    placeholder = if (livePriceIdr > 0) InitialBalanceHelper.formatThousandsInput((livePriceIdr * 1.1).toLong().toString()) else "0",
                                    prefixText = "Rp",
                                    keyboardType = KeyboardType.Number
                                )
                                if (livePriceIdr > 0) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(1.05 to "+5%", 1.10 to "+10%", 1.20 to "+20%").forEach { (mult, lbl) ->
                                            SoftCryptoChip(label = lbl) {
                                                alertHighText = InitialBalanceHelper.formatThousandsInput((livePriceIdr * mult).toLong().toString())
                                            }
                                        }
                                    }
                                }
                                SoftCryptoField(
                                    label = "Target Turun (opsional)",
                                    value = alertLowText,
                                    onValueChange = { alertLowText = InitialBalanceHelper.formatThousandsInput(it) },
                                    placeholder = if (livePriceIdr > 0) InitialBalanceHelper.formatThousandsInput((livePriceIdr * 0.9).toLong().toString()) else "0",
                                    prefixText = "Rp",
                                    keyboardType = KeyboardType.Number
                                )
                                if (livePriceIdr > 0) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(0.95 to "-5%", 0.90 to "-10%", 0.80 to "-20%").forEach { (mult, lbl) ->
                                            SoftCryptoChip(label = lbl) {
                                                alertLowText = InitialBalanceHelper.formatThousandsInput((livePriceIdr * mult).toLong().toString())
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    vm.updateHoldingAndAlert(
                                        id = asset.id,
                                        quantity = asset.quantity,
                                        avgBuyPriceIdr = asset.avgBuyPriceIdr,
                                        catatan = asset.catatan,
                                        alertHighIdr = InitialBalanceHelper.parseAmountInput(alertHighText),
                                        alertLowIdr = InitialBalanceHelper.parseAmountInput(alertLowText),
                                        alertEnabled = alertEnabled
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(46.dp),
                                shape = RoundedCornerShape(16.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Text("Simpan Alert", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showBuyDialog) {
        val targetMeta = meta ?: CryptoCoinMeta(coinId, symbol, name)
        BuySellCryptoDialog(
            isSell = false,
            symbol = symbol,
            name = name,
            unitLabel = unitLabel,
            accentHex = PopularNonCryptoCatalog.accentHexOf(coinId, symbol),
            defaultPriceIdr = livePriceIdr,
            maxQty = Double.MAX_VALUE,
            accounts = vm.accountOptions(),
            onDismiss = { showBuyDialog = false },
            onConfirm = { qty, price, note, recordTx, akun ->
                vm.recordBuy(targetMeta, qty, price, note, recordTx, akun) {
                    showBuyDialog = false
                }
            }
        )
    }

    if (showSellDialog && asset != null) {
        BuySellCryptoDialog(
            isSell = true,
            symbol = symbol,
            name = name,
            unitLabel = unitLabel,
            accentHex = PopularNonCryptoCatalog.accentHexOf(coinId, symbol),
            defaultPriceIdr = livePriceIdr,
            maxQty = asset.quantity,
            accounts = vm.accountOptions(),
            onDismiss = { showSellDialog = false },
            onConfirm = { qty, price, note, recordTx, akun ->
                vm.recordSell(asset.id, qty, price, note, recordTx, akun) {
                    showSellDialog = false
                }
            }
        )
    }

    if (showEditDialog && asset != null) {
        EditCryptoManualDialog(
            asset = asset,
            unitLabel = unitLabel,
            accentHex = PopularNonCryptoCatalog.accentHexOf(coinId, symbol),
            onDismiss = { showEditDialog = false },
            onSave = { qty, avgBuy, note ->
                vm.updateHoldingAndAlert(
                    id = asset.id,
                    quantity = qty,
                    avgBuyPriceIdr = avgBuy,
                    catatan = note,
                    alertHighIdr = asset.alertHighIdr,
                    alertLowIdr = asset.alertLowIdr,
                    alertEnabled = asset.alertEnabled
                ) { showEditDialog = false }
            }
        )
    }

    if (showUpdatePriceDialog && asset != null) {
        UpdateManualPriceSheet(
            symbol = asset.symbol,
            name = asset.name,
            unitLabel = unitLabel,
            accentHex = PopularNonCryptoCatalog.accentHexOf(coinId, symbol),
            currentPriceIdr = livePriceIdr,
            avgBuyPriceIdr = asset.avgBuyPriceIdr,
            onDismiss = { showUpdatePriceDialog = false },
            onSave = { v ->
                vm.updateManualPrice(asset.id, v) { showUpdatePriceDialog = false }
            }
        )
    }

    if (showDeleteConfirm && asset != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Hapus ${asset.symbol}?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Catatan aset dan alert untuk ${asset.name} akan dihapus dari portofolio & watchlist.") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Rose600, contentColor = Color.White),
                    onClick = {
                        showDeleteConfirm = false
                        vm.deleteCoin(asset.id) { onBack() }
                    }
                ) { Text("Hapus", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ScrubbablePriceChart(
    points: List<CryptoChartPoint>,
    rangeDays: String,
    positive: Boolean,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val lineColor = marketLineColor(positive)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val crosshairColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    fun indexForX(x: Float, width: Float): Int {
        if (points.size <= 1 || width <= 0f) return 0
        val frac = (x / width).coerceIn(0f, 1f)
        return (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
    }

    BoxWithConstraints(modifier = modifier) {
        val boxWidthPx = with(density) { maxWidth.toPx() }
        val minVal = remember(points) { points.minOfOrNull { it.priceIdr } ?: 0.0 }
        val maxVal = remember(points) { points.maxOfOrNull { it.priceIdr } ?: 0.0 }
        val span = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 28.dp, bottom = 8.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val idx = indexForX(offset.x, size.width.toFloat())
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectIndex(idx)
                    }
                }
                .pointerInput(points) {
                    var lastIdx = -1
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val idx = indexForX(offset.x, size.width.toFloat())
                            lastIdx = idx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectIndex(idx)
                        },
                        onDragEnd = { lastIdx = -1 },
                        onDragCancel = { lastIdx = -1 },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val idx = indexForX(change.position.x, size.width.toFloat())
                            if (idx != lastIdx) {
                                lastIdx = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectIndex(idx)
                            }
                        }
                    )
                }
        ) {
            if (points.size < 2) return@Canvas
            val padY = 10f
            val usableH = (size.height - padY * 2f).coerceAtLeast(1f)

            fun pointOffset(idx: Int): Offset {
                val x = (idx.toFloat() / (points.size - 1).toFloat()) * size.width
                val norm = ((points[idx].priceIdr - minVal) / span).toFloat().coerceIn(0f, 1f)
                val y = size.height - padY - norm * usableH
                return Offset(x, y)
            }

            // Garis referensi pembukaan periode (halus & putus-putus)
            val openY = pointOffset(0).y
            drawLine(
                color = gridColor,
                start = Offset(0f, openY),
                end = Offset(size.width, openY),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            )

            val linePath = Path()
            val fillPath = Path()
            points.indices.forEach { idx ->
                val pt = pointOffset(idx)
                if (idx == 0) {
                    linePath.moveTo(pt.x, pt.y)
                    fillPath.moveTo(pt.x, size.height)
                    fillPath.lineTo(pt.x, pt.y)
                } else {
                    linePath.lineTo(pt.x, pt.y)
                    fillPath.lineTo(pt.x, pt.y)
                }
            }
            fillPath.lineTo(size.width, size.height)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.18f), lineColor.copy(alpha = 0.0f))
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            val activeIdx = selectedIndex?.coerceIn(0, points.lastIndex)
            if (activeIdx != null) {
                val pt = pointOffset(activeIdx)
                drawLine(
                    color = crosshairColor,
                    start = Offset(pt.x, 0f),
                    end = Offset(pt.x, size.height),
                    strokeWidth = 2.2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )
                drawCircle(color = lineColor.copy(alpha = 0.22f), radius = 18f, center = pt)
                drawCircle(color = surfaceColor, radius = 10f, center = pt)
                drawCircle(color = lineColor, radius = 6.5f, center = pt)
            } else {
                val endPt = pointOffset(points.lastIndex)
                drawCircle(color = lineColor.copy(alpha = 0.20f), radius = 13f, center = endPt)
                drawCircle(color = surfaceColor, radius = 7.5f, center = endPt)
                drawCircle(color = lineColor, radius = 5f, center = endPt)
            }
        }

        // Floating timestamp pill di atas titik yang digeser
        val activeIdx = selectedIndex?.coerceIn(0, points.lastIndex)
        if (activeIdx != null && boxWidthPx > 0f) {
            val activePt = points[activeIdx]
            val frac = activeIdx.toFloat() / (points.size - 1).coerceAtLeast(1).toFloat()
            val pillWidthPx = with(density) { 142.dp.toPx() }
            val rawX = (frac * boxWidthPx) - (pillWidthPx / 2f)
            val clampedX = rawX.coerceIn(0f, (boxWidthPx - pillWidthPx).coerceAtLeast(0f))
            Surface(
                modifier = Modifier
                    .offset { IntOffset(clampedX.roundToInt(), 0) }
                    .align(Alignment.TopStart),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.onSurface,
                shadowElevation = 2.dp
            ) {
                Text(
                    text = formatChartTimestamp(activePt.timestampMs, rangeDays),
                    color = MaterialTheme.colorScheme.surface,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
    }
}

internal fun formatChartTimestamp(timestampMs: Long, rangeDays: String): String {
    if (timestampMs <= 0L) return ""
    val locale = Locale.forLanguageTag("id-ID")
    val pattern = when (rangeDays) {
        "1" -> "dd MMM · HH:mm"
        "7", "30" -> "dd MMM · HH:mm"
        else -> "dd MMM yyyy"
    }
    return runCatching {
        SimpleDateFormat(pattern, locale).format(Date(timestampMs))
    }.getOrDefault("")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCryptoCoinSheet(
    vm: CryptoViewModel,
    existingCoinIds: Set<String>,
    onDismiss: () -> Unit,
    onAddWatchlist: (CryptoCoinMeta) -> Unit,
    onRecordBuy: (CryptoCoinMeta) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var q by remember { mutableStateOf("") }
    val results by vm.searchResults.collectAsState()
    val searching by vm.searching.collectAsState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Tambah Koin Crypto",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Pilih koin populer atau cari nama/kode dari CoinGecko.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            SoftSearchPill(
                query = q,
                onQueryChange = {
                    q = it
                    vm.searchCoins(it)
                },
                placeholder = "Ketik BTC, ETH, PEPE, TON...",
                showClear = q.isNotEmpty(),
                onClear = {
                    q = ""
                    vm.searchCoins("")
                },
                loading = searching
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(results, key = { it.coinId }) { meta ->
                    val alreadySaved = meta.coinId.lowercase() in existingCoinIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoinBadgeCircle(symbol = meta.symbol, accent = Color(meta.accentHex), sizeDp = 36)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(meta.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (alreadySaved) "${meta.symbol} · Tersimpan" else meta.symbol,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!alreadySaved) {
                            IconButton(
                                onClick = { onAddWatchlist(meta) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.StarBorder, contentDescription = "Pantau", tint = Amber500, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(2.dp))
                        }
                        Button(
                            onClick = { onRecordBuy(meta) },
                            shape = CircleShape,
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text("Beli", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BuySellCryptoDialog(
    isSell: Boolean,
    symbol: String,
    name: String,
    unitLabel: String = symbol,
    accentHex: Long = 0xFF6366F1,
    defaultPriceIdr: Double,
    maxQty: Double,
    accounts: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (qty: Double, priceIdr: Double, note: String, recordTx: Boolean, akun: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputByRupiah by remember { mutableStateOf(false) }
    var qtyOrRpText by remember { mutableStateOf("") }
    var priceText by remember {
        mutableStateOf(if (defaultPriceIdr > 0) InitialBalanceHelper.formatThousandsInput(defaultPriceIdr.toLong().toString()) else "")
    }
    var catatan by remember { mutableStateOf("") }
    var recordWalletTx by remember { mutableStateOf(false) }
    var selectedAkun by remember { mutableStateOf(accounts.firstOrNull() ?: "Lainnya") }

    val parsedPrice = InitialBalanceHelper.parseAmountInput(priceText)
    val parsedInput = if (inputByRupiah) {
        InitialBalanceHelper.parseAmountInput(qtyOrRpText)
    } else {
        parseFlexibleDecimal(qtyOrRpText)
    }
    val computedQty = if (inputByRupiah) {
        if (parsedPrice > 0.0) parsedInput / parsedPrice else 0.0
    } else {
        parsedInput
    }
    val totalIdr = if (inputByRupiah) parsedInput else parsedInput * parsedPrice
    val canSave = computedQty > 0.0 && parsedPrice >= 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            // Header aset + harga pasar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoinBadgeCircle(symbol = symbol, accent = Color(accentHex), sizeDp = 42)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (isSell) "Catat Jual $symbol" else "Catat Beli $symbol",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (defaultPriceIdr > 0.0) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "Harga pasar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            formatRupiah(defaultPriceIdr),
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Pill toggle mode input
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf(false to "Jumlah ($unitLabel)", true to "Nominal (Rp)").forEach { (isRp, label) ->
                    val active = inputByRupiah == isRp
                    Surface(
                        onClick = {
                            if (inputByRupiah != isRp) {
                                inputByRupiah = isRp
                                qtyOrRpText = ""
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (active) 1.5.dp else 0.dp
                    ) {
                        Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Hero input fluid & lega
            SoftCryptoHeroField(
                label = if (inputByRupiah) {
                    if (isSell) "Total penjualan" else "Total pembelian"
                } else {
                    if (isSell) "Jumlah yang dijual" else "Jumlah yang dibeli"
                },
                value = qtyOrRpText,
                onValueChange = { raw ->
                    qtyOrRpText = if (inputByRupiah) {
                        InitialBalanceHelper.formatThousandsInput(raw)
                    } else {
                        raw.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                    }
                },
                placeholder = if (inputByRupiah) "0" else if (isSell && maxQty < Double.MAX_VALUE) formatCoinQty(maxQty) else "0",
                prefixText = if (inputByRupiah) "Rp" else null,
                suffixText = if (!inputByRupiah) unitLabel else null,
                accentColor = if (isSell) Rose600 else MaterialTheme.colorScheme.primary,
                keyboardType = if (inputByRupiah) KeyboardType.Number else KeyboardType.Decimal,
                onClear = { qtyOrRpText = "" }
            )

            // Quick preset chips
            if (isSell && maxQty > 0.0 && maxQty < Double.MAX_VALUE && !inputByRupiah) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(0.25 to "25%", 0.5 to "50%", 0.75 to "75%", 1.0 to "Semua").forEach { (frac, lbl) ->
                        SoftCryptoChip(label = lbl) {
                            qtyOrRpText = formatCoinQty(maxQty * frac)
                        }
                    }
                }
            } else if (inputByRupiah && !isSell) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(100_000L to "100rb", 500_000L to "500rb", 1_000_000L to "1jt", 5_000_000L to "5jt").forEach { (amt, lbl) ->
                        SoftCryptoChip(label = lbl) {
                            qtyOrRpText = InitialBalanceHelper.formatThousandsInput(amt.toString())
                        }
                    }
                }
            }

            // Live conversion pill
            if (computedQty > 0.0 && parsedPrice > 0.0) {
                val pillColor = if (isSell) Rose500 else Emerald500
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = pillColor.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (inputByRupiah) "Estimasi jumlah" else "Estimasi total",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = marketDeltaColor(!isSell)
                        )
                        Text(
                            text = if (inputByRupiah) {
                                "${formatCoinQty(computedQty)} $unitLabel"
                            } else {
                                formatRupiah(totalIdr)
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            color = marketDeltaColor(!isSell)
                        )
                    }
                }
            }

            SoftCryptoField(
                label = if (isSell) "Harga jual per 1 $unitLabel" else "Harga beli per 1 $unitLabel",
                value = priceText,
                onValueChange = { priceText = InitialBalanceHelper.formatThousandsInput(it) },
                placeholder = "0",
                prefixText = "Rp",
                keyboardType = KeyboardType.Number,
                trailingLabel = if (defaultPriceIdr > 0.0) "Pakai pasar" else null,
                onTrailingClick = {
                    priceText = InitialBalanceHelper.formatThousandsInput(defaultPriceIdr.toLong().toString())
                }
            )

            SoftCryptoField(
                label = "Catatan (opsional)",
                value = catatan,
                onValueChange = { catatan = it },
                placeholder = if (unitLabel == "gr" || unitLabel == "lbr" || unitLabel == "unit") {
                    "Mis. Bibit, Stockbit, Antam, Pluang"
                } else {
                    "Mis. DCA Indodax, Tokocrypto, Binance"
                },
                keyboardType = KeyboardType.Text
            )

            // Toggle sinkron dompet
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isSell) "Tambah ke saldo dompet" else "Potong dari saldo dompet",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Otomatis tercatat sebagai transaksi Investasi",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = recordWalletTx, onCheckedChange = { recordWalletTx = it })
                    }
                    if (recordWalletTx) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            accounts.forEach { acc ->
                                val active = acc == selectedAkun
                                Surface(
                                    onClick = { selectedAkun = acc },
                                    shape = CircleShape,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 6.dp, end = 11.dp, top = 5.dp, bottom = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AccountLogoBadge(accountName = acc, size = 18.dp, cornerRadius = 6.dp)
                                        Text(
                                            text = acc,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                enabled = canSave,
                onClick = { onConfirm(computedQty, parsedPrice, catatan, recordWalletTx, selectedAkun) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSell) Rose600 else MarketUpGreen,
                    contentColor = Color.White
                )
            ) {
                Text(
                    if (isSell) "Simpan Penjualan $symbol" else "Simpan Pembelian $symbol",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditCryptoManualDialog(
    asset: CryptoAssetEntity,
    unitLabel: String = asset.symbol,
    accentHex: Long = 0xFF6366F1,
    onDismiss: () -> Unit,
    onSave: (qty: Double, avgBuyIdr: Double, note: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var qtyText by remember { mutableStateOf(if (asset.quantity > 0) formatCoinQty(asset.quantity) else "") }
    var avgText by remember {
        mutableStateOf(if (asset.avgBuyPriceIdr > 0) InitialBalanceHelper.formatThousandsInput(asset.avgBuyPriceIdr.toLong().toString()) else "")
    }
    var note by remember { mutableStateOf(asset.catatan) }
    val previewQty = parseFlexibleDecimal(qtyText)
    val previewAvg = InitialBalanceHelper.parseAmountInput(avgText)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CoinBadgeCircle(symbol = asset.symbol, accent = Color(accentHex), sizeDp = 42)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Edit Posisi ${asset.symbol}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(asset.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SoftCryptoHeroField(
                label = "Jumlah ($unitLabel)",
                value = qtyText,
                onValueChange = { qtyText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                placeholder = "0",
                suffixText = unitLabel,
                keyboardType = KeyboardType.Decimal,
                onClear = { qtyText = "" }
            )

            SoftCryptoField(
                label = "Harga beli rata-rata",
                value = avgText,
                onValueChange = { avgText = InitialBalanceHelper.formatThousandsInput(it) },
                placeholder = "0",
                prefixText = "Rp",
                keyboardType = KeyboardType.Number
            )

            if (previewQty > 0.0 && previewAvg > 0.0) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total modal tercatat", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            formatRupiah(previewQty * previewAvg),
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            SoftCryptoField(
                label = "Catatan (opsional)",
                value = note,
                onValueChange = { note = it },
                placeholder = "Tempat simpan / catatan transaksi",
                keyboardType = KeyboardType.Text
            )

            Button(
                onClick = { onSave(previewQty, previewAvg, note) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Text("Simpan Perubahan", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun UpdateManualPriceSheet(
    symbol: String,
    name: String,
    unitLabel: String,
    accentHex: Long,
    currentPriceIdr: Double,
    avgBuyPriceIdr: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var priceText by remember(symbol, currentPriceIdr) {
        mutableStateOf(if (currentPriceIdr > 0) InitialBalanceHelper.formatThousandsInput(currentPriceIdr.toLong().toString()) else "")
    }
    val nextPrice = InitialBalanceHelper.parseAmountInput(priceText)
    val basePrice = avgBuyPriceIdr.takeIf { it > 0.0 } ?: currentPriceIdr
    val diffPct = if (basePrice > 0.0 && nextPrice > 0.0) ((nextPrice - basePrice) / basePrice) * 100.0 else 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CoinBadgeCircle(symbol = symbol, accent = Color(accentHex), sizeDp = 42)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Perbarui Harga $symbol", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Harga / NAV terbaru per $unitLabel", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SoftCryptoHeroField(
                label = "Harga pasar sekarang",
                value = priceText,
                onValueChange = { priceText = InitialBalanceHelper.formatThousandsInput(it) },
                placeholder = "0",
                prefixText = "Rp",
                keyboardType = KeyboardType.Number,
                onClear = { priceText = "" }
            )

            if (currentPriceIdr > 0.0) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.95 to "-5%", 0.99 to "-1%", 1.01 to "+1%", 1.05 to "+5%", 1.10 to "+10%").forEach { (mult, lbl) ->
                        SoftCryptoChip(label = lbl) {
                            priceText = InitialBalanceHelper.formatThousandsInput((currentPriceIdr * mult).toLong().toString())
                        }
                    }
                }
            }

            if (basePrice > 0.0 && nextPrice > 0.0) {
                val isUp = diffPct >= 0.0
                val tint = marketDeltaColor(isUp)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = (if (isUp) Emerald500 else Rose500).copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            if (avgBuyPriceIdr > 0.0) "Selisih dari harga beli" else "Perubahan harga",
                            style = MaterialTheme.typography.labelMedium,
                            color = tint
                        )
                        Text(
                            "${if (isUp) "▲" else "▼"} ${formatSignedPct(diffPct)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            color = tint
                        )
                    }
                }
            }

            Button(
                enabled = nextPrice > 0.0,
                onClick = { onSave(nextPrice) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Text("Simpan Harga Terbaru", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
fun CoinBadgeCircle(symbol: String, accent: Color, sizeDp: Int = 40) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol.take(4),
            color = accent,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (symbol.length > 3) 9.sp else 11.sp),
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun StatCell(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SparklineMiniChart(
    points: List<Double>,
    positive: Boolean,
    modifier: Modifier = Modifier
) {
    val strokeColor = if (positive) Emerald500 else Rose500
    Canvas(modifier = modifier) {
        if (points.size < 2) {
            drawLine(
                color = strokeColor.copy(alpha = 0.45f),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
            return@Canvas
        }
        val minVal = points.minOrNull() ?: 0.0
        val maxVal = points.maxOrNull() ?: 0.0
        val span = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0
        val path = Path()
        points.forEachIndexed { idx, v ->
            val x = (idx.toFloat() / (points.size - 1).toFloat()) * size.width
            val normY = ((v - minVal) / span).toFloat().coerceIn(0f, 1f)
            val y = size.height - normY * (size.height - 6f) - 3f
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun formatDisplayAmount(idr: Double, usd: Double, currency: CryptoCurrencyDisplay): String =
    if (currency == CryptoCurrencyDisplay.IDR) formatRupiah(idr) else formatUsd(usd)

private fun formatUsd(value: Double): String {
    val fmt = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = if (abs(value) < 10.0) 2 else 0
        maximumFractionDigits = if (abs(value) < 1.0) 4 else 2
    }
    return "$${fmt.format(value)}"
}

fun formatSignedRupiah(value: Double): String {
    val prefix = if (value >= 0.0) "+" else "-"
    return "$prefix${formatRupiah(abs(value))}"
}

private fun formatSignedUsd(value: Double): String {
    val prefix = if (value >= 0.0) "+" else "-"
    return "$prefix${formatUsd(abs(value))}"
}

fun formatSignedPct(pct: Double): String {
    val prefix = if (pct >= 0.0) "+" else ""
    return String.format(Locale.forLanguageTag("id-ID"), "%s%.2f%%", prefix, pct)
}

fun formatCoinQty(qty: Double): String {
    if (qty <= 0.0) return "0"
    val s = BigDecimal.valueOf(qty).setScale(6, java.math.RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString()
    return s.replace('.', ',')
}

private fun shortRupiahCompact(value: Double): String {
    val absVal = abs(value)
    val loc = Locale.forLanguageTag("id-ID")
    return when {
        absVal >= 1_000_000_000 -> String.format(loc, "Rp %.2fM", value / 1_000_000_000.0)
        absVal >= 1_000_000 -> String.format(loc, "Rp %.1fjt", value / 1_000_000.0)
        absVal >= 1_000 -> String.format(loc, "Rp %.0frb", value / 1_000.0)
        else -> formatRupiah(value)
    }
}

private fun parseFlexibleDecimal(raw: String): Double {
    val clean = raw.trim().replace(" ", "")
    if (clean.isEmpty()) return 0.0
    val normalized = if (clean.contains(',') && clean.contains('.')) {
        if (clean.lastIndexOf(',') > clean.lastIndexOf('.')) {
            clean.replace(".", "").replace(",", ".")
        } else {
            clean.replace(",", "")
        }
    } else {
        clean.replace(",", ".")
    }
    return normalized.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
}

@Composable
private fun SoftCryptoChip(
    label: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
        }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (active) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SoftCryptoHeroField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    prefixText: String? = null,
    suffixText: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    keyboardType: KeyboardType = KeyboardType.Decimal,
    onClear: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) {
            accentColor.copy(alpha = 0.78f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
        },
        label = "cryptoHeroFieldBorder"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f))
            .border(width = if (focused) 1.5.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(22.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!prefixText.isNullOrBlank()) {
                Text(
                    text = prefixText,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 19.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
                Spacer(Modifier.width(8.dp))
            }
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f)
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    cursorBrush = SolidColor(accentColor),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next)
                )
            }
            if (!suffixText.isNullOrBlank()) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = suffixText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            if (value.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
                        .clickable(onClick = onClear),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Hapus",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SoftCryptoField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    prefixText: String? = null,
    trailingLabel: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        } else {
            Color.Transparent
        },
        label = "softCryptoFieldBorder"
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!trailingLabel.isNullOrBlank() && onTrailingClick != null) {
                Text(
                    text = trailingLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onTrailingClick)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.44f),
            border = BorderStroke(if (focused) 1.3.dp else 0.dp, borderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!prefixText.isNullOrBlank()) {
                    Text(
                        text = prefixText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(7.dp))
                }
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focused = it.isFocused },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = if (keyboardType == KeyboardType.Number || keyboardType == KeyboardType.Decimal) "tnum" else "normal"
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTickerPreferenceBar(
    selected: InvestmentMarketMode,
    onSelect: (InvestmentMarketMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Ticker Beranda",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            listOf(
                InvestmentMarketMode.CRYPTO to "₿ Crypto",
                InvestmentMarketMode.NON_CRYPTO to "📈 Non-Crypto"
            ).forEach { (mode, label) ->
                val active = selected == mode
                Surface(
                    onClick = { onSelect(mode) },
                    shape = CircleShape,
                    color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddNonCryptoAssetSheet(
    existingIds: Set<String>,
    quotesByCoinId: Map<String, CryptoMarketQuote>,
    onDismiss: () -> Unit,
    onAddWatchlist: (NonCryptoAssetMeta) -> Unit,
    onRecordBuy: (NonCryptoAssetMeta) -> Unit,
    onAddCustom: (NonCryptoAssetMeta, Double, Double, Double, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    var filterCat by remember { mutableStateOf(NonCryptoCategory.ALL) }
    var showCustomForm by remember { mutableStateOf(false) }

    var customName by remember { mutableStateOf("") }
    var customSymbol by remember { mutableStateOf("") }
    var customCategory by remember { mutableStateOf(NonCryptoCategory.MUTUAL_FUND) }
    var customUnit by remember { mutableStateOf("unit") }
    var customQty by remember { mutableStateOf("") }
    var customBuyPrice by remember { mutableStateOf("") }
    var customNote by remember { mutableStateOf("") }

    val filtered = remember(search, filterCat) {
        PopularNonCryptoCatalog.items.filter { item ->
            val catOk = filterCat == NonCryptoCategory.ALL || item.category == filterCat
            val q = search.trim()
            val qOk = q.isBlank() ||
                item.name.contains(q, ignoreCase = true) ||
                item.symbol.contains(q, ignoreCase = true) ||
                item.category.label.contains(q, ignoreCase = true)
            catOk && qOk
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = "Tambah Investasi Non-Crypto",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Emas, Saham IDX/AS, Reksa Dana, SBN, atau aset kustom.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Switcher pill Katalog / + Kustom
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf(false to "Pilih Katalog", true to "+ Aset Kustom").forEach { (isCustom, lbl) ->
                    val active = showCustomForm == isCustom
                    Surface(
                        onClick = { showCustomForm = isCustom },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (active) 1.5.dp else 0.dp
                    ) {
                        Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (showCustomForm) {
                val previewQty = parseFlexibleDecimal(customQty)
                val previewPrice = InitialBalanceHelper.parseAmountInput(customBuyPrice)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NonCryptoCategory.selectableCategories.forEach { cat ->
                            SoftCryptoChip(
                                label = cat.label,
                                active = customCategory == cat
                            ) {
                                customCategory = cat
                                customUnit = cat.defaultUnit
                            }
                        }
                    }
                    SoftCryptoField(
                        label = "Nama Instrumen",
                        value = customName,
                        onValueChange = { customName = it },
                        placeholder = "Mis. Sucorinvest Money Market"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SoftCryptoField(
                            label = "Kode / Simbol",
                            value = customSymbol,
                            onValueChange = { customSymbol = it.uppercase().take(8) },
                            placeholder = "SMMF / BBTN",
                            modifier = Modifier.weight(1f)
                        )
                        SoftCryptoField(
                            label = "Satuan",
                            value = customUnit,
                            onValueChange = { customUnit = it.take(10) },
                            placeholder = "unit / gr / lbr",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    SoftCryptoHeroField(
                        label = "Jumlah dimiliki (opsional, 0 = watchlist)",
                        value = customQty,
                        onValueChange = { customQty = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                        placeholder = "0",
                        suffixText = customUnit.ifBlank { "unit" },
                        keyboardType = KeyboardType.Decimal,
                        onClear = { customQty = "" }
                    )
                    SoftCryptoField(
                        label = "Harga / NAV per $customUnit",
                        value = customBuyPrice,
                        onValueChange = { customBuyPrice = InitialBalanceHelper.formatThousandsInput(it) },
                        placeholder = "0",
                        prefixText = "Rp",
                        keyboardType = KeyboardType.Number
                    )
                    if (previewQty > 0.0 && previewPrice > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Emerald500.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Estimasi nilai aset", style = MaterialTheme.typography.labelMedium, color = marketDeltaColor(true))
                                Text(
                                    formatRupiah(previewQty * previewPrice),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = marketDeltaColor(true)
                                )
                            }
                        }
                    }
                    SoftCryptoField(
                        label = "Catatan (opsional)",
                        value = customNote,
                        onValueChange = { customNote = it },
                        placeholder = "Mis. Bibit, Stockbit, Pegadaian"
                    )
                    Button(
                        onClick = {
                            if (customName.isNotBlank() || customSymbol.isNotBlank()) {
                                val meta = PopularNonCryptoCatalog.buildCustomAssetMeta(
                                    name = customName,
                                    symbol = customSymbol,
                                    category = customCategory,
                                    unit = customUnit
                                )
                                onAddCustom(meta, previewQty, previewPrice, previewPrice, customNote)
                            }
                        },
                        enabled = customName.isNotBlank() || customSymbol.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Text("Simpan Aset Non-Crypto", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
            } else {
                SoftSearchPill(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Cari Emas, BBCA, BBRI, AAPL, RDPU, SBN...",
                    showClear = search.isNotBlank(),
                    onClear = { search = "" },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NonCryptoCategory.entries.filter { it != NonCryptoCategory.CUSTOM }.forEach { cat ->
                        SoftCryptoChip(
                            label = cat.label,
                            active = filterCat == cat
                        ) { filterCat = cat }
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.assetId }) { item ->
                        val q = quotesByCoinId[item.assetId.lowercase()]
                        val exists = item.assetId.lowercase() in existingIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoinBadgeCircle(symbol = item.symbol, accent = Color(item.accentHex), sizeDp = 36)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${item.symbol} · ${item.category.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    item.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (q != null && q.priceIdr > 0) {
                                    Text(
                                        "${formatRupiah(q.priceIdr)} / ${item.unit}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (!exists) {
                                IconButton(onClick = { onAddWatchlist(item) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.StarBorder, contentDescription = "Watchlist", tint = Amber500, modifier = Modifier.size(20.dp))
                                }
                            }
                            Button(
                                onClick = { onRecordBuy(item) },
                                shape = CircleShape,
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 5.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Text("Beli", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
