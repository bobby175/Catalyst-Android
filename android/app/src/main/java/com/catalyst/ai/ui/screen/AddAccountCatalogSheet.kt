package com.catalyst.ai.ui.screen

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.catalyst.ai.CatalystApp
import com.catalyst.ai.ui.AccountCatalog
import com.catalyst.ai.ui.AccountGroup
import com.catalyst.ai.ui.AccountLogoBadge
import com.catalyst.ai.ui.AccountStyle
import com.catalyst.ai.ui.canonicalAccountName
import com.catalyst.ai.ui.theme.Emerald100
import com.catalyst.ai.ui.theme.Emerald700

private enum class CatalogFilterTab(val label: String, val group: AccountGroup?) {
    ALL("Semua", null),
    EWALLET("E-Wallet", AccountGroup.EWALLET),
    DIGITAL_BANK("Bank Digital", AccountGroup.DIGITAL_BANK),
    BANK("Bank", AccountGroup.BANK),
    OTHER("Lainnya", AccountGroup.OTHER)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAccountCatalogSheet(
    addedAccounts: Set<String>,
    txAccounts: Set<String> = emptySet(),
    onAdd: (name: String, group: AccountGroup?) -> Unit,
    onRemove: (name: String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf(CatalogFilterTab.ALL) }
    var showCustomForm by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var customGroup by remember { mutableStateOf(AccountGroup.EWALLET) }

    val addedLower = remember(addedAccounts) { addedAccounts.map { it.lowercase() }.toSet() }
    val txLower = remember(txAccounts) { txAccounts.map { it.lowercase() }.toSet() }

    val filtered = remember(query, filterTab) {
        val q = query.trim().lowercase()
        AccountCatalog.filter { style ->
            val matchGroup = filterTab.group == null || style.group == filterTab.group
            val matchQuery = q.isBlank() ||
                style.name.lowercase().contains(q) ||
                style.categoryLabel.lowercase().contains(q) ||
                style.aliases.any { it.lowercase().contains(q) }
            matchGroup && matchQuery
        }
    }

    val grouped = remember(filtered, filterTab, query) {
        if (filterTab == CatalogFilterTab.ALL && query.isBlank()) {
            listOf(
                AccountGroup.EWALLET,
                AccountGroup.DIGITAL_BANK,
                AccountGroup.BANK,
                AccountGroup.OTHER
            ).mapNotNull { g ->
                val list = filtered.filter { it.group == g }
                if (list.isEmpty()) null else g to list
            }
        } else {
            emptyList()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Tambah Dompet & Akun",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pilih E-Wallet, Bank Digital, atau Bank agar muncul di daftar Dompet & Akun.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            SoftSearchPill(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Cari DANA, GoPay, Krom Bank, SeaBank, BCA...",
                showClear = query.isNotBlank(),
                onClear = { query = "" }
            )

            Spacer(Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CatalogFilterTab.entries) { tab ->
                    val selected = tab == filterTab
                    val count = if (tab.group == null) {
                        AccountCatalog.size
                    } else {
                        AccountCatalog.count { it.group == tab.group }
                    }
                    Surface(
                        onClick = { filterTab = tab },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        )
                    ) {
                        Text(
                            text = "${tab.label} ($count)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 420.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (grouped.isNotEmpty()) {
                    grouped.forEach { (group, list) ->
                        item(key = "hdr-${group.name}") {
                            Text(
                                text = "${group.sectionTitle} (${list.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 2.dp)
                            )
                        }
                        items(list, key = { "cat-${it.name}" }) { style ->
                            val isAdded = style.name.lowercase() in addedLower
                            val hasTx = style.name.lowercase() in txLower
                            CatalogAccountRow(
                                style = style,
                                isAdded = isAdded,
                                hasTx = hasTx,
                                onToggle = {
                                    if (isAdded) onRemove(style.name)
                                    else onAdd(style.name, style.group)
                                }
                            )
                        }
                    }
                } else {
                    items(filtered, key = { "flat-${it.name}" }) { style ->
                        val isAdded = style.name.lowercase() in addedLower
                        val hasTx = style.name.lowercase() in txLower
                        CatalogAccountRow(
                            style = style,
                            isAdded = isAdded,
                            hasTx = hasTx,
                            onToggle = {
                                if (isAdded) onRemove(style.name)
                                else onAdd(style.name, style.group)
                            }
                        )
                    }
                }

                // Opsi cepat tambah nama kustom bila belum ada di katalog
                item(key = "custom-account-section") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!showCustomForm && query.isNotBlank() && customName.isBlank()) {
                                            customName = query.trim()
                                        }
                                        showCustomForm = !showCustomForm
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = if (query.isNotBlank()) "Tidak ketemu? Tambah \"${query.trim()}\"" else "Buat Akun / Dompet Kustom",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Untuk koperasi, dompet khusus, atau rekening lain",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = "Buat akun kustom",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(6.dp).size(18.dp)
                                    )
                                }
                            }

                            if (showCustomForm) {
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = customName,
                                    onValueChange = { customName = it },
                                    label = { Text("Nama dompet / bank") },
                                    placeholder = { Text("Misal: Koperasi Kantor / Wise") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(AccountGroup.entries) { grp ->
                                        val sel = grp == customGroup
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                                .clickable { customGroup = grp }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = grp.tabLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        val trimmed = customName.trim()
                                        if (trimmed.isNotBlank()) {
                                            onAdd(trimmed, customGroup)
                                            customName = ""
                                            showCustomForm = false
                                        }
                                    },
                                    enabled = customName.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Tambahkan ke Dompet & Akun", fontWeight = FontWeight.SemiBold)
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
private fun CatalogAccountRow(
    style: AccountStyle,
    isAdded: Boolean,
    hasTx: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isAdded) Emerald700.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AccountLogoBadge(
                accountName = style.name,
                size = 40.dp,
                cornerRadius = 11.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = style.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = style.categoryLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            when {
                isAdded -> {
                    Surface(
                        shape = CircleShape,
                        color = Emerald100
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Check, null, tint = Emerald700, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Ditambahkan",
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald700,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                hasTx -> {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                    ) {
                        Text(
                            text = "Aktif · Pin",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                else -> {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "Tambah",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Chip `+ Tambah` ringkas untuk baris pemilih dompet/bank inline (Catat Transaksi & Transfer).
 */
@Composable
fun AddAccountInlineChip(
    onAccountAdded: (String) -> Unit,
    compactPlusOnly: Boolean = false
) {
    val app = LocalContext.current.applicationContext as? CatalystApp ?: return
    val settings by app.container.settingsRepository.settings.collectAsState()
    val balances by remember {
        app.container.repository.observeAccountBalances()
    }.collectAsState(initial = emptyList())
    var showSheet by remember { mutableStateOf(false) }

    if (compactPlusOnly) {
        Surface(
            onClick = { showSheet = true },
            modifier = Modifier.size(38.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Tambah dompet / bank",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    } else {
        Surface(
            onClick = { showSheet = true },
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Tambah dompet / bank",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Tambah Akun",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    if (showSheet) {
        AddAccountCatalogSheet(
            addedAccounts = settings.addedAccounts.toSet(),
            txAccounts = balances.map { canonicalAccountName(it.akun.ifBlank { "Tunai" }) }.toSet(),
            onAdd = { name, grp ->
                app.container.settingsRepository.addAccount(name, grp)?.let { added ->
                    onAccountAdded(added)
                }
            },
            onRemove = { name ->
                app.container.settingsRepository.removeAccount(name)
            },
            onDismiss = { showSheet = false }
        )
    }
}
