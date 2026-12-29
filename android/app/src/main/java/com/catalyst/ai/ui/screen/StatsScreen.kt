package com.catalyst.ai.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.CatalystApp
import com.catalyst.ai.data.BudgetStatus
import com.catalyst.ai.data.BudgetView
import com.catalyst.ai.data.GoalStatus
import com.catalyst.ai.data.GoalView
import com.catalyst.ai.data.StatsPreferences
import com.catalyst.ai.ui.components.ExportReportSheet
import com.catalyst.ai.ui.CategoryCompareItem
import com.catalyst.ai.ui.CategorySlice
import com.catalyst.ai.ui.ChartGranularity
import com.catalyst.ai.ui.ChartPoint
import com.catalyst.ai.ui.DailyBucket
import com.catalyst.ai.ui.MerchantStat
import com.catalyst.ai.ui.StatsState
import com.catalyst.ai.ui.StatsViewModel
import com.catalyst.ai.ui.WalletStat
import com.catalyst.ai.ui.styleForAccount
import com.catalyst.ai.ui.CategoryIcon
import com.catalyst.ai.ui.styleForCategory
import com.catalyst.ai.ui.theme.Amber500
import com.catalyst.ai.ui.theme.Berry600
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Lavender600
import com.catalyst.ai.ui.theme.Rose500
import com.catalyst.ai.ui.theme.Rose600
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.ui.theme.brandHeaderBackground
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.shortTanggalReadable
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private data class StatsSectionMeta(
    val id: String,
    val title: String,
    val emoji: String,
    val tabGroup: Int // 0 = Arus Kas, 1 = Kategori & Dompet, 2 = Target & Lainnya
)

private val STATS_SECTION_META = listOf(
    StatsSectionMeta("ai", "Insight Pintar & Gemini AI", "✨", 0),
    StatsSectionMeta("heatmap", "Kalender Pengeluaran", "🗓️", 0),
    StatsSectionMeta("cashflow", "Grafik Arus Kas", "🌊", 0),
    StatsSectionMeta("category", "Donut & Kategori", "🍩", 1),
    StatsSectionMeta("wallets", "Pengeluaran per Dompet", "💳", 1),
    StatsSectionMeta("merchants", "Merchant Teratas", "🏪", 1),
    StatsSectionMeta("compare", "Dibanding Bulan Lalu", "📈", 1),
    StatsSectionMeta("progress", "Progress Budget & Goal", "🎯", 2),
    StatsSectionMeta("export", "Ekspor PDF & CSV", "📄", 2)
)

