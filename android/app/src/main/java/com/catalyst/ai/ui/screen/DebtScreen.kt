package com.catalyst.ai.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import com.catalyst.ai.data.DebtEntity
import com.catalyst.ai.data.DebtPaymentEntity
import com.catalyst.ai.data.DebtType
import com.catalyst.ai.ui.DebtViewModel
import com.catalyst.ai.ui.rememberActiveAccountOptions
import com.catalyst.ai.ui.theme.Emerald100
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Rose100
import com.catalyst.ai.ui.theme.Rose500
import com.catalyst.ai.ui.theme.Rose600
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.formatTanggalReadable
import com.catalyst.ai.util.todayIso

private enum class DebtFilter(val label: String) {
    ALL("Semua"),
    ACTIVE("Belum Lunas"),
    SETTLED("Lunas")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtScreen(
    vm: DebtViewModel,
    onBack: () -> Unit,
    initialType: String = DebtType.HUTANG.code,
    openAdd: Boolean = false
) {
    val uiState by vm.uiState.collectAsState()
    val legacyWarning by vm.legacyServerWarning.collectAsState()
    val reloading by vm.reloading.collectAsState()
    val message by vm.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    val startTab = if (DebtType.fromCode(initialType) == DebtType.PIUTANG) 1 else 0
    var selectedTab by remember { mutableIntStateOf(startTab) }
    var filter by remember { mutableStateOf(DebtFilter.ALL) }
    var showAdd by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<DebtEntity?>(null) }
    var payTarget by remember { mutableStateOf<DebtEntity?>(null) }
    var historyTarget by remember { mutableStateOf<DebtEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<DebtEntity?>(null) }

