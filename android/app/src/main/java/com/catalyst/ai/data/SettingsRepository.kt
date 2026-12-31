package com.catalyst.ai.data

import android.content.Context
import android.content.SharedPreferences
import com.catalyst.ai.ui.AccountGroup
import com.catalyst.ai.ui.AccountList
import com.catalyst.ai.ui.canonicalAccountName
import com.catalyst.ai.ui.updateCustomAccountGroups
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

val DEFAULT_STATS_SECTIONS: List<String> = listOf(
    "ai",
    "heatmap",
    "cashflow",
    "category",
    "wallets",
    "merchants",
    "compare",
    "progress",
    "export"
)

val DEFAULT_MONEY_ORDER: List<String> = listOf(
    "debt",
    "credit",
    "vault",
    "crypto",
    "budget",
    "goal",
    "recurring",
    "envelope"
)

fun normalizeMoneyOrder(order: List<String>): List<String> {
    val valid = DEFAULT_MONEY_ORDER.toSet()
    val cleaned = order.map { it.trim().lowercase() }.filter { it in valid }
    return (cleaned + DEFAULT_MONEY_ORDER).distinct()
}

fun normalizeHiddenMoneySections(hidden: List<String>): List<String> {
    val valid = DEFAULT_MONEY_ORDER.toSet()
    val cleaned = hidden.map { it.trim().lowercase() }.filter { it in valid }.distinct()
    // Selalu sisakan minimal 1 kartu tampil agar halaman Money tidak kosong total
    return if (cleaned.size >= DEFAULT_MONEY_ORDER.size) cleaned.dropLast(1) else cleaned
}

@Serializable
data class StatsPreferences(
    val useTabs: Boolean = false,
    val useBarChart: Boolean = false,
    val showHeroSavingsRing: Boolean = true,
    val enabledSections: List<String> = DEFAULT_STATS_SECTIONS,
    val sectionOrder: List<String> = DEFAULT_STATS_SECTIONS
) {
    fun normalized(): StatsPreferences {
        val valid = DEFAULT_STATS_SECTIONS.toSet()
        val ordered = (sectionOrder.filter { it in valid } + DEFAULT_STATS_SECTIONS).distinct()
        val enabled = enabledSections.filter { it in valid }.distinct()
        return copy(enabledSections = enabled, sectionOrder = ordered)
    }

    fun isEnabled(id: String): Boolean = id in enabledSections
}

