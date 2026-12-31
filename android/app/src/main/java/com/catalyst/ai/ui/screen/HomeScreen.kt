package com.catalyst.ai.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.data.AccountBalance
import com.catalyst.ai.data.TransactionEntity
import com.catalyst.ai.network.InvestmentMarketMode
import com.catalyst.ai.network.PopularCryptoCatalog
import com.catalyst.ai.network.PopularNonCryptoCatalog
import com.catalyst.ai.ui.AccountGroup
import com.catalyst.ai.ui.AccountLogoBadge
import com.catalyst.ai.ui.CatalystSnackbarHost
import com.catalyst.ai.ui.CryptoUiState
import com.catalyst.ai.ui.HomeViewModel
import com.catalyst.ai.ui.Summary
import com.catalyst.ai.ui.TransactionSort
import com.catalyst.ai.ui.sampleAccountLogoBackground
import com.catalyst.ai.ui.styleForAccount
import com.catalyst.ai.ui.CategoryIcon
import com.catalyst.ai.ui.styleForCategory
import com.catalyst.ai.ui.components.FloatingDeltaPill
import com.catalyst.ai.ui.components.rememberAnimatedCurrencyValue
import com.catalyst.ai.ui.theme.Berry600
import com.catalyst.ai.ui.theme.Emerald100
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Lavender600
import com.catalyst.ai.ui.theme.Rose100
import com.catalyst.ai.ui.theme.Rose500
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.ui.theme.LocalBrandGradient
import com.catalyst.ai.ui.theme.brandHeaderBackground
import com.catalyst.ai.util.AssetGrowthTrend
import com.catalyst.ai.util.InitialBalanceHelper
import com.catalyst.ai.util.formatMomDelta
import com.catalyst.ai.util.formatMonthlyAssetGrowth
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.formatRupiahDigitsOnly
import com.catalyst.ai.util.formatTanggalReadable
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: HomeViewModel,
    onEditTransaction: (String) -> Unit,
    onSeeAllHistory: (String?) -> Unit,
    onEditAccounts: () -> Unit,
    onTransferFromAccount: (String) -> Unit = {},
    onAddForAccount: (String) -> Unit = {},
    cryptoUi: CryptoUiState? = null,
    onOpenCrypto: (String) -> Unit = {},
    onToggleTickerMode: () -> Unit = {},
    onRefreshCrypto: () -> Unit = {},
    onOpenBankVault: (String) -> Unit = {}
) {
    val txs by vm.transactions.collectAsState()
    val summary by vm.summary.collectAsState()
    val message by vm.message.collectAsState()
    val syncing by vm.syncing.collectAsState()
    val filter by vm.filter.collectAsState()
    val hideBalance by vm.hideBalance.collectAsState()
    val isBackendConfigured by vm.isBackendConfigured.collectAsState()
    val totalCount by vm.totalFilteredCount.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showWalletSheet by remember { mutableStateOf(false) }
    var showAddAccountSheet by remember { mutableStateOf(false) }
    var initialSheetAccount by remember { mutableStateOf<String?>(null) }
    var adjustTargetAccount by remember { mutableStateOf<AccountBalance?>(null) }
    var detailTx by remember { mutableStateOf<TransactionEntity?>(null) }
    val addedAccounts by vm.addedAccounts.collectAsState()
    val txAccounts by vm.txAccounts.collectAsState()
    val streak by vm.streak.collectAsState()
    var showStreakSheet by remember { mutableStateOf(false) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val appContainer = (ctx.applicationContext as com.catalyst.ai.CatalystApp).container
    val availableUpdate by appContainer.availableUpdate.collectAsState()
    val updateDownloadState by appContainer.updateDownloadState.collectAsState()

    LaunchedEffect(updateDownloadState) {
        val ready = updateDownloadState as? com.catalyst.ai.network.UpdateDownloadState.ReadyToInstall
        if (ready != null && appContainer.consumeAutoInstallPrompt(ready.filePath)) {
            when (appContainer.installDownloadedUpdate(ctx, ready.filePath)) {
                com.catalyst.ai.network.InstallLaunchResult.NEEDS_INSTALL_PERMISSION ->
                    snackbar.showSnackbar("Aktifkan 'Izinkan dari sumber ini', lalu ketuk Pasang Sekarang.")
                com.catalyst.ai.network.InstallLaunchResult.FAILED ->
                    snackbar.showSnackbar("Gagal membuka installer. Ketuk Pasang Sekarang untuk mencoba lagi.")
                else -> Unit
            }
        }
    }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    // Auto-refresh saat HomeScreen muncul / kembali ke foreground
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                vm.refreshSilently()
                onRefreshCrypto()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        snackbarHost = { CatalystSnackbarHost(snackbar, aboveFloatingBar = true) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            // Bagian tetap (tidak ikut scroll): saldo + pemasukan/pengeluaran + ticker koin
            HeroBalance(
                summary = summary,
                syncing = syncing,
                hideBalance = hideBalance,
                isBackendConfigured = isBackendConfigured,
                streak = streak,
                onOpenStreak = { showStreakSheet = true },
                onSync = vm::retrySync,
                onToggleHide = vm::toggleHideBalance,
                cryptoUi = cryptoUi,
                onOpenCrypto = onOpenCrypto,
                onToggleTickerMode = onToggleTickerMode
            )

            // Bagian yang bisa di-scroll
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                availableUpdate?.let { upd ->
                    item(key = "app-update-banner") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 14.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "✨ Update Catalyst v${upd.versionName} Tersedia",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (upd.releaseNotes.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        upd.releaseNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                when (val dl = updateDownloadState) {
                                    is com.catalyst.ai.network.UpdateDownloadState.Downloading -> {
                                        val p = dl.progress
                                        if (p != null) {
                                            LinearProgressIndicator(
                                                progress = { p },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(7.dp)
                                                    .clip(RoundedCornerShape(99.dp))
                                            )
                                        } else {
                                            LinearProgressIndicator(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(7.dp)
                                                    .clip(RoundedCornerShape(99.dp))
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Mengunduh v${dl.versionName} · ${dl.progressLabel()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.weight(1f)
                                            )
                                            androidx.compose.material3.TextButton(
                                                onClick = { appContainer.cancelUpdateDownload() },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("Batal", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                    is com.catalyst.ai.network.UpdateDownloadState.ReadyToInstall -> {
                                        Text(
                                            "✅ Unduhan selesai. Ketuk Pasang Sekarang untuk memperbarui.",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    val res = appContainer.installDownloadedUpdate(ctx, dl.filePath)
                                                    if (res == com.catalyst.ai.network.InstallLaunchResult.FILE_MISSING) {
                                                        appContainer.startUpdateDownload(upd)
                                                    }
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                            ) {
                                                Text("Pasang Sekarang", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            }
                                            androidx.compose.material3.TextButton(
                                                onClick = { appContainer.dismissUpdateBanner(upd.versionCode) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text("Nanti", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                    is com.catalyst.ai.network.UpdateDownloadState.Failed -> {
                                        Text(
                                            dl.error,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { appContainer.startUpdateDownload(upd) },
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                            ) {
                                                Text("Coba Lagi", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            }
                                            androidx.compose.material3.TextButton(
                                                onClick = { appContainer.dismissUpdateBanner(upd.versionCode) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text("Nanti", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                    com.catalyst.ai.network.UpdateDownloadState.Idle -> {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { appContainer.startUpdateDownload(upd) },
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                            ) {
                                                Text("Unduh Update", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            }
                                            androidx.compose.material3.TextButton(
                                                onClick = { appContainer.dismissUpdateBanner(upd.versionCode) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text("Nanti", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    AccountStrip(
                        accounts = summary.accounts,
                        vaultMetaByBank = summary.vaultMetaByBank,
                        hideBalance = hideBalance,
                        onSeeAll = {
                            initialSheetAccount = null
                            showWalletSheet = true
                        },
                        onAddAccount = { showAddAccountSheet = true },
                        onAccountClick = { akun ->
                            val badge = summary.vaultMetaByBank[akun.lowercase()]
                            if (badge != null && badge.hasVault) {
                                onOpenBankVault(akun)
                            } else {
                                initialSheetAccount = akun
                                showWalletSheet = true
                            }
                        }
                    )
                }
                item {
                    HistoryHeader(
                        onShowAll = { onSeeAllHistory(filter.akun) }
                    )
                }
                item {
                    FilterBar(
                        filter = filter,
                        accounts = summary.accounts.map { it.akun },
                        onQuery = vm::setQuery,
                        onAkun = vm::setAkunFilter,
                        onTipe = vm::setTipeFilter,
                        onSort = vm::setSort,
                        onClear = vm::clearFilters
                    )
                }
                if (txs.isEmpty()) {
                    item {
                        EmptyHistory(
                            monthly = true,
                            modifier = Modifier.fillMaxWidth().padding(top = 48.dp)
                        )
                    }
                } else {
                    items(txs, key = { it.id }) { tx ->
                        Box(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                            TransactionCard(
                                tx = tx,
                                showSyncStatus = isBackendConfigured,
                                onClick = { detailTx = tx }
                            )
                        }
                    }
                    if (totalCount > txs.size) {
                        item {
                            Box(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                                androidx.compose.material3.OutlinedButton(
                                    onClick = { onSeeAllHistory(filter.akun) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Lihat Semua ($totalCount transaksi)")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    detailTx?.let { tx ->
        TransactionDetailSheet(
            tx = tx,
            hideBalance = hideBalance,
            showSyncStatus = isBackendConfigured,
            onDismiss = { detailTx = null },
            onEdit = {
                detailTx = null
                onEditTransaction(tx.id)
            }
        )
    }

    if (showWalletSheet) {
        WalletOverviewSheet(
            accounts = summary.accounts,
            vaultMetaByBank = summary.vaultMetaByBank,
            totalBalance = summary.accounts.sumOf { it.saldo },
            hideBalance = hideBalance,
            initialExpandedAccount = initialSheetAccount,
            onToggleHide = vm::toggleHideBalance,
            onDismiss = { showWalletSheet = false },
            onTransferFrom = { akun ->
                showWalletSheet = false
                onTransferFromAccount(akun)
            },
            onAddFor = { akun ->
                showWalletSheet = false
                onAddForAccount(akun)
            },
            onFilterHistory = { akun ->
                showWalletSheet = false
                onSeeAllHistory(akun)
            },
            onOpenBankVault = { akun ->
                showWalletSheet = false
                onOpenBankVault(akun)
            },
            onAdjustBalance = { ab ->
                showWalletSheet = false
                adjustTargetAccount = ab
            },
            onEditOrder = {
                showWalletSheet = false
                onEditAccounts()
            },
            onAddAccount = {
                showWalletSheet = false
                showAddAccountSheet = true
            }
        )
    }

    adjustTargetAccount?.let { target ->
        AdjustWalletBalanceDialog(
            accountName = target.akun,
            currentBalance = target.saldo,
            onDismiss = { adjustTargetAccount = null },
            onConfirm = { newBalance, note ->
                vm.adjustAccountBalance(
                    accountName = target.akun,
                    currentBalance = target.saldo,
                    targetBalance = newBalance,
                    note = note
                )
                adjustTargetAccount = null
            }
        )
    }

    if (showAddAccountSheet) {
        AddAccountCatalogSheet(
            addedAccounts = addedAccounts.toSet(),
            txAccounts = txAccounts,
            onAdd = { name, grp -> vm.addAccount(name, grp) },
            onRemove = { name -> vm.removeAccount(name) },
            onDismiss = { showAddAccountSheet = false }
        )
    }

    if (showStreakSheet) {
        StreakDetailSheet(
            stats = streak,
            onCheckInNoSpend = vm::toggleNoSpendToday,
            onDismiss = { showStreakSheet = false }
        )
    }
}

@Composable
private fun HeroBalance(
    summary: Summary,
    syncing: Boolean,
    hideBalance: Boolean,
    isBackendConfigured: Boolean,
    streak: com.catalyst.ai.util.StreakStats = com.catalyst.ai.util.StreakStats(),
    onOpenStreak: () -> Unit = {},
    onSync: () -> Unit,
    onToggleHide: () -> Unit,
    cryptoUi: CryptoUiState? = null,
    onOpenCrypto: (String) -> Unit = {},
    onToggleTickerMode: () -> Unit = {}
) {
    val statusBars = WindowInsets.statusBars.asPaddingValues()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .brandHeaderBackground(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
    ) {
        // Lingkaran dekoratif halus di belakang header untuk kedalaman visual
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(190.dp)
                .padding(top = 0.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusBars.calculateTopPadding() + 4.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.20f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Wallet, null, tint = Color.White, modifier = Modifier.size(17.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            greetingText(),
                            color = Color.White.copy(alpha = 0.92f),
                            style = MaterialTheme.typography.labelSmall
                        )
                        if (!isBackendConfigured) {
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    "Lokal",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                    Text(
                        com.catalyst.ai.util.todayReadable(),
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                HeroStreakPill(
                    stats = streak,
                    onClick = onOpenStreak
                )
                Spacer(Modifier.width(2.dp))
                IconButton(
                    onClick = onToggleHide,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        if (hideBalance) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (hideBalance) "Tampilkan saldo" else "Sembunyikan saldo",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (isBackendConfigured) {
                    IconButton(
                        onClick = onSync,
                        enabled = !syncing,
                        modifier = Modifier.size(34.dp)
                    ) {
                        if (syncing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(17.dp)
                            )
                        } else {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Sync",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Total Aset",
                color = Color.White.copy(alpha = 0.88f),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(2.dp))
            if (hideBalance) {
                Text(
                    "Rp ••••••",
                    color = Color.White,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 32.sp,
                        lineHeight = 36.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                val totalAnim = rememberAnimatedCurrencyValue(
                    target = summary.balance,
                    hidden = false,
                    initialDurationMs = 720,
                    updateDurationMs = 520
                )
                val totalGlow = when (totalAnim.flashDirection) {
                    1 -> Shadow(color = Color(0xCC86EFAC), offset = Offset.Zero, blurRadius = 22f)
                    -1 -> Shadow(color = Color(0xCCFDA4AF), offset = Offset.Zero, blurRadius = 22f)
                    else -> null
                }
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            "Rp ",
                            color = Color.White.copy(alpha = 0.90f),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 18.sp,
                                lineHeight = 22.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                        Text(
                            formatRupiahDigitsOnly(totalAnim.displayValue),
                            color = Color.White,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 32.sp,
                                lineHeight = 36.sp,
                                shadow = totalGlow
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FloatingDeltaPill(
                        delta = totalAnim.activeDelta,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            MonthlyAssetGrowthRow(
                growth = summary.monthlyGrowth,
                balance = summary.balance,
                hidden = hideBalance
            )
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryPill(
                    modifier = Modifier.weight(1f),
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    label = "Pemasukan",
                    value = summary.income,
                    previousValue = summary.prevIncome,
                    isIncomeCard = true,
                    isDark = isDark,
                    hidden = hideBalance
                )
                SummaryPill(
                    modifier = Modifier.weight(1f),
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    label = "Pengeluaran",
                    value = summary.expense,
                    previousValue = summary.prevExpense,
                    isIncomeCard = false,
                    isDark = isDark,
                    hidden = hideBalance
                )
            }
            if (cryptoUi != null) {
                Spacer(Modifier.height(8.dp))
                HeroCryptoTicker(
                    cryptoUi = cryptoUi,
                    onClick = { onOpenCrypto(cryptoUi.homeTickerMode.id) },
                    onToggleMode = onToggleTickerMode
                )
            }
        }
    }
}

/** Sapaan sesuai jam lokal supaya header terasa lebih hangat. */
private fun greetingText(): String =
    when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
        in 4..10 -> "Selamat pagi ✨"
        in 11..14 -> "Selamat siang 🌤️"
        in 15..17 -> "Selamat sore 🌇"
        else -> "Selamat malam 🌙"
    }

@Composable
private fun MonthlyAssetGrowthRow(
    growth: Double,
    balance: Double,
    hidden: Boolean = false
) {
    val display = remember(growth, balance, hidden) {
        formatMonthlyAssetGrowth(growth = growth, hidden = hidden, currentBalance = balance)
    }
    val valueColor = when (display.trend) {
        AssetGrowthTrend.POSITIVE -> Color(0xFF86EFAC)
        AssetGrowthTrend.NEGATIVE -> Color(0xFFFDA4AF)
        AssetGrowthTrend.NEUTRAL -> Color.White.copy(alpha = 0.90f)
    }
    val textShadow = Shadow(
        color = Color(0x66160A24),
        offset = Offset(0f, 1.5f),
        blurRadius = 4f
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = display.text,
            color = valueColor,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.5.sp,
                shadow = textShadow
            ),
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "· Pertumbuhan bulan ini",
            color = Color.White.copy(alpha = 0.82f),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SummaryPill(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: Double,
    previousValue: Double = 0.0,
    isIncomeCard: Boolean = true,
    isDark: Boolean = false,
    hidden: Boolean = false
) {
    val mom = remember(value, previousValue, hidden) {
        formatMomDelta(current = value, previous = previousValue, hidden = hidden)
    }
    val cardBg = if (isDark) Color(0x38120720) else Color(0x2B190B2E)
    val cardBorder = Color.White.copy(alpha = if (isDark) 0.14f else 0.18f)
    val accentTint = if (isIncomeCard) Color(0xFF6EE7B7) else Color(0xFFFDA4AF)
    val momColor = when (mom.trend) {
        AssetGrowthTrend.POSITIVE -> Color(0xFF86EFAC)
        AssetGrowthTrend.NEGATIVE -> Color(0xFFFDA4AF)
        AssetGrowthTrend.NEUTRAL -> Color.White.copy(alpha = 0.72f)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(0.8.dp, cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    label,
                    color = Color.White.copy(alpha = 0.84f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    icon,
                    contentDescription = null,
                    tint = accentTint,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(Modifier.height(3.dp))
            val pillAnim = rememberAnimatedCurrencyValue(
                target = value,
                hidden = hidden,
                initialDurationMs = 700,
                updateDurationMs = 520
            )
            val pillGlow = when (pillAnim.flashDirection) {
                1 -> Shadow(color = Color(0xBB86EFAC), offset = Offset.Zero, blurRadius = 16f)
                -1 -> Shadow(color = Color(0xBBFDA4AF), offset = Offset.Zero, blurRadius = 16f)
                else -> null
            }
            Text(
                if (hidden) "••••" else formatRupiah(pillAnim.displayValue),
                color = Color.White,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.5.sp,
                    lineHeight = 18.sp,
                    shadow = pillGlow
                ),
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                mom.text,
                color = momColor,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AccountStrip(
    accounts: List<AccountBalance>,
    vaultMetaByBank: Map<String, com.catalyst.ai.ui.BankVaultBadge> = emptyMap(),
    hideBalance: Boolean,
    onSeeAll: () -> Unit,
    onAddAccount: () -> Unit,
    onAccountClick: (String) -> Unit
) {
    val totalPositive = remember(accounts) {
        accounts.filter { it.saldo > 0.0 }.sumOf { it.saldo }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Dompet & Akun",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(LocalBrandGradient.current))
                    .clickable(onClick = onAddAccount)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Tambah akun",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    "Tambah",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
            Spacer(Modifier.width(10.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSeeAll)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Semua (${accounts.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Semua akun",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (accounts.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                onClick = onAddAccount
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AccountLogoBadge(accountName = "DANA", size = 34.dp, cornerRadius = 10.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Belum ada dompet atau bank ditambahkan",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Tap untuk tambah DANA, GoPay, OVO, Krom Bank, Jago, SeaBank, BCA, dll.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            // Hitung lebar kartu responsif agar selalu tampil 3 kartu penuh + sebagian kartu ke-4 mengintip
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cardSpacing = 8.dp
                val horizontalPad = 16.dp
                val peekFourthCard = 18.dp
                val cardWidth = ((maxWidth - horizontalPad - (cardSpacing * 3) - peekFourthCard) / 3f)
                    .coerceIn(104.dp, 132.dp)

                LazyRow(
                    contentPadding = PaddingValues(horizontal = horizontalPad),
                    horizontalArrangement = Arrangement.spacedBy(cardSpacing)
                ) {
                    items(accounts, key = { it.akun }) { ab ->
                        AccountCard(
                            ab = ab,
                            vaultBadge = vaultMetaByBank[ab.akun.lowercase()],
                            totalPositive = totalPositive,
                            hideBalance = hideBalance,
                            cardWidth = cardWidth,
                            onClick = { onAccountClick(ab.akun) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountCard(
    ab: AccountBalance,
    vaultBadge: com.catalyst.ai.ui.BankVaultBadge? = null,
    totalPositive: Double,
    hideBalance: Boolean,
    cardWidth: Dp = 112.dp,
    onClick: () -> Unit
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val style = styleForAccount(ab.akun)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val ratio = if (ab.saldo > 0.0 && totalPositive > 0.0) {
        (ab.saldo / totalPositive).toFloat().coerceIn(0.05f, 1f)
    } else {
        0f
    }

    // Ambil warna latar asli dari PNG logo bank agar warna kartu menyatu 100% mulus dengan logo
    val sampledBg = remember(ab.akun) { sampleAccountLogoBackground(ctx, ab.akun) }
    val isWhiteBrandLogo = sampledBg != null && sampledBg.first.luminance() > 0.92f
    val isBrandColorCard = sampledBg != null && !isWhiteBrandLogo

    // Pertahankan warna sudut kiri-atas (sampledBg.first) solid di area logo (0f..0.40f) lalu gradasi halus
    val cardBgBrush: Brush? = when {
        isBrandColorCard -> Brush.linearGradient(
            0.0f to sampledBg!!.first,
            0.40f to sampledBg.first,
            1.0f to sampledBg.second
        )
        isWhiteBrandLogo -> null
        else -> if (isDark) {
            Brush.linearGradient(listOf(style.tint.copy(alpha = 0.24f), style.tint.copy(alpha = 0.12f)))
        } else {
            Brush.linearGradient(listOf(style.background, style.background.copy(alpha = 0.65f)))
        }
    }

    val isLightBgCard = when {
        isBrandColorCard -> sampledBg!!.first.luminance() > 0.42f
        isWhiteBrandLogo -> true
        else -> !isDark
    }

    val containerColor = when {
        isBrandColorCard -> sampledBg!!.first
        isWhiteBrandLogo -> Color.White
        isDark -> MaterialTheme.colorScheme.surface
        else -> style.background
    }
    val borderColor = when {
        isBrandColorCard -> if (isLightBgCard) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.16f)
        isWhiteBrandLogo -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
        else -> style.tint.copy(alpha = if (isDark) 0.34f else 0.22f)
    }
    val nameColor = when {
        isBrandColorCard && !isLightBgCard -> Color.White.copy(alpha = 0.92f)
        isBrandColorCard -> Color(0xFF1F1629).copy(alpha = 0.84f)
        isWhiteBrandLogo -> Color(0xFF3D2A3F)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val amountColor = when {
        isBrandColorCard && !isLightBgCard -> if (ab.saldo < 0) Color(0xFFFECACA) else Color.White
        isBrandColorCard -> if (ab.saldo < 0) Color(0xFF9F1239) else Color(0xFF1F1629)
        isWhiteBrandLogo -> if (ab.saldo < 0) Rose700 else Color(0xFF1F1629)
        else -> if (ab.saldo < 0) Rose700 else MaterialTheme.colorScheme.onSurface
    }
    val vaultBg = when {
        isBrandColorCard && !isLightBgCard -> Color.White.copy(alpha = 0.22f)
        isBrandColorCard -> Color.Black.copy(alpha = 0.10f)
        else -> style.tint.copy(alpha = 0.14f)
    }
    val vaultFg = when {
        isBrandColorCard && !isLightBgCard -> Color.White
        isBrandColorCard -> Color(0xFF1F1629)
        else -> style.tint
    }
    val barColor = when {
        isBrandColorCard && !isLightBgCard -> Color.White.copy(alpha = 0.90f)
        isBrandColorCard -> Color(0xFF1F1629).copy(alpha = 0.72f)
        else -> style.tint.copy(alpha = 0.88f)
    }
    val barTrack = when {
        isBrandColorCard && !isLightBgCard -> Color.White.copy(alpha = 0.26f)
        isBrandColorCard -> Color.Black.copy(alpha = 0.14f)
        isWhiteBrandLogo -> Color(0xFFE5E7EB)
        else -> style.tint.copy(alpha = if (isDark) 0.22f else 0.16f)
    }

    val walletAnim = rememberAnimatedCurrencyValue(
        target = ab.saldo,
        hidden = hideBalance,
        initialDurationMs = 660,
        updateDurationMs = 500
    )
    val effectiveBorderColor = when (walletAnim.flashDirection) {
        1 -> Emerald500
        -1 -> Rose500
        else -> borderColor
    }

    Card(
        modifier = Modifier
            .width(cardWidth)
            .height(92.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (walletAnim.flashDirection != 0) 1.6.dp else 1.dp, effectiveBorderColor),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isBrandColorCard && !isDark) 2.dp else 0.dp
        ),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (cardBgBrush != null) Modifier.background(cardBgBrush) else Modifier)
                .padding(horizontal = 9.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AccountLogoBadge(
                    accountName = ab.akun,
                    size = 24.dp,
                    cornerRadius = 7.dp,
                    seamless = true
                )
                Spacer(Modifier.width(6.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    Text(
                        text = ab.akun,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            letterSpacing = (-0.2).sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = nameColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (vaultBadge != null && vaultBadge.hasVault) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(vaultBg)
                                .padding(horizontal = 4.dp, vertical = 0.5.dp)
                        ) {
                            Text(
                                text = "🏦 ${vaultBadge.shortLabel()}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.sp,
                                    lineHeight = 10.sp,
                                    letterSpacing = (-0.2).sp
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = vaultFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (hideBalance) "Rp ••••••" else formatRupiah(walletAnim.displayValue),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        letterSpacing = (-0.3).sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = amountColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = barColor,
                    trackColor = barTrack
                )
            }
        }
    }
}

private data class HeroTickerCoin(
    val coinId: String,
    val symbol: String,
    val priceIdr: Double,
    val change24hPct: Double
)

@Composable
private fun HeroCryptoTicker(
    cryptoUi: CryptoUiState,
    onClick: () -> Unit,
    onToggleMode: () -> Unit = {}
) {
    val isNonCrypto = cryptoUi.homeTickerMode == InvestmentMarketMode.NON_CRYPTO
    val items = remember(
        cryptoUi.homeTickerMode,
        cryptoUi.cryptoAllCoins,
        cryptoUi.cryptoPopularPreview,
        cryptoUi.nonCryptoAllAssets,
        cryptoUi.nonCryptoPopularPreview,
        cryptoUi.quotesByCoinId
    ) {
        val seenIds = HashSet<String>()
        val result = ArrayList<HeroTickerCoin>()
        val ownedList = if (isNonCrypto) cryptoUi.nonCryptoAllAssets else cryptoUi.cryptoAllCoins
        val starterList = if (isNonCrypto) cryptoUi.nonCryptoPopularPreview else cryptoUi.cryptoPopularPreview

        ownedList.forEach { c ->
            val q = cryptoUi.quotesByCoinId[c.coinId.lowercase()]
            val price = if (c.lastPriceIdr > 0.0) c.lastPriceIdr else (q?.priceIdr ?: c.avgBuyPriceIdr)
            val pct = if (c.lastPriceIdr > 0.0) c.change24hPct else (q?.change24hPct ?: 0.0)
            val key = c.coinId.lowercase()
            if (price > 0.0 && seenIds.add(key)) {
                result.add(HeroTickerCoin(c.coinId, c.symbol.uppercase(), price, pct))
            }
        }
        starterList.forEach { q ->
            val key = q.coinId.lowercase()
            if (q.priceIdr > 0.0 && seenIds.add(key)) {
                result.add(HeroTickerCoin(q.coinId, q.symbol.uppercase(), q.priceIdr, q.change24hPct))
            }
        }
        if (result.size < 4) {
            cryptoUi.quotesByCoinId.values
                .filter { PopularNonCryptoCatalog.isNonCryptoId(it.coinId) == isNonCrypto }
                .forEach { q ->
                    val key = q.coinId.lowercase()
                    if (q.priceIdr > 0.0 && seenIds.add(key)) {
                        result.add(HeroTickerCoin(q.coinId, q.symbol.uppercase(), q.priceIdr, q.change24hPct))
                    }
                }
        }
        result
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Pemilih cepat Crypto / Non-Crypto tanpa container tambahan agar ukuran header tetap sama persis
        Text(
            text = if (isNonCrypto) "📈 ▾" else "₿ ▾",
            color = Color.White.copy(alpha = 0.92f),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onToggleMode)
                .padding(end = 6.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
        ) {
            if (items.isEmpty()) {
                Text(
                    text = if (isNonCrypto) "Memuat harga emas & saham..." else "Memuat harga koin...",
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            animationMode = MarqueeAnimationMode.Immediately,
                            repeatDelayMillis = 0,
                            initialDelayMillis = 0,
                            spacing = MarqueeSpacing(0.dp),
                            velocity = 42.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { coin ->
                        val isUp = coin.change24hPct >= 0.0
                        val arrow = if (isUp) "▲" else "▼"
                        val changeColor = if (isUp) Color(0xFFBBF7D0) else Color(0xFFFECACA)
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(heroCoinDotColor(coin.coinId, coin.symbol))
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = coin.symbol,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (coin.coinId.equals("idx:ihsg", true)) {
                                NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(coin.priceIdr.toLong())
                            } else {
                                formatDetailedTickerRupiah(coin.priceIdr)
                            },
                            color = Color.White.copy(alpha = 0.96f),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "$arrow${formatSignedPct(coin.change24hPct)}",
                            color = changeColor,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "  •  ",
                            color = Color.White.copy(alpha = 0.5f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = if (isNonCrypto) "Lihat Investasi Non-Crypto" else "Lihat Crypto",
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier
                .size(16.dp)
                .clickable(onClick = onClick)
        )
    }
}

private fun heroCoinDotColor(coinId: String, symbol: String): Color =
    if (PopularNonCryptoCatalog.isNonCryptoId(coinId)) {
        Color(PopularNonCryptoCatalog.accentHexOf(coinId, symbol))
    } else when (coinId.lowercase()) {
        "bitcoin" -> Color(0xFFFBBF24)
        "ethereum" -> Color(0xFFA5B4FC)
        "solana" -> Color(0xFF2DD4BF)
        "tether" -> Color(0xFF34D399)
        "binancecoin" -> Color(0xFFFDE047)
        "cardano", "ripple" -> Color(0xFF93C5FD)
        else -> PopularCryptoCatalog.findMeta(coinId, symbol)?.accentHex?.let { Color(it) }
            ?: Color(0xFFFBBF24)
    }

internal fun formatDetailedTickerRupiah(priceIdr: Double): String {
    if (priceIdr <= 0.0) return "Rp 0"
    if (priceIdr >= 100.0) return formatRupiah(priceIdr)
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).apply {
        if (priceIdr >= 1.0) {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        } else {
            minimumFractionDigits = 2
            maximumFractionDigits = 4
        }
    }
    return "Rp ${nf.format(priceIdr)}"
}

private enum class WalletFilterTab(val label: String, val group: AccountGroup?) {
    ALL("Semua", null),
    EWALLET("E-Wallet", AccountGroup.EWALLET),
    DIGITAL_BANK("Bank Digital", AccountGroup.DIGITAL_BANK),
    BANK("Bank", AccountGroup.BANK),
    OTHER("Lainnya", AccountGroup.OTHER)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WalletOverviewSheet(
    accounts: List<AccountBalance>,
    vaultMetaByBank: Map<String, com.catalyst.ai.ui.BankVaultBadge> = emptyMap(),
    totalBalance: Double,
    hideBalance: Boolean,
    initialExpandedAccount: String?,
    onToggleHide: () -> Unit,
    onDismiss: () -> Unit,
    onTransferFrom: (String) -> Unit,
    onAddFor: (String) -> Unit,
    onFilterHistory: (String) -> Unit,
    onOpenBankVault: (String) -> Unit = {},
    onAdjustBalance: (AccountBalance) -> Unit = {},
    onEditOrder: () -> Unit,
    onAddAccount: () -> Unit
) {
    var filterTab by remember { mutableStateOf(WalletFilterTab.ALL) }
    var hideZero by remember { mutableStateOf(false) }
    var expandedAccount by remember(initialExpandedAccount) { mutableStateOf(initialExpandedAccount) }

    val totalPositive = remember(accounts) {
        accounts.filter { it.saldo > 0.0 }.sumOf { it.saldo }
    }

    val filteredAccounts = remember(accounts, filterTab, hideZero) {
        accounts.filter { ab ->
            val style = styleForAccount(ab.akun)
            val matchGroup = filterTab.group == null || style.group == filterTab.group
            val matchBalance = !hideZero || abs(ab.saldo) > 0.01
            matchGroup && matchBalance
        }
    }

    val groupedSections = remember(filteredAccounts, filterTab) {
        val groupOrder = listOf(
            AccountGroup.EWALLET,
            AccountGroup.DIGITAL_BANK,
            AccountGroup.BANK,
            AccountGroup.OTHER
        )
        groupOrder
            .filter { g -> filterTab.group == null || filterTab.group == g }
            .mapNotNull { group ->
                val list = filteredAccounts.filter { styleForAccount(it.akun).group == group }
                if (list.isEmpty()) null else group to list
            }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Akun Penyimpanan Dana",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Dikelompokkan otomatis · Tap akun untuk aksi cepat",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onToggleHide, modifier = Modifier.size(34.dp)) {
                    Icon(
                        if (hideBalance) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (hideBalance) "Tampilkan saldo" else "Sembunyikan saldo",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        if (hideBalance) "Rp ••••••" else formatRupiah(totalBalance),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Segmented Filter Pills
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(WalletFilterTab.entries) { tab ->
                    val selected = tab == filterTab
                    Surface(
                        onClick = { filterTab = tab },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        )
                    ) {
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Menampilkan ${filteredAccounts.size} akun",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Sembunyikan Rp 0",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(
                        checked = hideZero,
                        onCheckedChange = { hideZero = it }
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            if (groupedSections.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Semua akun pada filter ini bersaldo Rp 0.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (hideZero) {
                        OutlinedButton(onClick = { hideZero = false }, shape = RoundedCornerShape(12.dp)) {
                            Text("Tampilkan Akun Rp 0")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    groupedSections.forEach { (group, list) ->
                        item(key = "hdr_${group.name}") {
                            val groupTotal = list.sumOf { it.saldo }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    group.sectionTitle.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    if (hideBalance) "Rp ••••••" else formatRupiah(groupTotal),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        items(list, key = { it.akun }) { ab ->
                            WalletSheetAccountRow(
                                ab = ab,
                                vaultBadge = vaultMetaByBank[ab.akun.lowercase()],
                                totalPositive = totalPositive,
                                hideBalance = hideBalance,
                                expanded = expandedAccount.equals(ab.akun, ignoreCase = true),
                                onClick = {
                                    expandedAccount = if (expandedAccount.equals(ab.akun, ignoreCase = true)) null else ab.akun
                                },
                                onTransferFrom = { onTransferFrom(ab.akun) },
                                onAddFor = { onAddFor(ab.akun) },
                                onFilterHistory = { onFilterHistory(ab.akun) },
                                onOpenBankVault = { onOpenBankVault(ab.akun) },
                                onAdjustBalance = { onAdjustBalance(ab) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAddAccount,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tambah", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onEditOrder,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Text("Urutan", maxLines = 1)
                }
                Button(
                    onClick = { onTransferFrom("") },
                    modifier = Modifier.weight(1.25f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pindah", maxLines = 1, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun WalletSheetAccountRow(
    ab: AccountBalance,
    vaultBadge: com.catalyst.ai.ui.BankVaultBadge? = null,
    totalPositive: Double,
    hideBalance: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    onTransferFrom: () -> Unit,
    onAddFor: () -> Unit,
    onFilterHistory: () -> Unit,
    onOpenBankVault: () -> Unit = {},
    onAdjustBalance: () -> Unit = {}
) {
    val style = styleForAccount(ab.akun)
    val ratio = if (ab.saldo > 0.0 && totalPositive > 0.0) {
        (ab.saldo / totalPositive).toFloat().coerceIn(0.02f, 1f)
    } else {
        0f
    }
    val pct = (ratio * 100f).roundToInt()

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) style.tint.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        onClick = onClick
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AccountLogoBadge(
                    accountName = ab.akun,
                    size = 38.dp,
                    cornerRadius = 11.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            ab.akun,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (ab.saldo > 0.0 && totalPositive > 0.0) {
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    "$pct%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = style.tint.copy(alpha = 0.85f),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (hideBalance) "Rp ••••••" else formatRupiah(ab.saldo),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (ab.saldo < 0) Rose700 else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (vaultBadge != null && vaultBadge.hasVault) {
                            "🏦 ${vaultBadge.shortLabel()}"
                        } else {
                            style.categoryLabel
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (vaultBadge != null && vaultBadge.hasVault) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (vaultBadge != null && vaultBadge.hasVault) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onTransferFrom,
                            modifier = Modifier.weight(1.2f),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = style.tint,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Default.SwapHoriz, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pindah", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onAddFor,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Catat", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onFilterHistory,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Riwayat", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onAdjustBalance,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            "⚖️ Sesuaikan Saldo ${ab.akun}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (style.group == AccountGroup.DIGITAL_BANK ||
                        style.group == AccountGroup.BANK ||
                        vaultBadge?.hasVault == true
                    ) {
                        OutlinedButton(
                            onClick = onOpenBankVault,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                if (vaultBadge?.hasVault == true) {
                                    "🏦 Kelola Kantong & Deposito (${vaultBadge.shortLabel()}) ›"
                                } else {
                                    "🏦 Atur Kantong & Deposito ${ab.akun} ›"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdjustWalletBalanceDialog(
    accountName: String,
    currentBalance: Double,
    onDismiss: () -> Unit,
    onConfirm: (targetBalance: Double, note: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialDigits = remember(currentBalance) {
        val rounded = kotlin.math.abs(Math.round(currentBalance))
        if (rounded == 0L) "" else InitialBalanceHelper.formatThousandsInput(rounded.toString())
    }
    var amountInput by remember(accountName) { mutableStateOf(initialDigits) }
    var isNegativeTarget by remember(accountName) { mutableStateOf(currentBalance < 0.0) }
    var noteInput by remember(accountName) { mutableStateOf("") }
    var amountFocused by remember { mutableStateOf(false) }

    val rawTarget = InitialBalanceHelper.parseAmountInput(amountInput)
    val targetBalance = if (isNegativeTarget) -rawTarget else rawTarget
    val diff = targetBalance - currentBalance
    val hasDiff = abs(diff) >= 0.5
    val isUp = diff > 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header dompet + saldo tercatat
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AccountLogoBadge(accountName = accountName, size = 42.dp, cornerRadius = 12.dp, seamless = true)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Sesuaikan Saldo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        accountName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "Tercatat",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        formatRupiah(currentBalance),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (currentBalance < 0.0) Rose700 else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Kolom nominal fluid & lega (non-rigid)
            val boxBorderColor by animateColorAsState(
                targetValue = when {
                    isNegativeTarget -> Rose500.copy(alpha = if (amountFocused) 0.85f else 0.45f)
                    amountFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                },
                label = "adjustAmountBorder"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f))
                    .border(
                        width = if (amountFocused) 1.5.dp else 1.dp,
                        color = boxBorderColor,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Saldo aktual sekarang",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isNegativeTarget) "-Rp" else "Rp",
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isNegativeTarget) Rose700 else MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) {
                        if (amountInput.isEmpty()) {
                            Text(
                                "0",
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            )
                        }
                        BasicTextField(
                            value = amountInput,
                            onValueChange = { raw ->
                                val cleaned = raw.trim()
                                if (cleaned.startsWith("-")) isNegativeTarget = true
                                amountInput = InitialBalanceHelper.formatThousandsInput(cleaned)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { amountFocused = it.isFocused },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = if (isNegativeTarget) Rose700 else MaterialTheme.colorScheme.onSurface,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.2.sp
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next
                            )
                        )
                    }
                    if (amountInput.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.75f))
                                .clickable { amountInput = ""; isNegativeTarget = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Hapus nominal",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Segmented Positif / Negatif + quick Set Rp 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf(false to "Positif (+)", true to "Minus (−)").forEach { (neg, label) ->
                        val active = isNegativeTarget == neg
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.surface
                                    else Color.Transparent
                                )
                                .clickable { isNegativeTarget = neg }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    active && neg -> Rose700
                                    active -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                if (rawTarget > 0.0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .clickable {
                                amountInput = ""
                                isNegativeTarget = false
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            "Set Rp 0",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Banner selisih dinamis
            AnimatedVisibility(visible = hasDiff) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isUp) Emerald100.copy(alpha = 0.8f) else Rose100.copy(alpha = 0.8f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            if (isUp) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                            contentDescription = null,
                            tint = if (isUp) Emerald700 else Rose700,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            if (isUp) "Saldo bertambah" else "Saldo berkurang",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isUp) Emerald700 else Rose700,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        (if (isUp) "+" else "-") + formatRupiah(abs(diff)),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isUp) Emerald700 else Rose700,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Catatan opsional soft-filled (tanpa outline kaku)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(horizontal = 16.dp, vertical = 13.dp)
            ) {
                if (noteInput.isEmpty()) {
                    Text(
                        "Catatan (opsional) · mis. hitung fisik / biaya admin",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                    )
                }
                BasicTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                )
            }

            Button(
                onClick = { onConfirm(targetBalance, noteInput) },
                enabled = hasDiff,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Simpan Penyesuaian", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            Text(
                "Dicatat sebagai \"Penyesuaian Saldo\" · tidak memengaruhi grafik Pemasukan/Pengeluaran bulanan.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun TransactionCard(
    tx: TransactionEntity,
    showSyncStatus: Boolean,
    onClick: () -> Unit
) {
    val isIncome = tx.tipe.equals("Pemasukan", true)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val style = styleForCategory(tx.kategori)
    val acc = styleForAccount(tx.akun)
    val primaryTextStyle = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp, lineHeight = 18.sp)
    val secondaryTextStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp)
    val shortJam = tx.jam.trim().take(5)
    val accChipBg = if (isDark) acc.tint.copy(alpha = 0.24f) else acc.background
    val accChipFg = if (isDark) Color.White.copy(alpha = 0.92f) else acc.tint
    val iconBg = if (isDark) style.tint.copy(alpha = 0.22f) else style.background
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.50f else 0.40f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.5.dp),
        onClick = onClick
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                CategoryIcon(style, tint = style.tint, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    tx.merchant.ifBlank { tx.kategori.ifBlank { tx.deskripsi.ifBlank { "(tanpa nama)" } } },
                    style = primaryTextStyle,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        formatTanggalReadable(tx.tanggal) + (if (shortJam.isNotBlank()) " · $shortJam" else ""),
                        style = secondaryTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        " · ",
                        style = secondaryTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accChipBg)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            tx.akun,
                            style = secondaryTextStyle.copy(fontSize = 11.sp),
                            color = accChipFg,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val tags = com.catalyst.ai.util.extractTags(tx.deskripsi)
                if (tags.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    androidx.compose.foundation.layout.FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tags.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    "#$tag",
                                    style = secondaryTextStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (showSyncStatus && !tx.synced) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Belum tersinkron",
                        style = secondaryTextStyle,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                (if (isIncome) "+ " else "- ") + formatRupiah(tx.jumlah),
                color = if (isIncome) Emerald700 else Rose700,
                fontWeight = FontWeight.Bold,
                style = primaryTextStyle,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun HistoryHeader(
    onShowAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Transaksi Bulan Ini",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onShowAll)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Lihat Semua",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Lihat semua transaksi",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun EmptyHistory(monthly: Boolean, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Wallet, null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                if (monthly) "Tidak ada transaksi di bulan ini" else "Belum ada transaksi",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (monthly) "Coba pilih bulan lain di atas"
                else "Tambah manual atau scan untuk mulai",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}


@Composable
private fun FilterBar(
    filter: com.catalyst.ai.ui.HomeFilter,
    accounts: List<String>,
    onQuery: (String) -> Unit,
    onAkun: (String?) -> Unit,
    onTipe: (String?) -> Unit,
    onSort: (TransactionSort) -> Unit,
    onClear: () -> Unit
) {
    TransactionSearchAndFilterRow(
        query = filter.query,
        placeholder = "Cari merchant, kategori, atau catatan...",
        tipe = filter.tipe,
        akun = filter.akun,
        sort = filter.sort,
        accounts = accounts,
        onQueryChange = onQuery,
        onSelectTipe = onTipe,
        onSelectAkun = onAkun,
        onSelectSort = onSort,
        onClearAll = onClear,
        showQuickChips = true,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 10.dp)
    )
}

@Composable
internal fun TransactionSearchAndFilterRow(
    query: String,
    placeholder: String,
    tipe: String?,
    akun: String?,
    sort: TransactionSort,
    accounts: List<String>,
    onQueryChange: (String) -> Unit,
    onSelectTipe: (String?) -> Unit,
    onSelectAkun: (String?) -> Unit,
    onSelectSort: (TransactionSort) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
    showQuickChips: Boolean = false
) {
    var menuOpen by remember { mutableStateOf(false) }
    val uniqueAccounts = remember(accounts) { accounts.distinct() }
    val hasActiveMenuFilter = tipe != null || akun != null || sort != TransactionSort.NEWEST
    val dotColor = when {
        tipe.equals("Pemasukan", true) -> Emerald500
        tipe.equals("Pengeluaran", true) -> Rose500
        hasActiveMenuFilter -> MaterialTheme.colorScheme.primary
        else -> null
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SoftSearchPill(
                query = query,
                onQueryChange = onQueryChange,
                placeholder = placeholder,
                showClear = query.isNotEmpty(),
                onClear = { onQueryChange("") },
                modifier = Modifier.weight(1f)
            )

            Box(contentAlignment = Alignment.Center) {
                Surface(
                    onClick = { menuOpen = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (hasActiveMenuFilter) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    shadowElevation = 1.dp,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Urutkan & Filter",
                            tint = if (hasActiveMenuFilter) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        dotColor?.let { dot ->
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 8.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(dot)
                            )
                        }
                    }
                }

                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    Text(
                        "Urutkan",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                    TransactionSort.entries.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    option.label,
                                    fontWeight = if (sort == option) FontWeight.ExtraBold else FontWeight.Normal
                                )
                            },
                            leadingIcon = {
                                if (sort == option) {
                                    Icon(
                                        Icons.Default.Check,
                                        null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Spacer(Modifier.size(18.dp))
                                }
                            },
                            onClick = {
                                onSelectSort(option)
                                menuOpen = false
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        "Tipe Transaksi",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                    listOf(
                        Triple(null, "Semua", null),
                        Triple("Pemasukan", "Pemasukan", Emerald500),
                        Triple("Pengeluaran", "Pengeluaran", Rose500)
                    ).forEach { (valTipe, label, cDot) ->
                        val active = (tipe == null && valTipe == null) ||
                            (valTipe != null && tipe.equals(valTipe, true))
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (cDot != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(cDot)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(
                                        label,
                                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Normal
                                    )
                                }
                            },
                            leadingIcon = {
                                if (active) {
                                    Icon(
                                        Icons.Default.Check,
                                        null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Spacer(Modifier.size(18.dp))
                                }
                            },
                            onClick = {
                                onSelectTipe(valTipe)
                                menuOpen = false
                            }
                        )
                    }

                    if (uniqueAccounts.isNotEmpty()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            "Dompet & Akun",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Semua Akun",
                                    fontWeight = if (akun == null) FontWeight.ExtraBold else FontWeight.Normal
                                )
                            },
                            leadingIcon = {
                                if (akun == null) {
                                    Icon(
                                        Icons.Default.Check,
                                        null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Spacer(Modifier.size(18.dp))
                                }
                            },
                            onClick = {
                                onSelectAkun(null)
                                menuOpen = false
                            }
                        )
                        uniqueAccounts.forEach { acc ->
                            val selected = akun?.equals(acc, true) == true
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        acc,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    if (selected) {
                                        Icon(
                                            Icons.Default.Check,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Spacer(Modifier.size(18.dp))
                                    }
                                },
                                onClick = {
                                    onSelectAkun(if (selected) null else acc)
                                    menuOpen = false
                                }
                            )
                        }
                    }

                    if (hasActiveMenuFilter || query.isNotBlank()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Reset Filter",
                                    color = Rose700,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Close,
                                    null,
                                    tint = Rose700,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                onClearAll()
                                menuOpen = false
                            }
                        )
                    }
                }
            }
        }

        if (showQuickChips) {
            Spacer(Modifier.height(10.dp))
            val isAllActive = tipe == null && akun == null
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "qchip-all") {
                    HomeQuickFilterChip(
                        label = "Semua",
                        selected = isAllActive,
                        onClick = {
                            onSelectTipe(null)
                            onSelectAkun(null)
                        }
                    )
                }
                item(key = "qchip-out") {
                    HomeQuickFilterChip(
                        label = "Pengeluaran",
                        selected = tipe.equals("Pengeluaran", true),
                        onClick = {
                            onSelectTipe(if (tipe.equals("Pengeluaran", true)) null else "Pengeluaran")
                        }
                    )
                }
                item(key = "qchip-in") {
                    HomeQuickFilterChip(
                        label = "Pemasukan",
                        selected = tipe.equals("Pemasukan", true),
                        onClick = {
                            onSelectTipe(if (tipe.equals("Pemasukan", true)) null else "Pemasukan")
                        }
                    )
                }
                items(uniqueAccounts.take(6), key = { "qchip-acc-$it" }) { accName ->
                    val selected = akun?.equals(accName, true) == true
                    HomeQuickFilterChip(
                        label = accName,
                        selected = selected,
                        onClick = { onSelectAkun(if (selected) null else accName) }
                    )
                }
            }
        }

        if (hasActiveMenuFilter && (!showQuickChips || sort != TransactionSort.NEWEST)) {
            val summaryText = buildList {
                tipe?.let { add(it) }
                akun?.let { add(it) }
                if (sort != TransactionSort.NEWEST) add(sort.label)
            }.joinToString(" · ")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    summaryText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Reset",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            onSelectTipe(null)
                            onSelectAkun(null)
                            onSelectSort(TransactionSort.NEWEST)
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeQuickFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}

@Composable
internal fun SoftSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    showClear: Boolean,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false
) {
    var focused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val borderColor by animateColorAsState(
        targetValue = if (focused) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
        label = "searchBorderColor"
    )
    val iconBgColor by animateColorAsState(
        targetValue = if (focused) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f)
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        },
        label = "searchIconBgColor"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (focused) 1.3.dp else 1.dp, borderColor),
        shadowElevation = if (focused) 3.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 8.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused },
                    decorationBox = { innerTextField ->
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                )
            }
            if (loading) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(18.dp)
                )
            }
            AnimatedVisibility(
                visible = showClear && !loading,
                enter = fadeIn() + scaleIn(initialScale = 0.8f),
                exit = fadeOut() + scaleOut(targetScale = 0.8f)
            ) {
                Box(
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(onClick = onClear),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Bersihkan filter",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
