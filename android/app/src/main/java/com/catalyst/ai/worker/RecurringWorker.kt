package com.catalyst.ai.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.catalyst.ai.CatalystApp
import com.catalyst.ai.data.AutoRecordSummary

class RecurringWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as CatalystApp).container
        val recurring = runCatching { container.recurringRepository.runDue() }
            .getOrDefault(AutoRecordSummary())
        val saving = runCatching { container.goalRepository.runAutoAllocation() }
            .getOrDefault(AutoRecordSummary())
        val vault = runCatching { container.bankVaultRepository.runDueJobs() }
            .getOrDefault(AutoRecordSummary())
        // Satu notifikasi ringkasan (bukan satu per transaksi). Ditunggu di sini agar
        // sempat tampil sebelum worker selesai dan proses boleh dimatikan sistem.
        runCatching { container.successNotifier.announceAuto(recurring + saving + vault) }
        return Result.success()
    }
}
