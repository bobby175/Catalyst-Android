package com.catalyst.ai.data

import com.catalyst.ai.network.WebhookClient
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.Flow

class BusinessRepository(
    private val dao: BusinessDao,
    private val webhook: WebhookClient,
    private val pendingUpload: PendingIdStore
) {
    fun observeAll(): Flow<List<BusinessTransactionEntity>> = dao.observeAll()

    suspend fun getAll(): List<BusinessTransactionEntity> = dao.getAll()

    suspend fun findById(id: String): BusinessTransactionEntity? = dao.findById(id)

    suspend fun upsert(item: BusinessTransactionEntity): Boolean {
        val clean = sanitize(item)
        dao.upsert(clean)
        return pushToCloud(clean)
    }

    suspend fun delete(id: String) {
        dao.delete(id)
        pendingUpload.remove(id)
        if (webhook.isBusinessConfigured) {
            runCatching { webhook.deleteBusinessTx(id) }
        }
    }

    suspend fun clearLocal() {
        pendingUpload.resetForNewBackend()
        dao.deleteAll()
    }

    private fun sanitize(item: BusinessTransactionEntity): BusinessTransactionEntity {
        val type = BusinessTxType.fromCode(item.jenis)
        return item.copy(
            tanggal = com.catalyst.ai.util.sanitizeIsoDate(item.tanggal, todayIso()),
            jam = item.jam.trim(),
            jenis = type.code,
            kategori = item.kategori.trim().ifBlank { BusinessCategories.defaultFor(type) },
            deskripsi = item.deskripsi.trim(),
            pihak = item.pihak.trim(),
            jumlah = item.jumlah.coerceAtLeast(0.0),
            akunKas = item.akunKas.trim().ifBlank { BusinessCashAccounts.defaults.first() },
            sumber = item.sumber.trim().ifBlank { "manual" },
            updatedAt = System.currentTimeMillis()
        )
    }

    private suspend fun pushToCloud(item: BusinessTransactionEntity): Boolean {
        val ok = webhook.isBusinessConfigured &&
            runCatching { webhook.syncBusinessTx(item.toDto()) }.getOrDefault(false)
        if (ok) pendingUpload.remove(item.id) else pendingUpload.add(item.id)
        return ok
    }

    suspend fun pushPending(): Int {
        if (!webhook.isBusinessConfigured) return 0
        pendingUpload.seedOnce(dao.getAll().map { it.id })
        var pushed = 0
        for (id in pendingUpload.all()) {
            val local = dao.findById(id)
            if (local == null) {
                pendingUpload.remove(id)
            } else if (pushToCloud(local)) {
                pushed++
            }
        }
        return pushed
    }

    suspend fun pushAllLocalBatch(): Boolean {
        if (!webhook.isBusinessConfigured) return false
        val items = dao.getAll()
        if (items.isEmpty()) return true
        val ok = runCatching { webhook.syncBusinessBatch(items.map { it.toDto() }) }.getOrDefault(false)
        if (ok) pendingUpload.resetForNewBackend()
        return ok
    }

    suspend fun applyRemote(remote: List<BusinessTransactionDto>): Int {
        val valid = remote.map { it.copy(id = it.id.trim()) }
            .filter { it.id.isNotBlank() && it.jumlah > 0.0 }
        val remoteIds = valid.mapTo(HashSet()) { it.id }
        val stillPending = pendingUpload.all()
        dao.getAll()
            .filter { it.id !in remoteIds && it.id !in stillPending }
            .forEach { dao.delete(it.id) }
        var added = 0
        for (dto in valid) {
            val existing = dao.findById(dto.id)
            if (existing == null) {
                dao.upsert(dto.toEntity())
                added++
            } else {
                dao.upsert(dto.toEntity().copy(createdAt = existing.createdAt))
            }
        }
        return added
    }

    suspend fun pullFromCloud(): Int {
        if (!webhook.isBusinessConfigured) return 0
        pushPending()
        val remote = webhook.fetchBusinessTxs()
        return applyRemote(remote)
    }
}
