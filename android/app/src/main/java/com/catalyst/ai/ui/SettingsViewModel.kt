package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.AppSettings
import com.catalyst.ai.data.SettingsRepository
import com.catalyst.ai.network.WebhookClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val container: AppContainer,
    private val repo: SettingsRepository,
    private val webhook: WebhookClient,
    private val configShare: com.catalyst.ai.data.ConfigShareManager,
    private val backupManager: com.catalyst.ai.data.BackupManager,
    private val successNotifier: com.catalyst.ai.notification.SuccessNotifier
) : ViewModel() {

    data class State(
        val geminiKey: String = "",
        val webhookUrl: String = "",
        val webhookSecret: String = "",
        val telegramToken: String = "",
        val telegramChatId: String = "",
        val receptionModeEnabled: Boolean = false,
        val envelopeWebhookUrl: String = "",
        val envelopeWebhookSecret: String = "",
        val envelopeTesting: Boolean = false,
        val envelopeTestResult: String? = null,
        val envelopeTestError: Boolean = false,
        val envelopeSecretSyncing: Boolean = false,
        val envelopeSecretSyncResult: String? = null,
        val envelopeSecretSyncError: Boolean = false,
        val envelopeSaved: Boolean = false,
        val businessModeEnabled: Boolean = false,
        val businessWebhookUrl: String = "",
        val businessWebhookSecret: String = "",
        val businessTesting: Boolean = false,
        val businessTestResult: String? = null,
        val businessTestError: Boolean = false,
        val businessSaved: Boolean = false,
        val pinEnabled: Boolean = false,
        val biometricEnabled: Boolean = false,
        val autoLockMinutes: Int = 5,
        val themeMode: String = "system",
        val themePalette: String = "berry",
        val reminderEnabled: Boolean = true,
        val reminderTime: String = "21:00",
        val successNotifEnabled: Boolean = true,
        val useLocalDatabase: Boolean = false,
        val showBackendInSettings: Boolean = false,
        val testing: Boolean = false,
        val testResult: String? = null,
        val testError: Boolean = false,
        val secretSyncing: Boolean = false,
        val secretSyncResult: String? = null,
        val secretSyncError: Boolean = false,
        val botSetupLoading: Boolean = false,
        val botSetupResult: String? = null,
        val botSetupError: Boolean = false,
        val backupWorking: Boolean = false,
        val backupResult: String? = null,
        val backupError: Boolean = false,
        val importing: Boolean = false,
        val importResult: String? = null,
        val importError: Boolean = false,
        val dataResetting: Boolean = false,
        val dataResetError: String? = null,
        val dataResetNeedsCodeGsUpdate: Boolean = false,
        val showInitialBalanceSheet: Boolean = false,
        val initialBalanceSaving: Boolean = false,
        val saved: Boolean = false,
        val geminiSaved: Boolean = false,
        val geminiValidating: Boolean = false,
        val geminiResult: String? = null,
        val geminiError: Boolean = false
    ) {
        val isBackendConfigured: Boolean
            get() = webhookUrl.isNotBlank() && webhookSecret.isNotBlank()
        val shouldShowBackendInSettings: Boolean
            get() = isBackendConfigured || showBackendInSettings
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state

        init {
        refreshFromRepo()
        viewModelScope.launch {
            repo.settings.collect { s ->
                _state.value = _state.value.copy(
                    useLocalDatabase = s.useLocalDatabase,
                    showBackendInSettings = s.showBackendInSettings,
                    receptionModeEnabled = s.receptionModeEnabled,
                    businessModeEnabled = s.businessModeEnabled,
                    pinEnabled = s.pinEnabled,
                    biometricEnabled = s.biometricEnabled,
                    autoLockMinutes = s.autoLockMinutes,
                    themeMode = s.themeMode,
                    themePalette = s.themePalette,
                    reminderEnabled = s.reminderEnabled,
                    reminderTime = s.reminderTime,
                    successNotifEnabled = s.successNotifEnabled
                )
            }
        }
    }

    fun refreshFromRepo() {
        val s = repo.get()
        _state.value = _state.value.copy(
            geminiKey = s.geminiKey,
            webhookUrl = s.webhookUrl,
            webhookSecret = s.webhookSecret,
            telegramToken = s.telegramToken,
            telegramChatId = s.telegramChatId,
            receptionModeEnabled = s.receptionModeEnabled,
            envelopeWebhookUrl = s.envelopeWebhookUrl,
            envelopeWebhookSecret = s.envelopeWebhookSecret,
            businessModeEnabled = s.businessModeEnabled,
            businessWebhookUrl = s.businessWebhookUrl,
            businessWebhookSecret = s.businessWebhookSecret,
            pinEnabled = s.pinEnabled,
            biometricEnabled = s.biometricEnabled,
            autoLockMinutes = s.autoLockMinutes,
            themeMode = s.themeMode,
            themePalette = s.themePalette,
            reminderEnabled = s.reminderEnabled,
            reminderTime = s.reminderTime,
            successNotifEnabled = s.successNotifEnabled,
            useLocalDatabase = s.useLocalDatabase,
            showBackendInSettings = s.showBackendInSettings
        )
    }

    fun update(transform: (State) -> State) {
        _state.value = transform(_state.value).copy(
            saved = false,
            geminiSaved = false,
            envelopeSaved = false,
            businessSaved = false,
            testResult = null,
            envelopeTestResult = null,
            businessTestResult = null
        )
    }

    fun setBusinessMode(enabled: Boolean) {
        repo.setBusinessModeEnabled(enabled)
        _state.value = _state.value.copy(businessModeEnabled = enabled)
        if (enabled && repo.get().isBusinessCloudConfigured) {
            container.launchReloadBusinessFromCloud(clearLocalFirst = false)
        }
    }

    fun saveBusinessBackend() {
        val s = _state.value
        val prev = repo.get().effectiveBusinessUrl()
        repo.saveBusinessBackend(s.businessWebhookUrl, s.businessWebhookSecret)
        val updated = repo.get()
        _state.value = _state.value.copy(
            businessWebhookUrl = updated.businessWebhookUrl,
            businessWebhookSecret = updated.businessWebhookSecret,
            businessSaved = true,
            businessTestResult = null
        )
        if (updated.isBusinessCloudConfigured) {
            container.launchReloadBusinessFromCloud(clearLocalFirst = prev != updated.effectiveBusinessUrl())
        }
    }

    fun clearBusinessBackend() {
        val prev = repo.get().effectiveBusinessUrl()
        repo.clearBusinessBackend()
        val updated = repo.get()
        _state.value = _state.value.copy(
            businessWebhookUrl = "",
            businessWebhookSecret = "",
            businessSaved = true,
            businessTestResult = null
        )
        if (updated.isBusinessCloudConfigured) {
            container.launchReloadBusinessFromCloud(clearLocalFirst = prev != updated.effectiveBusinessUrl())
        }
    }

    fun generateBusinessSecret() {
        val chars = ("ABCDEFGHIJKLMNOPQRSTUVWXYZ" + "abcdefghijklmnopqrstuvwxyz0123456789").toCharArray()
        val rand = java.security.SecureRandom()
        val sb = StringBuilder()
        repeat(32) { sb.append(chars[rand.nextInt(chars.size)]) }
        _state.value = _state.value.copy(
            businessWebhookSecret = sb.toString(),
            businessSaved = false,
            businessTestResult = null
        )
    }

    /** Hubungkan link spreadsheet khusus Mode Bisnis (auto-set secret bila sheet baru) lalu simpan. */
    fun connectAndSaveBusinessBackend() {
        viewModelScope.launch {
            val s = _state.value
            val cleanUrl = s.businessWebhookUrl.trim()
                .replace(Regex("\\s"), "")
                .replace(Regex("/macros/u/\\d+/s/"), "/macros/s/")
            val cleanSecret = s.businessWebhookSecret.trim()
            if (cleanUrl.isBlank()) {
                _state.value = s.copy(businessTestResult = "URL Web App Bisnis belum diisi.", businessTestError = true)
                return@launch
            }
            if (cleanSecret.length < 8) {
                _state.value = s.copy(businessTestResult = "Secret bisnis minimal 8 karakter.", businessTestError = true)
                return@launch
            }
            _state.value = s.copy(
                businessWebhookUrl = cleanUrl,
                businessWebhookSecret = cleanSecret,
                businessTesting = true,
                businessTestResult = null
            )
            val test = webhook.testConnection(cleanUrl, cleanSecret)
            when (test) {
                is com.catalyst.ai.network.WebhookClient.TestResult.Ok -> {
                    _state.value = _state.value.copy(businessTesting = false)
                    saveBusinessBackend()
                    _state.value = _state.value.copy(
                        businessTestResult = "Terhubung ke Google Sheet Bisnis ✓",
                        businessTestError = false
                    )
                }
                com.catalyst.ai.network.WebhookClient.TestResult.SecretMismatch -> {
                    val storedOld = repo.get().businessWebhookSecret
                    val boot = webhook.setRemoteSecret(cleanUrl, oldSecret = storedOld, newSecret = cleanSecret)
                    when (boot) {
                        is com.catalyst.ai.network.WebhookClient.SetSecretResult.Ok -> {
                            _state.value = _state.value.copy(businessTesting = false)
                            saveBusinessBackend()
                            _state.value = _state.value.copy(
                                businessTestResult = "${boot.message} • Link Bisnis aktif ✓",
                                businessTestError = false
                            )
                        }
                        com.catalyst.ai.network.WebhookClient.SetSecretResult.OldSecretMismatch -> {
                            _state.value = _state.value.copy(
                                businessTesting = false,
                                businessTestResult = "Secret tidak cocok dengan Apps Script. Reset di Script Properties atau masukkan secret lama.",
                                businessTestError = true
                            )
                        }
                        is com.catalyst.ai.network.WebhookClient.SetSecretResult.Network -> {
                            _state.value = _state.value.copy(
                                businessTesting = false,
                                businessTestResult = boot.message,
                                businessTestError = true
                            )
                        }
                        else -> {
                            _state.value = _state.value.copy(
                                businessTesting = false,
                                businessTestResult = "Gagal menyetel secret bisnis.",
                                businessTestError = true
                            )
                        }
                    }
                }
                is com.catalyst.ai.network.WebhookClient.TestResult.Network -> {
                    _state.value = _state.value.copy(
                        businessTesting = false,
                        businessTestResult = test.message,
                        businessTestError = true
                    )
                }
                com.catalyst.ai.network.WebhookClient.TestResult.UrlEmpty -> {
                    _state.value = _state.value.copy(businessTesting = false, businessTestResult = "URL belum diisi.", businessTestError = true)
                }
                com.catalyst.ai.network.WebhookClient.TestResult.SecretEmpty -> {
                    _state.value = _state.value.copy(businessTesting = false, businessTestResult = "Secret belum diisi.", businessTestError = true)
                }
            }
        }
    }

    fun setReceptionMode(enabled: Boolean) {
        repo.setReceptionModeEnabled(enabled)
        _state.value = _state.value.copy(receptionModeEnabled = enabled)
        if (enabled && repo.get().isEnvelopeCloudConfigured) {
            container.launchReloadEnvelopeFromCloud(clearLocalFirst = false)
        }
    }

    fun saveEnvelopeBackend() {
        val s = _state.value
        val wasConfigured = repo.get().isEnvelopeCloudConfigured
        repo.saveEnvelopeBackend(s.envelopeWebhookUrl, s.envelopeWebhookSecret)
        val updated = repo.get()
        _state.value = _state.value.copy(
            envelopeWebhookUrl = updated.envelopeWebhookUrl,
            envelopeWebhookSecret = updated.envelopeWebhookSecret,
            envelopeSaved = true,
            envelopeTestResult = null
        )
        if (repo.envelopeBackendChanged) {
            repo.envelopeBackendChanged = false
            container.launchReloadEnvelopeFromCloud(clearLocalFirst = true)
        } else if (!wasConfigured && updated.isEnvelopeCloudConfigured) {
            container.launchReloadEnvelopeFromCloud(clearLocalFirst = false)
        }
    }

    /** Hubungkan link spreadsheet resepsi secara otomatis (auto-set secret jika sheet baru) lalu simpan. */
    fun connectAndSaveEnvelopeBackend() {
        viewModelScope.launch {
            val s = _state.value
            val cleanUrl = s.envelopeWebhookUrl.trim()
                .replace(Regex("\\s"), "")
                .replace(Regex("/macros/u/\\d+/s/"), "/macros/s/")
            val cleanSecret = s.envelopeWebhookSecret.trim()
            if (cleanUrl.isBlank()) {
                _state.value = s.copy(envelopeTestResult = "URL Web App Resepsi belum diisi.", envelopeTestError = true)
                return@launch
            }
            if (cleanSecret.length < 8) {
                _state.value = s.copy(envelopeTestResult = "Secret resepsi minimal 8 karakter.", envelopeTestError = true)
                return@launch
            }
            _state.value = s.copy(
                envelopeWebhookUrl = cleanUrl,
                envelopeWebhookSecret = cleanSecret,
                envelopeTesting = true,
                envelopeTestResult = null,
                envelopeSecretSyncResult = null
            )
            val test = webhook.testEnvelopeConnection(cleanUrl, cleanSecret)
            when (test) {
                is com.catalyst.ai.network.WebhookClient.TestResult.Ok -> {
                    _state.value = _state.value.copy(envelopeTesting = false)
                    saveEnvelopeBackend()
                    _state.value = _state.value.copy(
                        envelopeTestResult = "Terhubung! ${test.transactionCount} catatan amplop siap.",
                        envelopeTestError = false
                    )
                }
                com.catalyst.ai.network.WebhookClient.TestResult.SecretMismatch -> {
                    val storedOld = repo.get().envelopeWebhookSecret
                    val boot = webhook.setRemoteSecret(cleanUrl, oldSecret = storedOld, newSecret = cleanSecret)
                    when (boot) {
                        is com.catalyst.ai.network.WebhookClient.SetSecretResult.Ok -> {
                            _state.value = _state.value.copy(envelopeTesting = false)
                            saveEnvelopeBackend()
                            _state.value = _state.value.copy(
                                envelopeTestResult = "${boot.message} • Link resepsi aktif ✓",
                                envelopeTestError = false
                            )
                        }
                        com.catalyst.ai.network.WebhookClient.SetSecretResult.OldSecretMismatch -> {
                            _state.value = _state.value.copy(
                                envelopeTesting = false,
                                envelopeTestResult = "Secret tidak cocok dengan Apps Script. Reset di Script Properties atau masukkan secret lama.",
                                envelopeTestError = true
                            )
                        }
                        is com.catalyst.ai.network.WebhookClient.SetSecretResult.Network -> {
                            _state.value = _state.value.copy(
                                envelopeTesting = false,
                                envelopeTestResult = boot.message,
                                envelopeTestError = true
                            )
                        }
                        else -> {
                            _state.value = _state.value.copy(
                                envelopeTesting = false,
                                envelopeTestResult = "Gagal menyetel secret resepsi.",
                                envelopeTestError = true
                            )
                        }
                    }
                }
                is com.catalyst.ai.network.WebhookClient.TestResult.Network -> {
                    _state.value = _state.value.copy(
                        envelopeTesting = false,
                        envelopeTestResult = test.message,
                        envelopeTestError = true
                    )
                }
                com.catalyst.ai.network.WebhookClient.TestResult.UrlEmpty -> {
                    _state.value = _state.value.copy(envelopeTesting = false, envelopeTestResult = "URL belum diisi.", envelopeTestError = true)
                }
                com.catalyst.ai.network.WebhookClient.TestResult.SecretEmpty -> {
                    _state.value = _state.value.copy(envelopeTesting = false, envelopeTestResult = "Secret belum diisi.", envelopeTestError = true)
                }
            }
        }
    }

    fun clearEnvelopeBackend() {
        repo.clearEnvelopeBackend()
        _state.value = _state.value.copy(
            envelopeWebhookUrl = "",
            envelopeWebhookSecret = "",
            envelopeSaved = true,
            envelopeTestResult = null
        )
        if (repo.envelopeBackendChanged) {
            repo.envelopeBackendChanged = false
            container.launchReloadEnvelopeFromCloud(clearLocalFirst = true)
        }
    }

    fun generateEnvelopeSecret() {
        val chars = ("ABCDEFGHIJKLMNOPQRSTUVWXYZ" + "abcdefghijklmnopqrstuvwxyz0123456789").toCharArray()
        val rand = java.security.SecureRandom()
        val sb = StringBuilder()
        repeat(32) { sb.append(chars[rand.nextInt(chars.size)]) }
        _state.value = _state.value.copy(
            envelopeWebhookSecret = sb.toString(),
            envelopeSaved = false,
            envelopeTestResult = null
        )
    }

    fun testEnvelopeConnection() {
        viewModelScope.launch {
            _state.value = _state.value.copy(envelopeTesting = true, envelopeTestResult = null)
            val s = _state.value
            val result = webhook.testEnvelopeConnection(s.envelopeWebhookUrl, s.envelopeWebhookSecret)
            val (msg, isErr) = when (result) {
                is com.catalyst.ai.network.WebhookClient.TestResult.Ok ->
                    "Berhasil. ${result.transactionCount} catatan amplop di sheet." to false
                com.catalyst.ai.network.WebhookClient.TestResult.UrlEmpty ->
                    "URL belum diisi" to true
                com.catalyst.ai.network.WebhookClient.TestResult.SecretEmpty ->
                    "Secret belum diisi" to true
                com.catalyst.ai.network.WebhookClient.TestResult.SecretMismatch ->
                    "Webhook Secret tidak cocok dengan Apps Script." to true
                is com.catalyst.ai.network.WebhookClient.TestResult.Network ->
                    "Gagal: ${result.message}" to true
            }
            _state.value = _state.value.copy(
                envelopeTesting = false,
                envelopeTestResult = msg,
                envelopeTestError = isErr
            )
        }
    }

    fun syncEnvelopeSecretToBackend() {
        viewModelScope.launch {
            val s = _state.value
            _state.value = s.copy(envelopeSecretSyncing = true, envelopeSecretSyncResult = null)
            val storedOld = repo.get().envelopeWebhookSecret
            val r = webhook.setRemoteSecret(
                url = s.envelopeWebhookUrl,
                oldSecret = storedOld,
                newSecret = s.envelopeWebhookSecret
            )
            val (msg, isErr) = when (r) {
                is com.catalyst.ai.network.WebhookClient.SetSecretResult.Ok -> r.message to false
                com.catalyst.ai.network.WebhookClient.SetSecretResult.UrlEmpty -> "URL belum diisi" to true
                com.catalyst.ai.network.WebhookClient.SetSecretResult.NewSecretTooShort -> "Secret minimal 8 karakter" to true
                com.catalyst.ai.network.WebhookClient.SetSecretResult.OldSecretMismatch ->
                    "Secret lama tidak cocok. Reset di Script Properties." to true
                is com.catalyst.ai.network.WebhookClient.SetSecretResult.Network -> "Gagal: ${r.message}" to true
            }
            if (!isErr) {
                repo.saveEnvelopeBackend(s.envelopeWebhookUrl, s.envelopeWebhookSecret)
            }
            _state.value = _state.value.copy(
                envelopeSecretSyncing = false,
                envelopeSecretSyncResult = msg,
                envelopeSecretSyncError = isErr,
                envelopeSaved = !isErr
            )
        }
    }

    fun saveGeminiKey() {
        val s = _state.value
        if (s.geminiValidating) return
        val clean = s.geminiKey.trim()
        val current = repo.get()
        if (clean.isEmpty()) {
            repo.save(current.copy(geminiKey = ""))
            _state.value = s.copy(
                geminiKey = "",
                geminiSaved = false,
                geminiValidating = false,
                geminiResult = "Gemini API Key dihapus.",
                geminiError = false
            )
            return
        }
        _state.value = s.copy(
            geminiKey = clean,
            geminiValidating = true,
            geminiSaved = false,
            geminiResult = null,
            geminiError = false
        )
        viewModelScope.launch {
            val res = container.geminiClient.validateApiKey(clean)
            when (res) {
                is com.catalyst.ai.network.GeminiKeyValidationResult.Valid -> {
                    val latest = repo.get()
                    repo.save(latest.copy(geminiKey = clean))
                    _state.value = _state.value.copy(
                        geminiKey = clean,
                        geminiValidating = false,
                        geminiSaved = true,
                        geminiResult = res.message,
                        geminiError = false
                    )
                }
                is com.catalyst.ai.network.GeminiKeyValidationResult.Invalid -> {
                    _state.value = _state.value.copy(
                        geminiValidating = false,
                        geminiSaved = false,
                        geminiResult = res.message,
                        geminiError = true
                    )
                }
            }
        }
    }

    fun save() {
        val wasConfigured = repo.get().isConfigured
        val s = _state.value
        repo.save(
            AppSettings(
                geminiKey = repo.get().geminiKey,
                webhookUrl = s.webhookUrl,
                webhookSecret = s.webhookSecret,
                telegramToken = s.telegramToken,
                telegramChatId = s.telegramChatId,
                useLocalDatabase = s.useLocalDatabase,
                showBackendInSettings = s.showBackendInSettings,
                envelopeWebhookUrl = s.envelopeWebhookUrl,
                envelopeWebhookSecret = s.envelopeWebhookSecret
            )
        )
        val updated = repo.get()
        _state.value = s.copy(
            webhookUrl = updated.webhookUrl,
            webhookSecret = updated.webhookSecret,
            envelopeWebhookUrl = updated.envelopeWebhookUrl,
            envelopeWebhookSecret = updated.envelopeWebhookSecret,
            saved = true,
            useLocalDatabase = updated.useLocalDatabase,
            showBackendInSettings = updated.showBackendInSettings
        )

        if (repo.backendChanged) {
            // Jika Sheet baru masih kosong, otomatis unggah data HP ke Sheet baru; jika sudah berisi data, tarik dari Sheet
            repo.backendChanged = false
            repo.envelopeBackendChanged = false
            awaitReloadForBanner(
                loadingMsg = "Pengaturan disimpan, menyinkronkan dengan Google Sheet baru...",
                deferred = container.launchConnectOrSwitchBackend(
                    includeEnvelopes = !updated.hasCustomEnvelopeBackend
                )
            )
        } else if (updated.isConfigured) {
            // Selalu sinkronkan & muat ulang cloud saat Simpan ditekan (termasuk setelah update versi Code.gs pada URL yang sama)
            awaitReloadForBanner(
                loadingMsg = if (!wasConfigured) {
                    "Terhubung! Menyinkronkan data lokal & cloud..."
                } else {
                    "Pengaturan disimpan, menyinkronkan data dari cloud..."
                },
                deferred = container.launchReloadAllFromCloud(
                    clearLocalFirst = false,
                    pushPendingFirst = true,
                    includeEnvelopes = !updated.hasCustomEnvelopeBackend,
                    skipIfRecentMs = 0L
                )
            )
            if (repo.envelopeBackendChanged) {
                repo.envelopeBackendChanged = false
                container.launchReloadEnvelopeFromCloud(clearLocalFirst = true)
            }
        } else if (repo.envelopeBackendChanged) {
            repo.envelopeBackendChanged = false
            container.launchReloadEnvelopeFromCloud(clearLocalFirst = true)
        }
    }

    /** Hubungkan & simpan Google Sheet secara otomatis (auto-set secret jika Apps Script baru). */
    fun connectAndSaveBackend() {
        viewModelScope.launch {
            val s = _state.value
            val cleanUrl = s.webhookUrl.trim()
                .replace(Regex("\\s"), "")
                .replace(Regex("/macros/u/\\d+/s/"), "/macros/s/")
            val cleanSecret = s.webhookSecret.trim()
            if (cleanUrl.isBlank() && cleanSecret.isBlank()) {
                save()
                return@launch
            }
            if (cleanUrl.isBlank()) {
                _state.value = s.copy(testResult = "URL Web App belum diisi.", testError = true)
                return@launch
            }
            if (cleanSecret.length < 8) {
                _state.value = s.copy(testResult = "Secret minimal 8 karakter.", testError = true)
                return@launch
            }
            _state.value = s.copy(
                webhookUrl = cleanUrl,
                webhookSecret = cleanSecret,
                testing = true,
                testResult = null,
                secretSyncResult = null
            )
            when (val test = webhook.testConnection(cleanUrl, cleanSecret)) {
                is com.catalyst.ai.network.WebhookClient.TestResult.Ok -> {
                    _state.value = _state.value.copy(testing = false)
                    save()
                }
                com.catalyst.ai.network.WebhookClient.TestResult.SecretMismatch -> {
                    val storedOld = repo.get().webhookSecret
                    when (val boot = webhook.setRemoteSecret(cleanUrl, oldSecret = storedOld, newSecret = cleanSecret)) {
                        is com.catalyst.ai.network.WebhookClient.SetSecretResult.Ok -> {
                            _state.value = _state.value.copy(
                                testing = false,
                                secretSyncResult = boot.message,
                                secretSyncError = false
                            )
                            save()
                        }
                        com.catalyst.ai.network.WebhookClient.SetSecretResult.OldSecretMismatch -> {
                            _state.value = _state.value.copy(
                                testing = false,
                                testResult = "Secret tidak cocok dengan Apps Script. Gunakan secret lama atau hapus WEBHOOK_SECRET di Script Properties.",
                                testError = true
                            )
                        }
                        is com.catalyst.ai.network.WebhookClient.SetSecretResult.Network -> {
                            _state.value = _state.value.copy(
                                testing = false,
                                testResult = boot.message,
                                testError = true
                            )
                        }
                        else -> {
                            _state.value = _state.value.copy(
                                testing = false,
                                testResult = "Gagal menyetel secret ke Apps Script.",
                                testError = true
                            )
                        }
                    }
                }
                is com.catalyst.ai.network.WebhookClient.TestResult.Network -> {
                    _state.value = _state.value.copy(
                        testing = false,
                        testResult = test.message,
                        testError = true
                    )
                }
                com.catalyst.ai.network.WebhookClient.TestResult.UrlEmpty -> {
                    _state.value = _state.value.copy(testing = false, testResult = "URL belum diisi.", testError = true)
                }
                com.catalyst.ai.network.WebhookClient.TestResult.SecretEmpty -> {
                    _state.value = _state.value.copy(testing = false, testResult = "Secret belum diisi.", testError = true)
                }
            }
        }
    }

    fun pushAllLocalToSheet() {
        val s = _state.value
        if (s.webhookUrl.isNotBlank() && s.webhookSecret.isNotBlank()) {
            repo.save(
                repo.get().copy(
                    webhookUrl = s.webhookUrl,
                    webhookSecret = s.webhookSecret,
                    envelopeWebhookUrl = s.envelopeWebhookUrl,
                    envelopeWebhookSecret = s.envelopeWebhookSecret
                )
            )
            repo.backendChanged = false
            repo.envelopeBackendChanged = false
        }
        awaitReloadForBanner(
            loadingMsg = "Mengunggah seluruh data HP (transaksi, hutang, resepsi, budget, goal) ke Google Sheet...",
            deferred = container.launchPushAllLocalToCloud()
        )
    }

    private fun awaitReloadForBanner(
        loadingMsg: String,
        deferred: kotlinx.coroutines.Deferred<com.catalyst.ai.data.CloudSyncResult>
    ) {
        _state.value = _state.value.copy(importing = true, importResult = loadingMsg, importError = false)
        viewModelScope.launch {
            val sync = deferred.await()
            _state.value = _state.value.copy(
                importing = false,
                importResult = formatImportSummary(sync),
                importError = sync.errors.isNotEmpty()
            )
        }
    }

    fun disconnectBackendToLocal() {
        repo.disconnectBackendToLocal()
        val s = repo.get()
        _state.value = _state.value.copy(
            webhookUrl = "",
            webhookSecret = "",
            telegramToken = "",
            telegramChatId = "",
            useLocalDatabase = s.useLocalDatabase,
            showBackendInSettings = s.showBackendInSettings,
            saved = false,
            testResult = null
        )
    }

    fun setShowBackendInSettings(show: Boolean) {
        repo.setShowBackendInSettings(show)
        _state.value = _state.value.copy(showBackendInSettings = show)
    }

    fun testConnection() {
        viewModelScope.launch {
            _state.value = _state.value.copy(testing = true, testResult = null)
            val s = _state.value
            val tag = com.catalyst.ai.network.WebhookClient.shortDeploymentTag(s.webhookUrl)
            val result = webhook.testConnection(s.webhookUrl, s.webhookSecret)
            val (msg, isErr) = when (result) {
                is com.catalyst.ai.network.WebhookClient.TestResult.Ok ->
                    if (result.legacyWarning != null) {
                        "${result.transactionCount} transaksi terbaca, namun: ${result.legacyWarning}" to true
                    } else {
                        container.clearLegacyServerWarning()
                        val savedCfg = repo.get()
                        if (savedCfg.isConfigured && s.webhookUrl.trim() == savedCfg.webhookUrl) {
                            container.launchReloadAllFromCloud(
                                clearLocalFirst = false,
                                pushPendingFirst = true,
                                skipIfRecentMs = 0L
                            )
                        }
                        val verLabel = if (result.apiVersion > 0) "Code.gs v${result.apiVersion} • " else ""
                        "Berhasil (${verLabel}$tag): ${result.transactionCount} transaksi & ${result.debtCount} hutang/piutang siap." to false
                    }
                com.catalyst.ai.network.WebhookClient.TestResult.UrlEmpty ->
                    "URL belum diisi" to true
                com.catalyst.ai.network.WebhookClient.TestResult.SecretEmpty ->
                    "Secret belum diisi" to true
                com.catalyst.ai.network.WebhookClient.TestResult.SecretMismatch ->
                    "Webhook Secret tidak cocok pada URL $tag. Periksa Script Properties atau tekan Sync ke Apps Script." to true
                is com.catalyst.ai.network.WebhookClient.TestResult.Network ->
                    "Gagal ($tag): ${result.message}" to true
            }
            _state.value = _state.value.copy(testing = false, testResult = msg, testError = isErr)
        }
    }

    fun reset() {
        repo.reset()
        _state.value = State()
    }

    fun clearDataResetError() {
        _state.value = _state.value.copy(dataResetError = null, dataResetNeedsCodeGsUpdate = false)
    }

    fun dismissInitialBalanceSheet() {
        _state.value = _state.value.copy(showInitialBalanceSheet = false, initialBalanceSaving = false)
    }

    /**
     * Kosongkan semua data keuangan (di Google Sheet yang sama jika mode Cloud, serta database lokal HP),
     * tanpa menghapus URL Web App, Secret, API key, maupun pengaturan lain — lalu buka wizard Atur Saldo Awal.
     */
    fun resetAllDataKeepLink(
        includeReception: Boolean,
        onResetSuccess: (String) -> Unit
    ) {
        if (_state.value.dataResetting) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                dataResetting = true,
                dataResetError = null,
                dataResetNeedsCodeGsUpdate = false
            )
            val res = withContext(Dispatchers.IO) {
                container.resetAllDataKeepConnection(includeReception = includeReception)
            }
            res.fold(
                onSuccess = {
                    _state.value = _state.value.copy(
                        dataResetting = false,
                        dataResetError = null,
                        dataResetNeedsCodeGsUpdate = false,
                        showInitialBalanceSheet = true
                    )
                    val msg = if (repo.get().isConfigured) {
                        "Data Google Sheet & HP berhasil direset ke 0 ✓"
                    } else {
                        "Semua data lokal berhasil direset ke 0 ✓"
                    }
                    onResetSuccess(msg)
                },
                onFailure = { err ->
                    _state.value = _state.value.copy(
                        dataResetting = false,
                        dataResetError = err.message ?: "Gagal mereset data.",
                        dataResetNeedsCodeGsUpdate = err is WebhookClient.OutdatedAppsScriptException
                    )
                }
            )
        }
    }

    fun saveInitialBalancesAfterReset(
        entries: List<com.catalyst.ai.util.InitialBalanceEntry>,
        onDone: (String) -> Unit
    ) {
        if (_state.value.initialBalanceSaving) return
        viewModelScope.launch {
            _state.value = _state.value.copy(initialBalanceSaving = true)
            val res = withContext(Dispatchers.IO) {
                container.applyInitialBalancesAfterReset(entries)
            }
            _state.value = _state.value.copy(
                initialBalanceSaving = false,
                showInitialBalanceSheet = false
            )
            res.fold(
                onSuccess = { savedCount ->
                    onDone(
                        if (savedCount > 0) "Saldo awal $savedCount dompet berhasil disimpan ✓"
                        else "Siap mulai mencatat dari Rp 0 ✓"
                    )
                },
                onFailure = { err ->
                    onDone(err.message ?: "Gagal menyimpan saldo awal.")
                }
            )
        }
    }

    fun setPin(pin: String) {
        repo.setPin(pin)
        _state.value = _state.value.copy(pinEnabled = true)
    }

    fun disablePin() {
        repo.disablePin()
        _state.value = _state.value.copy(pinEnabled = false)
    }

    fun verifyPin(pin: String): Boolean = repo.verifyPin(pin)

    fun setAutoLockMinutes(minutes: Int) {
        repo.setAutoLockMinutes(minutes)
        _state.value = _state.value.copy(autoLockMinutes = minutes)
    }

    fun setThemeMode(mode: String) {
        repo.setThemeMode(mode)
        _state.value = _state.value.copy(themeMode = mode)
    }

    fun setThemePalette(palette: String) {
        val clean = com.catalyst.ai.ui.theme.AppColorTheme.fromId(palette).id
        repo.setThemePalette(clean)
        _state.value = _state.value.copy(themePalette = clean)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        repo.setBiometricEnabled(enabled)
        _state.value = _state.value.copy(biometricEnabled = enabled)
    }

    fun setReminder(ctx: android.content.Context, enabled: Boolean, time: String) {
        repo.setReminder(enabled, time)
        _state.value = _state.value.copy(reminderEnabled = enabled, reminderTime = time)
        if (enabled) {
            com.catalyst.ai.worker.Scheduler.scheduleDailyReminder(ctx, time)
        } else {
            com.catalyst.ai.worker.Scheduler.cancelDailyReminder(ctx)
        }
    }

    fun setSuccessNotifEnabled(enabled: Boolean) {
        repo.setSuccessNotifEnabled(enabled)
        _state.value = _state.value.copy(successNotifEnabled = enabled)
    }

    /** Kirim contoh notifikasi "pencatatan berhasil" (tanpa mencatat transaksi). */
    fun sendSampleSuccessNotif() = successNotifier.sendSampleAsync()

    /** Kirim contoh notifikasi reminder harian berbasis AI (tanpa menunggu jadwal). */
    fun sendSampleReminder(ctx: android.content.Context) =
        com.catalyst.ai.worker.DailyReminderWorker.sendSampleAsync(ctx)

    /** Hasilkan secret acak 32 char (bisa langsung dipakai). Hanya isi field, tidak push. */
    fun generateSecret() {
        val chars = ("ABCDEFGHIJKLMNOPQRSTUVWXYZ" +
            "abcdefghijklmnopqrstuvwxyz0123456789").toCharArray()
        val rand = java.security.SecureRandom()
        val sb = StringBuilder()
        repeat(32) { sb.append(chars[rand.nextInt(chars.size)]) }
        _state.value = _state.value.copy(webhookSecret = sb.toString(), saved = false, testResult = null)
    }

    /**
     * Push secret yang ada di field ke Apps Script.
     * Pakai secret lama yang tersimpan di repo sebagai oldSecret (bootstrap kalau belum ada).
     */
    fun syncSecretToBackend() {
        viewModelScope.launch {
            val s = _state.value
            _state.value = s.copy(secretSyncing = true, secretSyncResult = null)
            val storedOld = repo.get().webhookSecret
            val r = webhook.setRemoteSecret(
                url = s.webhookUrl,
                oldSecret = storedOld,
                newSecret = s.webhookSecret
            )
            val (msg, isErr) = when (r) {
                is com.catalyst.ai.network.WebhookClient.SetSecretResult.Ok ->
                    r.message to false
                com.catalyst.ai.network.WebhookClient.SetSecretResult.UrlEmpty ->
                    "URL belum diisi" to true
                com.catalyst.ai.network.WebhookClient.SetSecretResult.NewSecretTooShort ->
                    "Secret minimal 8 karakter" to true
                com.catalyst.ai.network.WebhookClient.SetSecretResult.OldSecretMismatch ->
                    "Secret lama tidak cocok. Sudah pernah diset? Reset di Apps Script Script Properties." to true
                is com.catalyst.ai.network.WebhookClient.SetSecretResult.Network ->
                    "Gagal: ${r.message}" to true
            }
            // Kalau berhasil, langsung simpan secret baru sebagai aktif lokal
            if (!isErr) {
                repo.save(
                    repo.get().copy(webhookSecret = s.webhookSecret)
                )
            }
            _state.value = _state.value.copy(
                secretSyncing = false,
                secretSyncResult = msg,
                secretSyncError = isErr,
                saved = !isErr
            )
        }
    }

    fun buildShareIntent() = configShare.buildShareIntent()

    /** Aktifkan bot cek-saldo: simpan token+chatId ke Apps Script & daftarkan webhook bot. */
    fun setupTelegramBot() {
        viewModelScope.launch {
            _state.value = _state.value.copy(botSetupLoading = true, botSetupResult = null)
            // Pastikan token & chat id terbaru sudah tersimpan dulu
            repo.save(
                repo.get().copy(
                    telegramToken = _state.value.telegramToken,
                    telegramChatId = _state.value.telegramChatId
                )
            )
            val r = webhook.setupTelegramBot()
            val (msg, isErr) = when (r) {
                is com.catalyst.ai.network.WebhookClient.SetSecretResult.Ok ->
                    r.message to false
                com.catalyst.ai.network.WebhookClient.SetSecretResult.UrlEmpty ->
                    "URL Apps Script belum diisi" to true
                com.catalyst.ai.network.WebhookClient.SetSecretResult.OldSecretMismatch ->
                    "Webhook Secret tidak cocok dengan Apps Script" to true
                is com.catalyst.ai.network.WebhookClient.SetSecretResult.Network ->
                    "Gagal: ${r.message}" to true
                else -> "Gagal mengaktifkan bot" to true
            }
            _state.value = _state.value.copy(
                botSetupLoading = false,
                botSetupResult = msg,
                botSetupError = isErr
            )
        }
    }

    fun consumeImportResult() {
        if (!_state.value.importing) {
            _state.value = _state.value.copy(importResult = null, importError = false)
        }
    }

    fun importFromUri(uri: android.net.Uri) {
        if (_state.value.importing) return
        _state.value = _state.value.copy(
            importing = true,
            importResult = "Mengimpor konfigurasi...",
            importError = false
        )
        viewModelScope.launch {
            val configRes = withContext(Dispatchers.IO) { configShare.importFromUri(uri) }
            if (configRes.isSuccess) {
                refreshFromRepo()
                _state.value = _state.value.copy(
                    saved = true,
                    importing = true,
                    importResult = "Konfigurasi diimpor, memuat semua data dari cloud...",
                    importError = false
                )
                // Jalankan di appScope (AppContainer) agar tetap tuntas meski user pindah halaman / ganti mode.
                val sync = container.launchReloadAllFromCloud(
                    clearLocalFirst = true,
                    pushPendingFirst = false
                ).await()
                _state.value = _state.value.copy(
                    importing = false,
                    importResult = formatImportSummary(sync),
                    importError = sync.errors.isNotEmpty()
                )
                return@launch
            }

            // Jika file yang dipilih adalah full backup database (.json), pulihkan lewat BackupManager
            val backupRes = backupManager.restoreFrom(uri)
            if (backupRes.isSuccess) {
                refreshFromRepo()
                if (repo.get().isConfigured) {
                    container.launchReloadAllFromCloud(clearLocalFirst = false, pushPendingFirst = false)
                }
                _state.value = _state.value.copy(
                    importing = false,
                    importResult = "Backup database berhasil dipulihkan",
                    importError = false
                )
            } else {
                val msg = configRes.exceptionOrNull()?.message ?: "File config tidak valid"
                _state.value = _state.value.copy(
                    importing = false,
                    importResult = "Gagal impor: $msg",
                    importError = true
                )
            }
        }
    }

    private fun formatImportSummary(sync: com.catalyst.ai.data.CloudSyncResult): String {
        val parts = buildList {
            if (sync.transactions > 0) add("${sync.transactions} transaksi")
            if (sync.budgets > 0) add("${sync.budgets} budget")
            if (sync.goals > 0) add("${sync.goals} goal")
            if (sync.recurring > 0) add("${sync.recurring} rutin")
            if (sync.debts > 0) add("${sync.debts} hutang/piutang")
            if (sync.envelopes + sync.gifts > 0) add("${sync.envelopes + sync.gifts} resepsi")
            if (sync.crypto > 0) add("${sync.crypto} crypto")
        }
        val summary = if (parts.isEmpty()) "data cloud tersinkron" else parts.joinToString(", ")
        return if (sync.errors.isEmpty()) {
            "Konfigurasi diimpor • $summary"
        } else {
            val failed = sync.errors.keys.joinToString(", ")
            val firstErr = sync.errors.values.firstOrNull().orEmpty()
            "Konfigurasi diimpor, sebagian gagal dimuat ($failed): $firstErr"
        }
    }

    fun backupToUri(uri: android.net.Uri) {
        viewModelScope.launch {
            _state.value = _state.value.copy(backupWorking = true, backupResult = null)
            val result = backupManager.writeTo(uri)
            _state.value = _state.value.copy(
                backupWorking = false,
                backupResult = result.fold(
                    onSuccess = { "Backup berhasil disimpan" },
                    onFailure = { "Gagal membuat backup: ${it.message}" }
                ),
                backupError = result.isFailure
            )
        }
    }

    fun shareBackupToDrive(context: android.content.Context) {
        viewModelScope.launch {
            _state.value = _state.value.copy(backupWorking = true, backupResult = null)
            val result = backupManager.buildDriveShareIntent()
            _state.value = _state.value.copy(
                backupWorking = false,
                backupResult = result.fold(
                    onSuccess = { intent ->
                        runCatching { context.startActivity(intent) }
                        "Pilih Google Drive untuk mengunggah file backup"
                    },
                    onFailure = { "Gagal menyiapkan backup: ${it.message}" }
                ),
                backupError = result.isFailure
            )
        }
    }

    fun restoreBackupFromUri(context: android.content.Context, uri: android.net.Uri) {
        viewModelScope.launch {
            _state.value = _state.value.copy(backupWorking = true, backupResult = null)
            val result = backupManager.restoreFrom(uri)
            if (result.isSuccess) {
                val restored = repo.get()
                refreshFromRepo()
                if (restored.reminderEnabled) {
                    com.catalyst.ai.worker.Scheduler.scheduleDailyReminder(context, restored.reminderTime)
                } else {
                    com.catalyst.ai.worker.Scheduler.cancelDailyReminder(context)
                }
            }
            _state.value = _state.value.copy(
                backupWorking = false,
                backupResult = result.fold(
                    onSuccess = { "Backup berhasil dipulihkan" },
                    onFailure = { "Gagal memulihkan backup: ${it.message}" }
                ),
                backupError = result.isFailure
            )
        }
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SettingsViewModel(
                    container = container,
                    repo = container.settingsRepository,
                    webhook = container.webhookClient,
                    configShare = container.configShareManager,
                    backupManager = container.backupManager,
                    successNotifier = container.successNotifier
                ) as T
        }
    }
}
