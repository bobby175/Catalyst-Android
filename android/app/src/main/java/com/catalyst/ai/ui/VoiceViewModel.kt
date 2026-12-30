package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.ReceiptParseResult
import com.catalyst.ai.data.TransactionEntity
import com.catalyst.ai.data.TransactionRepository
import com.catalyst.ai.network.GeminiClient
import com.catalyst.ai.util.VoiceCategoryMatcher
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.nowHHmm
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class VoiceViewModel(
    private val gemini: GeminiClient,
    private val txRepo: TransactionRepository
) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    sealed interface VoiceState {
        data object Idle : VoiceState
        data class Listening(val partialText: String = "", val rmsDb: Float = 0f) : VoiceState
        data object RecordingAudio : VoiceState
        data class Processing(val label: String) : VoiceState
        data class Preview(
            val transcript: String,
            val parsedJson: String,
            val result: ReceiptParseResult,
            val usedGemini: Boolean
        ) : VoiceState
        data class Saved(val summary: String) : VoiceState
        data class Error(val message: String) : VoiceState
    }

    private val _state = MutableStateFlow<VoiceState>(VoiceState.Idle)
    val state: StateFlow<VoiceState> = _state

    private val _transcript = MutableStateFlow("")
    val transcript: StateFlow<String> = _transcript

    fun updateTranscript(text: String) {
        _transcript.value = text
    }

    fun startListeningUi() {
        _state.value = VoiceState.Listening(_transcript.value, 0f)
    }

    fun onPartialSpeech(partial: String, rmsDb: Float) {
        if (partial.isNotBlank()) _transcript.value = partial
        _state.value = VoiceState.Listening(_transcript.value, rmsDb)
    }

    fun onRmsChanged(rmsDb: Float) {
        val cur = _state.value
        if (cur is VoiceState.Listening) {
            _state.value = cur.copy(rmsDb = rmsDb)
        }
    }

    fun startRecordingAudioUi() {
        _state.value = VoiceState.RecordingAudio
    }

    fun onFinalSpeech(finalText: String) {
        val clean = finalText.trim().ifBlank { _transcript.value.trim() }
        if (clean.isBlank()) {
            _state.value = VoiceState.Error("Suara belum terdengar jelas. Coba ucapkan lagi atau ketik singkat.")
            return
        }
        _transcript.value = clean
        analyzeText(clean)
    }

    fun analyzeText(rawText: String = _transcript.value) {
        val clean = rawText.trim()
        if (clean.isBlank()) {
            _state.value = VoiceState.Error("Masukkan atau ucapkan catatan transaksi terlebih dahulu.")
            return
        }
        _transcript.value = clean
        _state.value = VoiceState.Processing("AI sedang memahami ucapanmu...")
        viewModelScope.launch {
            runCatching { gemini.parseVoiceCommand(clean) }
                .onSuccess { (rawRes, usedGemini) ->
                    val enriched = enrichResult(rawRes)
                    val payload = json.encodeToString(enriched)
                    _state.value = VoiceState.Preview(
                        transcript = clean,
                        parsedJson = payload,
                        result = enriched,
                        usedGemini = usedGemini
                    )
                }
                .onFailure { e ->
                    _state.value = VoiceState.Error(e.message ?: "Gagal menganalisis perintah suara")
                }
        }
    }

    fun analyzeAudio(audioBytes: ByteArray) {
        if (audioBytes.isEmpty()) {
            _state.value = VoiceState.Error("Rekaman audio kosong.")
            return
        }
        _state.value = VoiceState.Processing("Gemini AI sedang mendengarkan rekaman...")
        viewModelScope.launch {
            runCatching { gemini.parseVoiceAudio(audioBytes) }
                .onSuccess { rawRes ->
                    val enriched = enrichResult(rawRes)
                    val payload = json.encodeToString(enriched)
                    val shownText = enriched.deskripsi.ifBlank { enriched.merchant }
                    _transcript.value = shownText
                    _state.value = VoiceState.Preview(
                        transcript = shownText,
                        parsedJson = payload,
                        result = enriched,
                        usedGemini = true
                    )
                }
                .onFailure { e ->
                    _state.value = VoiceState.Error(e.message ?: "Gagal memproses rekaman audio")
                }
        }
    }

    fun saveDirectly(res: ReceiptParseResult) {
        if (res.total <= 0) {
            _state.value = VoiceState.Error("Nominal belum terdeteksi. Gunakan 'Edit Lengkap' untuk melengkapi nominal.")
            return
        }
        _state.value = VoiceState.Processing("Menyimpan transaksi...")
        viewModelScope.launch {
            val akun = res.akun.ifBlank { "Tunai" }
            if (VoiceCategoryMatcher.isCashWithdrawalResult(res) && !akun.equals("Tunai", ignoreCase = true)) {
                txRepo.transfer(
                    fromAkun = akun,
                    toAkun = "Tunai",
                    jumlah = res.total,
                    tanggal = res.tanggal.ifBlank { todayIso() },
                    deskripsi = res.deskripsi.trim().ifBlank { "Tarik tunai dari $akun" },
                    jam = nowHHmm()
                )
                _state.value = VoiceState.Saved("Tarik tunai ${formatRupiah(res.total)}: $akun → Tunai")
                return@launch
            }
            val tipe = if (res.tipe.equals("Pemasukan", true)) "Pemasukan" else "Pengeluaran"
            val tx = TransactionEntity(
                tanggal = res.tanggal.ifBlank { todayIso() },
                jam = nowHHmm(),
                tipe = tipe,
                kategori = res.kategori.ifBlank { "Lainnya" },
                akun = akun,
                merchant = res.merchant.trim().ifBlank { res.kategori.ifBlank { "Catat Suara" } },
                deskripsi = res.deskripsi.trim(),
                jumlah = res.total,
                sumber = "voice-ai"
            )
            txRepo.saveAndSync(tx)
            _state.value = VoiceState.Saved("$tipe ${formatRupiah(tx.jumlah)} masuk ke $akun")
        }
    }

    fun selectPreviewCategory(category: String) {
        val cur = _state.value as? VoiceState.Preview ?: return
        val clean = category.trim().ifBlank { "Lainnya" }
        val updated = cur.result.copy(kategori = clean)
        _state.value = cur.copy(
            result = updated,
            parsedJson = json.encodeToString(updated)
        )
    }

    fun setError(message: String) {
        _state.value = VoiceState.Error(message)
    }

    fun reset() {
        _state.value = VoiceState.Idle
    }

    private fun enrichResult(raw: ReceiptParseResult): ReceiptParseResult {
        val rawAiAccount = raw.akun.trim()
        val resolvedAkun = resolveWalletAccount(
            aiAkun = rawAiAccount,
            fallbackText = "${raw.merchant} ${raw.deskripsi}",
            defaultAccount = "Tunai"
        )
        val desc = if (
            resolvedAkun == "Lainnya" &&
            rawAiAccount.isNotBlank() &&
            !rawAiAccount.equals("Lainnya", true) &&
            !raw.deskripsi.contains(rawAiAccount, true)
        ) {
            listOf(raw.deskripsi.trim(), "Via $rawAiAccount").filter { it.isNotBlank() }.joinToString(" • ")
        } else {
            raw.deskripsi
        }
        return raw.copy(
            tanggal = raw.tanggal.ifBlank { todayIso() },
            kategori = raw.kategori.ifBlank { "Lainnya" },
            tipe = if (raw.tipe.equals("Pemasukan", true)) "Pemasukan" else "Pengeluaran",
            akun = resolvedAkun,
            deskripsi = desc
        )
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                VoiceViewModel(container.geminiClient, container.repository) as T
        }
    }
}
