package com.catalyst.ai.security

import com.catalyst.ai.data.SettingsRepository

/**
 * Lock session dengan grace period.
 *
 * Saat user membuka app dan masukkan PIN benar, panggil markUnlocked().
 * Saat MainActivity onPause/onStop, panggil markBackgrounded().
 * Saat MainActivity onResume, panggil shouldLock() untuk cek apakah perlu minta PIN lagi.
 *
 * Aturan:
 * - Kalau PIN tidak aktif → tidak pernah lock
 * - Kalau autoLockMinutes = 0 → lock setiap kembali ke foreground (paling ketat)
 * - Kalau autoLockMinutes > 0 → tunggu <durasi> menit setelah backgrounded baru lock
 */
class LockSession(private val settings: SettingsRepository) {
    @Volatile private var unlocked: Boolean = false
    @Volatile private var backgroundedAt: Long = 0L

    fun markUnlocked() {
        unlocked = true
        backgroundedAt = 0L
    }

    fun markBackgrounded() {
        if (unlocked) backgroundedAt = System.currentTimeMillis()
    }

    fun forceLock() {
        unlocked = false
        backgroundedAt = 0L
    }

    /** Dipanggil saat app kembali foreground / saat start. */
    fun shouldLock(): Boolean {
        val s = settings.get()
        if (!s.hasPin) return false
        if (!unlocked) return true

        val grace = s.autoLockMinutes
        if (grace <= 0) {
            // setiap kembali, lock
            unlocked = false
            return true
        }
        val bgAt = backgroundedAt
        if (bgAt == 0L) return false
        val elapsed = System.currentTimeMillis() - bgAt
        if (elapsed >= grace * 60_000L) {
            unlocked = false
            return true
        }
        return false
    }
}
