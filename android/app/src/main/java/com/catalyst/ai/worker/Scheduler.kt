package com.catalyst.ai.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object Scheduler {

    private const val W_RECURRING = "recurring_periodic"
    private const val W_RECURRING_NOW = "recurring_now"
    private const val W_REMINDER = "daily_reminder_periodic"
    private const val W_CRYPTO_ALERTS = "crypto_price_alerts"
    private const val W_APP_UPDATE = "app_update_check_periodic"

    fun scheduleAll(ctx: Context) {
        scheduleRecurringPeriodic(ctx)
        scheduleRecurringNow(ctx)
        scheduleCryptoAlerts(ctx)
        scheduleUpdateCheck(ctx)
    }

    fun scheduleUpdateCheck(ctx: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val req = PeriodicWorkRequestBuilder<UpdateCheckWorker>(12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
            W_APP_UPDATE, ExistingPeriodicWorkPolicy.KEEP, req
        )
    }

    fun scheduleCryptoAlerts(ctx: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val req = PeriodicWorkRequestBuilder<CryptoAlertWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
            W_CRYPTO_ALERTS, ExistingPeriodicWorkPolicy.KEEP, req
        )
    }

    fun scheduleRecurringPeriodic(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<RecurringWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
            W_RECURRING, ExistingPeriodicWorkPolicy.KEEP, req
        )
    }

    fun scheduleRecurringNow(ctx: Context) {
        val req = OneTimeWorkRequestBuilder<RecurringWorker>().build()
        WorkManager.getInstance(ctx).enqueueUniqueWork(
            W_RECURRING_NOW, ExistingWorkPolicy.REPLACE, req
        )
    }

    /**
     * Schedule daily reminder pada jam HH:mm waktu lokal.
     * Pakai PeriodicWork interval 24 jam dengan initialDelay agar fire pertama
     * tepat pada jam tujuan.
     */
    fun scheduleDailyReminder(ctx: Context, time: String) {
        val parts = time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 21
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val delayMs = target.timeInMillis - now.timeInMillis

        val req = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
            W_REMINDER, ExistingPeriodicWorkPolicy.UPDATE, req
        )
    }

    fun cancelDailyReminder(ctx: Context) {
        WorkManager.getInstance(ctx).cancelUniqueWork(W_REMINDER)
    }
}
