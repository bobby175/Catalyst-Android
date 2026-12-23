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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.catalyst.ai.data.GoalEntity
import com.catalyst.ai.data.GoalStatus
import com.catalyst.ai.data.GoalView
import com.catalyst.ai.ui.GoalViewModel
import com.catalyst.ai.ui.rememberActiveAccountOptions
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Rose500
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.todayIso

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalScreen(
    vm: GoalViewModel,
    onBack: () -> Unit,
    openAdd: Boolean = false,
    tabungGoalId: String? = null
) {
    val views by vm.views.collectAsState()
    val message by vm.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var showAdd by remember { mutableStateOf(false) }
    var editGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var tabungFor by remember { mutableStateOf<GoalView?>(null) }

    LaunchedEffect(openAdd) { if (openAdd) showAdd = true }
    LaunchedEffect(tabungGoalId, views) {
        if (tabungGoalId != null) {
            views.firstOrNull { it.goal.id == tabungGoalId }?.let { tabungFor = it }
        }
    }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Goal Tabungan", fontWeight = FontWeight.SemiBold) },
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
        if (views.isEmpty()) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Belum ada goal. Tap + untuk tambah target.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(views, key = { it.goal.id }) { v ->
                    GoalCard(
                        view = v,
                        onTabung = { tabungFor = v },
                        onEdit = { editGoal = v.goal },
                        onDelete = { vm.delete(v.goal.id) }
                    )
                }
            }
        }
    }

    if (showAdd) {
        GoalForm(
            initial = null,
            onDismiss = { showAdd = false },
            onSave = { vm.upsert(it); showAdd = false }
        )
    }
    editGoal?.let { g ->
        GoalForm(
            initial = g,
            onDismiss = { editGoal = null },
            onSave = { vm.upsert(it); editGoal = null },
            onDelete = { vm.delete(g.id); editGoal = null }
        )
    }
    tabungFor?.let { v ->
        TabungDialog(
            view = v,
            onDismiss = { tabungFor = null },
            onConfirm = { amount ->
                vm.tabung(v.goal.id, amount)
                tabungFor = null
            }
        )
    }
}

