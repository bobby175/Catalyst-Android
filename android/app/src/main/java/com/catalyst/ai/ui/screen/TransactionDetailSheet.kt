package com.catalyst.ai.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.data.TransactionEntity
import com.catalyst.ai.ui.styleForAccount
import com.catalyst.ai.ui.CategoryIcon
import com.catalyst.ai.ui.styleForCategory
import com.catalyst.ai.ui.theme.Emerald100
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Lavender100
import com.catalyst.ai.ui.theme.Lavender600
import com.catalyst.ai.ui.theme.Rose100
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.util.extractTags
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.longTanggalReadable

/**
 * Sheet detail transaksi (read-only) sebelum pengguna memilih tombol Edit.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TransactionDetailSheet(
    tx: TransactionEntity,
    hideBalance: Boolean = false,
    showSyncStatus: Boolean = false,
    onDismiss: () -> Unit,
    onEdit: () -> Unit
) {
    val isIncome = tx.tipe.equals("Pemasukan", true)
    val isTransfer = tx.kategori.equals("Transfer", true)
    val catStyle = styleForCategory(if (isTransfer) "Transfer" else tx.kategori)
    val accStyle = styleForAccount(tx.akun)
    val tags = remember(tx.deskripsi) { extractTags(tx.deskripsi) }
    var revealed by remember(tx.id, hideBalance) { mutableStateOf(!hideBalance) }

    val (typeLabel, typeTint, typeBg) = when {
        isTransfer -> Triple("Transfer Saldo", Lavender600, Lavender100)
        isIncome -> Triple("Pemasukan", Emerald700, Emerald100)
        else -> Triple("Pengeluaran", Rose700, Rose100)
    }

    val amountText = when {
        !revealed -> "Rp ••••••"
        isIncome -> "+ ${formatRupiah(tx.jumlah)}"
        else -> "− ${formatRupiah(tx.jumlah)}"
    }

    MoneyFormBottomSheet(
        title = "Detail Transaksi 🧾",
        onDismiss = onDismiss
    ) {
        // Banner nominal & identitas utama
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(catStyle.background),
                    contentAlignment = Alignment.Center
                ) {
                    CategoryIcon(catStyle, tint = catStyle.tint, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(typeBg)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = typeTint
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        amountText,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
                        fontWeight = FontWeight.Black,
                        color = typeTint
                    )
                    if (hideBalance) {
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = { revealed = !revealed },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (revealed) "Sembunyikan nominal" else "Lihat nominal",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    tx.merchant.ifBlank { tx.kategori.ifBlank { tx.deskripsi.ifBlank { "(tanpa nama)" } } },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Daftar rincian read-only
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                DetailRow("Tanggal", longTanggalReadable(tx.tanggal))
                if (tx.jam.isNotBlank()) {
                    DetailDivider()
                    DetailRow("Jam", tx.jam.take(5))
                }
                DetailDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Akun / Dompet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accStyle.background)
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            tx.akun.ifBlank { "Tunai" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = accStyle.tint
                        )
                    }
                }
                DetailDivider()
                DetailRow("Kategori", tx.kategori.ifBlank { "-" })
                if (tx.merchant.isNotBlank()) {
                    DetailDivider()
                    DetailRow("Nama / Merchant", tx.merchant)
                }
                if (tx.deskripsi.isNotBlank()) {
                    DetailDivider()
                    DetailRow("Catatan", tx.deskripsi)
                }
                if (tags.isNotEmpty()) {
                    DetailDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            "Tag",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            tags.forEach { tag ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        "#$tag",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                if (tx.sumber.isNotBlank()) {
                    DetailDivider()
                    DetailRow("Sumber", tx.sumber)
                }
                if (showSyncStatus) {
                    DetailDivider()
                    DetailRow(
                        "Status Sync",
                        if (tx.synced) "Tersinkron ke Cloud ✓" else "Belum tersinkron (Lokal)"
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                shape = CircleShape
            ) {
                Text("Tutup", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onEdit,
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Edit, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Edit", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DetailDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}
