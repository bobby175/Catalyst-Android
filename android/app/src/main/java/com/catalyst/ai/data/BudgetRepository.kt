package com.catalyst.ai.data

import com.catalyst.ai.network.TelegramClient
import com.catalyst.ai.util.currentMonthYM
import com.catalyst.ai.util.firstDayOfMonth
import com.catalyst.ai.util.lastDayOfMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class BudgetView(
    val budget: BudgetEntity,
    val spent: Double,
    val progress: Double,         // 0..200+ (persen)
    val status: BudgetStatus,
    val sisa: Double              // limit - spent (negatif kalau over)
)

enum class BudgetStatus { NORMAL, WARNING, OVER, DISABLED }

class BudgetRepository(
    private val budgetDao: BudgetDao,
    private val txDao: TransactionDao,
    private val telegram: TelegramClient,
    private val webhook: com.catalyst.ai.network.WebhookClient,
    private val pendingUpload: PendingIdStore
) {
    fun observeMonth(ym: String): Flow<List<BudgetView>> =
        combine(budgetDao.observeByMonth(ym), txDao.observeAll()) { budgets, txs ->
            val (start, end) = firstDayOfMonth(ym) to lastDayOfMonth(ym)
            budgets.map { b ->
                val spent = txs
                    .asSequence()
                    .filter { it.tipe.equals("Pengeluaran", true) }
                    .filter { !it.kategori.equals("Transfer", ignoreCase = true) }
                    .filter { it.kategori.equals(b.kategori, ignoreCase = true) }
                    .filter { it.tanggal in start..end }
                    .sumOf { it.jumlah }
                val progress = if (b.limitAmount > 0) (spent / b.limitAmount) * 100.0 else 0.0
                val status = when {
                    !b.enabled -> BudgetStatus.DISABLED
                    progress >= 100.0 -> BudgetStatus.OVER
                    progress >= 80.0 -> BudgetStatus.WARNING
                    else -> BudgetStatus.NORMAL
                }
                BudgetView(b, spent, progress, status, b.limitAmount - spent)
            }.sortedByDescending { it.progress }
        }

    suspend fun upsert(b: BudgetEntity) {
        budgetDao.upsert(b)
        pushToCloud(b)
    }

    suspend fun delete(id: String) {
        budgetDao.delete(id)
        pendingUpload.remove(id)
        if (webhook.isConfigured) {
            runCatching { webhook.deleteBudget(id) }
        }
    }

    suspend fun clearLocal() {
        pendingUpload.resetForNewBackend()
        budgetDao.deleteAll()
    }

    private suspend fun pushToCloud(b: BudgetEntity): Boolean {
        val ok = webhook.isConfigured &&
            runCatching { webhook.syncBudget(b.toDto()) }.getOrDefault(false)
        if (ok) pendingUpload.remove(b.id) else pendingUpload.add(b.id)
        return ok
    }

    suspend fun pushPending(): Int {
        if (!webhook.isConfigured) return 0
        pendingUpload.seedOnce(budgetDao.getAll().map { it.id })
        var pushed = 0
        for (id in pendingUpload.all()) {
            val local = budgetDao.findById(id)
            if (local == null) {
                pendingUpload.remove(id)
            } else if (pushToCloud(local)) {
                pushed++
            }
        }
        return pushed
    }

    /** Tarik budget dari cloud (saat ganti HP/import). Insert via DAO langsung (tanpa re-sync). */
    suspend fun pullFromCloud(): Int {
        if (!webhook.isConfigured) return 0
        pushPending()
        return applyRemote(webhook.fetchBudgets())
    }

    suspend fun applyRemote(remote: List<BudgetDto>): Int {
        var n = 0
        val ymRegex = Regex("""^\d{4}-\d{2}$""")
        val valid = remote.map { dto ->
            dto.copy(id = dto.id.trim(), bulan = com.catalyst.ai.util.normalizeYearMonth(dto.bulan))
        }.filter { dto ->
            dto.id.isNotBlank() &&
                ymRegex.matches(dto.bulan) &&
                dto.kategori.isNotBlank()
        }

        val remoteIds = valid.mapTo(HashSet()) { it.id }
        val stillPending = pendingUpload.all()
        budgetDao.getAll()
            .filter { it.id !in remoteIds && it.id !in stillPending }
            .forEach { budgetDao.delete(it.id) }

        for (dto in valid) {
            val existing = budgetDao.findById(dto.id)
            if (existing == null) {
                budgetDao.upsert(dto.toEntity())
                n++
            } else {
                // refresh nilai dari cloud, pertahankan flag notif lokal
                budgetDao.upsert(
                    dto.toEntity().copy(
                        notified80 = existing.notified80,
                        notified100 = existing.notified100,
                        createdAt = existing.createdAt
                    )
                )
            }
        }
        return n
    }

    /** Salin semua budget enabled dari bulan sumber ke bulan target (skip yang sudah ada). */
    suspend fun copyMonth(from: String, to: String): Int {
        val src = budgetDao.getEnabledByMonth(from)
        var n = 0
        for (b in src) {
            val exists = budgetDao.findByKategoriBulan(b.kategori, to)
            if (exists != null) continue
            val copy = b.copy(
                id = java.util.UUID.randomUUID().toString(),
                bulan = to,
                notified80 = false,
                notified100 = false,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            budgetDao.upsert(copy)
            pushToCloud(copy)
            n++
        }
        return n
    }

    /**
     * Cek setelah transaksi baru: kalau melewati 80% / 100% untuk pertama kali,
     * kirim notif Telegram dan tandai flag.
     */
    suspend fun maybeNotifyThreshold(transactionKategori: String) {
        if (transactionKategori.equals("Transfer", true)) return
        val ym = currentMonthYM()
        val budget = budgetDao.findByKategoriBulan(transactionKategori, ym) ?: return
        if (!budget.enabled) return
        if (budget.notified100) return // sudah final

        val (start, end) = firstDayOfMonth(ym) to lastDayOfMonth(ym)
        val spent = txDao.sumExpenseByKategoriRange(transactionKategori, start, end) ?: 0.0
        val progress = if (budget.limitAmount > 0) (spent / budget.limitAmount) * 100.0 else 0.0

        var n80 = budget.notified80
        var n100 = budget.notified100
        var sent = false

        if (progress >= 100.0 && !n100) {
            val over = spent - budget.limitAmount
            val msg = "🚨 *Budget Terlewati*\n" +
                "Kategori: ${budget.kategori}\n" +
                "Bulan: ${budget.bulan}\n" +
                "Terpakai: ${formatRupiah(spent)} dari ${formatRupiah(budget.limitAmount)}\n" +
                "Lebih: ${formatRupiah(over)}"
            telegram.sendText(msg)
            n100 = true
            n80 = true
            sent = true
        } else if (progress >= 80.0 && !n80) {
            val msg = "⚠️ *Budget Hampir Habis*\n" +
                "Kategori: ${budget.kategori}\n" +
                "Bulan: ${budget.bulan}\n" +
                "Terpakai: ${formatRupiah(spent)} dari ${formatRupiah(budget.limitAmount)} (${"%.0f".format(progress)}%)"
            telegram.sendText(msg)
            n80 = true
            sent = true
        }
        if (sent) {
            budgetDao.updateNotifFlags(budget.id, n80, n100, System.currentTimeMillis())
        }
    }

    private fun formatRupiah(value: Double): String =
        "Rp " + "%,d".format(value.toLong()).replace(",", ".")
}
