package com.catalyst.ai.data

import com.catalyst.ai.network.WebhookClient
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.Flow

class EnvelopeRepository(
    private val dao: EnvelopeDao,
    private val giftDao: ReceptionGiftDao,
    private val webhook: WebhookClient,
    private val pendingUpload: PendingIdStore,
    private val pendingGiftUpload: PendingIdStore
) {
    fun observeAll(): Flow<List<ReceptionEnvelopeEntity>> = dao.observeAll()

    fun observeGifts(): Flow<List<ReceptionGiftEntity>> = giftDao.observeAll()

    suspend fun findById(id: String): ReceptionEnvelopeEntity? = dao.findById(id)

    suspend fun upsert(item: ReceptionEnvelopeEntity): Boolean {
        val clean = sanitizeEnvelope(item)
        dao.upsert(clean)
        return pushToCloud(clean)
    }

    suspend fun upsertBatch(items: List<ReceptionEnvelopeEntity>): Boolean {
        if (items.isEmpty()) return true
        val cleanList = items.map { sanitizeEnvelope(it) }
        dao.upsertAll(cleanList)
        val ok = webhook.isEnvelopeConfigured &&
            runCatching { webhook.syncEnvelopesBatch(cleanList.map { it.toDto() }) }.getOrDefault(false)
        if (ok) {
            cleanList.forEach { pendingUpload.remove(it.id) }
        } else {
            cleanList.forEach { pendingUpload.add(it.id) }
        }
        return ok
    }

    suspend fun setReplied(id: String, replied: Boolean, linkedGiftId: String = ""): Boolean {
        val existing = dao.findById(id) ?: return false
        val updated = existing.copy(
            isReplied = replied,
            repliedAt = if (replied) existing.repliedAt.ifBlank { todayIso() } else "",
            linkedGiftId = if (replied) linkedGiftId.ifBlank { existing.linkedGiftId } else "",
            updatedAt = System.currentTimeMillis()
        )
        dao.upsert(updated)
        return pushToCloud(updated)
    }

    suspend fun delete(id: String) {
        dao.delete(id)
        pendingUpload.remove(id)
        if (webhook.isEnvelopeConfigured) {
            runCatching { webhook.deleteEnvelope(id) }
        }
    }

    suspend fun upsertGift(item: ReceptionGiftEntity): Boolean {
        val clean = sanitizeGift(item)
        giftDao.upsert(clean)
        val okGift = pushGiftToCloud(clean)
        // Jika pemberian kado ini membalas amplop masuk tertentu, otomatis tandai hijau di Amplop Masuk.
        val okEnv = if (clean.isReply && clean.linkedEnvelopeId.isNotBlank()) {
            setReplied(clean.linkedEnvelopeId, replied = true, linkedGiftId = clean.id)
        } else true
        return okGift && okEnv
    }

    suspend fun upsertGiftsBatch(items: List<ReceptionGiftEntity>): Boolean {
        if (items.isEmpty()) return true
        val cleanList = items.map { sanitizeGift(it) }
        giftDao.upsertAll(cleanList)
        val ok = webhook.isEnvelopeConfigured &&
            runCatching { webhook.syncGiftsBatch(cleanList.map { it.toDto() }) }.getOrDefault(false)
        if (ok) {
            cleanList.forEach { pendingGiftUpload.remove(it.id) }
        } else {
            cleanList.forEach { pendingGiftUpload.add(it.id) }
        }
        return ok
    }

    suspend fun deleteGift(id: String) {
        giftDao.delete(id)
        pendingGiftUpload.remove(id)
        if (webhook.isEnvelopeConfigured) {
            runCatching { webhook.deleteGift(id) }
        }
    }

    suspend fun clearLocal() {
        pendingUpload.resetForNewBackend()
        pendingGiftUpload.resetForNewBackend()
        dao.deleteAll()
        giftDao.deleteAll()
    }

    private fun sanitizeEnvelope(item: ReceptionEnvelopeEntity) = item.copy(
        personName = item.personName.trim(),
        address = item.address.trim(),
        catatan = item.catatan.trim(),
        repliedAt = if (item.isReplied) item.repliedAt.ifBlank { todayIso() } else "",
        updatedAt = System.currentTimeMillis()
    )

    private fun sanitizeGift(item: ReceptionGiftEntity) = item.copy(
        recipientName = item.recipientName.trim(),
        address = item.address.trim(),
        eventName = item.eventName.trim().ifBlank { "Pernikahan" },
        giftDetail = item.giftDetail.trim(),
        catatan = item.catatan.trim(),
        updatedAt = System.currentTimeMillis()
    )

    private suspend fun pushToCloud(item: ReceptionEnvelopeEntity): Boolean {
        val ok = webhook.isEnvelopeConfigured &&
            runCatching { webhook.syncEnvelope(item.toDto()) }.getOrDefault(false)
        if (ok) pendingUpload.remove(item.id) else pendingUpload.add(item.id)
        return ok
    }

    private suspend fun pushGiftToCloud(item: ReceptionGiftEntity): Boolean {
        val ok = webhook.isEnvelopeConfigured &&
            runCatching { webhook.syncGift(item.toDto()) }.getOrDefault(false)
        if (ok) pendingGiftUpload.remove(item.id) else pendingGiftUpload.add(item.id)
        return ok
    }

    suspend fun pushPending() {
        if (!webhook.isEnvelopeConfigured) return
        pendingUpload.seedOnce(dao.getAll().map { it.id })
        for (id in pendingUpload.all()) {
            val local = dao.findById(id)
            if (local == null) pendingUpload.remove(id) else pushToCloud(local)
        }
        pendingGiftUpload.seedOnce(giftDao.getAll().map { it.id })
        for (id in pendingGiftUpload.all()) {
            val local = giftDao.findById(id)
            if (local == null) pendingGiftUpload.remove(id) else pushGiftToCloud(local)
        }
    }

    suspend fun applyRemoteEnvelopes(remote: List<EnvelopeDto>): Int {
        val valid = remote.map { it.copy(id = it.id.trim(), personName = it.personName.trim()) }
            .filter { it.id.isNotBlank() && it.personName.isNotBlank() }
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

    suspend fun applyRemoteGifts(remoteGifts: List<GiftDto>): Int {
        val valid = remoteGifts.map { it.copy(id = it.id.trim(), recipientName = it.recipientName.trim()) }
            .filter { it.id.isNotBlank() && it.recipientName.isNotBlank() }
        val remoteGiftIds = valid.mapTo(HashSet()) { it.id }
        val pendingGifts = pendingGiftUpload.all()
        giftDao.getAll()
            .filter { it.id !in remoteGiftIds && it.id !in pendingGifts }
            .forEach { giftDao.delete(it.id) }
        var added = 0
        for (dto in valid) {
            val existing = giftDao.findById(dto.id)
            if (existing == null) {
                giftDao.upsert(dto.toEntity())
                added++
            } else {
                giftDao.upsert(dto.toEntity().copy(createdAt = existing.createdAt))
            }
        }
        return added
    }

    suspend fun pullFromCloud(): Int {
        if (!webhook.isEnvelopeConfigured) return 0
        pushPending()

        var added = 0
        var firstError: Throwable? = null
        val envRes = runCatching { webhook.fetchEnvelopes() }
        envRes.onSuccess { added += applyRemoteEnvelopes(it) }
            .onFailure { if (firstError == null) firstError = it }

        val giftRes = runCatching { webhook.fetchGifts() }
        giftRes.onSuccess { added += applyRemoteGifts(it) }
            .onFailure { if (firstError == null) firstError = it }

        if (envRes.isFailure && giftRes.isFailure) {
            firstError?.let { throw it }
        }
        return added
    }
}
