package com.catalyst.ai.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.catalyst.ai.CatalystApp
import com.catalyst.ai.data.BudgetStatus
import com.catalyst.ai.data.BudgetView
import com.catalyst.ai.data.DEFAULT_MONEY_ORDER
import com.catalyst.ai.data.DebtEntity
import com.catalyst.ai.data.DebtPaymentEntity
import com.catalyst.ai.data.DebtType
import com.catalyst.ai.data.GoalStatus
import com.catalyst.ai.data.GoalView
import com.catalyst.ai.data.RecurringRuleEntity
import com.catalyst.ai.data.normalizeHiddenMoneySections
import com.catalyst.ai.data.normalizeMoneyOrder
import com.catalyst.ai.ui.BudgetViewModel
import com.catalyst.ai.ui.CatalystSnackbarHost
import com.catalyst.ai.ui.CryptoViewModel
import com.catalyst.ai.ui.DebtViewModel
import com.catalyst.ai.ui.GoalViewModel
import com.catalyst.ai.ui.RecurringViewModel
import com.catalyst.ai.ui.CategoryIcon
import com.catalyst.ai.ui.styleForCategory
import com.catalyst.ai.ui.theme.Amber500
import com.catalyst.ai.ui.theme.Berry600
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Lavender600
import com.catalyst.ai.ui.theme.Orchid500
import com.catalyst.ai.ui.theme.Rose500
import com.catalyst.ai.ui.theme.Rose600
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.ui.theme.brandHeaderBackground
import com.catalyst.ai.util.addMonths
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.formatTanggalReadable
import com.catalyst.ai.util.monthLabel
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class MoneySectionMeta(
    val id: String,
    val emoji: String,
    val title: String,
    val subtitle: String
)

private val MONEY_SECTION_META = listOf(
    MoneySectionMeta("debt", "🤝", "Hutang & Piutang", "Cicilan & riwayat pembayaran"),
    MoneySectionMeta("credit", "💳", "Kartu Kredit & PayLater", "Limit terpakai, jatuh tempo & cicilan"),
    MoneySectionMeta("vault", "🏦", "Kantong Bank & Deposito", "Sub-kantong, bunga tgl 28 & deposito"),
    MoneySectionMeta("crypto", "₿", "Pantau & Portofolio Crypto", "Harga live IDR/USD & profit"),
    MoneySectionMeta("budget", "🧮", "Budget Bulanan", "Batas belanja per kategori"),
    MoneySectionMeta("goal", "🎯", "Goal Tabungan", "Target tabungan & progres"),
    MoneySectionMeta("recurring", "🔁", "Transaksi Berulang", "Jadwal rutin gaji & tagihan"),
    MoneySectionMeta("envelope", "💌", "Amplop Resepsi", "Catatan amplop & kado acara")
)

private enum class HubDebtFilter(val label: String) {
    ALL("Semua"),
    ACTIVE("Belum Lunas"),
    SETTLED("Lunas")
}

