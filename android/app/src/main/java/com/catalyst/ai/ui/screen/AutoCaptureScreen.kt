package com.catalyst.ai.ui.screen

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.data.CustomBlockRuleDto
import com.catalyst.ai.data.ScreenCaptureEntity
import com.catalyst.ai.receiver.MacroDroidTransactionReceiver
import com.catalyst.ai.service.MacroDroidParser
import com.catalyst.ai.ui.AutoCaptureUiState
import com.catalyst.ai.ui.AutoCaptureViewModel
import com.catalyst.ai.ui.theme.Emerald100
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Rose100
import com.catalyst.ai.ui.theme.Rose500
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.util.formatRupiah
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoCaptureScreen(
    vm: AutoCaptureViewModel,
    onBack: () -> Unit
) {
    val state by vm.uiState.collectAsState()
    val clipboard = LocalClipboardManager.current
    var proofText by remember { mutableStateOf("") }
    var showManageBlockRules by remember { mutableStateOf(false) }
    var blockTargetCapture by remember { mutableStateOf<ScreenCaptureEntity?>(null) }

    val screenshotLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            vm.analyzeScreenshot(uri)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Catat Otomatis", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("MacroDroid, screenshot & teks bukti", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    TextButton(onClick = { showManageBlockRules = true }) {
                        Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (state.customBlockRules.isNotEmpty()) "Blokir (${state.customBlockRules.size})" else "Blokir",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Integrasi Notifikasi Transaksi via MacroDroid (Broadcast Lokal + HTTP Apps Script)
            item {
                MacroDroidIntegrationCard(
                    state = state,
                    onToggleEnabled = vm::setMacroDroidEnabled,
                    onToggleAutoSave = vm::setMacroDroidAutoSave,
                    onRegenerateToken = vm::regenerateMacroDroidToken,
                    onSetCustomToken = vm::setMacroDroidToken,
                    onSimulate = vm::simulateMacroDroidTest
                )
            }

            // Filter Blokir Mandiri (1-Tap dari riwayat atau tambah kata/pola iklan sendiri)
            item {
                CustomBlockFilterCard(
                    rules = state.customBlockRules,
                    onManage = { showManageBlockRules = true }
                )
            }

            // Analisis Bukti / Screenshot (Aman M-Banking, Tanpa Aksesibilitas / Overlay)
            item {
                SafeProofCaptureCard(
                    processing = state.processingProof,
                    proofText = proofText,
                    statusMessage = state.statusMessage,
                    statusIsError = state.statusIsError,
                    onProofTextChange = { proofText = it },
                    onPasteAndAnalyze = {
                        val pasted = clipboard.getText()?.text.orEmpty()
                        if (pasted.isNotBlank()) {
                            proofText = pasted
                        }
                        vm.analyzeProofText(proofText)
                    },
                    onPickScreenshot = {
                        screenshotLauncher.launch("image/*")
                    }
                )
            }

            // Riwayat bukti & antrean konfirmasi MacroDroid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (state.pendingCount > 0) {
                            "Riwayat Bukti (${state.screenCaptureCount} · ${state.pendingCount} menunggu)"
                        } else {
                            "Riwayat Bukti (${state.screenCaptureCount})"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { vm.clearScreenCaptures() }) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus Riwayat", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            if (state.recentScreenCaptures.isEmpty()) {
                item {
                    EmptyLogItem("Belum ada bukti transaksi atau notifikasi MacroDroid.")
                }
            } else {
                items(state.recentScreenCaptures, key = { it.id }) { capture ->
                    ScreenCaptureLogCard(
                        capture = capture,
                        processing = state.processingProof,
                        onConfirm = { vm.confirmPendingCapture(capture) },
                        onDismiss = { vm.dismissCapture(capture.id) },
                        onBlockPattern = { blockTargetCapture = capture }
                    )
                }
            }
        }
    }

    if (showManageBlockRules) {
        ManageBlockRulesSheet(
            rules = state.customBlockRules,
            onDismiss = { showManageBlockRules = false },
            onAddRule = { pattern, appFilter ->
                vm.addCustomBlockRule(pattern = pattern, appFilter = appFilter)
            },
            onRemoveRule = vm::removeCustomBlockRule,
            onTest = vm::testNotificationBlock
        )
    }

    blockTargetCapture?.let { cap ->
        QuickBlockFromCaptureSheet(
            capture = cap,
            onDismiss = { blockTargetCapture = null },
            onConfirmBlock = { pattern, appFilter, alsoDeleteTx ->
                vm.addCustomBlockRule(
                    pattern = pattern,
                    appFilter = appFilter,
                    deleteTxId = if (alsoDeleteTx) cap.transactionId else null,
                    deleteCaptureId = if (alsoDeleteTx) cap.id else null
                )
                blockTargetCapture = null
            }
        )
    }
}

