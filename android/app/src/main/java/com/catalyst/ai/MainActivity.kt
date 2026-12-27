package com.catalyst.ai

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.catalyst.ai.data.SharedContentHolder
import com.catalyst.ai.ui.AppNavGraph
import com.catalyst.ai.ui.screen.LockScreen
import com.catalyst.ai.ui.screen.OnboardingScreen
import com.catalyst.ai.ui.theme.CatalystTheme
import com.catalyst.ai.util.compressImageUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingShareIntent(intent)
        setContent {
            val container = (application as CatalystApp).container
            val settings by container.settingsRepository.settings.collectAsState()
            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val darkTheme = when (settings.themeMode) {
                "light" -> false
                "dark" -> true
                else -> systemDark
            }
            val colorTheme = com.catalyst.ai.ui.theme.AppColorTheme.fromId(settings.themePalette)
            CatalystTheme(darkTheme = darkTheme, colorTheme = colorTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Gate()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        intent?.getStringExtra(com.catalyst.ai.data.WidgetNavigationHolder.EXTRA_WIDGET_TARGET)?.let { target ->
            com.catalyst.ai.data.WidgetNavigationHolder.offer(target)
            intent.removeExtra(com.catalyst.ai.data.WidgetNavigationHolder.EXTRA_WIDGET_TARGET)
            val container = (application as CatalystApp).container
            if (!container.settingsRepository.get().isReadyToUse) {
                container.settingsRepository.enableLocalMode()
            }
        }
        if (intent?.action != Intent.ACTION_SEND) return
        val type = intent.type.orEmpty()

        // Pastikan aplikasi sudah siap masuk mode lokal jika belum pernah onboarding
        val container = (application as CatalystApp).container
        if (!container.settingsRepository.get().isReadyToUse) {
            container.settingsRepository.enableLocalMode()
        }

        if (type.startsWith("image/")) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            } ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri

            val sourceHint = listOfNotNull(
                referrer?.host,
                referrer?.toString(),
                callingPackage,
                uri?.authority,
                uri?.toString(),
                intent.getStringExtra(Intent.EXTRA_SUBJECT),
                intent.getStringExtra(Intent.EXTRA_TITLE),
                intent.getStringExtra(Intent.EXTRA_TEXT)
            ).joinToString(" ")

            if (uri != null) {
                lifecycleScope.launch {
                    val bytes = withContext(Dispatchers.IO) {
                        compressImageUri(this@MainActivity, uri)
                    }
                    if (bytes != null) {
                        SharedContentHolder.offer(
                            SharedContentHolder.Payload.Image(bytes = bytes, sourceHint = sourceHint)
                        )
                    }
                }
            }
        } else if (type.startsWith("text/")) {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
            val sourceHint = listOfNotNull(
                referrer?.host,
                referrer?.toString(),
                callingPackage,
                intent.getStringExtra(Intent.EXTRA_SUBJECT),
                intent.getStringExtra(Intent.EXTRA_TITLE)
            ).joinToString(" ")
            if (!sharedText.isNullOrBlank()) {
                SharedContentHolder.offer(
                    SharedContentHolder.Payload.Text(text = sharedText, sourceHint = sourceHint)
                )
            }
        }

        // Bersihkan action agar tidak diproses ulang saat rotasi layar
        intent.action = Intent.ACTION_MAIN
    }

    override fun onStop() {
        super.onStop()
        (application as CatalystApp).container.lockSession.markBackgrounded()
    }
}

