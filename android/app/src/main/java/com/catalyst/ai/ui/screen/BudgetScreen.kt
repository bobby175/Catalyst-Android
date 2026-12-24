package com.catalyst.ai.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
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
import com.catalyst.ai.data.BudgetEntity
import com.catalyst.ai.data.BudgetStatus
import com.catalyst.ai.data.BudgetView
import com.catalyst.ai.ui.BudgetViewModel
import com.catalyst.ai.ui.CategoryList
import com.catalyst.ai.ui.CategoryIcon
import com.catalyst.ai.ui.styleForCategory
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Rose500
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.monthLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    vm: BudgetViewModel,
    onBack: () -> Unit,
    openAdd: Boolean = false
) {
    val views by vm.views.collectAsState()
    val bulan by vm.bulan.collectAsState()
    val message by vm.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var showFormFor by remember { mutableStateOf<BudgetEntity?>(null) }
    var showAdd by remember { mutableStateOf(false) }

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
                title = { Text("Budget Bulanan", fontWeight = FontWeight.SemiBold) },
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
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FloatingActionButton(onClick = vm::copyFromLastMonth) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Salin dari bulan lalu")
                }
                ExtendedFloatingActionButton(
                    onClick = { showAdd = true },
                    icon = { Icon(Icons.Default.Add, null) },
                    text = { Text("Tambah") }
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            MonthSwitcher(bulan = bulan, onPrev = vm::prevMonth, onNext = vm::nextMonth)
            if (views.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Belum ada budget. Tap + untuk tambah.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(views, key = { it.budget.id }) { view ->
                        BudgetCard(view, onEdit = { showFormFor = view.budget }, onDelete = { vm.delete(view.budget.id) })
                    }
                }
            }
        }
    }

    if (showAdd) {
        val usedCats = views.map { it.budget.kategori }
        BudgetForm(
            initial = null,
            bulan = bulan,
            existing = usedCats,
            onDismiss = { showAdd = false },
            onSave = { b ->
                vm.upsert(b)
                showAdd = false
            }
        )
    }
    showFormFor?.let { b ->
        val matched = views.firstOrNull { it.budget.id == b.id }
        BudgetForm(
            initial = b,
            bulan = b.bulan,
            existing = emptyList(),
            spentAmount = matched?.spent ?: 0.0,
            onDismiss = { showFormFor = null },
            onSave = {
                vm.upsert(it)
                showFormFor = null
            },
            onDelete = {
                vm.delete(b.id)
                showFormFor = null
            }
        )
    }
}

@Composable
private fun MonthSwitcher(bulan: String, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPrev) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Bulan sebelumnya")
        }
        Text(bulan, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Bulan berikutnya")
        }
    }
}

@Composable
private fun BudgetCard(view: BudgetView, onEdit: () -> Unit, onDelete: () -> Unit) {
    val style = styleForCategory(view.budget.kategori)
    val (barColor, label) = when (view.status) {
        BudgetStatus.OVER -> Rose500 to "Terlewati Rp ${(-view.sisa).toLong()}"
        BudgetStatus.WARNING -> Color(0xFFF59E0B) to "Hampir habis"
        BudgetStatus.DISABLED -> Color.Gray to "Nonaktif"
        BudgetStatus.NORMAL -> Emerald500 to "Sisa Rp ${view.sisa.toLong()}"
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(style.background),
                    contentAlignment = Alignment.Center
                ) { CategoryIcon(style, tint = style.tint, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(view.budget.kategori, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${formatRupiah(view.spent)} / ${formatRupiah(view.budget.limitAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "${"%.0f".format(view.progress)}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = barColor
                )
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (view.progress.toFloat() / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = barColor
            )
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = barColor)
        }
    }
}

@Composable
internal fun BudgetForm(
    initial: BudgetEntity?,
    bulan: String,
    existing: List<String>,
    spentAmount: Double = 0.0,
    onDismiss: () -> Unit,
    onSave: (BudgetEntity) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val firstAvailable = remember(initial, existing) {
        if (initial != null) initial.kategori
        else CategoryList.firstOrNull { c -> existing.none { it.equals(c, true) } } ?: CategoryList.first()
    }
    var kategori by remember { mutableStateOf(firstAvailable) }
    var limitText by remember {
        mutableStateOf(initial?.limitAmount?.toLong()?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    MoneyFormBottomSheet(
        title = if (initial == null) "Budget Baru 🧮" else "Ubah Budget ✏️",
        onDismiss = onDismiss
    ) {
        if (initial != null) {
            WebSheetNoteBanner(
                emoji = "🧮",
                text = "Budget ${initial.kategori} untuk ${monthLabel(initial.bulan)}. Kategori & bulan tidak bisa diubah."
            )
        } else {
            WebSheetNoteBanner(
                emoji = "📅",
                text = "Menambahkan budget untuk bulan ${monthLabel(bulan)}."
            )
            WebSheetCategoryGrid(
                label = "Kategori",
                selected = kategori,
                options = CategoryList,
                disabledOptions = existing.toSet(),
                onSelect = { kategori = it; error = null }
            )
        }

        WebSheetAmountField(
            label = "Batas pengeluaran per bulan",
            digits = limitText,
            onDigitsChange = { limitText = it; error = null }
        )

        if (initial != null) {
            Text(
                text = "Terpakai saat ini: ${formatRupiah(spentAmount)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        }

        WebSheetErrorText(error)

        WebSheetActions(
            primaryLabel = if (initial == null) "Simpan Budget ✨" else "Simpan Perubahan",
            onPrimary = {
                val limit = limitText.toDoubleOrNull() ?: 0.0
                error = when {
                    limit <= 0 -> "Limit harus lebih dari 0"
                    initial == null && existing.any { it.equals(kategori, true) } ->
                        "Budget untuk kategori $kategori di bulan ini sudah ada"
                    else -> {
                        val b = initial?.copy(
                            limitAmount = limit,
                            updatedAt = System.currentTimeMillis()
                        ) ?: BudgetEntity(kategori = kategori, bulan = bulan, limitAmount = limit)
                        onSave(b)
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
            title = "Hapus budget?",
            message = "Budget ${initial.kategori} ${monthLabel(initial.bulan)} akan dihapus. Transaksi tidak ikut terhapus.",
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            }
        )
    }
}
