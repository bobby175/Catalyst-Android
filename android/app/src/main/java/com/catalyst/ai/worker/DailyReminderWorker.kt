package com.catalyst.ai.worker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.catalyst.ai.CatalystApp
import com.catalyst.ai.MainActivity
import com.catalyst.ai.R
import com.catalyst.ai.notification.SuccessNotifier
import com.catalyst.ai.util.currentMonthYM
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as CatalystApp).container
        val settings = container.settingsRepository.get()
        if (!settings.reminderEnabled) return Result.success()

        // Skip kalau hari ini sudah ada transaksi
        val count = container.transactionDao().countByDate(todayIso())
        if (count > 0) return Result.success()

        showReminder(applicationContext)
        return Result.success()
    }

    companion object {
        private const val TAG = "DailyReminderWorker"
        private const val CHANNEL_ID = "daily_reminder"
        private const val NOTIF_ID = 101
        private const val BRAND_COLOR = 0xFFC9367A.toInt()
        private val sampleScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /** Tombol "Coba" di Pengaturan untuk menguji notifikasi reminder AI. */
        fun sendSampleAsync(ctx: Context) {
            val appCtx = ctx.applicationContext
            if (!SuccessNotifier.hasNotificationPermission(appCtx)) return
            sampleScope.launch {
                runCatching { showReminder(appCtx) }
                    .onFailure { Log.w(TAG, "Gagal mengirim contoh reminder: ${it.javaClass.simpleName}") }
            }
        }

        suspend fun showReminder(ctx: Context) {
            val app = ctx.applicationContext as CatalystApp
            val container = app.container
            val settings = container.settingsRepository.get()
            val part = partOfDay()
            val dayName = SimpleDateFormat("EEEE", Locale("in", "ID")).format(Date())
                .replaceFirstChar { it.uppercase() }
            val monthCount = runCatching {
                val monthStart = "${currentMonthYM()}-01"
                container.transactionDao().getInRange(monthStart, todayIso()).size
            }.getOrDefault(0)

            val aiMessage = if (settings.geminiKey.isNotBlank()) {
                runCatching {
                    val prompt = buildReminderPrompt(part, dayName, monthCount)
                    container.geminiClient.generateShortText(prompt)
                }.onFailure {
                    Log.d(TAG, "Gemini reminder fallback (${it.javaClass.simpleName})")
                }.getOrNull()?.let { SuccessNotifier.cleanAiLine(it) }
            } else {
                null
            }

            val message = aiMessage ?: pickFallback(part, dayName)
            val title = REMINDER_TITLES.random()

            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "Pengingat Harian",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Pengingat catat transaksi harian dengan pesan AI"
                }
                nm.createNotificationChannel(ch)
            }
            val intent = Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                ctx, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif: Notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_jar)
                .setColor(BRAND_COLOR)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            nm.notify(NOTIF_ID, notif)
        }

        private fun buildReminderPrompt(part: String, dayName: String, monthCount: Int): String {
            val dayOfMonth = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
            return """
                Kamu asisten pencatat keuangan pribadi Catalyst yang ramah, suportif, dan ekspresif.
                Sekarang hari $dayName ($part hari, tanggal $dayOfMonth) dan pengguna belum mencatat transaksi apa pun hari ini (total catatan bulan ini: $monthCount).
                Tulis SATU kalimat pengingat berbahasa Indonesia santai, hidup, dan bikin semangat untuk meluangkan beberapa detik mencatat jajan atau pemasukan hari ini.
                Aturan: maksimal 18 kata, pakai 1–2 emoji yang pas, jangan pakai kalimat kaku seperti "Sudah catat transaksi hari ini?", tanpa tanda kutip, tanpa tagar, tanpa markdown.
                Balas hanya dengan kalimat itu.
            """.trimIndent()
        }

        private fun partOfDay(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 4..10 -> "pagi"
            in 11..14 -> "siang"
            in 15..17 -> "sore"
            else -> "malam"
        }

        private fun pickFallback(part: String, dayName: String): String = listOf(
            "Selamat $part! Ada kopi, makan, atau belanja hari $dayName ini? Yuk catat biar saldo tetap jelas ✨",
            "Biar nggak lupa ke mana uang mengalir, sisihkan 10 detik untuk catat transaksi hari ini ya 📝",
            "$dayName hampir selesai nih, yuk kunci catatan keuanganmu sebelum istirahat 🌙",
            "Langkah kecil konsisten: catat pengeluaran atau pemasukan sekecil apa pun hari ini 💪",
            "Jajan apa saja hari $dayName ini? Tulis singkat di Catalyst biar budget tetap aman 🎯",
            "Dompet rapi bikin hati tenang — yuk update catatan harianmu sekarang ✨"
        ).random()

        private val REMINDER_TITLES = listOf(
            "Yuk catat transaksi hari ini ✨",
            "Jangan sampai ada yang terlewat 📝",
            "Saatnya update catatan dompetmu 👛",
            "Waktunya 10 detik catat keuangan 💡"
        )
    }
}
