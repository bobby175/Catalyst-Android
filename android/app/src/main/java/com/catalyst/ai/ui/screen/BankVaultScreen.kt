package com.catalyst.ai.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.SnackbarHost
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.data.BankDepositEntity
import com.catalyst.ai.data.BankPocketEntity
import com.catalyst.ai.ui.AccountLogoBadge
import com.catalyst.ai.ui.BankVaultUiState
import com.catalyst.ai.ui.BankVaultViewModel
import com.catalyst.ai.ui.DepositUiItem
import com.catalyst.ai.ui.PocketUiItem
import com.catalyst.ai.ui.VaultScheduleItem
import com.catalyst.ai.ui.theme.Amber500
import com.catalyst.ai.ui.theme.Berry600
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Lavender600
import com.catalyst.ai.ui.theme.Rose600
import com.catalyst.ai.ui.theme.brandHeaderBackground
import com.catalyst.ai.util.BankVaultCalculator
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.formatTanggalReadable
import com.catalyst.ai.util.todayIso
import java.util.Locale
import kotlin.math.roundToInt

private enum class VaultTab(val label: String) {
    POCKETS("Kantong"),
    DEPOSITS("Deposito"),
    SCHEDULE("Jadwal")
}

private val POCKET_EMOJI_OPTIONS = listOf("💳", "⚡", "🛡️", "💍", "💰", "🎯", "🏠", "✈️", "🎓", "🏥", "🎁")