@Composable
private fun MacroDroidIntegrationCard(
    state: AutoCaptureUiState,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit,
    onRegenerateToken: () -> Unit,
    onSetCustomToken: (String) -> Unit,
    onSimulate: () -> Unit
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showGuide by remember { mutableStateOf(false) }
    var guideTab by remember { mutableIntStateOf(0) } // 0 = Broadcast, 1 = HTTP POST
    var copiedLabel by remember { mutableStateOf<String?>(null) }
    var showEditTokenDialog by remember { mutableStateOf(false) }

    fun copyText(label: String, value: String) {
        clipboard.setText(AnnotatedString(value))
        copiedLabel = label
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Notifikasi via MacroDroid", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    StatusBadge(
                        active = state.macroDroidEnabled,
                        activeText = if (state.macroDroidAutoSave) "Aktif · Simpan Otomatis" else "Aktif · Konfirmasi Dulu",
                        inactiveText = "Nonaktif (Aman untuk M-Banking)"
                    )
                }
                Switch(
                    checked = state.macroDroidEnabled,
                    onCheckedChange = onToggleEnabled
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "MacroDroid menangkap notifikasi bank/e-wallet lalu meneruskannya ke Catalyst tanpa memberi izin Aksesibilitas pada Catalyst. Mendukung Broadcast Intent lokal (offline) & HTTP POST Apps Script.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(visible = state.macroDroidEnabled) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Simpan Otomatis ke Saldo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (state.macroDroidAutoSave) {
                                    "ON: Langsung masuk saldo & sinkron otomatis."
                                } else {
                                    "OFF: Masuk antrean konfirmasi dulu di bawah."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.macroDroidAutoSave,
                            onCheckedChange = onToggleAutoSave
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSimulate,
                            enabled = !state.processingProof,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Uji Simulasi", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showGuide = !showGuide },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(if (showGuide) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (showGuide) "Tutup Panduan" else "Cara Setting", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }

                    AnimatedVisibility(visible = showGuide) {
                        Column(Modifier.padding(top = 12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf("Cara 1 · Broadcast", "Cara 2 · HTTP").forEachIndexed { idx, label ->
                                    val selected = guideTab == idx
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                            .clickable { guideTab = idx }
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            if (guideTab == 0) {
                                Text(
                                    "Di MacroDroid: Trigger [Notification Received → pilih app bank/e-wallet] → Action [Send Intent → Target: Broadcast]. Tips: gunakan tombol Magic Text (...) di MacroDroid agar tidak salah ketik:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                CopyFieldRow("Action", MacroDroidTransactionReceiver.ACTION_MACRODROID_NOTIFICATION, ::copyText)
                                CopyFieldRow("Package", ctx.packageName, ::copyText)
                                CopyFieldRow("Flags (wajib agar jalan di background)", "32", ::copyText)
                                CopyFieldRow(
                                    label = "Token Keamanan",
                                    value = state.macroDroidToken.ifBlank { "(belum dibuat)" },
                                    onCopy = ::copyText,
                                    trailingAction = {
                                        Row {
                                            IconButton(onClick = { showEditTokenDialog = true }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Default.Edit, contentDescription = "Ubah Token Manual", modifier = Modifier.size(16.dp))
                                            }
                                            IconButton(onClick = onRegenerateToken, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Default.Refresh, contentDescription = "Reset Token", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                )
                                val extrasTemplate = """
                                    token = ${state.macroDroidToken}
                                    app = {not_app_name}
                                    package = {not_app_package}
                                    title = {not_title}
                                    text = {notification}
                                """.trimIndent()
                                CopyFieldRow("Extras (5 field String)", extrasTemplate, ::copyText)

                                Spacer(Modifier.height(8.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        "Penting untuk HP Xiaomi / HyperOS / OPPO / Vivo",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        "Aktifkan 'Mulai otomatis di latar belakang (Background autostart)' & 'Tanpa pembatasan baterai' untuk Catalyst dan MacroDroid agar notifikasi tetap masuk saat aplikasi ditutup.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = {
                                            val intent = Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.fromParts("package", ctx.packageName, null)
                                            )
                                            runCatching { ctx.startActivity(intent) }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.Settings, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Buka Info Aplikasi Catalyst", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            } else {
                                Text(
                                    "Di MacroDroid: Action [HTTP Request → Method: POST · Content-Type: application/json] ke Web App Apps Script. Tips: gunakan tombol Magic Text (...) di MacroDroid:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                CopyFieldRow(
                                    label = "URL Web App",
                                    value = state.webhookUrl.ifBlank { "(Atur backend dulu di Setting Backend)" },
                                    onCopy = ::copyText
                                )
                                val jsonBody = """
                                    {
                                      "secret": "${state.webhookSecret.ifBlank { "WEBHOOK_SECRET" }}",
                                      "action": "ingestNotification",
                                      "app": "{not_app_name}",
                                      "package": "{not_app_package}",
                                      "title": "{not_title}",
                                      "text": "{notification}"
                                    }
                                """.trimIndent()
                                CopyFieldRow("JSON Body", jsonBody, ::copyText)
                            }

                            copiedLabel?.let { lbl ->
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "✓ $lbl disalin ke clipboard.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Emerald700,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditTokenDialog) {
        var tokenDraft by remember(state.macroDroidToken) { mutableStateOf(state.macroDroidToken) }
        AlertDialog(
            onDismissRequest = { showEditTokenDialog = false },
            title = { Text("Ubah Token MacroDroid") },
            text = {
                Column {
                    Text(
                        "Tempel token lama dari MacroDroid agar tidak perlu mengubah ulang macro di MacroDroid.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = tokenDraft,
                        onValueChange = { tokenDraft = it.trim() },
                        label = { Text("Token (min. 6 karakter)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSetCustomToken(tokenDraft)
                        showEditTokenDialog = false
                    },
                    enabled = tokenDraft.trim().length >= 6
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showEditTokenDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun CopyFieldRow(
    label: String,
    value: String,
    onCopy: (String, String) -> Unit,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            trailingAction?.invoke()
            TextButton(
                onClick = { onCopy(label, value) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(28.dp)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Salin", style = MaterialTheme.typography.labelSmall)
            }
        }
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 15.sp
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SafeProofCaptureCard(
    processing: Boolean,
    proofText: String,
    statusMessage: String?,
    statusIsError: Boolean,
    onProofTextChange: (String) -> Unit,
    onPasteAndAnalyze: () -> Unit,
    onPickScreenshot: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Emerald500.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = Emerald500)
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text("Analisis Screenshot & Bukti", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    StatusBadge(
                        active = true,
                        activeText = "Aman M-Banking (Tanpa Aksesibilitas & Overlay)",
                        inactiveText = ""
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                "Tidak menggunakan layanan Aksesibilitas maupun Overlay agar aplikasi M-Banking tidak mendeteksi sebagai ancaman keamanan. Pilih gambar screenshot bukti transfer atau tempel teks mutasi di bawah.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = onPickScreenshot,
                enabled = !processing,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500)
            ) {
                if (processing) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Menganalisis...")
                } else {
                    Icon(Icons.Default.Image, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Pilih Screenshot Bukti Transaksi")
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = proofText,
                onValueChange = onProofTextChange,
                placeholder = { Text("Atau tempel teks bukti transfer / SMS bank di sini...", style = MaterialTheme.typography.bodySmall) },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 4,
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onPasteAndAnalyze,
                enabled = !processing,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.ContentPaste, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (proofText.isBlank()) "Tempel & Analisis Teks" else "Analisis & Simpan Teks")
            }

            statusMessage?.let { msg ->
                Spacer(Modifier.height(10.dp))
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (statusIsError) Rose100 else Emerald100
                    )
                ) {
                    Text(
                        msg,
                        modifier = Modifier.padding(10.dp),
                        color = if (statusIsError) Rose700 else Emerald700,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(active: Boolean, activeText: String, inactiveText: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(top = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (active) Emerald500 else Rose500)
        )
        Text(
            if (active) activeText else inactiveText,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) Emerald500 else Rose500,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ScreenCaptureLogCard(
    capture: ScreenCaptureEntity,
    processing: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onBlockPattern: () -> Unit
) {
    val isIncome = capture.parsedType.equals("Pemasukan", ignoreCase = true)
    val color = if (isIncome) Emerald500 else Rose500
    val sign = if (isIncome) "+" else "-"
    val sourceLabel = MacroDroidParser.extractSourceLabel(capture.appPackage)
    val walletLabel = MacroDroidParser.extractWalletFromSourceMeta(capture.appPackage)
    val sourceBadge = if (sourceLabel == "MacroDroid" && walletLabel != "Lainnya") {
        "$sourceLabel · $walletLabel"
    } else {
        sourceLabel
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (!capture.autoSaved) BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.65f)) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    capture.parsedMerchant.ifBlank { "Bukti Transaksi" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (capture.parsedAmount > 0) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "$sign ${formatRupiah(capture.parsedAmount)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                "Kategori: ${capture.parsedKategori} • ${capture.parsedDeskripsi}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${formatTimestamp(capture.timestamp)} • $sourceBadge",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )

                if (capture.autoSaved) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                            onClick = onBlockPattern
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Default.Block, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(12.dp))
                                Text("Blokir", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Emerald500, modifier = Modifier.size(14.dp))
                            Text("Tersimpan", style = MaterialTheme.typography.labelSmall, color = Emerald500, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(14.dp))
                        Text("Menunggu Konfirmasi", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB45309), fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (!capture.autoSaved) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onBlockPattern,
                        enabled = !processing,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Block, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(4.dp))
                        Text("Blokir", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !processing,
                        modifier = Modifier.weight(0.9f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Text("Abaikan", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onConfirm,
                        enabled = !processing,
                        modifier = Modifier.weight(1.3f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Text("Simpan", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomBlockFilterCard(
    rules: List<CustomBlockRuleDto>,
    onManage: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        onClick = onManage
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "Filter Blokir Mandiri",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (rules.isEmpty()) {
                        "Blokir iklan/notif tertentu dengan 1 tap dari riwayat — otomatis sinkron Cloud."
                    } else {
                        "${rules.size} aturan aktif · ${rules.take(2).joinToString(", ") { "\"${it.pattern}\"" }}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onManage,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("Atur", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickBlockFromCaptureSheet(
    capture: ScreenCaptureEntity,
    onDismiss: () -> Unit,
    onConfirmBlock: (pattern: String, appFilter: String, alsoDeleteTx: Boolean) -> Unit
) {
    val walletHint = remember(capture.appPackage) {
        MacroDroidParser.extractWalletFromSourceMeta(capture.appPackage)
            .takeUnless { it.equals("Lainnya", ignoreCase = true) }
            .orEmpty()
    }
    val suggested = remember(capture.id) {
        MacroDroidParser.suggestBlockPattern(
            rawText = capture.rawText,
            merchant = capture.parsedMerchant,
            deskripsi = capture.parsedDeskripsi
        )
    }
    var pattern by remember(capture.id) { mutableStateOf(suggested) }
    var limitToApp by remember(capture.id) { mutableStateOf(walletHint.isNotBlank()) }
    var alsoDeleteTx by remember(capture.id) { mutableStateOf(!capture.transactionId.isNullOrBlank()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Block, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Blokir Notifikasi Serupa",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup")
                }
            }
            Text(
                "Jika ke depan ada notifikasi yang mengandung frasa di bawah ini, Catalyst akan otomatis mengabaikannya (tanpa update aplikasi).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = pattern,
                onValueChange = { pattern = it.take(120) },
                label = { Text("Kata / frasa yang diblokir") },
                placeholder = { Text("Mis. limit buat kamu, cicilan, promo...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            if (walletHint.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { limitToApp = !limitToApp },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = limitToApp, onCheckedChange = { limitToApp = it })
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Berlaku khusus untuk $walletHint saja (tidak memblokir app lain)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            if (!capture.transactionId.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { alsoDeleteTx = !alsoDeleteTx },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = alsoDeleteTx, onCheckedChange = { alsoDeleteTx = it })
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Sekalian hapus transaksi yang terlanjur tercatat (${formatRupiah(capture.parsedAmount)})",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        onConfirmBlock(
                            pattern.trim(),
                            if (limitToApp) walletHint else "",
                            alsoDeleteTx
                        )
                    },
                    enabled = pattern.trim().length >= 2,
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Blokir Pola Ini", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManageBlockRulesSheet(
    rules: List<CustomBlockRuleDto>,
    onDismiss: () -> Unit,
    onAddRule: (pattern: String, appFilter: String) -> Unit,
    onRemoveRule: (id: String) -> Unit,
    onTest: (appName: String, text: String) -> Pair<Boolean, String>
) {
    var newPattern by remember { mutableStateOf("") }
    var newApp by remember { mutableStateOf("") }
    var testText by remember { mutableStateOf("") }
    var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Filter Blokir Mandiri (${rules.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }
                Text(
                    "Aturan ini otomatis tersinkron ke Cloud & dipakai sebelum notifikasi diproses AI.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tambah Aturan Baru", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = newPattern,
                            onValueChange = { newPattern = it.take(120) },
                            label = { Text("Kata / frasa iklan yang diblokir") },
                            placeholder = { Text("Mis. klik buat cek, dana kaget, paylater") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = newApp,
                            onValueChange = { newApp = it.take(60) },
                            label = { Text("Khusus app (opsional, kosong = semua)") },
                            placeholder = { Text("Mis. GoPay, DANA, Bank Jago") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Button(
                            onClick = {
                                if (newPattern.trim().length >= 2) {
                                    onAddRule(newPattern.trim(), newApp.trim())
                                    newPattern = ""
                                    newApp = ""
                                }
                            },
                            enabled = newPattern.trim().length >= 2,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Simpan Aturan Blokir", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (rules.isEmpty()) {
                item {
                    Text(
                        "Belum ada aturan blokir mandiri. Tambahkan di atas atau tekan tombol \"Blokir\" pada riwayat notifikasi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(rules, key = { it.id }) { rule ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("\"${rule.pattern}\"", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (rule.appFilter.isBlank()) "Berlaku di semua aplikasi" else "Khusus: ${rule.appFilter}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onRemoveRule(rule.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus aturan", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(Modifier.height(4.dp))
                Text("Uji Filter Notifikasi", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = testText,
                    onValueChange = { testText = it; testResult = null },
                    label = { Text("Tempel contoh teks notifikasi") },
                    placeholder = { Text("Mis. Limit buat kamu bayar QRIS nambah Rp500.000") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { testResult = onTest(newApp, testText) },
                    enabled = testText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cek Apakah Terblokir")
                }
                testResult?.let { (blocked, msg) ->
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (blocked) Emerald100.copy(alpha = 0.65f) else Rose100.copy(alpha = 0.65f)
                    ) {
                        Text(
                            msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (blocked) Emerald700 else Rose700,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLogItem(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID"))
    return sdf.format(Date(timestamp))
}
