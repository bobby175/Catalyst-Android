package com.catalyst.ai.network

import com.catalyst.ai.data.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/**
 * Klien Telegram langsung dari Android (tidak via Apps Script).
 * Memakai bot token & chat ID dari SettingsRepository.
 */
class TelegramClient(
    private val http: OkHttpClient,
    private val settings: SettingsRepository
) {

    /** Kirim teks (markdown) ke Telegram. Silent: return false kalau gagal/belum dikonfigurasi. */
    suspend fun sendText(message: String): Boolean = withContext(Dispatchers.IO) {
        val s = settings.get()
        if (!s.hasTelegram) return@withContext false
        val url = "https://api.telegram.org/bot${s.telegramToken}/sendMessage"
        val body = FormBody.Builder()
            .add("chat_id", s.telegramChatId)
            .add("text", message)
            .add("parse_mode", "Markdown")
            .build()
        val req = Request.Builder().url(url).post(body).build()
        runCatching {
            http.newCall(req).execute().use { resp -> resp.isSuccessful }
        }.getOrDefault(false)
    }

    /** Kirim foto + caption ke Telegram chat. */
    suspend fun sendPhoto(
        photoBytes: ByteArray,
        caption: String,
        filename: String = "struk.jpg"
    ): Boolean = withContext(Dispatchers.IO) {
        val s = settings.get()
        if (!s.hasTelegram) return@withContext false
        if (photoBytes.isEmpty()) return@withContext false

        val url = "https://api.telegram.org/bot${s.telegramToken}/sendPhoto"
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("chat_id", s.telegramChatId)
            .addFormDataPart("caption", caption.take(1024))
            .addFormDataPart("parse_mode", "Markdown")
            .addFormDataPart(
                "photo",
                filename,
                photoBytes.toRequestBody("image/jpeg".toMediaType())
            )
            .build()

        val req = Request.Builder().url(url).post(body).build()
        runCatching {
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("Telegram ${resp.code}")
                true
            }
        }.getOrDefault(false)
    }
}