@Composable
fun StatsScreen(
    vm: StatsViewModel,
    onTabungGoal: (String) -> Unit = {},
    onOpenAiFinance: () -> Unit = {}
) {
    val state by vm.state.collectAsState()
    val prefs by vm.statsPrefs.collectAsState()
    val hideBalance by vm.hideBalance.collectAsState()
    val aiInsight by vm.aiInsight.collectAsState()
    val aiLoading by vm.aiLoading.collectAsState()
    val aiError by vm.aiError.collectAsState()
    val ctx = LocalContext.current
    val app = ctx.applicationContext as CatalystApp

    var showConfigSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var categoryExpenseMode by remember { mutableStateOf(true) }
    var selectedHeatDay by remember(state.ym) { mutableStateOf<DailyBucket?>(null) }

    val activeSections = remember(prefs) {
        val base = prefs.sectionOrder.filter { prefs.isEnabled(it) }
        if (!prefs.useTabs) base
        else base.filter { id ->
            STATS_SECTION_META.firstOrNull { it.id == id }?.tabGroup == selectedTab
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "hero") {
            StatsHero(
                state = state,
                showSavingsRing = prefs.showHeroSavingsRing,
                hideBalance = hideBalance,
                onPrev = vm::prevMonth,
                onNext = vm::nextMonth,
                onOpenConfig = { showConfigSheet = true },
                onOpenExport = { showExportSheet = true }
            )
        }

        if (prefs.useTabs) {
            item(key = "tabs") {
                StatsTabBar(
                    selected = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }
        }

        if (activeSections.isEmpty()) {
            item(key = "empty-sections") {
                ChartCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🎛️", fontSize = 36.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (prefs.useTabs) "Semua bagian di tab ini sedang dimatikan."
                            else "Belum ada bagian Statistik yang diaktifkan.",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Ketuk tombol di bawah atau ikon ⚙️ di kanan atas untuk mengatur tampilan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { showConfigSheet = true },
                            shape = CircleShape
                        ) {
                            Icon(Icons.Default.Tune, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Atur Tampilan Statistik")
                        }
                    }
                }
            }
        } else {
            items(activeSections, key = { "${prefs.useTabs}-$selectedTab-$it" }) { sectionId ->
                when (sectionId) {
                    "ai" -> AiAndQuickInsightCard(
                        state = state,
                        hideBalance = hideBalance,
                        insight = aiInsight,
                        loading = aiLoading,
                        error = aiError,
                        onAnalyze = vm::analyzeWithAi,
                        onClear = vm::clearAiInsight,
                        onOpenAiFinance = onOpenAiFinance
                    )
                    "heatmap" -> SpendingHeatmapCard(
                        state = state,
                        hideBalance = hideBalance,
                        selectedDay = selectedHeatDay,
                        onSelectDay = { clicked ->
                            selectedHeatDay = if (selectedHeatDay?.tanggal == clicked.tanggal) null else clicked
                        }
                    )
                    "cashflow" -> CashFlowCard(
                        state = state,
                        useBarChart = prefs.useBarChart,
                        hideBalance = hideBalance,
                        onGranularity = vm::setGranularity,
                        onToggleChartType = {
                            vm.updateStatsPrefs { it.copy(useBarChart = !it.useBarChart) }
                        }
                    )
                    "category" -> CategoryDonutCard(
                        state = state,
                        expenseMode = categoryExpenseMode,
                        hideBalance = hideBalance,
                        onModeChange = { categoryExpenseMode = it }
                    )
                    "wallets" -> WalletBreakdownCard(
                        wallets = state.walletBreakdown,
                        hideBalance = hideBalance
                    )
                    "merchants" -> TopMerchantsCard(
                        merchants = state.topMerchants,
                        hideBalance = hideBalance
                    )
                    "compare" -> MonthCompareCard(
                        items = state.compareItems,
                        hideBalance = hideBalance
                    )
                    "progress" -> ProgressSummaryCard(
                        budgets = state.budgets,
                        goals = state.goals,
                        hideBalance = hideBalance,
                        onTabungGoal = onTabungGoal
                    )
                    "export" -> ExportReportCard(
                        hasData = state.totalTransactions > 0,
                        onOpenExport = { showExportSheet = true },
                        onPdf = { showExportSheet = true },
                        onXlsx = { ctx.startActivity(app.container.statsExporter.exportXlsx(state)) },
                        onCsv = { ctx.startActivity(app.container.statsExporter.exportCsv(state)) }
                    )
                }
            }
        }
    }

    if (showConfigSheet) {
        StatsConfigSheet(
            prefs = prefs,
            onDismiss = { showConfigSheet = false },
            onApplyPreset = vm::applyStatsPreset,
            onUpdate = vm::updateStatsPrefs,
            onReset = vm::resetStatsPrefs
        )
    }

    if (showExportSheet) {
        ExportReportSheet(
            title = "Ekspor Laporan ${state.monthLabel}",
            subtitle = "${state.totalTransactions} transaksi · PDF Private Banking, Excel (.xlsx), atau CSV",
            initialOptions = app.container.statsExporter.loadSavedOptions(),
            onExportPdf = { opts ->
                app.container.statsExporter.saveOptions(opts)
                ctx.startActivity(app.container.statsExporter.exportPdf(state, opts))
            },
            onExportXlsx = { ctx.startActivity(app.container.statsExporter.exportXlsx(state)) },
            onExportCsv = { ctx.startActivity(app.container.statsExporter.exportCsv(state)) },
            onDismiss = { showExportSheet = false }
        )
    }
}

