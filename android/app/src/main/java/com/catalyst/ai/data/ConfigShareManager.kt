package com.catalyst.ai.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
data class ConfigBundle(
    val app: String = "Catalyst",
    val version: Int = 4,
    val webhookUrl: String = "",
    val webhookSecret: String = "",
    val geminiKey: String = "",
    val telegramToken: String = "",
    val telegramChatId: String = "",
    val receptionModeEnabled: Boolean = false,
    val envelopeWebhookUrl: String = "",
    val envelopeWebhookSecret: String = "",
    val businessModeEnabled: Boolean = false,
    val businessWebhookUrl: String = "",
    val businessWebhookSecret: String = "",
    val macroDroidEnabled: Boolean = false,
    val macroDroidAutoSave: Boolean = false,
    val macroDroidToken: String = "",
    val moneyOrder: List<String> = emptyList(),
    val hiddenMoneySections: List<String> = emptyList()
)

class ConfigShareManager(
    private val context: Context,
    private val settings: SettingsRepository
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /** JSON config untuk QR (sama isinya dengan file share). */
    fun buildConfigJson(): String {
        val current = settings.get()
        val bundle = ConfigBundle(
            webhookUrl = current.webhookUrl,
            webhookSecret = current.webhookSecret,
            geminiKey = current.geminiKey,
            telegramToken = current.telegramToken,
            telegramChatId = current.telegramChatId,
            receptionModeEnabled = current.receptionModeEnabled,
            envelopeWebhookUrl = current.envelopeWebhookUrl,
            envelopeWebhookSecret = current.envelopeWebhookSecret,
            businessModeEnabled = current.businessModeEnabled,
            businessWebhookUrl = current.businessWebhookUrl,
            businessWebhookSecret = current.businessWebhookSecret,
            macroDroidEnabled = current.macroDroidEnabled,
            macroDroidAutoSave = current.macroDroidAutoSave,
            macroDroidToken = current.macroDroidToken,
            moneyOrder = current.moneyOrder,
            hiddenMoneySections = current.hiddenMoneySections
        )
        return json.encodeToString(bundle)
    }

    /** Parse JSON string (ConfigBundle Android atau format web) menjadi ConfigBundle. */
    private fun parseBundle(text: String): ConfigBundle {
        val raw = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonObject
        val decoded = json.decodeFromString<ConfigBundle>(text)
        if (raw == null) return decoded
        fun str(vararg keys: String): String =
            keys.firstNotNullOfOrNull { k -> raw[k]?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotBlank() } }
                .orEmpty()
        val recFlag = raw["receptionModeEnabled"]?.jsonPrimitive?.booleanOrNull
            ?: raw["receptionMode"]?.jsonPrimitive?.booleanOrNull
            ?: decoded.receptionModeEnabled
        val bizFlag = raw["businessModeEnabled"]?.jsonPrimitive?.booleanOrNull
            ?: raw["businessMode"]?.jsonPrimitive?.booleanOrNull
            ?: decoded.businessModeEnabled
        val macroEnabled = raw["macroDroidEnabled"]?.jsonPrimitive?.booleanOrNull
            ?: decoded.macroDroidEnabled
        val macroAutoSave = raw["macroDroidAutoSave"]?.jsonPrimitive?.booleanOrNull
            ?: decoded.macroDroidAutoSave
        return decoded.copy(
            webhookUrl = decoded.webhookUrl.ifBlank { str("webhookUrl", "url") },
            webhookSecret = decoded.webhookSecret.ifBlank { str("webhookSecret", "secret") },
            envelopeWebhookUrl = decoded.envelopeWebhookUrl.ifBlank { str("envelopeWebhookUrl", "envelopeUrl") },
            envelopeWebhookSecret = decoded.envelopeWebhookSecret.ifBlank { str("envelopeWebhookSecret", "envelopeSecret") },
            businessWebhookUrl = decoded.businessWebhookUrl.ifBlank { str("businessWebhookUrl", "businessUrl") },
            businessWebhookSecret = decoded.businessWebhookSecret.ifBlank { str("businessWebhookSecret", "businessSecret") },
            receptionModeEnabled = recFlag,
            businessModeEnabled = bizFlag,
            macroDroidEnabled = macroEnabled,
            macroDroidAutoSave = macroAutoSave,
            macroDroidToken = decoded.macroDroidToken.ifBlank { str("macroDroidToken") }
        )
    }

    /** Terapkan ConfigBundle ke AppSettings secara konsisten untuk impor file maupun scan QR. */
    private fun applyBundle(bundle: ConfigBundle, invalidMsg: String): ConfigBundle {
        val cleanUrl = bundle.webhookUrl.trim()
        val cleanEnvUrl = bundle.envelopeWebhookUrl.trim()
        require(cleanUrl.isNotBlank() || cleanEnvUrl.isNotBlank()) { invalidMsg }

        val current = settings.get()
        val hasMain = cleanUrl.isNotBlank()
        settings.save(
            AppSettings(
                webhookUrl = if (hasMain) cleanUrl else current.webhookUrl,
                webhookSecret = if (hasMain) bundle.webhookSecret.trim() else current.webhookSecret,
                geminiKey = bundle.geminiKey.trim().ifBlank { current.geminiKey },
                telegramToken = if (hasMain) bundle.telegramToken.trim() else current.telegramToken,
                telegramChatId = if (hasMain) bundle.telegramChatId.trim() else current.telegramChatId,
                envelopeWebhookUrl = cleanEnvUrl,
                envelopeWebhookSecret = bundle.envelopeWebhookSecret.trim()
            )
        )
        if (bundle.businessModeEnabled) settings.setBusinessModeEnabled(true)
        if (bundle.businessWebhookUrl.isNotBlank() && bundle.businessWebhookSecret.isNotBlank()) {
            settings.saveBusinessBackend(bundle.businessWebhookUrl, bundle.businessWebhookSecret)
        }
        if (bundle.macroDroidToken.isNotBlank() || bundle.macroDroidEnabled) {
            settings.applyMacroDroidConfig(
                enabled = bundle.macroDroidEnabled,
                autoSave = bundle.macroDroidAutoSave,
                token = bundle.macroDroidToken
            )
        }
        if (bundle.moneyOrder.isNotEmpty() || bundle.hiddenMoneySections.isNotEmpty()) {
            settings.setMoneyLayout(
                order = bundle.moneyOrder.ifEmpty { current.moneyOrder },
                hiddenSections = bundle.hiddenMoneySections
            )
        }
        return bundle
    }

    /** Terapkan config dari string JSON (mis. hasil scan QR). */
    fun importFromJson(text: String): Result<ConfigBundle> = runCatching {
        applyBundle(parseBundle(text), "QR tidak valid: URL backend kosong")
    }

    /** Tulis config lengkap (semua field) ke cache + buat intent share. */
    fun buildShareIntent(): Intent {
        val current = settings.get()
        val bundle = ConfigBundle(
            webhookUrl = current.webhookUrl,
            webhookSecret = current.webhookSecret,
            geminiKey = current.geminiKey,
            telegramToken = current.telegramToken,
            telegramChatId = current.telegramChatId,
            receptionModeEnabled = current.receptionModeEnabled,
            envelopeWebhookUrl = current.envelopeWebhookUrl,
            envelopeWebhookSecret = current.envelopeWebhookSecret,
            businessModeEnabled = current.businessModeEnabled,
            businessWebhookUrl = current.businessWebhookUrl,
            businessWebhookSecret = current.businessWebhookSecret,
            macroDroidEnabled = current.macroDroidEnabled,
            macroDroidAutoSave = current.macroDroidAutoSave,
            macroDroidToken = current.macroDroidToken,
            moneyOrder = current.moneyOrder,
            hiddenMoneySections = current.hiddenMoneySections
        )
        val payload = json.encodeToString(bundle)

        val cacheDir = File(context.cacheDir, "config").apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val file = File(cacheDir, "catalyst-config-$timestamp.json")
        file.writeText(payload)

        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Catalyst - Config")
            putExtra(
                Intent.EXTRA_TEXT,
                "Konfigurasi Catalyst. Buka file ini dengan app Catalyst untuk import otomatis."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(intent, "Bagikan Konfigurasi")
    }

    /** Parse JSON dari URI dan terapkan ke settings. */
    fun importFromUri(uri: Uri): Result<ConfigBundle> = runCatching {
        val text = context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Tidak bisa membuka file" }
            input.bufferedReader().readText()
        }
        applyBundle(parseBundle(text), "File config tidak valid: URL backend kosong")
    }
}
