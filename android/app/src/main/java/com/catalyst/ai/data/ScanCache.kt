package com.catalyst.ai.data

/**
 * Cache singleton untuk bytes JPEG hasil scan struk terakhir.
 * Diset oleh ScanViewModel saat parse sukses, di-consume oleh AddEditViewModel
 * saat user simpan transaksi (untuk dikirim ke Telegram sebagai bukti).
 *
 * Konsumsi sekali pakai: setelah .take(), buffer dibersihkan.
 */
object ScanCache {
    @Volatile private var bytes: ByteArray? = null

    fun put(b: ByteArray) {
        bytes = b
    }

    fun peek(): ByteArray? = bytes

    fun take(): ByteArray? {
        val b = bytes
        bytes = null
        return b
    }

    fun clear() {
        bytes = null
    }
}
