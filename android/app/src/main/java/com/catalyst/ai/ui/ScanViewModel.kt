package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.ReceiptParseResult
import com.catalyst.ai.network.GeminiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ScanViewModel(
    private val gemini: GeminiClient
) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    sealed interface ScanState {
        data object Idle : ScanState
        data object Processing : ScanState
        data class Error(val message: String) : ScanState
        data class Success(val parsedJson: String, val result: ReceiptParseResult) : ScanState
    }

    private val _state = MutableStateFlow<ScanState>(ScanState.Idle)
    val state: StateFlow<ScanState> = _state

    fun process(imageBytes: ByteArray, sourceHint: String = "") {
        _state.value = ScanState.Processing
        viewModelScope.launch {
            runCatching { gemini.parseReceipt(imageBytes) }
                .onSuccess { rawRes ->
                    val res = enrichWithDetectedAccount(rawRes, sourceHint)
                    val payload = json.encodeToString(res)
                    // Simpan foto untuk dikirim ke Telegram setelah user konfirmasi simpan
                    com.catalyst.ai.data.ScanCache.put(imageBytes)
                    _state.value = ScanState.Success(payload, res)
                }
                .onFailure { e ->
                    com.catalyst.ai.data.ScanCache.clear()
                    _state.value = ScanState.Error(e.message ?: "Gagal memproses bukti transaksi / struk")
                }
        }
    }

    fun processText(rawText: String, sourceHint: String = "") {
        _state.value = ScanState.Processing
        viewModelScope.launch {
            runCatching { gemini.parseReceiptText(rawText) }
                .onSuccess { rawRes ->
                    val res = enrichWithDetectedAccount(rawRes, sourceHint)
                    val payload = json.encodeToString(res)
                    com.catalyst.ai.data.ScanCache.clear()
                    _state.value = ScanState.Success(payload, res)
                }
                .onFailure { e ->
                    com.catalyst.ai.data.ScanCache.clear()
                    _state.value = ScanState.Error(e.message ?: "Gagal memproses teks bukti transfer")
                }
        }
    }

    /**
     * Resolusi akun/dompet otomatis:
     * - Jika aplikasi pengirim atau hasil AI mendeteksi DANA, BCA, Mandiri, BRI, BNI, GoPay, OVO, ShopeePay -> pilih dompet tersebut.
     * - Jika hasil AI mendeteksi nama bank/e-wallet lain yang tidak tersedia di daftar dompet -> otomatis pilih "Lainnya".
     */
    private fun enrichWithDetectedAccount(res: ReceiptParseResult, sourceHint: String): ReceiptParseResult {
        val rawAiAccount = res.akun.trim()
        val resolvedAccount = resolveWalletAccount(
            aiAkun = rawAiAccount,
            sourceAppHint = sourceHint,
            fallbackText = "${res.merchant} ${res.deskripsi}",
            defaultAccount = if (sourceHint.isNotBlank()) "Lainnya" else ""
        )
        // Jika bank asli terdeteksi (mis. SeaBank / Jago / BSI) namun masuk ke dompet "Lainnya",
        // tambahkan info nama bank di deskripsi jika belum tertulis.
        val updatedDeskripsi = if (
            resolvedAccount == "Lainnya" &&
            rawAiAccount.isNotBlank() &&
            !rawAiAccount.equals("Lainnya", ignoreCase = true) &&
            !res.deskripsi.contains(rawAiAccount, ignoreCase = true)
        ) {
            listOf(res.deskripsi.trim(), "Via $rawAiAccount").filter { it.isNotBlank() }.joinToString(" • ")
        } else {
            res.deskripsi
        }
        return res.copy(
            akun = resolvedAccount,
            deskripsi = updatedDeskripsi
        )
    }

    fun reset() {
        // Catatan: jangan clear ScanCache di sini — kalau success, AddEdit perlu
        // foto-nya saat user tap Simpan. Cache akan di-take() di AddEdit.save().
        _state.value = ScanState.Idle
    }

    fun resetAndClearPhoto() {
        com.catalyst.ai.data.ScanCache.clear()
        _state.value = ScanState.Idle
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ScanViewModel(container.geminiClient) as T
        }
    }
}
