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
import com.catalyst.ai.data.CryptoAssetEntity
import com.catalyst.ai.data.WidgetNavigationHolder
import com.catalyst.ai.notification.SuccessNotifier
import com.catalyst.ai.util.formatRupiah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Worker latar belakang (tiap ~15 menit saat online) untuk memeriksa harga koin crypto
 * yang memiliki Alert Target Harga aktif, lalu mengirim notifikasi jika menembus batas.
 */
class CryptoAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as CatalystApp).container
        val alertCoins = container.cryptoRepository.getAlertEnabled()
        if (alertCoins.isEmpty()) return Result.success()

        runCatching {
            container.cryptoRepository.refreshPrices(forceRefresh = true)
            val refreshed = container.cryptoRepository.getAlertEnabled()
            checkAndNotify(applicationContext, refreshed)
        }.onFailure { err ->
            Log.d(TAG, "Crypto alert check skipped: ${err.message}")
        }
        return Result.success()
    }

    companion object {
        private const val TAG = "CryptoAlertWorker"
        private const val CHANNEL_ID = "crypto_price_alert"
        private const val BRAND_COLOR = 0xFFC9367A.toInt()
        private const val ALERT_COOLDOWN_MS = 6L * 3600L * 1000L

        suspend fun checkAndNotify(ctx: Context, items: List<CryptoAssetEntity>) = withContext(Dispatchers.IO) {
            if (items.isEmpty()) return@withContext
            val container = (ctx.applicationContext as CatalystApp).container
            val now = System.currentTimeMillis()
            val canNotify = SuccessNotifier.hasNotificationPermission(ctx)

            for (coin in items) {
                if (!coin.alertEnabled || coin.lastPriceIdr <= 0.0) continue
                if (now - coin.lastAlertedAt < ALERT_COOLDOWN_MS) continue

                val hitHigh = coin.alertHighIdr > 0.0 && coin.lastPriceIdr >= coin.alertHighIdr
                val hitLow = coin.alertLowIdr > 0.0 && coin.lastPriceIdr <= coin.alertLowIdr
                if (!hitHigh && !hitLow) continue

                if (canNotify) {
                    val direction = if (hitHigh) "Menembus Target Naik 📈" else "Menyentuh Target Turun 📉"
                    val target = if (hitHigh) coin.alertHighIdr else coin.alertLowIdr
                    val title = "${coin.symbol} $direction"
                    val body = "${coin.name} kini di ${formatRupiah(coin.lastPriceIdr)} (target ${formatRupiah(target)})"
                    postNotification(ctx, coin.coinId, title, body)
                }
                container.cryptoRepository.markAlerted(coin.id, now)
            }
        }

        private fun postNotification(ctx: Context, coinId: String, title: String, message: String) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "Alert Target Harga Crypto",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifikasi saat harga crypto menembus target yang dipasang"
                }
                nm.createNotificationChannel(ch)
            }
            val intent = Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(WidgetNavigationHolder.EXTRA_WIDGET_TARGET, "crypto")
            }
            val pi = PendingIntent.getActivity(
                ctx,
                coinId.hashCode(),
                intent,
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
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            nm.notify(4000 + (coinId.hashCode() and 0x0FFF), notif)
        }
    }
}
