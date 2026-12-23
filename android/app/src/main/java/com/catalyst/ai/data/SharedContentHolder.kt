package com.catalyst.ai.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Penampung konten yang dibagikan dari aplikasi lain (mis. bukti transfer dari M-Banking / DANA)
 * melalui menu "Bagikan" Android. Diisi oleh MainActivity, dikonsumsi oleh layar Scan.
 */
object SharedContentHolder {

    sealed interface Payload {
        val sourceHint: String
        class Image(val bytes: ByteArray, override val sourceHint: String = "") : Payload
        data class Text(val text: String, override val sourceHint: String = "") : Payload
    }

    private val _pending = MutableStateFlow<Payload?>(null)
    val pending: StateFlow<Payload?> = _pending

    fun offer(payload: Payload) {
        _pending.value = payload
    }

    /** Ambil sekali pakai. */
    fun take(): Payload? {
        val p = _pending.value
        _pending.value = null
        return p
    }
}
