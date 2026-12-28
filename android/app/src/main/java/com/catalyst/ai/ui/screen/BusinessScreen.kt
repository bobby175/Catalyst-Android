package com.catalyst.ai.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.data.BusinessCashAccounts
import com.catalyst.ai.data.BusinessCategories
import com.catalyst.ai.data.BusinessTransactionEntity
import com.catalyst.ai.data.BusinessTxType
import com.catalyst.ai.ui.BusinessTab
import com.catalyst.ai.ui.BusinessUiState
import com.catalyst.ai.ui.BusinessViewModel
import com.catalyst.ai.ui.components.ExportReportSheet
import com.catalyst.ai.ui.CatalystSnackbarHost
import com.catalyst.ai.ui.SettingsViewModel
import com.catalyst.ai.ui.theme.Amber500
import com.catalyst.ai.ui.theme.Emerald100
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Lavender100
import com.catalyst.ai.ui.theme.Lavender600
import com.catalyst.ai.ui.theme.Lavender700
import com.catalyst.ai.ui.theme.Rose100
import com.catalyst.ai.ui.theme.Rose500
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.ui.theme.brandHeaderBackground
import com.catalyst.ai.util.BusinessCashBalance
import com.catalyst.ai.util.BusinessCategoryBreakdown
import com.catalyst.ai.util.BusinessPnlSummary
import com.catalyst.ai.util.InitialBalanceHelper
import com.catalyst.ai.util.formatMomDelta
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.formatTanggalReadable
import com.catalyst.ai.util.nowHHmm
import com.catalyst.ai.util.todayIso
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessScreen(
    vm: BusinessViewModel,
    settingsVm: SettingsViewModel,
    openAddTrigger: Int = 0,
    onOpenCode: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val ui by vm.uiState.collectAsState()
    val settingsState by settingsVm.state.collectAsState()
    val ctx = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showLinkConfigSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showFormSheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<BusinessTransactionEntity?>(null) }
    var detailTx by remember { mutableStateOf<BusinessTransactionEntity?>(null) }
    var deleteConfirmTx by remember { mutableStateOf<BusinessTransactionEntity?>(null) }

    LaunchedEffect(openAddTrigger) {
        if (openAddTrigger > 0) {
            editingTx = null
            showFormSheet = true
        }
    }

    LaunchedEffect(ui.message) {
        val msg = ui.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearMessage()
    }

    val connBadge = when {
        ui.settings.hasCustomBusinessBackend -> "Custom · Sheet Bisnis"
        ui.settings.isConfigured -> "Utama · Gabung Sheet"
        else -> "Mode Lokal"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { CatalystSnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding()),
            contentPadding = PaddingValues(bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "biz-hero") {
                BusinessHero(
                    ui = ui,
                    connBadge = connBadge,
                    onClickConnStatus = { showLinkConfigSheet = true },
                    onToggleHide = vm::toggleHideBalance,
                    onRefresh = { vm.refreshFromCloud(silent = false) },
                    onPrevMonth = vm::prevMonth,
                    onNextMonth = vm::nextMonth,
                    onSelectTab = vm::setTab,
                    onOpenSettings = onOpenSettings,
                    onBack = onBack
                )
            }

            if (ui.activeTab == BusinessTab.TRANSACTIONS) {
                item(key = "biz-cash-strip") {
                    BusinessCashStrip(
                        totalCash = ui.summary.totalSaldoKasUsaha,
                        accounts = ui.summary.cashBalances,
                        hide = ui.settings.hideBalance,
                        onAddClick = {
                            editingTx = null
                            showFormSheet = true
                        }
                    )
                }

                item(key = "biz-filters") {
                    BusinessFilterBar(
                        query = ui.searchQuery,
                        selectedType = ui.typeFilter,
                        onQueryChange = vm::setSearch,
                        onSelectType = vm::setTypeFilter
                    )
                }

                if (ui.filteredTransactions.isEmpty()) {
                    item(key = "biz-empty") {
                        BusinessEmptyState(
                            hasFilter = ui.typeFilter != null || ui.searchQuery.isNotBlank(),
                            monthLabel = ui.summary.monthLabel,
                            onAddClick = {
                                editingTx = null
                                showFormSheet = true
                            }
                        )
                    }
                } else {
                    val grouped = ui.filteredTransactions.groupBy { it.tanggal }
                    grouped.forEach { (date, rows) ->
                        item(key = "hdr-$date") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    formatTanggalReadable(date),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "${rows.size} transaksi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        items(rows, key = { it.id }) { tx ->
                            BusinessTxRowCard(
                                tx = tx,
                                hide = ui.settings.hideBalance,
                                onClick = { detailTx = tx },
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        }
                    }
                }
            } else {
                item(key = "biz-pnl-card") {
                    BusinessPnlCard(
                        summary = ui.summary,
                        hide = ui.settings.hideBalance
                    )
                }

                item(key = "biz-cashflow-card") {
                    BusinessCashflowCard(
                        summary = ui.summary,
                        hide = ui.settings.hideBalance
                    )
                }

                if (ui.summary.revenueByCategory.isNotEmpty()) {
                    item(key = "biz-rev-breakdown") {
                        BusinessBreakdownCard(
                            title = "Sumber Omzet per Kategori",
                            items = ui.summary.revenueByCategory,
                            barColor = Emerald500,
                            hide = ui.settings.hideBalance
                        )
                    }
                }

                if (ui.summary.expenseByCategory.isNotEmpty()) {
                    item(key = "biz-exp-breakdown") {
                        BusinessBreakdownCard(
                            title = "Komposisi Biaya per Kategori",
                            items = ui.summary.expenseByCategory,
                            barColor = Rose500,
                            hide = ui.settings.hideBalance
                        )
                    }
                }

                item(key = "biz-export-card") {
                    BusinessExportCard(
                        monthLabel = ui.summary.monthLabel,
                        onOpenExport = { showExportSheet = true },
                        onExportXlsx = {
                            runCatching { ctx.startActivity(vm.exportXlsx()) }
                        },
                        onExportPdf = { showExportSheet = true }
                    )
                }
            }
        }
    }

    if (showLinkConfigSheet) {
        BusinessLinkConfigSheet(
            state = settingsState,
            vm = settingsVm,
            onOpenCode = {
                showLinkConfigSheet = false
                onOpenCode()
            },
            onDismiss = {
                showLinkConfigSheet = false
                vm.refreshFromCloud(silent = true)
            }
        )
    }

    if (showExportSheet) {
        ExportReportSheet(
            title = "Ekspor Laporan Bisnis ${ui.summary.monthLabel}",
            subtitle = "${ui.monthTransactions.size} transaksi usaha · Laba Rugi PDF, Excel (.xlsx), atau CSV",
            initialOptions = vm.loadExportOptions(),
            onExportPdf = { opts -> runCatching { ctx.startActivity(vm.exportPdf(opts)) } },
            onExportXlsx = { runCatching { ctx.startActivity(vm.exportXlsx()) } },
            onExportCsv = { runCatching { ctx.startActivity(vm.exportCsv()) } },
            onDismiss = { showExportSheet = false }
        )
    }

    if (showFormSheet) {
        BusinessTxFormSheet(
            initial = editingTx,
            cashAccounts = ui.availableCashAccounts,
            onDismiss = {
                showFormSheet = false
                editingTx = null
            },
            onSave = { jenis, jumlah, kategori, deskripsi, pihak, akunKas, tanggal, jam ->
                vm.saveTransaction(
                    existingId = editingTx?.id,
                    jenis = jenis,
                    jumlah = jumlah,
                    kategori = kategori,
                    deskripsi = deskripsi,
                    pihak = pihak,
                    akunKas = akunKas,
                    tanggal = tanggal,
                    jam = jam
                )
                showFormSheet = false
                editingTx = null
            }
        )
    }

    detailTx?.let { tx ->
        BusinessTxDetailSheet(
            tx = tx,
            hide = ui.settings.hideBalance,
            onDismiss = { detailTx = null },
            onEdit = {
                editingTx = tx
                detailTx = null
                showFormSheet = true
            },
            onDelete = {
                deleteConfirmTx = tx
                detailTx = null
            }
        )
    }

    deleteConfirmTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { deleteConfirmTx = null },
            title = { Text("Hapus transaksi bisnis?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${tx.txType.label} · ${tx.kategori} sebesar ${formatRupiah(tx.jumlah)} akan dihapus."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteTransaction(tx.id)
                        deleteConfirmTx = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Rose500)
                ) { Text("Hapus", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmTx = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun BusinessHero(
    ui: BusinessUiState,
    connBadge: String,
    onClickConnStatus: () -> Unit,
    onToggleHide: () -> Unit,
    onRefresh: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectTab: (BusinessTab) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val statusBars = WindowInsets.statusBars.asPaddingValues()
    val hide = ui.settings.hideBalance
    val sum = ui.summary
    val marginStr = if (hide) "••%" else "%.1f%%".format(sum.marginPct)
    val revMom = formatMomDelta(sum.omzet, sum.prevOmzet)
    val expMom = formatMomDelta(sum.totalBiaya, sum.prevTotalBiaya)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .brandHeaderBackground(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .padding(top = statusBars.calculateTopPadding() + 6.dp)
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            // Baris judul + status koneksi klikable tepat di bawah tulisan Mode Bisnis
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Icon(
                    Icons.Default.Storefront,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Mode Bisnis",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onClickConnStatus)
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Cloud,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            connBadge,
                            color = Color.White.copy(alpha = 0.92f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            Icons.Default.ExpandMore,
                            contentDescription = "Ubah koneksi sheet bisnis",
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                IconButton(onClick = onToggleHide, modifier = Modifier.size(34.dp)) {
                    Icon(
                        if (hide) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Sembunyikan nominal",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onRefresh, modifier = Modifier.size(34.dp)) {
                    if (ui.syncing) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Sinkronkan",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Pengaturan Bisnis",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Switcher bulan & label Laba Bersih
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Laba Bersih · ${sum.monthLabel}",
                    color = Color.White.copy(alpha = 0.86f),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPrevMonth, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Bulan sebelumnya",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onNextMonth, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Bulan berikutnya",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Text(
                if (hide) "Rp ••••••" else formatRupiah(sum.labaBersih),
                color = Color.White,
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp),
                fontWeight = FontWeight.ExtraBold
            )

            if (sum.omzet > 0.0 || sum.totalBiaya > 0.0) {
                Spacer(Modifier.height(3.dp))
                val marginColor = when {
                    hide -> Color.White.copy(alpha = 0.88f)
                    sum.labaBersih > 0.0 -> Color(0xFF86EFAC)
                    sum.labaBersih < 0.0 -> Color(0xFFFDA4AF)
                    else -> Color.White.copy(alpha = 0.88f)
                }
                Text(
                    "Margin laba $marginStr · ${sum.txCount} transaksi bulan ini",
                    color = marginColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(12.dp))

            // Omzet & Biaya Usaha (dark smoked-glass seragam dengan Beranda)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BusinessHeroStat(
                    label = "Omzet",
                    value = if (hide) "••••" else formatRupiah(sum.omzet),
                    sub = if (hide) "••••" else revMom.text,
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    accent = Color(0xFF6EE7B7),
                    modifier = Modifier.weight(1f)
                )
                BusinessHeroStat(
                    label = "Biaya Usaha",
                    value = if (hide) "••••" else formatRupiah(sum.totalBiaya),
                    sub = if (hide) "••••" else expMom.text,
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    accent = Color(0xFFFDA4AF),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))

            // 2 Tab utama: Kas & Transaksi | Laporan Laba Rugi
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x2B190B2E))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    Triple(BusinessTab.TRANSACTIONS, "Kas & Transaksi", Icons.AutoMirrored.Filled.ReceiptLong),
                    Triple(BusinessTab.REPORT, "Laporan", Icons.AutoMirrored.Filled.ShowChart)
                ).forEach { (tab, title, icon) ->
                    val active = ui.activeTab == tab
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (active) Color.White else Color.Transparent)
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 8.dp, horizontal = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BusinessHeroStat(
    label: String,
    value: String,
    sub: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x2B190B2E))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    label,
                    color = Color.White.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                value,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                sub,
                color = Color.White.copy(alpha = 0.68f),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BusinessCashStrip(
    totalCash: Double,
    accounts: List<BusinessCashBalance>,
    hide: Boolean,
    onAddClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Saldo Kas Usaha",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                    .clickable(onClick = onAddClick)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    "Catat",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "cash-total") {
                Card(
                    modifier = Modifier.width(164.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "Total Kas Usaha",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            if (hide) "Rp ••••" else formatRupiah(totalCash),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (!hide && totalCash < 0) Rose700 else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            items(accounts, key = { it.akunKas }) { acc ->
                Card(
                    modifier = Modifier.width(154.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            acc.akunKas,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            if (hide) "Rp ••••" else formatRupiah(acc.balance),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (!hide && acc.balance < 0) Rose700 else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BusinessFilterBar(
    query: String,
    selectedType: BusinessTxType?,
    onQueryChange: (String) -> Unit,
    onSelectType: (BusinessTxType?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Soft search pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        "Cari penjualan, biaya, pelanggan, atau kas...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Hapus pencarian",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onQueryChange("") }
                )
            }
        }

        // Quick type filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "all") {
                FilterChipPill(
                    label = "Semua",
                    active = selectedType == null,
                    onClick = { onSelectType(null) }
                )
            }
            items(BusinessTxType.values(), key = { it.code }) { t ->
                FilterChipPill(
                    label = t.shortLabel,
                    active = selectedType == t,
                    onClick = { onSelectType(t) }
                )
            }
        }
    }
}

@Composable
private fun FilterChipPill(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (active) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface
            )
            .border(
                1.dp,
                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BusinessTxRowCard(
    tx: BusinessTransactionEntity,
    hide: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val type = tx.txType
    val (badgeBg, amountColor, sign) = when (type) {
        BusinessTxType.PENJUALAN -> Triple(Emerald100, Emerald700, "+")
        BusinessTxType.BIAYA -> Triple(Rose100, Rose700, "-")
        BusinessTxType.MODAL -> Triple(Lavender100, Lavender700, "+")
        BusinessTxType.PRIVE -> Triple(Color(0xFFFEF3C7), Color(0xFFB45309), "-")
    }
    val icon = when (type) {
        BusinessTxType.PENJUALAN -> Icons.AutoMirrored.Filled.TrendingUp
        BusinessTxType.BIAYA -> Icons.AutoMirrored.Filled.TrendingDown
        BusinessTxType.MODAL -> Icons.Default.AccountBalanceWallet
        BusinessTxType.PRIVE -> Icons.Default.Storefront
    }
    val title = tx.deskripsi.ifBlank { tx.kategori.ifBlank { type.label } }
    val meta = listOf(
        tx.kategori.takeIf { it.isNotBlank() && !it.equals(title, true) },
        tx.pihak.takeIf { it.isNotBlank() },
        tx.akunKas.takeIf { it.isNotBlank() },
        tx.jam.takeIf { it.isNotBlank() }?.take(5)
    ).filterNotNull().joinToString(" · ")

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = amountColor, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (meta.isNotBlank()) {
                    Text(
                        meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (hide) "••••" else "$sign ${formatRupiah(tx.jumlah)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = amountColor
                )
                Text(
                    type.shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BusinessEmptyState(
    hasFilter: Boolean,
    monthLabel: String,
    onAddClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Default.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                modifier = Modifier.size(34.dp)
            )
            Text(
                if (hasFilter) "Tidak ada transaksi yang cocok" else "Belum ada transaksi bisnis di $monthLabel",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                if (hasFilter) {
                    "Ubah kata kunci pencarian atau pilih filter jenis lainnya."
                } else {
                    "Catat penjualan, biaya/HPP, modal, atau tarik prive. Laporan laba rugi akan terhitung otomatis."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!hasFilter) {
                Spacer(Modifier.height(4.dp))
                Button(onClick = onAddClick, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Catat Transaksi Pertama", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun BusinessPnlCard(
    summary: BusinessPnlSummary,
    hide: Boolean
) {
    val profitDelta = summary.labaBersih - summary.prevLabaBersih
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Laporan Laba Rugi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        summary.monthLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val marginBg = if (summary.labaBersih >= 0) Emerald100 else Rose100
                val marginFg = if (summary.labaBersih >= 0) Emerald700 else Rose700
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(marginBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        if (hide) "Margin ••%" else "Margin ${"%.1f".format(summary.marginPct)}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = marginFg
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            PnlLine("Omzet Penjualan (${summary.salesCount}x)", summary.omzet, hide, Emerald700, bold = true)
            PnlLine("(-) Bahan Baku / HPP", -summary.hpp, hide, Rose700)
            PnlLine("= Laba Kotor", summary.labaKotor, hide, MaterialTheme.colorScheme.onSurface, bold = true)
            PnlLine("(-) Biaya Operasional", -summary.biayaOperasional, hide, Rose700)

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

            PnlLine(
                label = "Laba Bersih Bulan Ini",
                amount = summary.labaBersih,
                hide = hide,
                color = if (summary.labaBersih >= 0) Emerald700 else Rose700,
                bold = true,
                large = true
            )

            if (summary.prevOmzet > 0.0 || summary.prevTotalBiaya > 0.0) {
                val up = profitDelta >= 0.0
                Text(
                    if (hide) "Perbandingan bulan lalu: ••••"
                    else "vs Bulan Lalu (${formatRupiah(summary.prevLabaBersih)}): ${if (up) "+" else "-"}${formatRupiah(abs(profitDelta))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (up) Emerald700 else Rose700,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun PnlLine(
    label: String,
    amount: Double,
    hide: Boolean,
    color: Color,
    bold: Boolean = false,
    large: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = if (large) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            if (hide) "Rp ••••" else formatRupiah(amount),
            style = if (large) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold || large) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun BusinessCashflowCard(
    summary: BusinessPnlSummary,
    hide: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                "Arus Kas & Ekuitas",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold
            )
            PnlLine("Laba Bersih Operasional", summary.labaBersih, hide, MaterialTheme.colorScheme.onSurface)
            PnlLine("(+) Modal Masuk", summary.modalMasuk, hide, Lavender600)
            PnlLine("(-) Tarik Prive / Bagi Hasil", -summary.tarikPrive, hide, Amber500)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            PnlLine("Arus Kas Bersih Bulan Ini", summary.arusKasBersihBulanIni, hide, MaterialTheme.colorScheme.onSurface, bold = true)
            PnlLine("Total Saldo Kas Usaha Saat Ini", summary.totalSaldoKasUsaha, hide, MaterialTheme.colorScheme.primary, bold = true)
        }
    }
}

@Composable
private fun BusinessBreakdownCard(
    title: String,
    items: List<BusinessCategoryBreakdown>,
    barColor: Color,
    hide: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            items.forEach { row ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${row.name} (${row.count}x)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (hide) "••••" else "${formatRupiah(row.amount)} · ${(row.share * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    LinearProgressIndicator(
                        progress = { row.share },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = barColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BusinessExportCard(
    monthLabel: String,
    onOpenExport: () -> Unit,
    onExportXlsx: () -> Unit,
    onExportPdf: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Ekspor Laporan Laba Rugi",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "Unduh atau bagikan rekap laba rugi & transaksi usaha $monthLabel dalam format PDF Resmi, Excel (.xlsx), atau CSV.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onExportXlsx,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Excel (.xlsx)", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onExportPdf,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ekspor PDF", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BusinessLinkConfigSheet(
    state: SettingsViewModel.State,
    vm: SettingsViewModel,
    onOpenCode: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Koneksi Workspace Bisnis",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Text(
                "Pilih apakah data Mode Bisnis digabung dengan Google Sheet Utama atau memakai Spreadsheet khusus Bisnis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            BusinessLinkSettingsCard(
                state = state,
                vm = vm,
                clipboard = clipboard,
                onOpenCode = onOpenCode,
                showOpenWorkspaceRow = false
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BusinessTxFormSheet(
    initial: BusinessTransactionEntity?,
    cashAccounts: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        jenis: BusinessTxType,
        jumlah: Double,
        kategori: String,
        deskripsi: String,
        pihak: String,
        akunKas: String,
        tanggal: String,
        jam: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var jenis by remember(initial) { mutableStateOf(initial?.txType ?: BusinessTxType.PENJUALAN) }
    var amountInput by remember(initial) {
        mutableStateOf(
            if (initial != null && initial.jumlah > 0.0) {
                InitialBalanceHelper.formatThousandsInput(Math.round(initial.jumlah).toString())
            } else ""
        )
    }
    var kategori by remember(initial) {
        mutableStateOf(initial?.kategori?.ifBlank { BusinessCategories.defaultFor(jenis) } ?: BusinessCategories.defaultFor(jenis))
    }
    var deskripsi by remember(initial) { mutableStateOf(initial?.deskripsi.orEmpty()) }
    var pihak by remember(initial) { mutableStateOf(initial?.pihak.orEmpty()) }
    var akunKas by remember(initial) { mutableStateOf(initial?.akunKas?.ifBlank { BusinessCashAccounts.defaults.first() } ?: BusinessCashAccounts.defaults.first()) }
    var tanggal by remember(initial) { mutableStateOf(initial?.tanggal?.ifBlank { todayIso() } ?: todayIso()) }
    var jam by remember(initial) { mutableStateOf(initial?.jam?.ifBlank { nowHHmm().take(5) } ?: nowHHmm().take(5)) }
    var amountFocused by remember { mutableStateOf(false) }

    val amountVal = InitialBalanceHelper.parseAmountInput(amountInput)
    val categories = BusinessCategories.forType(jenis)
    val accentColor = when (jenis) {
        BusinessTxType.PENJUALAN -> Emerald700
        BusinessTxType.BIAYA -> Rose700
        BusinessTxType.MODAL -> Lavender700
        BusinessTxType.PRIVE -> Color(0xFFB45309)
    }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                if (initial == null) "Catat Transaksi Bisnis" else "Edit Transaksi Bisnis",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )

            // 4 jenis transaksi bisnis (2x2 grid)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val rows = listOf(
                    listOf(BusinessTxType.PENJUALAN, BusinessTxType.BIAYA),
                    listOf(BusinessTxType.MODAL, BusinessTxType.PRIVE)
                )
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { t ->
                            val selected = jenis == t
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        if (jenis != t) {
                                            jenis = t
                                            kategori = BusinessCategories.defaultFor(t)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    t.shortLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    t.subtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Nominal fluid (non-rigid)
            val borderColor by animateColorAsState(
                targetValue = if (amountFocused) accentColor.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                label = "bizAmtBorder"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f))
                    .border(if (amountFocused) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(20.dp))
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Text(
                    "Nominal (${jenis.label})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Rp",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) {
                        if (amountInput.isEmpty()) {
                            Text(
                                "0",
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            )
                        }
                        BasicTextField(
                            value = amountInput,
                            onValueChange = { amountInput = InitialBalanceHelper.formatThousandsInput(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { amountFocused = it.isFocused },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            cursorBrush = SolidColor(accentColor),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
                        )
                    }
                }
            }

            // Kategori chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Kategori", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val active = kategori.equals(cat, true)
                        FilterChipPill(
                            label = cat,
                            active = active,
                            onClick = { kategori = cat }
                        )
                    }
                }
            }

            // Akun Kas Usaha
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Akun Kas Usaha", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    cashAccounts.forEach { acc ->
                        FilterChipPill(
                            label = acc,
                            active = akunKas.equals(acc, true),
                            onClick = { akunKas = acc }
                        )
                    }
                }
            }

            // Deskripsi & Pihak (soft borderless fields)
            SoftFormInput(
                value = deskripsi,
                onValueChange = { deskripsi = it },
                placeholder = when (jenis) {
                    BusinessTxType.PENJUALAN -> "Catatan · mis. 5 pcs Kopi Susu / Order #12"
                    BusinessTxType.BIAYA -> "Catatan · mis. Beli bahan baku / listrik toko"
                    BusinessTxType.MODAL -> "Catatan · mis. Modal awal toko"
                    BusinessTxType.PRIVE -> "Catatan · mis. Tarik profit bulanan"
                }
            )
            SoftFormInput(
                value = pihak,
                onValueChange = { pihak = it },
                placeholder = when (jenis) {
                    BusinessTxType.PENJUALAN -> "Pelanggan / Pembeli (opsional)"
                    BusinessTxType.BIAYA -> "Supplier / Vendor (opsional)"
                    else -> "Pihak / Pemilik (opsional)"
                }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) {
                    SoftFormInput(
                        value = tanggal,
                        onValueChange = { tanggal = it },
                        placeholder = "YYYY-MM-DD"
                    )
                }
                Box(Modifier.width(108.dp)) {
                    SoftFormInput(
                        value = jam,
                        onValueChange = { jam = it },
                        placeholder = "HH:mm"
                    )
                }
            }

            Button(
                onClick = {
                    onSave(jenis, amountVal, kategori, deskripsi, pihak, akunKas, tanggal, jam)
                },
                enabled = amountVal > 0.0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    if (initial == null) "Simpan ${jenis.shortLabel}" else "Simpan Perubahan",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
private fun SoftFormInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (value.isEmpty()) {
            Text(
                placeholder,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BusinessTxDetailSheet(
    tx: BusinessTransactionEntity,
    hide: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                .padding(horizontal = 22.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                tx.txType.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                if (hide) "Rp ••••••" else formatRupiah(tx.jumlah),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            DetailRowItem("Kategori", tx.kategori)
            DetailRowItem("Akun Kas Usaha", tx.akunKas)
            DetailRowItem("Tanggal", "${formatTanggalReadable(tx.tanggal)} ${tx.jam.take(5)}".trim())
            if (tx.pihak.isNotBlank()) DetailRowItem("Pihak", tx.pihak)
            if (tx.deskripsi.isNotBlank()) DetailRowItem("Catatan", tx.deskripsi)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose700)
                ) {
                    Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hapus", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DetailRowItem(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
    }
}
