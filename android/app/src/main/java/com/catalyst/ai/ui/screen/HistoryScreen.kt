package com.catalyst.ai.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.CatalystApp
import com.catalyst.ai.data.TransactionEntity
import com.catalyst.ai.ui.HistoryViewModel
import com.catalyst.ai.ui.StatsState
import com.catalyst.ai.ui.TransactionSort
import com.catalyst.ai.ui.styleForAccount
import com.catalyst.ai.ui.CategoryIcon
import com.catalyst.ai.ui.styleForCategory
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Lavender600
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.util.addMonths
import com.catalyst.ai.util.currentMonthYM
import com.catalyst.ai.util.extractTags
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.longTanggalReadable
import com.catalyst.ai.util.monthLabel
import com.catalyst.ai.util.monthYMOf
import com.catalyst.ai.util.monthsBetween
import com.catalyst.ai.util.shortTanggalReadable
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val HISTORY_PAGE_COUNT = 2401
private const val HISTORY_CENTER_PAGE = 1200

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    vm: HistoryViewModel,
    initialAkun: String? = null,
    onBack: () -> Unit,
    onEditTransaction: (String) -> Unit
) {
    val allTxs by vm.allTransactions.collectAsState()
    val monthTxs by vm.monthTransactions.collectAsState()
    val month by vm.month.collectAsState()
    val filter by vm.filter.collectAsState()
    val summary by vm.summary.collectAsState()
    val hideBalance by vm.hideBalance.collectAsState()
    val accountOrder by vm.accountOrder.collectAsState()

    val ctx = LocalContext.current
    val app = ctx.applicationContext as CatalystApp
    val scope = rememberCoroutineScope()
    var downloadMenuOpen by remember { mutableStateOf(false) }
    var detailTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val anchorMonth = remember { currentMonthYM() }
    val initialPage = remember(anchorMonth) {
        val diff = monthsBetween("$anchorMonth-01", "${vm.month.value}-01")
        (HISTORY_CENTER_PAGE + diff).coerceIn(0, HISTORY_PAGE_COUNT - 1)
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { HISTORY_PAGE_COUNT }
    )

    // Terapkan filter dompet awal jika dibuka dari kartu dompet → Riwayat
    var appliedInitialAkun by remember(initialAkun) { mutableStateOf(false) }
    LaunchedEffect(initialAkun, allTxs) {
        if (!initialAkun.isNullOrBlank() && !appliedInitialAkun) {
            vm.setAkun(initialAkun)
            if (allTxs.isNotEmpty()) {
                val curYm = addMonths(anchorMonth, pagerState.currentPage - HISTORY_CENTER_PAGE)
                val hasInCurrent = allTxs.any {
                    monthYMOf(it.tanggal) == curYm && HistoryViewModel.matchesAccountFilter(it.akun, initialAkun)
                }
                if (!hasInCurrent) {
                    val latest = allTxs.firstOrNull { HistoryViewModel.matchesAccountFilter(it.akun, initialAkun) }
                    if (latest != null) {
                        val targetYm = monthYMOf(latest.tanggal)
                        val diff = monthsBetween("$anchorMonth-01", "$targetYm-01")
                        val targetPage = (HISTORY_CENTER_PAGE + diff).coerceIn(0, HISTORY_PAGE_COUNT - 1)
                        pagerState.scrollToPage(targetPage)
                    }
                }
                appliedInitialAkun = true
            }
        }
    }

    // Sinkronkan halaman pager aktif ke ViewModel (untuk topbar label & export PDF/CSV).
    LaunchedEffect(pagerState.currentPage) {
        val targetMonth = addMonths(anchorMonth, pagerState.currentPage - HISTORY_CENTER_PAGE)
        vm.setMonth(targetMonth)
    }

    val animateToDelta: (Int) -> Unit = { delta ->
        val next = (pagerState.currentPage + delta).coerceIn(0, HISTORY_PAGE_COUNT - 1)
        if (next != pagerState.currentPage) {
            scope.launch { pagerState.animateScrollToPage(next) }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            if (filter.akun != null) "Riwayat · ${filter.akun}" else "Riwayat Transaksi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                    },
                    actions = {
                        Box {
                            IconButton(
                                onClick = { downloadMenuOpen = true },
                                enabled = monthTxs.isNotEmpty()
                            ) {
                                Icon(Icons.Default.Download, contentDescription = "Download laporan")
                            }
                            DropdownMenu(
                                expanded = downloadMenuOpen,
                                onDismissRequest = { downloadMenuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Laporan PDF") },
                                    leadingIcon = { Icon(Icons.Filled.PictureAsPdf, contentDescription = null) },
                                    onClick = {
                                        downloadMenuOpen = false
                                        val intent = app.container.statsExporter.exportPdf(
                                            StatsState(
                                                ym = month,
                                                monthLabel = monthLabel(month),
                                                totalIncome = summary.income,
                                                totalExpense = summary.expense,
                                                totalTransactions = monthTxs.size,
                                                transactions = monthTxs
                                            )
                                        )
                                        ctx.startActivity(intent)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Laporan CSV") },
                                    leadingIcon = { Icon(Icons.Filled.Description, contentDescription = null) },
                                    onClick = {
                                        downloadMenuOpen = false
                                        val intent = app.container.statsExporter.exportCsv(
                                            StatsState(
                                                ym = month,
                                                monthLabel = monthLabel(month),
                                                totalIncome = summary.income,
                                                totalExpense = summary.expense,
                                                totalTransactions = monthTxs.size,
                                                transactions = monthTxs
                                            )
                                        )
                                        ctx.startActivity(intent)
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
        ) {
            MonthNavPill(
                month = month,
                onPrev = { animateToDelta(-1) },
                onNext = { animateToDelta(1) },
                onSwipeStep = animateToDelta
            )

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val pageYm = remember(anchorMonth, page) {
                    addMonths(anchorMonth, page - HISTORY_CENTER_PAGE)
                }
                val pageMonthlyTxs = remember(allTxs, pageYm) {
                    allTxs.filter { monthYMOf(it.tanggal) == pageYm }
                }
                val pageFiltered = remember(pageMonthlyTxs, filter) {
                    HistoryViewModel.applyHistoryFilter(pageMonthlyTxs, filter)
                }
                val pageSummary = remember(pageMonthlyTxs, pageFiltered, filter.akun) {
                    HistoryViewModel.summarizeMonth(if (filter.akun != null) pageFiltered else pageMonthlyTxs)
                }
                val pageAccounts = remember(pageMonthlyTxs, accountOrder, filter.akun) {
                    val base = HistoryViewModel.sortMonthAccounts(pageMonthlyTxs, accountOrder)
                    val active = filter.akun
                    if (active != null && base.none { it.equals(active, ignoreCase = true) }) {
                        listOf(active) + base
                    } else base
                }
                val isAmountSort = filter.sort == TransactionSort.AMOUNT_DESC ||
                    filter.sort == TransactionSort.AMOUNT_ASC
                val dayGroups = remember(pageFiltered, filter.sort) {
                    if (isAmountSort) emptyList()
                    else pageFiltered.groupByDate(ascending = filter.sort == TransactionSort.OLDEST)
                }
                val hasActiveFilter = filter.query.isNotBlank() ||
                    filter.akun != null ||
                    filter.tipe != null ||
                    filter.sort != TransactionSort.NEWEST

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (filter.akun != null) {
                        item(key = "wallet-banner-$pageYm") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    com.catalyst.ai.ui.AccountLogoBadge(
                                        accountName = com.catalyst.ai.util.BankVaultCalculator.parentBankOf(filter.akun!!),
                                        size = 24.dp,
                                        cornerRadius = 7.dp
                                    )
                                    Text(
                                        text = "Khusus dompet ${filter.akun} (${pageFiltered.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { vm.setAkun(null) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text("Semua ✕", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    item(key = "summary-$pageYm") {
                        WebSummaryRow(
                            income = pageSummary.income,
                            expense = pageSummary.expense,
                            hideBalance = hideBalance
                        )
                    }
                    item(key = "filters-$pageYm") {
                        HistoryFilterBar(
                            query = filter.query,
                            tipe = filter.tipe,
                            akun = filter.akun,
                            sort = filter.sort,
                            accounts = pageAccounts,
                            onQuery = vm::setQuery,
                            onTipe = vm::setTipe,
                            onAkun = vm::setAkun,
                            onSort = vm::setSort,
                            onClear = vm::clearFilters
                        )
                    }
                    if (pageFiltered.isEmpty()) {
                        item(key = "empty-$pageYm") {
                            HistoryEmptyState(
                                month = pageYm,
                                hasMonthlyTx = pageMonthlyTxs.isNotEmpty(),
                                hasActiveFilter = hasActiveFilter,
                                onClearFilters = vm::clearFilters
                            )
                        }
                    } else if (isAmountSort) {
                        items(pageFiltered, key = { "$pageYm-${it.id}" }) { tx ->
                            HistoryTransactionCard(
                                tx = tx,
                                hideBalance = hideBalance,
                                onClick = { detailTx = tx }
                            )
                        }
                    } else {
                        dayGroups.forEach { group ->
                            item(key = "date-$pageYm-${group.date}") {
                                HistoryDateHeader(
                                    group = group,
                                    hideBalance = hideBalance
                                )
                            }
                            items(group.transactions, key = { "$pageYm-${it.id}" }) { tx ->
                                HistoryTransactionCard(
                                    tx = tx,
                                    hideBalance = hideBalance,
                                    onClick = { detailTx = tx }
                                )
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
            showSyncStatus = false,
            onDismiss = { detailTx = null },
            onEdit = {
                detailTx = null
                onEditTransaction(tx.id)
            }
        )
    }
}

private data class HistoryDateGroup(
    val date: String,
    val transactions: List<TransactionEntity>,
    val net: Double
)

private fun List<TransactionEntity>.groupByDate(ascending: Boolean = false): List<HistoryDateGroup> =
    groupBy { it.tanggal }
        .map { (date, dailyTxs) ->
            val nonTransfer = dailyTxs.filter { !it.kategori.equals("Transfer", true) }
            val net = nonTransfer.sumOf { tx ->
                when {
                    tx.tipe.equals("Pemasukan", true) -> tx.jumlah
                    tx.tipe.equals("Pengeluaran", true) -> -tx.jumlah
                    else -> 0.0
                }
            }
            HistoryDateGroup(
                date = date,
                transactions = if (ascending) dailyTxs.sortedBy { it.jam } else dailyTxs.sortedByDescending { it.jam },
                net = net
            )
        }
        .let { list -> if (ascending) list.sortedBy { it.date } else list.sortedByDescending { it.date } }

@Composable
private fun MonthNavPill(
    month: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSwipeStep: (Int) -> Unit
) {
    var accumulatedDrag by remember { mutableStateOf(0f) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onHorizontalDrag = { _, dragAmount -> accumulatedDrag += dragAmount },
                    onDragEnd = {
                        when {
                            accumulatedDrag > 48f -> onSwipeStep(-1)
                            accumulatedDrag < -48f -> onSwipeStep(1)
                        }
                        accumulatedDrag = 0f
                    },
                    onDragCancel = { accumulatedDrag = 0f }
                )
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPrev, modifier = Modifier.size(36.dp)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Bulan sebelumnya")
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                monthLabel(month),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "Geser kanan / kiri untuk ganti bulan",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Bulan berikutnya")
        }
    }
}

@Composable
private fun WebSummaryRow(
    income: Double,
    expense: Double,
    hideBalance: Boolean
) {
    val net = income - expense
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WebSummaryCard(
            label = "Pemasukan",
            value = if (hideBalance) "Rp ••••••" else formatRupiah(income),
            color = Emerald700,
            modifier = Modifier.weight(1f)
        )
        WebSummaryCard(
            label = "Pengeluaran",
            value = if (hideBalance) "Rp ••••••" else formatRupiah(expense),
            color = Rose700,
            modifier = Modifier.weight(1f)
        )
        WebSummaryCard(
            label = "Selisih",
            value = if (hideBalance) "Rp ••••••" else formatRupiah(net),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun WebSummaryCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                fontWeight = FontWeight.ExtraBold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HistoryFilterBar(
    query: String,
    tipe: String?,
    akun: String?,
    sort: TransactionSort,
    accounts: List<String>,
    onQuery: (String) -> Unit,
    onTipe: (String?) -> Unit,
    onAkun: (String?) -> Unit,
    onSort: (TransactionSort) -> Unit,
    onClear: () -> Unit
) {
    TransactionSearchAndFilterRow(
        query = query,
        placeholder = "Cari merchant / kategori / catatan...",
        tipe = tipe,
        akun = akun,
        sort = sort,
        accounts = accounts,
        onQueryChange = onQuery,
        onSelectTipe = onTipe,
        onSelectAkun = onAkun,
        onSelectSort = onSort,
        onClearAll = onClear
    )
}

@Composable
private fun HistoryDateHeader(
    group: HistoryDateGroup,
    hideBalance: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            longTanggalReadable(group.date),
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (abs(group.net) >= 1.0) {
            Spacer(Modifier.width(8.dp))
            val isPos = group.net > 0
            Text(
                text = "${if (isPos) "+" else "−"} ${if (hideBalance) "••••" else formatRupiah(abs(group.net))}",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                fontWeight = FontWeight.Bold,
                color = if (isPos) Emerald700 else Rose700
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryTransactionCard(
    tx: TransactionEntity,
    hideBalance: Boolean,
    onClick: () -> Unit
) {
    val isIncome = tx.tipe.equals("Pemasukan", true)
    val isTransfer = tx.kategori.equals("Transfer", true)
    val style = styleForCategory(if (isTransfer) "Transfer" else tx.kategori)
    val acc = styleForAccount(tx.akun)
    val tags = remember(tx.deskripsi) { extractTags(tx.deskripsi).take(3) }
    val amountColor = when {
        isTransfer -> Lavender600
        isIncome -> Emerald700
        else -> Rose700
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        onClick = onClick
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(style.background),
                contentAlignment = Alignment.Center
            ) {
                CategoryIcon(style, tint = style.tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    tx.merchant.ifBlank { tx.kategori.ifBlank { tx.deskripsi.ifBlank { "(tanpa nama)" } } },
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        buildString {
                            append(shortTanggalReadable(tx.tanggal))
                            if (tx.jam.isNotBlank()) append(" · ${tx.jam.take(5)}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .clip(CircleShape)
                            .background(acc.background)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            tx.akun,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = acc.tint,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (!isTransfer && tx.kategori.isNotBlank()) {
                        Text(
                            tx.kategori,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                    tags.forEach { tag ->
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 7.dp, vertical = 1.dp)
                        ) {
                            Text(
                                "#$tag",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (hideBalance) "••••" else "${if (isIncome) "+" else "−"} ${formatRupiah(tx.jumlah)}",
                color = amountColor,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HistoryEmptyState(
    month: String,
    hasMonthlyTx: Boolean,
    hasActiveFilter: Boolean,
    onClearFilters: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp, bottom = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Wallet, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (hasMonthlyTx) "Tidak ada transaksi yang cocok." else "Belum ada transaksi di ${monthLabel(month)}.",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Geser kanan / kiri untuk melihat bulan lain.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (hasActiveFilter) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onClearFilters, shape = CircleShape) {
                    Text("Bersihkan filter")
                }
            }
        }
    }
}
