package com.catalyst.ai.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.catalyst.ai.MainActivity
import com.catalyst.ai.R
import com.catalyst.ai.data.AutoRecordSummary
import com.catalyst.ai.data.RecordedEvent
import com.catalyst.ai.data.SettingsRepository
import com.catalyst.ai.data.TransactionEntity
import com.catalyst.ai.network.GeminiClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar
import java.util.Locale

/**
 * Notifikasi lokal "pencatatan berhasil" setiap kali transaksi baru tercatat.
 * Kalimatnya ditulis Gemini (kalau API key ada dan HP online); kalau tidak, dipakai
 * kalimat cadangan lokal. Ke Gemini hanya dikirim jenis, kategori, dan nominal —
 * nama merchant/catatan tidak ikut dikirim.
 */
class SuccessNotifier(
    context: Context,
    private val settings: SettingsRepository,
    private val gemini: GeminiClient
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Antre satu per satu agar notifikasi terakhir yang tampil = transaksi terakhir. */
    private val postLock = Mutex()

    /** Untuk hook repository: langsung kembali, pesan Gemini disiapkan di background. */
    fun announceAsync(event: RecordedEvent) {
        if (!canNotify()) return
        scope.launch {
            runCatching { announce(event) }
                .onFailure { Log.w(TAG, "Gagal menampilkan notifikasi: ${it.javaClass.simpleName}") }
        }
    }

    suspend fun announce(event: RecordedEvent): Unit = postLock.withLock {
        if (!canNotify()) return@withLock
        val c = describe(event)
        val message = writeMessage(c.facts, c.fallbacks)
        post(ID_SINGLE, c.title, message)
    }

    /** Versi non-blocking [announceAuto] untuk dipanggil dari layar (tetap jalan walau layar ditutup). */
    fun announceAutoAsync(summary: AutoRecordSummary) {
        if (summary.isEmpty || !canNotify()) return
        scope.launch {
            runCatching { announceAuto(summary) }
                .onFailure { Log.w(TAG, "Gagal menampilkan ringkasan: ${it.javaClass.simpleName}") }
        }
    }

    /** Satu notifikasi ringkasan untuk transaksi yang dibuat otomatis (berulang & auto-tabung). */
    suspend fun announceAuto(summary: AutoRecordSummary): Unit = postLock.withLock {
        if (summary.isEmpty || !canNotify()) return@withLock
        val parts = buildList {
            if (summary.expense > 0) add("Pengeluaran rutin ${rupiah(summary.expense)}")
            if (summary.income > 0) add("Pemasukan rutin ${rupiah(summary.income)}")
            if (summary.saved > 0) add("Auto-tabung ${rupiah(summary.saved)}")
        }
        val facts = """
            Jenis: ${summary.count} transaksi rutin (transaksi berulang / auto-tabung) dicatat otomatis oleh aplikasi
            Rincian: ${parts.joinToString(", ").ifBlank { "-" }}
        """.trimIndent()
        val message = writeMessage(facts, AUTO_LINES)
        val total = summary.expense + summary.income + summary.saved
        val title = if (total > 0) "${summary.count} transaksi otomatis · ${rupiah(total)}" else "${summary.count} transaksi otomatis"
        post(ID_AUTO, title, message)
    }

    /** Tombol "Coba" di Pengaturan: contoh notifikasi, tidak mencatat transaksi apa pun. */
    fun sendSampleAsync() {
        if (!hasNotificationPermission(appContext)) return
        scope.launch {
            runCatching {
                postLock.withLock {
                    val facts = "Jenis: pengeluaran\nKategori: Makanan\nNominal: ${rupiah(25_000.0)}"
                    val message = writeMessage(facts, EXPENSE_LINES)
                    post(ID_SINGLE, "Pengeluaran ${rupiah(25_000.0)}", message)
                }
            }.onFailure { Log.w(TAG, "Gagal mengirim contoh: ${it.javaClass.simpleName}") }
        }
    }

    /** Notifikasi konfirmasi transaksi dari MacroDroid (menunggu konfirmasi user sebelum masuk saldo). */
    fun announcePendingMacroDroid(
        merchant: String,
        amount: Double,
        wallet: String,
        isIncome: Boolean
    ) {
        if (!hasNotificationPermission(appContext)) return
        val sign = if (isIncome) "+" else "-"
        val title = "Konfirmasi Transaksi · $sign ${rupiah(amount)}"
        val label = merchant.ifBlank { "Transaksi Baru" }
        val message = "$label ($wallet) · Ketuk untuk simpan atau abaikan"
        val notifId = ID_MACRODROID_PENDING + ((("${wallet}|${merchant}|${amount}|${isIncome}").hashCode() and 0x7FFFFFFF) % 400)
        post(
            id = notifId,
            title = title,
            message = message,
            widgetTarget = "auto-capture",
            channelId = CHANNEL_MACRODROID,
            highPriority = true
        )
    }

    /** Notifikasi banner langsung saat MacroDroid berhasil mencatat transaksi otomatis ke saldo. */
    fun announceSavedMacroDroid(tx: TransactionEntity) {
        if (!hasNotificationPermission(appContext)) return
        val isTransfer = tx.sumber.equals("transfer", ignoreCase = true) ||
            (tx.kategori.equals("Transfer", ignoreCase = true) && tx.merchant.startsWith("Transfer ke ", ignoreCase = true))
        val isIncome = tx.tipe.equals("Pemasukan", ignoreCase = true)
        val title = if (isTransfer) {
            "Tercatat Otomatis · 🔁 ${rupiah(tx.jumlah)}"
        } else {
            val sign = if (isIncome) "+" else "-"
            "Tercatat Otomatis · $sign${rupiah(tx.jumlah)}"
        }
        val message = if (isTransfer) {
            val target = tx.merchant.removePrefix("Transfer ke ").ifBlank { "Tunai" }
            "${tx.akun} → $target · Tarik Tunai"
        } else {
            val detail = tx.merchant.ifBlank { tx.kategori }
            "${tx.akun} · $detail"
        }
        val notifId = ID_MACRODROID_SAVED + ((tx.id.hashCode() and 0x7FFFFFFF) % 500)
        post(
            id = notifId,
            title = title,
            message = message,
            widgetTarget = "auto-capture",
            channelId = CHANNEL_MACRODROID,
            highPriority = true
        )
    }

    /** Notifikasi "Update Tersedia" sekali per versionCode baru agar user tahu ada versi terbaru Catalyst. */
    fun announceAppUpdate(info: com.catalyst.ai.network.AppUpdateInfo) {
        if (info.versionCode <= 0 || info.apkUrl.isBlank()) return
        if (!hasNotificationPermission(appContext)) return
        if (settings.notifiedUpdateCode() >= info.versionCode) return

        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_APP_UPDATE,
                    "Pembaruan Aplikasi",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Pemberitahuan saat versi baru Catalyst tersedia untuk diunduh"
                }
            )
        }
        val openAppIntent = Intent(appContext, com.catalyst.ai.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            appContext,
            ID_APP_UPDATE,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = "✨ Update Catalyst v${info.versionName} Tersedia!"
        val message = info.releaseNotes.ifBlank { "Ketuk untuk mengunduh pembaruan terbaru aplikasi Catalyst." }
        val notif = NotificationCompat.Builder(appContext, CHANNEL_APP_UPDATE)
            .setSmallIcon(R.drawable.ic_stat_jar)
            .setColor(BRAND_COLOR)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        nm.notify(ID_APP_UPDATE, notif)
        settings.setNotifiedUpdateCode(info.versionCode)
    }

    fun canNotify(): Boolean =
        settings.get().successNotifEnabled && hasNotificationPermission(appContext)

    // ------------------------------------------------------------------ isi notifikasi

    private class Content(
        val title: String,
        /** Fakta ringkas untuk prompt Gemini (tanpa merchant/catatan). */
        val facts: String,
        val fallbacks: List<String>
    )

    private fun describe(event: RecordedEvent): Content = when (event) {
        is RecordedEvent.Single -> {
            val tx = event.tx
            val income = tx.tipe.equals("Pemasukan", ignoreCase = true)
            val jenis = if (income) "Pemasukan" else "Pengeluaran"
            val kategori = tx.kategori.ifBlank { "Lainnya" }
            Content(
                title = "$jenis ${rupiah(tx.jumlah)}",
                facts = """
                    Jenis: ${jenis.lowercase(Locale.ROOT)}
                    Kategori: $kategori
                    Nominal: ${rupiah(tx.jumlah)}
                """.trimIndent(),
                fallbacks = if (income) INCOME_LINES else EXPENSE_LINES
            )
        }
        is RecordedEvent.Transfer -> {
            val forGoal = event.deskripsi.contains("#goal", ignoreCase = true)
            Content(
                title = "${if (forGoal) "Tabungan" else "Transfer"} ${rupiah(event.jumlah)}",
                facts = if (forGoal) {
                    "Jenis: menabung untuk target tabungan (goal)\nNominal: ${rupiah(event.jumlah)}"
                } else {
                    "Jenis: pindah saldo antar akun milik sendiri (bukan pengeluaran)\nNominal: ${rupiah(event.jumlah)}"
                },
                fallbacks = if (forGoal) SAVING_LINES else TRANSFER_LINES
            )
        }
    }

    private suspend fun writeMessage(facts: String, fallbacks: List<String>): String {
        if (settings.get().geminiKey.isNotBlank()) {
            val fromAi = runCatching { gemini.generateShortText(buildPrompt(facts)) }
                .onFailure { Log.d(TAG, "Gemini tidak tersedia (${it.javaClass.simpleName}), pakai pesan cadangan") }
                .getOrNull()
                ?.let(::cleanAiLine)
            if (fromAi != null) return fromAi
        }
        return fallbacks.random()
    }

    private fun buildPrompt(facts: String): String = """
        Kamu teman yang hangat di aplikasi pencatat keuangan Catalyst.
        Pengguna baru saja berhasil mencatat transaksi berikut:
        $facts
        Waktu sekarang: ${partOfDay()}
        Tulis SATU kalimat bahasa Indonesia santai, maksimal 18 kata, untuk notifikasi "pencatatan berhasil".
        Isinya apresiasi karena rajin mencatat, boleh ditambah semangat atau tips hemat ringan yang nyambung dengan kategorinya.
        Aturan: tepat 1 emoji, jangan sebut nominal, jangan sebut tempat/merchant/akun/cloud, jangan menghakimi, tanpa tanda kutip, tanpa tagar, tanpa markdown.
        Balas hanya dengan kalimat itu.
    """.trimIndent()

    // ------------------------------------------------------------------ tampilkan

    private fun post(
        id: Int,
        title: String,
        message: String,
        widgetTarget: String? = null,
        channelId: String = CHANNEL_ID,
        highPriority: Boolean = false
    ) {
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val isMacro = channelId == CHANNEL_MACRODROID
            nm.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    if (isMacro) "Notifikasi Transaksi MacroDroid" else "Pencatatan berhasil",
                    if (highPriority) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = if (isMacro) {
                        "Notifikasi transaksi otomatis dan antrean konfirmasi dari MacroDroid"
                    } else {
                        "Konfirmasi singkat setiap transaksi tercatat, dengan pesan dari AI"
                    }
                }
            )
        }
        val open = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!widgetTarget.isNullOrBlank()) {
                putExtra(com.catalyst.ai.data.WidgetNavigationHolder.EXTRA_WIDGET_TARGET, widgetTarget)
            }
        }
        val pi = PendingIntent.getActivity(
            appContext, id, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.ic_stat_jar)
            .setColor(BRAND_COLOR)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(if (highPriority) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        nm.notify(id, notif)
    }

    private fun partOfDay(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 4..10 -> "pagi"
        in 11..14 -> "siang"
        in 15..17 -> "sore"
        else -> "malam"
    }

    /** Format lokal sendiri: NumberFormat bersama di util tidak aman dipakai lintas thread. */
    private fun rupiah(v: Double): String =
        "Rp " + String.format(Locale.US, "%,d", Math.round(v)).replace(',', '.')

    companion object {
        const val CHANNEL_ID = "pencatatan_berhasil"
        const val CHANNEL_MACRODROID = "macrodroid_auto_capture"
        const val CHANNEL_APP_UPDATE = "catalyst_app_update"
        /** ID tetap: notifikasi baru menggantikan yang lama, tidak menumpuk. 101 = pengingat harian. */
        private const val ID_SINGLE = 201
        private const val ID_AUTO = 202
        private const val ID_APP_UPDATE = 209
        private const val ID_MACRODROID_PENDING = 2005
        private const val ID_MACRODROID_SAVED = 2006
        private const val MAX_MESSAGE = 160
        private const val BRAND_COLOR = 0xFFC9367A.toInt()
        private const val TAG = "SuccessNotifier"

        /** Ambil baris pertama yang berisi, buang kutip/markdown/tagar, batasi panjang. */
        internal fun cleanAiLine(raw: String): String? {
            val line = raw.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: return null
            val cleaned = line
                .removePrefix("-")
                .replace(Regex("""#\S+"""), "")
                .trim()
                .trim('"', '\'', '“', '”', '*', '`', '_')
                .replace(Regex("""\s+"""), " ")
                .trim()
            if (cleaned.length < 4) return null
            return if (cleaned.length > MAX_MESSAGE) cleaned.take(MAX_MESSAGE - 1).trimEnd() + "…" else cleaned
        }

        fun hasNotificationPermission(ctx: Context): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) return false
            return NotificationManagerCompat.from(ctx).areNotificationsEnabled()
        }

        private val EXPENSE_LINES = listOf(
            "Sip, pengeluaranmu sudah tercatat rapi ✨",
            "Tercatat! Pelan-pelan keuanganmu makin terkendali 💪",
            "Rajin mencatat itu langkah pertama hemat. Keren! 🌟",
            "Satu catatan lagi, makin jelas ke mana uangmu pergi 🔍",
            "Catatanmu aman. Terus konsisten ya! 📒"
        )
        private val INCOME_LINES = listOf(
            "Rezeki masuk sudah tercatat, jangan lupa sisihkan buat tabungan 💰",
            "Pemasukan tercatat! Semoga makin berkah ✨",
            "Mantap, saldo bertambah dan catatanmu tetap rapi 🎉"
        )
        private val TRANSFER_LINES = listOf(
            "Saldo sudah dipindah dan tercatat rapi 🔁",
            "Pindah saldo tercatat, total uangmu tetap aman 👍"
        )
        private val SAVING_LINES = listOf(
            "Tabunganmu bertambah, selangkah lebih dekat ke tujuan! 🎯",
            "Nabung lagi, keren! Targetmu makin dekat 🚀"
        )
        private val AUTO_LINES = listOf(
            "Transaksi rutin sudah dicatat otomatis, kamu tinggal santai ✅",
            "Catatan otomatis beres, keuanganmu tetap rapi 🗓️"
        )
    }
}
