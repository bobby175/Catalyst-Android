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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.catalyst.ai.data.RecurringRuleEntity
import com.catalyst.ai.data.TransactionType
import com.catalyst.ai.ui.CategoryList
import com.catalyst.ai.ui.RecurringViewModel
import com.catalyst.ai.ui.rememberActiveAccountOptions
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Rose600
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.todayIso

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringScreen(
    vm: RecurringViewModel,
    onBack: () -> Unit,
    openAdd: Boolean = false
) {
    val rules by vm.rules.collectAsState()
    val message by vm.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var showAdd by remember { mutableStateOf(false) }
    var editRule by remember { mutableStateOf<RecurringRuleEntity?>(null) }

    LaunchedEffect(openAdd) { if (openAdd) showAdd = true }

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
                title = { Text("Transaksi Berulang", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = vm::runNow) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Jalankan sekarang")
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
        if (rules.isEmpty()) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Belum ada aturan berulang. Tap + untuk tambah.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(rules, key = { it.id }) { rule ->
                    RecurringCard(
                        rule = rule,
                        onToggle = { vm.setEnabled(rule.id, it) },
                        onEdit = { editRule = rule },
                        onDelete = { vm.delete(rule.id) }
                    )
                }
            }
        }
    }

    if (showAdd) {
        RecurringForm(
            initial = null,
            onDismiss = { showAdd = false },
            onSave = { vm.upsert(it); showAdd = false }
        )
    }
    editRule?.let { r ->
        RecurringForm(
            initial = r,
            onDismiss = { editRule = null },
            onSave = { vm.upsert(it); editRule = null },
            onDelete = { vm.delete(r.id); editRule = null }
        )
    }
}

