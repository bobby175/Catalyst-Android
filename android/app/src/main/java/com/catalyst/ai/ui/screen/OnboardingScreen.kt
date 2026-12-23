package com.catalyst.ai.ui.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.catalyst.ai.ui.theme.Berry500
import com.catalyst.ai.ui.theme.Berry600
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Orchid500
import com.catalyst.ai.ui.theme.Rose100
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.util.InitialBalanceEntry
import com.catalyst.ai.util.InitialBalanceHelper
import com.catalyst.ai.util.formatRupiah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.SecureRandom

private val OnboardingBgTop = Color(0xFF1A102B)
private val OnboardingBgBottom = Color(0xFF100B1B)
private val OnboardingCardBg = Color(0xFF1D1530)
private val OnboardingFieldBg = Color(0xFF150F24)
private val OnboardingTabBg = Color(0xFF140E22)
private val OnboardingMuted = Color(0xFFB5A9CE)
private val OnboardingPrimaryBrush = Brush.horizontalGradient(listOf(Berry600, Orchid500))

private fun generateSimpleSecret(length: Int = 20): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789"
    val rand = SecureRandom()
    return buildString(length) {
        repeat(length) { append(chars[rand.nextInt(chars.length)]) }
    }
}

private fun copyPlainText(ctx: Context, label: String, text: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private enum class RegisterStep { CHOOSE, CLOUD, INITIAL_BALANCE }

private data class InitialBalanceRowState(
    val wallet: String,
    val amountInput: String = ""
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onLoginBackend: suspend (url: String, secret: String) -> Result<Unit>,
    onVerifyCloud: suspend (url: String, secret: String, geminiKey: String) -> Result<Boolean>,
    onFinishCloudSetup: suspend (url: String, secret: String, geminiKey: String, entries: List<InitialBalanceEntry>, hasExistingData: Boolean) -> Result<Unit>,
    onImportFile: suspend (Uri) -> Result<Unit>,
    onImportJsonText: suspend (String) -> Result<Unit>,
    onFinishLocalSetup: suspend (entries: List<InitialBalanceEntry>) -> Unit,
    onImportSuccess: () -> Unit,
    onScanQr: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Masuk, 1 = Impor Config, 2 = Daftar
    var urlInput by remember { mutableStateOf("") }
    var secretInput by remember { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }
    var pasteJson by remember { mutableStateOf("") }

    // State untuk tab Daftar (mode pilih, wizard Cloud, dan atur saldo awal pertama kali daftar)
    var registerMode by remember { mutableIntStateOf(0) } // 0 = Mode Lokal, 1 = Cloud Google Sheet
    var registerStep by remember { mutableStateOf(RegisterStep.CHOOSE) }
    var verifiedCloudTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var initialRows by remember {
        mutableStateOf(listOf(InitialBalanceRowState(wallet = "Tunai", amountInput = "")))
    }
    var customWalletInput by remember { mutableStateOf("") }

    var regUrl by remember { mutableStateOf("") }
    var regSecret by remember { mutableStateOf(generateSimpleSecret()) }
    var regGeminiKey by remember { mutableStateOf("") }
    var showRegOptional by remember { mutableStateOf(false) }
    var codeCopied by remember { mutableStateOf(false) }
    var secretCopied by remember { mutableStateOf(false) }

    var busy by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val pickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                errorMsg = null
                statusMsg = null
                val r = onImportFile(uri)
                busy = false
                r.fold(
                    onSuccess = { onImportSuccess() },
                    onFailure = { errorMsg = it.message ?: "Gagal mengimpor file." }
                )
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = OnboardingFieldBg,
        unfocusedContainerColor = OnboardingFieldBg,
        focusedBorderColor = Berry500,
        unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedPlaceholderColor = OnboardingMuted.copy(alpha = 0.65f),
        unfocusedPlaceholderColor = OnboardingMuted.copy(alpha = 0.65f),
        focusedLeadingIconColor = Berry500,
        unfocusedLeadingIconColor = OnboardingMuted
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(OnboardingBgTop, OnboardingBgBottom))
            )
    ) {
        // Aura lembut di bagian atas layar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Berry500.copy(alpha = 0.24f),
                            Orchid500.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Logo Catalyst bercahaya
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .shadow(18.dp, RoundedCornerShape(22.dp), ambientColor = Berry500, spotColor = Orchid500)
                    .clip(RoundedCornerShape(22.dp))
                    .background(OnboardingPrimaryBrush),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Wallet,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "Catalyst",
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Kelola keuangan & sinkron otomatis",
                color = OnboardingMuted,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.height(24.dp))

            // Kartu Tab Terpadu (Opsi 1)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = OnboardingCardBg),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    // Segmented 3-Tab Pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(OnboardingTabBg)
                            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(999.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Masuk", "Impor Config", "Daftar").forEachIndexed { idx, label ->
                            val selected = activeTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .then(
                                        if (selected) Modifier.background(OnboardingPrimaryBrush)
                                        else Modifier
                                    )
                                    .clickable(enabled = !busy) {
                                        activeTab = idx
                                        errorMsg = null
                                        statusMsg = null
                                        if (idx != 2) {
                                            registerStep = RegisterStep.CHOOSE
                                            verifiedCloudTarget = null
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    color = if (selected) Color.White else OnboardingMuted,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    when (activeTab) {
                        0 -> {
                            // Tab Masuk: URL Web App + Secret + pintasan QR / File
                            OutlinedTextField(
                                value = urlInput,
                                onValueChange = {
                                    urlInput = it
                                    errorMsg = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = fieldColors,
                                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        val txt = clipboard.getText()?.text.orEmpty().trim()
                                        if (txt.isNotBlank()) {
                                            urlInput = txt
                                            errorMsg = null
                                        }
                                    }) {
                                        Icon(
                                            Icons.Default.ContentPaste,
                                            contentDescription = "Tempel URL",
                                            tint = OnboardingMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                placeholder = { Text("URL Web App Apps Script", fontSize = 13.5.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                            )

                            Spacer(Modifier.height(12.dp))

                            OutlinedTextField(
                                value = secretInput,
                                onValueChange = {
                                    secretInput = it
                                    errorMsg = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = fieldColors,
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { showSecret = !showSecret }) {
                                        Icon(
                                            if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (showSecret) "Sembunyikan" else "Tampilkan",
                                            tint = OnboardingMuted
                                        )
                                    }
                                },
                                placeholder = { Text("Secret / Kata Sandi", fontSize = 13.5.sp) },
                                visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation()
                            )

                            Spacer(Modifier.height(16.dp))

                            GradientActionButton(
                                text = "Masuk Sekarang",
                                loading = busy,
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        errorMsg = null
                                        statusMsg = null
                                        val res = onLoginBackend(urlInput, secretInput)
                                        busy = false
                                        res.fold(
                                            onSuccess = { onImportSuccess() },
                                            onFailure = { errorMsg = it.message ?: "Gagal menghubungkan backend." }
                                        )
                                    }
                                }
                            )

                            Spacer(Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = Color.White.copy(alpha = 0.12f)
                                )
                                Text(
                                    "  atau pindah cepat  ",
                                    color = OnboardingMuted,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = Color.White.copy(alpha = 0.12f)
                                )
                            }

                            Spacer(Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                QuickGlassButton(
                                    icon = Icons.Default.QrCodeScanner,
                                    label = "Scan QR",
                                    modifier = Modifier.weight(1f),
                                    onClick = onScanQr
                                )
                                QuickGlassButton(
                                    icon = Icons.Default.FolderOpen,
                                    label = "File .json",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        errorMsg = null
                                        pickerLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    }
                                )
                            }
                        }

                        1 -> {
                            // Tab Impor Config: Dropzone File + Scan QR + Tempel JSON
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(OnboardingFieldBg)
                                    .border(
                                        1.5.dp,
                                        Orchid500.copy(alpha = 0.55f),
                                        RoundedCornerShape(18.dp)
                                    )
                                    .clickable(enabled = !busy) {
                                        errorMsg = null
                                        pickerLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    }
                                    .padding(horizontal = 16.dp, vertical = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Orchid500.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.CloudDownload,
                                            contentDescription = null,
                                            tint = Orchid500,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        "Pilih File Backup / Config (.json)",
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        "Pulihkan backup Drive atau catalyst-config.json",
                                        color = OnboardingMuted,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            QuickGlassButton(
                                icon = Icons.Default.QrCodeScanner,
                                label = "Scan QR dari HP Lama",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = onScanQr
                            )

                            Spacer(Modifier.height(14.dp))

                            Text(
                                "Atau tempel teks Config JSON",
                                color = OnboardingMuted,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = pasteJson,
                                onValueChange = {
                                    pasteJson = it
                                    errorMsg = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                textStyle = LocalTextStyle.current.copy(fontSize = 12.5.sp),
                                colors = fieldColors.copy(
                                    focusedIndicatorColor = Orchid500
                                ),
                                placeholder = { Text("{\"webhookUrl\":\"https://script.google.com/...\"}") }
                            )

                            Spacer(Modifier.height(12.dp))

                            GradientActionButton(
                                text = "Impor dari Teks JSON",
                                loading = busy,
                                onClick = {
                                    scope.launch {
                                        if (pasteJson.isBlank()) {
                                            errorMsg = "Tempel teks JSON konfigurasi terlebih dahulu."
                                            return@launch
                                        }
                                        busy = true
                                        errorMsg = null
                                        val res = onImportJsonText(pasteJson)
                                        busy = false
                                        res.fold(
                                            onSuccess = { onImportSuccess() },
                                            onFailure = { errorMsg = it.message ?: "Teks JSON tidak valid." }
                                        )
                                    }
                                }
                            )
                        }

                        else -> {
                            // Tab Daftar: Pilihan Mode Lokal vs Wizard Cloud Simple + Atur Saldo Awal
                            when (registerStep) {
                                RegisterStep.CHOOSE -> {
                                    SetupChoiceCard(
                                        selected = registerMode == 0,
                                        icon = Icons.Default.PhoneAndroid,
                                        badge = "Cepat",
                                        badgeColor = Orchid500,
                                        title = "Mulai Mode Lokal",
                                        description = "Langsung catat di HP tanpa server, bisa atur saldo awal & backup kapan saja.",
                                        onClick = { registerMode = 0 }
                                    )

                                    Spacer(Modifier.height(12.dp))

                                    SetupChoiceCard(
                                        selected = registerMode == 1,
                                        icon = Icons.Default.Cloud,
                                        badge = "Sinkron Cloud",
                                        badgeColor = Berry500,
                                        title = "Setup Cloud Google Sheet",
                                        description = "Hubungkan Google Sheet pribadi dalam 2 langkah simpel langsung dari sini.",
                                        onClick = { registerMode = 1 }
                                    )

                                    Spacer(Modifier.height(16.dp))

                                    GradientActionButton(
                                        text = if (registerMode == 0) "Lanjut Atur Saldo Awal →" else "Setup Google Sheet →",
                                        loading = false,
                                        onClick = {
                                            errorMsg = null
                                            statusMsg = null
                                            if (registerMode == 0) {
                                                verifiedCloudTarget = null
                                                registerStep = RegisterStep.INITIAL_BALANCE
                                            } else {
                                                registerStep = RegisterStep.CLOUD
                                            }
                                        }
                                    )
                                }

                                RegisterStep.CLOUD -> {
                                    // Wizard Setup Cloud Simple langsung di Onboarding
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable(enabled = !busy) {
                                                    registerStep = RegisterStep.CHOOSE
                                                    errorMsg = null
                                                    statusMsg = null
                                                }
                                                .padding(end = 8.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Kembali",
                                                tint = OnboardingMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                "Kembali",
                                                color = OnboardingMuted,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Spacer(Modifier.weight(1f))
                                        Text(
                                            "Setup Cepat Cloud",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Spacer(Modifier.height(12.dp))

                                    // Langkah 1: Salin Code.gs & Buka Sheets
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(OnboardingFieldBg)
                                            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                                            .padding(12.dp)
                                    ) {
                                        Column {
                                            Text(
                                                "1. Siapkan Google Sheet",
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                "Buka Google Sheets → Extensions → Apps Script → tempel Code.gs → Deploy Web App (akses: Anyone).",
                                                color = OnboardingMuted,
                                                style = MaterialTheme.typography.bodySmall,
                                                lineHeight = 16.sp
                                            )
                                            Spacer(Modifier.height(10.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                QuickGlassButton(
                                                    icon = if (codeCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                                    label = if (codeCopied) "Disalin ✓" else "Salin Code.gs",
                                                    accentTint = if (codeCopied) Emerald500 else Color.White,
                                                    modifier = Modifier.weight(1f),
                                                    onClick = {
                                                        scope.launch {
                                                            val code = withContext(Dispatchers.IO) {
                                                                runCatching {
                                                                    ctx.assets.open("code.gs").bufferedReader().use { it.readText() }
                                                                }.getOrNull()
                                                            }
                                                            if (!code.isNullOrBlank()) {
                                                                copyPlainText(ctx, "Catalyst Code.gs", code)
                                                                codeCopied = true
                                                                delay(2200L)
                                                                codeCopied = false
                                                            } else {
                                                                errorMsg = "Gagal membaca Code.gs dari aplikasi."
                                                            }
                                                        }
                                                    }
                                                )
                                                QuickGlassButton(
                                                    icon = Icons.Default.OpenInBrowser,
                                                    label = "Buka Sheets",
                                                    modifier = Modifier.weight(1f),
                                                    onClick = {
                                                        val intent = Intent(Intent.ACTION_VIEW, "https://sheets.new".toUri())
                                                        runCatching { ctx.startActivity(intent) }
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(14.dp))

                                    // Langkah 2: Tempel URL & Secret otomatis
                                    Text(
                                        "2. Tempel Link Web App & Hubungkan",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(8.dp))

                                    OutlinedTextField(
                                        value = regUrl,
                                        onValueChange = {
                                            regUrl = it
                                            errorMsg = null
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = fieldColors,
                                        leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                                        trailingIcon = {
                                            IconButton(onClick = {
                                                val txt = clipboard.getText()?.text.orEmpty().trim()
                                                if (txt.isNotBlank()) {
                                                    regUrl = txt
                                                    errorMsg = null
                                                }
                                            }) {
                                                Icon(
                                                    Icons.Default.ContentPaste,
                                                    contentDescription = "Tempel URL",
                                                    tint = OnboardingMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        },
                                        placeholder = { Text("https://script.google.com/.../exec", fontSize = 13.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                                    )

                                    Spacer(Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = regSecret,
                                        onValueChange = {
                                            regSecret = it
                                            errorMsg = null
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = fieldColors,
                                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                        trailingIcon = {
                                            Row {
                                                IconButton(onClick = {
                                                    regSecret = generateSimpleSecret()
                                                    secretCopied = false
                                                    errorMsg = null
                                                }) {
                                                    Icon(
                                                        Icons.Default.Refresh,
                                                        contentDescription = "Acak Secret",
                                                        tint = OnboardingMuted,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(onClick = {
                                                    if (regSecret.isNotBlank()) {
                                                        copyPlainText(ctx, "Catalyst Secret", regSecret)
                                                        scope.launch {
                                                            secretCopied = true
                                                            delay(1800L)
                                                            secretCopied = false
                                                        }
                                                    }
                                                }) {
                                                    Icon(
                                                        if (secretCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                                        contentDescription = "Salin Secret",
                                                        tint = if (secretCopied) Emerald500 else OnboardingMuted,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        },
                                        placeholder = { Text("Secret baru (min. 8 karakter)", fontSize = 13.sp) }
                                    )

                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Secret otomatis didaftarkan ke Apps Script — tidak perlu atur Script Properties manual.",
                                        color = OnboardingMuted,
                                        style = MaterialTheme.typography.labelSmall,
                                        lineHeight = 15.sp
                                    )

                                    Spacer(Modifier.height(8.dp))

                                    // Opsional: Gemini AI Key (terlipat secara default)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showRegOptional = !showRegOptional }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Tambah Gemini AI Key (Opsional)",
                                            color = Orchid500,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            if (showRegOptional) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            tint = Orchid500,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    AnimatedVisibility(visible = showRegOptional) {
                                        Column {
                                            OutlinedTextField(
                                                value = regGeminiKey,
                                                onValueChange = { regGeminiKey = it },
                                                modifier = Modifier.fillMaxWidth(),
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                colors = fieldColors,
                                                leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
                                                trailingIcon = {
                                                    IconButton(onClick = {
                                                        val txt = clipboard.getText()?.text.orEmpty().trim()
                                                        if (txt.isNotBlank()) regGeminiKey = txt
                                                    }) {
                                                        Icon(
                                                            Icons.Default.ContentPaste,
                                                            contentDescription = "Tempel Key",
                                                            tint = OnboardingMuted,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                },
                                                placeholder = { Text("AIzaSy... (gratis di aistudio.google.com)", fontSize = 12.5.sp) }
                                            )
                                            Spacer(Modifier.height(6.dp))
                                        }
                                    }

                                    Spacer(Modifier.height(12.dp))

                                    GradientActionButton(
                                        text = if (busy) "Menghubungkan..." else "Hubungkan & Lanjut",
                                        loading = busy,
                                        onClick = {
                                            scope.launch {
                                                busy = true
                                                errorMsg = null
                                                statusMsg = "Menghubungkan & menyetel secret..."
                                                val verifyRes = onVerifyCloud(regUrl, regSecret, regGeminiKey)
                                                verifyRes.fold(
                                                    onSuccess = { hasExistingData ->
                                                        if (hasExistingData) {
                                                            statusMsg = "Memuat data yang sudah ada..."
                                                            val fin = onFinishCloudSetup(regUrl, regSecret, regGeminiKey, emptyList(), true)
                                                            busy = false
                                                            statusMsg = null
                                                            fin.fold(
                                                                onSuccess = { onImportSuccess() },
                                                                onFailure = { errorMsg = it.message ?: "Gagal menghubungkan Google Sheet." }
                                                            )
                                                        } else {
                                                            busy = false
                                                            statusMsg = null
                                                            verifiedCloudTarget = Triple(regUrl, regSecret, regGeminiKey)
                                                            registerStep = RegisterStep.INITIAL_BALANCE
                                                        }
                                                    },
                                                    onFailure = {
                                                        busy = false
                                                        statusMsg = null
                                                        errorMsg = it.message ?: "Gagal menghubungkan Google Sheet."
                                                    }
                                                )
                                            }
                                        }
                                    )
                                }

                                RegisterStep.INITIAL_BALANCE -> {
                                    // Langkah Atur Saldo Awal pertama kali daftar (opsional, mendukung banyak dompet)
                                    val totalInitial = initialRows.sumOf { InitialBalanceHelper.parseAmountInput(it.amountInput) }
                                    val selectedLower = initialRows.map { it.wallet.trim().lowercase() }.toSet()

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable(enabled = !busy) {
                                                    registerStep = if (verifiedCloudTarget != null) RegisterStep.CLOUD else RegisterStep.CHOOSE
                                                    errorMsg = null
                                                    statusMsg = null
                                                }
                                                .padding(end = 8.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Kembali",
                                                tint = OnboardingMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                "Kembali",
                                                color = OnboardingMuted,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Spacer(Modifier.weight(1f))
                                        Text(
                                            "Atur Saldo Awal 💰",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Spacer(Modifier.height(10.dp))

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(OnboardingFieldBg)
                                            .border(1.dp, Emerald500.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                                            .padding(11.dp)
                                    ) {
                                        Text(
                                            if (verifiedCloudTarget != null) {
                                                "Google Sheet berhasil terhubung ✓ Isi saldo dompet/bank yang kamu punya saat ini agar total saldo langsung akurat (tidak menambah pemasukan bulan ini)."
                                            } else {
                                                "Isi saldo dompet/bank yang kamu punya saat ini agar total saldo langsung akurat. Opsional & tidak menambah pemasukan bulan ini."
                                            },
                                            color = OnboardingMuted,
                                            style = MaterialTheme.typography.bodySmall,
                                            lineHeight = 16.sp
                                        )
                                    }

                                    Spacer(Modifier.height(12.dp))

                                    Text(
                                        "Pilih Dompet / Bank",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(6.dp))

                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        InitialBalanceHelper.QUICK_WALLETS.forEach { w ->
                                            val isSelected = w.lowercase() in selectedLower
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) Berry600.copy(alpha = 0.28f)
                                                        else OnboardingFieldBg
                                                    )
                                                    .border(
                                                        width = 1.dp,
                                                        color = if (isSelected) Berry500 else Color.White.copy(alpha = 0.14f),
                                                        shape = CircleShape
                                                    )
                                                    .clickable(enabled = !busy) {
                                                        initialRows = if (isSelected) {
                                                            initialRows.filterNot { it.wallet.equals(w, ignoreCase = true) }
                                                        } else {
                                                            initialRows + InitialBalanceRowState(wallet = w)
                                                        }
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = if (isSelected) "✓ $w" else "+ $w",
                                                    color = if (isSelected) Color.White else OnboardingMuted,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))

                                    // Tambah dompet kustom jika tidak ada di daftar cepat
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = customWalletInput,
                                            onValueChange = { customWalletInput = it },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = fieldColors,
                                            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                                            placeholder = { Text("Dompet/Bank lain (mis. Jenius)", fontSize = 12.sp) }
                                        )
                                        IconButton(
                                            enabled = !busy && customWalletInput.isNotBlank(),
                                            onClick = {
                                                val clean = com.catalyst.ai.ui.canonicalAccountName(customWalletInput).trim()
                                                if (clean.isNotBlank() && initialRows.none { it.wallet.equals(clean, ignoreCase = true) }) {
                                                    initialRows = initialRows + InitialBalanceRowState(wallet = clean)
                                                }
                                                customWalletInput = ""
                                            },
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (customWalletInput.isNotBlank()) Berry600 else OnboardingFieldBg)
                                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                        ) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription = "Tambah dompet",
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    if (initialRows.isNotEmpty()) {
                                        Spacer(Modifier.height(12.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            initialRows.forEachIndexed { idx, row ->
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(OnboardingFieldBg)
                                                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                                ) {
                                                    Column {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(
                                                                row.wallet,
                                                                color = Color.White,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            IconButton(
                                                                enabled = !busy,
                                                                onClick = {
                                                                    initialRows = initialRows.toMutableList().apply { removeAt(idx) }
                                                                },
                                                                modifier = Modifier.size(26.dp)
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Close,
                                                                    contentDescription = "Hapus ${row.wallet}",
                                                                    tint = OnboardingMuted,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                        Spacer(Modifier.height(6.dp))
                                                        OutlinedTextField(
                                                            value = row.amountInput,
                                                            onValueChange = { raw ->
                                                                val formatted = InitialBalanceHelper.formatThousandsInput(raw)
                                                                initialRows = initialRows.toMutableList().apply {
                                                                    set(idx, row.copy(amountInput = formatted))
                                                                }
                                                            },
                                                            modifier = Modifier.fillMaxWidth(),
                                                            singleLine = true,
                                                            shape = RoundedCornerShape(12.dp),
                                                            colors = fieldColors,
                                                            prefix = {
                                                                Text(
                                                                    "Rp ",
                                                                    color = OnboardingMuted,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                            },
                                                            placeholder = { Text("0", fontSize = 14.sp) },
                                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(12.dp))

                                    // Ringkasan Total Saldo Awal
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(OnboardingFieldBg)
                                            .border(
                                                1.dp,
                                                if (totalInitial > 0.0) Emerald500.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.10f),
                                                RoundedCornerShape(14.dp)
                                            )
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Total Saldo Awal",
                                            color = OnboardingMuted,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            formatRupiah(totalInitial),
                                            color = if (totalInitial > 0.0) Emerald500 else Color.White,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }

                                    Spacer(Modifier.height(14.dp))

                                    fun submitBalances(skipAll: Boolean) {
                                        scope.launch {
                                            busy = true
                                            errorMsg = null
                                            val entries = if (skipAll) {
                                                emptyList()
                                            } else {
                                                InitialBalanceHelper.sanitizeEntries(
                                                    initialRows.map {
                                                        InitialBalanceEntry(
                                                            wallet = it.wallet,
                                                            amount = InitialBalanceHelper.parseAmountInput(it.amountInput)
                                                        )
                                                    }
                                                )
                                            }
                                            val cloud = verifiedCloudTarget
                                            if (cloud != null) {
                                                statusMsg = if (entries.any { it.amount > 0.0 }) "Menyimpan saldo awal ke Cloud..." else "Menyelesaikan setup..."
                                                val res = onFinishCloudSetup(cloud.first, cloud.second, cloud.third, entries, false)
                                                busy = false
                                                statusMsg = null
                                                res.fold(
                                                    onSuccess = { onImportSuccess() },
                                                    onFailure = { errorMsg = it.message ?: "Gagal menyimpan saldo awal." }
                                                )
                                            } else {
                                                statusMsg = if (entries.any { it.amount > 0.0 }) "Menyimpan saldo awal..." else null
                                                onFinishLocalSetup(entries)
                                                busy = false
                                                statusMsg = null
                                            }
                                        }
                                    }

                                    GradientActionButton(
                                        text = when {
                                            busy -> "Menyimpan..."
                                            totalInitial > 0.0 -> "Simpan Saldo & Mulai"
                                            else -> "Mulai Sekarang"
                                        },
                                        loading = busy,
                                        onClick = { submitBalances(skipAll = false) }
                                    )

                                    Spacer(Modifier.height(6.dp))

                                    TextButton(
                                        enabled = !busy,
                                        onClick = { submitBalances(skipAll = true) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            "Lewati, mulai dari Rp 0",
                                            color = OnboardingMuted,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    statusMsg?.let { msg ->
                        Spacer(Modifier.height(12.dp))
                        Text(
                            msg,
                            color = OnboardingMuted,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    errorMsg?.let { msg ->
                        Spacer(Modifier.height(14.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Rose100)
                        ) {
                            Text(
                                msg,
                                modifier = Modifier.padding(12.dp),
                                color = Rose700,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            if (activeTab == 2) {
                Text(
                    text = buildAnnotatedString {
                        append("Sudah punya file backup? ")
                        withStyle(
                            SpanStyle(
                                color = Orchid500,
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline
                            )
                        ) {
                            append("Impor Config")
                        }
                    },
                    color = OnboardingMuted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            activeTab = 1
                            registerStep = RegisterStep.CHOOSE
                            verifiedCloudTarget = null
                            errorMsg = null
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = OnboardingMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Data tersimpan aman di akun pribadimu",
                        color = OnboardingMuted,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun GradientActionButton(
    text: String,
    loading: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !loading,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = Color.White.copy(alpha = 0.6f)
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OnboardingPrimaryBrush, RoundedCornerShape(999.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(text, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                }
            } else {
                Text(text, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
            }
        }
    }
}

@Composable
private fun QuickGlassButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    accentTint: Color = Color.White,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = OnboardingFieldBg,
            contentColor = accentTint
        ),
        border = BorderStroke(1.dp, if (accentTint == Color.White) Color.White.copy(alpha = 0.14f) else accentTint.copy(alpha = 0.5f)),
        contentPadding = PaddingValues(horizontal = 10.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp), tint = accentTint)
        Spacer(Modifier.width(6.dp))
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, color = accentTint)
    }
}

@Composable
private fun SetupChoiceCard(
    selected: Boolean,
    icon: ImageVector,
    badge: String,
    badgeColor: Color,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    val borderBrush = if (selected) {
        Brush.horizontalGradient(listOf(Berry500, Orchid500))
    } else {
        Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.14f)))
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) OnboardingFieldBg else OnboardingFieldBg.copy(alpha = 0.65f))
            .border(if (selected) 1.5.dp else 1.dp, borderBrush, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(badgeColor.copy(alpha = 0.22f))
                            .border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            badge,
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    description,
                    color = OnboardingMuted,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 17.sp
                )
            }
        }
    }
}