@Composable
fun MoneyHubScreen(
    app: CatalystApp,
    onOpenBudget: () -> Unit,
    onOpenGoal: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenDebt: (String) -> Unit,
    onAddBudget: () -> Unit,
    onAddGoal: () -> Unit,
    onAddRecurring: () -> Unit,
    onAddDebt: (String) -> Unit,
    onTabungGoal: (String) -> Unit,
    onOpenEnvelopes: () -> Unit = {},
    onOpenCrypto: () -> Unit = {},
    onOpenBankVault: (String) -> Unit = {},
    onOpenCreditCards: () -> Unit = {},
    onOpenAiFinance: () -> Unit = {}
) {
    val budgetVm: BudgetViewModel = viewModel(factory = BudgetViewModel.factory(app.container))
    val goalVm: GoalViewModel = viewModel(factory = GoalViewModel.factory(app.container))
    val recurringVm: RecurringViewModel = viewModel(factory = RecurringViewModel.factory(app.container))
    val debtVm: DebtViewModel = viewModel(factory = DebtViewModel.factory(app.container))
    val envelopeVm: com.catalyst.ai.ui.EnvelopeViewModel = viewModel(factory = com.catalyst.ai.ui.EnvelopeViewModel.factory(app.container))
    val cryptoVm: CryptoViewModel = viewModel(factory = CryptoViewModel.factory(app.container, app))
    val vaultVm: com.catalyst.ai.ui.BankVaultViewModel = viewModel(factory = com.catalyst.ai.ui.BankVaultViewModel.factory(app.container))
    val creditVm: com.catalyst.ai.ui.CreditCardViewModel = viewModel(factory = com.catalyst.ai.ui.CreditCardViewModel.factory(app.container))

    val budgets by budgetVm.views.collectAsState()
    val budgetMonth by budgetVm.bulan.collectAsState()
    val copyablePrev by budgetVm.copyablePrevCount.collectAsState()
    val budgetMsg by budgetVm.message.collectAsState()
    val goals by goalVm.views.collectAsState()
    val goalMsg by goalVm.message.collectAsState()
    val rules by recurringVm.rules.collectAsState()
    val recMsg by recurringVm.message.collectAsState()
    val debtState by debtVm.uiState.collectAsState()
    val debtLegacyWarning by debtVm.legacyServerWarning.collectAsState()
    val debtReloading by debtVm.reloading.collectAsState()
    val debtMsg by debtVm.message.collectAsState()
    val envelopeState by envelopeVm.uiState.collectAsState()
    val cryptoState by cryptoVm.uiState.collectAsState()
    val vaultState by vaultVm.uiState.collectAsState()
    val creditState by creditVm.uiState.collectAsState()
    val appSettings by app.container.settingsRepository.settings.collectAsState()
    val moneyOrder = remember(appSettings.moneyOrder) { normalizeMoneyOrder(appSettings.moneyOrder) }
    val hiddenMoneySections = remember(appSettings.hiddenMoneySections) {
        normalizeHiddenMoneySections(appSettings.hiddenMoneySections).toSet()
    }
    val visibleMoneyOrder = remember(moneyOrder, hiddenMoneySections) {
        val visible = moneyOrder.filterNot { it in hiddenMoneySections }
        visible.ifEmpty { listOf(moneyOrder.first()) }
    }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showMoneyOrderSheet by remember { mutableStateOf(false) }
    var debtTab by remember { mutableStateOf(DebtType.HUTANG) }
    var debtFilter by remember { mutableStateOf(HubDebtFilter.ALL) }
    var showAddDebtSheet by remember { mutableStateOf(false) }
    var editDebtTarget by remember { mutableStateOf<DebtEntity?>(null) }
    var payDebtTarget by remember { mutableStateOf<DebtEntity?>(null) }
    var historyDebtTarget by remember { mutableStateOf<DebtEntity?>(null) }
    var deleteDebtTarget by remember { mutableStateOf<DebtEntity?>(null) }
    var showAddBudgetSheet by remember { mutableStateOf(false) }
    var editBudgetTarget by remember { mutableStateOf<BudgetView?>(null) }
    var showAddGoalSheet by remember { mutableStateOf(false) }
    var editGoalTarget by remember { mutableStateOf<com.catalyst.ai.data.GoalEntity?>(null) }
    var tabungGoalTarget by remember { mutableStateOf<GoalView?>(null) }
    var showAddRecSheet by remember { mutableStateOf(false) }
    var editRecTarget by remember { mutableStateOf<RecurringRuleEntity?>(null) }

    LaunchedEffect(debtMsg) {
        debtMsg?.let {
            snackbar.showSnackbar(it)
            debtVm.consumeMessage()
        }
    }
    LaunchedEffect(budgetMsg) {
        budgetMsg?.let {
            snackbar.showSnackbar(it)
            budgetVm.consumeMessage()
        }
    }
    LaunchedEffect(goalMsg) {
        goalMsg?.let {
            snackbar.showSnackbar(it)
            goalVm.consumeMessage()
        }
    }
    LaunchedEffect(recMsg) {
        recMsg?.let {
            snackbar.showSnackbar(it)
            recurringVm.consumeMessage()
        }
    }

    val shownDebts = remember(debtState.items, debtTab, debtFilter) {
        debtState.items
            .filter { it.debtType == debtTab }
            .filter {
                when (debtFilter) {
                    HubDebtFilter.ALL -> true
                    HubDebtFilter.ACTIVE -> !it.settled
                    HubDebtFilter.SETTLED -> it.settled
                }
            }
            .sortedWith(compareBy<DebtEntity> { it.settled }.thenByDescending { it.tanggal })
    }

    val sortedGoals = remember(goals) {
        goals.sortedWith(compareBy<GoalView> { !it.goal.enabled }.thenBy { it.goal.deadline.ifBlank { "9999" } })
    }

    val sortedRules = remember(rules) {
        rules.sortedWith(compareBy<RecurringRuleEntity> { !it.enabled }.thenBy { it.nextRunDate })
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { CatalystSnackbarHost(snackbar, aboveFloatingBar = true) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding()),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "hero") {
                HubHero(
                    hiddenCount = hiddenMoneySections.size,
                    onOpenLayout = { showMoneyOrderSheet = true },
                    onOpenAiFinance = onOpenAiFinance
                )
            }

            visibleMoneyOrder.forEach { sectionId ->
                when (sectionId) {
            // ---------- 1b. Kartu Kredit & PayLater ----------
            "credit" -> item(key = "credit-section") {
                MoneySectionCard {
                    WebSectionHeader(
                        title = "💳 Kartu Kredit & PayLater",
                        subtitle = "Limit terpakai, jadwal cetak, jatuh tempo & cicilan bulanan.",
                        actionLabel = "Kelola",
                        onAction = onOpenCreditCards
                    )
                    Spacer(Modifier.height(12.dp))
                    if (creditState.cards.isEmpty()) {
                        OutlinedButton(
                            onClick = onOpenCreditCards,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tambah Kartu Kredit / PayLater", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        val utilColor = when {
                            creditState.overallUtilizationPct > 70.0 -> Rose600
                            creditState.overallUtilizationPct > 30.0 -> Amber500
                            else -> Emerald700
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .clickable { onOpenCreditCards() }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${creditState.cards.size} Kartu · Terpakai ${creditState.overallUtilizationPct.roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    if (creditState.hideBalance) "Rp ••••••" else formatRupiah(creditState.totalUsed),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = utilColor
                                )
                                val nearest = creditState.cards.firstOrNull()
                                if (nearest != null) {
                                    Text(
                                        "Tempo terdekat: ${nearest.card.name} (${nearest.daysUntilDue} hr lagi)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Sisa Limit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    if (creditState.hideBalance) "••••" else formatRupiah(creditState.totalAvailable),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Emerald700
                                )
                            }
                        }
                    }
                }
            }
            // ---------- 1. Hutang & Piutang ----------
            "debt" -> item(key = "debt-section") {
                MoneySectionCard {
                    WebSectionHeader(
                        title = "🤝 Hutang & Piutang",
                        subtitle = "Bisa dicicil & pantau riwayat pembayaran lengkap per tanggal.",
                        actionLabel = "Catat",
                        onAction = { showAddDebtSheet = true }
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WebDebtTile(
                            title = "Hutang Saya",
                            amount = debtState.totalHutangSaya,
                            sub = "${debtState.activeHutangCount} belum lunas",
                            accent = Rose600,
                            selected = debtTab == DebtType.HUTANG,
                            onClick = { debtTab = DebtType.HUTANG },
                            modifier = Modifier.weight(1f)
                        )
                        WebDebtTile(
                            title = "Hutang Orang ke Kita",
                            amount = debtState.totalHutangOrang,
                            sub = "${debtState.activePiutangCount} belum lunas",
                            accent = Emerald700,
                            selected = debtTab == DebtType.PIUTANG,
                            onClick = { debtTab = DebtType.PIUTANG },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    WebSegmentedDebtSwitch(
                        selected = debtTab,
                        onSelect = { debtTab = it }
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubDebtFilter.entries.forEach { f ->
                            WebPillFilterChip(
                                selected = f == debtFilter,
                                label = f.label,
                                onClick = { debtFilter = f }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    debtLegacyWarning?.let { warn ->
                        LegacyDebtServerBanner(
                            warning = warn,
                            reloading = debtReloading,
                            onRetry = debtVm::retrySyncFromCloud
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    if (shownDebts.isEmpty()) {
                        WebEmptyBlock(
                            emoji = "🤝",
                            text = if (debtTab == DebtType.HUTANG) "Belum ada catatan hutang kamu."
                            else "Belum ada catatan hutang orang ke kamu."
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            shownDebts.take(4).forEach { d ->
                                val payments = debtState.paymentsByDebt[d.id].orEmpty()
                                WebDebtCard(
                                    debt = d,
                                    payments = payments,
                                    onEdit = { editDebtTarget = d },
                                    onDelete = { deleteDebtTarget = d },
                                    onHistory = { historyDebtTarget = d },
                                    onPay = { payDebtTarget = d }
                                )
                            }
                        }
                        if (shownDebts.size > 4 || debtState.items.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { onOpenDebt(debtTab.code) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Kelola Semua Hutang & Piutang (${debtState.items.size}) ›")
                            }
                        }
                    }
                }
            }

            // ---------- 1.25 Kantong Bank & Deposito ----------
            "vault" -> item(key = "bank-vault-section") {
                MoneySectionCard {
                    WebSectionHeader(
                        title = "🏦 Kantong Bank & Deposito",
                        subtitle = "Sub-kantong Krom/Bank Digital, auto-debit bulanan, bunga tgl 28 (pajak 20%), & deposito.",
                        actionLabel = "Kelola",
                        onAction = { onOpenBankVault(vaultState.selectedBank) }
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "${vaultState.totalAllPocketsCount} Kantong · ${vaultState.totalAllActiveDepositsCount} Deposito Aktif",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                if (vaultState.hideBalance) "Rp ••••••" else formatRupiah(vaultState.totalAllBanksBalance),
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (vaultState.estimatedMonthlyInterestNet > 0.0) {
                            Text(
                                text = if (vaultState.hideBalance) "+••••/bln" else "+${formatRupiah(vaultState.estimatedMonthlyInterestNet)}/bln",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Emerald700
                            )
                        }
                    }

                    if (vaultState.bankSummaries.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            vaultState.bankSummaries.take(3).forEach { b ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .clickable { onOpenBankVault(b.bankName) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${b.bankName} · ${b.pocketCount}K · ${b.activeDepositCount}D",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (vaultState.hideBalance) "Rp ••••••" else formatRupiah(b.totalBalance),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onOpenBankVault(vaultState.selectedBank) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            if (vaultState.bankSummaries.isEmpty()) "Pasang Preset Krom Bank / Kelola Deposito ›"
                            else "Buka Kantong & Deposito ›"
                        )
                    }
                }
            }

            // ---------- 1.5 Pantau & Portofolio Crypto ----------
            "crypto" -> item(key = "crypto-section") {
                MoneySectionCard {
                    WebSectionHeader(
                        title = "₿ Pantau & Portofolio Crypto",
                        subtitle = "Harga live IDR/USD (CoinGecko · Indodax), modal beli & profit.",
                        actionLabel = "Buka",
                        onAction = onOpenCrypto
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Total Aset Crypto (${cryptoState.holdings.size} koin)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                if (cryptoState.hideBalance) "Rp ••••••" else formatRupiah(cryptoState.totalAssetIdr),
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val pnlUp = cryptoState.totalProfitIdr >= 0.0
                        if (cryptoState.totalCostIdr > 0.0) {
                            Text(
                                text = if (cryptoState.hideBalance) {
                                    "••••"
                                } else {
                                    "${formatSignedRupiah(cryptoState.totalProfitIdr)} (${formatSignedPct(cryptoState.totalProfitPct)})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (pnlUp) Emerald700 else Rose600
                            )
                        } else {
                            Text(
                                text = "${cryptoState.watchlist.size} watchlist ›",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    val previewRows = cryptoState.allCoins.take(3)
                    if (previewRows.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            previewRows.forEach { coin ->
                                val up = coin.change24hPct >= 0.0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .clickable(onClick = onOpenCrypto)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${coin.symbol} · ${coin.name}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (coin.lastPriceIdr > 0) formatRupiah(coin.lastPriceIdr) else "—",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = formatSignedPct(coin.change24hPct),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (up) Emerald700 else Rose600
                                    )
                                }
                            }
                        }
                    } else if (cryptoState.popularPreview.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            cryptoState.popularPreview.take(3).forEach { q ->
                                val up = q.change24hPct >= 0.0
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .clickable(onClick = onOpenCrypto)
                                        .padding(8.dp)
                                ) {
                                    Text(q.symbol, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        formatRupiah(q.priceIdr),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        formatSignedPct(q.change24hPct),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (up) Emerald700 else Rose600
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenCrypto,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Buka Pantau Crypto ›")
                    }
                }
            }

            // ---------- 2. Budget Bulanan ----------
            "budget" -> item(key = "budget-section") {
                MoneySectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "🧮 Budget Bulanan",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = budgetVm::prevMonth,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Bulan sebelumnya",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    monthLabel(budgetMonth),
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                IconButton(
                                    onClick = budgetVm::nextMonth,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Bulan berikutnya",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        WebSoftAddButton(label = "Budget", onClick = { showAddBudgetSheet = true })
                    }
                    Spacer(Modifier.height(12.dp))
                    if (budgets.isEmpty()) {
                        WebEmptyBlock(
                            emoji = "🧮",
                            text = "Belum ada budget untuk ${monthLabel(budgetMonth)}."
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            budgets.forEach { v ->
                                WebBudgetItemCard(view = v, onClick = { editBudgetTarget = v })
                            }
                        }
                    }
                    if (copyablePrev > 0) {
                        val prevLabel = monthLabel(addMonths(budgetMonth, -1))
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "📋 Ada $copyablePrev budget di $prevLabel yang belum ada di bulan ini.",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Card(
                                shape = CircleShape,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                onClick = budgetVm::copyFromLastMonth
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        "Salin",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                    if (budgets.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = onOpenBudget,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Kelola semua budget ›", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // ---------- 3. Goal Tabungan ----------
            "goal" -> item(key = "goal-section") {
                MoneySectionCard {
                    WebSectionHeader(
                        title = "🎯 Goal Tabungan",
                        subtitle = null,
                        actionLabel = "Goal",
                        onAction = { showAddGoalSheet = true }
                    )
                    Spacer(Modifier.height(12.dp))
                    if (sortedGoals.isEmpty()) {
                        WebEmptyBlock(
                            emoji = "🎯",
                            text = "Belum ada goal. Yuk mulai menabung untuk impianmu!"
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            sortedGoals.forEach { v ->
                                WebGoalCard(
                                    view = v,
                                    onEdit = { editGoalTarget = v.goal },
                                    onTabung = { tabungGoalTarget = v }
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = onOpenGoal,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Kelola semua goal ›", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // ---------- 4. Transaksi Berulang ----------
            "recurring" -> item(key = "recurring-section") {
                MoneySectionCard {
                    WebSectionHeader(
                        title = "🔁 Transaksi Berulang",
                        subtitle = "Dijalankan otomatis oleh aplikasi HP sesuai jadwal.",
                        actionLabel = "Jadwal",
                        onAction = { showAddRecSheet = true }
                    )
                    Spacer(Modifier.height(12.dp))
                    if (sortedRules.isEmpty()) {
                        WebEmptyBlock(
                            emoji = "🔁",
                            text = "Belum ada transaksi berulang. Cocok untuk gaji, langganan, dan tagihan."
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            sortedRules.forEach { rule ->
                                WebRecurringItemCard(
                                    rule = rule,
                                    onToggle = { enabled -> recurringVm.setEnabled(rule.id, enabled) },
                                    onClick = { editRecTarget = rule }
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = onOpenRecurring,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Kelola semua jadwal ›", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // ---------- 5. Amplop Resepsi (terpisah dari keuangan) ----------
            "envelope" -> item(key = "envelope-section") {
                MoneySectionCard {
                    WebSectionHeader(
                        title = "💌 Amplop Resepsi",
                        subtitle = "Catatan khusus nama, alamat & nominal amplop acara (tidak campur saldo utama).",
                        actionLabel = "Buka",
                        onAction = onOpenEnvelopes
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Amplop Masuk · Kasih Kado",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                formatRupiah(envelopeState.totalAllAmount),
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                                fontWeight = FontWeight.Black,
                                color = Emerald700
                            )
                        }
                        Text(
                            "${envelopeState.allItems.size} masuk · ${envelopeState.allGifts.size} kado ›",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
                }
            }
        }
    }

    if (showAddDebtSheet) {
        DebtFormDialog(
            initial = null,
            defaultType = debtTab,
            onDismiss = { showAddDebtSheet = false },
            onSave = { entity, recordTx ->
                debtVm.save(entity, recordTx)
                debtTab = entity.debtType
                showAddDebtSheet = false
            }
        )
    }

    editDebtTarget?.let { target ->
        DebtFormDialog(
            initial = target,
            defaultType = target.debtType,
            onDismiss = { editDebtTarget = null },
            onSave = { entity, _ ->
                debtVm.save(entity, recordInitialTransaction = false)
                editDebtTarget = null
            },
            onDelete = {
                debtVm.delete(target.id)
                editDebtTarget = null
            }
        )
    }

    payDebtTarget?.let { target ->
        PayDebtDialog(
            debt = target,
            onDismiss = { payDebtTarget = null },
            onConfirm = { amount, tanggal, akun, note, recordTx ->
                debtVm.recordPayment(target.id, amount, tanggal, akun, note, recordTx)
                payDebtTarget = null
            }
        )
    }

    historyDebtTarget?.let { target ->
        val liveDebt = debtState.items.find { it.id == target.id } ?: target
        val livePayments = debtState.paymentsByDebt[liveDebt.id].orEmpty()
        DebtHistoryBottomSheet(
            debt = liveDebt,
            payments = livePayments,
            onDismiss = { historyDebtTarget = null },
            onAddInstallment = {
                historyDebtTarget = null
                payDebtTarget = liveDebt
            },
            onDeletePayment = { paymentId -> debtVm.deletePayment(paymentId) }
        )
    }

    deleteDebtTarget?.let { target ->
        WebSheetDeleteConfirm(
            title = "Hapus catatan?",
            message = "Catatan ${target.debtType.label} dengan \"${target.personName}\" beserta riwayat cicilannya akan dihapus.",
            onDismiss = { deleteDebtTarget = null },
            onConfirm = {
                debtVm.delete(target.id)
                deleteDebtTarget = null
            }
        )
    }

    if (showAddBudgetSheet) {
        BudgetForm(
            initial = null,
            bulan = budgetMonth,
            existing = budgets.map { it.budget.kategori },
            onDismiss = { showAddBudgetSheet = false },
            onSave = { b ->
                budgetVm.upsert(b)
                showAddBudgetSheet = false
            }
        )
    }

    editBudgetTarget?.let { bv ->
        BudgetForm(
            initial = bv.budget,
            bulan = bv.budget.bulan,
            existing = emptyList(),
            spentAmount = bv.spent,
            onDismiss = { editBudgetTarget = null },
            onSave = { updated ->
                budgetVm.upsert(updated)
                editBudgetTarget = null
            },
            onDelete = {
                budgetVm.delete(bv.budget.id)
                editBudgetTarget = null
            }
        )
    }

    if (showAddGoalSheet) {
        GoalForm(
            initial = null,
            onDismiss = { showAddGoalSheet = false },
            onSave = { g ->
                goalVm.upsert(g)
                showAddGoalSheet = false
            }
        )
    }

    editGoalTarget?.let { g ->
        GoalForm(
            initial = g,
            onDismiss = { editGoalTarget = null },
            onSave = { updated ->
                goalVm.upsert(updated)
                editGoalTarget = null
            },
            onDelete = {
                goalVm.delete(g.id)
                editGoalTarget = null
            }
        )
    }

    tabungGoalTarget?.let { gv ->
        TabungDialog(
            view = gv,
            onDismiss = { tabungGoalTarget = null },
            onConfirm = { amt ->
                goalVm.tabung(gv.goal.id, amt)
                tabungGoalTarget = null
            }
        )
    }

    if (showAddRecSheet) {
        RecurringForm(
            initial = null,
            onDismiss = { showAddRecSheet = false },
            onSave = { r ->
                recurringVm.upsert(r)
                showAddRecSheet = false
            }
        )
    }

    editRecTarget?.let { r ->
        RecurringForm(
            initial = r,
            onDismiss = { editRecTarget = null },
            onSave = { updated ->
                recurringVm.upsert(updated)
                editRecTarget = null
            },
            onDelete = {
                recurringVm.delete(r.id)
                editRecTarget = null
            }
        )
    }

    if (showMoneyOrderSheet) {
        MoneyOrderBottomSheet(
            currentOrder = moneyOrder,
            currentHidden = hiddenMoneySections,
            isCloudConfigured = appSettings.isConfigured,
            onDismiss = { showMoneyOrderSheet = false },
            onSave = { newOrder, newHidden ->
                app.container.settingsRepository.setMoneyLayout(newOrder, newHidden)
                showMoneyOrderSheet = false
                val hiddenLabel = if (newHidden.isNotEmpty()) " (${newHidden.size} disembunyikan)" else ""
                scope.launch {
                    snackbar.showSnackbar(
                        if (appSettings.isConfigured) {
                            "Filter & tata letak Money disimpan$hiddenLabel & disinkronkan ✓"
                        } else {
                            "Filter & tata letak Money disimpan$hiddenLabel ✓"
                        }
                    )
                }
            }
        )
    }
}

@Composable
private fun HubHero(
    hiddenCount: Int = 0,
    onOpenLayout: () -> Unit,
    onOpenAiFinance: () -> Unit = {}
) {
    val statusBars = WindowInsets.statusBars.asPaddingValues()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .brandHeaderBackground(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
            .padding(top = statusBars.calculateTopPadding())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 18.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "👛 Money",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                    fontWeight = FontWeight.ExtraBold
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onOpenAiFinance,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = "AI Finance",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box(contentAlignment = Alignment.TopEnd) {
                        IconButton(
                            onClick = onOpenLayout,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.Tune,
                                contentDescription = "Filter & atur tata letak menu Money",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (hiddenCount > 0) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFDE047))
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Kelola hutang & cicilan, budget bulanan, goal tabungan, dan jadwal rutin.",
                color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

internal object MoneyDragMath {
    fun slotTop(index: Int, slotTops: Map<Int, Float>, fallbackStepPx: Float): Float =
        slotTops[index] ?: (index * fallbackStepPx)

    fun slotHeight(index: Int, slotHeights: Map<Int, Float>, fallbackHeightPx: Float): Float =
        slotHeights[index] ?: fallbackHeightPx

    fun hitTestSlotIndex(
        touchY: Float,
        count: Int,
        slotTops: Map<Int, Float>,
        slotHeights: Map<Int, Float>,
        fallbackStepPx: Float,
        fallbackHeightPx: Float
    ): Int {
        if (count <= 0) return -1
        for (i in 0 until count) {
            val top = slotTop(i, slotTops, fallbackStepPx)
            val bottom = top + slotHeight(i, slotHeights, fallbackHeightPx)
            if (touchY in top..bottom) return i
        }
        var bestIdx = 0
        var bestDist = Float.MAX_VALUE
        for (i in 0 until count) {
            val center = slotTop(i, slotTops, fallbackStepPx) + slotHeight(i, slotHeights, fallbackHeightPx) / 2f
            val dist = kotlin.math.abs(touchY - center)
            if (dist < bestDist) {
                bestDist = dist
                bestIdx = i
            }
        }
        return bestIdx
    }

    fun computeDragTargetIndex(
        draggedCenterY: Float,
        count: Int,
        slotTops: Map<Int, Float>,
        slotHeights: Map<Int, Float>,
        fallbackStepPx: Float,
        fallbackHeightPx: Float
    ): Int {
        if (count <= 1) return 0
        var bestIdx = 0
        var bestDist = Float.MAX_VALUE
        for (i in 0 until count) {
            val center = slotTop(i, slotTops, fallbackStepPx) + slotHeight(i, slotHeights, fallbackHeightPx) / 2f
            val dist = kotlin.math.abs(draggedCenterY - center)
            if (dist < bestDist) {
                bestDist = dist
                bestIdx = i
            }
        }
        return bestIdx.coerceIn(0, count - 1)
    }

    fun moveItem(list: List<String>, fromIndex: Int, toIndex: Int): List<String> {
        if (fromIndex == toIndex || fromIndex !in list.indices || toIndex !in list.indices) return list
        val next = list.toMutableList()
        val item = next.removeAt(fromIndex)
        next.add(toIndex, item)
        return next
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoneyOrderBottomSheet(
    currentOrder: List<String>,
    currentHidden: Set<String> = emptySet(),
    isCloudConfigured: Boolean,
    onDismiss: () -> Unit,
    onSave: (List<String>, List<String>) -> Unit
) {
    var draftOrder by remember(currentOrder) { mutableStateOf(normalizeMoneyOrder(currentOrder)) }
    var draftHidden by remember(currentHidden) { mutableStateOf(currentHidden.toSet()) }
    val latestDraftOrder by rememberUpdatedState(draftOrder)
    val metaMap = remember { MONEY_SECTION_META.associateBy { it.id } }
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val spacingPx = with(density) { 6.dp.toPx() }
    val defaultRowHeightPx = with(density) { 54.dp.toPx() }
    val fallbackStepPx = defaultRowHeightPx + spacingPx
    val slotTops = remember { mutableStateMapOf<Int, Float>() }
    val slotHeights = remember { mutableStateMapOf<Int, Float>() }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var pointerYInList by remember { mutableStateOf(0f) }
    var grabOffsetY by remember { mutableStateOf(0f) }
    var draggedItemHeightPx by remember { mutableStateOf(defaultRowHeightPx) }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { draggingId == null }
    )

    ModalBottomSheet(
        onDismissRequest = { if (draggingId == null) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(44.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Filter & Tata Letak Money",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Tutup",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState(), enabled = draggingId == null),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WebSheetNoteBanner(
                    emoji = if (isCloudConfigured) "☁️" else "💾",
                    text = if (isCloudConfigured) {
                        "Aktifkan/sembunyikan kartu yang tidak dipakai lewat sakelar, lalu tahan & geser untuk mengurutkan. Tersinkron ke Cloud."
                    } else {
                        "Aktifkan/sembunyikan kartu yang tidak dipakai lewat sakelar, lalu tahan & geser untuk mengurutkan."
                    }
                )

                val visibleCount = draftOrder.count { it !in draftHidden }
                WebSheetFieldLabel("Tampil $visibleCount/${draftOrder.size} Kartu · Tahan & Geser untuk Mengurutkan")
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { downOffset ->
                                    val list = latestDraftOrder
                                    val hitIdx = MoneyDragMath.hitTestSlotIndex(
                                        touchY = downOffset.y,
                                        count = list.size,
                                        slotTops = slotTops,
                                        slotHeights = slotHeights,
                                        fallbackStepPx = fallbackStepPx,
                                        fallbackHeightPx = defaultRowHeightPx
                                    )
                                    if (hitIdx in list.indices) {
                                        val top = MoneyDragMath.slotTop(hitIdx, slotTops, fallbackStepPx)
                                        val height = MoneyDragMath.slotHeight(hitIdx, slotHeights, defaultRowHeightPx)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        draggingId = list[hitIdx]
                                        pointerYInList = downOffset.y
                                        grabOffsetY = (downOffset.y - top).coerceIn(0f, height)
                                        draggedItemHeightPx = height
                                    }
                                },
                                onDragCancel = {
                                    draggingId = null
                                },
                                onDragEnd = {
                                    draggingId = null
                                },
                                onDrag = { change, _ ->
                                    val activeId = draggingId ?: return@detectDragGesturesAfterLongPress
                                    change.consume()
                                    val list = latestDraftOrder
                                    val curIdx = list.indexOf(activeId)
                                    if (curIdx !in list.indices) return@detectDragGesturesAfterLongPress

                                    val minTop = MoneyDragMath.slotTop(0, slotTops, fallbackStepPx) - 16f
                                    val lastIdx = list.lastIndex
                                    val maxTop = MoneyDragMath.slotTop(lastIdx, slotTops, fallbackStepPx) + 16f
                                    pointerYInList = change.position.y.coerceIn(
                                        minTop + grabOffsetY,
                                        maxTop + grabOffsetY
                                    )

                                    val draggedCenterY = (pointerYInList - grabOffsetY) + (draggedItemHeightPx / 2f)
                                    val targetIdx = MoneyDragMath.computeDragTargetIndex(
                                        draggedCenterY = draggedCenterY,
                                        count = list.size,
                                        slotTops = slotTops,
                                        slotHeights = slotHeights,
                                        fallbackStepPx = fallbackStepPx,
                                        fallbackHeightPx = defaultRowHeightPx
                                    )
                                    if (targetIdx != curIdx) {
                                        draftOrder = MoneyDragMath.moveItem(list, curIdx, targetIdx)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            )
                        }
                ) {
                    draftOrder.forEachIndexed { index, id ->
                        val meta = metaMap[id]
                        if (meta != null) {
                            val isDragging = draggingId == id
                            val slotTop = MoneyDragMath.slotTop(index, slotTops, fallbackStepPx)
                            val visualTranslationY = if (isDragging) {
                                (pointerYInList - grabOffsetY) - slotTop
                            } else {
                                0f
                            }
                            Card(
                                shape = RoundedCornerShape(15.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isDragging) {
                                        MaterialTheme.colorScheme.surface
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    }
                                ),
                                border = BorderStroke(
                                    width = if (isDragging) 1.5.dp else 1.dp,
                                    color = if (isDragging) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                    }
                                ),
                                elevation = CardDefaults.cardElevation(
                                    defaultElevation = if (isDragging) 8.dp else 0.dp
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isDragging) 2f else 0f)
                                    .onGloballyPositioned { coords ->
                                        slotTops[index] = coords.positionInParent().y
                                        if (coords.size.height > 0) {
                                            slotHeights[index] = coords.size.height.toFloat()
                                        }
                                    }
                                    .graphicsLayer {
                                        translationY = visualTranslationY
                                        scaleX = if (isDragging) 1.02f else 1f
                                        scaleY = if (isDragging) 1.02f else 1f
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isDragging) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.primaryContainer
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isDragging) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            }
                                        )
                                    }
                                    val isHidden = id in draftHidden
                                    val canHide = isHidden || draftOrder.count { it !in draftHidden } > 1
                                    Spacer(Modifier.width(10.dp))
                                    Text(meta.emoji, fontSize = 18.sp, modifier = Modifier.alpha(if (isHidden) 0.4f else 1f))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f).alpha(if (isHidden) 0.45f else 1f)) {
                                        Text(
                                            meta.title,
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            if (isHidden) "Disembunyikan" else meta.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Switch(
                                        checked = !isHidden,
                                        enabled = canHide && draggingId == null,
                                        onCheckedChange = { show ->
                                            draftHidden = if (show) {
                                                draftHidden - id
                                            } else if (draftOrder.count { it !in draftHidden } > 1) {
                                                draftHidden + id
                                            } else {
                                                draftHidden
                                            }
                                        },
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = 0.78f
                                            scaleY = 0.78f
                                        }
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Icon(
                                        Icons.Default.Menu,
                                        contentDescription = "Tahan lalu geser ${meta.title}",
                                        tint = if (isDragging) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (draggingId == null) {
                                draftOrder = DEFAULT_MONEY_ORDER
                                draftHidden = emptySet()
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Default", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            if (draggingId == null) onSave(draftOrder, draftHidden.toList())
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Text("Simpan", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MoneySectionCard(content: @Composable ColumnScopeContent.() -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            ColumnScopeContent(this).content()
        }
    }
}

private class ColumnScopeContent(private val scope: androidx.compose.foundation.layout.ColumnScope) :
    androidx.compose.foundation.layout.ColumnScope by scope

@Composable
private fun WebSectionHeader(
    title: String,
    subtitle: String?,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                fontWeight = FontWeight.ExtraBold
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        WebSoftAddButton(label = actionLabel, onClick = onAction)
    }
}

@Composable
private fun WebSoftAddButton(label: String, onClick: () -> Unit) {
    Card(
        shape = CircleShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(16.dp)
            )
            Text(
                label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WebEmptyBlock(emoji: String, text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 22.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(emoji, fontSize = 36.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WebDebtTile(
    title: String,
    amount: Double,
    sub: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f)),
        border = BorderStroke(1.5.dp, if (selected) accent else Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        onClick = onClick
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                formatRupiah(amount),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                sub,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.Bold,
                color = accent.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WebSegmentedDebtSwitch(
    selected: DebtType,
    onSelect: (DebtType) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf(
            DebtType.HUTANG to "Hutang Saya",
            DebtType.PIUTANG to "Hutang Orang"
        ).forEach { (type, label) ->
            val active = type == selected
            Card(
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                colors = CardDefaults.cardColors(
                    containerColor = if (active) MaterialTheme.colorScheme.surface else Color.Transparent
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = if (active) 1.dp else 0.dp),
                onClick = { onSelect(type) }
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                    fontWeight = FontWeight.Bold,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun WebPillFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit
) {
    Card(
        shape = CircleShape,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        onClick = onClick
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WebDebtCard(
    debt: DebtEntity,
    payments: List<DebtPaymentEntity>,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onHistory: () -> Unit,
    onPay: () -> Unit
) {
    val isHutang = debt.debtType == DebtType.HUTANG
    val accent = if (debt.settled || !isHutang) Emerald700 else Rose600
    val badgeBg: Color
    val badgeFg: Color
    val badgeLabel: String
    when {
        debt.settled -> {
            badgeBg = Emerald500.copy(alpha = 0.14f)
            badgeFg = Emerald700
            badgeLabel = "Lunas"
        }
        debt.isOverdue -> {
            badgeBg = Rose500.copy(alpha = 0.14f)
            badgeFg = Rose700
            badgeLabel = "Jatuh tempo lewat"
        }
        debt.paidAmount > 0 -> {
            badgeBg = Amber500.copy(alpha = 0.16f)
            badgeFg = Color(0xFFB45309)
            badgeLabel = "Dicicil ${debt.progress.roundToInt()}%"
        }
        else -> {
            badgeBg = MaterialTheme.colorScheme.surfaceVariant
            badgeFg = MaterialTheme.colorScheme.onSurfaceVariant
            badgeLabel = "Belum lunas"
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, null, tint = accent, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            debt.personName,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        WebStatusBadge(
                            text = badgeLabel,
                            bg = badgeBg,
                            fg = badgeFg,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        buildString {
                            append(formatTanggalReadable(debt.tanggal))
                            if (debt.dueDate.isNotBlank()) append(" · Tempo ${formatTanggalReadable(debt.dueDate)}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Hapus",
                        tint = Rose600,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        if (debt.settled) "Total" else if (isHutang) "Sisa hutang" else "Sisa piutang",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        formatRupiah(if (debt.settled) debt.amount else debt.remaining),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                }
                if (debt.paidAmount > 0 && !debt.settled) {
                    Text(
                        "Terbayar ${formatRupiah(debt.paidAmount)} / ${formatRupiah(debt.amount)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (debt.paidAmount > 0 || debt.settled) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (debt.progress.toFloat() / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(CircleShape),
                    color = if (debt.settled) Emerald500 else accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            if (payments.isNotEmpty()) {
                val latest = payments.first()
                Spacer(Modifier.height(6.dp))
                Text(
                    "${payments.size}x cicilan · Terakhir ${formatTanggalReadable(latest.tanggal)} (${formatRupiah(latest.amount)})",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (debt.catatan.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    debt.catatan,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onHistory,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    Icon(Icons.Default.History, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (payments.isEmpty()) "Riwayat" else "Riwayat (${payments.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                if (!debt.settled) {
                    Button(
                        onClick = onPay,
                        modifier = Modifier.weight(1.1f),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isHutang) Rose600 else Emerald700,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            if (isHutang) Icons.Default.Payments else Icons.Default.CheckCircle,
                            null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (isHutang) "Bayar / Cicil" else "Terima Cicilan",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WebBudgetItemCard(view: BudgetView, onClick: () -> Unit) {
    val cs = styleForCategory(view.budget.kategori)
    val statusColor: Color
    val badgeBg: Color
    val badgeFg: Color
    val badgeText: String
    when (view.status) {
        BudgetStatus.OVER -> {
            statusColor = Rose500
            badgeBg = Rose500.copy(alpha = 0.14f)
            badgeFg = Rose700
            badgeText = "Terlewati ${formatRupiah(-view.sisa)}"
        }
        BudgetStatus.WARNING -> {
            statusColor = Amber500
            badgeBg = Amber500.copy(alpha = 0.16f)
            badgeFg = Color(0xFFB45309)
            badgeText = "Hampir habis"
        }
        BudgetStatus.DISABLED -> {
            statusColor = Color(0xFFB9A3B4)
            badgeBg = MaterialTheme.colorScheme.surfaceVariant
            badgeFg = MaterialTheme.colorScheme.onSurfaceVariant
            badgeText = "Nonaktif"
        }
        BudgetStatus.NORMAL -> {
            statusColor = Emerald500
            badgeBg = Emerald500.copy(alpha = 0.14f)
            badgeFg = Emerald700
            badgeText = "Sisa ${formatRupiah(view.sisa)}"
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        onClick = onClick
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cs.background),
                    contentAlignment = Alignment.Center
                ) {
                    CategoryIcon(cs, tint = cs.tint, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    view.budget.kategori,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "${view.progress.roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = statusColor
                )
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (view.progress.toFloat() / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape),
                color = statusColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${formatRupiah(view.spent)} / ${formatRupiah(view.budget.limitAmount)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                WebStatusBadge(text = badgeText, bg = badgeBg, fg = badgeFg)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WebGoalCard(
    view: GoalView,
    onEdit: () -> Unit,
    onTabung: () -> Unit
) {
    val g = view.goal
    val disabled = !g.enabled
    val statusBadge: Triple<String, Color, Color> = when (view.status) {
        GoalStatus.DONE -> Triple("Tercapai 🎉", Emerald500.copy(alpha = 0.14f), Emerald700)
        GoalStatus.ON_TRACK -> Triple("On-track", Emerald500.copy(alpha = 0.14f), Emerald700)
        GoalStatus.BEHIND -> Triple("Behind", Amber500.copy(alpha = 0.16f), Color(0xFFB45309))
        GoalStatus.MANUAL -> Triple("Manual", Lavender600.copy(alpha = 0.14f), Lavender600)
        GoalStatus.OVERDUE -> Triple("Deadline lewat", Rose500.copy(alpha = 0.14f), Rose700)
    }
    val barBrush = if (view.status == GoalStatus.DONE) {
        Brush.horizontalGradient(listOf(Emerald500, Emerald500))
    } else {
        Brush.horizontalGradient(com.catalyst.ai.ui.theme.LocalBrandGradient.current)
    }
    val pctClamped = (view.progress.toFloat() / 100f).coerceIn(0f, 1f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (disabled) 0.6f else 1f),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (view.status == GoalStatus.DONE) "🏆" else "🎯", fontSize = 19.sp)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        g.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Akun: ${g.goalAkun.ifBlank { "-" }}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Ubah goal", modifier = Modifier.size(17.dp))
                }
            }

            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (pctClamped > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(pctClamped)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(barBrush)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.weight(1f)) {
                    Text(
                        formatRupiah(view.saldo),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        " / ${formatRupiah(g.targetAmount)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    "${"%.1f".format(view.progress)}%",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WebStatusBadge(statusBadge.first, statusBadge.second, statusBadge.third)
                if (g.deadline.isNotBlank()) {
                    WebStatusBadge(
                        "⏰ ${formatTanggalReadable(g.deadline)}",
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (view.status == GoalStatus.BEHIND) {
                    val gap = (view.requiredPerMonth - g.monthlyAllocation).coerceAtLeast(0.0)
                    WebStatusBadge(
                        "butuh +${formatRupiah(gap)}/bln",
                        Amber500.copy(alpha = 0.16f),
                        Color(0xFFB45309)
                    )
                }
                if (view.monthsRemaining > 0 && view.remaining > 0 && view.status != GoalStatus.OVERDUE) {
                    WebStatusBadge(
                        "${formatRupiah(view.requiredPerMonth)}/bln × ${view.monthsRemaining} bln",
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (g.autoDebit && g.monthlyAllocation > 0) {
                    WebStatusBadge(
                        "🔄 Auto ${formatRupiah(g.monthlyAllocation)}/bln dari ${g.sourceAkun.ifBlank { "Tunai" }}",
                        Lavender600.copy(alpha = 0.14f),
                        Lavender600
                    )
                }
                if (disabled) {
                    WebStatusBadge(
                        "Nonaktif",
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onTabung,
                enabled = !disabled,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                Icon(Icons.Default.Savings, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tabung", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun WebRecurringItemCard(
    rule: RecurringRuleEntity,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val isIncome = rule.tipe.equals("Pemasukan", true)
    val cs = styleForCategory(rule.kategori)
    val freqLabel = when (rule.frequency.uppercase()) {
        "DAILY" -> "Harian"
        "WEEKLY" -> "Mingguan"
        "MONTHLY" -> "Bulanan · tgl ${rule.dayOfMonth}"
        "YEARLY" -> "Tahunan · tgl ${rule.dayOfMonth}"
        else -> rule.frequency
    }
    val nextLabel = when {
        !rule.enabled -> "⏸️ Dijeda"
        rule.endDate != null && rule.endDate < todayIso() -> "Selesai"
        rule.nextRunDate.isNotBlank() -> "Berikutnya: ${formatTanggalReadable(rule.nextRunDate)}"
        else -> "Terjadwal"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (rule.enabled) 1f else 0.6f),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(cs.background),
                contentAlignment = Alignment.Center
            ) {
                CategoryIcon(cs, tint = cs.tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    rule.merchant.ifBlank { rule.kategori.ifBlank { "Transaksi berulang" } },
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "$freqLabel · ${rule.akun.ifBlank { "Tunai" }}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    nextLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${if (isIncome) "+" else "−"} ${formatRupiah(rule.jumlah)}",
                    color = if (isIncome) Emerald700 else Rose600,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Switch(
                    checked = rule.enabled,
                    onCheckedChange = onToggle
                )
            }
        }
    }
}

@Composable
private fun WebStatusBadge(
    text: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = FontWeight.ExtraBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