@Composable
private fun RecurringCard(
    rule: RecurringRuleEntity,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val freqLabel = when (rule.frequency) {
        "DAILY" -> "Harian"
        "WEEKLY" -> "Mingguan (hari ke-${rule.dayOfWeek})"
        "MONTHLY" -> "Bulanan tgl ${rule.dayOfMonth}"
        "YEARLY" -> "Tahunan ${rule.dayOfMonth}/${rule.monthOfYear}"
        else -> rule.frequency
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "${rule.merchant.ifBlank { rule.kategori.ifBlank { "(no name)" } }}",
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "${rule.tipe} ${formatRupiah(rule.jumlah)} · ${rule.akun}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "$freqLabel · next ${rule.nextRunDate}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = rule.enabled,
                onCheckedChange = onToggle,
                colors = androidx.compose.material3.SwitchDefaults.colors(
                    checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedBorderColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
internal fun RecurringForm(
    initial: RecurringRuleEntity?,
    onDismiss: () -> Unit,
    onSave: (RecurringRuleEntity) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val accountOptions = rememberActiveAccountOptions()
    var tipe by remember { mutableStateOf(initial?.tipe ?: TransactionType.PENGELUARAN.display) }
    var kategori by remember { mutableStateOf(initial?.kategori?.ifBlank { CategoryList.first() } ?: "Tagihan") }
    var akun by remember {
        mutableStateOf(
            initial?.akun?.ifBlank { accountOptions.firstOrNull() ?: "Tunai" }
                ?: (accountOptions.firstOrNull() ?: "Tunai")
        )
    }
    var merchant by remember { mutableStateOf(initial?.merchant.orEmpty()) }
    var deskripsi by remember { mutableStateOf(initial?.deskripsi.orEmpty()) }
    var jumlahText by remember { mutableStateOf(initial?.jumlah?.toLong()?.takeIf { it > 0L }?.toString().orEmpty()) }
    var freq by remember { mutableStateOf(initial?.frequency?.uppercase() ?: "MONTHLY") }
    var dayOfMonth by remember { mutableStateOf((initial?.dayOfMonth ?: 1).toString()) }
    var dayOfWeek by remember { mutableStateOf(initial?.dayOfWeek ?: 1) }
    var monthOfYear by remember { mutableStateOf(initial?.monthOfYear ?: 1) }
    var startDate by remember { mutableStateOf(initial?.startDate?.ifBlank { todayIso() } ?: todayIso()) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val isIncome = tipe.equals(TransactionType.PEMASUKAN.display, ignoreCase = true)
    val freqOptions = remember {
        listOf(
            "DAILY" to "Harian",
            "WEEKLY" to "Mingguan",
            "MONTHLY" to "Bulanan",
            "YEARLY" to "Tahunan"
        )
    }
    val weekdayOptions = remember {
        listOf(
            1 to "Sen",
            2 to "Sel",
            3 to "Rab",
            4 to "Kam",
            5 to "Jum",
            6 to "Sab",
            7 to "Min"
        )
    }
    val monthOptions = remember {
        listOf(
            1 to "Jan", 2 to "Feb", 3 to "Mar", 4 to "Apr",
            5 to "Mei", 6 to "Jun", 7 to "Jul", 8 to "Agu",
            9 to "Sep", 10 to "Okt", 11 to "Nov", 12 to "Des"
        )
    }

    MoneyFormBottomSheet(
        title = if (initial == null) "Transaksi Berulang Baru 🔁" else "Ubah Jadwal Berulang ✏️",
        onDismiss = onDismiss
    ) {
        WebSheetNoteBanner(
            emoji = "🔁",
            text = "Transaksi dibuat otomatis setiap jam 09:00 sesuai jadwal."
        )

        WebSheetTypeToggle(
            selected = tipe,
            options = listOf(
                ToggleOption(TransactionType.PENGELUARAN.display, "🔻 Pengeluaran", Rose600),
                ToggleOption(TransactionType.PEMASUKAN.display, "🔺 Pemasukan", Emerald700)
            ),
            onSelect = { tipe = it; error = null }
        )

        WebSheetAmountField(
            label = "Jumlah",
            digits = jumlahText,
            onDigitsChange = { jumlahText = it; error = null },
            accentColor = if (isIncome) Emerald700 else Rose600
        )

        WebSheetTextField(
            label = "Nama / Merchant",
            value = merchant,
            onValueChange = { merchant = it },
            placeholder = "mis. Gaji, Netflix, Listrik PLN"
        )

        WebSheetCategoryGrid(
            label = "Kategori",
            selected = kategori,
            options = CategoryList,
            onSelect = { kategori = it }
        )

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

        WebSheetPillSelector(
            label = "Frekuensi",
            selected = freq,
            options = freqOptions,
            onSelect = { freq = it; error = null }
        )

        if (freq == "WEEKLY") {
            WebSheetPillSelector(
                label = "Hari pelaksanaan",
                selected = dayOfWeek,
                options = weekdayOptions,
                onSelect = { dayOfWeek = it; error = null }
            )
        }

        if (freq == "YEARLY") {
            WebSheetPillSelector(
                label = "Bulan pelaksanaan",
                selected = monthOfYear,
                options = monthOptions,
                onSelect = { monthOfYear = it; error = null }
            )
        }

        if (freq == "MONTHLY" || freq == "YEARLY") {
            WebSheetTextField(
                label = "Tanggal pelaksanaan (1–31)",
                value = dayOfMonth,
                onValueChange = { dayOfMonth = it.filter { c -> c.isDigit() }.take(2); error = null },
                placeholder = "1",
                keyboardType = KeyboardType.Number
            )
        }

        DateField(
            value = startDate,
            onChange = { startDate = it; error = null },
            label = "Mulai berlaku",
            modifier = Modifier.fillMaxWidth()
        )

        WebSheetTextField(
            label = "Catatan (opsional)",
            value = deskripsi,
            onValueChange = { deskripsi = it },
            placeholder = "opsional"
        )

        WebSheetErrorText(error)

        WebSheetActions(
            primaryLabel = if (initial == null) "Simpan Jadwal 🔁" else "Simpan Perubahan",
            onPrimary = {
                val jumlah = jumlahText.toDoubleOrNull() ?: 0.0
                val dom = dayOfMonth.toIntOrNull() ?: 0
                error = when {
                    jumlah <= 0 -> "Jumlah harus lebih dari 0"
                    startDate.isBlank() -> "Tanggal mulai wajib diisi"
                    (freq == "MONTHLY" || freq == "YEARLY") && dom !in 1..31 -> "Tanggal harus 1–31"
                    freq == "YEARLY" && monthOfYear !in 1..12 -> "Pilih bulan 1–12"
                    freq == "WEEKLY" && dayOfWeek !in 1..7 -> "Pilih hari pelaksanaan"
                    else -> {
                        val rule = (initial ?: RecurringRuleEntity(
                            tipe = tipe,
                            kategori = kategori,
                            jumlah = jumlah,
                            frequency = freq,
                            startDate = startDate,
                            nextRunDate = startDate
                        )).copy(
                            tipe = tipe,
                            kategori = kategori,
                            akun = akun,
                            merchant = merchant.trim(),
                            deskripsi = deskripsi.trim(),
                            jumlah = jumlah,
                            frequency = freq,
                            dayOfMonth = if (freq == "MONTHLY" || freq == "YEARLY") dom else 1,
                            dayOfWeek = if (freq == "WEEKLY") dayOfWeek else 1,
                            monthOfYear = if (freq == "YEARLY") monthOfYear else 1,
                            startDate = startDate,
                            nextRunDate = if (initial == null) startDate else initial.nextRunDate.ifBlank { startDate }
                        )
                        onSave(rule)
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
            title = "Hapus jadwal berulang?",
            message = "Jadwal \"${initial.merchant.ifBlank { initial.kategori }}\" akan dihapus. Transaksi yang sudah tercatat tidak ikut terhapus.",
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            }
        )
    }
}