@Composable
private fun GoalCard(
    view: GoalView,
    onTabung: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (statusColor, statusLabel) = when (view.status) {
        GoalStatus.DONE -> Emerald500 to "Tercapai 🎉"
        GoalStatus.ON_TRACK -> Emerald700 to "On-track"
        GoalStatus.BEHIND -> Color(0xFFF59E0B) to "Behind: butuh +${formatRupiah(view.requiredPerMonth - view.goal.monthlyAllocation)} / bln"
        GoalStatus.MANUAL -> MaterialTheme.colorScheme.onSurfaceVariant to "Manual"
        GoalStatus.OVERDUE -> Rose500 to "Deadline lewat"
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(view.goal.name, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${formatRupiah(view.saldo)} / ${formatRupiah(view.goal.targetAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (view.progress.toFloat() / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = statusColor
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Deadline: ${view.goal.deadline}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (view.monthsRemaining > 0) {
                    Text(" · ${view.monthsRemaining} bln tersisa",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                statusLabel,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor,
                fontWeight = FontWeight.SemiBold
            )
            if (view.goal.autoDebit && view.goal.monthlyAllocation > 0) {
                Text(
                    "🔄 Auto-debit ${formatRupiah(view.goal.monthlyAllocation)} / bln dari ${view.goal.sourceAkun}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Emerald700,
                    fontWeight = FontWeight.Medium
                )
            } else if (view.goal.monthlyAllocation > 0) {
                Text(
                    "Target alokasi ${formatRupiah(view.goal.monthlyAllocation)} / bln (manual)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "Akun goal: ${view.goal.goalAkun.ifBlank { "Tabungan ${view.goal.name}" }}  ·  Sumber: ${view.goal.sourceAkun}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onTabung,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Tabung")
            }
        }
    }
}

@Composable
internal fun GoalForm(
    initial: GoalEntity?,
    onDismiss: () -> Unit,
    onSave: (GoalEntity) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val accountOptions = rememberActiveAccountOptions()
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var targetText by remember { mutableStateOf(initial?.targetAmount?.toLong()?.takeIf { it > 0L }?.toString().orEmpty()) }
    var deadline by remember { mutableStateOf(initial?.deadline.orEmpty()) }
    var allocText by remember { mutableStateOf(initial?.monthlyAllocation?.toLong()?.takeIf { it > 0L }?.toString().orEmpty()) }
    var sourceAkun by remember {
        mutableStateOf(
            initial?.sourceAkun?.ifBlank { accountOptions.firstOrNull() ?: "Tunai" }
                ?: (accountOptions.firstOrNull() ?: "Tunai")
        )
    }
    var autoDebit by remember { mutableStateOf(initial?.autoDebit ?: false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    MoneyFormBottomSheet(
        title = if (initial == null) "Goal Tabungan Baru 🎯" else "Ubah Goal ✏️",
        onDismiss = onDismiss
    ) {
        WebSheetTextField(
            label = "Nama goal",
            value = name,
            onValueChange = { name = it; error = null },
            placeholder = "mis. Liburan ke Bali 🏝️"
        )

        WebSheetAmountField(
            label = "Target tabungan",
            digits = targetText,
            onDigitsChange = { targetText = it; error = null }
        )

        DateField(
            value = deadline,
            onChange = { deadline = it; error = null },
            label = "Deadline",
            minDate = todayIso(),
            modifier = Modifier.fillMaxWidth()
        )

        WebSheetAccountGrid(
            label = "Akun sumber tabungan",
            selected = sourceAkun,
            options = remember(accountOptions, sourceAkun) {
                if (sourceAkun.isNotBlank() && accountOptions.none { it.equals(sourceAkun, true) }) {
                    listOf(sourceAkun) + accountOptions
                } else accountOptions
            },
            onSelect = { sourceAkun = it; error = null }
        )

        WebSheetAmountField(
            label = "Alokasi per bulan (opsional)",
            digits = allocText,
            onDigitsChange = { allocText = it; error = null }
        )

        WebSheetSwitchRow(
            title = "Auto-debit tiap bulan",
            subtitle = if (autoDebit) {
                "Tiap awal bulan alokasi otomatis ditarik dari $sourceAkun."
            } else {
                "Nonaktif. Kamu bisa menabung manual lewat tombol Tabung."
            },
            checked = autoDebit,
            onCheckedChange = { autoDebit = it }
        )

        if (initial != null) {
            Text(
                text = "Akun tabungan: ${initial.goalAkun.ifBlank { "Tabungan ${initial.name}" }} (tetap sama meski nama goal diubah)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = "Saldo goal otomatis disimpan di akun \"Tabungan ${name.trim().ifBlank { "<nama goal>" }}\".",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        WebSheetErrorText(error)

        WebSheetActions(
            primaryLabel = if (initial == null) "Buat Goal 🎯" else "Simpan Perubahan",
            onPrimary = {
                val target = targetText.toDoubleOrNull() ?: 0.0
                val alloc = allocText.toDoubleOrNull() ?: 0.0
                error = when {
                    name.isBlank() -> "Nama goal wajib diisi"
                    target <= 0 -> "Target harus lebih dari 0"
                    deadline.isBlank() -> "Deadline wajib diisi"
                    deadline < todayIso() -> "Deadline tidak boleh sebelum hari ini"
                    sourceAkun.isBlank() -> "Pilih akun sumber tabungan"
                    autoDebit && alloc <= 0 -> "Isi alokasi per bulan untuk mengaktifkan auto-debit"
                    else -> {
                        val g = (initial ?: GoalEntity(
                            name = name.trim(),
                            targetAmount = target,
                            deadline = deadline,
                            monthlyAllocation = alloc,
                            sourceAkun = sourceAkun
                        )).copy(
                            name = name.trim(),
                            targetAmount = target,
                            deadline = deadline,
                            monthlyAllocation = alloc,
                            autoDebit = autoDebit,
                            sourceAkun = sourceAkun,
                            updatedAt = System.currentTimeMillis()
                        )
                        onSave(g)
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
            title = "Hapus goal?",
            message = "Goal \"${initial.name}\" akan dihapus. Riwayat transfer tabungannya tetap tersimpan.",
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            }
        )
    }
}

@Composable
internal fun TabungDialog(
    view: GoalView,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    MoneyFormBottomSheet(
        title = "Tabung ke Goal 💰",
        onDismiss = onDismiss
    ) {
        WebSheetNoteBanner(
            emoji = "🎯",
            text = "${view.goal.name} — terkumpul ${formatRupiah(view.saldo)} dari ${formatRupiah(view.goal.targetAmount)}" +
                if (view.remaining > 0) " (kurang ${formatRupiah(view.remaining)})" else " 🎉"
        )

        WebSheetAmountField(
            label = "Jumlah yang ditabung",
            digits = amountText,
            onDigitsChange = { amountText = it; error = null }
        )

        Text(
            text = "Dipindahkan dari ${view.goal.sourceAkun} (saldo ${formatRupiah(view.sourceSaldo)}) ke ${view.goal.goalAkun.ifBlank { "Tabungan ${view.goal.name}" }}.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )

        WebSheetErrorText(error)

        WebSheetActions(
            primaryLabel = "Tabung Sekarang 💰",
            onPrimary = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                error = when {
                    amt <= 0 -> "Jumlah harus lebih dari 0"
                    view.sourceSaldo <= 0 -> "Saldo ${view.goal.sourceAkun} kosong, tidak bisa menabung."
                    amt > view.sourceSaldo -> "Saldo ${view.goal.sourceAkun} tidak cukup (sisa ${formatRupiah(view.sourceSaldo)})"
                    else -> {
                        onConfirm(amt)
                        null
                    }
                }
            }
        )
    }
}
