package com.catalyst.ai.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.catalyst.ai.ui.AccountLogoBadge
import com.catalyst.ai.ui.AccountOrderViewModel
import com.catalyst.ai.ui.styleForAccount

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountOrderScreen(
    vm: AccountOrderViewModel,
    onBack: () -> Unit
) {
    val accounts by vm.accountOrder.collectAsState()
    val addedAccounts by vm.addedAccounts.collectAsState()
    val txAccounts by vm.txAccounts.collectAsState()
    val addedLower = remember(addedAccounts) { addedAccounts.map { it.lowercase() }.toSet() }
    val txLower = remember(txAccounts) { txAccounts.map { it.lowercase() }.toSet() }
    val latestAccounts by rememberUpdatedState(accounts)
    val density = LocalDensity.current
    val dragStepPx = with(density) { 82.dp.toPx() }
    var draggingAccount by remember { mutableStateOf<String?>(null) }
    var dragOffsetPx by remember { mutableStateOf(0f) }
    var showAddSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kelola Dompet & Akun") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    Surface(
                        onClick = { showAddSheet = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Tambah dompet",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Tambah",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
        ) {
            Text(
                "Tahan akun, lalu geser naik atau turun untuk mengatur urutan di Dompet & Akun. Tambah E-Wallet / Bank Digital lewat tombol + Tambah.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            if (accounts.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Belum ada dompet atau bank ditambahkan",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Tambahkan DANA, GoPay, OVO, Krom Bank, Bank Jago, SeaBank, atau rekening lainnya supaya muncul di layar Home.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { showAddSheet = true },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pilih E-Wallet & Bank")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(accounts, key = { _, account -> account }) { index, account ->
                        val canRemove = account.lowercase() in addedLower && account.lowercase() !in txLower
                        AccountOrderRow(
                            account = account,
                            position = index + 1,
                            canRemove = canRemove,
                            onRemove = { vm.removeAccount(account) },
                            dragging = draggingAccount == account,
                            dragOffsetPx = if (draggingAccount == account) dragOffsetPx else 0f,
                            modifier = Modifier.pointerInput(account) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingAccount = account
                                        dragOffsetPx = 0f
                                    },
                                    onDragCancel = {
                                        draggingAccount = null
                                        dragOffsetPx = 0f
                                    },
                                    onDragEnd = {
                                        draggingAccount = null
                                        dragOffsetPx = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetPx += dragAmount.y
                                        val currentAccounts = latestAccounts
                                        val currentIndex = currentAccounts.indexOf(account)
                                        when {
                                            dragOffsetPx > dragStepPx / 2 && currentIndex < currentAccounts.lastIndex -> {
                                                vm.moveTo(account, currentIndex + 1)
                                                dragOffsetPx -= dragStepPx
                                            }
                                            dragOffsetPx < -dragStepPx / 2 && currentIndex > 0 -> {
                                                vm.moveTo(account, currentIndex - 1)
                                                dragOffsetPx += dragStepPx
                                            }
                                        }
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddAccountCatalogSheet(
            addedAccounts = addedAccounts.toSet(),
            txAccounts = txAccounts,
            onAdd = { name, grp -> vm.addAccount(name, grp) },
            onRemove = { name -> vm.removeAccount(name) },
            onDismiss = { showAddSheet = false }
        )
    }
}

@Composable
private fun AccountOrderRow(
    account: String,
    position: Int,
    canRemove: Boolean,
    onRemove: () -> Unit,
    dragging: Boolean,
    dragOffsetPx: Float,
    modifier: Modifier = Modifier
) {
    val style = styleForAccount(account)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (dragging) 8.dp else 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = dragOffsetPx
                scaleX = if (dragging) 1.02f else 1f
                scaleY = if (dragging) 1.02f else 1f
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AccountLogoBadge(
                accountName = account,
                size = 42.dp,
                cornerRadius = 12.dp
            )
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(account, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${style.categoryLabel} · Posisi $position",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (canRemove) {
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Hapus dari daftar pilihan",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Icon(
                Icons.Default.Menu,
                contentDescription = "Tahan lalu geser",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
