package com.catalyst.ai.data

import com.catalyst.ai.network.TelegramClient
import com.catalyst.ai.util.currentMonthYM
import com.catalyst.ai.util.firstDayOfMonth
import com.catalyst.ai.util.monthsBetween
import com.catalyst.ai.util.parseIsoDate
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class GoalView(
    val goal: GoalEntity,
    val saldo: Double,                // saldo akun goalAkun saat ini
    val progress: Double,             // 0..100 capped
    val remaining: Double,
    val monthsRemaining: Int,
    val requiredPerMonth: Double,
    val status: GoalStatus,
    val sourceSaldo: Double           // saldo akun sumber, untuk tahu cukup/tidak
)

enum class GoalStatus { ON_TRACK, BEHIND, MANUAL, DONE, OVERDUE }

class GoalRepository(
    private val goalDao: GoalDao,
    private val txRepo: TransactionRepository,
    private val telegram: TelegramClient,
    private val webhook: com.catalyst.ai.network.WebhookClient,
    private val pendingUpload: PendingIdStore
) {

    fun observeAll(): Flow<List<GoalView>> = combine(
        goalDao.observeAll(),
        txRepo.observeAccountBalances()
    ) { goals, balances ->
        goals.map { computeView(it, balances) }
    }

    fun observeContributions(goalId: String) = goalDao.observeByGoal(goalId)

    suspend fun upsert(g: GoalEntity) {
        // Auto-set goalAkun dari nama kalau kosong
        val withAkun = if (g.goalAkun.isBlank())
            g.copy(goalAkun = "Tabungan ${g.name}".take(40))
        else g
        goalDao.upsert(withAkun)
        pushToCloud(withAkun)
    }

    suspend fun delete(goalId: String) {
        goalDao.deleteContributionsByGoal(goalId)
        goalDao.delete(goalId)
        pendingUpload.remove(goalId)
        if (webhook.isConfigured) {
            runCatching { webhook.deleteGoal(goalId) }
        }
        // Catatan: transaksi transfer historis tidak dihapus, biar histori tetap ada.
    }

    suspend fun clearLocal() {
        pendingUpload.resetForNewBackend()
        goalDao.deleteAllContributions()
        goalDao.deleteAll()
    }

    private suspend fun pushToCloud(g: GoalEntity): Boolean {
        val ok = webhook.isConfigured &&
            runCatching { webhook.syncGoal(g.toDto()) }.getOrDefault(false)
        if (ok) pendingUpload.remove(g.id) else pendingUpload.add(g.id)
        return ok
    }

    suspend fun pushPending(): Int {
        if (!webhook.isConfigured) return 0
        pendingUpload.seedOnce(goalDao.getAll().map { it.id })
        var pushed = 0
        for (id in pendingUpload.all()) {
            val local = goalDao.findById(id)
            if (local == null) {
                pendingUpload.remove(id)
            } else if (pushToCloud(local)) {
                pushed++
            }
        }
        return pushed
    }

    /**
     * Tarik definisi goal dari cloud (saat ganti HP/import). Insert via DAO langsung (tanpa re-sync).
     * Progress (saldo) tetap dihitung dari saldo akun goal di transaksi (Model C), jadi tetap akurat
     * selama transaksi sudah ter-pull.
     */
    suspend fun pullFromCloud(): Int {
        if (!webhook.isConfigured) return 0
        pushPending()
        return applyRemote(webhook.fetchGoals())
    }

    suspend fun applyRemote(remote: List<GoalDto>): Int {
        var n = 0
        val isoRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")
        val valid = remote.map { dto ->
            val normDeadline = com.catalyst.ai.util.normalizeIsoDate(dto.deadline)
            dto.copy(
                id = dto.id.trim(),
                deadline = if (isoRegex.matches(normDeadline)) normDeadline else ""
            )
        }.filter { dto ->
            dto.id.isNotBlank() && dto.name.isNotBlank()
        }

        val remoteIds = valid.mapTo(HashSet()) { it.id }
        val stillPending = pendingUpload.all()
        goalDao.getAll()
            .filter { it.id !in remoteIds && it.id !in stillPending }
            .forEach {
                goalDao.deleteContributionsByGoal(it.id)
                goalDao.delete(it.id)
            }

        for (dto in valid) {
            val existing = goalDao.findById(dto.id)
            if (existing == null) {
                goalDao.upsert(dto.toEntity())
                n++
            } else {
                goalDao.upsert(
                    dto.toEntity().copy(
                        milestonesNotified = existing.milestonesNotified,
                        createdAt = existing.createdAt
                    )
                )
            }
        }
        return n
    }

    /**
     * Tabung manual: bikin Transfer dari sourceAkun → goalAkun.
     * Saldo source kepotong, saldo goal naik. Catatan kontribusi dibuat.
     */
    suspend fun tabung(goalId: String, amount: Double): Result<Unit> = runCatching {
        require(amount > 0) { "Jumlah harus > 0" }
        val goal = goalDao.findById(goalId) ?: error("Goal tidak ditemukan")
        require(goal.sourceAkun.isNotBlank()) { "Akun sumber belum diset" }
        require(goal.goalAkun.isNotBlank()) { "Akun goal belum diset" }
        require(!goal.sourceAkun.equals(goal.goalAkun, true)) {
            "Akun sumber dan akun goal tidak boleh sama"
        }

        // Tidak boleh menabung dari akun yang saldonya kosong / kurang.
        val saldoSrc = txRepo.observeAccountBalancesSnapshot()
            .firstOrNull { it.akun.equals(goal.sourceAkun, true) }?.saldo ?: 0.0
        require(saldoSrc > 0.0) { "Saldo ${goal.sourceAkun} kosong, tidak bisa menabung." }
        require(amount <= saldoSrc) {
            "Saldo ${goal.sourceAkun} tidak cukup. Sisa: " +
                "Rp " + "%,d".format(saldoSrc.toLong()).replace(",", ".")
        }

        val res = txRepo.transfer(
            fromAkun = goal.sourceAkun,
            toAkun = goal.goalAkun,
            jumlah = amount,
            tanggal = todayIso(),
            deskripsi = "Tabung untuk: ${goal.name} #goal"
        )
        // Walau transfer gagal sync, lokal tetap kepotong (offline-first)
        recordContribution(goal, amount, todayIso(), "manual", null)
        res.exceptionOrNull()?.let { throw it }
    }

    /** Hapus kontribusi (manual atau auto) dan recompute. */
    suspend fun removeContribution(contribId: String, goalId: String) {
        goalDao.deleteContribution(contribId)
        recomputeGoalAmount(goalId)
    }

    /**
     * Auto-allocate goals tiap awal bulan (idempoten per (goalId, ym)).
     * Notifikasi per transfer dimatikan; pemanggil menampilkan satu ringkasan dari hasilnya.
     */
    suspend fun runAutoAllocation(): AutoRecordSummary {
        val today = todayIso()
        val ym = currentMonthYM()
        val goals = goalDao.getAutoAllocGoals()
        var summary = AutoRecordSummary()
        for (g in goals) {
            val deadlinePassed = parseIsoDate(g.deadline)?.before(parseIsoDate(today)) == true
            if (deadlinePassed) continue
            if (!g.enabled) continue

            val already = goalDao.countAutoForMonth(g.id, ym)
            if (already > 0) continue

            // Eksekusi: transfer dari source → goal akun
            val tanggal = firstDayOfMonth(ym)
            txRepo.transfer(
                fromAkun = g.sourceAkun,
                toAkun = g.goalAkun.ifBlank { "Tabungan ${g.name}" },
                jumlah = g.monthlyAllocation,
                tanggal = tanggal,
                deskripsi = "Auto-tabung: ${g.name} #goal #auto",
                announce = false
            )
            recordContribution(g, g.monthlyAllocation, tanggal, "auto", null)
            summary += AutoRecordSummary(count = 1, saved = g.monthlyAllocation)
            // Tidak fail-fast: lanjut ke goal berikutnya kalau satu gagal
        }
        return summary
    }

    private suspend fun recordContribution(
        goal: GoalEntity,
        amount: Double,
        tanggal: String,
        sourceType: String,
        linkedTxId: String?
    ) {
        goalDao.insertContribution(
            GoalContributionEntity(
                goalId = goal.id,
                amount = amount,
                tanggal = tanggal,
                sourceType = sourceType,
                linkedTxId = linkedTxId
            )
        )
        recomputeGoalAmount(goal.id)
        maybeNotifyMilestones(goal)
    }

    /** Recompute currentAmount dari saldo akun goal (Model C: derive dari realita). */
    private suspend fun recomputeGoalAmount(goalId: String) {
        val sum = goalDao.sumByGoal(goalId)
        goalDao.setCurrentAmount(goalId, sum, System.currentTimeMillis())
        goalDao.findById(goalId)?.let { pushToCloud(it) }
    }

    private suspend fun maybeNotifyMilestones(prev: GoalEntity) {
        val updated = goalDao.findById(prev.id) ?: return
        val prevSet = prev.milestonesNotified.split(",").mapNotNull { it.toIntOrNull() }.toSet()
        val pct = if (updated.targetAmount > 0)
            (updated.currentAmount / updated.targetAmount) * 100.0 else 0.0
        val toFire = listOf(25, 50, 75, 100).filter { it !in prevSet && pct >= it.toDouble() }
        if (toFire.isEmpty()) return

        val final = (prevSet + toFire).sorted()
        goalDao.setMilestones(updated.id, final.joinToString(","), System.currentTimeMillis())

        val highest = toFire.max()
        val msg = "🎯 *Goal '${updated.name}'* mencapai *$highest%*\n" +
            formatRupiah(updated.currentAmount) + " / " + formatRupiah(updated.targetAmount)
        telegram.sendText(msg)
    }

    private fun computeView(g: GoalEntity, balances: List<AccountBalance>): GoalView {
        val today = todayIso()
        // Saldo akun goal (sumber kebenaran progress, Model C)
        val saldoGoal = balances.firstOrNull { it.akun.equals(g.goalAkun, true) }?.saldo ?: 0.0
        val saldoSrc = balances.firstOrNull { it.akun.equals(g.sourceAkun, true) }?.saldo ?: 0.0

        val pct = if (g.targetAmount > 0) (saldoGoal / g.targetAmount) * 100.0 else 0.0
        val capped = pct.coerceIn(0.0, 100.0)
        val remaining = (g.targetAmount - saldoGoal).coerceAtLeast(0.0)
        val months = monthsBetween(today, g.deadline).coerceAtLeast(0)
        val req = if (months > 0) remaining / months else remaining
        val deadlinePassed = parseIsoDate(g.deadline)?.before(parseIsoDate(today)) == true
        val status = when {
            saldoGoal >= g.targetAmount -> GoalStatus.DONE
            deadlinePassed -> GoalStatus.OVERDUE
            !g.autoDebit || g.monthlyAllocation == 0.0 -> GoalStatus.MANUAL
            g.monthlyAllocation >= req -> GoalStatus.ON_TRACK
            else -> GoalStatus.BEHIND
        }
        return GoalView(g, saldoGoal, capped, remaining, months, req, status, saldoSrc)
    }

    private fun formatRupiah(v: Double) =
        "Rp " + "%,d".format(v.toLong()).replace(",", ".")
}
