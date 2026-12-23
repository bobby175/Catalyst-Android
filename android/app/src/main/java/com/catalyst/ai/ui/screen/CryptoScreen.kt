package com.catalyst.ai.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.data.CryptoAssetEntity
import com.catalyst.ai.network.CryptoCoinMeta
import com.catalyst.ai.network.CryptoMarketQuote
import com.catalyst.ai.network.PopularCryptoCatalog
import com.catalyst.ai.ui.CatalystSnackbarHost
import com.catalyst.ai.ui.CryptoCurrencyDisplay
import com.catalyst.ai.ui.CryptoHubTab
import com.catalyst.ai.ui.CryptoUiState
import com.catalyst.ai.ui.CryptoViewModel
import com.catalyst.ai.ui.theme.Amber500
import com.catalyst.ai.ui.theme.Berry500
import com.catalyst.ai.ui.theme.Berry600
import com.catalyst.ai.ui.theme.Emerald100
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Mint300
import com.catalyst.ai.ui.theme.Orchid500
import com.catalyst.ai.ui.theme.Rose100
import com.catalyst.ai.ui.theme.Rose500
import com.catalyst.ai.ui.theme.Rose600
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.ui.theme.brandBrush
import com.catalyst.ai.ui.theme.brandHeaderBackground
import com.catalyst.ai.util.formatRupiah
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CryptoScreen(
    vm: CryptoViewModel,
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit
) {
    val state by vm.uiState.collectAsState()
    val message by vm.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var showAddSheet by remember { mutableStateOf(false) }
    var buyMetaTarget by remember { mutableStateOf<CryptoCoinMeta?>(null) }
    var buyDefaultPrice by remember { mutableStateOf(0.0) }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { CatalystSnackbarHost(snackbar, aboveFloatingBar = false) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            CryptoHero(
                state = state,
                onBack = onBack,
                onToggleCurrency = vm::toggleCurrency,
                onToggleHide = vm::toggleHideBalance,
                onRefresh = { vm.refreshPrices(force = true) }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "tabs") {
                    CryptoSegmentedTabs(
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
                            placeholder = "Cari koin (BTC, ETH, SOL...)",
                            showClear = state.query.isNotBlank(),
                            onClear = { vm.setQuery("") },
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                vm.searchCoins("")
                                showAddSheet = true
                            },
                            modifier = Modifier.height(44.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tambah", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                state.lastError?.let { err ->
                    item(key = "error-banner") {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Rose100)
                        ) {
                            Text(
                                text = "Info harga: $err (menampilkan data cache terakhir)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Rose700,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                val list = if (state.tab == CryptoHubTab.PORTFOLIO) state.holdings else state.watchlist
                if (list.isEmpty()) {
                    item(key = "empty-info") {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (state.tab == CryptoHubTab.PORTFOLIO) {
                                        "Belum ada aset crypto di portofolio"
                                    } else {
                                        "Watchlist masih kosong"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Ketuk + Tambah atau pilih koin populer di bawah untuk pantau harga & catat kepemilikan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        vm.searchCoins("")
                                        showAddSheet = true
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pilih Koin")
                                }
                            }
                        }
                    }

                    if (state.popularPreview.isNotEmpty()) {
                        item(key = "popular-header") {
                            Text(
                                text = "Harga Pasar Populer (Live)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(state.popularPreview, key = { "pop-${it.coinId}" }) { quote ->
                            val meta = PopularCryptoCatalog.findMeta(quote.coinId, quote.symbol)
                                ?: CryptoCoinMeta(quote.coinId, quote.symbol, quote.name)
                            CryptoPreviewQuoteCard(
                                quote = quote,
                                currency = state.currency,
                                accentColor = Color(meta.accentHex),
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
                        CryptoAssetCard(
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
        AddCryptoCoinSheet(
            vm = vm,
            existingCoinIds = state.allCoins.mapTo(HashSet()) { it.coinId.lowercase() },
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

    buyMetaTarget?.let { meta ->
        BuySellCryptoDialog(
            isSell = false,
            symbol = meta.symbol,
            name = meta.name,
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
private fun CryptoHero(
    state: CryptoUiState,
    onBack: () -> Unit,
    onToggleCurrency: () -> Unit,
    onToggleHide: () -> Unit,
    onRefresh: () -> Unit
) {
    val statusBars = WindowInsets.statusBars.asPaddingValues()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .brandHeaderBackground(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .padding(top = statusBars.calculateTopPadding())
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Pantau Crypto",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                CurrencyTogglePill(
                    selected = state.currency,
                    onToggle = onToggleCurrency
                )
                IconButton(onClick = onToggleHide, modifier = Modifier.size(36.dp)) {
                    Icon(
                        if (state.hideBalance) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Sembunyikan",
                        tint = Color.White
                    )
                }
                IconButton(onClick = onRefresh, enabled = !state.refreshing, modifier = Modifier.size(36.dp)) {
                    if (state.refreshing) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Harga", tint = Color.White)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "Total Aset Crypto",
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Spacer(Modifier.height(4.dp))
            val displayTotal = when {
                state.hideBalance && state.currency == CryptoCurrencyDisplay.IDR -> "Rp ••••••"
                state.hideBalance -> "$ ••••••"
                state.currency == CryptoCurrencyDisplay.IDR -> formatRupiah(state.totalAssetIdr)
                else -> formatUsd(state.totalAssetUsd)
            }
            Text(
                text = displayTotal,
                color = Color.White,
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp, lineHeight = 34.sp),
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(6.dp))
            val is24hUp = state.totalChange24hPct >= 0.0
            val change24hAmt = if (state.currency == CryptoCurrencyDisplay.IDR) {
                formatSignedRupiah(state.totalChange24hIdr)
            } else {
                formatSignedUsd(state.totalChange24hIdr / state.usdToIdr.coerceAtLeast(1.0))
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (is24hUp) Mint300.copy(alpha = 0.25f) else Rose100.copy(alpha = 0.28f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (state.hideBalance) "•••• (24j)" else "$change24hAmt (${formatSignedPct(state.totalChange24hPct)}) · 24j",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Sumber: ${state.priceSource} · 1 USD = ${formatRupiah(state.usdToIdr)}",
                color = Color.White.copy(alpha = 0.82f),
                style = MaterialTheme.typography.labelSmall
            )

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassStatBox(
                    modifier = Modifier.weight(1f),
                    label = "Modal Beli",
                    value = if (state.hideBalance) "••••" else formatDisplayAmount(
                        state.totalCostIdr,
                        state.totalCostIdr / state.usdToIdr.coerceAtLeast(1.0),
                        state.currency
                    ),
                    valueColor = Color.White
                )
                val profitColor = if (state.totalProfitIdr >= 0) Mint300 else Rose100
                GlassStatBox(
                    modifier = Modifier.weight(1f),
                    label = "Total Profit",
                    value = if (state.hideBalance) {
                        "••••"
                    } else {
                        val amt = if (state.currency == CryptoCurrencyDisplay.IDR) {
                            formatSignedRupiah(state.totalProfitIdr)
                        } else {
                            formatSignedUsd(state.totalProfitIdr / state.usdToIdr.coerceAtLeast(1.0))
                        }
                        "$amt (${formatSignedPct(state.totalProfitPct)})"
                    },
                    valueColor = profitColor
                )
            }
        }
    }
}

@Composable
private fun CurrencyTogglePill(
    selected: CryptoCurrencyDisplay,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.2f))
            .clickable(onClick = onToggle)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CryptoCurrencyDisplay.entries.forEach { cur ->
            val active = cur == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (active) Color.White else Color.Transparent)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = cur.code,
                    color = if (active) Berry600 else Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun GlassStatBox(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    valueColor: Color
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = valueColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CryptoSegmentedTabs(
    selected: CryptoHubTab,
    portfolioCount: Int,
    watchlistCount: Int,
    onSelect: (CryptoHubTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp)
    ) {
        listOf(
            CryptoHubTab.PORTFOLIO to "Portofolio ($portfolioCount)",
            CryptoHubTab.WATCHLIST to "Watchlist ($watchlistCount)"
        ).forEach { (tab, title) ->
            val active = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun CryptoAssetCard(
    asset: CryptoAssetEntity,
    currency: CryptoCurrencyDisplay,
    usdToIdr: Double,
    hideBalance: Boolean,
    onClick: () -> Unit
) {
    val meta = PopularCryptoCatalog.findMeta(asset.coinId, asset.symbol)
    val accent = Color(meta?.accentHex ?: 0xFF8E5BD8)
    val isUp = asset.change24hPct >= 0.0
    val unitPriceUsd = asset.lastPriceUsd.takeIf { it > 0.0 } ?: (asset.lastPriceIdr / usdToIdr.coerceAtLeast(1.0))

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        onClick = onClick
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoinBadgeCircle(symbol = asset.symbol, accent = accent)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = asset.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = asset.symbol,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            if (asset.marketCapRank > 0) append("Rank #${asset.marketCapRank}")
                            else append(asset.priceSource.ifBlank { "Live" })
                            if (asset.alertEnabled) append(" · 🔔 Alert")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SparklineMiniChart(
                    points = asset.sparklinePoints(),
                    positive = isUp,
                    modifier = Modifier
                        .width(62.dp)
                        .height(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (asset.lastPriceIdr > 0) {
                            formatDisplayAmount(asset.lastPriceIdr, unitPriceUsd, currency)
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    ChangePercentPill(pct = asset.change24hPct)
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(8.dp))

            if (asset.isHolding) {
                val pnlUp = asset.profitLossIdr >= 0.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hideBalance) {
                            "•••• ${asset.symbol}"
                        } else {
                            "${formatCoinQty(asset.quantity)} ${asset.symbol} · Modal ${shortRupiahCompact(asset.costBasisIdr)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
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
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (asset.costBasisIdr > 0.0) {
                            if (pnlUp) Emerald700 else Rose600
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            } else {
                Text(
                    text = "Watchlist · Ketuk untuk lihat grafik & catat aset",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CryptoPreviewQuoteCard(
    quote: CryptoMarketQuote,
    currency: CryptoCurrencyDisplay,
    accentColor: Color,
    onWatch: () -> Unit,
    onBuy: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoinBadgeCircle(symbol = quote.symbol, accent = accentColor)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${quote.name} (${quote.symbol})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (quote.marketCapRank > 0) "Rank #${quote.marketCapRank} · ${quote.source}" else quote.source,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SparklineMiniChart(
                    points = quote.sparkline7d,
                    positive = quote.change24hPct >= 0.0,
                    modifier = Modifier
                        .width(58.dp)
                        .height(26.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatDisplayAmount(quote.priceIdr, quote.priceUsd, currency),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    ChangePercentPill(pct = quote.change24hPct)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onWatch,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(Icons.Default.StarBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pantau", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onBuy,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Catat Aset", style = MaterialTheme.typography.labelMedium)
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
    val meta = PopularCryptoCatalog.findMeta(coinId, asset?.symbol ?: quote?.symbol.orEmpty())
    val accent = Color(meta?.accentHex ?: 0xFF8E5BD8)
    val symbol = asset?.symbol ?: quote?.symbol ?: meta?.symbol ?: coinId.uppercase()
    val name = asset?.name ?: quote?.name ?: meta?.name ?: coinId
    val priceIdr = asset?.lastPriceIdr?.takeIf { it > 0 } ?: quote?.priceIdr ?: 0.0
    val change24h = asset?.change24hPct ?: quote?.change24hPct ?: 0.0
    val high24h = asset?.high24hIdr?.takeIf { it > 0 } ?: quote?.high24hIdr ?: priceIdr
    val low24h = asset?.low24hIdr?.takeIf { it > 0 } ?: quote?.low24hIdr ?: priceIdr
    val source = asset?.priceSource?.ifBlank { null } ?: quote?.source ?: state.priceSource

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
                    .padding(top = statusBars.calculateTopPadding() + 6.dp, start = 8.dp, end = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
                CoinBadgeCircle(symbol = symbol, accent = accent, sizeDp = 34)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "$name ($symbol)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (asset == null) {
                    IconButton(onClick = {
                        vm.addToWatchlist(meta ?: CryptoCoinMeta(coinId, symbol, name))
                    }) {
                        Icon(Icons.Default.StarBorder, contentDescription = "Tambah Watchlist", tint = Amber500)
                    }
                } else {
                    Icon(Icons.Default.Star, contentDescription = "Di Watchlist", tint = Amber500)
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus Koin", tint = MaterialTheme.colorScheme.error)
                    }
                }
                IconButton(onClick = {
                    vm.refreshPrices(force = true)
                    vm.loadChart(coinId, detail.rangeDays)
                }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Card 1: Harga & Grafik Interaktif
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = "Harga Pasar (IDR)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (priceIdr > 0) formatRupiah(priceIdr) else "Memuat...",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            ChangePercentPill(pct = change24h, suffix = " (24j)")
                        }

                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (detail.chartLoading && detail.chartPoints.isEmpty()) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            } else if (detail.chartPoints.size < 2) {
                                Text(
                                    text = "Grafik historis belum tersedia untuk koin ini",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                InteractiveAreaPriceChart(
                                    points = detail.chartPoints,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("1" to "24J", "7" to "7H", "30" to "30H", "365" to "1T").forEach { (days, label) ->
                                val active = detail.rangeDays == days
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable { vm.loadChart(coinId, days) }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCell(modifier = Modifier.weight(1f), label = "Sumber Harga", value = source)
                            StatCell(modifier = Modifier.weight(1f), label = "Kurs USD", value = formatRupiah(state.usdToIdr))
                        }
                    }
                }

                // Card 2: Posisi Aset Saya
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Posisi Aset Saya",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Aset $symbol Kamu",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (asset != null && asset.isHolding && asset.costBasisIdr > 0.0) {
                                val profitUp = asset.profitLossIdr >= 0.0
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (profitUp) Emerald100 else Rose100)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${if (profitUp) "Profit" else "Rugi"} ${formatSignedPct(asset.profitLossPct)}",
                                        color = if (profitUp) Emerald700 else Rose700,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        val qty = asset?.quantity ?: 0.0
                        val currentVal = (asset?.currentValueIdr ?: 0.0)
                        val avgBuy = asset?.avgBuyPriceIdr ?: 0.0
                        val pnl = asset?.profitLossIdr ?: 0.0

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCell(
                                modifier = Modifier.weight(1f),
                                label = "Jumlah Dimiliki",
                                value = "${formatCoinQty(qty)} $symbol"
                            )
                            StatCell(
                                modifier = Modifier.weight(1f),
                                label = "Nilai Sekarang",
                                value = formatRupiah(currentVal)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCell(
                                modifier = Modifier.weight(1f),
                                label = "Harga Beli Rata-rata",
                                value = if (avgBuy > 0) formatRupiah(avgBuy) else "—"
                            )
                            StatCell(
                                modifier = Modifier.weight(1f),
                                label = "Untung / Rugi",
                                value = if (asset != null && asset.costBasisIdr > 0) formatSignedRupiah(pnl) else "—",
                                valueColor = if (pnl >= 0) Emerald700 else Rose600
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(brandBrush())
                                    .clickable { showBuyDialog = true }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+ Catat Beli / Tambah",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (asset != null && asset.isHolding) {
                                OutlinedButton(
                                    onClick = { showSellDialog = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(vertical = 12.dp)
                                ) {
                                    Text("Catat Jual", fontWeight = FontWeight.SemiBold)
                                }
                            } else if (asset != null) {
                                OutlinedButton(
                                    onClick = { showEditDialog = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(vertical = 12.dp)
                                ) {
                                    Text("Edit Manual", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        if (asset != null && asset.isHolding) {
                            Spacer(Modifier.height(6.dp))
                            TextButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Ubah jumlah / modal manual", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // Card 3: Alert Target Harga
                if (asset != null) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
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
                                        text = "Alert Target Harga (Opsional)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Notifikasi saat harga menembus target",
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
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = alertHighText,
                                    onValueChange = { alertHighText = it.filter { ch -> ch.isDigit() } },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Target Naik (IDR)") },
                                    placeholder = { Text("Misal: ${(priceIdr * 1.1).toLong()}") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = alertLowText,
                                    onValueChange = { alertLowText = it.filter { ch -> ch.isDigit() } },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Target Turun (IDR, opsional)") },
                                    placeholder = { Text("Misal: ${(priceIdr * 0.9).toLong()}") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }

                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    vm.updateHoldingAndAlert(
                                        id = asset.id,
                                        quantity = asset.quantity,
                                        avgBuyPriceIdr = asset.avgBuyPriceIdr,
                                        catatan = asset.catatan,
                                        alertHighIdr = alertHighText.toDoubleOrNull() ?: 0.0,
                                        alertLowIdr = alertLowText.toDoubleOrNull() ?: 0.0,
                                        alertEnabled = alertEnabled
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Simpan Pengaturan Alert")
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
            defaultPriceIdr = priceIdr,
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
            defaultPriceIdr = priceIdr,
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

    if (showDeleteConfirm && asset != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus ${asset.symbol}?") },
            text = { Text("Catatan aset dan alert untuk ${asset.name} akan dihapus dari portofolio & watchlist.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    vm.deleteCoin(asset.id) { onBack() }
                }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }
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
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Tambah Koin Crypto",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Pilih koin populer atau cari nama/kode koin dari CoinGecko.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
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
            Spacer(Modifier.height(10.dp))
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
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoinBadgeCircle(symbol = meta.symbol, accent = Color(meta.accentHex), sizeDp = 34)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(meta.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (alreadySaved) "${meta.symbol} · Sudah ada" else meta.symbol,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!alreadySaved) {
                            OutlinedButton(
                                onClick = { onAddWatchlist(meta) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Pantau", style = MaterialTheme.typography.labelSmall)
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                        Button(
                            onClick = { onRecordBuy(meta) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Beli", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuySellCryptoDialog(
    isSell: Boolean,
    symbol: String,
    name: String,
    defaultPriceIdr: Double,
    maxQty: Double,
    accounts: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (qty: Double, priceIdr: Double, note: String, recordTx: Boolean, akun: String) -> Unit
) {
    var inputByRupiah by remember { mutableStateOf(false) }
    var qtyOrRpText by remember { mutableStateOf("") }
    var priceText by remember {
        mutableStateOf(if (defaultPriceIdr > 0) defaultPriceIdr.toLong().toString() else "")
    }
    var catatan by remember { mutableStateOf("") }
    var recordWalletTx by remember { mutableStateOf(false) }
    var selectedAkun by remember { mutableStateOf(accounts.firstOrNull() ?: "Lainnya") }

    val parsedPrice = priceText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val parsedInput = qtyOrRpText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val computedQty = if (inputByRupiah) {
        if (parsedPrice > 0.0) parsedInput / parsedPrice else 0.0
    } else {
        parsedInput
    }
    val totalIdr = if (inputByRupiah) parsedInput else parsedInput * parsedPrice

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isSell) "Catat Jual $symbol" else "Catat Beli $name ($symbol)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false to "Input Jumlah $symbol", true to "Input Rupiah").forEach { (isRp, label) ->
                        val active = inputByRupiah == isRp
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { inputByRupiah = isRp }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = qtyOrRpText,
                    onValueChange = { qtyOrRpText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (inputByRupiah) "Nominal Total (Rp)" else "Jumlah $symbol") },
                    placeholder = {
                        Text(
                            if (inputByRupiah) "Misal: 1000000"
                            else if (isSell && maxQty < Double.MAX_VALUE) "Maks ${formatCoinQty(maxQty)}"
                            else "Misal: 0.015"
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (isSell) "Harga Jual per 1 $symbol (IDR)" else "Harga Beli per 1 $symbol (IDR)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp)
                )
                if (computedQty > 0.0 && parsedPrice > 0.0) {
                    Text(
                        text = if (inputByRupiah) {
                            "Setara ${formatCoinQty(computedQty)} $symbol"
                        } else {
                            "Total: ${formatRupiah(totalIdr)}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                OutlinedTextField(
                    value = catatan,
                    onValueChange = { catatan = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Catatan (opsional)") },
                    placeholder = { Text("Misal: DCA Indodax / Tokocrypto") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isSell) "Tambah ke saldo dompet" else "Potong dari saldo dompet",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = recordWalletTx, onCheckedChange = { recordWalletTx = it })
                }
                if (recordWalletTx) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        accounts.forEach { acc ->
                            val active = acc == selectedAkun
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { selectedAkun = acc }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = acc,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = computedQty > 0.0 && parsedPrice >= 0.0,
                onClick = { onConfirm(computedQty, parsedPrice, catatan, recordWalletTx, selectedAkun) }
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun EditCryptoManualDialog(
    asset: CryptoAssetEntity,
    onDismiss: () -> Unit,
    onSave: (qty: Double, avgBuyIdr: Double, note: String) -> Unit
) {
    var qtyText by remember { mutableStateOf(if (asset.quantity > 0) formatCoinQty(asset.quantity) else "0") }
    var avgText by remember { mutableStateOf(if (asset.avgBuyPriceIdr > 0) asset.avgBuyPriceIdr.toLong().toString() else "0") }
    var note by remember { mutableStateOf(asset.catatan) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Posisi ${asset.symbol}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Jumlah ${asset.symbol}") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = avgText,
                    onValueChange = { avgText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Harga Beli Rata-rata (IDR)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Catatan") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val q = qtyText.replace(",", ".").toDoubleOrNull() ?: 0.0
                val avg = avgText.replace(",", ".").toDoubleOrNull() ?: 0.0
                onSave(q, avg, note)
            }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun CoinBadgeCircle(symbol: String, accent: Color, sizeDp: Int = 40) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.16f))
            .border(1.5.dp, accent.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol.take(4),
            color = accent,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (symbol.length > 3) 9.sp else 11.sp),
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
private fun ChangePercentPill(pct: Double, suffix: String = "") {
    val isUp = pct >= 0.0
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (isUp) Emerald100 else Rose100)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = "${formatSignedPct(pct)}$suffix",
            color = if (isUp) Emerald700 else Rose700,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = FontWeight.Bold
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
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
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
                strokeWidth = 3f,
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
            style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun InteractiveAreaPriceChart(
    points: List<Double>,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        for (i in 0..3) {
            val y = size.height * (i / 3f)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 2f,
                pathEffect = dash
            )
        }

        val minVal = points.minOrNull() ?: 0.0
        val maxVal = points.maxOrNull() ?: 0.0
        val span = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0
        val linePath = Path()
        val fillPath = Path()
        var lastX = 0f
        var lastY = size.height / 2f

        points.forEachIndexed { idx, v ->
            val x = (idx.toFloat() / (points.size - 1).toFloat()) * size.width
            val norm = ((v - minVal) / span).toFloat().coerceIn(0f, 1f)
            val y = size.height - norm * (size.height - 16f) - 8f
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            lastX = x
            lastY = y
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(Berry500.copy(alpha = 0.28f), Orchid500.copy(alpha = 0.03f))
            )
        )
        drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(colors = listOf(Berry500, Orchid500)),
            style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(color = Color.White, radius = 11f, center = Offset(lastX, lastY))
        drawCircle(color = Berry600, radius = 7f, center = Offset(lastX, lastY))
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
    return String.format(Locale("in", "ID"), "%s%.2f%%", prefix, pct)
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
    return when {
        absVal >= 1_000_000_000 -> String.format(Locale("in", "ID"), "Rp %.2fM", value / 1_000_000_000.0)
        absVal >= 1_000_000 -> String.format(Locale("in", "ID"), "Rp %.1fjt", value / 1_000_000.0)
        absVal >= 1_000 -> String.format(Locale("in", "ID"), "Rp %.0frb", value / 1_000.0)
        else -> formatRupiah(value)
    }
}
