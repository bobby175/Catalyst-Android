package com.catalyst.ai.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.catalyst.ai.CatalystApp

/**
 * Worker berkala setiap 12 jam (saat terhubung internet) untuk mengecek
 * apakah ada versi baru Catalyst di version.json lalu menampilkan notifikasi "Update Tersedia".
 */
class UpdateCheckWorker(
    ctx: Context,
    params: WorkerParameters
) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? CatalystApp ?: return Result.success()
        runCatching { app.container.checkAppUpdateAndNotify(force = false) }
        return Result.success()
    }
}
