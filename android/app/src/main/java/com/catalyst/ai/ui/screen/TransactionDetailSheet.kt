package com.catalyst.ai.ui.screen

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.catalyst.ai.CatalystApp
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

        if (tx.receiptLocalPath.isNotBlank() || tx.receiptCloudId.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            TransactionReceiptPhotoCard(tx = tx)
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

@Composable
private fun TransactionReceiptPhotoCard(tx: TransactionEntity) {
    val ctx = LocalContext.current
    val container = (ctx.applicationContext as? CatalystApp)?.container
    var bitmap by remember(tx.id, tx.receiptLocalPath, tx.receiptCloudId) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(tx.id, tx.receiptLocalPath, tx.receiptCloudId) { mutableStateOf(true) }
    var showFull by remember { mutableStateOf(false) }

    LaunchedEffect(tx.id, tx.receiptLocalPath, tx.receiptCloudId) {
        if (container == null) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        val path = container.repository.ensureReceiptPhotoLocal(tx)
        bitmap = if (!path.isNullOrBlank()) container.receiptPhotoStore.decodeBitmap(path, 1280) else null
        loading = false
    }

    val isDrive = tx.receiptCloudId.isNotBlank()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    if (isDrive) Icons.Default.CloudDone else Icons.Default.PhoneAndroid,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    if (isDrive) "Foto Struk · Google Drive" else "Foto Struk · Tersimpan Lokal",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (bitmap != null) {
                    Text(
                        "Ketuk perbesar",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            when {
                loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isDrive) "Memuat foto dari Google Drive..." else "Memuat foto...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                bitmap != null -> {
                    Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = "Lampiran foto struk",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showFull = true }
                    )
                }
                else -> {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Image, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Text(
                            "Foto belum bisa dimuat (pastikan online & izin Drive aktif di Apps Script).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showFull && bitmap != null) {
        Dialog(
            onDismissRequest = { showFull = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { showFull = false },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = "Foto struk penuh",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { showFull = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.White)
                }
            }
        }
    }
}
