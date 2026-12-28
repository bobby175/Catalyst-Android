package com.catalyst.ai.ui.screen

import android.content.ClipData
import android.content.ClipboardManager as AndroidClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.catalyst.ai.notification.SuccessNotifier
import com.catalyst.ai.notification.needsNotificationRuntimePermission
import com.catalyst.ai.notification.openAppNotificationSettings
import com.catalyst.ai.ui.SettingsViewModel
import com.catalyst.ai.ui.theme.Emerald100
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Rose100
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.ui.theme.brandHeaderBackground
import com.catalyst.ai.util.InitialBalanceEntry
import com.catalyst.ai.util.InitialBalanceHelper
import com.catalyst.ai.util.formatRupiah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val DASHBOARD_WEB_URL = "https://dashboard-catat-keuangan.vercel.app/"

private fun copyAssetCodeGs(ctx: Context): Boolean = runCatching {
    val code = ctx.assets.open("code.gs").bufferedReader().use { it.readText() }
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as AndroidClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("Catalyst Code.gs", code))
    true
}.getOrDefault(false)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    vm: SettingsViewModel,
    onOpenCode: () -> Unit,
    onShowQr: () -> Unit = {},
    onOpenAutoCapture: () -> Unit = {},
    onOpenBackendSettings: () -> Unit = {},
    onOpenEnvelopes: () -> Unit = {},
    onOpenBusiness: () -> Unit = {},
    onBeforeModeToggle: () -> Unit = {}
) {
    val state by vm.state.collectAsState()
    val clipboard = LocalClipboardManager.current
    val ctx = LocalContext.current

    var showResetDialog by remember { mutableStateOf(false) }
    var showResetDataDialog by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showDisablePinDialog by remember { mutableStateOf(false) }
    var showWidgetGallery by remember { mutableStateOf(false) }

    // State lipat/buka baris opsional agar Pengaturan tetap ringkas
    var expandNotif by remember { mutableStateOf(false) }
    var expandGemini by remember { mutableStateOf(false) }
    var expandBackup by remember { mutableStateOf(false) }
    var expandAdvanced by remember { mutableStateOf(false) }
    var floatingToast by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    LaunchedEffect(floatingToast) {
        if (floatingToast != null) {
            delay(2800L)
            floatingToast = null
        }
    }

    LaunchedEffect(Unit) {
        vm.refreshFromRepo()
    }

    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importFromUri(uri)
    }

    val backupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) vm.backupToUri(uri)
    }

    val restoreBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.restoreBackupFromUri(ctx, uri)
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LaunchedEffect(state.importResult, state.importing) {
            if (state.importResult != null && !state.importing) {
                delay(if (state.importError) 6000L else 4000L)
                vm.consumeImportResult()
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            item {
                HeaderHero(
                    isBackendConfigured = state.isBackendConfigured,
                    hasGeminiKey = state.geminiKey.isNotBlank(),
                    businessMode = state.businessModeEnabled,
                    onSelectBusinessMode = { enable ->
                        if (enable != state.businessModeEnabled) {
                            onBeforeModeToggle()
                            vm.setBusinessMode(enable)
                        }
                    }
                )
            }

            if (state.businessModeEnabled) {
                // ======================================================
                // MODE BISNIS AKTIF: Pengaturan khusus Mode Bisnis
                // ======================================================
                item { SectionLabel("Link Spreadsheet Bisnis") }
                item {
                    BusinessLinkSettingsCard(
                        state = state,
                        vm = vm,
                        clipboard = clipboard,
                        onOpenCode = onOpenCode,
                        onOpenBusiness = onOpenBusiness
                    )
                }

                item { SectionLabel("AI & Tampilan") }
                item {
                    SettingsCard {
                        ExpandableSettingsRow(
                            title = "Gemini AI (Scan Nota & Struk Usaha)",
                            subtitle = if (state.geminiKey.isNotBlank()) "Siap baca nota & faktur usaha"
                            else "Isi API Key gratis untuk scan nota usaha",
                            icon = Icons.Default.AutoAwesome,
                            badgeText = if (state.geminiKey.isNotBlank()) "Aktif ✓" else "Opsional",
                            badgeActive = state.geminiKey.isNotBlank(),
                            expanded = expandGemini,
                            onToggle = { expandGemini = !expandGemini }
                        ) {
                            CompactGeminiForm(
                                key = state.geminiKey,
                                saved = state.geminiSaved,
                                validating = state.geminiValidating,
                                resultMessage = state.geminiResult,
                                isError = state.geminiError,
                                clipboard = clipboard,
                                onChange = { v ->
                                    vm.update {
                                        it.copy(
                                            geminiKey = v,
                                            geminiSaved = false,
                                            geminiResult = null,
                                            geminiError = false
                                        )
                                    }
                                },
                                onSave = vm::saveGeminiKey
                            )
                        }

                        HorizontalDivider(Modifier.padding(vertical = 4.dp))

                        ThemeSectionContent(
                            current = state.themeMode,
                            onChange = vm::setThemeMode,
                            currentPalette = state.themePalette,
                            onChangePalette = vm::setThemePalette
                        )

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(10.dp))

                        SecuritySectionContent(
                            pinEnabled = state.pinEnabled,
                            autoLockMinutes = state.autoLockMinutes,
                            biometricEnabled = state.biometricEnabled,
                            onSetPin = { showSetPinDialog = true },
                            onChangePin = { showChangePinDialog = true },
                            onDisablePin = { showDisablePinDialog = true },
                            onChangeAutoLock = vm::setAutoLockMinutes,
                            onChangeBiometric = vm::setBiometricEnabled
                        )
                    }
                }

                item { SectionLabel("Data & Backup") }
                item {
                    SettingsCard {
                        ExpandableSettingsRow(
                            title = "Backup & Pindah HP",
                            subtitle = "Google Drive, Pulihkan, QR & Config",
                            icon = Icons.Default.CloudUpload,
                            expanded = expandBackup,
                            onToggle = { expandBackup = !expandBackup }
                        ) {
                            CompactBackupContent(
                                working = state.backupWorking,
                                result = state.backupResult,
                                resultIsError = state.backupError,
                                showConfigShare = state.shouldShowBackendInSettings ||
                                    state.businessWebhookUrl.isNotBlank() ||
                                    state.geminiKey.isNotBlank(),
                                onBackupToDrive = {
                                    val timestamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
                                        .format(java.util.Date())
                                    backupLauncher.launch("catalyst-backup-$timestamp.json")
                                },
                                onShareBackupToDrive = { vm.shareBackupToDrive(ctx) },
                                onRestoreBackup = {
                                    restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onShare = { ctx.startActivity(vm.buildShareIntent()) },
                                onPickFile = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                onShowQr = onShowQr
                            )
                        }
                    }
                }
            } else {
                // ======================================================
                // MODE KEUANGAN: Ringkas, bersih, tanpa menu Resepsi
                // ======================================================
                item { SectionLabel("Umum") }
                item {
                    SettingsCard {
                        ThemeSectionContent(
                            current = state.themeMode,
                            onChange = vm::setThemeMode,
                            currentPalette = state.themePalette,
                            onChangePalette = vm::setThemePalette
                        )

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(10.dp))

                        SecuritySectionContent(
                            pinEnabled = state.pinEnabled,
                            autoLockMinutes = state.autoLockMinutes,
                            biometricEnabled = state.biometricEnabled,
                            onSetPin = { showSetPinDialog = true },
                            onChangePin = { showChangePinDialog = true },
                            onDisablePin = { showDisablePinDialog = true },
                            onChangeAutoLock = vm::setAutoLockMinutes,
                            onChangeBiometric = vm::setBiometricEnabled
                        )

                        Spacer(Modifier.height(6.dp))
                        HorizontalDivider()

                        val notifSummary = when {
                            state.successNotifEnabled && state.reminderEnabled -> "Notif aktif · Reminder ${state.reminderTime}"
                            state.successNotifEnabled -> "Notifikasi pencatatan aktif"
                            state.reminderEnabled -> "Reminder harian ${state.reminderTime}"
                            else -> "Nonaktif"
                        }
                        ExpandableSettingsRow(
                            title = "Notifikasi & Reminder",
                            subtitle = notifSummary,
                            icon = Icons.Default.Notifications,
                            expanded = expandNotif,
                            onToggle = { expandNotif = !expandNotif }
                        ) {
                            NotificationsContent(
                                successEnabled = state.successNotifEnabled,
                                reminderEnabled = state.reminderEnabled,
                                reminderTime = state.reminderTime,
                                hasGeminiKey = state.geminiKey.isNotBlank(),
                                onSuccessChange = vm::setSuccessNotifEnabled,
                                onSendSampleSuccess = vm::sendSampleSuccessNotif,
                                onReminderChange = { en, t -> vm.setReminder(ctx, en, t) },
                                onSendSampleReminder = { vm.sendSampleReminder(ctx) }
                            )
                        }
                    }
                }

                item { SectionLabel("Sinkronisasi & AI") }
                item {
                    SettingsCard {
                        NavRow(
                            title = "Google Sheet & Cloud",
                            subtitle = if (state.isBackendConfigured) {
                                "Terhubung · Kelola URL, Secret & Telegram"
                            } else {
                                "Mode Lokal · Hubungkan ke Google Sheet"
                            },
                            icon = if (state.isBackendConfigured) Icons.Default.Cloud else Icons.Default.PhoneAndroid,
                            badgeText = if (state.isBackendConfigured) "Cloud ✓" else "Lokal",
                            badgeActive = state.isBackendConfigured,
                            onClick = onOpenBackendSettings
                        )

                        HorizontalDivider()

                        ExpandableSettingsRow(
                            title = "Gemini AI",
                            subtitle = if (state.geminiKey.isNotBlank()) "Scan struk, suara & insight aktif"
                            else "Opsional untuk scan struk & suara AI",
                            icon = Icons.Default.AutoAwesome,
                            badgeText = if (state.geminiKey.isNotBlank()) "Aktif ✓" else "Opsional",
                            badgeActive = state.geminiKey.isNotBlank(),
                            expanded = expandGemini,
                            onToggle = { expandGemini = !expandGemini }
                        ) {
                            CompactGeminiForm(
                                key = state.geminiKey,
                                saved = state.geminiSaved,
                                validating = state.geminiValidating,
                                resultMessage = state.geminiResult,
                                isError = state.geminiError,
                                clipboard = clipboard,
                                onChange = { v ->
                                    vm.update {
                                        it.copy(
                                            geminiKey = v,
                                            geminiSaved = false,
                                            geminiResult = null,
                                            geminiError = false
                                        )
                                    }
                                },
                                onSave = vm::saveGeminiKey
                            )
                        }

                        HorizontalDivider()

                        NavRow(
                            title = "Catat Otomatis (MacroDroid)",
                            subtitle = "Notifikasi M-Banking & E-Wallet otomatis",
                            icon = Icons.Default.Image,
                            onClick = onOpenAutoCapture
                        )

                        if (state.isBackendConfigured) {
                            HorizontalDivider()
                            NavRow(
                                title = "Buka Dashboard Web",
                                subtitle = "dashboard-catat-keuangan.vercel.app",
                                icon = Icons.Default.Language,
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, DASHBOARD_WEB_URL.toUri())
                                    runCatching { ctx.startActivity(intent) }
                                }
                            )
                        }
                    }
                }

                item { SectionLabel("Data & Lainnya") }
                item {
                    SettingsCard {
                        ExpandableSettingsRow(
                            title = "Backup & Pindah HP",
                            subtitle = "Google Drive, Pulihkan, QR & Config",
                            icon = Icons.Default.CloudUpload,
                            expanded = expandBackup,
                            onToggle = { expandBackup = !expandBackup }
                        ) {
                            CompactBackupContent(
                                working = state.backupWorking,
                                result = state.backupResult,
                                resultIsError = state.backupError,
                                showConfigShare = state.shouldShowBackendInSettings || state.geminiKey.isNotBlank(),
                                onBackupToDrive = {
                                    val timestamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
                                        .format(java.util.Date())
                                    backupLauncher.launch("catalyst-backup-$timestamp.json")
                                },
                                onShareBackupToDrive = { vm.shareBackupToDrive(ctx) },
                                onRestoreBackup = {
                                    restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onShare = { ctx.startActivity(vm.buildShareIntent()) },
                                onPickFile = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                onShowQr = onShowQr
                            )
                        }

                        HorizontalDivider()

                        ExpandableSettingsRow(
                            title = "Lanjutan",
                            subtitle = "Reset data ke 0, Tentang pembuat & Pengaturan",
                            icon = Icons.Default.Tune,
                            expanded = expandAdvanced,
                            onToggle = { expandAdvanced = !expandAdvanced }
                        ) {
                            InstagramRow()
                            HorizontalDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        vm.clearDataResetError()
                                        showResetDataDialog = true
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Rose100),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.RestartAlt, null, tint = Rose700, modifier = Modifier.size(19.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Reset Data & Mulai dari 0",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        "Kosongkan semua data & atur saldo awal (link tetap sama)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            HorizontalDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showResetDialog = true }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Rose100),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.ErrorOutline, null, tint = Rose700, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Reset Semua Pengaturan",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        "Hapus URL, secret, API key & kembali ke setup awal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            state.importResult?.let { msg ->
                item {
                    ImportResultBanner(
                        message = msg,
                        isError = state.importError,
                        loading = state.importing
                    )
                }
            }

            item { SectionLabel("Aplikasi") }
            item {
                val appContainer = (ctx.applicationContext as com.catalyst.ai.CatalystApp).container
                val availableUpdate by appContainer.availableUpdate.collectAsState()
                val updateDownloadState by appContainer.updateDownloadState.collectAsState()
                val updateScope = rememberCoroutineScope()
                var checkingUpdate by remember { mutableStateOf(false) }

                LaunchedEffect(updateDownloadState) {
                    val ready = updateDownloadState as? com.catalyst.ai.network.UpdateDownloadState.ReadyToInstall
                    if (ready != null && appContainer.consumeAutoInstallPrompt(ready.filePath)) {
                        when (appContainer.installDownloadedUpdate(ctx, ready.filePath)) {
                            com.catalyst.ai.network.InstallLaunchResult.NEEDS_INSTALL_PERMISSION ->
                                floatingToast = ("Aktifkan 'Izinkan dari sumber ini', lalu tekan Pasang." to false)
                            com.catalyst.ai.network.InstallLaunchResult.FAILED ->
                                floatingToast = ("Gagal membuka installer. Tekan Pasang untuk mencoba lagi." to true)
                            else -> Unit
                        }
                    }
                }

                SettingsCard {
                    NavRow(
                        title = "Widget Layar Utama",
                        subtitle = "${com.catalyst.ai.widget.WidgetCatalog.all.size} widget semua fitur · Pasang ke Home Screen",
                        icon = Icons.Default.Widgets,
                        onClick = { showWidgetGallery = true }
                    )
                    HorizontalDivider()
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Download,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Pembaruan Aplikasi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                when (val dl = updateDownloadState) {
                                    is com.catalyst.ai.network.UpdateDownloadState.Downloading ->
                                        "Mengunduh v${dl.versionName} · ${dl.progressLabel()}"
                                    is com.catalyst.ai.network.UpdateDownloadState.ReadyToInstall ->
                                        "✅ v${dl.versionName} siap dipasang · APK otomatis terhapus setelah install"
                                    else -> availableUpdate?.let {
                                        "✨ v${it.versionName} tersedia · Terpasang v${com.catalyst.ai.BuildConfig.VERSION_NAME}"
                                    } ?: "Catalyst v${com.catalyst.ai.BuildConfig.VERSION_NAME} · Auto-hapus APK aktif"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (availableUpdate != null || updateDownloadState !is com.catalyst.ai.network.UpdateDownloadState.Idle) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        when (val dl = updateDownloadState) {
                            is com.catalyst.ai.network.UpdateDownloadState.Downloading -> {
                                OutlinedButton(
                                    onClick = { appContainer.cancelUpdateDownload() },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Batal", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            is com.catalyst.ai.network.UpdateDownloadState.ReadyToInstall -> {
                                Button(
                                    onClick = {
                                        when (appContainer.installDownloadedUpdate(ctx, dl.filePath)) {
                                            com.catalyst.ai.network.InstallLaunchResult.NEEDS_INSTALL_PERMISSION ->
                                                floatingToast = ("Aktifkan 'Izinkan dari sumber ini', lalu tekan Pasang." to false)
                                            com.catalyst.ai.network.InstallLaunchResult.FILE_MISSING ->
                                                availableUpdate?.let { appContainer.startUpdateDownload(it) }
                                            com.catalyst.ai.network.InstallLaunchResult.FAILED ->
                                                floatingToast = ("Gagal membuka installer. Coba lagi." to true)
                                            com.catalyst.ai.network.InstallLaunchResult.LAUNCHED -> Unit
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Pasang", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                            else -> if (availableUpdate != null) {
                                Button(
                                    onClick = { appContainer.startUpdateDownload(availableUpdate!!) },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        if (dl is com.catalyst.ai.network.UpdateDownloadState.Failed) "Coba Lagi" else "Unduh",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    enabled = !checkingUpdate,
                                    onClick = {
                                        checkingUpdate = true
                                        updateScope.launch {
                                            val res = appContainer.checkAppUpdateAndNotify(force = true)
                                            checkingUpdate = false
                                            floatingToast = res.fold(
                                                onSuccess = { upd ->
                                                    if (upd != null) ("Update Catalyst v${upd.versionName} tersedia!" to false)
                                                    else ("Aplikasi sudah versi terbaru (v${com.catalyst.ai.BuildConfig.VERSION_NAME})" to false)
                                                },
                                                onFailure = { ("Gagal mengecek pembaruan. Periksa koneksi internet." to true) }
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    if (checkingUpdate) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text("Cek Update", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                    when (val dl = updateDownloadState) {
                        is com.catalyst.ai.network.UpdateDownloadState.Downloading -> {
                            Spacer(Modifier.height(8.dp))
                            val p = dl.progress
                            if (p != null) {
                                LinearProgressIndicator(
                                    progress = { p },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                )
                            }
                        }
                        is com.catalyst.ai.network.UpdateDownloadState.Failed -> {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                dl.error,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        else -> Unit
                    }
                    availableUpdate?.releaseNotes?.takeIf { it.isNotBlank() }?.let { notes ->
                        Spacer(Modifier.height(6.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(6.dp))
                        Text(
                            notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Notifikasi mengambang (auto-hilang) untuk hasil cek pembaruan aplikasi
        AnimatedVisibility(
            visible = floatingToast != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 20.dp, end = 20.dp, bottom = 96.dp)
        ) {
            val toastData = floatingToast
            if (toastData != null) {
                val (toastText, isErr) = toastData
                androidx.compose.material3.Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isErr) Rose700 else MaterialTheme.colorScheme.inverseSurface,
                    contentColor = if (isErr) Color.White else MaterialTheme.colorScheme.inverseOnSurface,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isErr) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (isErr) Color.White else Color(0xFF34D399)
                        )
                        Text(
                            text = toastText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        }
    }

    if (showWidgetGallery) {
        WidgetGallerySheet(
            onDismiss = { showWidgetGallery = false },
            onFeedback = { msg, isErr -> floatingToast = (msg to isErr) }
        )
    }

    if (showResetDataDialog) {
        ResetAllDataDialog(
            isCloudMode = state.isBackendConfigured,
            working = state.dataResetting,
            errorMsg = state.dataResetError,
            needsCodeGsUpdate = state.dataResetNeedsCodeGsUpdate,
            onCopyCodeGs = {
                val ok = copyAssetCodeGs(ctx)
                floatingToast = if (ok) {
                    "Code.gs v10 disalin! Tempel di Apps Script lalu Deploy → Manage deployments → New version." to false
                } else {
                    "Gagal menyalin Code.gs." to true
                }
            },
            onDismiss = {
                if (!state.dataResetting) {
                    showResetDataDialog = false
                    vm.clearDataResetError()
                }
            },
            onConfirm = { includeReception ->
                vm.resetAllDataKeepLink(
                    includeReception = includeReception,
                    onResetSuccess = { msg ->
                        showResetDataDialog = false
                        floatingToast = msg to false
                    }
                )
            }
        )
    }

    if (state.showInitialBalanceSheet) {
        PostResetInitialBalanceSheet(
            saving = state.initialBalanceSaving,
            isCloudMode = state.isBackendConfigured,
            onSkip = {
                vm.dismissInitialBalanceSheet()
                floatingToast = "Siap mulai mencatat dari Rp 0 ✓" to false
            },
            onSave = { entries ->
                vm.saveInitialBalancesAfterReset(entries) { msg ->
                    floatingToast = msg to false
                }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset pengaturan?") },
            text = { Text("Semua key, URL, dan secret akan dihapus. Kamu perlu memilih mode penggunaan lagi setelah reset.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.reset()
                    showResetDialog = false
                }) { Text("Reset", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showSetPinDialog) {
        PinSetupDialog(
            title = "Buat PIN",
            description = "Buat PIN 6 digit untuk membuka aplikasi.",
            onDismiss = { showSetPinDialog = false },
            onConfirm = { newPin ->
                vm.setPin(newPin)
                showSetPinDialog = false
            }
        )
    }

    if (showChangePinDialog) {
        PinChangeDialog(
            verifyOld = vm::verifyPin,
            onDismiss = { showChangePinDialog = false },
            onConfirm = { newPin ->
                vm.setPin(newPin)
                showChangePinDialog = false
            }
        )
    }

    if (showDisablePinDialog) {
        PinVerifyDialog(
            title = "Nonaktifkan PIN",
            description = "Masukkan PIN saat ini untuk menonaktifkan kunci aplikasi.",
            verify = vm::verifyPin,
            onDismiss = { showDisablePinDialog = false },
            onVerified = {
                vm.disablePin()
                showDisablePinDialog = false
            }
        )
    }
}

/**
 * Halaman ringkas "Google Sheet & Cloud" (dibuka dari Pengaturan Keuangan).
 * Fokus pada koneksi Google Sheet + opsi Bot Telegram terlipat.
 * Pengaturan khusus Resepsi TIDAK ditampilkan di sini (hanya muncul saat Mode Resepsi aktif).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackendSettingsScreen(
    vm: SettingsViewModel,
    onBack: () -> Unit,
    onOpenCode: () -> Unit,
    onShowQr: () -> Unit
) {
    val state by vm.state.collectAsState()
    val clipboard = LocalClipboardManager.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDisconnectDialog by remember { mutableStateOf(false) }
    var expandTelegram by remember { mutableStateOf(false) }
    var expandGuide by remember { mutableStateOf(false) }
    var codeCopied by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.refreshFromRepo()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Google Sheet & Cloud", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        LaunchedEffect(state.importResult, state.importing) {
            if (state.importResult != null && !state.importing) {
                delay(if (state.importError) 6000L else 4000L)
                vm.consumeImportResult()
            }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 64.dp)
        ) {
            // 1. Status ringkas
            item { Spacer(Modifier.height(8.dp)) }
            item {
                SettingsCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (state.isBackendConfigured) Emerald100
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (state.isBackendConfigured) Icons.Default.Cloud else Icons.Default.PhoneAndroid,
                                contentDescription = null,
                                tint = if (state.isBackendConfigured) Emerald700 else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (state.isBackendConfigured) "Terhubung ke Google Sheet"
                                else "Mode Database Lokal",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (state.isBackendConfigured) {
                                    "ID: ${com.catalyst.ai.network.WebhookClient.shortDeploymentTag(state.webhookUrl)}"
                                } else {
                                    "Isi URL & Secret di bawah untuk aktifkan sinkronisasi Cloud."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (state.isBackendConfigured) {
                            TextButton(onClick = { showDisconnectDialog = true }) {
                                Text("Putus", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // 2. Koneksi Google Sheet (Simpel: 1 tombol utama Hubungkan & Simpan)
            item { SectionLabel("Link Google Sheet (Apps Script)") }
            item {
                SettingsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { copyAssetCodeGs(ctx) }
                                    if (ok) {
                                        codeCopied = true
                                        delay(2000L)
                                        codeCopied = false
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                if (codeCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (codeCopied) "Disalin ✓" else "Salin Code.gs", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenCode,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Code, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Lihat Kode", maxLines = 1)
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    LabeledTextField(
                        label = "URL Web App Apps Script",
                        placeholder = "https://script.google.com/macros/s/.../exec",
                        icon = Icons.Default.Cloud,
                        value = state.webhookUrl,
                        onChange = { v -> vm.update { it.copy(webhookUrl = v) } },
                        clipboard = clipboard
                    )

                    Spacer(Modifier.height(12.dp))

                    LabeledTextField(
                        label = "Webhook Secret",
                        placeholder = "Min. 8 karakter (otomatis diset saat Hubungkan)",
                        icon = Icons.Default.Lock,
                        value = state.webhookSecret,
                        onChange = { v -> vm.update { it.copy(webhookSecret = v) } },
                        sensitive = true,
                        clipboard = clipboard,
                        onGenerate = vm::generateSecret
                    )

                    Spacer(Modifier.height(14.dp))

                    Button(
                        onClick = { vm.connectAndSaveBackend() },
                        enabled = !state.testing && !state.importing && !state.secretSyncing &&
                            state.webhookUrl.isNotBlank() && state.webhookSecret.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (state.testing || state.importing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (state.testing) "Menghubungkan..." else "Menyinkronkan...")
                        } else {
                            Icon(Icons.Default.Save, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Hubungkan & Simpan", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { vm.testConnection() },
                            enabled = !state.testing && state.webhookUrl.isNotBlank(),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Tes Koneksi", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { vm.syncSecretToBackend() },
                            enabled = !state.secretSyncing &&
                                state.webhookUrl.isNotBlank() &&
                                state.webhookSecret.length >= 8,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (state.secretSyncing) "Sync..." else "Ganti Secret", maxLines = 1)
                        }
                    }

                    if (state.isBackendConfigured) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { vm.pushAllLocalToSheet() },
                            enabled = !state.importing && !state.testing,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.CloudUpload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Upload Semua Data HP ke Sheet")
                        }
                    }

                    state.secretSyncResult?.let { msg ->
                        Spacer(Modifier.height(8.dp))
                        StatusRow(message = msg, isError = state.secretSyncError)
                    }
                    state.testResult?.let { msg ->
                        Spacer(Modifier.height(8.dp))
                        StatusRow(message = msg, isError = state.testError)
                    }
                    if (state.saved || state.importing || state.importResult != null) {
                        Spacer(Modifier.height(8.dp))
                        StatusRow(
                            message = state.importResult ?: "Pengaturan Google Sheet tersimpan",
                            isError = state.importError
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider()

                    ExpandableSettingsRow(
                        title = "Cara cepat setup (3 langkah)",
                        subtitle = "Buka Sheets baru → Apps Script → Deploy Web App",
                        icon = Icons.Default.HelpOutline,
                        expanded = expandGuide,
                        onToggle = { expandGuide = !expandGuide }
                    ) {
                        Text(
                            "1. Buat Google Sheets baru lalu buka Extensions → Apps Script.\n" +
                                "2. Tekan 'Salin Code.gs' di atas, tempel ke editor Apps Script.\n" +
                                "3. Deploy → New deployment → Web app (Execute as: Me, Who has access: Anyone).\n" +
                                "4. Tempel URL /exec & buat Secret bebas (min. 8 karakter), lalu tekan Hubungkan & Simpan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, "https://sheets.new".toUri())
                                runCatching { ctx.startActivity(intent) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Buka Google Sheets Baru")
                        }
                    }
                }
            }

            // 3. Telegram Bot (Opsional & terlipat default)
            item { SectionLabel("Integrasi Tambahan") }
            item {
                val tgActive = state.telegramToken.isNotBlank() && state.telegramChatId.isNotBlank()
                SettingsCard {
                    ExpandableSettingsRow(
                        title = "Bot Telegram",
                        subtitle = if (tgActive) "Notifikasi & perintah /saldo siap" else "Opsional untuk notifikasi & cek saldo Telegram",
                        icon = Icons.Default.Send,
                        badgeText = if (tgActive) "Aktif ✓" else "Opsional",
                        badgeActive = tgActive,
                        expanded = expandTelegram,
                        onToggle = { expandTelegram = !expandTelegram }
                    ) {
                        TelegramInlineContent(
                            state = state,
                            vm = vm,
                            clipboard = clipboard
                        )
                    }
                }
            }
        }
    }

    if (showDisconnectDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectDialog = false },
            title = { Text("Pindah ke Mode Lokal?") },
            text = {
                Text(
                    "Koneksi Google Sheet & Telegram akan dilepas. Data transaksi yang ada di HP tetap aman."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.disconnectBackendToLocal()
                    showDisconnectDialog = false
                    onBack()
                }) { Text("Ya, Gunakan Lokal") }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 6.dp)
    )
}

@Composable
private fun StatusBadge(text: String, active: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) Emerald100 else MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (active) Emerald700 else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ExpandableSettingsRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeText: String? = null,
    badgeActive: Boolean = false,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (badgeText != null) {
                Spacer(Modifier.width(6.dp))
                StatusBadge(badgeText, badgeActive)
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 10.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun CompactGeminiForm(
    key: String,
    saved: Boolean,
    validating: Boolean = false,
    resultMessage: String? = null,
    isError: Boolean = false,
    clipboard: ClipboardManager,
    onChange: (String) -> Unit,
    onSave: () -> Unit
) {
    LabeledTextField(
        label = "Gemini API Key",
        placeholder = "AIza... atau AQ....",
        icon = Icons.Default.Key,
        value = key,
        onChange = onChange,
        sensitive = true,
        clipboard = clipboard
    )
    Spacer(Modifier.height(4.dp))
    Text(
        "Gratis di aistudio.google.com/apikey · Diverifikasi otomatis sebelum disimpan",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(10.dp))
    OutlinedButton(
        onClick = onSave,
        enabled = !validating,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        if (validating) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(8.dp))
            Text("Memverifikasi API Key...")
        } else {
            Icon(Icons.Default.Save, null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (key.isBlank()) "Hapus Gemini Key" else "Verifikasi & Simpan")
        }
    }
    val displayMsg = resultMessage ?: if (saved) "API Key Gemini valid & tersimpan ✓" else null
    if (!displayMsg.isNullOrBlank()) {
        Spacer(Modifier.height(8.dp))
        StatusRow(message = displayMsg, isError = isError)
    }
}

@Composable
private fun TelegramInlineContent(
    state: SettingsViewModel.State,
    vm: SettingsViewModel,
    clipboard: ClipboardManager
) {
    LabeledTextField(
        label = "Bot Token",
        placeholder = "1234567890:AAH...",
        icon = Icons.Default.Key,
        value = state.telegramToken,
        onChange = { v -> vm.update { it.copy(telegramToken = v) } },
        sensitive = true,
        clipboard = clipboard
    )
    Spacer(Modifier.height(10.dp))
    LabeledTextField(
        label = "Chat ID",
        placeholder = "123456789",
        icon = Icons.Default.Cloud,
        value = state.telegramChatId,
        onChange = { v -> vm.update { it.copy(telegramChatId = v) } },
        clipboard = clipboard
    )
    Spacer(Modifier.height(6.dp))
    Text(
        "Buat bot di @BotFather, lalu /start dan ambil Chat ID via getUpdates.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = vm::save,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Simpan", maxLines = 1)
        }
        Button(
            onClick = { vm.setupTelegramBot() },
            enabled = !state.botSetupLoading &&
                state.webhookUrl.isNotBlank() &&
                state.telegramToken.isNotBlank() &&
                state.telegramChatId.isNotBlank(),
            modifier = Modifier.weight(1.3f),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (state.botSetupLoading) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(6.dp))
            }
            Text(if (state.botSetupLoading) "Aktifkan..." else "Aktifkan Bot", maxLines = 1)
        }
    }
    state.botSetupResult?.let { msg ->
        Spacer(Modifier.height(8.dp))
        StatusRow(message = msg, isError = state.botSetupError)
    }
}

@Composable
private fun clearSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    checkedBorderColor = MaterialTheme.colorScheme.primary,
    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
    uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
private fun SecuritySectionContent(
    pinEnabled: Boolean,
    autoLockMinutes: Int,
    biometricEnabled: Boolean,
    onSetPin: () -> Unit,
    onChangePin: () -> Unit,
    onDisablePin: () -> Unit,
    onChangeAutoLock: (Int) -> Unit,
    onChangeBiometric: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("Kunci Aplikasi (PIN)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                if (pinEnabled) "Aktif · Kunci otomatis ${if (autoLockMinutes == 0) "selalu" else "$autoLockMinutes mnt"}"
                else "Nonaktif",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = pinEnabled,
            onCheckedChange = { checked ->
                if (checked) onSetPin() else onDisablePin()
            },
            colors = clearSwitchColors()
        )
    }
    AnimatedVisibility(visible = pinEnabled) {
        Column {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            Spacer(Modifier.height(12.dp))
            Text(
                "Kunci otomatis setelah",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            AutoLockChips(selected = autoLockMinutes, onChange = onChangeAutoLock)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Sidik Jari / Wajah", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                    Text(
                        "Buka cepat dengan biometrik perangkat",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = biometricEnabled,
                    onCheckedChange = onChangeBiometric,
                    colors = clearSwitchColors()
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onChangePin,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Icon(Icons.Default.Key, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Ganti PIN 6 Digit", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private val AutoLockOptions = listOf(0, 1, 5, 15, 30, 60)

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun AutoLockChips(selected: Int, onChange: (Int) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AutoLockOptions.forEach { minutes ->
            val active = minutes == selected
            val label = when (minutes) {
                0 -> "Selalu"
                1 -> "1 mnt"
                else -> "$minutes mnt"
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable { onChange(minutes) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    label,
                    color = if (active) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun PinSetupDialog(
    title: String,
    description: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var step by remember { mutableStateOf(0) } // 0 = buat PIN baru, 1 = konfirmasi PIN
    var firstPin by remember { mutableStateOf("") }

    PinFlowBottomSheet(
        title = if (step == 0) title else "Konfirmasi PIN",
        description = if (step == 0) description else "Masukkan ulang 6 digit PIN baru untuk memastikan cocok.",
        stepIndex = step,
        totalSteps = 2,
        allowBack = step > 0,
        onBack = {
            step = 0
            firstPin = ""
        },
        onDismiss = onDismiss,
        onPinSubmitted = { entered ->
            if (step == 0) {
                firstPin = entered
                step = 1
                null
            } else {
                if (entered == firstPin) {
                    onConfirm(firstPin)
                    null
                } else {
                    "PIN tidak cocok, silakan ulangi"
                }
            }
        }
    )
}

@Composable
private fun PinChangeDialog(
    verifyOld: (String) -> Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var step by remember { mutableStateOf(0) } // 0 = PIN lama, 1 = PIN baru, 2 = konfirmasi PIN baru
    var newPin by remember { mutableStateOf("") }

    val stepTitle = when (step) {
        0 -> "PIN Saat Ini"
        1 -> "Buat PIN Baru"
        else -> "Konfirmasi PIN Baru"
    }
    val stepDesc = when (step) {
        0 -> "Masukkan 6 digit PIN saat ini untuk verifikasi."
        1 -> "Masukkan 6 digit PIN baru yang mudah kamu ingat."
        else -> "Masukkan ulang 6 digit PIN baru untuk konfirmasi."
    }

    PinFlowBottomSheet(
        title = stepTitle,
        description = stepDesc,
        stepIndex = step,
        totalSteps = 3,
        allowBack = step > 0,
        onBack = {
            if (step == 2) {
                step = 1
                newPin = ""
            } else if (step == 1) {
                step = 0
                newPin = ""
            }
        },
        onDismiss = onDismiss,
        onPinSubmitted = { entered ->
            when (step) {
                0 -> if (verifyOld(entered)) {
                    step = 1
                    null
                } else {
                    "PIN saat ini salah, coba lagi"
                }
                1 -> {
                    newPin = entered
                    step = 2
                    null
                }
                else -> if (entered == newPin) {
                    onConfirm(newPin)
                    null
                } else {
                    "PIN baru tidak cocok, silakan ulangi"
                }
            }
        }
    )
}

@Composable
private fun PinVerifyDialog(
    title: String,
    description: String,
    verify: (String) -> Boolean,
    onDismiss: () -> Unit,
    onVerified: () -> Unit
) {
    PinFlowBottomSheet(
        title = title,
        description = description,
        stepIndex = 0,
        totalSteps = 1,
        allowBack = false,
        onBack = {},
        onDismiss = onDismiss,
        onPinSubmitted = { entered ->
            if (verify(entered)) {
                onVerified()
                null
            } else {
                "PIN salah, coba lagi"
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PinFlowBottomSheet(
    title: String,
    description: String,
    stepIndex: Int,
    totalSteps: Int,
    allowBack: Boolean,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    onPinSubmitted: (String) -> String?
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var pin by remember(stepIndex) { mutableStateOf("") }
    var error by remember(stepIndex) { mutableStateOf<String?>(null) }
    var showDigits by remember { mutableStateOf(false) }
    var busy by remember(stepIndex) { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }

    fun triggerShake() {
        scope.launch {
            shakeOffset.snapTo(0f)
            val kicks = listOf(-12f, 12f, -9f, 9f, -5f, 5f, 0f)
            for (k in kicks) {
                shakeOffset.animateTo(k, animationSpec = tween(durationMillis = 36))
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Handle bar kecil
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Spacer(Modifier.height(14.dp))

            // Header bar: Back / Lock badge + Title + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (allowBack) {
                    IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (totalSteps > 1) {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            repeat(totalSteps) { idx ->
                                val active = idx == stepIndex
                                val passed = idx < stepIndex
                                Box(
                                    modifier = Modifier
                                        .width(if (active) 20.dp else 7.dp)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                active -> MaterialTheme.colorScheme.primary
                                                passed -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                                else -> MaterialTheme.colorScheme.outlineVariant
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(Modifier.height(22.dp))

            // 6 Kolom PIN modern
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(x = shakeOffset.value.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(6) { idx ->
                    val filled = idx < pin.length
                    val isCurrent = idx == pin.length && !busy
                    val hasError = error != null
                    val borderColor by animateColorAsState(
                        targetValue = when {
                            hasError -> MaterialTheme.colorScheme.error
                            isCurrent -> MaterialTheme.colorScheme.primary
                            filled -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                        },
                        label = "pinSlotBorder"
                    )
                    val bgColor by animateColorAsState(
                        targetValue = when {
                            hasError -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                            isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            filled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        },
                        label = "pinSlotBg"
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 45.dp, height = 54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(bgColor)
                            .border(
                                width = if (isCurrent || hasError) 1.8.dp else 1.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (filled) {
                            if (showDigits) {
                                Text(
                                    text = pin[idx].toString(),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onSurface)
                                )
                            }
                        } else if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(20.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Slot pesan error fixed-height agar layout tidak loncat
            Box(
                modifier = Modifier.height(20.dp),
                contentAlignment = Alignment.Center
            ) {
                error?.let { errMsg ->
                    Text(
                        text = errMsg,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Toggle lihat/sembunyikan angka PIN
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                onClick = { showDigits = !showDigits }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (showDigits) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (showDigits) "Sembunyikan angka" else "Tampilkan angka",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Keypad angka 3×4 rapi langsung di dalam sheet
            val padRows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("CLR", "0", "DEL")
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                padRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { key ->
                            val isAction = key == "CLR" || key == "DEL"
                            val enabled = !busy && when (key) {
                                "CLR", "DEL" -> pin.isNotEmpty()
                                else -> pin.length < 6
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = if (isAction) {
                                    Color.Transparent
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                onClick = {
                                    if (!enabled) return@Surface
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    error = null
                                    when (key) {
                                        "CLR" -> pin = ""
                                        "DEL" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                        else -> {
                                            val next = pin + key
                                            pin = next
                                            if (next.length == 6) {
                                                busy = true
                                                scope.launch {
                                                    delay(110)
                                                    val errMsg = onPinSubmitted(next)
                                                    if (errMsg != null) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        error = errMsg
                                                        pin = ""
                                                        busy = false
                                                        triggerShake()
                                                    } else {
                                                        busy = false
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when (key) {
                                        "DEL" -> Icon(
                                            Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "Hapus",
                                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 0.85f else 0.3f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                        "CLR" -> Text(
                                            "Reset",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 0.9f else 0.3f)
                                        )
                                        else -> Text(
                                            text = key,
                                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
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
private fun HeaderHero(
    isBackendConfigured: Boolean = false,
    hasGeminiKey: Boolean = false,
    businessMode: Boolean = false,
    onSelectBusinessMode: (Boolean) -> Unit = {}
) {
    val statusBars = WindowInsets.statusBars.asPaddingValues()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .brandHeaderBackground(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .padding(top = statusBars.calculateTopPadding())
            .padding(horizontal = 18.dp)
            .padding(top = 6.dp, bottom = 14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "⚙️ Pengaturan",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                ModeCapsuleToggle(
                    isBusiness = businessMode,
                    onSelect = onSelectBusinessMode
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                if (businessMode) {
                    "💼 Mode Bisnis · Pengaturan khusus Workspace Bisnis"
                } else {
                    buildString {
                        append(if (isBackendConfigured) "☁️ Cloud Aktif" else "📱 Mode Lokal")
                        append("  ·  ")
                        append(if (hasGeminiKey) "✨ AI Aktif" else "AI opsional")
                    }
                },
                color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ModeCapsuleToggle(
    isBusiness: Boolean,
    onSelect: (Boolean) -> Unit
) {
    var visualBusiness by remember(isBusiness) { mutableStateOf(isBusiness) }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val activeInk = Color(0xFF831843)

    Box(
        modifier = Modifier
            .width(184.dp)
            .height(36.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x421B0A2E),
                        Color(0x2B1B0A2E)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
            .padding(3.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val halfWidth = maxWidth / 2
            val thumbOffset by animateDpAsState(
                targetValue = if (visualBusiness) halfWidth else 0.dp,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "modeThumbOffset"
            )

            // Liquid Glass frosted white sliding thumb
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .width(halfWidth)
                    .fillMaxHeight()
                    .shadow(
                        elevation = 4.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.18f),
                        spotColor = Color.Black.copy(alpha = 0.24f)
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.98f),
                                Color(0xFFFDF2F8).copy(alpha = 0.94f)
                            )
                        )
                    )
                    .border(0.75.dp, Color.White, CircleShape)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(false to "💰 Keuangan", true to "💼 Bisnis").forEach { (targetBiz, label) ->
                    val selected = visualBusiness == targetBiz
                    val textColor by animateColorAsState(
                        targetValue = if (selected) activeInk else Color.White.copy(alpha = 0.88f),
                        label = "modeTabColor"
                    )
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = null
                            ) {
                                if (visualBusiness != targetBiz) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    visualBusiness = targetBiz
                                    scope.launch {
                                        delay(175L)
                                        onSelect(targetBiz)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = textColor,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BusinessLinkSettingsCard(
    state: SettingsViewModel.State,
    vm: SettingsViewModel,
    clipboard: ClipboardManager,
    onOpenCode: () -> Unit,
    onOpenBusiness: () -> Unit = {},
    showOpenWorkspaceRow: Boolean = true
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasCustom = state.businessWebhookUrl.isNotBlank() || state.businessWebhookSecret.isNotBlank()
    var useSeparate by remember(hasCustom) { mutableStateOf(hasCustom) }
    var codeCopied by remember { mutableStateOf(false) }

    SettingsCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (!useSeparate) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else Color.Transparent
                )
                .clickable {
                    useSeparate = false
                    if (hasCustom) vm.clearBusinessBackend()
                }
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = !useSeparate,
                onClick = {
                    useSeparate = false
                    if (hasCustom) vm.clearBusinessBackend()
                }
            )
            Column(Modifier.weight(1f)) {
                Text(
                    "Gabungkan (Pakai Link Keuangan Utama)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (state.isBackendConfigured) {
                        "Satu Google Sheet dengan tab khusus Bisnis (terpisah otomatis)"
                    } else {
                        "Tersimpan lokal di perangkat (Sheet utama belum dihubungkan)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (useSeparate) Emerald100.copy(alpha = 0.35f)
                    else Color.Transparent
                )
                .clickable { useSeparate = true }
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = useSeparate,
                onClick = { useSeparate = true }
            )
            Column(Modifier.weight(1f)) {
                Text(
                    "Custom (Pakai Spreadsheet Khusus Bisnis)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Gunakan Google Sheet & URL Apps Script khusus Bisnis",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(visible = useSeparate) {
            Column {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { copyAssetCodeGs(ctx) }
                                if (ok) {
                                    codeCopied = true
                                    delay(2000L)
                                    codeCopied = false
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(if (codeCopied) Icons.Default.Check else Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (codeCopied) "Disalin ✓" else "Salin Code.gs", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenCode,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Code, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Lihat Kode", maxLines = 1)
                    }
                }

                Spacer(Modifier.height(10.dp))

                LabeledTextField(
                    label = "URL Web App Bisnis",
                    placeholder = "https://script.google.com/macros/s/.../exec",
                    icon = Icons.Default.Cloud,
                    value = state.businessWebhookUrl,
                    onChange = { v -> vm.update { it.copy(businessWebhookUrl = v) } },
                    clipboard = clipboard
                )
                Spacer(Modifier.height(10.dp))
                LabeledTextField(
                    label = "Secret Bisnis",
                    placeholder = "Min. 8 karakter",
                    icon = Icons.Default.Lock,
                    value = state.businessWebhookSecret,
                    onChange = { v -> vm.update { it.copy(businessWebhookSecret = v) } },
                    sensitive = true,
                    clipboard = clipboard,
                    onGenerate = vm::generateBusinessSecret
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { vm.connectAndSaveBusinessBackend() },
                    enabled = !state.businessTesting &&
                        state.businessWebhookUrl.isNotBlank() &&
                        state.businessWebhookSecret.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (state.businessTesting) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Menghubungkan...")
                    } else {
                        Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Hubungkan & Simpan")
                    }
                }

                state.businessTestResult?.let { msg ->
                    Spacer(Modifier.height(8.dp))
                    StatusRow(message = msg, isError = state.businessTestError)
                }
                if (state.businessSaved && state.businessTestResult == null) {
                    Spacer(Modifier.height(8.dp))
                    StatusRow(message = "Link bisnis tersimpan ✓", isError = false)
                }
            }
        }

        if (!useSeparate && state.businessSaved) {
            Spacer(Modifier.height(8.dp))
            StatusRow(message = "Digabungkan dengan link keuangan utama ✓", isError = false)
        }

        if (showOpenWorkspaceRow) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider()
            NavRow(
                title = "Buka Workspace Bisnis",
                subtitle = "Kas, transaksi usaha & laporan laba rugi",
                icon = Icons.Default.Storefront,
                onClick = onOpenBusiness
            )
        }
    }
}

@Composable
internal fun ReceptionLinkSettingsCard(
    state: SettingsViewModel.State,
    vm: SettingsViewModel,
    clipboard: ClipboardManager,
    onOpenCode: () -> Unit,
    onOpenEnvelopes: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasCustom = state.envelopeWebhookUrl.isNotBlank() || state.envelopeWebhookSecret.isNotBlank()
    var useSeparate by remember(hasCustom) { mutableStateOf(hasCustom) }
    var codeCopied by remember { mutableStateOf(false) }

    SettingsCard {
        // Opsi 1: Link Sama
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (!useSeparate) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else Color.Transparent
                )
                .clickable {
                    useSeparate = false
                    if (hasCustom) vm.clearEnvelopeBackend()
                }
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = !useSeparate,
                onClick = {
                    useSeparate = false
                    if (hasCustom) vm.clearEnvelopeBackend()
                }
            )
            Column(Modifier.weight(1f)) {
                Text(
                    "Pakai Link Sama (Keuangan Utama)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (state.isBackendConfigured) {
                        "Tab AmplopResepsi & KadoDiberikan terpisah otomatis"
                    } else {
                        "Tersimpan lokal di HP (Sheet utama belum dihubungkan)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Opsi 2: Link Beda
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (useSeparate) Emerald100.copy(alpha = 0.35f)
                    else Color.Transparent
                )
                .clickable { useSeparate = true }
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = useSeparate,
                onClick = { useSeparate = true }
            )
            Column(Modifier.weight(1f)) {
                Text(
                    "Pakai Spreadsheet Beda",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Gunakan Google Sheet khusus Resepsi",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(visible = useSeparate) {
            Column {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { copyAssetCodeGs(ctx) }
                                if (ok) {
                                    codeCopied = true
                                    delay(2000L)
                                    codeCopied = false
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(if (codeCopied) Icons.Default.Check else Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (codeCopied) "Disalin ✓" else "Salin Code.gs", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenCode,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Code, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Lihat Kode", maxLines = 1)
                    }
                }

                Spacer(Modifier.height(10.dp))

                LabeledTextField(
                    label = "URL Web App Resepsi",
                    placeholder = "https://script.google.com/macros/s/.../exec",
                    icon = Icons.Default.Cloud,
                    value = state.envelopeWebhookUrl,
                    onChange = { v -> vm.update { it.copy(envelopeWebhookUrl = v) } },
                    clipboard = clipboard
                )
                Spacer(Modifier.height(10.dp))
                LabeledTextField(
                    label = "Secret Resepsi",
                    placeholder = "Min. 8 karakter",
                    icon = Icons.Default.Lock,
                    value = state.envelopeWebhookSecret,
                    onChange = { v -> vm.update { it.copy(envelopeWebhookSecret = v) } },
                    sensitive = true,
                    clipboard = clipboard,
                    onGenerate = vm::generateEnvelopeSecret
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { vm.connectAndSaveEnvelopeBackend() },
                    enabled = !state.envelopeTesting &&
                        state.envelopeWebhookUrl.isNotBlank() &&
                        state.envelopeWebhookSecret.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (state.envelopeTesting) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Menghubungkan...")
                    } else {
                        Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Hubungkan & Simpan")
                    }
                }

                state.envelopeTestResult?.let { msg ->
                    Spacer(Modifier.height(8.dp))
                    StatusRow(message = msg, isError = state.envelopeTestError)
                }
                if (state.envelopeSaved && state.envelopeTestResult == null) {
                    Spacer(Modifier.height(8.dp))
                    StatusRow(message = "Link resepsi tersimpan ✓", isError = false)
                }
            }
        }

        if (!useSeparate && state.envelopeSaved) {
            Spacer(Modifier.height(8.dp))
            StatusRow(message = "Menggunakan link keuangan utama ✓", isError = false)
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider()
        NavRow(
            title = "Buka Buku Resepsi",
            subtitle = "Catat amplop masuk & kasih kado",
            icon = Icons.Default.Favorite,
            onClick = onOpenEnvelopes
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier
            .padding(horizontal = 18.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) { content() }
    }
}

@Composable
private fun LabeledTextField(
    label: String,
    placeholder: String,
    icon: ImageVector,
    value: String,
    onChange: (String) -> Unit,
    sensitive: Boolean = false,
    clipboard: ClipboardManager,
    onGenerate: (() -> Unit)? = null
) {
    var visible by remember { mutableStateOf(!sensitive) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        if (onGenerate != null) {
            TextButton(
                onClick = onGenerate,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                modifier = Modifier.height(28.dp)
            ) {
                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Acak", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(placeholder, style = MaterialTheme.typography.bodySmall) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = !sensitive || visible,
        shape = RoundedCornerShape(12.dp),
        visualTransformation = if (sensitive && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = {
            Row {
                IconButton(onClick = {
                    val text = clipboard.getText()?.text.orEmpty()
                    if (text.isNotBlank()) onChange(text.trim())
                }) {
                    Icon(Icons.Default.ContentPaste, contentDescription = "Paste", modifier = Modifier.size(18.dp))
                }
                if (sensitive) {
                    IconButton(onClick = { visible = !visible }) {
                        Icon(
                            if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (visible) "Sembunyikan" else "Tampilkan",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun StatusRow(message: String, isError: Boolean) {
    val bg = if (isError) Rose100 else Emerald100
    val fg = if (isError) Rose700 else Emerald700
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(10.dp)
    ) {
        Icon(
            if (isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
            null,
            tint = fg,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(message, color = fg, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

private typealias ColumnScope = androidx.compose.foundation.layout.ColumnScope

@Composable
private fun CompactBackupContent(
    working: Boolean,
    result: String?,
    resultIsError: Boolean,
    showConfigShare: Boolean,
    onBackupToDrive: () -> Unit,
    onShareBackupToDrive: () -> Unit,
    onRestoreBackup: () -> Unit,
    onShare: () -> Unit,
    onPickFile: () -> Unit,
    onShowQr: () -> Unit = {}
) {
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onBackupToDrive,
            enabled = !working,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
        ) {
            if (working) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(15.dp), color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(6.dp))
            } else {
                Icon(Icons.Default.CloudUpload, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text("Backup", maxLines = 1)
        }
        OutlinedButton(
            onClick = { showRestoreDialog = true },
            enabled = !working,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Pulihkan", maxLines = 1)
        }
    }

    Spacer(Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onShareBackupToDrive,
            enabled = !working,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Default.Share, null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text("Kirim Drive", maxLines = 1)
        }
        if (showConfigShare) {
            OutlinedButton(
                onClick = onShowQr,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.QrCode2, null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("QR Pindah", maxLines = 1)
            }
        }
    }

    if (showConfigShare) {
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showShareDialog = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text("Ekspor Config", maxLines = 1)
            }
            OutlinedButton(
                onClick = onPickFile,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text("Impor Config", maxLines = 1)
            }
        }
    }

    result?.let {
        Spacer(Modifier.height(8.dp))
        StatusRow(it, resultIsError)
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Pulihkan backup?") },
            text = {
                Text("Seluruh data dan pengaturan lokal saat ini akan diganti dengan isi file backup.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showRestoreDialog = false
                    onRestoreBackup()
                }) { Text("Pilih File Backup") }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showShareDialog) {
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            title = { Text("Ekspor Konfigurasi") },
            text = {
                Column {
                    Text(
                        "File berisi URL Apps Script, Secret, Gemini Key, dan Telegram. Hanya bagikan ke perangkat/orang yang kamu percaya.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showShareDialog = false
                    onShare()
                }) { Text("Bagikan") }
            },
            dismissButton = {
                TextButton(onClick = { showShareDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun InstagramRow() {
    val ctx = LocalContext.current
    val uri = "https://www.instagram.com/bub.by__/"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                val intent = Intent(Intent.ACTION_VIEW, uri.toUri())
                runCatching { ctx.startActivity(intent) }
            }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFFF58529),
                            Color(0xFFDD2A7B),
                            Color(0xFF8134AF)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Favorite,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Instagram Pembuat",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "@bub.by__",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            Icons.Default.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ThemeSectionContent(
    current: String,
    onChange: (String) -> Unit,
    currentPalette: String = "berry",
    onChangePalette: (String) -> Unit = {}
) {
    Text(
        "Tampilan",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ThemeOption("system", current, onChange, "Sistem", Modifier.weight(1f))
        ThemeOption("light", current, onChange, "Terang", Modifier.weight(1f))
        ThemeOption("dark", current, onChange, "Gelap", Modifier.weight(1f))
    }
    Spacer(Modifier.height(14.dp))
    Text(
        "Tema Warna",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(8.dp))
    val activePalette = com.catalyst.ai.ui.theme.AppColorTheme.fromId(currentPalette)
    val rows = com.catalyst.ai.ui.theme.AppColorTheme.entries.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { pal ->
                    val selected = pal == activePalette
                    Surface(
                        onClick = { onChangePalette(pal.id) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            width = if (selected) 1.75.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.horizontalGradient(pal.lightGradient)),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.92f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Aktif",
                                            tint = pal.lightGradient.first(),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(7.dp))
                            Text(
                                text = pal.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pal.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ThemeOption(
    value: String,
    current: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    val active = value == current
    val bg = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable { onChange(value) }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun NavRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeText: String? = null,
    badgeActive: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (badgeText != null) {
            Spacer(Modifier.width(6.dp))
            StatusBadge(badgeText, badgeActive)
        }
        Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun NotificationsContent(
    successEnabled: Boolean,
    reminderEnabled: Boolean,
    reminderTime: String,
    hasGeminiKey: Boolean,
    onSuccessChange: (Boolean) -> Unit,
    onSendSampleSuccess: () -> Unit,
    onReminderChange: (Boolean, String) -> Unit,
    onSendSampleReminder: () -> Unit
) {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var allowed by remember { mutableStateOf(SuccessNotifier.hasNotificationPermission(ctx)) }
    var askedThisSession by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                allowed = SuccessNotifier.hasNotificationPermission(ctx)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { allowed = SuccessNotifier.hasNotificationPermission(ctx) }

    fun requestAccess() {
        if (needsNotificationRuntimePermission(ctx) && !askedThisSession) {
            askedThisSession = true
            permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openAppNotificationSettings(ctx)
        }
    }

    if (!allowed && (successEnabled || reminderEnabled)) {
        StatusRow(message = "Izin notifikasi HP belum aktif.", isError = true)
        TextButton(onClick = { requestAccess() }, contentPadding = PaddingValues(0.dp)) {
            Text("Aktifkan izin notifikasi")
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Notifikasi Pencatatan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(
                if (successEnabled) {
                    if (hasGeminiKey) "Ringkas + pesan AI Gemini" else "Ringkas saat transaksi tercatat"
                } else "Mati",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (successEnabled && allowed) {
            TextButton(onClick = onSendSampleSuccess) { Text("Tes") }
        }
        Switch(
            checked = successEnabled,
            onCheckedChange = { on ->
                onSuccessChange(on)
                if (on && !allowed) requestAccess()
            },
            colors = clearSwitchColors()
        )
    }

    Spacer(Modifier.height(6.dp))
    HorizontalDivider()
    Spacer(Modifier.height(6.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Reminder Harian", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(
                if (reminderEnabled) "Ingatkan jam $reminderTime" else "Mati",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = reminderEnabled,
            onCheckedChange = { on ->
                onReminderChange(on, reminderTime)
                if (on && !allowed) requestAccess()
            },
            colors = clearSwitchColors()
        )
    }
    if (reminderEnabled) {
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { showTimePicker = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Jam: $reminderTime")
            }
            if (allowed) {
                OutlinedButton(
                    onClick = onSendSampleReminder,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Tes AI")
                }
            }
        }
    }

    if (showTimePicker) {
        TimePickerDialog(
            initial = reminderTime,
            onDismiss = { showTimePicker = false },
            onConfirm = { newTime ->
                showTimePicker = false
                onReminderChange(reminderEnabled, newTime)
            }
        )
    }
}

@Composable
private fun TimePickerDialog(
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val parts = initial.split(":")
    var hour by remember { mutableStateOf(parts.getOrNull(0)?.toIntOrNull()?.toString() ?: "21") }
    var minute by remember { mutableStateOf(parts.getOrNull(1)?.toIntOrNull()?.toString() ?: "00") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Atur Jam Reminder") },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = hour,
                    onValueChange = { hour = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Jam (0-23)") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                    ),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = minute,
                    onValueChange = { minute = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Menit (0-59)") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val h = (hour.toIntOrNull() ?: 21).coerceIn(0, 23)
                val m = (minute.toIntOrNull() ?: 0).coerceIn(0, 59)
                onConfirm("%02d:%02d".format(h, m))
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun ImportResultBanner(
    message: String,
    isError: Boolean,
    loading: Boolean
) {
    val bg = when {
        isError -> Rose100
        loading -> MaterialTheme.colorScheme.secondaryContainer
        else -> Emerald100
    }
    val fg = when {
        isError -> Rose700
        loading -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> Emerald700
    }
    Card(
        modifier = Modifier
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = bg)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (loading) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                    color = fg
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(
                message,
                color = fg,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ResetAllDataDialog(
    isCloudMode: Boolean,
    working: Boolean,
    errorMsg: String?,
    needsCodeGsUpdate: Boolean,
    onCopyCodeGs: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (includeReception: Boolean) -> Unit
) {
    var includeReception by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!working) onDismiss() },
        title = {
            Text(
                "Reset Data & Mulai dari 0?",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (isCloudMode) {
                        "Semua Transaksi, Budget, Goal, Berulang, Hutang/Piutang, Crypto, Kantong & Deposito, serta Api Streak di Google Sheet dan HP akan dikosongkan ke 0."
                    } else {
                        "Semua Transaksi, Budget, Goal, Berulang, Hutang/Piutang, Crypto, Kantong & Deposito, serta Api Streak di perangkat ini akan dikosongkan ke 0."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Emerald100.copy(alpha = 0.7f))
                ) {
                    Text(
                        if (isCloudMode) {
                            "Link Apps Script, Secret, Gemini API Key, dan pengaturan tetap sama. Setelah kosong, kamu bisa langsung atur Saldo Awal."
                        } else {
                            "Pengaturan & Gemini API Key tetap tersimpan. Setelah kosong, kamu bisa langsung atur Saldo Awal."
                        },
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Emerald700,
                        fontWeight = FontWeight.Medium
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !working) { includeReception = !includeReception }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = includeReception,
                        onCheckedChange = { if (!working) includeReception = it },
                        enabled = !working
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Ikut hapus data Buku Resepsi (Amplop & Kado)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (working) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Text(
                            if (isCloudMode) "Mengosongkan Google Sheet & data lokal..." else "Mengosongkan data lokal...",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (!errorMsg.isNullOrBlank()) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Rose100)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                errorMsg,
                                style = MaterialTheme.typography.labelSmall,
                                color = Rose700
                            )
                            if (needsCodeGsUpdate) {
                                OutlinedButton(
                                    onClick = onCopyCodeGs,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Salin Code.gs v10 Terbaru", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(includeReception) },
                enabled = !working,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(if (working) "Mereset..." else "Ya, Reset ke 0")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !working) {
                Text("Batal")
            }
        }
    )
}

private data class SettingsInitialBalanceRow(
    val wallet: String,
    val amountInput: String = ""
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PostResetInitialBalanceSheet(
    saving: Boolean,
    isCloudMode: Boolean,
    onSkip: () -> Unit,
    onSave: (List<InitialBalanceEntry>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rows by remember {
        mutableStateOf(
            listOf(
                SettingsInitialBalanceRow("Tunai"),
                SettingsInitialBalanceRow("BCA"),
                SettingsInitialBalanceRow("DANA")
            )
        )
    }
    var customWallet by remember { mutableStateOf("") }
    val totalInitial = rows.sumOf { InitialBalanceHelper.parseAmountInput(it.amountInput) }
    val selectedLower = rows.map { it.wallet.trim().lowercase() }.toSet()

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onSkip() },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Atur Saldo Awal 💰",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Emerald100.copy(alpha = 0.65f))
            ) {
                Text(
                    if (isCloudMode) {
                        "Semua data sudah bersih ke 0 ✓ Isi saldo tiap dompet/bank saat ini agar Total Aset langsung akurat (tidak menambah pemasukan bulan ini) dan tersinkron ke Google Sheet yang sama."
                    } else {
                        "Semua data sudah bersih ke 0 ✓ Isi saldo tiap dompet/bank saat ini agar Total Aset langsung akurat (tidak menambah pemasukan bulan ini)."
                    },
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = Emerald700
                )
            }

            Text(
                "Pilih Dompet / Bank",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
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
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .clickable(enabled = !saving) {
                                rows = if (isSelected) {
                                    rows.filterNot { it.wallet.equals(w, ignoreCase = true) }
                                } else {
                                    rows + SettingsInitialBalanceRow(w)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isSelected) "✓ $w" else "+ $w",
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customWallet,
                    onValueChange = { customWallet = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    placeholder = { Text("Dompet/Bank lain (mis. Jenius)", fontSize = 13.sp) }
                )
                IconButton(
                    enabled = !saving && customWallet.isNotBlank(),
                    onClick = {
                        val clean = com.catalyst.ai.ui.canonicalAccountName(customWallet).trim()
                        if (clean.isNotBlank() && rows.none { it.wallet.equals(clean, ignoreCase = true) }) {
                            rows = rows + SettingsInitialBalanceRow(clean)
                        }
                        customWallet = ""
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (customWallet.isNotBlank()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Tambah dompet",
                        tint = if (customWallet.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (rows.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEachIndexed { idx, row ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        ) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        row.wallet,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        enabled = !saving,
                                        onClick = { rows = rows.toMutableList().apply { removeAt(idx) } },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Hapus ${row.wallet}",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = row.amountInput,
                                    onValueChange = { raw ->
                                        val formatted = InitialBalanceHelper.formatThousandsInput(raw)
                                        rows = rows.toMutableList().apply {
                                            set(idx, row.copy(amountInput = formatted))
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                                    placeholder = { Text("0") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                            }
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Total Aset Awal",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        formatRupiah(totalInitial),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Emerald700
                    )
                }
            }

            Button(
                onClick = {
                    val entries = rows.map {
                        InitialBalanceEntry(
                            wallet = it.wallet,
                            amount = InitialBalanceHelper.parseAmountInput(it.amountInput)
                        )
                    }
                    onSave(entries)
                },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    if (saving) "Menyimpan saldo awal..." else "Simpan Saldo Awal",
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onSkip,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Lewati (Mulai dari Rp 0)")
            }
        }
    }
}
