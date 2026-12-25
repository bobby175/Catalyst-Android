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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.data.CreditCardEntity
import com.catalyst.ai.data.CreditInstallmentEntity
import com.catalyst.ai.ui.CreditCardViewModel
import com.catalyst.ai.ui.parseHexColorOrNull
import com.catalyst.ai.ui.theme.Amber500
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Rose600
import com.catalyst.ai.util.CreditCardCalculator
import com.catalyst.ai.util.CreditCardSummary
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.formatTanggalReadable
import com.catalyst.ai.util.todayIso
import java.util.UUID
import kotlin.math.roundToInt

private val CARD_ACCENTS = listOf(
    "#1E3A8A" to "Navy",
    "#0F766E" to "Teal",
    "#334155" to "Slate",
    "#7C3AED" to "Violet",
    "#BE123C" to "Crimson",
    "#B45309" to "Amber"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditCardScreen(
    vm: CreditCardViewModel,
    onBack: () -> Unit,
    onAddTransactionForCard: (String) -> Unit,
    onOpenHistoryForCard: (String) -> Unit
) {
    val state by vm.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var editingCard by remember { mutableStateOf<CreditCardEntity?>(null) }
    var showCreateCard by remember { mutableStateOf(false) }
    var payingCard by remember { mutableStateOf<CreditCardSummary?>(null) }
    var installmentForCard by remember { mutableStateOf<CreditCardEntity?>(null) }
    var editingInstallment by remember { mutableStateOf<Pair<CreditCardEntity, CreditInstallmentEntity>?>(null) }

    LaunchedEffect(state.message) {
        val m = state.message ?: return@LaunchedEffect
        snackbar.showSnackbar(m)
        vm.clearMessage()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Kartu Kredit & PayLater", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Limit, jatuh tempo & cicilan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = { showCreateCard = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah Kartu")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Ringkasan Total Limit
            item {
                val utilColor = when {
                    state.overallUtilizationPct > 70.0 -> Rose600
                    state.overallUtilizationPct > 30.0 -> Amber500
                    else -> Emerald700
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Total Limit Terpakai", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = utilColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    "${state.overallUtilizationPct.roundToInt()}% terpakai",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = utilColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (state.hideBalance) "Rp ••••••" else formatRupiah(state.totalUsed),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Black
                        )
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (state.overallUtilizationPct / 100.0).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape),
                            color = utilColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Sisa Limit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    if (state.hideBalance) "••••" else formatRupiah(state.totalAvailable),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = Emerald700
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Cicilan / Bulan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    if (state.hideBalance) "••••" else formatRupiah(state.totalMonthlyInstallments),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (state.cards.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.CreditCard, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("Belum ada Kartu Kredit / PayLater", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Tambahkan Kartu Kredit (BCA, Mandiri, BNI, dll.) atau PayLater (Kredivo, SPayLater, GoPayLater) untuk pantau limit, jatuh tempo, dan cicilan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(onClick = { showCreateCard = true }, shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tambah Kartu / PayLater", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(state.cards, key = { it.card.id }) { summary ->
                    CreditCardDetailCard(
                        summary = summary,
                        hideBalance = state.hideBalance,
                        onPayBill = { payingCard = summary },
                        onAddInstallment = { installmentForCard = summary.card },
                        onAdvanceInstallment = vm::advanceInstallment,
                        onEditInstallment = { inst -> editingInstallment = summary.card to inst },
                        onAddTx = { onAddTransactionForCard(summary.card.effectiveAccount) },
                        onOpenHistory = { onOpenHistoryForCard(summary.card.effectiveAccount) },
                        onEditCard = { editingCard = summary.card }
                    )
                }
            }
        }
    }

    if (showCreateCard || editingCard != null) {
        CreditCardFormSheet(
            initial = editingCard,
            onDismiss = {
                showCreateCard = false
                editingCard = null
            },
            onSave = { card ->
                vm.saveCard(card)
                showCreateCard = false
                editingCard = null
            },
            onDelete = editingCard?.let { c ->
                {
                    vm.deleteCard(c.id)
                    editingCard = null
                }
            }
        )
    }

    payingCard?.let { sum ->
        PayCardBillSheet(
            summary = sum,
            sources = state.availablePaySources.filterNot { it.equals(sum.card.effectiveAccount, true) },
            onDismiss = { payingCard = null },
            onConfirm = { source, amount, note, adv ->
                vm.payBill(sum.card, source, amount, note, adv)
                payingCard = null
            }
        )
    }

    val instTargetCard = installmentForCard ?: editingInstallment?.first
    if (instTargetCard != null) {
        InstallmentFormSheet(
            card = instTargetCard,
            initial = editingInstallment?.second,
            onDismiss = {
                installmentForCard = null
                editingInstallment = null
            },
            onSave = { item ->
                vm.saveInstallment(item)
                installmentForCard = null
                editingInstallment = null
            },
            onDelete = editingInstallment?.second?.let { inst ->
                {
                    vm.deleteInstallment(inst.id)
                    editingInstallment = null
                }
            }
        )
    }
}

