package com.catalyst.ai.data

import com.catalyst.ai.util.daysInMonth
import com.catalyst.ai.util.formatIsoDate
import com.catalyst.ai.util.parseIsoDate
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import java.util.TimeZone

class RecurringRepository(
    private val dao: RecurringDao,
    private val txRepo: TransactionRepository,
    private val webhook: com.catalyst.ai.network.WebhookClient,
    /** ID aturan yang belum berhasil terkirim ke cloud (dibuat/diubah saat offline). */
    private val pendingUpload: PendingIdStore
) {
    fun observeAll(): Flow<List<RecurringRuleEntity>> = dao.observeAll()

    suspend fun upsert(rule: RecurringRuleEntity) {
        // Recompute nextRunDate kalau kosong / kalau frequency berubah
        val withNext = if (rule.nextRunDate.isBlank())
            rule.copy(nextRunDate = computeFirstRun(rule))
        else rule
        dao.upsert(withNext)
        pushToCloud(withNext)
    }

    suspend fun setEnabled(id: String, enabled: Boolean) {
        dao.setEnabled(id, enabled)
        dao.findById(id)?.let { pushToCloud(it) }
    }

    suspend fun delete(id: String) {
        dao.delete(id)
        pendingUpload.remove(id)
        if (webhook.isConfigured) {
            runCatching { webhook.deleteRecurring(id) }
        }
    }

    suspend fun findById(id: String) = dao.findById(id)

    /** Kirim aturan ke cloud; kalau gagal/offline, tandai pending agar dicoba lagi saat sync. */
    private suspend fun pushToCloud(rule: RecurringRuleEntity) {
        val ok = webhook.isConfigured &&
            runCatching { webhook.syncRecurring(rule.toDto()) }.getOrDefault(false)
        if (ok) pendingUpload.remove(rule.id) else pendingUpload.add(rule.id)
    }

    suspend fun clearLocal() {
        pendingUpload.resetForNewBackend()
        dao.deleteAll()
    }

    suspend fun pushPending(): Int {
        if (!webhook.isConfigured) return 0
        pendingUpload.seedOnce(dao.getAll().map { it.id })
        var pushed = 0
        for (id in pendingUpload.all()) {
            val rule = dao.findById(id)
            if (rule == null) {
                pendingUpload.remove(id)
            } else {
                pushToCloud(rule)
                if (id !in pendingUpload.all()) pushed++
            }
        }
        return pushed
    }

    /**
     * Tarik aturan berulang dari cloud (saat ganti HP/import/refresh).
     * Urutan: kirim dulu aturan lokal yang masih pending, lalu tarik dari cloud.
     */
    suspend fun pullFromCloud(): Int {
        if (!webhook.isConfigured) return 0
        pushPending()
        return applyRemote(webhook.fetchRecurring())
    }

    suspend fun applyRemote(remote: List<RecurringDto>): Int {
        var n = 0
        val valid = remote.map { dto ->
            dto.copy(id = dto.id.trim())
        }.filter { dto ->
            dto.id.isNotBlank()
        }
        val remoteIds = valid.mapTo(HashSet()) { it.id }
        val stillPending = pendingUpload.all()
        dao.getAll()
            .filter { it.id !in remoteIds && it.id !in stillPending }
            .forEach { dao.delete(it.id) }
        for (dto in valid) {
            val existing = dao.findById(dto.id)
            if (existing == null) {
                dao.upsert(dto.toEntity())
                n++
            } else {
                // pertahankan progress run lokal
                dao.upsert(
                    dto.toEntity().copy(
                        lastRunDate = existing.lastRunDate,
                        nextRunDate = existing.nextRunDate.ifBlank { dto.toEntity().nextRunDate },
                        createdAt = existing.createdAt
                    )
                )
            }
        }
        return n
    }

    /**
     * Eksekusi semua rule yang due. Idempoten: kalau sudah ada transaksi dengan
     * id `recurring_{ruleId}_{tanggal}` tidak akan duplikat.
     * Catch-up max 60 transaksi per rule per panggilan.
     * Notifikasi per transaksi dimatikan; pemanggil menampilkan satu ringkasan dari hasilnya.
     */
    suspend fun runDue(): AutoRecordSummary {
        val today = todayIso()
        var summary = AutoRecordSummary()
        for (rule in dao.getDue(today)) {
            var cursor = rule.nextRunDate
            var created = 0
            var lastRun = rule.lastRunDate
            while (cursor <= today && created < 60) {
                if (rule.endDate != null && cursor > rule.endDate) break

                val deterministicId = "recurring_${rule.id}_$cursor"
                // Kalau sudah ada (sangat jarang, tapi kemungkinan worker paralel), skip
                val existing = txRepo.findById(deterministicId)
                if (existing == null) {
                    val tx = TransactionEntity(
                        id = deterministicId,
                        tanggal = cursor,
                        jam = "09:00:00",
                        tipe = rule.tipe,
                        kategori = rule.kategori.ifBlank { "Lainnya" },
                        akun = rule.akun.ifBlank { "Tunai" },
                        merchant = rule.merchant,
                        deskripsi = rule.deskripsi,
                        jumlah = rule.jumlah,
                        sumber = "recurring:${rule.id}"
                    )
                    txRepo.saveAndSync(tx, announce = false)
                    created++
                    val isIncome = tx.tipe.equals("Pemasukan", ignoreCase = true)
                    summary += AutoRecordSummary(
                        count = 1,
                        income = if (isIncome) tx.jumlah else 0.0,
                        expense = if (isIncome) 0.0 else tx.jumlah
                    )
                }
                lastRun = cursor
                cursor = computeNextDate(cursor, rule)
            }
            if (lastRun != null) dao.setRunDates(rule.id, lastRun, cursor)
            // Kalau sudah lewat endDate, disable rule
            if (rule.endDate != null && cursor > rule.endDate) {
                dao.setEnabled(rule.id, false)
            }
        }
        return summary
    }

    private fun computeFirstRun(rule: RecurringRuleEntity): String {
        val today = todayIso()
        return if (rule.startDate <= today) rule.startDate else rule.startDate
    }

    /**
     * Hitung tanggal eksekusi berikutnya setelah `currentIso`.
     */
    private fun computeNextDate(currentIso: String, rule: RecurringRuleEntity): String {
        val cur = parseIsoDate(currentIso) ?: return currentIso
        val tz = TimeZone.getTimeZone("Asia/Jakarta")
        val cal = Calendar.getInstance(tz).apply { time = cur }
        return when (rule.frequency.uppercase()) {
            "DAILY" -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                formatIsoDate(cal.time)
            }
            "WEEKLY" -> {
                cal.add(Calendar.DAY_OF_YEAR, 7)
                formatIsoDate(cal.time)
            }
            "MONTHLY" -> nextMonthAdjusted(cal, rule.dayOfMonth)
            "YEARLY" -> nextYearAdjusted(cal, rule.dayOfMonth, rule.monthOfYear)
            else -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                formatIsoDate(cal.time)
            }
        }
    }

    private fun nextMonthAdjusted(cal: Calendar, dayOfMonth: Int): String {
        cal.add(Calendar.MONTH, 1)
        val year = cal.get(Calendar.YEAR)
        val month1 = cal.get(Calendar.MONTH) + 1
        val maxDay = daysInMonth(year, month1)
        val day = dayOfMonth.coerceIn(1, maxDay)
        cal.set(Calendar.DAY_OF_MONTH, day)
        return formatIsoDate(cal.time)
    }

    private fun nextYearAdjusted(cal: Calendar, dayOfMonth: Int, monthOfYear: Int): String {
        cal.add(Calendar.YEAR, 1)
        val year = cal.get(Calendar.YEAR)
        val month1 = monthOfYear.coerceIn(1, 12)
        val maxDay = daysInMonth(year, month1)
        val day = dayOfMonth.coerceIn(1, maxDay)
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month1 - 1)
        cal.set(Calendar.DAY_OF_MONTH, day)
        return formatIsoDate(cal.time)
    }
}
