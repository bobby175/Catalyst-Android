package com.catalyst.ai.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.catalyst.ai.network.ScannedReceptionRow
import com.catalyst.ai.ui.EnvelopeViewModel
import com.catalyst.ai.ui.theme.Emerald100
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Rose100
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.ui.theme.brandHeaderBackground
import com.catalyst.ai.util.compressImageUri
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.todayIso
import java.io.File

/**
 * Dialog penuh untuk memindai halaman buku tamu / buku catatan buwuh lama memakai Gemini Vision.
 * Mendukung Kamera langsung maupun Galeri, multi-halaman, pratinjau/koreksi tiap baris,
 * dan simpan sekaligus (batch) ke tab Amplop Masuk atau Kasih Kado.
 */
@Composable
fun ReceptionScanBookDialog(
    vm: EnvelopeViewModel,
    hasGeminiKey: Boolean,
    initialIsGift: Boolean,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val scanState by vm.scanState.collectAsState()
    var targetIsGift by remember(initialIsGift) { mutableStateOf(initialIsGift) }
    var defaultDate by remember { mutableStateOf(todayIso()) }
    var markAsReplied by remember { mutableStateOf(false) }
    var editingRow by remember { mutableStateOf<ScannedReceptionRow?>(null) }
    var pendingCameraUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }

    fun showToast(msg: String) {
        android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_SHORT).show()
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUriStr?.let { Uri.parse(it) }
        val tmpFile = pendingCameraPath?.let { File(it) }
        pendingCameraUriStr = null
        pendingCameraPath = null
        if (ok && uri != null) {
            val bytes = compressImageUri(ctx, uri)
            if (bytes != null) {
                vm.scanBookImage(bytes, isGiftMode = targetIsGift, append = true)
            } else {
                showToast("Gagal membaca foto kamera")
            }
        }
        tmpFile?.let { runCatching { it.delete() } }
    }

    fun startCameraCapture() {
        runCatching {
            val dir = File(ctx.cacheDir, "scan_tmp").apply { mkdirs() }
            val file = File(dir, "book_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            pendingCameraPath = file.absolutePath
            pendingCameraUriStr = uri.toString()
            takePictureLauncher.launch(uri)
        }.onFailure { err ->
            pendingCameraPath = null
            pendingCameraUriStr = null
            showToast("Kamera gagal dibuka: ${err.message ?: "tidak tersedia"}")
        }
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startCameraCapture()
        else showToast("Izin kamera ditolak — silakan aktifkan atau pilih Dari Galeri")
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val bytes = compressImageUri(ctx, uri)
            if (bytes != null) {
                vm.scanBookImage(bytes, isGiftMode = targetIsGift, append = true)
            } else {
                showToast("Gagal membuka gambar dari galeri")
            }
        }
    }

    fun launchCamera() {
        val granted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) startCameraCapture() else camPermLauncher.launch(Manifest.permission.CAMERA)
    }

    val selectedCount = scanState.rows.count { it.selected && it.name.isNotBlank() }

    fun saveBatchNow() {
        vm.saveScannedBatch(
            isGiftMode = targetIsGift,
            defaultDate = defaultDate,
            markAsReplied = markAsReplied,
            onDone = onDismiss
        )
    }

    Dialog(
        onDismissRequest = {
            if (!scanState.loading) {
                vm.clearScanState()
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .brandHeaderBackground(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (!scanState.loading) {
                                    vm.clearScanState()
                                    onDismiss()
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Tutup", tint = Color.White)
                        }
                        Spacer(Modifier.width(4.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "📷 Scan Buku Lama (AI)",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "Foto halaman buku catatan — AI baca semua baris sekaligus",
                                color = Color.White.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (selectedCount > 0 && !scanState.loading) {
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { saveBatchNow() },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Emerald700
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Simpan ($selectedCount)",
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (scanState.rows.isNotEmpty()) {
                    Surface(
                        tonalElevation = 6.dp,
                        shadowElevation = 8.dp,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { vm.clearScanState() },
                                shape = CircleShape
                            ) {
                                Text("Bersihkan")
                            }
                            Button(
                                onClick = { saveBatchNow() },
                                enabled = selectedCount > 0 && !scanState.loading,
                                modifier = Modifier.weight(1f),
                                shape = CircleShape
                            ) {
                                Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Simpan $selectedCount Data ✨", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (!hasGeminiKey) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Rose100),
                        border = BorderStroke(1.dp, Rose700.copy(alpha = 0.35f))
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                "Gemini API Key belum diatur",
                                color = Rose700,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Isi API Key Gemini di Pengaturan Mode Resepsi agar AI bisa membaca tulisan buku lama.",
                                color = Rose700,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenSettings()
                                },
                                shape = CircleShape
                            ) {
                                Text("Isi Gemini Key di Pengaturan")
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // Target Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(false to "📥 Amplop Masuk", true to "🎁 Kasih Kado").forEach { (isGift, label) ->
                        val selected = targetIsGift == isGift
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                )
                                .clickable { targetIsGift = isGift }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Tombol Kamera & Galeri
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { launchCamera() },
                        enabled = hasGeminiKey && !scanState.loading,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (scanState.rows.isEmpty()) "Foto Kamera" else "+ Foto Lagi", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        enabled = hasGeminiKey && !scanState.loading,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Dari Galeri", fontWeight = FontWeight.Bold)
                    }
                }

                if (scanState.loading) {
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "AI sedang membaca baris demi baris buku...",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                scanState.error?.let { err ->
                    Spacer(Modifier.height(8.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Rose100),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            err,
                            color = Rose700,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (scanState.rows.isEmpty() && !scanState.loading) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("📖", fontSize = 36.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Foto Halaman Buku Catatan Lama",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Pastikan tulisan nama, alamat & nominal cukup terang dan tegak. Setelah terbaca, ketuk Simpan di pojok kanan atas atau di bawah.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (scanState.rows.isNotEmpty()) {
                    // Pengaturan Tanggal Default & Status Default untuk hasil batch
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(Modifier.weight(1f)) {
                                    WebSheetTextField(
                                        label = "Tanggal Default (YYYY-MM-DD)",
                                        value = defaultDate,
                                        onValueChange = { defaultDate = it },
                                        placeholder = todayIso()
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        if (targetIsGift) "Status Balas" else "Sudah Dibalas",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Switch(
                                        checked = markAsReplied,
                                        onCheckedChange = { markAsReplied = it }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Terbaca ${scanState.rows.size} baris · Dipilih $selectedCount",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Ketuk baris untuk koreksi",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        itemsIndexed(scanState.rows, key = { _, r -> r.id }) { idx, row ->
                            ScannedBookRowCard(
                                index = idx + 1,
                                row = row,
                                onToggle = {
                                    vm.updateScannedRow(row.id) { it.copy(selected = !it.selected) }
                                },
                                onEdit = { editingRow = row },
                                onDelete = { vm.removeScannedRow(row.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    editingRow?.let { target ->
        EditScannedRowSheet(
            row = target,
            isGiftMode = targetIsGift,
            onDismiss = { editingRow = null },
            onSave = { updated ->
                vm.updateScannedRow(target.id) { updated }
                editingRow = null
            }
        )
    }
}

@Composable
private fun ScannedBookRowCard(
    index: Int,
    row: ScannedReceptionRow,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (row.selected) Emerald100.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            if (row.selected) Emerald700.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = row.selected, onCheckedChange = { onToggle() })
            Column(Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "$index. ${row.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(
                        if (row.amount > 0) formatRupiah(row.amount) else row.detailKado.ifBlank { "-" },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Emerald700,
                        maxLines = 1
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        listOfNotNull(
                            row.address.takeIf { it.isNotBlank() },
                            row.detailKado.takeIf { row.amount > 0 && it.isNotBlank() },
                            row.catatan.takeIf { it.isNotBlank() }
                        ).joinToString(" · ").ifBlank { "-" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (row.tanggal.isNotBlank()) {
                        Text(
                            row.tanggal,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Edit, "Edit", modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.DeleteOutline, "Hapus", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditScannedRowSheet(
    row: ScannedReceptionRow,
    isGiftMode: Boolean,
    onDismiss: () -> Unit,
    onSave: (ScannedReceptionRow) -> Unit
) {
    var name by remember(row.id) { mutableStateOf(row.name) }
    var address by remember(row.id) { mutableStateOf(row.address) }
    var amountDigits by remember(row.id) {
        mutableStateOf(if (row.amount > 0) row.amount.toLong().toString() else "")
    }
    var detailKado by remember(row.id) { mutableStateOf(row.detailKado) }
    var tanggal by remember(row.id) { mutableStateOf(row.tanggal) }
    var catatan by remember(row.id) { mutableStateOf(row.catatan) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Koreksi Baris Scan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Tutup") }
            }
            Spacer(Modifier.height(8.dp))
            WebSheetTextField(label = "Nama", value = name, onValueChange = { name = it }, placeholder = "Nama")
            Spacer(Modifier.height(8.dp))
            WebSheetTextField(label = "Alamat", value = address, onValueChange = { address = it }, placeholder = "Alamat")
            Spacer(Modifier.height(8.dp))
            WebSheetAmountField(
                label = "Nominal (Rp)",
                digits = amountDigits,
                onDigitsChange = { amountDigits = it }
            )
            if (isGiftMode || detailKado.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                WebSheetTextField(
                    label = "Kado / Barang (opsional)",
                    value = detailKado,
                    onValueChange = { detailKado = it },
                    placeholder = "mis. Set piring / blender"
                )
            }
            Spacer(Modifier.height(8.dp))
            WebSheetTextField(
                label = "Tanggal (YYYY-MM-DD, opsional)",
                value = tanggal,
                onValueChange = { tanggal = it },
                placeholder = "Kosongkan untuk pakai tanggal default"
            )
            Spacer(Modifier.height(8.dp))
            WebSheetTextField(
                label = "Catatan",
                value = catatan,
                onValueChange = { catatan = it },
                placeholder = "Opsional"
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    onSave(
                        row.copy(
                            name = name.trim(),
                            address = address.trim(),
                            amount = amountDigits.toDoubleOrNull() ?: 0.0,
                            detailKado = detailKado.trim(),
                            tanggal = tanggal.trim(),
                            catatan = catatan.trim(),
                            selected = true
                        )
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape
            ) {
                Text("Simpan Koreksi", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
