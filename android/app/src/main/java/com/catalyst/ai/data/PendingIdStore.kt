package com.catalyst.ai.data

import android.content.Context

/**
 * Menyimpan ID data yang belum berhasil terkirim ke cloud (persist di SharedPreferences).
 * Dipakai agar data yang dibuat saat offline tidak ikut terhapus ketika sinkronisasi
 * menghapus data yang sudah tidak ada di Sheet (mis. dihapus dari Dashboard Web).
 */
class PendingIdStore(context: Context, private val key: String) {
    private val prefs = context.getSharedPreferences("sync_pending_ids", Context.MODE_PRIVATE)

    @Synchronized
    fun all(): Set<String> = prefs.getStringSet(key, emptySet()).orEmpty().toSet()

    @Synchronized
    fun add(id: String) {
        prefs.edit().putStringSet(key, all() + id).apply()
    }

    @Synchronized
    fun remove(id: String) {
        prefs.edit().putStringSet(key, all() - id).apply()
    }

    @Synchronized
    fun clearAll() {
        prefs.edit().putStringSet(key, emptySet()).apply()
    }

    /** Hapus semua ID pending saat pindah/impor backend baru dan tandai sudah ter-seed agar baris baru tidak dianggap warisan lokal. */
    @Synchronized
    fun resetForNewBackend() {
        prefs.edit()
            .putStringSet(key, emptySet())
            .putBoolean("${key}_seeded", true)
            .apply()
    }

    /**
     * Sekali saja setelah update aplikasi: tandai semua ID lokal yang sudah ada sebagai pending,
     * supaya data lama yang mungkin belum pernah sampai ke cloud dikirim dulu, bukan dihapus.
     */
    @Synchronized
    fun seedOnce(existingIds: Collection<String>) {
        val seededKey = "${key}_seeded"
        if (prefs.getBoolean(seededKey, false)) return
        prefs.edit()
            .putStringSet(key, all() + existingIds)
            .putBoolean(seededKey, true)
            .apply()
    }
}