@Composable
fun BankVaultScreen(
    vm: BankVaultViewModel,
    onBack: () -> Unit,
    onOpenHistory: (String) -> Unit = {}
) {
    val ui by vm.uiState.collectAsState()
    val message by vm.message.collectAsState()
    val busy by vm.busy.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(VaultTab.POCKETS) }
    var showBankMenu by remember { mutableStateOf(false) }

    var showAddPocket by remember { mutableStateOf(false) }
    var editPocketTarget by remember { mutableStateOf<BankPocketEntity?>(null) }
    var deletePocketTarget by remember { mutableStateOf<BankPocketEntity?>(null) }
    var claimInterestTarget by remember { mutableStateOf<PocketUiItem?>(null) }

    var showAddDeposit by remember { mutableStateOf(false) }
    var editDepositTarget by remember { mutableStateOf<BankDepositEntity?>(null) }
    var breakDepositTarget by remember { mutableStateOf<BankDepositEntity?>(null) }
    var deleteDepositTarget by remember { mutableStateOf<BankDepositEntity?>(null) }

    var showTransferSheet by remember { mutableStateOf(false) }
    var transferFromPrefill by remember { mutableStateOf("") }
    var adjustTarget by remember { mutableStateOf<Pair<String, Double>?>(null) }
    var showPickAdjustPocketSheet by remember { mutableStateOf(false) }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding()),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hero") {
                BankVaultHero(
                    ui = ui,
                    activeTab = activeTab,
                    showBankMenu = showBankMenu,
                    onToggleBankMenu = { showBankMenu = it },
                    onSelectBank = {
                        showBankMenu = false
                        vm.selectBank(it)
                    },
                    onBack = onBack,
                    onPrimaryAdd = {
                        if (activeTab == VaultTab.DEPOSITS) showAddDeposit = true else showAddPocket = true
                    }
                )
            }

            // Segmented Tabs: Kantong | Deposito | Jadwal
            item(key = "tabs") {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            VaultTab.entries.forEach { tab ->
                                val selected = tab == activeTab
                                val badge = when (tab) {
                                    VaultTab.POCKETS -> if (ui.pockets.isNotEmpty()) " (${ui.pockets.size})" else ""
                                    VaultTab.DEPOSITS -> if (ui.activeDeposits.isNotEmpty()) " (${ui.activeDeposits.size})" else ""
                                    VaultTab.SCHEDULE -> ""
                                }
                                Surface(
                                    onClick = { activeTab = tab },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                    shadowElevation = if (selected) 2.dp else 0.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "${tab.label}$badge",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions Row
            item(key = "quick-actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            transferFromPrefill = ui.selectedBank
                            showTransferSheet = true
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.SwapHoriz, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pindah Kantong", maxLines = 1, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { showAddDeposit = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Lavender600)
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Buat Deposito", maxLines = 1, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            when {
                                ui.pockets.isEmpty() -> adjustTarget = ui.selectedBank to ui.liquidBalance
                                ui.pockets.size == 1 -> {
                                    val only = ui.pockets.first()
                                    adjustTarget = only.accountName to only.balance
                                }
                                else -> showPickAdjustPocketSheet = true
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Tune, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sesuaikan", maxLines = 1, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { onOpenHistory(ui.selectedBank) },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Text("Riwayat", maxLines = 1, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            when (activeTab) {
                VaultTab.POCKETS -> {
                    // 1-Tap Preset Banner untuk Krom Bank jika belum ada kantong
                    if (ui.selectedBank.equals("Krom Bank", ignoreCase = true) && ui.pockets.isEmpty()) {
                        item(key = "krom-preset") {
                            KromPresetBanner(
                                busy = busy,
                                onInstall = vm::installKromPresets
                            )
                        }
                    }

                    if (ui.pockets.isEmpty()) {
                        item(key = "pockets-empty") {
                            EmptyVaultCard(
                                emoji = "🏦",
                                title = "Belum ada kantong di ${ui.selectedBank}",
                                subtitle = "Pisahkan saldo Utama, Extra Cashback, Dana Darurat, atau Tabungan Nikah dengan auto-debit & bunga bulanan tgl 28.",
                                actionLabel = "+ Tambah Kantong Pertama",
                                onAction = { showAddPocket = true }
                            )
                        }
                    } else {
                        items(ui.pockets, key = { it.pocket.id }) { item ->
                            PocketItemCard(
                                item = item,
                                hideBalance = ui.hideBalance,
                                onTransfer = {
                                    transferFromPrefill = item.accountName
                                    showTransferSheet = true
                                },
                                onAdjust = {
                                    adjustTarget = item.accountName to item.balance
                                },
                                onEdit = { editPocketTarget = item.pocket },
                                onDelete = { deletePocketTarget = item.pocket },
                                onClaimInterest = { claimInterestTarget = item }
                            )
                        }
                        item(key = "add-pocket-btn") {
                            Box(Modifier.padding(horizontal = 16.dp)) {
                                OutlinedButton(
                                    onClick = { showAddPocket = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tambah Kantong Baru di ${ui.selectedBank}", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                VaultTab.DEPOSITS -> {
                    if (ui.activeDeposits.isEmpty()) {
                        item(key = "dep-empty") {
                            EmptyVaultCard(
                                emoji = "🔒",
                                title = "Belum ada deposito aktif di ${ui.selectedBank}",
                                subtitle = "Kunci dana dengan tenor 14 hari – 12 bulan, hitung bunga otomatis dipotong pajak 20%, dukung Cair, ARO, & ARO+.",
                                actionLabel = "+ Buat Deposito Baru",
                                onAction = { showAddDeposit = true }
                            )
                        }
                    } else {
                        items(ui.activeDeposits, key = { it.deposit.id }) { item ->
                            DepositItemCard(
                                item = item,
                                hideBalance = ui.hideBalance,
                                onEdit = { editDepositTarget = item.deposit },
                                onBreakEarly = { breakDepositTarget = item.deposit },
                                onMatureNow = { vm.matureDepositNow(item.deposit.id) },
                                onDelete = { deleteDepositTarget = item.deposit }
                            )
                        }
                    }

                    if (ui.historyDeposits.isNotEmpty()) {
                        item(key = "dep-hist-hdr") {
                            Text(
                                "Riwayat Deposito Selesai (${ui.historyDeposits.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
                            )
                        }
                        items(ui.historyDeposits, key = { "hist_${it.deposit.id}" }) { item ->
                            DepositHistoryCard(
                                item = item,
                                hideBalance = ui.hideBalance,
                                onDelete = { deleteDepositTarget = item.deposit }
                            )
                        }
                    }
                }

                VaultTab.SCHEDULE -> {
                    item(key = "run-due-banner") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Otomatisasi Bulanan",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        "Auto-debit, bunga tgl 28 (pajak 20%), & jatuh tempo deposito diproses otomatis tiap hari.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Button(
                                    onClick = vm::runDueJobsNow,
                                    enabled = !busy,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Cek", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (ui.scheduleItems.isEmpty()) {
                        item(key = "sched-empty") {
                            EmptyVaultCard(
                                emoji = "📅",
                                title = "Belum ada jadwal otomatis",
                                subtitle = "Aktifkan Auto-Debit pada kantong, atur bunga tgl 28, atau buka deposito agar jadwal muncul di sini.",
                                actionLabel = "+ Tambah Kantong",
                                onAction = { showAddPocket = true }
                            )
                        }
                    } else {
                        items(ui.scheduleItems, key = { it.id }) { s ->
                            ScheduleRowCard(item = s, hideBalance = ui.hideBalance)
                        }
                    }
                }
            }
        }
    }

    // ---------- Sheets & Dialogs ----------

    if (showPickAdjustPocketSheet && ui.pockets.isNotEmpty()) {
        PickPocketToAdjustSheet(
            bankName = ui.selectedBank,
            pockets = ui.pockets,
            hideBalance = ui.hideBalance,
            onDismiss = { showPickAdjustPocketSheet = false },
            onSelectPocket = { item ->
                showPickAdjustPocketSheet = false
                adjustTarget = item.accountName to item.balance
            }
        )
    }

    adjustTarget?.let { (accName, curBal) ->
        AdjustWalletBalanceDialog(
            accountName = accName,
            currentBalance = curBal,
            onDismiss = { adjustTarget = null },
            onConfirm = { targetBal, note ->
                vm.adjustAccountBalance(accName, curBal, targetBal, note)
                adjustTarget = null
            }
        )
    }

    if (showAddPocket || editPocketTarget != null) {
        val editing = editPocketTarget
        val editingUiItem = remember(editing, ui.pockets) {
            editing?.let { e -> ui.pockets.firstOrNull { it.pocket.id == e.id } }
        }
        val sourceOptions = remember(ui.selectedBank, ui.pockets) {
            (listOf(ui.selectedBank) + ui.pockets.map { it.accountName }).distinct()
        }
        PocketFormSheet(
            bankName = ui.selectedBank,
            initial = editing,
            currentBalance = editingUiItem?.balance,
            onAdjustBalance = editingUiItem?.let { targetItem ->
                {
                    editPocketTarget = null
                    adjustTarget = targetItem.accountName to targetItem.balance
                }
            },
            sourceAccounts = sourceOptions,
            onDismiss = {
                showAddPocket = false
                editPocketTarget = null
            },
            onSave = { pocket ->
                vm.savePocket(pocket)
                showAddPocket = false
                editPocketTarget = null
            },
            onDelete = editing?.let { target ->
                {
                    editPocketTarget = null
                    deletePocketTarget = target
                }
            }
        )
    }

    if (showAddDeposit || editDepositTarget != null) {
        val editing = editDepositTarget
        val sourceOptions = remember(ui.selectedBank, ui.pockets) {
            (listOf(ui.selectedBank) + ui.pockets.map { it.accountName }).distinct()
        }
        DepositFormSheet(
            bankName = ui.selectedBank,
            initial = editing,
            sourceAccounts = sourceOptions,
            onDismiss = {
                showAddDeposit = false
                editDepositTarget = null
            },
            onSaveNew = { dep, deduct ->
                vm.openDeposit(dep, deduct)
                showAddDeposit = false
                activeTab = VaultTab.DEPOSITS
            },
            onSaveEdit = { dep ->
                vm.updateDeposit(dep)
                editDepositTarget = null
            },
            onDelete = editing?.let { target ->
                {
                    editDepositTarget = null
                    deleteDepositTarget = target
                }
            }
        )
    }

    if (showTransferSheet) {
        val accountOptions = remember(ui.selectedBank, ui.pockets) {
            val base = ui.pockets.map { it.accountName to it.balance }
            if (base.isEmpty()) listOf(ui.selectedBank to ui.liquidBalance) else base
        }
        InterPocketTransferSheet(
            accounts = accountOptions,
            initialFrom = transferFromPrefill.ifBlank { ui.selectedBank },
            onDismiss = { showTransferSheet = false },
            onSubmit = { from, to, amount, note ->
                vm.transferBetweenPockets(from, to, amount, note)
                showTransferSheet = false
            }
        )
    }

    claimInterestTarget?.let { target ->
        ClaimInterestDialog(
            item = target,
            onDismiss = { claimInterestTarget = null },
            onConfirm = { amount ->
                vm.claimPocketInterest(target.pocket.id, overrideNet = amount)
                claimInterestTarget = null
            }
        )
    }

    breakDepositTarget?.let { target ->
        EarlyBreakDepositDialog(
            deposit = target,
            onDismiss = { breakDepositTarget = null },
            onConfirm = { netInt ->
                vm.breakDepositEarly(target.id, netInt)
                breakDepositTarget = null
            }
        )
    }

    deletePocketTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deletePocketTarget = null },
            title = { Text("Hapus kantong \"${target.name}\"?") },
            text = { Text("Pengaturan bunga & auto-debit kantong ini akan dihapus. Riwayat transaksi sebelumnya tetap aman.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deletePocket(target.id)
                        deletePocketTarget = null
                    }
                ) { Text("Hapus", color = Rose600, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deletePocketTarget = null }) { Text("Batal") }
            }
        )
    }

    deleteDepositTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteDepositTarget = null },
            title = { Text("Hapus deposito \"${target.title}\"?") },
            text = { Text("Catatan deposito akan dihapus. Jika ingin mengembalikan pokok ke rekening utama, gunakan tombol Cairkan Awal.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deleteDeposit(target.id)
                        deleteDepositTarget = null
                    }
                ) { Text("Hapus", color = Rose600, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteDepositTarget = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun BankVaultHero(
    ui: BankVaultUiState,
    activeTab: VaultTab,
    showBankMenu: Boolean,
    onToggleBankMenu: (Boolean) -> Unit,
    onSelectBank: (String) -> Unit,
    onBack: () -> Unit,
    onPrimaryAdd: () -> Unit
) {
    val statusBars = WindowInsets.statusBars.asPaddingValues()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .brandHeaderBackground(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .padding(top = statusBars.calculateTopPadding() + 6.dp)
            .padding(horizontal = 18.dp)
            .padding(bottom = 18.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            // Top bar: Back + Bank Picker + Add Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable { onToggleBankMenu(true) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AccountLogoBadge(accountName = ui.selectedBank, size = 24.dp, cornerRadius = 7.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = ui.selectedBank,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Pilih bank",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showBankMenu,
                        onDismissRequest = { onToggleBankMenu(false) }
                    ) {
                        ui.availableBanks.forEach { bank ->
                            val meta = ui.bankSummaries.firstOrNull { it.bankName.equals(bank, ignoreCase = true) }
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            bank,
                                            fontWeight = if (bank.equals(ui.selectedBank, true)) FontWeight.Bold else FontWeight.Normal
                                        )
                                        if (meta != null) {
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                "(${meta.pocketCount}K · ${meta.activeDepositCount}D)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                },
                                onClick = { onSelectBank(bank) }
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = onPrimaryAdd,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.22f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            if (activeTab == VaultTab.DEPOSITS) "Deposito" else "Kantong",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "Total Aset di ${ui.selectedBank}",
                color = Color.White.copy(alpha = 0.88f),
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(Modifier.height(2.dp))
            Text(
                if (ui.hideBalance) "Rp ••••••" else formatRupiah(ui.totalBalance),
                color = Color.White,
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp, lineHeight = 35.sp),
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroVaultSubPill(
                    label = "Likuid (Kantong)",
                    value = if (ui.hideBalance) "••••" else formatRupiah(ui.liquidBalance),
                    modifier = Modifier.weight(1f)
                )
                HeroVaultSubPill(
                    label = "Terkunci (Deposito)",
                    value = if (ui.hideBalance) "••••" else formatRupiah(ui.lockedBalance),
                    modifier = Modifier.weight(1f)
                )
            }

            if (ui.estimatedMonthlyInterestNet > 0.0 || ui.pockets.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x33FDE68A))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFFEF08A),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (ui.hideBalance) {
                            "Est. Bunga Kantong (Tgl 28): ••••"
                        } else {
                            "Est. Bunga Kantong (Tgl 28): +${formatRupiah(ui.estimatedMonthlyInterestNet)} bersih/bln"
                        },
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroVaultSubPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(
            label,
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun KromPresetBanner(
    busy: Boolean,
    onInstall: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "✨ Preset 4 Kantong Krom Bank",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Langsung pasang 4 kantong: Utama (6%), Extra Cashback QRIS (20% + auto-routing), Emergency (6,25% · Auto-debit Rp 150 rb/bln), dan Tabungan Nikah (6,25% · Auto-topup Rp 3 jt/bln). Bunga dibagi tiap tgl 28 (pajak 20%).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onInstall,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pasang 4 Kantong Krom Bank (1 Klik)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PocketItemCard(
    item: PocketUiItem,
    hideBalance: Boolean,
    onTransfer: () -> Unit,
    onAdjust: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClaimInterest: () -> Unit
) {
    val p = item.pocket
    val isExtra = p.pocketType == BankPocketEntity.TYPE_EXTRA
    val isMain = p.pocketType == BankPocketEntity.TYPE_MAIN
    val rateBg = when {
        isExtra -> Color(0xFFFEF3C7)
        isMain -> MaterialTheme.colorScheme.primaryContainer
        else -> Color(0xFFDCFCE7)
    }
    val rateFg = when {
        isExtra -> Color(0xFFB45309)
        isMain -> MaterialTheme.colorScheme.primary
        else -> Emerald700
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isExtra) Amber500.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        onClick = onEdit
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(rateBg.copy(alpha = 0.75f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(p.icon.ifBlank { "💰" }, fontSize = 20.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = p.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(rateBg)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${formatRateShort(p.interestRatePa)}%/thn",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = rateFg
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    val subLabel = when {
                        isMain -> "Transaksi harian · Pajak ${p.taxRate.toInt()}% · Tgl ${p.payoutDay}"
                        p.autoRouteCashback -> "⚡ Cashback QRIS MacroDroid otomatis · Tgl ${p.payoutDay}"
                        else -> "Kantong Custom · Pajak ${p.taxRate.toInt()}% · Tgl ${p.payoutDay}"
                    }
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onAdjust)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (hideBalance) "Rp ••••••" else formatRupiah(item.balance),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (item.balance < 0) Rose600 else MaterialTheme.colorScheme.onSurface
                    )
                    if (item.estimatedMonthlyInterest.net > 0.0) {
                        Text(
                            text = if (hideBalance) "+••••" else "+${formatRupiah(item.estimatedMonthlyInterest.net)}/bln",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Emerald700
                        )
                    }
                }
            }

            if (p.autoTransferEnabled && p.autoTransferAmount > 0.0) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🔁 Auto-debit ${formatRupiah(p.autoTransferAmount)}/bln · Tgl ${p.autoTransferDay}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (p.targetAmount > 0.0) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Target ${if (hideBalance) "••••" else formatRupiah(p.targetAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${(item.targetProgress * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { item.targetProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            if (item.dueInterestBreakdown != null) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onClaimInterest,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald700),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Klaim Bunga Tgl ${p.payoutDay} (+${formatRupiah(item.dueInterestBreakdown.net)})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onTransfer,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.SwapHoriz, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pindah", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onAdjust,
                    modifier = Modifier.weight(1.15f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Tune, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sesuaikan", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Atur", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Rose600, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}

@Composable
private fun DepositItemCard(
    item: DepositUiItem,
    hideBalance: Boolean,
    onEdit: () -> Unit,
    onBreakEarly: () -> Unit,
    onMatureNow: () -> Unit,
    onDelete: () -> Unit
) {
    val d = item.deposit
    val y = item.yield
    val modeLabel = when (d.rolloverMode) {
        BankDepositEntity.MODE_ARO -> "ARO"
        BankDepositEntity.MODE_ARO_PLUS -> "ARO+"
        else -> "Cair"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Lavender600.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Lavender600.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🔒", fontSize = 18.sp)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        d.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${d.tenorLabel} · ${formatRateShort(d.interestRatePa)}% p.a. (Pajak ${d.taxRate.toInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Lavender600.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        modeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Lavender600
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Pokok Deposito", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (hideBalance) "Rp ••••••" else formatRupiah(d.principal),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Est. Bunga Bersih", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (hideBalance) "+••••" else "+${formatRupiah(y.netInterest)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Emerald700
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { y.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = Lavender600,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(Modifier.height(5.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    if (item.isDue) "⏰ Sudah jatuh tempo!" else "Sisa ${y.daysRemaining} hari",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (item.isDue) Emerald700 else MaterialTheme.colorScheme.primary
                )
                Text(
                    "Jatuh tempo ${formatTanggalReadable(d.maturityDate)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (item.isDue) {
                    Button(
                        onClick = onMatureNow,
                        modifier = Modifier.weight(1.3f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald700),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("Proses Jatuh Tempo", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(
                        onClick = onBreakEarly,
                        modifier = Modifier.weight(1.2f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("Cairkan Awal", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = Rose600)
                    }
                }
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(0.9f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text("Ubah", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Rose600, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}

@Composable
private fun DepositHistoryCard(
    item: DepositUiItem,
    hideBalance: Boolean,
    onDelete: () -> Unit
) {
    val d = item.deposit
    val isMatured = d.status == BankDepositEntity.STATUS_MATURED
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "${d.title} (${if (isMatured) "Cair Jatuh Tempo" else "Cair Awal"})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Pokok ${if (hideBalance) "••••" else formatRupiah(d.principal)} · Total bunga +${if (hideBalance) "••••" else formatRupiah(d.earnedInterestNet)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun ScheduleRowCard(
    item: VaultScheduleItem,
    hideBalance: Boolean
) {
    val badgeBg = when (item.kind) {
        "INTEREST" -> Color(0xFFDCFCE7)
        "DEPOSIT" -> Lavender600.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val badgeFg = when (item.kind) {
        "INTEREST" -> Emerald700
        "DEPOSIT" -> Lavender600
        else -> MaterialTheme.colorScheme.primary
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    item.badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeFg
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                if (hideBalance) "••••" else item.amountText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (item.isPositive) Emerald700 else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EmptyVaultCard(
    emoji: String,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 34.sp)
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            Button(onClick = onAction, shape = RoundedCornerShape(14.dp)) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickPocketToAdjustSheet(
    bankName: String,
    pockets: List<PocketUiItem>,
    hideBalance: Boolean,
    onDismiss: () -> Unit,
    onSelectPocket: (PocketUiItem) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Sesuaikan Saldo Kantong",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "Pilih kantong $bankName yang ingin disesuaikan saldonya.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            pockets.forEach { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    onClick = { onSelectPocket(item) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.pocket.icon.ifBlank { "💰" }, fontSize = 20.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                item.pocket.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                item.accountName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            if (hideBalance) "Rp ••••••" else formatRupiah(item.balance),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

// ---------- Form Sheet: Tambah / Edit Kantong ----------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PocketFormSheet(
    bankName: String,
    initial: BankPocketEntity?,
    currentBalance: Double? = null,
    onAdjustBalance: (() -> Unit)? = null,
    sourceAccounts: List<String>,
    onDismiss: () -> Unit,
    onSave: (BankPocketEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    var pocketType by remember { mutableStateOf(initial?.pocketType ?: BankPocketEntity.TYPE_CUSTOM) }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var icon by remember { mutableStateOf(initial?.icon ?: "💰") }
    var rateStr by remember { mutableStateOf(initial?.interestRatePa?.let { formatRateShort(it) } ?: "6.25") }
    var taxStr by remember { mutableStateOf(initial?.taxRate?.let { formatRateShort(it) } ?: "20") }
    var payoutDayStr by remember { mutableStateOf((initial?.payoutDay ?: 28).toString()) }
    var autoPostInterest by remember { mutableStateOf(initial?.autoPostInterest ?: true) }
    var autoRouteCashback by remember { mutableStateOf(initial?.autoRouteCashback ?: false) }

    var autoTransferEnabled by remember { mutableStateOf(initial?.autoTransferEnabled ?: false) }
    var autoAmountStr by remember { mutableStateOf(initial?.autoTransferAmount?.takeIf { it > 0 }?.toLong()?.toString() ?: "") }
    var autoDayStr by remember { mutableStateOf((initial?.autoTransferDay ?: 1).toString()) }
    var sourceAccount by remember { mutableStateOf(initial?.autoTransferSourceAccount?.ifBlank { bankName } ?: bankName) }
    var targetStr by remember { mutableStateOf(initial?.targetAmount?.takeIf { it > 0 }?.toLong()?.toString() ?: "") }
    var showSourceMenu by remember { mutableStateOf(false) }

    val rateVal = rateStr.replace(",", ".").toDoubleOrNull() ?: 0.0
    val taxVal = taxStr.replace(",", ".").toDoubleOrNull() ?: 20.0
    val samplePrincipal = autoAmountStr.filter { it.isDigit() }.toDoubleOrNull()?.takeIf { it > 0 }
        ?: targetStr.filter { it.isDigit() }.toDoubleOrNull()?.takeIf { it > 0 }
        ?: 10_000_000.0
    val sim = remember(samplePrincipal, rateVal, taxVal) {
        BankVaultCalculator.estimateMonthlyInterest(samplePrincipal, rateVal, taxVal, 30)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (initial == null) "Tambah Kantong · $bankName" else "Edit Kantong",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Rose600)
                    }
                }
            }

            if (initial != null && currentBalance != null && onAdjustBalance != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Saldo Kantong Saat Ini",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                            Text(
                                formatRupiah(currentBalance),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        OutlinedButton(
                            onClick = onAdjustBalance,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Tune, null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sesuaikan Saldo", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Preset Tipe Cepat
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PresetChip("💳 Utama (6%)", pocketType == BankPocketEntity.TYPE_MAIN) {
                    pocketType = BankPocketEntity.TYPE_MAIN
                    if (name.isBlank()) name = "Utama"
                    icon = "💳"
                    rateStr = "6"
                    autoRouteCashback = false
                }
                PresetChip("⚡ Extra QRIS (20%)", pocketType == BankPocketEntity.TYPE_EXTRA) {
                    pocketType = BankPocketEntity.TYPE_EXTRA
                    if (name.isBlank() || name == "Utama") name = "Extra"
                    icon = "⚡"
                    rateStr = "20"
                    autoRouteCashback = true
                }
                PresetChip("🎯 Custom (6,25%)", pocketType == BankPocketEntity.TYPE_CUSTOM) {
                    pocketType = BankPocketEntity.TYPE_CUSTOM
                    if (name == "Utama" || name == "Extra") name = ""
                    if (icon == "💳" || icon == "⚡") icon = "🛡️"
                    rateStr = "6.25"
                    autoRouteCashback = false
                }
            }

            // Emoji Picker
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(POCKET_EMOJI_OPTIONS) { emoji ->
                    Surface(
                        onClick = { icon = emoji },
                        shape = RoundedCornerShape(10.dp),
                        color = if (icon == emoji) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (icon == emoji) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Text(emoji, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nama Kantong (mis. Emergency, Tabungan Nikah)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = rateStr,
                    onValueChange = { rateStr = it },
                    label = { Text("Bunga %/thn") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = taxStr,
                    onValueChange = { taxStr = it },
                    label = { Text("Pajak %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.85f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = payoutDayStr,
                    onValueChange = { payoutDayStr = it.filter(Char::isDigit).take(2) },
                    label = { Text("Tgl Bagi") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // Live Simulator
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text(
                        "✨ Simulasi Bunga 30 Hari (mis. saldo ${formatRupiah(samplePrincipal)})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald700
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Kotor ${formatRupiah(sim.gross)} − Pajak ${taxVal.toInt()}% (${formatRupiah(sim.tax)}) = Bersih +${formatRupiah(sim.net)}/bln",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF065F46)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Catat Bunga Otomatis (Tgl ${payoutDayStr.toIntOrNull()?.coerceIn(1, 28) ?: 28})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text("Matikan jika ingin klaim & sesuaikan nominal bunga manual", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = autoPostInterest, onCheckedChange = { autoPostInterest = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("⚡ Auto-Route Cashback QRIS (MacroDroid)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text("Notifikasi cashback dari $bankName otomatis masuk kantong ini", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = autoRouteCashback, onCheckedChange = { autoRouteCashback = it })
            }

            if (pocketType != BankPocketEntity.TYPE_MAIN) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("🔁 Auto-Debit / Auto-Topup Bulanan", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Pindah otomatis dari Kantong Utama tiap bulan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = autoTransferEnabled, onCheckedChange = { autoTransferEnabled = it })
                }

                if (autoTransferEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = autoAmountStr,
                            onValueChange = { autoAmountStr = it.filter(Char::isDigit) },
                            label = { Text("Nominal / bln (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1.4f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = autoDayStr,
                            onValueChange = { autoDayStr = it.filter(Char::isDigit).take(2) },
                            label = { Text("Tgl (1-28)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    Box {
                        OutlinedButton(
                            onClick = { showSourceMenu = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Sumber Dana: $sourceAccount", modifier = Modifier.weight(1f))
                            Icon(Icons.Default.KeyboardArrowDown, null)
                        }
                        DropdownMenu(expanded = showSourceMenu, onDismissRequest = { showSourceMenu = false }) {
                            sourceAccounts.forEach { acc ->
                                DropdownMenuItem(
                                    text = { Text(acc) },
                                    onClick = {
                                        sourceAccount = acc
                                        showSourceMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = targetStr,
                    onValueChange = { targetStr = it.filter(Char::isDigit) },
                    label = { Text("Target Tabungan Opsional (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            Button(
                onClick = {
                    val entity = (initial ?: BankPocketEntity(bankName = bankName, name = name.trim())).copy(
                        bankName = bankName,
                        name = name.trim(),
                        pocketType = pocketType,
                        icon = icon,
                        interestRatePa = rateVal.coerceAtLeast(0.0),
                        taxRate = taxVal.coerceIn(0.0, 100.0),
                        payoutDay = (payoutDayStr.toIntOrNull() ?: 28).coerceIn(1, 28),
                        autoPostInterest = autoPostInterest,
                        autoTransferEnabled = pocketType != BankPocketEntity.TYPE_MAIN && autoTransferEnabled,
                        autoTransferAmount = autoAmountStr.filter(Char::isDigit).toDoubleOrNull() ?: 0.0,
                        autoTransferDay = (autoDayStr.toIntOrNull() ?: 1).coerceIn(1, 28),
                        autoTransferSourceAccount = sourceAccount.ifBlank { bankName },
                        targetAmount = targetStr.filter(Char::isDigit).toDoubleOrNull() ?: 0.0,
                        autoRouteCashback = autoRouteCashback
                    )
                    onSave(entity)
                },
                enabled = name.trim().isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(if (initial == null) "Simpan Kantong" else "Perbarui Kantong", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ---------- Form Sheet: Buat / Edit Deposito ----------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DepositFormSheet(
    bankName: String,
    initial: BankDepositEntity?,
    sourceAccounts: List<String>,
    onDismiss: () -> Unit,
    onSaveNew: (BankDepositEntity, Boolean) -> Unit,
    onSaveEdit: (BankDepositEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    val isNew = initial == null
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var principalStr by remember { mutableStateOf(initial?.principal?.toLong()?.toString() ?: "") }
    var tenorDays by remember { mutableIntStateOf(initial?.tenorDays ?: 90) }
    var tenorLabel by remember { mutableStateOf(initial?.tenorLabel ?: "3 Bulan") }
    var rateStr by remember { mutableStateOf(initial?.interestRatePa?.let { formatRateShort(it) } ?: "8.25") }
    var taxStr by remember { mutableStateOf(initial?.taxRate?.let { formatRateShort(it) } ?: "20") }
    var startDate by remember { mutableStateOf(initial?.startDate ?: todayIso()) }
    var rolloverMode by remember { mutableStateOf(initial?.rolloverMode ?: BankDepositEntity.MODE_LIQUIDATE) }
    var sourceAccount by remember { mutableStateOf(initial?.sourceAccount?.ifBlank { bankName } ?: bankName) }
    var deductFromSource by remember { mutableStateOf(true) }
    var showSourceMenu by remember { mutableStateOf(false) }

    val principalVal = principalStr.filter(Char::isDigit).toDoubleOrNull() ?: 0.0
    val rateVal = rateStr.replace(",", ".").toDoubleOrNull() ?: 0.0
    val taxVal = taxStr.replace(",", ".").toDoubleOrNull() ?: 20.0
    val maturityIso = remember(startDate, tenorDays) {
        BankVaultCalculator.computeMaturityDate(startDate, tenorDays)
    }
    val yield = remember(principalVal, rateVal, taxVal, tenorDays, startDate, maturityIso) {
        BankVaultCalculator.calculateDepositYield(
            principal = principalVal,
            interestRatePa = rateVal,
            taxRate = taxVal,
            tenorDays = tenorDays,
            startDate = startDate,
            maturityDate = maturityIso
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (isNew) "🔒 Buat Deposito · $bankName" else "Edit Deposito",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Rose600)
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Judul Deposito (mis. Dana Nikah 3 Bln)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = principalStr,
                onValueChange = { principalStr = it.filter(Char::isDigit) },
                label = { Text("Nominal Pokok (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                enabled = isNew,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Text("Pilih Tenor", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val tenors = listOf(14 to "14 Hari", 30 to "1 Bulan", 90 to "3 Bulan", 180 to "6 Bulan", 365 to "12 Bulan")
                tenors.forEach { (days, lbl) ->
                    PresetChip(lbl, tenorDays == days) {
                        if (isNew) {
                            tenorDays = days
                            tenorLabel = lbl
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = rateStr,
                    onValueChange = { rateStr = it },
                    label = { Text("Bunga %/thn") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = taxStr,
                    onValueChange = { taxStr = it },
                    label = { Text("Pajak %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.85f),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            if (isNew) {
                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it.take(10) },
                    label = { Text("Tanggal Mulai (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Box {
                    OutlinedButton(
                        onClick = { showSourceMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Rekening Sumber & Cair: $sourceAccount", modifier = Modifier.weight(1f))
                        Icon(Icons.Default.KeyboardArrowDown, null)
                    }
                    DropdownMenu(expanded = showSourceMenu, onDismissRequest = { showSourceMenu = false }) {
                        sourceAccounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text(acc) },
                                onClick = {
                                    sourceAccount = acc
                                    showSourceMenu = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().clickable { deductFromSource = !deductFromSource },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = deductFromSource, onCheckedChange = { deductFromSource = it })
                    Text(
                        "Pindahkan pokok dari $sourceAccount (agar tidak double-count saldo)",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Text("Saat Jatuh Tempo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PresetChip("Cair ke Utama", rolloverMode == BankDepositEntity.MODE_LIQUIDATE) {
                    rolloverMode = BankDepositEntity.MODE_LIQUIDATE
                }
                PresetChip("ARO (Pokok)", rolloverMode == BankDepositEntity.MODE_ARO) {
                    rolloverMode = BankDepositEntity.MODE_ARO
                }
                PresetChip("ARO+ (Digulung)", rolloverMode == BankDepositEntity.MODE_ARO_PLUS) {
                    rolloverMode = BankDepositEntity.MODE_ARO_PLUS
                }
            }

            // Live Calculator Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Lavender600.copy(alpha = 0.1f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "📊 Simulasi Hasil · Jatuh tempo ${formatTanggalReadable(maturityIso)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Lavender600
                    )
                    SimRow("Bunga Kotor ($tenorDays hr)", formatRupiah(yield.grossInterest))
                    SimRow("Pajak Bunga (${taxVal.toInt()}%)", "-${formatRupiah(yield.taxAmount)}", Rose600)
                    SimRow("Bunga Bersih", "+${formatRupiah(yield.netInterest)}", Emerald700)
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    SimRow("Total saat Cair", formatRupiah(yield.totalAtMaturity), MaterialTheme.colorScheme.onSurface, bold = true)
                }
            }

            Button(
                onClick = {
                    if (isNew) {
                        val entity = BankDepositEntity(
                            bankName = bankName,
                            title = title.trim(),
                            sourceAccount = sourceAccount,
                            principal = principalVal,
                            interestRatePa = rateVal.coerceAtLeast(0.0),
                            taxRate = taxVal.coerceIn(0.0, 100.0),
                            tenorDays = tenorDays,
                            tenorLabel = tenorLabel,
                            startDate = startDate,
                            maturityDate = maturityIso,
                            rolloverMode = rolloverMode
                        )
                        onSaveNew(entity, deductFromSource)
                    } else {
                        onSaveEdit(
                            initial!!.copy(
                                title = title.trim(),
                                interestRatePa = rateVal.coerceAtLeast(0.0),
                                taxRate = taxVal.coerceIn(0.0, 100.0),
                                rolloverMode = rolloverMode
                            )
                        )
                    }
                },
                enabled = title.trim().isNotBlank() && principalVal > 0.0,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Lavender600)
            ) {
                Text(if (isNew) "🔒 Buka Deposito" else "Simpan Perubahan", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SimRow(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Bold,
            color = color
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InterPocketTransferSheet(
    accounts: List<Pair<String, Double>>,
    initialFrom: String,
    onDismiss: () -> Unit,
    onSubmit: (from: String, to: String, amount: Double, note: String) -> Unit
) {
    var fromAcc by remember { mutableStateOf(initialFrom.ifBlank { accounts.firstOrNull()?.first.orEmpty() }) }
    var toAcc by remember {
        mutableStateOf(accounts.firstOrNull { !it.first.equals(fromAcc, true) }?.first.orEmpty())
    }
    var amountStr by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var showFromMenu by remember { mutableStateOf(false) }
    var showToMenu by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("⇄ Pindah Saldo Antar Kantong", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)

            Box {
                OutlinedButton(
                    onClick = { showFromMenu = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Dari: ${fromAcc.ifBlank { "Pilih" }}", modifier = Modifier.weight(1f))
                    Icon(Icons.Default.KeyboardArrowDown, null)
                }
                DropdownMenu(expanded = showFromMenu, onDismissRequest = { showFromMenu = false }) {
                    accounts.forEach { (acc, bal) ->
                        DropdownMenuItem(
                            text = { Text("$acc (${formatRupiah(bal)})") },
                            onClick = {
                                fromAcc = acc
                                if (toAcc.equals(acc, true)) {
                                    toAcc = accounts.firstOrNull { !it.first.equals(acc, true) }?.first.orEmpty()
                                }
                                showFromMenu = false
                            }
                        )
                    }
                }
            }

            Box {
                OutlinedButton(
                    onClick = { showToMenu = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Ke: ${toAcc.ifBlank { "Pilih" }}", modifier = Modifier.weight(1f))
                    Icon(Icons.Default.KeyboardArrowDown, null)
                }
                DropdownMenu(expanded = showToMenu, onDismissRequest = { showToMenu = false }) {
                    accounts.filter { !it.first.equals(fromAcc, true) }.forEach { (acc, bal) ->
                        DropdownMenuItem(
                            text = { Text("$acc (${formatRupiah(bal)})") },
                            onClick = {
                                toAcc = acc
                                showToMenu = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it.filter(Char::isDigit) },
                label = { Text("Nominal (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Catatan (opsional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            val amountVal = amountStr.toDoubleOrNull() ?: 0.0
            Button(
                onClick = { onSubmit(fromAcc, toAcc, amountVal, note) },
                enabled = fromAcc.isNotBlank() && toAcc.isNotBlank() && !fromAcc.equals(toAcc, true) && amountVal > 0.0,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Pindahkan Saldo", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ClaimInterestDialog(
    item: PocketUiItem,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    val due = item.dueInterestBreakdown ?: item.estimatedMonthlyInterest
    var amountStr by remember { mutableStateOf(due.net.toLong().toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("✨ Klaim Bunga ${item.pocket.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Hitungan saldo harian (${due.days} hr): Kotor ${formatRupiah(due.gross)} − Pajak ${item.pocket.taxRate.toInt()}% (${formatRupiah(due.tax)}) = Bersih ${formatRupiah(due.net)}.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter(Char::isDigit) },
                    label = { Text("Nominal Bunga Bersih (bisa disesuaikan)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val v = amountStr.toDoubleOrNull() ?: due.net
                    if (v > 0) onConfirm(v)
                }
            ) { Text("Catat Bunga", fontWeight = FontWeight.Bold, color = Emerald700) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun EarlyBreakDepositDialog(
    deposit: BankDepositEntity,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var netIntStr by remember { mutableStateOf("0") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cairkan Awal \"${deposit.title}\"?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Pokok ${formatRupiah(deposit.principal)} akan dikembalikan ke ${deposit.sourceAccount}. Jika ada bunga cair awal dari bank, isi di bawah (atau biarkan 0).",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = netIntStr,
                    onValueChange = { netIntStr = it.filter(Char::isDigit) },
                    label = { Text("Bunga Cair Awal Bersih (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(netIntStr.toDoubleOrNull() ?: 0.0) }
            ) { Text("Cairkan Sekarang", color = Rose600, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun PresetChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

private fun formatRateShort(rate: Double): String =
    if (rate % 1.0 == 0.0) rate.toInt().toString()
    else String.format(Locale.US, "%.2f", rate).trimEnd('0').trimEnd('.').replace('.', ',')
