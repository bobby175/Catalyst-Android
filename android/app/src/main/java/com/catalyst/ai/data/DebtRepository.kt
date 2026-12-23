package com.catalyst.ai.data

import com.catalyst.ai.network.WebhookClient
import com.catalyst.ai.util.nowHHmm
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class DebtRepository(
    private val dao: DebtDao,
    private val txRepo: TransactionRepository,
    private val webhook: WebhookClient,
    private val pendingUpload: PendingIdStore,
    private val pendingPaymentUpload: PendingIdStore
) {
    fun observeAll(): Flow<List<DebtEntity>> = dao.observeAll()

    fun observeAllPayments(): Flow<List<DebtPaymentEntity>> = dao.observeAllPayments()

    fun observePaymentsByDebt(debtId: String): Flow<List<DebtPaymentEntity>> =
        dao.observePaymentsByDebt(debtId)

    suspend fun findById(id: String): DebtEntity? = dao.findById(id)

    suspend fun upsert(debt: DebtEntity, recordInitialTransaction: Boolean = false) {
        val normalized = debt.copy(
            tipe = DebtType.fromCode(debt.tipe).code,
            settled = debt.settled || (debt.amount > 0 && debt.paidAmount >= debt.amount),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsert(normalized)
        pushToCloud(normalized)

        if (recordInitialTransaction && normalized.amount > 0) {
            val isHutang = normalized.debtType == DebtType.HUTANG
            val tx = TransactionEntity(
                tanggal = normalized.tanggal.ifBlank { todayIso() },
                jam = nowHHmm(),
                tipe = if (isHutang) "Pemasukan" else "Pengeluaran",
                kategori = if (isHutang) "Hutang" else "Piutang",
                akun = normalized.akun.ifBlank { "Tunai" },
                merchant = if (isHutang) "Pinjam dari ${normalized.personName}" else "Pinjamkan ke ${normalized.personName}",
                deskripsi = normalized.catatan.ifBlank {
                    if (isHutang) "Terima pinjaman" else "Pemberian pinjaman"
                },
                jumlah = normalized.amount,
                sumber = "debt:${normalized.id}"
            )
            txRepo.saveAndSync(tx)
        }
    }

    /**
     * Catat pembayaran / penerimaan cicilan atau pelunasan hutang/piutang.
     */
    suspend fun recordPayment(
        debtId: String,
        payAmount: Double,
        tanggal: String = todayIso(),
        akun: String,
        note: String,
        recordTransaction: Boolean
    ): Result<DebtEntity> = runCatching {
        require(payAmount > 0) { "Nominal harus lebih dari 0" }
        val current = dao.findById(debtId) ?: error("Data tidak ditemukan")
        require(!current.settled && current.remaining > 0.0) { "Sudah lunas" }

        val effectivePay = payAmount.coerceAtMost(current.remaining)
        val newPaid = (current.paidAmount + effectivePay).coerceAtMost(current.amount)
        val isNowSettled = newPaid >= current.amount - 0.01
        val payDate = tanggal.trim().ifBlank { todayIso() }
        val payTime = nowHHmm()
        val payAkun = akun.ifBlank { current.akun.ifBlank { "Tunai" } }
        val payNote = note.trim().ifBlank {
            if (isNowSettled) "Pelunasan ${current.debtType.label}" else "Cicilan ${current.debtType.label}"
        }

        val updated = current.copy(
            paidAmount = if (isNowSettled) current.amount else newPaid,
            settled = isNowSettled,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsert(updated)
        pushToCloud(updated)

        var linkedTxId: String? = null
        if (recordTransaction) {
            val txId = UUID.randomUUID().toString()
            val isHutang = current.debtType == DebtType.HUTANG
            val tx = TransactionEntity(
                id = txId,
                tanggal = payDate,
                jam = payTime,
                // Jika bayar hutang kita -> uang keluar (Pengeluaran). Jika orang bayar ke kita -> uang masuk (Pemasukan).
                tipe = if (isHutang) "Pengeluaran" else "Pemasukan",
                kategori = if (isHutang) "Hutang" else "Piutang",
                akun = payAkun,
                merchant = if (isHutang) "Bayar hutang ke ${current.personName}" else "Terima piutang dari ${current.personName}",
                deskripsi = payNote,
                jumlah = effectivePay,
                sumber = "debt:${current.id}"
            )
            txRepo.saveAndSync(tx)
            linkedTxId = txId
        }

        val payment = DebtPaymentEntity(
            debtId = current.id,
            amount = effectivePay,
            tanggal = payDate,
            jam = payTime,
            akun = payAkun,
            catatan = payNote,
            linkedTxId = linkedTxId
        )
        dao.upsertPayment(payment)
        pushPaymentToCloud(payment, updated)
        updated
    }

    suspend fun deletePayment(paymentId: String): Result<Unit> = runCatching {
        val payment = dao.findPaymentById(paymentId) ?: return@runCatching
        dao.deletePayment(paymentId)
        pendingPaymentUpload.remove(paymentId)
        if (webhook.isConfigured) {
            runCatching { webhook.deleteDebtPayment(paymentId) }
        }
        payment.linkedTxId?.takeIf { it.isNotBlank() }?.let { txId ->
            runCatching { txRepo.deleteAndSync(txId) }
        }
        val current = dao.findById(payment.debtId) ?: return@runCatching
        val newPaid = (current.paidAmount - payment.amount).coerceAtLeast(0.0)
        val cleanPaid = if (newPaid < 0.01) 0.0 else newPaid
        val isNowSettled = current.amount > 0 && cleanPaid >= current.amount - 0.01
        val updated = current.copy(
            paidAmount = cleanPaid,
            settled = isNowSettled,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsert(updated)
        pushToCloud(updated)
    }

    suspend fun markSettled(debtId: String) {
        val current = dao.findById(debtId) ?: return
        val remaining = (current.amount - current.paidAmount).coerceAtLeast(0.0)
        val updated = current.copy(
            paidAmount = current.amount,
            settled = true,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsert(updated)
        pushToCloud(updated)
        if (remaining > 0.01) {
            val payment = DebtPaymentEntity(
                debtId = current.id,
                amount = remaining,
                tanggal = todayIso(),
                jam = nowHHmm(),
                akun = current.akun.ifBlank { "Tunai" },
                catatan = "Pelunasan ${current.debtType.label}"
            )
            dao.upsertPayment(payment)
            pushPaymentToCloud(payment, updated)
        }
    }

    suspend fun delete(id: String) {
        dao.getPaymentsByDebt(id).forEach { p ->
            pendingPaymentUpload.remove(p.id)
        }
        dao.deletePaymentsByDebt(id)
        dao.delete(id)
        pendingUpload.remove(id)
        if (webhook.isConfigured) {
            runCatching { webhook.deleteDebt(id) }
        }
    }

    private suspend fun pushToCloud(debt: DebtEntity) {
        val ok = webhook.isConfigured &&
            runCatching { webhook.syncDebt(debt.toDto()) }.getOrDefault(false)
        if (ok) pendingUpload.remove(debt.id) else pendingUpload.add(debt.id)
    }

    private suspend fun pushPaymentToCloud(payment: DebtPaymentEntity, debt: DebtEntity? = null) {
        val parent = debt ?: dao.findById(payment.debtId)
        val ok = webhook.isConfigured &&
            runCatching { webhook.syncDebtPayment(payment.toDto(parent)) }.getOrDefault(false)
        if (ok) pendingPaymentUpload.remove(payment.id) else pendingPaymentUpload.add(payment.id)
    }

    suspend fun clearLocal() {
        pendingUpload.resetForNewBackend()
        pendingPaymentUpload.resetForNewBackend()
        dao.deleteAllPayments()
        dao.deleteAll()
    }

    suspend fun pushPending() {
        if (!webhook.isConfigured) return
        pendingUpload.seedOnce(dao.getAll().map { it.id })
        for (id in pendingUpload.all()) {
            val local = dao.findById(id)
            if (local == null) pendingUpload.remove(id) else pushToCloud(local)
        }
        pendingPaymentUpload.seedOnce(dao.getAllPayments().map { it.id })
        for (pid in pendingPaymentUpload.all()) {
            val localPayment = dao.findPaymentById(pid)
            if (localPayment == null) pendingPaymentUpload.remove(pid) else pushPaymentToCloud(localPayment)
        }
    }

    suspend fun pullDebtsFromCloud(): Int {
        if (!webhook.isConfigured) return 0
        pendingUpload.seedOnce(dao.getAll().map { it.id })
        for (id in pendingUpload.all()) {
            val local = dao.findById(id)
            if (local == null) pendingUpload.remove(id) else pushToCloud(local)
        }
        return applyRemoteDebts(webhook.fetchDebts())
    }

    suspend fun pullPaymentsFromCloud(): Int {
        if (!webhook.isConfigured) return 0
        pendingPaymentUpload.seedOnce(dao.getAllPayments().map { it.id })
        for (pid in pendingPaymentUpload.all()) {
            val localPayment = dao.findPaymentById(pid)
            if (localPayment == null) pendingPaymentUpload.remove(pid) else pushPaymentToCloud(localPayment)
        }
        return applyRemotePayments(webhook.fetchDebtPayments())
    }

    suspend fun applyRemoteDebts(remote: List<DebtDto>): Int {
        val valid = remote.map { it.copy(id = it.id.trim(), personName = it.personName.trim()) }
            .filter { it.id.isNotBlank() && it.personName.isNotBlank() }
        val remoteIds = valid.mapTo(HashSet()) { it.id }
        val stillPending = pendingUpload.all()
        dao.getAll()
            .filter { it.id !in remoteIds && it.id !in stillPending }
            .forEach { dao.delete(it.id) }

        var n = 0
        for (dto in valid) {
            val existing = dao.findById(dto.id)
            if (existing == null) {
                dao.upsert(dto.toEntity())
                n++
            } else {
                dao.upsert(dto.toEntity().copy(createdAt = existing.createdAt))
            }
        }
        return n
    }

    suspend fun applyRemotePayments(remotePayments: List<DebtPaymentDto>): Int {
        val valid = remotePayments.map { it.copy(id = it.id.trim(), debtId = it.debtId.trim()) }
            .filter { it.id.isNotBlank() && it.debtId.isNotBlank() && it.amount > 0 }
        val remotePaymentIds = valid.mapTo(HashSet()) { it.id }
        val stillPendingPayments = pendingPaymentUpload.all()
        dao.getAllPayments()
            .filter { it.id !in remotePaymentIds && it.id !in stillPendingPayments }
            .forEach { dao.deletePayment(it.id) }

        var n = 0
        for (pdto in valid) {
            val existing = dao.findPaymentById(pdto.id)
            if (existing == null) {
                dao.upsertPayment(pdto.toEntity())
                n++
            } else {
                dao.upsertPayment(pdto.toEntity().copy(createdAt = existing.createdAt))
            }
        }
        return n
    }

    suspend fun pullFromCloud(): Int {
        if (!webhook.isConfigured) return 0
        var n = pullDebtsFromCloud()
        n += pullPaymentsFromCloud()
        return n
    }
}