@Composable
private fun StatsHero(
    state: StatsState,
    showSavingsRing: Boolean,
    hideBalance: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onOpenConfig: () -> Unit,
    onOpenExport: () -> Unit
) {
    val statusBars = WindowInsets.statusBars.asPaddingValues()
    val net = state.totalIncome - state.totalExpense

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .brandHeaderBackground(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
            .padding(top = statusBars.calculateTopPadding())
            .padding(horizontal = 18.dp)
            .padding(top = 6.dp, bottom = 18.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "📊 Statistik",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onOpenExport,
                    enabled = state.totalTransactions > 0,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.Download,
                        contentDescription = "Ekspor laporan",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = onOpenConfig,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.Tune,
                        contentDescription = "Atur tampilan statistik",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                IconButton(onClick = onPrev, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Bulan sebelumnya",
                        tint = Color.White
                    )
                }
                Text(
                    text = state.monthLabel.ifBlank { state.ym },
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
                IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Bulan berikutnya",
                        tint = Color.White
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            if (showSavingsRing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SavingsRateRing(
                        ratePct = state.savingsRatePct,
                        hasIncome = state.totalIncome > 0,
                        modifier = Modifier.size(92.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        CompactHeroRow("Pemasukan", if (hideBalance) "Rp ••••••" else formatRupiah(state.totalIncome))
                        CompactHeroRow("Pengeluaran", if (hideBalance) "Rp ••••••" else formatRupiah(state.totalExpense))
                        CompactHeroRow("Rata-rata / hari", if (hideBalance) "Rp ••••••" else formatRupiah(state.avgDaily))
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatPill("Pemasukan", if (hideBalance) "Rp ••••" else formatRupiah(state.totalIncome), Modifier.weight(1f))
                    StatPill("Pengeluaran", if (hideBalance) "Rp ••••" else formatRupiah(state.totalExpense), Modifier.weight(1f))
                    StatPill("Selisih", if (hideBalance) "Rp ••••" else formatRupiah(net), Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SavingsRateRing(
    ratePct: Double,
    hasIncome: Boolean,
    modifier: Modifier = Modifier
) {
    val clamped = ratePct.coerceIn(0.0, 100.0)
    val sweep = (clamped.toFloat() / 100f) * 360f
    val label = when {
        !hasIncome -> "—"
        ratePct >= 0 -> "Hemat"
        else -> "Defisit"
    }
    val pctText = when {
        !hasIncome -> "0%"
        else -> "${ratePct.roundToInt()}%"
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            drawArc(
                color = Color.White.copy(alpha = 0.22f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (hasIncome && sweep > 0f) {
                drawArc(
                    color = Color.White,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                label,
                color = Color.White.copy(alpha = 0.88f),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                fontWeight = FontWeight.Bold
            )
            Text(
                pctText,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun CompactHeroRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            color = Color.White.copy(alpha = 0.88f),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            fontWeight = FontWeight.SemiBold
        )
        Text(
            value,
            color = Color.White,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.16f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(
                label,
                color = Color.White.copy(alpha = 0.88f),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                value,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatsTabBar(selected: Int, onSelect: (Int) -> Unit) {
    val tabs = listOf("Arus Kas", "Kategori & Dompet", "Target")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEachIndexed { idx, label ->
            val active = idx == selected
            Card(
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                colors = CardDefaults.cardColors(
                    containerColor = if (active) MaterialTheme.colorScheme.surface else Color.Transparent
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = if (active) 1.dp else 0.dp),
                onClick = { onSelect(idx) }
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ChartCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiAndQuickInsightCard(
    state: StatsState,
    hideBalance: Boolean,
    insight: String?,
    loading: Boolean,
    error: String?,
    onAnalyze: () -> Unit,
    onClear: () -> Unit,
    onOpenAiFinance: () -> Unit = {}
) {
    ChartCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "✨ Insight Pintar & Gemini AI",
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Ringkasan cepat otomatis + diskusi langsung dengan AI Finance.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onOpenAiFinance,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("Chat AI ›", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }

        if (state.totalTransactions > 0) {
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.expenseMoMPct?.let { pct ->
                    val up = pct > 0
                    InsightChip(
                        text = if (up) "Pengeluaran ▲ ${"%.0f".format(abs(pct))}% vs bln lalu"
                        else "Hemat ▼ ${"%.0f".format(abs(pct))}% vs bln lalu",
                        bg = if (up) Rose500.copy(alpha = 0.13f) else Emerald500.copy(alpha = 0.13f),
                        fg = if (up) Rose700 else Emerald700
                    )
                }
                if (state.busiestWeekdayLabel.isNotBlank()) {
                    InsightChip(
                        text = "Hari terboros: ${state.busiestWeekdayLabel}",
                        bg = Lavender600.copy(alpha = 0.13f),
                        fg = Lavender600
                    )
                }
                if (state.busiestDayIso.isNotBlank() && state.busiestDayAmount > 0) {
                    val amt = if (hideBalance) "•••" else shortRupiah(state.busiestDayAmount)
                    InsightChip(
                        text = "Puncak: ${shortTanggalReadable(state.busiestDayIso)} (Rp $amt)",
                        bg = MaterialTheme.colorScheme.surfaceVariant,
                        fg = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                state.categoryBreakdown.firstOrNull()?.let { top ->
                    InsightChip(
                        text = "Top: ${top.name} (${(top.percent * 100).roundToInt()}%)",
                        bg = Amber500.copy(alpha = 0.15f),
                        fg = Color(0xFFB45309)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                onClear()
                onAnalyze()
            },
            enabled = state.totalTransactions > 0 && !loading,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(17.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                when {
                    loading -> "Menganalisis dengan Gemini..."
                    insight == null -> "Analisis Mendalam Gemini AI"
                    else -> "Analisis Ulang Gemini AI"
                },
                fontWeight = FontWeight.Bold
            )
        }

        if (state.totalTransactions == 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Belum ada transaksi bulan ini untuk dianalisis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error, style = MaterialTheme.typography.bodySmall, color = Rose600)
        }
        if (!insight.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                insight,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun InsightChip(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun SpendingHeatmapCard(
    state: StatsState,
    hideBalance: Boolean,
    selectedDay: DailyBucket?,
    onSelectDay: (DailyBucket) -> Unit
) {
    val maxExpense = remember(state.daily) {
        state.daily.maxOfOrNull { it.expense }?.coerceAtLeast(1.0) ?: 1.0
    }
    val weekdays = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    val leadingBlanks = (state.firstWeekdayMonBased - 1).coerceIn(0, 6)
    val cells: List<DailyBucket?> = remember(state.daily, leadingBlanks) {
        buildList {
            repeat(leadingBlanks) { add(null) }
            addAll(state.daily)
            while (size % 7 != 0) add(null)
        }
    }

    ChartCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "🗓️ Kalender Pengeluaran",
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Ketuk tanggal untuk rincian masuk & keluar",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Hemat", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(0.10f, 0.30f, 0.60f, 0.90f).forEach { a ->
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Rose600.copy(alpha = a))
                    )
                }
                Text("Boros", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            weekdays.forEach { d ->
                Text(
                    d,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        cells.chunked(7).forEach { week ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                week.forEach { bucket ->
                    if (bucket == null) {
                        Spacer(Modifier.weight(1f).aspectRatio(1.1f))
                    } else {
                        val intensity = if (bucket.expense <= 0.0) 0f
                        else (bucket.expense / maxExpense).toFloat().coerceIn(0.15f, 1f)
                        val isSelected = selectedDay?.tanggal == bucket.tanggal
                        val cellBg = when {
                            bucket.expense <= 0.0 && bucket.income > 0.0 -> Emerald500.copy(alpha = 0.16f)
                            bucket.expense <= 0.0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            else -> Rose600.copy(alpha = 0.14f + 0.72f * intensity)
                        }
                        val txtColor = if (intensity > 0.55f) Color.White else MaterialTheme.colorScheme.onSurface
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(cellBg)
                                .then(
                                    if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                    else Modifier
                                )
                                .clickable { onSelectDay(bucket) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                bucket.day.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                fontWeight = if (bucket.expense > 0 || isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = txtColor
                            )
                        }
                    }
                }
            }
        }

        selectedDay?.let { d ->
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    shortTanggalReadable(d.tanggal),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "+ ${if (hideBalance) "•••" else formatRupiah(d.income)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald700
                    )
                    Text(
                        "− ${if (hideBalance) "•••" else formatRupiah(d.expense)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Rose700
                    )
                }
            }
        }
    }
}

@Composable
private fun CashFlowCard(
    state: StatsState,
    useBarChart: Boolean,
    hideBalance: Boolean,
    onGranularity: (ChartGranularity) -> Unit,
    onToggleChartType: () -> Unit
) {
    val net = state.totalIncome - state.totalExpense
    ChartCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "🌊 Arus Kas",
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Selisih ${if (hideBalance) "Rp ••••••" else formatRupiah(net)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (net >= 0) Emerald700 else Rose700,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = onToggleChartType,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (useBarChart) Icons.Default.ShowChart else Icons.Default.BarChart,
                    contentDescription = "Ganti tipe grafik",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        GranularitySelector(
            selected = state.granularity,
            onSelect = onGranularity
        )
        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            LegendDot("Pemasukan", Emerald500)
            LegendDot("Pengeluaran", Rose500)
            Spacer(Modifier.weight(1f))
            Text(
                if (useBarChart) "Diagram Batang" else "Kurva Area",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))

        val hasAny = state.chartPoints.any { it.income > 0 || it.expense > 0 }
        if (!hasAny) {
            Text(
                "Belum ada data arus kas pada periode ini.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp)
            )
        } else if (useBarChart) {
            CashFlowBarChart(
                points = state.chartPoints,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(225.dp)
            )
        } else {
            CashFlowChart(
                points = state.chartPoints,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(225.dp)
            )
        }
    }
}

@Composable
private fun CategoryDonutCard(
    state: StatsState,
    expenseMode: Boolean,
    hideBalance: Boolean,
    onModeChange: (Boolean) -> Unit
) {
    val slices = if (expenseMode) state.categoryBreakdown else state.incomeCategoryBreakdown
    val total = if (expenseMode) state.totalExpense else state.totalIncome

    ChartCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "🍩 Kategori",
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                fontWeight = FontWeight.ExtraBold
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf(true to "Keluar", false to "Masuk").forEach { (isExp, lbl) ->
                    val active = isExp == expenseMode
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                            .clickable { onModeChange(isExp) }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            lbl,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        if (slices.isEmpty() || total <= 0.0) {
            Text(
                if (expenseMode) "Belum ada pengeluaran di bulan ini." else "Belum ada pemasukan di bulan ini.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp)
            )
        } else {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                DonutChart(
                    slices = slices.take(8),
                    centerLabel = if (expenseMode) "Total Keluar" else "Total Masuk",
                    centerValue = if (hideBalance) "••••" else "Rp ${shortRupiah(total)}",
                    modifier = Modifier.size(185.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                slices.take(8).forEach { slice ->
                    CategoryRow(slice = slice, hideBalance = hideBalance)
                }
            }
        }
    }
}

@Composable
private fun DonutChart(
    slices: List<CategorySlice>,
    centerLabel: String,
    centerValue: String,
    modifier: Modifier = Modifier
) {
    val gapDeg = if (slices.size > 1) 2.5f else 0f
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 28.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            var start = -90f
            val sumPct = slices.sumOf { it.percent.toDouble() }.toFloat().coerceAtLeast(0.001f)
            slices.forEach { s ->
                val rawSweep = (s.percent / sumPct) * 360f
                val sweep = (rawSweep - gapDeg).coerceAtLeast(1f)
                drawArc(
                    color = s.color,
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
                start += rawSweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                centerLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                centerValue,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun WalletBreakdownCard(wallets: List<WalletStat>, hideBalance: Boolean) {
    ChartCard {
        Text(
            "💳 Arus per Dompet & Akun",
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(10.dp))
        if (wallets.isEmpty()) {
            Text(
                "Belum ada transaksi dompet bulan ini.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                wallets.forEach { w ->
                    val style = styleForAccount(w.akun)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(style.background),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(style.icon, contentDescription = null, tint = style.tint, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${w.akun} · ${w.txCount}×",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${(w.expensePercent * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = style.tint
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { w.expensePercent.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape),
                                color = style.tint,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "Keluar ${if (hideBalance) "••••" else formatRupiah(w.expense)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Rose700,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (w.income > 0) {
                                    Text(
                                        "Masuk ${if (hideBalance) "••••" else formatRupiah(w.income)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Emerald700,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopMerchantsCard(merchants: List<MerchantStat>, hideBalance: Boolean) {
    ChartCard {
        Text(
            "🏪 Merchant Teratas",
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(10.dp))
        if (merchants.isEmpty()) {
            Text(
                "Belum ada pengeluaran dengan nama merchant.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                merchants.forEachIndexed { idx, m ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${idx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                m.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${m.count}× transaksi",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            if (hideBalance) "••••" else formatRupiah(m.amount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Rose700
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthCompareCard(items: List<CategoryCompareItem>, hideBalance: Boolean) {
    ChartCard {
        Text(
            "📈 Dibanding Bulan Lalu",
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(10.dp))
        if (items.isEmpty()) {
            Text(
                "Belum ada pengeluaran untuk dibandingkan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.forEach { item ->
                    val cs = styleForCategory(item.kategori)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(cs.background),
                            contentAlignment = Alignment.Center
                        ) {
                            CategoryIcon(cs, tint = cs.tint, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                item.kategori,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Bulan lalu ${if (hideBalance) "••••" else formatRupiah(item.previous)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                if (hideBalance) "••••" else formatRupiah(item.current),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            when {
                                item.isNew -> Text(
                                    "Baru",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = Lavender600
                                )
                                item.changePct != null -> {
                                    val up = item.changePct > 0
                                    val sym = if (up) "▲" else if (item.changePct < 0) "▼" else "•"
                                    Text(
                                        "$sym ${"%.1f".format(abs(item.changePct))}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (up) Rose700 else Emerald700
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressSummaryCard(
    budgets: List<BudgetView>,
    goals: List<GoalView>,
    hideBalance: Boolean,
    onTabungGoal: (String) -> Unit
) {
    ChartCard {
        Text(
            "🎯 Progress Budget & Goal",
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(10.dp))
        if (budgets.isEmpty() && goals.isEmpty()) {
            Text(
                "Belum ada budget atau goal aktif.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                budgets.forEach { b -> BudgetRow(b, hideBalance) }
                if (budgets.isNotEmpty() && goals.isNotEmpty()) {
                    Text(
                        "Ketuk goal untuk menabung",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                goals.forEach { g ->
                    GoalRow(g, hideBalance, onClick = { onTabungGoal(g.goal.id) })
                }
            }
        }
    }
}

@Composable
private fun ExportReportCard(
    hasData: Boolean,
    onOpenExport: () -> Unit,
    onPdf: () -> Unit,
    onXlsx: () -> Unit,
    onCsv: () -> Unit
) {
    ChartCard {
        Text(
            "📄 Ekspor Laporan",
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onPdf,
                enabled = hasData,
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("PDF", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onXlsx,
                enabled = hasData,
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Excel", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onCsv,
                enabled = hasData,
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Description, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("CSV", fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "PDF bergaya Private Banking (bisa Hemat Tinta & 1 Halaman). Excel (.xlsx) multi-sheet siap buka.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatsConfigSheet(
    prefs: StatsPreferences,
    onDismiss: () -> Unit,
    onApplyPreset: (String) -> Unit,
    onUpdate: ((StatsPreferences) -> StatsPreferences) -> Unit,
    onReset: () -> Unit
) {
    MoneyFormBottomSheet(
        title = "Atur Tampilan Statistik ⚙️",
        onDismiss = onDismiss
    ) {
        WebSheetNoteBanner(
            emoji = "✨",
            text = "Pilih preset cepat atau atur grafik & urutan sesuai selera kamu."
        )

        WebSheetFieldLabel("Preset Cepat")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "all" to "Semua",
                "web" to "Selaras Web",
                "health" to "Ringkas",
                "pro" to "Pro"
            ).forEach { (id, lbl) ->
                Card(
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    onClick = { onApplyPreset(id) }
                ) {
                    Text(
                        lbl,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    )
                }
            }
        }

        WebSheetSwitchRow(
            title = "Ring Rasio Hemat di Header",
            subtitle = "Tampilkan persentase hemat di bagian atas",
            checked = prefs.showHeroSavingsRing,
            onCheckedChange = { checked -> onUpdate { it.copy(showHeroSavingsRing = checked) } }
        )
        WebSheetSwitchRow(
            title = "Mode 3 Tab Ringkas",
            subtitle = "Bagi Statistik jadi Tab (Arus Kas / Kategori / Target)",
            checked = prefs.useTabs,
            onCheckedChange = { checked -> onUpdate { it.copy(useTabs = checked) } }
        )
        WebSheetSwitchRow(
            title = "Grafik Arus Kas Batang",
            subtitle = "Mati = Kurva Area Halus · Aktif = Diagram Batang",
            checked = prefs.useBarChart,
            onCheckedChange = { checked -> onUpdate { it.copy(useBarChart = checked) } }
        )

        WebSheetFieldLabel("Tampilkan & Urutkan Bagian")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            prefs.sectionOrder.forEachIndexed { index, id ->
                val meta = STATS_SECTION_META.firstOrNull { it.id == id } ?: return@forEachIndexed
                val enabled = prefs.isEnabled(id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(meta.emoji, fontSize = 17.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        meta.title,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(
                        onClick = {
                            if (index > 0) {
                                onUpdate { cur ->
                                    val mutable = cur.sectionOrder.toMutableList()
                                    val item = mutable.removeAt(index)
                                    mutable.add(index - 1, item)
                                    cur.copy(sectionOrder = mutable)
                                }
                            }
                        },
                        enabled = index > 0,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = "Naik", modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = {
                            if (index < prefs.sectionOrder.lastIndex) {
                                onUpdate { cur ->
                                    val mutable = cur.sectionOrder.toMutableList()
                                    val item = mutable.removeAt(index)
                                    mutable.add(index + 1, item)
                                    cur.copy(sectionOrder = mutable)
                                }
                            }
                        },
                        enabled = index < prefs.sectionOrder.lastIndex,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = "Turun", modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Switch(
                        checked = enabled,
                        onCheckedChange = { checked ->
                            onUpdate { cur ->
                                val nextEnabled = if (checked) (cur.enabledSections + id).distinct()
                                else cur.enabledSections.filterNot { it == id }
                                cur.copy(enabledSections = nextEnabled)
                            }
                        }
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onReset,
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Reset Standar", fontWeight = FontWeight.Bold)
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            ) {
                Text("Selesai", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CashFlowBarChart(points: List<ChartPoint>, modifier: Modifier = Modifier) {
    val maxValue = points.maxOfOrNull { max(it.income, it.expense) }?.toFloat() ?: 0f
    val safe = if (maxValue > 0f) maxValue else 1f
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f)
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val leftPad = 74f
        val rightPad = 8f
        val topPad = 10f
        val bottomPad = 32f
        val chartW = w - leftPad - rightPad
        val chartH = h - topPad - bottomPad
        val baseline = topPad + chartH
        val n = points.size

        drawLine(
            color = axisColor,
            start = Offset(leftPad, baseline),
            end = Offset(w - rightPad, baseline),
            strokeWidth = 1.2f
        )

        for (i in 0..4) {
            val frac = i / 4f
            val y = topPad + chartH * (1f - frac)
            drawLine(
                color = gridColor,
                start = Offset(leftPad, y),
                end = Offset(w - rightPad, y),
                strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 7f))
            )
            drawContext.canvas.nativeCanvas.apply {
                val paint = android.graphics.Paint().apply {
                    color = labelColor.toArgb()
                    textSize = 21f
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.RIGHT
                }
                drawText(shortRupiah((safe * frac).toDouble()), leftPad - 10f, y + 7f, paint)
            }
        }

        if (n == 0) return@Canvas

        val slot = chartW / n.coerceAtLeast(1)
        val groupW = (slot * 0.62f).coerceAtMost(44f)
        val gap = 4f
        val barW = ((groupW - gap) / 2f).coerceAtLeast(3f)
        val radius = CornerRadius(5f, 5f)

        points.forEachIndexed { idx, point ->
            val centerX = leftPad + slot * idx + slot / 2f
            val groupLeft = centerX - groupW / 2f
            val incomeH = chartH * (point.income.toFloat() / safe).coerceIn(0f, 1f)
            val expenseH = chartH * (point.expense.toFloat() / safe).coerceIn(0f, 1f)

            if (incomeH > 0f) {
                drawRoundRect(
                    color = Emerald500,
                    topLeft = Offset(groupLeft, baseline - incomeH),
                    size = Size(barW, incomeH),
                    cornerRadius = radius
                )
            }
            if (expenseH > 0f) {
                drawRoundRect(
                    color = Rose500,
                    topLeft = Offset(groupLeft + barW + gap, baseline - expenseH),
                    size = Size(barW, expenseH),
                    cornerRadius = radius
                )
            }
        }

        val step = when {
            n <= 8 -> 1
            n <= 16 -> 2
            else -> 5
        }
        points.forEachIndexed { idx, point ->
            if (idx % step == 0 || idx == n - 1) {
                val centerX = leftPad + slot * idx + slot / 2f
                drawContext.canvas.nativeCanvas.apply {
                    val paint = android.graphics.Paint().apply {
                        color = labelColor.toArgb()
                        textSize = 20f
                        isAntiAlias = true
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                    drawText(point.label, centerX, h - 5f, paint)
                }
            }
        }
    }
}

@Composable
private fun CashFlowChart(points: List<ChartPoint>, modifier: Modifier = Modifier) {
    val maxValue = points.maxOfOrNull { max(it.income, it.expense) }?.toFloat() ?: 0f
    val safe = if (maxValue > 0f) maxValue else 1f
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val leftPad = 76f
        val bottomPad = 26f
        val topPad = 8f
        val chartW = w - leftPad
        val chartH = h - bottomPad - topPad
        val n = points.size

        for (i in 0..4) {
            val frac = i / 4f
            val y = topPad + chartH * (1f - frac)
            drawLine(
                color = gridColor,
                start = Offset(leftPad, y),
                end = Offset(w, y),
                strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )
            val value = safe * frac
            drawContext.canvas.nativeCanvas.apply {
                val paint = android.graphics.Paint().apply {
                    color = labelColor.toArgb()
                    textSize = 22f
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.RIGHT
                }
                drawText(shortRupiah(value.toDouble()), leftPad - 10f, y + 7f, paint)
            }
        }

        if (n == 0) return@Canvas

        fun xAt(idx: Int): Float =
            if (n == 1) leftPad + chartW / 2f
            else leftPad + chartW * (idx.toFloat() / (n - 1).toFloat())

        fun yAt(value: Double): Float =
            topPad + chartH * (1f - (value.toFloat() / safe)).coerceIn(0f, 1f)

        fun series(selector: (ChartPoint) -> Double): List<Offset> =
            points.mapIndexed { idx, b -> Offset(xAt(idx), yAt(selector(b))) }

        fun drawSeries(pts: List<Offset>, lineColor: Color) {
            if (pts.isEmpty()) return
            val baseline = topPad + chartH
            val linePath = Path()
            val areaPath = Path()
            linePath.moveTo(pts[0].x, pts[0].y)
            areaPath.moveTo(pts[0].x, baseline)
            areaPath.lineTo(pts[0].x, pts[0].y)
            for (i in 0 until pts.size - 1) {
                val p0 = pts[i]
                val p1 = pts[i + 1]
                val midX = (p0.x + p1.x) / 2f
                linePath.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                areaPath.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
            areaPath.lineTo(pts.last().x, baseline)
            areaPath.close()

            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    listOf(lineColor.copy(alpha = 0.35f), lineColor.copy(alpha = 0.02f))
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            pts.forEach { p ->
                drawCircle(color = lineColor, radius = 3.5f, center = p)
            }
        }

        drawSeries(series { it.expense }, Rose500)
        drawSeries(series { it.income }, Emerald500)

        val step = when {
            n <= 8 -> 1
            n <= 16 -> 2
            else -> 5
        }
        points.forEachIndexed { idx, b ->
            if (idx % step == 0 || idx == n - 1) {
                drawContext.canvas.nativeCanvas.apply {
                    val paint = android.graphics.Paint().apply {
                        color = labelColor.toArgb()
                        textSize = 20f
                        isAntiAlias = true
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                    drawText(b.label, xAt(idx), h - 4f, paint)
                }
            }
        }
    }
}

@Composable
private fun GranularitySelector(
    selected: ChartGranularity,
    onSelect: (ChartGranularity) -> Unit
) {
    val options = listOf(
        ChartGranularity.HARIAN to "Harian",
        ChartGranularity.MINGGUAN to "Mingguan",
        ChartGranularity.BULANAN to "Bulanan"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (value, label) ->
            val active = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
                )
            }
        }
    }
}

private fun shortRupiah(v: Double): String {
    val a = abs(v)
    return when {
        a >= 1_000_000_000 -> "%.1fM".format(v / 1_000_000_000)
        a >= 1_000_000 -> "%.1fjt".format(v / 1_000_000)
        a >= 1_000 -> "%.0frb".format(v / 1_000)
        else -> v.toLong().toString()
    }
}

@Composable
private fun CategoryRow(slice: CategorySlice, hideBalance: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val style = styleForCategory(slice.name)
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(style.background),
            contentAlignment = Alignment.Center
        ) {
            CategoryIcon(style, tint = style.tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(slice.name, style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp), fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { slice.percent.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                color = slice.color,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                if (hideBalance) "••••" else formatRupiah(slice.amount),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "${(slice.percent * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = slice.color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun BudgetRow(view: BudgetView, hideBalance: Boolean) {
    val (color, label) = when (view.status) {
        BudgetStatus.OVER -> Rose500 to "Terlewati ${if (hideBalance) "••••" else formatRupiah(-view.sisa)}"
        BudgetStatus.WARNING -> Amber500 to "Hampir habis"
        BudgetStatus.DISABLED -> MaterialTheme.colorScheme.onSurfaceVariant to "Nonaktif"
        BudgetStatus.NORMAL -> Emerald500 to "Sisa ${if (hideBalance) "••••" else formatRupiah(view.sisa)}"
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(view.budget.kategori, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            Text("${"%.0f".format(view.progress)}%", color = color, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (view.progress.toFloat() / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            "${if (hideBalance) "••••" else formatRupiah(view.spent)} / ${if (hideBalance) "••••" else formatRupiah(view.budget.limitAmount)} · $label",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GoalRow(view: GoalView, hideBalance: Boolean, onClick: () -> Unit = {}) {
    val color = when (view.status) {
        GoalStatus.DONE -> Emerald500
        GoalStatus.ON_TRACK -> Emerald700
        GoalStatus.BEHIND -> Amber500
        GoalStatus.OVERDUE -> Rose500
        GoalStatus.MANUAL -> MaterialTheme.colorScheme.primary
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(view.goal.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            Text("${"%.0f".format(view.progress)}%", color = color, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (view.progress.toFloat() / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            "${if (hideBalance) "••••" else formatRupiah(view.saldo)} / ${if (hideBalance) "••••" else formatRupiah(view.goal.targetAmount)} · deadline ${view.goal.deadline}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun Color.toArgb(): Int =
    android.graphics.Color.argb(
        (alpha * 255f).toInt(),
        (red * 255f).toInt(),
        (green * 255f).toInt(),
        (blue * 255f).toInt()
    )
