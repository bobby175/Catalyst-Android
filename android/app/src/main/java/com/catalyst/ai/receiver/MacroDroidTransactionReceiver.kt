package com.catalyst.ai.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.catalyst.ai.CatalystApp
import com.catalyst.ai.service.MacroDroidNotificationPayload
import com.catalyst.ai.service.MacroDroidProcessResult
import com.catalyst.ai.service.MacroDroidProcessor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * BroadcastReceiver resmi untuk menerima notifikasi transaksi yang diteruskan oleh MacroDroid.
 *
 * Cara setting Action di MacroDroid ("Send Intent"):
 * - Target: Broadcast
 * - Action: com.catalyst.ai.ACTION_MACRODROID_NOTIFICATION
 * - Package: com.catalyst.allinone
 * - Extras:
 *   - token = <token dari layar Catat Otomatis & MacroDroid>
 *   - app = {not_app_name}
 *   - package = {not_app_package}
 *   - title = {not_title}
 *   - text = {notification}
 *   - big_text (opsional) = {not_text_big}
 */
class MacroDroidTransactionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_MACRODROID_NOTIFICATION) return
        val app = context.applicationContext as? CatalystApp ?: return
        val container = app.container
        val settings = container.settingsRepository.get()

        if (!settings.macroDroidEnabled) {
            Log.d(TAG, "MacroDroid receiver nonaktif, broadcast diabaikan.")
            return
        }

        val incomingToken = readExtra(intent, EXTRA_TOKEN).orEmpty()
        val expectedToken = settings.macroDroidToken.trim()
        if (expectedToken.isBlank() || incomingToken != expectedToken) {
            Log.w(TAG, "Token MacroDroid tidak cocok atau kosong.")
            return
        }

        val appName = firstExtra(intent, "app", "app_name").orEmpty()
        val appPackage = firstExtra(intent, "package", "app_package").orEmpty()
        val title = firstExtra(intent, "title").orEmpty()
        val primaryText = firstExtra(intent, "text", "body", "message").orEmpty()
        val bigText = firstExtra(intent, "big_text", "not_text_big").orEmpty()
        val text = chooseBestBodyText(primaryText, bigText)
        val channel = firstExtra(intent, "channel", "not_channel", "channel_id").orEmpty()
        val explicitAkun = firstExtra(intent, "akun", "account").orEmpty()
        val autoSaveRaw = firstExtra(intent, "auto_save")?.lowercase()
        val autoSaveOverride = when (autoSaveRaw) {
            "true", "1", "ya", "yes" -> true
            "false", "0", "no", "tidak" -> false
            else -> if (intent.hasExtra("auto_save")) {
                intent.getBooleanExtra("auto_save", settings.macroDroidAutoSave)
            } else {
                null
            }
        }

        if (title.isBlank() && text.isBlank()) return
        Log.i(TAG, "Broadcast diterima: app='$appName' pkg='$appPackage' ch='$channel' titleLen=${title.length} textLen=${text.length}")

        val pendingResult = goAsync()
        val workJob = receiverScope.launch {
            try {
                val res = MacroDroidProcessor.process(
                    container = container,
                    payload = MacroDroidNotificationPayload(
                        appName = appName,
                        appPackage = appPackage,
                        title = title,
                        text = text,
                        channel = channel,
                        explicitAccount = explicitAkun,
                        autoSaveOverride = autoSaveOverride
                    )
                )
                when (res) {
                    is MacroDroidProcessResult.Saved -> Log.i(
                        TAG,
                        "Tersimpan otomatis: ${res.tx.tipe} Rp${res.tx.jumlah} (${res.tx.akun})"
                    )
                    is MacroDroidProcessResult.PendingReview -> Log.i(
                        TAG,
                        "Masuk antrean konfirmasi: ${res.capture.parsedType} Rp${res.capture.parsedAmount} (${res.capture.appPackage})"
                    )
                    is MacroDroidProcessResult.Ignored -> Log.i(TAG, "Diabaikan: ${res.reason}")
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Gagal memproses broadcast MacroDroid: ${t.message}", t)
            }
        }
        receiverScope.launch {
            try {
                val completed = withTimeoutOrNull(RECEIVER_TIMEOUT_MS) {
                    workJob.join()
                    true
                }
                if (completed == null) {
                    Log.w(TAG, "goAsync finish dilepas di ${RECEIVER_TIMEOUT_MS}ms (proses simpan tetap berjalan)")
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun readExtra(intent: Intent, key: String): String? {
        intent.getStringExtra(key)?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
        @Suppress("DEPRECATION")
        return intent.extras?.get(key)?.toString()?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun firstExtra(intent: Intent, vararg keys: String): String? =
        keys.firstNotNullOfOrNull { k -> readExtra(intent, k) }

    private fun chooseBestBodyText(primary: String, bigText: String): String {
        val candidates = listOf(primary, bigText).filter { it.isNotBlank() && !isLiteralPlaceholder(it) }
        return candidates.maxByOrNull { it.length } ?: primary.ifBlank { bigText }
    }

    private fun isLiteralPlaceholder(value: String): Boolean =
        Regex("""^\s*[\{\[](?:not_text|not_title|notification|not_app_name|not_app_package|not_text_big)[\}\]]\s*$""", RegexOption.IGNORE_CASE)
            .matches(value)

    companion object {
        const val ACTION_MACRODROID_NOTIFICATION = "com.catalyst.ai.ACTION_MACRODROID_NOTIFICATION"
        const val EXTRA_TOKEN = "token"
        private const val RECEIVER_TIMEOUT_MS = 8_500L
        private const val TAG = "MacroDroidReceiver"
        private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
