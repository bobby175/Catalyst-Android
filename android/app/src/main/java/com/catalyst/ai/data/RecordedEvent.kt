package com.catalyst.ai.data

/** Status penyimpanan transaksi saat notifikasi "pencatatan berhasil" dibuat. */
enum class SyncStatus {
    /** Mode database lokal (tanpa backend). */
    LOCAL,
    /** Sudah terkirim ke Google Sheet. */
    SYNCED,
    /** Backend terhubung tapi kirim gagal; akan dicoba lagi saat sinkron. */
    PENDING
}

/** Transaksi BARU yang berhasil dicatat (bukan edit, bukan tarikan dari cloud). */
sealed interface RecordedEvent {
    val sync: SyncStatus

    data class Single(
        val tx: TransactionEntity,
        override val sync: SyncStatus
    ) : RecordedEvent

    data class Transfer(
        val fromAkun: String,
        val toAkun: String,
        val jumlah: Double,
        val deskripsi: String,
        override val sync: SyncStatus
    ) : RecordedEvent
}

/**
 * Ringkasan transaksi yang dibuat otomatis di latar belakang (transaksi berulang & auto-tabung),
 * supaya cukup satu notifikasi gabungan, bukan satu notifikasi per transaksi.
 */
data class AutoRecordSummary(
    val count: Int = 0,
    val income: Double = 0.0,
    val expense: Double = 0.0,
    /** Total yang dipindah ke akun tabungan goal (auto-tabung). */
    val saved: Double = 0.0
) {
    val isEmpty: Boolean get() = count == 0

    operator fun plus(other: AutoRecordSummary) = AutoRecordSummary(
        count = count + other.count,
        income = income + other.income,
        expense = expense + other.expense,
        saved = saved + other.saved
    )
}