@Composable
private fun CreditCardDetailCard(
    summary: CreditCardSummary,
    hideBalance: Boolean,
    onPayBill: () -> Unit,
    onAddInstallment: () -> Unit,
    onAdvanceInstallment: (String) -> Unit,
    onEditInstallment: (CreditInstallmentEntity) -> Unit,
    onAddTx: () -> Unit,
    onOpenHistory: () -> Unit,
    onEditCard: () -> Unit
) {
    val card = summary.card
    val accent = parseHexColorOrNull(card.accentHex) ?: Color(0xFF1E3A8A)
    val utilColor = when {
        summary.utilizationPct > 70.0 -> Rose600
        summary.utilizationPct > 30.0 -> Amber500
        else -> Emerald700
    }
    val dueUrgent = summary.daysUntilDue <= 5

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column {
            // Card top strip with crisp solid issuer color
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = card.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(if (card.cardType == CreditCardEntity.TYPE_PAYLATER) "PayLater" else "Kartu Kredit")
                                    if (card.issuer.isNotBlank()) append(" · ${card.issuer}")
                                    if (card.lastFour.isNotBlank()) append(" •••• ${card.lastFour}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                        IconButton(onClick = onEditCard, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit kartu", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text("Estimasi Tagihan", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                            Text(
                                if (hideBalance) "Rp ••••••" else formatRupiah(summary.estimatedCurrentBill),
                                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (dueUrgent) Rose600 else Color.White.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = if (summary.daysUntilDue == 0) "Jatuh tempo hari ini!" else "Jatuh tempo ${summary.daysUntilDue} hr lagi",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Utilization & Dates
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Terpakai ${if (hideBalance) "••••" else formatRupiah(summary.totalUsed)} / ${if (hideBalance) "••••" else formatRupiah(card.creditLimit)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${summary.utilizationPct.roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = utilColor
                    )
                }
                LinearProgressIndicator(
                    progress = { (summary.utilizationPct / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = utilColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Cetak: Tgl ${card.billingDay} · Tempo: ${formatTanggalReadable(summary.nextDueDate)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Sisa ${if (hideBalance) "••••" else formatRupiah(summary.availableLimit)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = Emerald700
                    )
                }

                // Quick Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPayBill,
                        modifier = Modifier.weight(1.2f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Payments, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Bayar Tagihan", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onAddInstallment,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text("+ Cicilan", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(onClick = onAddTx, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Add, contentDescription = "Catat transaksi", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onOpenHistory, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.History, contentDescription = "Riwayat kartu", modifier = Modifier.size(18.dp))
                    }
                }

                // Active Installments for this card
                if (summary.activeInstallments.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Text(
                        "Cicilan Aktif (${summary.activeInstallments.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    summary.activeInstallments.forEach { inst ->
                        val prog = inst.safePaid.toFloat() / inst.safeTenor.toFloat()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            onClick = { onEditInstallment(inst) }
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(inst.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${inst.safePaid}/${inst.safeTenor} bln · ${formatRupiah(inst.effectiveMonthly)}/bln",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onAdvanceInstallment(inst.id) },
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Bayar 1 Bln", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { prog.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape),
                                    color = accent,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreditCardFormSheet(
    initial: CreditCardEntity?,
    onDismiss: () -> Unit,
    onSave: (CreditCardEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var issuer by remember { mutableStateOf(initial?.issuer ?: "") }
    var cardType by remember { mutableStateOf(initial?.cardType ?: CreditCardEntity.TYPE_CREDIT_CARD) }
    var lastFour by remember { mutableStateOf(initial?.lastFour ?: "") }
    var limitStr by remember { mutableStateOf(initial?.creditLimit?.takeIf { it > 0 }?.toLong()?.toString() ?: "") }
    var billingStr by remember { mutableStateOf((initial?.billingDay ?: 15).toString()) }
    var dueStr by remember { mutableStateOf((initial?.dueDay ?: 5).toString()) }
    var linkedAccount by remember { mutableStateOf(initial?.linkedAccount ?: "") }
    var accentHex by remember { mutableStateOf(initial?.accentHex ?: "#1E3A8A") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (initial == null) "Tambah Kartu / PayLater" else "Edit Kartu",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Rose600)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    CreditCardEntity.TYPE_CREDIT_CARD to "Kartu Kredit",
                    CreditCardEntity.TYPE_PAYLATER to "PayLater"
                ).forEach { (code, label) ->
                    val active = cardType == code
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        onClick = { cardType = code }
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 10.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                label = { Text("Nama Kartu / PayLater") },
                placeholder = { Text("Mis. BCA Everyday, Kredivo, SPayLater") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = issuer,
                    onValueChange = { issuer = it.take(40) },
                    label = { Text("Penerbit (opsional)") },
                    placeholder = { Text("BCA / Kredivo") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = lastFour,
                    onValueChange = { lastFour = it.filter(Char::isDigit).take(4) },
                    label = { Text("4 Digit Akhir") },
                    placeholder = { Text("4821") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.8f),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            OutlinedTextField(
                value = limitStr,
                onValueChange = { limitStr = it.filter(Char::isDigit).take(12) },
                label = { Text("Total Limit (Rp)") },
                placeholder = { Text("15000000") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = billingStr,
                    onValueChange = { billingStr = it.filter(Char::isDigit).take(2) },
                    label = { Text("Tgl Cetak (1–28)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = dueStr,
                    onValueChange = { dueStr = it.filter(Char::isDigit).take(2) },
                    label = { Text("Jatuh Tempo (1–28)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            OutlinedTextField(
                value = linkedAccount,
                onValueChange = { linkedAccount = it.take(60) },
                label = { Text("Nama Akun Transaksi (kosong = sama dgn nama kartu)") },
                placeholder = { Text("Mis. Kredivo atau Kartu Kredit") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Text("Warna Kartu", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CARD_ACCENTS.forEach { (hex, _) ->
                    val c = parseHexColorOrNull(hex) ?: Color(0xFF1E3A8A)
                    val selected = accentHex.equals(hex, true)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(c)
                            .clickable { accentHex = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(Icons.Default.CheckCircle, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val entity = (initial ?: CreditCardEntity(id = UUID.randomUUID().toString(), name = name.trim())).copy(
                        name = name.trim(),
                        issuer = issuer.trim(),
                        cardType = cardType,
                        lastFour = lastFour,
                        creditLimit = limitStr.toDoubleOrNull() ?: 0.0,
                        billingDay = (billingStr.toIntOrNull() ?: 15).coerceIn(1, 28),
                        dueDay = (dueStr.toIntOrNull() ?: 5).coerceIn(1, 28),
                        linkedAccount = linkedAccount.trim().ifBlank { name.trim() },
                        accentHex = accentHex,
                        active = true
                    )
                    onSave(entity)
                },
                enabled = name.trim().isNotBlank() && (limitStr.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (initial == null) "Simpan Kartu" else "Simpan Perubahan", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PayCardBillSheet(
    summary: CreditCardSummary,
    sources: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (source: String, amount: Double, note: String, advanceInstallments: Boolean) -> Unit
) {
    var source by remember { mutableStateOf(sources.firstOrNull() ?: "BCA") }
    var amountStr by remember { mutableStateOf(summary.estimatedCurrentBill.takeIf { it > 0 }?.toLong()?.toString() ?: "") }
    var note by remember { mutableStateOf("Bayar tagihan ${summary.card.name}") }
    var advanceInst by remember { mutableStateOf(summary.activeInstallments.isNotEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Bayar Tagihan · ${summary.card.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Transfer dari rekening sumber ke akun ${summary.card.effectiveAccount} (otomatis memulihkan sisa limit tanpa mengganggu grafik pengeluaran bulanan).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Bayar dari Dompet / Bank", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sources.take(10).forEach { acc ->
                    val active = acc.equals(source, true)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        onClick = { source = acc }
                    ) {
                        Text(
                            acc,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it.filter(Char::isDigit).take(12) },
                label = { Text("Nominal Pembayaran (Rp)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(120) },
                label = { Text("Catatan") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            if (summary.activeInstallments.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { advanceInst = !advanceInst },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = advanceInst, onCheckedChange = { advanceInst = it })
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Tandai +1 bulan lunas untuk ${summary.activeInstallments.size} cicilan aktif di kartu ini",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Button(
                onClick = {
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) onConfirm(source, amt, note, advanceInst)
                },
                enabled = (amountStr.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Konfirmasi Pembayaran", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InstallmentFormSheet(
    card: CreditCardEntity,
    initial: CreditInstallmentEntity?,
    onDismiss: () -> Unit,
    onSave: (CreditInstallmentEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var totalStr by remember { mutableStateOf(initial?.totalAmount?.takeIf { it > 0 }?.toLong()?.toString() ?: "") }
    var tenorStr by remember { mutableStateOf((initial?.tenorMonths ?: 6).toString()) }
    var paidStr by remember { mutableStateOf((initial?.paidMonths ?: 0).toString()) }
    var rateStr by remember { mutableStateOf(initial?.interestRateMonthly?.takeIf { it > 0 }?.toString() ?: "0") }
    var catatan by remember { mutableStateOf(initial?.catatan ?: "") }

    val totalVal = totalStr.toDoubleOrNull() ?: 0.0
    val tenorVal = (tenorStr.toIntOrNull() ?: 6).coerceIn(1, 120)
    val rateVal = rateStr.replace(",", ".").toDoubleOrNull() ?: 0.0
    val estMonthly = CreditCardCalculator.calculateMonthlyInstallment(totalVal, tenorVal, rateVal)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (initial == null) "Tambah Cicilan · ${card.name}" else "Edit Cicilan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus cicilan", tint = Rose600)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup")
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(80) },
                label = { Text("Nama Barang / Transaksi Cicilan") },
                placeholder = { Text("Mis. Laptop, HP, Tiket Pesawat") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = totalStr,
                onValueChange = { totalStr = it.filter(Char::isDigit).take(12) },
                label = { Text("Total Harga Pokok (Rp)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = tenorStr,
                    onValueChange = { tenorStr = it.filter(Char::isDigit).take(3) },
                    label = { Text("Tenor (bln)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = paidStr,
                    onValueChange = { paidStr = it.filter(Char::isDigit).take(3) },
                    label = { Text("Sudah Bayar") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = rateStr,
                    onValueChange = { rateStr = it.take(6) },
                    label = { Text("Bunga %/bln") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            if (estMonthly > 0.0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Text(
                        "Estimasi cicilan: ${formatRupiah(estMonthly)} / bulan × $tenorVal bulan",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }
            OutlinedTextField(
                value = catatan,
                onValueChange = { catatan = it.take(160) },
                label = { Text("Catatan (opsional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            Button(
                onClick = {
                    val paidVal = (paidStr.toIntOrNull() ?: 0).coerceIn(0, tenorVal)
                    val entity = (initial ?: CreditInstallmentEntity(
                        id = UUID.randomUUID().toString(),
                        cardId = card.id,
                        title = title.trim(),
                        totalAmount = totalVal,
                        startDate = todayIso()
                    )).copy(
                        title = title.trim(),
                        totalAmount = totalVal,
                        tenorMonths = tenorVal,
                        paidMonths = paidVal,
                        monthlyAmount = estMonthly,
                        interestRateMonthly = rateVal,
                        catatan = catatan.trim(),
                        active = paidVal < tenorVal
                    )
                    onSave(entity)
                },
                enabled = title.trim().isNotBlank() && totalVal > 0.0,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (initial == null) "Simpan Cicilan" else "Simpan Perubahan", fontWeight = FontWeight.Bold)
            }
        }
    }
}
