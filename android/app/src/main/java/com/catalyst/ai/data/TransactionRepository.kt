package com.catalyst.ai.data

import com.catalyst.ai.network.WebhookClient
import com.catalyst.ai.util.nowHHmm
import com.catalyst.ai.util.sanitizeIsoDate
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.util.UUID

class TransactionRepository(
    private val dao: TransactionDao,
    private val webhook: WebhookClient,
    private val photoStore: ReceiptPhotoStore? = null
) {
    /** Hook yang di-set oleh AppContainer; null kalau belum di-bind. */
    @Volatile var onAfterSave: (suspend (TransactionEntity) -> Unit)? = null
    @Volatile var onAfterDelete: (suspend (String) -> Unit)? = null
    /**
     * Hook notifikasi "pencatatan berhasil". Hanya dipanggil untuk transaksi BARU
     * (saveAndSync / transfer dengan announce = true), bukan edit, sync ulang, atau tarikan cloud.
     * Implementasinya tidak boleh memblokir (proses simpan menunggu hook ini selesai).
     */
    @Volatile var onRecorded: (suspend (RecordedEvent) -> Unit)? = null
    fun observeAll(): Flow<List<TransactionEntity>> = dao.observeAll()
    fun observeBalance(): Flow<Double> = dao.observeBalance()
    fun observeAccountBalances(): Flow<List<AccountBalance>> = dao.observeBalanceByAccount()

    suspend fun observeAccountBalancesSnapshot(): List<AccountBalance> =
        dao.observeBalanceByAccount().firstOrNull() ?: emptyList()

    suspend fun findById(id: String): TransactionEntity? = dao.findById(id)

    /** Snapshot saldo dari DB lokal (sumber kebenaran) untuk dikirim ke notif Telegram. */
    suspend fun balanceSnapshot(): BalanceSnapshot {
        val list = dao.observeBalanceByAccount().firstOrNull() ?: emptyList()
        val map = list.filter { it.akun.isNotBlank() }.associate { it.akun to it.saldo }
        val total = map.values.sum()
        return BalanceSnapshot(total = total, byAccount = map)
    }

    /**
     * @param notify kirim notif Telegram dari server.
     * @param announce tampilkan notifikasi lokal "pencatatan berhasil" di HP. Pemanggil yang
     *   membuat banyak transaksi sekaligus (transaksi berulang) mengirim false lalu memakai
     *   satu notifikasi ringkasan.
     */
    suspend fun saveLocal(tx: TransactionEntity): TransactionEntity {
        val cleanTx = tx.copy(tanggal = sanitizeIsoDate(tx.tanggal, todayIso()))
        dao.upsert(cleanTx)
        runCatching { onAfterSave?.invoke(cleanTx) }
        return cleanTx
    }

    /**
     * Jika transaksi punya foto lokal namun belum punya `receiptCloudId` dan mode Cloud aktif,
     * unggah foto terkompresi ke Google Drive (`Catalyst Struk/`) lalu simpan `fileId`-nya.
     * Jika gagal (mis. offline / izin Drive belum diaktifkan), foto lokal tetap aman dan tidak memblokir simpan transaksi.
     */
    private suspend fun maybeUploadReceiptToDrive(tx: TransactionEntity): TransactionEntity {
        if (!webhook.isConfigured) return tx
        if (tx.receiptCloudId.isNotBlank() || tx.receiptLocalPath.isBlank()) return tx
        val store = photoStore ?: return tx
        val base64 = runCatching { store.readAsBase64(tx.receiptLocalPath) }.getOrNull() ?: return tx
        val uploaded = runCatching {
            webhook.uploadReceiptPhoto(txId = tx.id, base64 = base64)
        }.getOrNull() ?: return tx
        if (!uploaded.ok || uploaded.fileId.isBlank()) return tx
        val updated = tx.copy(receiptCloudId = uploaded.fileId)
        dao.upsert(updated)
        return updated
    }

    /**
     * Pastikan foto struk tersedia di cache lokal HP. Jika hanya ada `receiptCloudId` (mis. setelah
     * ganti HP atau diunggah dari Web Dashboard), unduh dari Google Drive lalu cache lokal.
     */
    suspend fun ensureReceiptPhotoLocal(tx: TransactionEntity): String? {
        val store = photoStore ?: return null
        if (store.exists(tx.receiptLocalPath)) return tx.receiptLocalPath
        if (tx.receiptCloudId.isBlank() || !webhook.isConfigured) return null
        val resp = runCatching { webhook.getReceiptPhoto(tx.receiptCloudId) }.getOrNull() ?: return null
        if (!resp.ok || resp.base64.isBlank()) return null
        val cachedPath = store.saveBase64ToCache(resp.base64, tx.id) ?: return null
        dao.upsert(tx.copy(receiptLocalPath = cachedPath))
        return cachedPath
    }

    suspend fun syncSingle(
        tx: TransactionEntity,
        notify: Boolean = true,
        announce: Boolean = false
    ): Result<Unit> {
        if (!webhook.isConfigured) {
            if (announce) announceRecorded(RecordedEvent.Single(tx, SyncStatus.LOCAL))
            return Result.success(Unit)
        }
        val txWithPhoto = maybeUploadReceiptToDrive(tx)
        val snapshot = runCatching { balanceSnapshot() }.getOrNull()
        val res = runCatching {
            webhook.send(txWithPhoto.toDto(), balances = snapshot, notify = notify)
            dao.markSynced(txWithPhoto.id)
        }
        if (announce) {
            val sync = if (res.isSuccess) SyncStatus.SYNCED else SyncStatus.PENDING
            announceRecorded(RecordedEvent.Single(txWithPhoto, sync))
        }
        return res
    }

    suspend fun saveAndSync(
        tx: TransactionEntity,
        notify: Boolean = true,
        announce: Boolean = true
    ): Result<Unit> {
        val cleanTx = saveLocal(tx)
        return syncSingle(cleanTx, notify = notify, announce = announce)
    }

    private suspend fun announceRecorded(event: RecordedEvent) {
        runCatching { onRecorded?.invoke(event) }
    }

    suspend fun syncPending(): Int {
        if (!webhook.isConfigured) return 0
        var ok = 0
        val snapshot = runCatching { balanceSnapshot() }.getOrNull()
        for (tx in dao.getPendingSync()) {
            runCatching {
                val txWithPhoto = maybeUploadReceiptToDrive(tx)
                // Re-sync = catch-up, jangan kirim notif ulang (hindari notif ganda).
                webhook.send(txWithPhoto.toDto(), balances = snapshot, notify = false)
                dao.markSynced(txWithPhoto.id)
                ok++
            }
        }
        return ok
    }

    /**
     * Tarik semua transaksi dari Sheet, lalu merge ke Room.
     * Transaksi cloud disimpan dengan synced=true (karena memang sudah di sheet).
     * Transaksi lokal yang belum sync (synced=false) tidak ditimpa.
     * Transaksi lokal yang sudah tersinkron tapi tidak ada lagi di Sheet (mis. dihapus
     * dari Dashboard Web) ikut dihapus dari HP.
     */
    suspend fun pullFromCloud(): Int {
        if (!webhook.isConfigured) return 0
        // Dicatat sebelum fetch: transaksi yang dibuat selama fetch berjalan tidak boleh
        // dianggap "hilang dari Sheet" hanya karena belum ada di snapshot ini.
        val fetchStartedAt = System.currentTimeMillis()
        val remote = webhook.fetchAll()
        return applyRemote(remote, fetchStartedAt)
    }

    /** Merge snapshot transaksi dari cloud (dipakai pullFromCloud maupun dashboardData). */
    suspend fun applyRemote(remote: List<TransactionDto>, fetchStartedAt: Long = System.currentTimeMillis()): Int {
        var inserted = 0
        for (dto in remote) {
            if (dto.id.isBlank()) continue
            val existing = dao.findById(dto.id)
            if (existing == null) {
                dao.upsert(dto.toEntity(synced = true))
                inserted++
            } else if (existing.synced) {
                // refresh data dari cloud kalau lokalnya sudah sync (pertahankan cache foto lokal)
                val keepLocal = existing.receiptLocalPath.takeIf { it.isNotBlank() }.orEmpty()
                dao.upsert(
                    dto.toEntity(synced = true, localReceiptPath = keepLocal)
                        .copy(createdAt = existing.createdAt)
                )
            }
            // kalau existing.synced == false → skip, biarkan versi lokal yang akan di-push
        }
        removeDeletedRemotely(remote, fetchStartedAt)
        return inserted
    }

    /**
     * Hapus baris lokal yang sudah tersinkron tapi tidak ada lagi di Sheet.
     * Pengaman: baris pending (belum sync) tidak disentuh, baris yang dibuat setelah fetch
     * dimulai dilewati, dan kalau Sheet kosong total tidak ada yang dihapus (lebih aman
     * daripada mengosongkan HP karena respons yang tidak terduga).
     */
    private suspend fun removeDeletedRemotely(remote: List<TransactionDto>, fetchStartedAt: Long) {
        if (remote.isEmpty()) return
        val remoteIds = remote.mapTo(HashSet()) { it.id }
        dao.getAll()
            .filter { it.synced && it.createdAt < fetchStartedAt && it.id !in remoteIds }
            .forEach { dao.delete(it.id) }
    }

    suspend fun delete(id: String) = dao.delete(id)

    /** Hapus transaksi: hapus lokal + file foto lokal/Drive + push ke cloud (jika terhubung). */
    suspend fun deleteAndSync(id: String): Result<Unit> {
        val existing = dao.findById(id)
        dao.delete(id)
        if (existing != null) {
            photoStore?.deleteLocal(existing.receiptLocalPath)
            if (webhook.isConfigured && existing.receiptCloudId.isNotBlank()) {
                runCatching { webhook.deleteReceiptPhoto(existing.receiptCloudId) }
            }
        }
        if (!webhook.isConfigured) {
            runCatching { onAfterDelete?.invoke(id) }
            return Result.success(Unit)
        }
        val res = runCatching { webhook.delete(id); Unit }
        runCatching { onAfterDelete?.invoke(id) }
        return res
    }

    /** Update transaksi: update lokal + unggah foto jika baru + push ke cloud (jika terhubung). */
    suspend fun updateAndSync(tx: TransactionEntity): Result<Unit> {
        val previous = dao.findById(tx.id)
        if (previous != null && previous.receiptLocalPath.isNotBlank() && tx.receiptLocalPath.isBlank()) {
            photoStore?.deleteLocal(previous.receiptLocalPath)
        }
        if (previous != null && previous.receiptCloudId.isNotBlank() && tx.receiptCloudId.isBlank() && webhook.isConfigured) {
            runCatching { webhook.deleteReceiptPhoto(previous.receiptCloudId) }
        }
        val cleanTx = tx.copy(tanggal = sanitizeIsoDate(tx.tanggal, todayIso()))
        dao.upsert(cleanTx)
        if (!webhook.isConfigured) {
            runCatching { onAfterSave?.invoke(cleanTx) }
            return Result.success(Unit)
        }
        val txWithPhoto = maybeUploadReceiptToDrive(cleanTx)
        val res = runCatching {
            webhook.update(txWithPhoto.toDto())
            dao.markSynced(txWithPhoto.id)
        }
        runCatching { onAfterSave?.invoke(txWithPhoto) }
        return res
    }

    /** Hapus semua transaksi lokal. Dipakai saat user impor config baru. */
    suspend fun clearLocal() {
        dao.deleteAll()
    }

    /**
     * Simpan pasangan transfer (out + in) secara lokal tanpa blokir jaringan.
     * Dipakai oleh [transfer] maupun auto-capture tarik tunai MacroDroid.
     */
    suspend fun saveTransferLocal(
        fromAkun: String,
        toAkun: String,
        jumlah: Double,
        tanggal: String,
        deskripsi: String,
        jam: String = nowHHmm()
    ): Pair<TransactionEntity, TransactionEntity> {
        require(!fromAkun.equals(toAkun, ignoreCase = true)) { "Akun asal dan tujuan harus berbeda" }
        require(jumlah > 0) { "Jumlah harus > 0" }

        val cleanDate = sanitizeIsoDate(tanggal, todayIso())
        val outId = UUID.randomUUID().toString()
        val inId = UUID.randomUUID().toString()

        val out = TransactionEntity(
            id = outId,
            tanggal = cleanDate,
            jam = jam,
            tipe = "Pengeluaran",
            kategori = "Transfer",
            akun = fromAkun,
            merchant = "Transfer ke $toAkun",
            deskripsi = deskripsi,
            jumlah = jumlah,
            sumber = "transfer"
        )
        val incoming = TransactionEntity(
            id = inId,
            tanggal = cleanDate,
            jam = jam,
            tipe = "Pemasukan",
            kategori = "Transfer",
            akun = toAkun,
            merchant = "Transfer dari $fromAkun",
            deskripsi = deskripsi,
            jumlah = jumlah,
            sumber = "transfer"
        )
        dao.upsert(out)
        dao.upsert(incoming)
        runCatching { onAfterSave?.invoke(out) }
        return out to incoming
    }

    /**
     * Sinkronkan pasangan transfer yang sudah tersimpan lokal ke cloud + kirim pengumuman bila diminta.
     */
    suspend fun syncTransferPair(
        out: TransactionEntity,
        incoming: TransactionEntity,
        notify: Boolean = true,
        announce: Boolean = true
    ): Result<Unit> {
        fun event(sync: SyncStatus) = RecordedEvent.Transfer(
            fromAkun = out.akun,
            toAkun = incoming.akun,
            jumlah = out.jumlah,
            deskripsi = out.deskripsi,
            sync = sync
        )

        if (!webhook.isConfigured) {
            if (announce) announceRecorded(event(SyncStatus.LOCAL))
            return Result.success(Unit)
        }

        val snapshot = runCatching { balanceSnapshot() }.getOrNull()
        val res = runCatching {
            webhook.sendTransfer(
                TransferPayload(
                    fromAkun = out.akun,
                    toAkun = incoming.akun,
                    jumlah = out.jumlah,
                    tanggal = out.tanggal,
                    jam = out.jam,
                    deskripsi = out.deskripsi,
                    outId = out.id,
                    inId = incoming.id
                ),
                balances = snapshot,
                notify = notify
            )
            dao.markSynced(out.id)
            dao.markSynced(incoming.id)
        }
        if (announce) announceRecorded(event(if (res.isSuccess) SyncStatus.SYNCED else SyncStatus.PENDING))
        return res
    }

    /**
     * Transfer antar akun: simpan dua transaksi linked (out + in) lokal,
     * lalu push satu request transfer ke cloud yang akan menulis 2 baris Sheet (jika terhubung).
     */
    suspend fun transfer(
        fromAkun: String,
        toAkun: String,
        jumlah: Double,
        tanggal: String,
        deskripsi: String,
        jam: String = nowHHmm(),
        notify: Boolean = true,
        announce: Boolean = true
    ): Result<Unit> {
        val (out, incoming) = saveTransferLocal(
            fromAkun = fromAkun,
            toAkun = toAkun,
            jumlah = jumlah,
            tanggal = tanggal,
            deskripsi = deskripsi,
            jam = jam
        )
        return syncTransferPair(out, incoming, notify = notify, announce = announce)
    }
}
