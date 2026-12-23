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
    private val webhook: WebhookClient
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

    suspend fun syncSingle(
        tx: TransactionEntity,
        notify: Boolean = true,
        announce: Boolean = false
    ): Result<Unit> {
        if (!webhook.isConfigured) {
            if (announce) announceRecorded(RecordedEvent.Single(tx, SyncStatus.LOCAL))
            return Result.success(Unit)
        }
        val snapshot = runCatching { balanceSnapshot() }.getOrNull()
        val res = runCatching {
            webhook.send(tx.toDto(), balances = snapshot, notify = notify)
            dao.markSynced(tx.id)
        }
        if (announce) {
            val sync = if (res.isSuccess) SyncStatus.SYNCED else SyncStatus.PENDING
            announceRecorded(RecordedEvent.Single(tx, sync))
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
                // Re-sync = catch-up, jangan kirim notif ulang (hindari notif ganda).
                webhook.send(tx.toDto(), balances = snapshot, notify = false)
                dao.markSynced(tx.id)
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
                // refresh data dari cloud kalau lokalnya sudah sync
                dao.upsert(dto.toEntity(synced = true).copy(createdAt = existing.createdAt))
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

    /** Hapus transaksi: hapus lokal + push ke cloud (jika terhubung). */
    suspend fun deleteAndSync(id: String): Result<Unit> {
        dao.delete(id)
        if (!webhook.isConfigured) {
            runCatching { onAfterDelete?.invoke(id) }
            return Result.success(Unit)
        }
        val res = runCatching { webhook.delete(id); Unit }
        runCatching { onAfterDelete?.invoke(id) }
        return res
    }

    /** Update transaksi: update lokal + push ke cloud (jika terhubung). */
    suspend fun updateAndSync(tx: TransactionEntity): Result<Unit> {
        val cleanTx = tx.copy(tanggal = sanitizeIsoDate(tx.tanggal, todayIso()))
        dao.upsert(cleanTx)
        if (!webhook.isConfigured) {
            runCatching { onAfterSave?.invoke(cleanTx) }
            return Result.success(Unit)
        }
        val res = runCatching {
            webhook.update(cleanTx.toDto())
            dao.markSynced(cleanTx.id)
        }
        runCatching { onAfterSave?.invoke(cleanTx) }
        return res
    }

    /** Hapus semua transaksi lokal. Dipakai saat user impor config baru. */
    suspend fun clearLocal() {
        dao.deleteAll()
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
        require(fromAkun != toAkun) { "Akun asal dan tujuan harus berbeda" }
        require(jumlah > 0) { "Jumlah harus > 0" }

        val outId = UUID.randomUUID().toString()
        val inId  = UUID.randomUUID().toString()

        val out = TransactionEntity(
            id = outId,
            tanggal = tanggal,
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
            tanggal = tanggal,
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

        fun event(sync: SyncStatus) = RecordedEvent.Transfer(
            fromAkun = fromAkun,
            toAkun = toAkun,
            jumlah = jumlah,
            deskripsi = deskripsi,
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
                    fromAkun = fromAkun,
                    toAkun = toAkun,
                    jumlah = jumlah,
                    tanggal = tanggal,
                    jam = jam,
                    deskripsi = deskripsi,
                    outId = outId,
                    inId = inId
                ),
                balances = snapshot,
                notify = notify
            )
            dao.markSynced(outId)
            dao.markSynced(inId)
        }
        if (announce) announceRecorded(event(if (res.isSuccess) SyncStatus.SYNCED else SyncStatus.PENDING))
        return res
    }
}
