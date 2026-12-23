package com.catalyst.ai.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.catalyst.ai.data.AccountBalance
import com.catalyst.ai.ui.AccountLogoBadge
import com.catalyst.ai.ui.TransferViewModel
import com.catalyst.ai.ui.rememberActiveAccountOptions
import com.catalyst.ai.ui.styleForAccount
import com.catalyst.ai.util.formatRupiah

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferScreen(
    vm: TransferViewModel,
    onDone: () -> Unit
) {
    val state by vm.state.collectAsState()
    val balances by vm.balances.collectAsState()

    LaunchedEffect(state.saved) { if (state.saved) onDone() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Pindah Saldo", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TransferHero(
                fromAkun = state.fromAkun,
                toAkun = state.toAkun,
                onSwap = vm::swap
            )

            AmountInputTransfer(
                jumlahText = state.jumlahText,
                fromBalance = balances.firstOrNull { it.akun.equals(state.fromAkun, true) },
                onChange = { v -> vm.update { it.copy(jumlahText = v.filter { c -> c.isDigit() }) } }
            )

            SectionTitle("Dari Akun")
            AccountChipRow(
                selected = state.fromAkun,
                balances = balances,
                onSelect = { a -> vm.update { it.copy(fromAkun = a) } }
            )

            SectionTitle("Ke Akun")
            AccountChipRow(
                selected = state.toAkun,
                balances = balances,
                onSelect = { a -> vm.update { it.copy(toAkun = a) } }
            )

            SectionTitle("Detail")
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DateField(
                        value = state.tanggal,
                        onChange = { v -> vm.update { it.copy(tanggal = v) } },
                        label = "Tanggal",
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.deskripsi,
                        onValueChange = { v -> vm.update { it.copy(deskripsi = v) } },
                        label = { Text("Catatan (opsional)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            state.error?.let {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        it,
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            state.syncWarning?.let {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                ) {
                    Text(
                        it,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Button(
                onClick = vm::save,
                enabled = !state.saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                if (state.saving) {
                    Text("Memproses…", fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Default.CheckCircle, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Konfirmasi Transfer", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun TransferHero(fromAkun: String, toAkun: String, onSwap: () -> Unit) {
    val from = styleForAccount(fromAkun)
    val to = styleForAccount(toAkun)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(listOf(from.gradientStart, from.gradientEnd))
                    )
                    .padding(14.dp)
            ) {
                Column {
                    Text("Dari", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AccountLogoBadge(accountName = fromAkun, size = 24.dp, cornerRadius = 7.dp)
                        Spacer(Modifier.width(7.dp))
                        Text(fromAkun, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            IconButton(
                onClick = onSwap,
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.SwapVert, contentDescription = "Tukar", tint = MaterialTheme.colorScheme.onPrimary)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(listOf(to.gradientStart, to.gradientEnd))
                    )
                    .padding(14.dp)
            ) {
                Column {
                    Text("Ke", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AccountLogoBadge(accountName = toAkun, size = 24.dp, cornerRadius = 7.dp)
                        Spacer(Modifier.width(7.dp))
                        Text(toAkun, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AmountInputTransfer(
    jumlahText: String,
    fromBalance: AccountBalance?,
    onChange: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Jumlah Transfer",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    "Rp",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(end = 8.dp, bottom = 4.dp)
                )
                OutlinedTextField(
                    value = jumlahText,
                    onValueChange = { v -> onChange(v.filter { c -> c.isDigit() }) },
                    placeholder = { Text("0", style = MaterialTheme.typography.headlineLarge) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    visualTransformation = RupiahVisualTransformation(),
                    textStyle = MaterialTheme.typography.headlineLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (fromBalance != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "Saldo ${fromBalance.akun}: ${formatRupiah(fromBalance.saldo)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AccountChipRow(
    selected: String,
    balances: List<AccountBalance>,
    onSelect: (String) -> Unit
) {
    val activeOptions = rememberActiveAccountOptions()
    val options = remember(activeOptions, selected) {
        if (selected.isNotBlank() && activeOptions.none { it.equals(selected, true) }) {
            listOf(selected) + activeOptions
        } else {
            activeOptions
        }
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options, key = { it }) { name ->
            val style = styleForAccount(name)
            val active = name.equals(selected, ignoreCase = true)
            val saldo = balances.firstOrNull { it.akun.equals(name, true) }?.saldo
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (active) style.tint else style.background)
                    .border(
                        width = if (active) 0.dp else 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onSelect(name) }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AccountLogoBadge(accountName = name, size = 22.dp, cornerRadius = 6.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (active) Color.White else style.tint
                    )
                }
                if (saldo != null && saldo != 0.0) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        formatRupiah(saldo),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) Color.White.copy(alpha = 0.9f)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item(key = "add-inline-transfer") {
            AddAccountInlineChip(onAccountAdded = onSelect)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
}