@Composable
private fun Gate() {
    val ctx = LocalContext.current
    val app = ctx.applicationContext as CatalystApp
    val container = app.container
    val session = container.lockSession

    val settings by container.settingsRepository.settings.collectAsState()
    var locked by remember { mutableStateOf(session.shouldLock()) }
    var openSettingsInitially by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START && session.shouldLock()) {
                locked = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
    }

    when {
        locked -> {
            // Coba biometric dulu kalau aktif
            val activity = ctx as? FragmentActivity
            LaunchedEffect(locked) {
                val s = container.settingsRepository.get()
                if (s.biometricEnabled && activity != null &&
                    com.catalyst.ai.security.BiometricHelper.canAuthenticate(ctx)) {
                    com.catalyst.ai.security.BiometricHelper.prompt(
                        activity = activity,
                        title = "Buka Catalyst",
                        subtitle = "Pakai sidik jari / wajah untuk membuka",
                        onSuccess = {
                            session.markUnlocked()
                            locked = false
                        }
                    )
                }
            }
            LockScreen(onPinComplete = { entered ->
                val ok = container.settingsRepository.verifyPin(entered)
                if (ok) {
                    session.markUnlocked()
                    locked = false
                }
                ok
            })
        }
        !settings.isReadyToUse -> {
            var showQrScan by remember { mutableStateOf(false) }
            if (showQrScan) {
                com.catalyst.ai.ui.screen.QrScanScreen(
                    onBack = { showQrScan = false },
                    onResult = { value ->
                        val res = container.configShareManager.importFromJson(value)
                        if (res.isSuccess) {
                            // Jalankan di appScope (AppContainer) agar tidak ter-cancel saat showQrScan = false / Gate pindah layar.
                            container.launchReloadAllFromCloud(clearLocalFirst = true, pushPendingFirst = false)
                            showQrScan = false
                        }
                    }
                )
            } else {
                OnboardingScreen(
                    onLoginBackend = { rawUrl, rawSecret ->
                        runCatching {
                            val cleanUrl = rawUrl.trim()
                                .replace(Regex("\\s"), "")
                                .replace(Regex("/macros/u/\\d+/s/"), "/macros/s/")
                            val cleanSecret = rawSecret.trim()
                            require(cleanUrl.startsWith("https://") && cleanUrl.contains("script.google.com")) {
                                "URL harus Web App Apps Script (diawali https://script.google.com)."
                            }
                            require(!cleanUrl.endsWith("/dev", ignoreCase = true)) {
                                "Gunakan URL Deployment yang berakhiran /exec (bukan /dev)."
                            }
                            require(cleanSecret.isNotBlank()) { "Secret / kata sandi tidak boleh kosong." }

                            when (val test = container.webhookClient.testConnection(cleanUrl, cleanSecret)) {
                                is com.catalyst.ai.network.WebhookClient.TestResult.Ok -> {
                                    val cur = container.settingsRepository.get()
                                    openSettingsInitially = false
                                    container.settingsRepository.save(
                                        cur.copy(webhookUrl = cleanUrl, webhookSecret = cleanSecret)
                                    )
                                    container.launchReloadAllFromCloud(clearLocalFirst = true, pushPendingFirst = false)
                                }
                                com.catalyst.ai.network.WebhookClient.TestResult.SecretMismatch -> {
                                    error("Secret tidak cocok. Jika ini Google Sheet baru, gunakan tab Daftar → Setup Cloud Google Sheet.")
                                }
                                is com.catalyst.ai.network.WebhookClient.TestResult.Network -> {
                                    error(test.message)
                                }
                                com.catalyst.ai.network.WebhookClient.TestResult.UrlEmpty -> {
                                    error("URL Web App belum diisi.")
                                }
                                com.catalyst.ai.network.WebhookClient.TestResult.SecretEmpty -> {
                                    error("Secret belum diisi.")
                                }
                            }
                        }
                    },
                    onVerifyCloud = { rawUrl, rawSecret, rawGeminiKey ->
                        runCatching {
                            val cleanGemini = rawGeminiKey.trim()
                            if (cleanGemini.isNotEmpty()) {
                                when (val gk = container.geminiClient.validateApiKey(cleanGemini)) {
                                    is com.catalyst.ai.network.GeminiKeyValidationResult.Invalid -> error(gk.message)
                                    is com.catalyst.ai.network.GeminiKeyValidationResult.Valid -> Unit
                                }
                            }
                            val cleanUrl = rawUrl.trim()
                                .replace(Regex("\\s"), "")
                                .replace(Regex("/macros/u/\\d+/s/"), "/macros/s/")
                            val cleanSecret = rawSecret.trim()
                            require(cleanUrl.startsWith("https://") && cleanUrl.contains("script.google.com")) {
                                "URL harus Web App Apps Script (diawali https://script.google.com)."
                            }
                            require(!cleanUrl.endsWith("/dev", ignoreCase = true)) {
                                "Gunakan URL Deployment yang berakhiran /exec (bukan /dev)."
                            }
                            require(cleanSecret.length >= 8) { "Secret baru minimal 8 karakter." }

                            val okResult = when (val firstTest = container.webhookClient.testConnection(cleanUrl, cleanSecret)) {
                                is com.catalyst.ai.network.WebhookClient.TestResult.Ok -> firstTest
                                com.catalyst.ai.network.WebhookClient.TestResult.SecretMismatch -> {
                                    when (val boot = container.webhookClient.setRemoteSecret(cleanUrl, oldSecret = "", newSecret = cleanSecret)) {
                                        is com.catalyst.ai.network.WebhookClient.SetSecretResult.Ok -> {
                                            when (val verify = container.webhookClient.testConnection(cleanUrl, cleanSecret)) {
                                                is com.catalyst.ai.network.WebhookClient.TestResult.Ok -> verify
                                                is com.catalyst.ai.network.WebhookClient.TestResult.Network -> error(verify.message)
                                                else -> error("Secret berhasil diset, tetapi gagal memverifikasi Sheet. Pastikan Apps Script dibuka dari Google Sheets (Extensions → Apps Script).")
                                            }
                                        }
                                        com.catalyst.ai.network.WebhookClient.SetSecretResult.OldSecretMismatch -> {
                                            error("Apps Script ini sudah memakai Secret lain. Gunakan tab Masuk dengan secret lamanya, atau hapus WEBHOOK_SECRET di Script Properties.")
                                        }
                                        com.catalyst.ai.network.WebhookClient.SetSecretResult.NewSecretTooShort -> {
                                            error("Secret minimal 8 karakter.")
                                        }
                                        com.catalyst.ai.network.WebhookClient.SetSecretResult.UrlEmpty -> {
                                            error("URL Web App belum diisi.")
                                        }
                                        is com.catalyst.ai.network.WebhookClient.SetSecretResult.Network -> {
                                            error(boot.message)
                                        }
                                    }
                                }
                                is com.catalyst.ai.network.WebhookClient.TestResult.Network -> error(firstTest.message)
                                com.catalyst.ai.network.WebhookClient.TestResult.UrlEmpty -> error("URL Web App belum diisi.")
                                com.catalyst.ai.network.WebhookClient.TestResult.SecretEmpty -> error("Secret belum diisi.")
                            }
                            okResult.transactionCount > 0 || okResult.debtCount > 0
                        }
                    },
                    onFinishCloudSetup = { rawUrl, rawSecret, rawGemini, entries, hasExistingData ->
                        runCatching {
                            val cleanUrl = rawUrl.trim()
                                .replace(Regex("\\s"), "")
                                .replace(Regex("/macros/u/\\d+/s/"), "/macros/s/")
                            val cleanSecret = rawSecret.trim()
                            val cleanGemini = rawGemini.trim()
                            val cur = container.settingsRepository.get()
                            openSettingsInitially = false
                            container.settingsRepository.save(
                                cur.copy(
                                    webhookUrl = cleanUrl,
                                    webhookSecret = cleanSecret,
                                    geminiKey = cleanGemini.ifBlank { cur.geminiKey }
                                )
                            )
                            if (hasExistingData) {
                                container.launchReloadAllFromCloud(clearLocalFirst = true, pushPendingFirst = false)
                            } else {
                                // Pastikan data lokal sisa akun sebelumnya bersih sebelum menyimpan saldo awal ke Sheet baru/kosong
                                container.clearLocalFinanceData(includeReception = false)
                                val sanitized = com.catalyst.ai.util.InitialBalanceHelper.sanitizeEntries(entries)
                                sanitized.forEach { entry ->
                                    container.settingsRepository.addAccount(entry.wallet)
                                }
                                val txs = com.catalyst.ai.util.InitialBalanceHelper.buildTransactions(sanitized)
                                txs.forEach { tx ->
                                    container.repository.saveAndSync(tx, notify = false, announce = false)
                                }
                                container.launchReloadAllFromCloud(clearLocalFirst = false, pushPendingFirst = true)
                            }
                        }
                    },
                    onImportFile = { uri ->
                        // Coba restore sebagai full backup (Google Drive) dulu; jika bukan, impor sebagai ConfigBundle
                        val backupRes = container.backupManager.restoreFrom(uri)
                        if (backupRes.isSuccess) {
                            if (container.settingsRepository.get().isConfigured) {
                                container.launchReloadAllFromCloud(clearLocalFirst = false, pushPendingFirst = false)
                            }
                            Result.success(Unit)
                        } else {
                            container.configShareManager.importFromUri(uri).map {
                                container.launchReloadAllFromCloud(clearLocalFirst = true, pushPendingFirst = false)
                            }
                        }
                    },
                    onImportJsonText = { rawJson ->
                        val backupRes = runCatching { container.backupManager.restoreFromJsonString(rawJson) }
                        if (backupRes.isSuccess) {
                            if (container.settingsRepository.get().isConfigured) {
                                container.launchReloadAllFromCloud(clearLocalFirst = false, pushPendingFirst = false)
                            }
                            Result.success(Unit)
                        } else {
                            container.configShareManager.importFromJson(rawJson).map {
                                container.launchReloadAllFromCloud(clearLocalFirst = true, pushPendingFirst = false)
                            }
                        }
                    },
                    onFinishLocalSetup = { entries ->
                        openSettingsInitially = false
                        val sanitized = com.catalyst.ai.util.InitialBalanceHelper.sanitizeEntries(entries)
                        sanitized.forEach { entry ->
                            container.settingsRepository.addAccount(entry.wallet)
                        }
                        val txs = com.catalyst.ai.util.InitialBalanceHelper.buildTransactions(sanitized)
                        txs.forEach { tx ->
                            container.repository.saveLocal(tx)
                        }
                        container.settingsRepository.enableLocalMode()
                    },
                    onScanQr = { showQrScan = true },
                    onImportSuccess = { /* settings.isReadyToUse akan true → Gate auto-route ke AppNavGraph */ }
                )
            }
        }
        else -> {
            AppNavGraph(
                initialRoute = if (openSettingsInitially) com.catalyst.ai.ui.Routes.Settings
                else com.catalyst.ai.ui.Routes.Main
            )
        }
    }
}