    LaunchedEffect(openAdd) {
        if (openAdd) showAdd = true
    }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    val activeType = if (selectedTab == 0) DebtType.HUTANG else DebtType.PIUTANG
    val tabItems = remember(uiState.items, selectedTab, filter) {
        uiState.items
            .filter { it.debtType == activeType }
            .filter {
                when (filter) {
                    DebtFilter.ALL -> true
                    DebtFilter.ACTIVE -> !it.settled
                    DebtFilter.SETTLED -> it.settled
                }
            }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Hutang & Piutang", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Tambah") }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            legacyWarning?.let { warn ->
                LegacyDebtServerBanner(
                    warning = warn,
                    reloading = reloading,
                    onRetry = vm::retrySyncFromCloud,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }
            // Ringkasan total Hutang Saya vs Hutang Orang ke Kita
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryBox(
                    title = "Hutang Saya",
                    amount = uiState.totalHutangSaya,
                    count = uiState.activeHutangCount,
                    accent = Rose600,
                    bg = Rose100,
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                SummaryBox(
                    title = "Hutang Orang ke Kita",
                    amount = uiState.totalPiutangCountLabel(),
                    count = uiState.activePiutangCount,
                    accent = Emerald700,
                    bg = Emerald100,
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Hutang Saya (${uiState.activeHutangCount})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Hutang Orang (${uiState.activePiutangCount})") }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DebtFilter.entries.forEach { f ->
                    val active = f == filter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { filter = f }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            f.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (tabItems.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (selectedTab == 0) "Belum ada catatan hutang kamu."
                        else "Belum ada catatan hutang orang ke kamu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(tabItems, key = { it.id }) { debt ->
                        DebtCard(
                            debt = debt,
                            payments = uiState.paymentsByDebt[debt.id].orEmpty(),
                            onPay = { payTarget = debt },
                            onHistory = { historyTarget = debt },
                            onEdit = { editTarget = debt },
                            onDelete = { deleteTarget = debt }
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        DebtFormDialog(
            initial = null,
            defaultType = activeType,
            onDismiss = { showAdd = false },
            onSave = { entity, recordTx ->
                vm.save(entity, recordTx)
                showAdd = false
            }
        )
    }

    editTarget?.let { target ->
        DebtFormDialog(
            initial = target,
            defaultType = target.debtType,
            onDismiss = { editTarget = null },
            onSave = { entity, _ ->
                vm.save(entity, recordInitialTransaction = false)
                editTarget = null
            },
            onDelete = {
                vm.delete(target.id)
                editTarget = null
            }
        )
    }

    payTarget?.let { target ->
        PayDebtDialog(
            debt = target,
            onDismiss = { payTarget = null },
            onConfirm = { amount, tanggal, akun, note, recordTx ->
                vm.recordPayment(target.id, amount, tanggal, akun, note, recordTx)
                payTarget = null
            }
        )
    }

    historyTarget?.let { target ->
        val liveDebt = uiState.items.find { it.id == target.id } ?: target
        val livePayments = uiState.paymentsByDebt[liveDebt.id].orEmpty()
        DebtHistoryBottomSheet(
            debt = liveDebt,
            payments = livePayments,
            onDismiss = { historyTarget = null },
            onAddInstallment = {
                historyTarget = null
                payTarget = liveDebt
            },
            onDeletePayment = { paymentId -> vm.deletePayment(paymentId) }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus catatan?") },
            text = { Text("Catatan ${target.debtType.label} dengan ${target.personName} akan dihapus.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(target.id)
                    deleteTarget = null
                }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Batal") }
            }
        )
    }
}

private fun com.catalyst.ai.ui.DebtSummaryUi.totalPiutangCountLabel(): Double = totalHutangOrang

@Composable
private fun SummaryBox(
    title: String,
    amount: Double,
    count: Int,
    accent: Color,
    bg: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) bg else MaterialTheme.colorScheme.surface
        ),
        onClick = onClick
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Text(
                formatRupiah(amount),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Text(
                "$count belum lunas",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DebtCard(
    debt: DebtEntity,
    payments: List<DebtPaymentEntity>,
    onPay: () -> Unit,
    onHistory: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isHutang = debt.debtType == DebtType.HUTANG
    val accent = when {
        debt.settled -> Emerald700
        isHutang -> Rose600
        else -> Emerald700
    }
    val badgeBg = when {
        debt.settled -> Emerald100
        isHutang -> Rose100
        else -> Emerald100
    }
    val statusLabel = when {
        debt.settled -> "Lunas"
        debt.isOverdue -> "Jatuh tempo lewat"
        debt.paidAmount > 0 -> "Dicicil ${"%.0f".format(debt.progress)}%"
        else -> "Belum lunas"
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        onClick = onHistory
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = accent)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            debt.personName,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (debt.isOverdue) Rose100 else badgeBg)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (debt.isOverdue) Rose700 else accent,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Text(
                        buildString {
                            append(formatTanggalReadable(debt.tanggal))
                            if (debt.dueDate.isNotBlank()) {
                                append(" · Tempo ${formatTanggalReadable(debt.dueDate)}")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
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
                        if (debt.settled) "Total" else "Sisa ${if (isHutang) "hutang" else "piutang"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        formatRupiah(if (debt.settled) debt.amount else debt.remaining),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                if (debt.paidAmount > 0 && !debt.settled) {
                    Text(
                        "Terbayar ${formatRupiah(debt.paidAmount)} / ${formatRupiah(debt.amount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (debt.paidAmount > 0 || debt.settled) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (debt.progress.toFloat() / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (debt.settled) Emerald500 else accent
                )
            }

            if (payments.isNotEmpty()) {
                val latest = payments.first()
                Spacer(Modifier.height(6.dp))
                Text(
                    "${payments.size}x cicilan · Terakhir ${formatTanggalReadable(latest.tanggal)} (${formatRupiah(latest.amount)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (debt.catatan.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    debt.catatan,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))
            if (!debt.settled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onHistory,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (payments.isEmpty()) "Riwayat" else "Riwayat (${payments.size})",
                            maxLines = 1,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Button(
                        onClick = onPay,
                        modifier = Modifier.weight(1.35f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isHutang) Rose600 else Emerald700,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            if (isHutang) Icons.Default.Payments else Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isHutang) "Bayar / Cicil" else "Terima Cicilan",
                            maxLines = 1,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onHistory,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (payments.isEmpty()) "Lihat Riwayat Pembayaran"
                        else "Lihat Riwayat Cicilan (${payments.size}x)",
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
internal fun DebtFormDialog(
    initial: DebtEntity?,
    defaultType: DebtType,
    onDismiss: () -> Unit,
    onSave: (DebtEntity, Boolean) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val accountOptions = rememberActiveAccountOptions()
    var debtType by remember { mutableStateOf(initial?.debtType ?: defaultType) }
    var personName by remember { mutableStateOf(initial?.personName.orEmpty()) }
    var amountText by remember { mutableStateOf(initial?.amount?.toLong()?.takeIf { it > 0L }?.toString().orEmpty()) }
    var tanggal by remember { mutableStateOf(initial?.tanggal?.ifBlank { todayIso() } ?: todayIso()) }
    var dueDate by remember { mutableStateOf(initial?.dueDate.orEmpty()) }
    var akun by remember {
        mutableStateOf(
            initial?.akun?.ifBlank { accountOptions.firstOrNull() ?: "Tunai" }
                ?: (accountOptions.firstOrNull() ?: "Tunai")
        )
    }
    var catatan by remember { mutableStateOf(initial?.catatan.orEmpty()) }
    var recordInitialTx by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    MoneyFormBottomSheet(
        title = if (initial == null) "Catat Hutang / Piutang 🤝" else "Ubah Catatan Hutang ✏️",
        onDismiss = onDismiss
    ) {
        WebSheetTypeToggle(
            selected = debtType,
            options = listOf(
                ToggleOption(DebtType.HUTANG, "🔴 Hutang Saya", Rose600),
                ToggleOption(DebtType.PIUTANG, "🟢 Hutang Orang", Emerald700)
            ),
            onSelect = { debtType = it; error = null }
        )

        WebSheetTextField(
            label = if (debtType == DebtType.HUTANG) "Pinjam dari siapa?" else "Siapa yang berhutang?",
            value = personName,
            onValueChange = { personName = it; error = null },
            placeholder = "Nama orang / pihak"
        )

        WebSheetAmountField(
            label = "Jumlah",
            digits = amountText,
            onDigitsChange = { amountText = it; error = null },
            accentColor = if (debtType == DebtType.HUTANG) Rose600 else Emerald700
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Box(Modifier.weight(1f)) {
                DateField(
                    value = tanggal,
                    onChange = { tanggal = it },
                    label = "Tanggal"
                )
            }
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) {
                    DateField(
                        value = dueDate,
                        onChange = { dueDate = it },
                        label = "Jatuh tempo"
                    )
                }
                if (dueDate.isNotBlank()) {
                    IconButton(onClick = { dueDate = "" }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Hapus jatuh tempo", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        WebSheetAccountGrid(
            label = "Akun / Dompet",
            selected = akun,
            options = remember(accountOptions, akun) {
                if (akun.isNotBlank() && accountOptions.none { it.equals(akun, true) }) {
                    listOf(akun) + accountOptions
                } else accountOptions
            },
            onSelect = { akun = it }
        )

        WebSheetTextField(
            label = "Catatan (opsional)",
            value = catatan,
            onValueChange = { catatan = it },
            placeholder = "opsional"
        )

        if (initial == null) {
            WebSheetSwitchRow(
                title = "Catat ke transaksi & saldo akun",
                subtitle = if (debtType == DebtType.HUTANG) {
                    "Menambah saldo $akun (Pemasukan)."
                } else {
                    "Mengurangi saldo $akun (Pengeluaran)."
                },
                checked = recordInitialTx,
                onCheckedChange = { recordInitialTx = it }
            )
        }

        WebSheetErrorText(error)

        WebSheetActions(
            primaryLabel = if (initial == null) "Simpan 🤝" else "Simpan Perubahan",
            primaryColor = if (debtType == DebtType.HUTANG) Rose600 else Emerald700,
            onPrimary = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                error = when {
                    personName.isBlank() -> "Nama orang / pihak wajib diisi"
                    amt <= 0 -> "Jumlah harus lebih dari 0"
                    initial != null && amt < initial.paidAmount ->
                        "Tidak boleh kurang dari yang sudah dibayar (${formatRupiah(initial.paidAmount)})"
                    else -> {
                        val entity = (initial ?: DebtEntity(
                            tipe = debtType.code,
                            personName = personName.trim(),
                            amount = amt
                        )).copy(
                            tipe = debtType.code,
                            personName = personName.trim(),
                            amount = amt,
                            tanggal = tanggal.ifBlank { todayIso() },
                            dueDate = dueDate,
                            akun = akun,
                            catatan = catatan.trim(),
                            settled = (initial?.paidAmount ?: 0.0) >= amt - 0.01,
                            updatedAt = System.currentTimeMillis()
                        )
                        onSave(entity, recordInitialTx && initial == null)
                        null
                    }
                }
            },
            onDelete = if (initial != null && onDelete != null) {
                { confirmDelete = true }
            } else null
        )
    }

    if (confirmDelete && initial != null && onDelete != null) {
        WebSheetDeleteConfirm(
            title = "Hapus catatan?",
            message = "Catatan ${initial.debtType.label} dengan \"${initial.personName}\" beserta riwayat cicilannya akan dihapus.",
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            }
        )
    }
}

@Composable
internal fun PayDebtDialog(
    debt: DebtEntity,
    onDismiss: () -> Unit,
    onConfirm: (Double, String, String, String, Boolean) -> Unit
) {
    val accountOptions = rememberActiveAccountOptions()
    val isHutang = debt.debtType == DebtType.HUTANG
    val accent = if (isHutang) Rose600 else Emerald700
    var amountText by remember { mutableStateOf(debt.remaining.toLong().coerceAtLeast(1L).toString()) }
    var tanggal by remember { mutableStateOf(todayIso()) }
    var akun by remember { mutableStateOf(debt.akun.ifBlank { accountOptions.firstOrNull() ?: "Tunai" }) }
    var note by remember { mutableStateOf("") }
    var recordTx by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0

    val quickOptions = remember(debt.remaining) {
        val rem = debt.remaining.toLong().coerceAtLeast(1L)
        val quarter = (rem / 4L).coerceAtLeast(1L)
        val half = (rem / 2L).coerceAtLeast(1L)
        buildList {
            if (quarter < rem) add("25%" to quarter)
            if (half < rem && half != quarter) add("50%" to half)
            add("Lunas" to rem)
        }
    }

    MoneyFormBottomSheet(
        title = if (isHutang) "Bayar / Cicil ke ${debt.personName}" else "Terima Cicilan dari ${debt.personName}",
        onDismiss = onDismiss
    ) {
        WebSheetNoteBanner(
            emoji = "💡",
            text = "Sisa saat ini: ${formatRupiah(debt.remaining)}"
        )

        WebSheetAmountField(
            label = "Nominal cicilan / bayar",
            digits = amountText,
            onDigitsChange = { amountText = it; error = null },
            accentColor = accent
        )

        WebSheetQuickChips(
            selectedValue = amountText.toLongOrNull(),
            options = quickOptions,
            onSelect = { v -> amountText = v.toString(); error = null }
        )

        if (parsedAmount > 0 && parsedAmount <= debt.remaining + 0.01) {
            val sisaAfter = (debt.remaining - parsedAmount).coerceAtLeast(0.0)
            Text(
                text = if (sisaAfter < 0.01) "Status setelah ini: Lunas ✅"
                else "Sisa setelah cicilan ini: ${formatRupiah(sisaAfter)}",
                style = MaterialTheme.typography.labelMedium,
                color = if (sisaAfter < 0.01) Emerald700 else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
        }

        DateField(
            value = tanggal,
            onChange = { tanggal = it },
            label = "Tanggal pembayaran"
        )

        WebSheetAccountGrid(
            label = if (isHutang) "Bayar pakai akun" else "Masuk ke akun",
            selected = akun,
            options = remember(accountOptions, akun) {
                if (akun.isNotBlank() && accountOptions.none { it.equals(akun, true) }) {
                    listOf(akun) + accountOptions
                } else accountOptions
            },
            onSelect = { akun = it }
        )

        WebSheetTextField(
            label = "Catatan cicilan (opsional)",
            value = note,
            onValueChange = { note = it },
            placeholder = "Mis. Cicilan ke-1, via transfer"
        )

        WebSheetSwitchRow(
            title = "Catat ke transaksi & saldo akun",
            subtitle = if (isHutang) "Saldo $akun berkurang otomatis." else "Saldo $akun bertambah otomatis.",
            checked = recordTx,
            onCheckedChange = { recordTx = it }
        )

        WebSheetErrorText(error)

        val isFull = parsedAmount >= debt.remaining - 0.01 && parsedAmount > 0
        WebSheetActions(
            primaryLabel = when {
                isHutang && isFull -> "Lunasi ✅"
                isHutang -> "Catat Cicilan"
                isFull -> "Lunasi ✅"
                else -> "Catat Terima"
            },
            primaryColor = accent,
            onPrimary = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                error = when {
                    amt <= 0 -> "Nominal harus lebih dari 0"
                    amt > debt.remaining + 0.01 -> "Melebihi sisa (${formatRupiah(debt.remaining)})"
                    else -> {
                        onConfirm(amt, tanggal.ifBlank { todayIso() }, akun, note, recordTx)
                        null
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DebtHistoryBottomSheet(
    debt: DebtEntity,
    payments: List<DebtPaymentEntity>,
    onDismiss: () -> Unit,
    onAddInstallment: () -> Unit,
    onDeletePayment: (String) -> Unit
) {
    val isHutang = debt.debtType == DebtType.HUTANG
    val accent = if (debt.settled || !isHutang) Emerald700 else Rose600
    var deletePaymentTarget by remember { mutableStateOf<DebtPaymentEntity?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        debt.personName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Riwayat Cicilan · ${debt.debtType.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (debt.settled) Emerald100 else if (isHutang) Rose100 else Emerald100)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        if (debt.settled) "Lunas" else "Dicicil ${"%.0f".format(debt.progress)}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatRupiah(debt.amount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Terbayar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatRupiah(debt.paidAmount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Emerald700)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Sisa", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatRupiah(debt.remaining), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = accent)
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (debt.progress.toFloat() / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                        color = if (debt.settled) Emerald500 else accent
                    )
                }
            }

            HorizontalDivider()

            Text(
                "Daftar Pembayaran (${payments.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            if (payments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (debt.paidAmount > 0)
                            "Sudah dibayar ${formatRupiah(debt.paidAmount)} sebelumnya (belum ada rincian tanggal cicilan)."
                        else
                            "Belum ada riwayat pembayaran atau cicilan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(payments, key = { _, p -> p.id }) { idx, payment ->
                        val installmentNumber = payments.size - idx
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (isHutang) Rose100 else Emerald100),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "#$installmentNumber",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isHutang) Rose700 else Emerald700
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            formatRupiah(payment.amount),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "· ${payment.akun}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        buildString {
                                            append(formatTanggalReadable(payment.tanggal))
                                            if (payment.jam.isNotBlank()) append(" · ${payment.jam}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (payment.catatan.isNotBlank()) {
                                        Text(
                                            payment.catatan,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!payment.linkedTxId.isNullOrBlank()) {
                                        Text(
                                            "Tercatat di transaksi & saldo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Emerald700
                                        )
                                    }
                                }
                                IconButton(onClick = { deletePaymentTarget = payment }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Hapus riwayat pembayaran",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!debt.settled) {
                Button(
                    onClick = onAddInstallment,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isHutang) Rose600 else Emerald700,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isHutang) "Tambah Cicilan / Bayar" else "Catat Cicilan Diterima",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    deletePaymentTarget?.let { p ->
        AlertDialog(
            onDismissRequest = { deletePaymentTarget = null },
            title = { Text("Hapus riwayat cicilan?") },
            text = {
                Text(
                    buildString {
                        append("Pembayaran ${formatRupiah(p.amount)} pada ${formatTanggalReadable(p.tanggal)} akan dihapus dan sisa ${debt.debtType.label} akan disesuaikan kembali.")
                        if (!p.linkedTxId.isNullOrBlank()) {
                            append("\n\nTransaksi terkait di akun ${p.akun} juga akan dihapus.")
                        }
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePayment(p.id)
                    deletePaymentTarget = null
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletePaymentTarget = null }) { Text("Batal") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtAccountDropdown(
    label: String,
    value: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            val activeOptions = rememberActiveAccountOptions()
            activeOptions.forEach { acc ->
                DropdownMenuItem(
                    text = { Text(acc) },
                    onClick = {
                        onSelect(acc)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
internal fun LegacyDebtServerBanner(
    warning: String,
    reloading: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Rose100)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                warning,
                color = Rose700,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onRetry,
                enabled = !reloading,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    if (reloading) "Memuat ulang..." else "Coba Muat Ulang Sekarang",
                    color = Rose700,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