@Serializable
data class AppSettings(
    val geminiKey: String = "",
    val webhookUrl: String = "",
    val webhookSecret: String = "",
    val telegramToken: String = "",
    val telegramChatId: String = "",
    val pinHash: String = "",
    val pinEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val autoLockMinutes: Int = 5,
    val themeMode: String = "system",
    val themePalette: String = "berry",
    val reminderEnabled: Boolean = true,
    val reminderTime: String = "21:00",
    /** Notifikasi lokal "pencatatan berhasil" (pesan dari Gemini) tiap kali transaksi tercatat. */
    val successNotifEnabled: Boolean = true,
    val hideBalance: Boolean = false,
    val accountOrder: List<String> = AccountList,
    val addedAccounts: List<String> = emptyList(),
    val customAccountGroups: Map<String, String> = emptyMap(),
    val useLocalDatabase: Boolean = false,
    val showBackendInSettings: Boolean = false,
    val receptionModeEnabled: Boolean = false,
    val envelopeWebhookUrl: String = "",
    val envelopeWebhookSecret: String = "",
    val businessModeEnabled: Boolean = false,
    val businessWebhookUrl: String = "",
    val businessWebhookSecret: String = "",
    val macroDroidEnabled: Boolean = false,
    val macroDroidAutoSave: Boolean = false,
    val macroDroidToken: String = "",
    val noSpendCheckIns: List<String> = emptyList(),
    val statsPreferences: StatsPreferences = StatsPreferences(),
    val moneyOrder: List<String> = DEFAULT_MONEY_ORDER,
    val hiddenMoneySections: List<String> = emptyList(),
    val customCategories: List<CustomCategoryDto> = emptyList(),
    val customBlockRules: List<CustomBlockRuleDto> = emptyList(),
    /** Pilihan ticker pasar berjalan di Beranda: "crypto" atau "non_crypto". */
    val homeTickerMode: String = "crypto"
) {
    val isConfigured: Boolean get() = webhookUrl.isNotBlank() && webhookSecret.isNotBlank()
    val hasCustomEnvelopeBackend: Boolean
        get() = envelopeWebhookUrl.isNotBlank() &&
            envelopeWebhookSecret.isNotBlank() &&
            !envelopeWebhookUrl.equals(webhookUrl, ignoreCase = true)
    fun effectiveEnvelopeUrl(): String = if (hasCustomEnvelopeBackend) envelopeWebhookUrl else webhookUrl
    fun effectiveEnvelopeSecret(): String = if (hasCustomEnvelopeBackend) envelopeWebhookSecret else webhookSecret
    val isEnvelopeCloudConfigured: Boolean get() = effectiveEnvelopeUrl().isNotBlank() && effectiveEnvelopeSecret().isNotBlank()
    val hasCustomBusinessBackend: Boolean
        get() = businessWebhookUrl.isNotBlank() &&
            businessWebhookSecret.isNotBlank() &&
            !businessWebhookUrl.equals(webhookUrl, ignoreCase = true)
    fun effectiveBusinessUrl(): String = if (hasCustomBusinessBackend) businessWebhookUrl else webhookUrl
    fun effectiveBusinessSecret(): String = if (hasCustomBusinessBackend) businessWebhookSecret else webhookSecret
    val isBusinessCloudConfigured: Boolean get() = effectiveBusinessUrl().isNotBlank() && effectiveBusinessSecret().isNotBlank()
    val isReadyToUse: Boolean get() = isConfigured || useLocalDatabase
    val shouldShowBackendInSettings: Boolean get() = isConfigured || showBackendInSettings
    val canScan: Boolean get() = geminiKey.isNotBlank()
    val hasPin: Boolean get() = pinEnabled && pinHash.isNotBlank()
    val hasTelegram: Boolean get() = telegramToken.isNotBlank() && telegramChatId.isNotBlank()
}

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences("catat_keuangan_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings

    fun get(): AppSettings = _settings.value

    private fun normalizeWebhookUrl(url: String): String =
        url.trim()
            .replace(Regex("\\s"), "")
            .replace(Regex("/macros/u/\\d+/s/"), "/macros/s/")

    fun save(new: AppSettings) {
        val previousUrl = _settings.value.webhookUrl
        val previousEnvUrl = _settings.value.effectiveEnvelopeUrl()
        val cleanUrl = normalizeWebhookUrl(new.webhookUrl)
        val cleanSecret = new.webhookSecret.trim()
        val cleanEnvUrl = normalizeWebhookUrl(new.envelopeWebhookUrl)
        val cleanEnvSecret = new.envelopeWebhookSecret.trim()
        val hasBackend = cleanUrl.isNotBlank() && cleanSecret.isNotBlank()
        val useLocal = if (hasBackend) false else _settings.value.useLocalDatabase
        val showBackend = if (hasBackend) true else _settings.value.showBackendInSettings
        prefs.edit()
            .putString(KEY_GEMINI, new.geminiKey.trim())
            .putString(KEY_URL, cleanUrl)
            .putString(KEY_SECRET, cleanSecret)
            .putString(KEY_TG_TOKEN, new.telegramToken.trim())
            .putString(KEY_TG_CHAT, new.telegramChatId.trim())
            .putBoolean(KEY_USE_LOCAL_DB, useLocal)
            .putBoolean(KEY_SHOW_BACKEND, showBackend)
            .putString(KEY_ENVELOPE_URL, cleanEnvUrl)
            .putString(KEY_ENVELOPE_SECRET, cleanEnvSecret)
            .apply()
        val next = _settings.value.copy(
            geminiKey = new.geminiKey.trim(),
            webhookUrl = cleanUrl,
            webhookSecret = cleanSecret,
            telegramToken = new.telegramToken.trim(),
            telegramChatId = new.telegramChatId.trim(),
            useLocalDatabase = useLocal,
            showBackendInSettings = showBackend,
            envelopeWebhookUrl = cleanEnvUrl,
            envelopeWebhookSecret = cleanEnvSecret
        )
        _settings.value = next
        // Tandai jika URL berubah, agar caller bisa clear data lokal
        backendChanged = previousUrl.isNotBlank() && previousUrl != cleanUrl
        val nextEnvUrl = next.effectiveEnvelopeUrl()
        envelopeBackendChanged = previousEnvUrl.isNotBlank() && previousEnvUrl != nextEnvUrl
    }

    fun setReceptionModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_RECEPTION_MODE, enabled).apply()
        _settings.value = _settings.value.copy(receptionModeEnabled = enabled)
    }

    fun setBusinessModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BUSINESS_MODE, enabled).apply()
        _settings.value = _settings.value.copy(businessModeEnabled = enabled)
    }

    fun saveBusinessBackend(url: String, secret: String) {
        val cleanUrl = normalizeWebhookUrl(url)
        val cleanSecret = secret.trim()
        prefs.edit()
            .putString(KEY_BUSINESS_URL, cleanUrl)
            .putString(KEY_BUSINESS_SECRET, cleanSecret)
            .apply()
        _settings.value = _settings.value.copy(
            businessWebhookUrl = cleanUrl,
            businessWebhookSecret = cleanSecret
        )
    }

    fun clearBusinessBackend() {
        saveBusinessBackend("", "")
    }

    fun saveEnvelopeBackend(url: String, secret: String) {
        val prevEffective = _settings.value.effectiveEnvelopeUrl()
        val cleanUrl = normalizeWebhookUrl(url)
        val cleanSecret = secret.trim()
        prefs.edit()
            .putString(KEY_ENVELOPE_URL, cleanUrl)
            .putString(KEY_ENVELOPE_SECRET, cleanSecret)
            .apply()
        val next = _settings.value.copy(
            envelopeWebhookUrl = cleanUrl,
            envelopeWebhookSecret = cleanSecret
        )
        _settings.value = next
        val nextEffective = next.effectiveEnvelopeUrl()
        envelopeBackendChanged = prevEffective.isNotBlank() && prevEffective != nextEffective
    }

    fun clearEnvelopeBackend() {
        saveEnvelopeBackend("", "")
    }

    /** Aktifkan mode database lokal (tanpa backend) dan sembunyikan bagian backend di Pengaturan utama. */
    fun enableLocalMode() {
        prefs.edit()
            .putBoolean(KEY_USE_LOCAL_DB, true)
            .putBoolean(KEY_SHOW_BACKEND, false)
            .apply()
        _settings.value = _settings.value.copy(
            useLocalDatabase = true,
            showBackendInSettings = false
        )
    }

    /** Pilih setup backend manual dari awal (tampilkan bagian backend di Pengaturan). */
    fun startManualBackendSetup() {
        prefs.edit()
            .putBoolean(KEY_USE_LOCAL_DB, true)
            .putBoolean(KEY_SHOW_BACKEND, true)
            .apply()
        _settings.value = _settings.value.copy(
            useLocalDatabase = true,
            showBackendInSettings = true
        )
    }

    /** Putuskan koneksi backend dan beralih ke mode database lokal sepenuhnya. */
    fun disconnectBackendToLocal() {
        prefs.edit()
            .putString(KEY_URL, "")
            .putString(KEY_SECRET, "")
            .putString(KEY_TG_TOKEN, "")
            .putString(KEY_TG_CHAT, "")
            .putBoolean(KEY_USE_LOCAL_DB, true)
            .putBoolean(KEY_SHOW_BACKEND, false)
            .apply()
        _settings.value = _settings.value.copy(
            webhookUrl = "",
            webhookSecret = "",
            telegramToken = "",
            telegramChatId = "",
            useLocalDatabase = true,
            showBackendInSettings = false
        )
        backendChanged = false
    }

    fun setShowBackendInSettings(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_BACKEND, show).apply()
        _settings.value = _settings.value.copy(showBackendInSettings = show)
    }

    /** Diset true sesaat setelah save() jika URL backend berganti. Caller boleh consume + clear local DB. */
    @Volatile var backendChanged: Boolean = false

    /** Diset true sesaat setelah URL efektif resepsi berganti (mis. pindah ke sheet ke-2 / balik ke sheet utama). */
    @Volatile var envelopeBackendChanged: Boolean = false

    fun setPin(pin: String) {
        val hash = hashPin(pin)
        prefs.edit()
            .putString(KEY_PIN, hash)
            .putBoolean(KEY_PIN_ENABLED, true)
            .apply()
        _settings.value = _settings.value.copy(pinHash = hash, pinEnabled = true)
    }

    fun disablePin() {
        prefs.edit()
            .remove(KEY_PIN)
            .putBoolean(KEY_PIN_ENABLED, false)
            .apply()
        _settings.value = _settings.value.copy(pinHash = "", pinEnabled = false)
    }

    fun verifyPin(pin: String): Boolean {
        val current = _settings.value.pinHash
        if (current.isBlank()) return true
        return hashPin(pin) == current
    }

    fun reset() {
        prefs.edit().clear().apply()
        updateCustomAccountGroups(emptyMap())
        _settings.value = AppSettings()
    }

    private fun load(): AppSettings {
        val customGroups = loadCustomAccountGroups()
        updateCustomAccountGroups(customGroups)
        val customCats = loadCustomCategories()
        com.catalyst.ai.ui.CustomCategoryRegistry.update(customCats)
        return AppSettings(
            geminiKey = prefs.getString(KEY_GEMINI, "").orEmpty(),
            webhookUrl = prefs.getString(KEY_URL, "").orEmpty(),
            webhookSecret = prefs.getString(KEY_SECRET, "").orEmpty(),
            telegramToken = prefs.getString(KEY_TG_TOKEN, "").orEmpty(),
            telegramChatId = prefs.getString(KEY_TG_CHAT, "").orEmpty(),
            pinHash = prefs.getString(KEY_PIN, "").orEmpty(),
            pinEnabled = prefs.getBoolean(KEY_PIN_ENABLED, false),
            biometricEnabled = prefs.getBoolean(KEY_BIOMETRIC, false),
            autoLockMinutes = prefs.getInt(KEY_AUTO_LOCK, 5),
            themeMode = prefs.getString(KEY_THEME, "system").orEmpty().ifBlank { "system" },
            themePalette = prefs.getString(KEY_THEME_PALETTE, "berry").orEmpty().ifBlank { "berry" },
            reminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, true),
            reminderTime = prefs.getString(KEY_REMINDER_TIME, "21:00").orEmpty().ifBlank { "21:00" },
            successNotifEnabled = prefs.getBoolean(KEY_SUCCESS_NOTIF, true),
            hideBalance = prefs.getBoolean(KEY_HIDE_BALANCE, false),
            accountOrder = loadAccountOrder(),
            addedAccounts = loadAddedAccounts(),
            customAccountGroups = customGroups,
            useLocalDatabase = prefs.getBoolean(KEY_USE_LOCAL_DB, false),
            showBackendInSettings = prefs.getBoolean(KEY_SHOW_BACKEND, false),
            receptionModeEnabled = false,
            envelopeWebhookUrl = prefs.getString(KEY_ENVELOPE_URL, "").orEmpty(),
            envelopeWebhookSecret = prefs.getString(KEY_ENVELOPE_SECRET, "").orEmpty(),
            businessModeEnabled = prefs.getBoolean(KEY_BUSINESS_MODE, false),
            businessWebhookUrl = prefs.getString(KEY_BUSINESS_URL, "").orEmpty(),
            businessWebhookSecret = prefs.getString(KEY_BUSINESS_SECRET, "").orEmpty(),
            macroDroidEnabled = prefs.getBoolean(KEY_MACRODROID_ENABLED, false),
            macroDroidAutoSave = prefs.getBoolean(KEY_MACRODROID_AUTO_SAVE, false),
            macroDroidToken = prefs.getString(KEY_MACRODROID_TOKEN, "").orEmpty(),
            noSpendCheckIns = loadNoSpendCheckIns(),
            statsPreferences = loadStatsPreferences(),
            moneyOrder = loadMoneyOrder(),
            hiddenMoneySections = loadHiddenMoneySections(),
            customCategories = customCats,
            customBlockRules = loadCustomBlockRules(),
            homeTickerMode = prefs.getString(KEY_HOME_TICKER_MODE, "crypto").orEmpty().ifBlank { "crypto" }
        )
    }

    /** Callback opsional untuk menyegarkan widget saat preferensi tampilan berubah. */
    @Volatile var onDisplayPrefChanged: (() -> Unit)? = null

    /** Callback opsional untuk mendorong tata letak dompet ke cloud saat urutan/daftar akun berubah. */
    @Volatile var onAccountPrefsChanged: (() -> Unit)? = null

    fun setHideBalance(hide: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_BALANCE, hide).apply()
        _settings.value = _settings.value.copy(hideBalance = hide)
        onDisplayPrefChanged?.invoke()
    }

    fun setHomeTickerMode(mode: String) {
        val clean = if (mode.trim().lowercase() == "non_crypto") "non_crypto" else "crypto"
        prefs.edit().putString(KEY_HOME_TICKER_MODE, clean).apply()
        _settings.value = _settings.value.copy(homeTickerMode = clean)
        onDisplayPrefChanged?.invoke()
    }

    fun restore(restored: AppSettings) {
        val cleanUrl = restored.webhookUrl.trim().replace(Regex("\\s"), "")
        val cleanSecret = restored.webhookSecret.trim()
        val cleanEnvUrl = restored.envelopeWebhookUrl.trim().replace(Regex("\\s"), "")
        val cleanEnvSecret = restored.envelopeWebhookSecret.trim()
        val hasBackend = cleanUrl.isNotBlank() && cleanSecret.isNotBlank()
        // Saat restore backup lokal (tanpa backend), aktifkan useLocalDatabase agar tidak kembali ke onboarding
        val useLocal = restored.useLocalDatabase || !hasBackend
        val showBackend = if (hasBackend) true else restored.showBackendInSettings
        val normalizedStats = restored.statsPreferences.normalized()
        val normalizedMoneyOrder = normalizeMoneyOrder(restored.moneyOrder)
        val normalizedHiddenMoney = normalizeHiddenMoneySections(restored.hiddenMoneySections)
        val normalizedCustomCats = com.catalyst.ai.ui.normalizeCustomCategories(restored.customCategories)
        com.catalyst.ai.ui.CustomCategoryRegistry.update(normalizedCustomCats)
        val normalizedCustomBlocks = normalizeCustomBlockRules(restored.customBlockRules)
        val cleanBizUrl = restored.businessWebhookUrl.trim().replace(Regex("\\s"), "")
        val cleanBizSecret = restored.businessWebhookSecret.trim()
        val normalizedAdded = dedupAccountNames(restored.addedAccounts)
        val normalizedOrder = dedupAccountNames(restored.accountOrder + normalizedAdded + AccountList)
        updateCustomAccountGroups(restored.customAccountGroups)
        val current = _settings.value
        val restoredToken = restored.macroDroidToken.trim()
        val effectiveMacroToken = restoredToken.ifBlank { current.macroDroidToken.trim() }
        val effectiveMacroEnabled = if (restoredToken.isNotBlank() || restored.macroDroidEnabled) {
            restored.macroDroidEnabled
        } else {
            current.macroDroidEnabled
        }
        val effectiveMacroAutoSave = if (restoredToken.isNotBlank() || restored.macroDroidEnabled) {
            restored.macroDroidAutoSave
        } else {
            current.macroDroidAutoSave
        }
        prefs.edit()
            .putString(KEY_GEMINI, restored.geminiKey.trim())
            .putString(KEY_URL, cleanUrl)
            .putString(KEY_SECRET, cleanSecret)
            .putString(KEY_TG_TOKEN, restored.telegramToken.trim())
            .putString(KEY_TG_CHAT, restored.telegramChatId.trim())
            .putString(KEY_PIN, restored.pinHash)
            .putBoolean(KEY_PIN_ENABLED, restored.pinEnabled)
            .putBoolean(KEY_BIOMETRIC, restored.biometricEnabled)
            .putInt(KEY_AUTO_LOCK, restored.autoLockMinutes)
            .putString(KEY_THEME, restored.themeMode)
            .putString(KEY_THEME_PALETTE, restored.themePalette)
            .putBoolean(KEY_REMINDER_ENABLED, restored.reminderEnabled)
            .putString(KEY_REMINDER_TIME, restored.reminderTime)
            .putBoolean(KEY_SUCCESS_NOTIF, restored.successNotifEnabled)
            .putBoolean(KEY_HIDE_BALANCE, restored.hideBalance)
            .putString(KEY_ACCOUNT_ORDER, normalizedOrder.joinToString("|"))
            .putString(KEY_ADDED_ACCOUNTS, normalizedAdded.joinToString("|"))
            .putString(KEY_CUSTOM_ACCOUNT_GROUPS, statsJson.encodeToString(restored.customAccountGroups))
            .putBoolean(KEY_USE_LOCAL_DB, useLocal)
            .putBoolean(KEY_SHOW_BACKEND, showBackend)
            .putBoolean(KEY_RECEPTION_MODE, false)
            .putString(KEY_ENVELOPE_URL, cleanEnvUrl)
            .putString(KEY_ENVELOPE_SECRET, cleanEnvSecret)
            .putBoolean(KEY_BUSINESS_MODE, restored.businessModeEnabled)
            .putString(KEY_BUSINESS_URL, cleanBizUrl)
            .putString(KEY_BUSINESS_SECRET, cleanBizSecret)
            .putBoolean(KEY_MACRODROID_ENABLED, effectiveMacroEnabled)
            .putBoolean(KEY_MACRODROID_AUTO_SAVE, effectiveMacroAutoSave)
            .putString(KEY_MACRODROID_TOKEN, effectiveMacroToken)
            .putString(KEY_NO_SPEND_CHECKINS, restored.noSpendCheckIns.distinct().sorted().joinToString("|"))
            .putString(KEY_STATS_PREFS, statsJson.encodeToString(normalizedStats))
            .putString(KEY_MONEY_ORDER, normalizedMoneyOrder.joinToString("|"))
            .putString(KEY_MONEY_HIDDEN, normalizedHiddenMoney.joinToString("|"))
            .putString(KEY_CUSTOM_CATEGORIES, statsJson.encodeToString(normalizedCustomCats))
            .putString(KEY_CUSTOM_BLOCK_RULES, statsJson.encodeToString(normalizedCustomBlocks))
            .putString(KEY_HOME_TICKER_MODE, if (restored.homeTickerMode == "non_crypto") "non_crypto" else "crypto")
            .apply()
        _settings.value = load()
        backendChanged = false
        envelopeBackendChanged = false
        onDisplayPrefChanged?.invoke()
    }

    fun setStatsPreferences(statsPrefs: StatsPreferences) {
        val normalized = statsPrefs.normalized()
        prefs.edit().putString(KEY_STATS_PREFS, statsJson.encodeToString(normalized)).apply()
        _settings.value = _settings.value.copy(statsPreferences = normalized)
    }

    private fun loadStatsPreferences(): StatsPreferences {
        val raw = prefs.getString(KEY_STATS_PREFS, null).orEmpty()
        if (raw.isBlank()) return StatsPreferences()
        return runCatching { statsJson.decodeFromString<StatsPreferences>(raw).normalized() }
            .getOrDefault(StatsPreferences())
    }

    fun setAccountOrder(order: List<String>) {
        val normalized = dedupAccountNames(order + _settings.value.addedAccounts + AccountList)
        val now = System.currentTimeMillis()
        prefs.edit()
            .putString(KEY_ACCOUNT_ORDER, normalized.joinToString("|"))
            .putLong(KEY_ACCOUNT_PREFS_AT, now)
            .putBoolean(KEY_ACCOUNT_PREFS_DIRTY, true)
            .apply()
        _settings.value = _settings.value.copy(accountOrder = normalized)
        onDisplayPrefChanged?.invoke()
        onAccountPrefsChanged?.invoke()
    }

    /** Tambahkan dompet / rekening baru dari katalog atau kustom agar muncul di Dompet & Akun. */
    fun addAccount(rawName: String, group: AccountGroup? = null): String? {
        val canon = canonicalAccountName(rawName)
        if (canon.isBlank()) return null

        val current = _settings.value
        val nextAdded = dedupAccountNames(current.addedAccounts + canon)
        val nextOrder = dedupAccountNames(current.accountOrder + canon)
        val nextCustomGroups = if (group != null &&
            com.catalyst.ai.ui.AccountCatalog.none { it.name.equals(canon, ignoreCase = true) }) {
            current.customAccountGroups + (canon to group.name)
        } else {
            current.customAccountGroups
        }
        updateCustomAccountGroups(nextCustomGroups)

        val changed = nextAdded != current.addedAccounts ||
            nextOrder != current.accountOrder ||
            nextCustomGroups != current.customAccountGroups

        val ed = prefs.edit()
            .putString(KEY_ADDED_ACCOUNTS, nextAdded.joinToString("|"))
            .putString(KEY_ACCOUNT_ORDER, nextOrder.joinToString("|"))
            .putString(KEY_CUSTOM_ACCOUNT_GROUPS, statsJson.encodeToString(nextCustomGroups))
        if (changed) {
            ed.putLong(KEY_ACCOUNT_PREFS_AT, System.currentTimeMillis())
                .putBoolean(KEY_ACCOUNT_PREFS_DIRTY, true)
        }
        ed.apply()

        _settings.value = current.copy(
            addedAccounts = nextAdded,
            accountOrder = nextOrder,
            customAccountGroups = nextCustomGroups
        )
        onDisplayPrefChanged?.invoke()
        if (changed) onAccountPrefsChanged?.invoke()
        return canon
    }

    /** Hapus akun dari daftar dompet pilihan (akun yang masih punya transaksi tetap tampil jika masih bertransaksi). */
    fun removeAccount(name: String) {
        val clean = canonicalAccountName(name)
        if (clean.isBlank()) return
        val current = _settings.value
        val nextAdded = current.addedAccounts.filterNot { it.equals(clean, ignoreCase = true) }
        prefs.edit()
            .putString(KEY_ADDED_ACCOUNTS, nextAdded.joinToString("|"))
            .putLong(KEY_ACCOUNT_PREFS_AT, System.currentTimeMillis())
            .putBoolean(KEY_ACCOUNT_PREFS_DIRTY, true)
            .apply()
        _settings.value = current.copy(addedAccounts = nextAdded)
        onDisplayPrefChanged?.invoke()
        onAccountPrefsChanged?.invoke()
    }

    fun setMoneyOrder(order: List<String>) {
        setMoneyLayout(order = order, hiddenSections = _settings.value.hiddenMoneySections)
    }

    fun setMoneyLayout(order: List<String>, hiddenSections: List<String>) {
        val normalizedOrder = normalizeMoneyOrder(order)
        val normalizedHidden = normalizeHiddenMoneySections(hiddenSections)
        val now = System.currentTimeMillis()
        prefs.edit()
            .putString(KEY_MONEY_ORDER, normalizedOrder.joinToString("|"))
            .putString(KEY_MONEY_HIDDEN, normalizedHidden.joinToString("|"))
            .putLong(KEY_ACCOUNT_PREFS_AT, now)
            .putBoolean(KEY_ACCOUNT_PREFS_DIRTY, true)
            .apply()
        _settings.value = _settings.value.copy(
            moneyOrder = normalizedOrder,
            hiddenMoneySections = normalizedHidden
        )
        onAccountPrefsChanged?.invoke()
    }

    fun upsertCustomCategory(category: CustomCategoryDto): CustomCategoryDto? {
        val clean = com.catalyst.ai.ui.sanitizeCustomCategory(category) ?: return null
        val cur = _settings.value.customCategories.toMutableList()
        val existingIdx = cur.indexOfFirst { it.name.equals(clean.name, ignoreCase = true) }
        val finalCat = if (existingIdx >= 0) {
            clean.copy(createdAt = cur[existingIdx].createdAt.takeIf { it > 0L } ?: clean.createdAt)
        } else {
            clean.copy(createdAt = clean.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis())
        }
        if (existingIdx >= 0) cur[existingIdx] = finalCat else cur.add(finalCat)
        val normalized = com.catalyst.ai.ui.normalizeCustomCategories(cur)
        val now = System.currentTimeMillis()
        com.catalyst.ai.ui.CustomCategoryRegistry.update(normalized)
        prefs.edit()
            .putString(KEY_CUSTOM_CATEGORIES, statsJson.encodeToString(normalized))
            .putLong(KEY_ACCOUNT_PREFS_AT, now)
            .putBoolean(KEY_ACCOUNT_PREFS_DIRTY, true)
            .apply()
        _settings.value = _settings.value.copy(customCategories = normalized)
        onAccountPrefsChanged?.invoke()
        onDisplayPrefChanged?.invoke()
        return finalCat
    }

    fun removeCustomCategory(name: String) {
        val target = name.trim()
        if (target.isBlank()) return
        val normalized = com.catalyst.ai.ui.normalizeCustomCategories(
            _settings.value.customCategories.filterNot { it.name.equals(target, ignoreCase = true) }
        )
        val now = System.currentTimeMillis()
        com.catalyst.ai.ui.CustomCategoryRegistry.update(normalized)
        prefs.edit()
            .putString(KEY_CUSTOM_CATEGORIES, statsJson.encodeToString(normalized))
            .putLong(KEY_ACCOUNT_PREFS_AT, now)
            .putBoolean(KEY_ACCOUNT_PREFS_DIRTY, true)
            .apply()
        _settings.value = _settings.value.copy(customCategories = normalized)
        onAccountPrefsChanged?.invoke()
        onDisplayPrefChanged?.invoke()
    }

    fun addCustomBlockRule(pattern: String, appFilter: String = ""): CustomBlockRuleDto? {
        val cleanPat = pattern.trim().replace(Regex("""\s+"""), " ").take(120)
        if (cleanPat.length < 2) return null
        val cleanApp = appFilter.trim().take(60)
        val candidate = CustomBlockRuleDto(
            id = java.util.UUID.randomUUID().toString(),
            pattern = cleanPat,
            appFilter = cleanApp,
            createdAt = System.currentTimeMillis()
        )
        val cur = _settings.value.customBlockRules
        val normalized = normalizeCustomBlockRules(listOf(candidate) + cur)
        val now = System.currentTimeMillis()
        prefs.edit()
            .putString(KEY_CUSTOM_BLOCK_RULES, statsJson.encodeToString(normalized))
            .putLong(KEY_ACCOUNT_PREFS_AT, now)
            .putBoolean(KEY_ACCOUNT_PREFS_DIRTY, true)
            .apply()
        _settings.value = _settings.value.copy(customBlockRules = normalized)
        onAccountPrefsChanged?.invoke()
        return normalized.firstOrNull {
            it.pattern.equals(cleanPat, ignoreCase = true) && it.appFilter.equals(cleanApp, ignoreCase = true)
        } ?: candidate
    }

    fun removeCustomBlockRule(id: String) {
        val target = id.trim()
        if (target.isBlank()) return
        val normalized = normalizeCustomBlockRules(
            _settings.value.customBlockRules.filterNot { it.id == target }
        )
        val now = System.currentTimeMillis()
        prefs.edit()
            .putString(KEY_CUSTOM_BLOCK_RULES, statsJson.encodeToString(normalized))
            .putLong(KEY_ACCOUNT_PREFS_AT, now)
            .putBoolean(KEY_ACCOUNT_PREFS_DIRTY, true)
            .apply()
        _settings.value = _settings.value.copy(customBlockRules = normalized)
        onAccountPrefsChanged?.invoke()
    }

    fun currentAccountPrefsDto(): AccountPrefsDto {
        val cur = _settings.value
        val at = prefs.getLong(KEY_ACCOUNT_PREFS_AT, 0L).takeIf { it > 0L } ?: System.currentTimeMillis()
        return AccountPrefsDto(
            accountOrder = cur.accountOrder,
            addedAccounts = cur.addedAccounts,
            customAccountGroups = cur.customAccountGroups,
            moneyOrder = normalizeMoneyOrder(cur.moneyOrder),
            hiddenMoneySections = normalizeHiddenMoneySections(cur.hiddenMoneySections),
            customCategories = com.catalyst.ai.ui.normalizeCustomCategories(cur.customCategories),
            customBlockRules = normalizeCustomBlockRules(cur.customBlockRules),
            updatedAt = at
        )
    }

    fun isAccountPrefsDirty(): Boolean = prefs.getBoolean(KEY_ACCOUNT_PREFS_DIRTY, false)
    fun accountPrefsUpdatedAt(): Long = prefs.getLong(KEY_ACCOUNT_PREFS_AT, 0L)
    fun isAccountPrefsSyncedForUrl(url: String): Boolean =
        url.isNotBlank() && prefs.getString(KEY_ACCOUNT_PREFS_SYNCED_URL, "").orEmpty().trim() == url.trim()

    fun markAccountPrefsSynced(updatedAt: Long, syncedUrl: String) {
        prefs.edit()
            .putBoolean(KEY_ACCOUNT_PREFS_DIRTY, false)
            .putLong(KEY_ACCOUNT_PREFS_AT, updatedAt)
            .putString(KEY_ACCOUNT_PREFS_SYNCED_URL, syncedUrl.trim())
            .apply()
    }

    fun applyRemoteAccountPrefs(remote: AccountPrefsDto, syncedUrl: String? = null, apiVersion: Int = 14) {
        val cur = _settings.value
        val nextAdded = if (remote.addedAccounts.isNotEmpty() || remote.accountOrder.isNotEmpty()) {
            dedupAccountNames(remote.addedAccounts)
        } else {
            cur.addedAccounts
        }
        val baseOrder = if (remote.accountOrder.isNotEmpty()) remote.accountOrder else cur.accountOrder
        val nextOrder = dedupAccountNames(baseOrder + nextAdded + AccountList)
        val nextGroups = if (remote.customAccountGroups.isNotEmpty()) remote.customAccountGroups else cur.customAccountGroups
        val nextMoneyOrder = if (remote.moneyOrder.isNotEmpty()) {
            normalizeMoneyOrder(remote.moneyOrder)
        } else {
            cur.moneyOrder
        }
        val nextHiddenMoney = if (apiVersion >= 11 || remote.hiddenMoneySections.isNotEmpty()) {
            normalizeHiddenMoneySections(remote.hiddenMoneySections)
        } else {
            cur.hiddenMoneySections
        }
        val nextCustomCats = if (apiVersion >= 13 || remote.customCategories.isNotEmpty()) {
            com.catalyst.ai.ui.normalizeCustomCategories(remote.customCategories)
        } else {
            cur.customCategories
        }
        val nextCustomBlocks = if (apiVersion >= 14 || remote.customBlockRules.isNotEmpty()) {
            normalizeCustomBlockRules(remote.customBlockRules)
        } else {
            cur.customBlockRules
        }
        updateCustomAccountGroups(nextGroups)
        com.catalyst.ai.ui.CustomCategoryRegistry.update(nextCustomCats)
        val ed = prefs.edit()
            .putString(KEY_ADDED_ACCOUNTS, nextAdded.joinToString("|"))
            .putString(KEY_ACCOUNT_ORDER, nextOrder.joinToString("|"))
            .putString(KEY_CUSTOM_ACCOUNT_GROUPS, statsJson.encodeToString(nextGroups))
            .putString(KEY_MONEY_ORDER, nextMoneyOrder.joinToString("|"))
            .putString(KEY_MONEY_HIDDEN, nextHiddenMoney.joinToString("|"))
            .putString(KEY_CUSTOM_CATEGORIES, statsJson.encodeToString(nextCustomCats))
            .putString(KEY_CUSTOM_BLOCK_RULES, statsJson.encodeToString(nextCustomBlocks))
            .putBoolean(KEY_ACCOUNT_PREFS_DIRTY, false)
        if (remote.updatedAt > 0L) ed.putLong(KEY_ACCOUNT_PREFS_AT, remote.updatedAt)
        if (!syncedUrl.isNullOrBlank()) ed.putString(KEY_ACCOUNT_PREFS_SYNCED_URL, syncedUrl.trim())
        ed.apply()
        _settings.value = cur.copy(
            addedAccounts = nextAdded,
            accountOrder = nextOrder,
            customAccountGroups = nextGroups,
            moneyOrder = nextMoneyOrder,
            hiddenMoneySections = nextHiddenMoney,
            customCategories = nextCustomCats,
            customBlockRules = nextCustomBlocks
        )
        onDisplayPrefChanged?.invoke()
    }

    fun lastUpdateCheckAt(): Long = prefs.getLong(KEY_LAST_UPDATE_CHECK_AT, 0L)
    fun setLastUpdateCheckAt(ts: Long) { prefs.edit().putLong(KEY_LAST_UPDATE_CHECK_AT, ts).apply() }
    fun notifiedUpdateCode(): Int = prefs.getInt(KEY_NOTIFIED_UPDATE_CODE, 0)
    fun setNotifiedUpdateCode(code: Int) { prefs.edit().putInt(KEY_NOTIFIED_UPDATE_CODE, code).apply() }
    fun dismissedUpdateCode(): Int = prefs.getInt(KEY_DISMISSED_UPDATE_CODE, 0)
    fun setDismissedUpdateCode(code: Int) { prefs.edit().putInt(KEY_DISMISSED_UPDATE_CODE, code).apply() }

    private fun dedupAccountNames(names: List<String>): List<String> {
        val map = LinkedHashMap<String, String>()
        names.forEach { raw ->
            val canon = canonicalAccountName(raw)
            if (canon.isNotBlank()) map.putIfAbsent(canon.lowercase(), canon)
        }
        return map.values.toList()
    }

    fun setReminder(enabled: Boolean, time: String) {
        prefs.edit()
            .putBoolean(KEY_REMINDER_ENABLED, enabled)
            .putString(KEY_REMINDER_TIME, time)
            .apply()
        _settings.value = _settings.value.copy(
            reminderEnabled = enabled,
            reminderTime = time
        )
    }

    fun setSuccessNotifEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SUCCESS_NOTIF, enabled).apply()
        _settings.value = _settings.value.copy(successNotifEnabled = enabled)
    }

    fun setMacroDroidEnabled(enabled: Boolean) {
        val current = _settings.value
        val token = if (enabled && current.macroDroidToken.isBlank()) {
            generateMacroDroidToken()
        } else {
            current.macroDroidToken
        }
        prefs.edit()
            .putBoolean(KEY_MACRODROID_ENABLED, enabled)
            .putString(KEY_MACRODROID_TOKEN, token)
            .apply()
        _settings.value = current.copy(
            macroDroidEnabled = enabled,
            macroDroidToken = token
        )
    }

    fun setMacroDroidAutoSave(autoSave: Boolean) {
        prefs.edit().putBoolean(KEY_MACRODROID_AUTO_SAVE, autoSave).apply()
        _settings.value = _settings.value.copy(macroDroidAutoSave = autoSave)
    }

    fun getOrCreateMacroDroidToken(): String {
        val existing = _settings.value.macroDroidToken.trim()
        if (existing.isNotBlank()) return existing
        val created = generateMacroDroidToken()
        prefs.edit().putString(KEY_MACRODROID_TOKEN, created).apply()
        _settings.value = _settings.value.copy(macroDroidToken = created)
        return created
    }

    fun regenerateMacroDroidToken(): String {
        val created = generateMacroDroidToken()
        prefs.edit().putString(KEY_MACRODROID_TOKEN, created).apply()
        _settings.value = _settings.value.copy(macroDroidToken = created)
        return created
    }

    fun setMacroDroidToken(rawToken: String): Boolean {
        val clean = rawToken.trim().replace(Regex("\\s"), "")
        if (clean.length < 6) return false
        prefs.edit().putString(KEY_MACRODROID_TOKEN, clean).apply()
        _settings.value = _settings.value.copy(macroDroidToken = clean)
        return true
    }

    fun applyMacroDroidConfig(enabled: Boolean, autoSave: Boolean, token: String) {
        val cleanToken = token.trim().replace(Regex("\\s"), "")
        val finalToken = cleanToken.ifBlank {
            _settings.value.macroDroidToken.trim().ifBlank {
                if (enabled) generateMacroDroidToken() else ""
            }
        }
        prefs.edit()
            .putBoolean(KEY_MACRODROID_ENABLED, enabled)
            .putBoolean(KEY_MACRODROID_AUTO_SAVE, autoSave)
            .putString(KEY_MACRODROID_TOKEN, finalToken)
            .apply()
        _settings.value = _settings.value.copy(
            macroDroidEnabled = enabled,
            macroDroidAutoSave = autoSave,
            macroDroidToken = finalToken
        )
    }

    private fun generateMacroDroidToken(): String {
        val bytes = ByteArray(8)
        java.security.SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    /** Izin notifikasi (Android 13+) cukup diminta otomatis sekali; berikutnya lewat toggle Pengaturan. */
    fun wasNotifPermissionAsked(): Boolean = prefs.getBoolean(KEY_NOTIF_PERMISSION_ASKED, false)

    fun markNotifPermissionAsked() {
        prefs.edit().putBoolean(KEY_NOTIF_PERMISSION_ASKED, true).apply()
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC, enabled).apply()
        _settings.value = _settings.value.copy(biometricEnabled = enabled)
    }

    fun setThemeMode(mode: String) {
        prefs.edit().putString(KEY_THEME, mode).apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setThemePalette(palette: String) {
        val clean = com.catalyst.ai.ui.theme.AppColorTheme.fromId(palette).id
        prefs.edit().putString(KEY_THEME_PALETTE, clean).apply()
        _settings.value = _settings.value.copy(themePalette = clean)
    }

    fun setAutoLockMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_AUTO_LOCK, minutes).apply()
        _settings.value = _settings.value.copy(autoLockMinutes = minutes)
    }

    private fun hashPin(pin: String): String {
        val salt = "catalyst-v1"
        val data = (salt + pin).toByteArray(Charsets.UTF_8)
        val md = java.security.MessageDigest.getInstance("SHA-256")
        return md.digest(data).joinToString("") { "%02x".format(it) }
    }

    private fun loadAccountOrder(): List<String> {
        val saved = prefs.getString(KEY_ACCOUNT_ORDER, "").orEmpty()
            .split("|")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        return dedupAccountNames(saved + loadAddedAccounts() + AccountList)
    }

    private fun loadMoneyOrder(): List<String> {
        val saved = prefs.getString(KEY_MONEY_ORDER, "").orEmpty()
            .split("|")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        return normalizeMoneyOrder(saved)
    }

    private fun loadAddedAccounts(): List<String> =
        dedupAccountNames(
            prefs.getString(KEY_ADDED_ACCOUNTS, "").orEmpty()
                .split("|")
                .map { it.trim() }
                .filter { it.isNotBlank() }
        )

    fun toggleNoSpendCheckIn(isoDate: String): Boolean {
        val clean = com.catalyst.ai.util.normalizeIsoDate(isoDate)
        if (clean.isBlank()) return false
        val current = _settings.value.noSpendCheckIns.toMutableList()
        val added = if (clean in current) {
            current.removeAll { it == clean }
            false
        } else {
            current.add(clean)
            true
        }
        val normalized = current.distinct().sorted().takeLast(400)
        val pending = getPendingNoSpendToggles().toMutableMap()
        pending[clean] = added
        prefs.edit()
            .putString(KEY_NO_SPEND_CHECKINS, normalized.joinToString("|"))
            .putString(KEY_NO_SPEND_PENDING, statsJson.encodeToString(pending))
            .apply()
        _settings.value = _settings.value.copy(noSpendCheckIns = normalized)
        return added
    }

    fun replaceNoSpendCheckIns(dates: List<String>, syncedUrl: String? = null) {
        val normalized = dates.map { com.catalyst.ai.util.normalizeIsoDate(it) }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
            .takeLast(400)
        val ed = prefs.edit().putString(KEY_NO_SPEND_CHECKINS, normalized.joinToString("|"))
        if (!syncedUrl.isNullOrBlank()) {
            ed.putString(KEY_NO_SPEND_SYNCED_URL, syncedUrl.trim())
        }
        ed.apply()
        _settings.value = _settings.value.copy(noSpendCheckIns = normalized)
    }

    fun getPendingNoSpendToggles(): Map<String, Boolean> {
        val raw = prefs.getString(KEY_NO_SPEND_PENDING, null).orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching { statsJson.decodeFromString<Map<String, Boolean>>(raw) }
            .getOrDefault(emptyMap())
    }

    fun clearPendingNoSpendToggle(isoDate: String) {
        val clean = com.catalyst.ai.util.normalizeIsoDate(isoDate)
        val pending = getPendingNoSpendToggles().toMutableMap()
        if (pending.remove(clean) != null) {
            val ed = prefs.edit()
            if (pending.isEmpty()) ed.remove(KEY_NO_SPEND_PENDING)
            else ed.putString(KEY_NO_SPEND_PENDING, statsJson.encodeToString(pending))
            ed.apply()
        }
    }

    fun clearAllPendingNoSpendToggles(syncedUrl: String? = null) {
        val ed = prefs.edit().remove(KEY_NO_SPEND_PENDING)
        if (!syncedUrl.isNullOrBlank()) ed.putString(KEY_NO_SPEND_SYNCED_URL, syncedUrl.trim())
        ed.apply()
    }

    fun isNoSpendSyncedForUrl(url: String): Boolean =
        url.isNotBlank() && prefs.getString(KEY_NO_SPEND_SYNCED_URL, "").orEmpty().trim() == url.trim()

    private fun loadHiddenMoneySections(): List<String> {
        val raw = prefs.getString(KEY_MONEY_HIDDEN, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return normalizeHiddenMoneySections(raw.split("|").filter { it.isNotBlank() })
    }

    private fun loadNoSpendCheckIns(): List<String> =
        prefs.getString(KEY_NO_SPEND_CHECKINS, "").orEmpty()
            .split("|")
            .map { com.catalyst.ai.util.normalizeIsoDate(it) }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()

    private fun loadCustomAccountGroups(): Map<String, String> {
        val raw = prefs.getString(KEY_CUSTOM_ACCOUNT_GROUPS, null).orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching { statsJson.decodeFromString<Map<String, String>>(raw) }
            .getOrDefault(emptyMap())
    }

    private fun loadCustomCategories(): List<CustomCategoryDto> {
        val raw = prefs.getString(KEY_CUSTOM_CATEGORIES, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            com.catalyst.ai.ui.normalizeCustomCategories(
                statsJson.decodeFromString<List<CustomCategoryDto>>(raw)
            )
        }.getOrDefault(emptyList())
    }

    private fun loadCustomBlockRules(): List<CustomBlockRuleDto> {
        val raw = prefs.getString(KEY_CUSTOM_BLOCK_RULES, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            normalizeCustomBlockRules(statsJson.decodeFromString<List<CustomBlockRuleDto>>(raw))
        }.getOrDefault(emptyList())
    }

    companion object {
        private val statsJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        private const val KEY_STATS_PREFS = "stats_preferences"
        private const val KEY_GEMINI = "gemini_key"
        private const val KEY_URL = "webhook_url"
        private const val KEY_SECRET = "webhook_secret"
        private const val KEY_TG_TOKEN = "telegram_token"
        private const val KEY_TG_CHAT = "telegram_chat_id"
        private const val KEY_PIN = "pin_hash"
        private const val KEY_PIN_ENABLED = "pin_enabled"
        private const val KEY_BIOMETRIC = "biometric_enabled"
        private const val KEY_AUTO_LOCK = "auto_lock_minutes"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_THEME_PALETTE = "theme_palette"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_TIME = "reminder_time"
        private const val KEY_SUCCESS_NOTIF = "success_notif_enabled"
        private const val KEY_NOTIF_PERMISSION_ASKED = "notif_permission_asked"
        private const val KEY_HIDE_BALANCE = "hide_balance"
        private const val KEY_ACCOUNT_ORDER = "account_order"
        private const val KEY_MONEY_ORDER = "money_order"
        private const val KEY_MONEY_HIDDEN = "money_hidden_sections"
        private const val KEY_ADDED_ACCOUNTS = "added_accounts"
        private const val KEY_CUSTOM_ACCOUNT_GROUPS = "custom_account_groups"
        private const val KEY_CUSTOM_CATEGORIES = "custom_categories_v1"
        private const val KEY_CUSTOM_BLOCK_RULES = "custom_block_rules_v1"
        private const val KEY_USE_LOCAL_DB = "use_local_database"
        private const val KEY_SHOW_BACKEND = "show_backend_in_settings"
        private const val KEY_RECEPTION_MODE = "reception_mode_enabled"
        private const val KEY_ENVELOPE_URL = "envelope_webhook_url"
        private const val KEY_ENVELOPE_SECRET = "envelope_webhook_secret"
        private const val KEY_BUSINESS_MODE = "business_mode_enabled"
        private const val KEY_BUSINESS_URL = "business_webhook_url"
        private const val KEY_BUSINESS_SECRET = "business_webhook_secret"
        private const val KEY_MACRODROID_ENABLED = "macrodroid_enabled"
        private const val KEY_MACRODROID_AUTO_SAVE = "macrodroid_auto_save"
        private const val KEY_MACRODROID_TOKEN = "macrodroid_token"
        private const val KEY_NO_SPEND_CHECKINS = "no_spend_checkins"
        private const val KEY_NO_SPEND_PENDING = "no_spend_pending_toggles"
        private const val KEY_NO_SPEND_SYNCED_URL = "no_spend_synced_url"
        private const val KEY_ACCOUNT_PREFS_AT = "account_prefs_updated_at"
        private const val KEY_ACCOUNT_PREFS_DIRTY = "account_prefs_dirty"
        private const val KEY_ACCOUNT_PREFS_SYNCED_URL = "account_prefs_synced_url"
        private const val KEY_LAST_UPDATE_CHECK_AT = "last_update_check_at"
        private const val KEY_NOTIFIED_UPDATE_CODE = "notified_update_code"
        private const val KEY_DISMISSED_UPDATE_CODE = "dismissed_update_code"
        private const val KEY_HOME_TICKER_MODE = "home_ticker_mode"
    }
}
