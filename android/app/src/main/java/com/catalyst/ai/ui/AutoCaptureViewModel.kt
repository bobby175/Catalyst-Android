package com.catalyst.ai.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.CustomBlockRuleDto
import com.catalyst.ai.data.ScreenCaptureDao
import com.catalyst.ai.data.ScreenCaptureEntity
import com.catalyst.ai.data.TransactionEntity
import com.catalyst.ai.service.MacroDroidNotificationPayload
import com.catalyst.ai.service.MacroDroidParser
import com.catalyst.ai.service.MacroDroidProcessResult
import com.catalyst.ai.service.MacroDroidProcessor
import com.catalyst.ai.service.ScreenTextExtractor
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.nowHHmm
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class AutoCaptureUiState(
    val processingProof: Boolean = false,
    val statusMessage: String? = null,
    val statusIsError: Boolean = false,
    val recentScreenCaptures: List<ScreenCaptureEntity> = emptyList(),
    val screenCaptureCount: Int = 0,
    val pendingCount: Int = 0,
    val macroDroidEnabled: Boolean = false,
    val macroDroidAutoSave: Boolean = false,
    val macroDroidToken: String = "",
    val webhookUrl: String = "",
    val webhookSecret: String = "",
    val customBlockRules: List<CustomBlockRuleDto> = emptyList()
)

class AutoCaptureViewModel(
    private val app: Application,
    private val container: AppContainer,
    private val screenCaptureDao: ScreenCaptureDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(AutoCaptureUiState())
    val uiState: StateFlow<AutoCaptureUiState> = _uiState.asStateFlow()

    init {
        // Observasi log bukti transaksi & MacroDroid real-time
        viewModelScope.launch {
            screenCaptureDao.observeRecent(50).collect { captures ->
                _uiState.update {
                    it.copy(
                        recentScreenCaptures = captures,
                        screenCaptureCount = captures.size,
                        pendingCount = captures.count { item -> !item.autoSaved }
                    )
                }
            }
        }
        // Observasi pengaturan MacroDroid & Backend
        viewModelScope.launch {
            container.settingsRepository.settings.collect { s ->
                _uiState.update {
                    it.copy(
                        macroDroidEnabled = s.macroDroidEnabled,
                        macroDroidAutoSave = s.macroDroidAutoSave,
                        macroDroidToken = s.macroDroidToken,
                        webhookUrl = s.webhookUrl,
                        webhookSecret = s.webhookSecret,
                        customBlockRules = s.customBlockRules
                    )
                }
            }
        }
    }

    /**
     * Analisis gambar screenshot bukti transaksi (tanpa layanan aksesibilitas / overlay)
     * menggunakan Gemini Vision dan simpan otomatis ke database.
     */
    fun analyzeScreenshot(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(processingProof = true, statusMessage = null) }
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Tidak dapat membaca gambar screenshot")
                    val parsed = container.geminiClient.parseReceipt(bytes)
                    require(parsed.total > 0) { "Nominal transaksi tidak terdeteksi pada gambar" }

                    val resolvedAkun = resolveWalletAccount(
                        aiAkun = parsed.akun,
                        fallbackText = "${parsed.merchant} ${parsed.deskripsi}",
                        defaultAccount = "Lainnya"
                    )
                    val txId = UUID.randomUUID().toString()
                    val localPhoto = container.receiptPhotoStore.saveCompressedBytes(bytes, txId).orEmpty()
                    val tx = TransactionEntity(
                        id = txId,
                        tanggal = parsed.tanggal.ifBlank { todayIso() },
                        jam = nowHHmm(),
                        tipe = parsed.tipe.ifBlank { "Pengeluaran" },
                        kategori = parsed.kategori.ifBlank { "Lainnya" },
                        merchant = parsed.merchant.ifBlank { "Bukti Screenshot" },
                        deskripsi = parsed.deskripsi.ifBlank { "Impor dari screenshot bukti transaksi" },
                        jumlah = parsed.total,
                        sumber = "screenshot",
                        akun = resolvedAkun,
                        receiptLocalPath = localPhoto
                    )
                    container.repository.saveAndSync(tx, notify = true)
                    screenCaptureDao.insert(
                        ScreenCaptureEntity(
                            rawText = "${parsed.merchant} - ${parsed.deskripsi}",
                            parsedMerchant = tx.merchant,
                            parsedAmount = tx.jumlah,
                            parsedType = tx.tipe,
                            parsedKategori = tx.kategori,
                            parsedDeskripsi = tx.deskripsi,
                            appPackage = "screenshot",
                            autoSaved = true,
                            transactionId = txId,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                    tx
                }
            }
            _uiState.update {
                it.copy(
                    processingProof = false,
                    statusMessage = res.fold(
                        onSuccess = { tx -> "Tersimpan: ${tx.tipe} ${formatRupiah(tx.jumlah)} (${tx.merchant})" },
                        onFailure = { e -> "Gagal analisis gambar: ${e.message}" }
                    ),
                    statusIsError = res.isFailure
                )
            }
        }
    }

    /**
     * Analisis teks bukti transfer / mutasi dari clipboard tanpa perlu AccessibilityService.
     */
    fun analyzeProofText(rawText: String) {
        if (rawText.isBlank()) {
            _uiState.update {
                it.copy(statusMessage = "Teks kosong. Salin teks bukti transaksi terlebih dahulu.", statusIsError = true)
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(processingProof = true, statusMessage = null) }
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val regexRes = ScreenTextExtractor.parseFinancialText(rawText)
                    var parsedType = regexRes.type?.display ?: "Pengeluaran"
                    var parsedAmount = regexRes.amount ?: 0.0
                    var parsedMerchant = regexRes.merchant
                    var parsedKategori = regexRes.category

                    val geminiKey = container.settingsRepository.get().geminiKey
                    if (geminiKey.isNotBlank()) {
                        runCatching {
                            val prompt = """
                                Ekstrak informasi transaksi keuangan dari teks bukti berikut:
                                \"\"\"$rawText\"\"\"
                                Balas HANYA dengan format baris tunggal:
                                TIPE|JUMLAH|MERCHANT|KATEGORI
                                Contoh: Pengeluaran|50000|Indomaret|Belanja
                                Jika tidak ada transaksi keuangan, balas: NONE
                            """.trimIndent()
                            val aiResp = container.geminiClient.generateText(prompt).trim()
                            if (aiResp.isNotBlank() && !aiResp.startsWith("NONE") && aiResp.contains("|")) {
                                val parts = aiResp.split("|")
                                if (parts.size >= 4) {
                                    val t = parts[0].trim()
                                    val a = parts[1].replace(Regex("[^0-9.]"), "").toDoubleOrNull()
                                    if (a != null && a > 0) {
                                        parsedType = if (t.contains("Masuk", ignoreCase = true)) "Pemasukan" else "Pengeluaran"
                                        parsedAmount = a
                                        parsedMerchant = parts[2].trim()
                                        parsedKategori = parts[3].trim()
                                    }
                                }
                            }
                        }
                    }

                    require(parsedAmount > 0) { "Nominal uang tidak terdeteksi dari teks tersebut" }

                    val resolvedAkun = resolveWalletAccount(
                        aiAkun = null,
                        fallbackText = rawText,
                        defaultAccount = "Lainnya"
                    )
                    val txId = UUID.randomUUID().toString()
                    val tx = TransactionEntity(
                        id = txId,
                        tanggal = todayIso(),
                        jam = nowHHmm(),
                        tipe = parsedType,
                        kategori = parsedKategori.ifBlank { "Lainnya" },
                        merchant = parsedMerchant.ifBlank { "Bukti Teks" },
                        deskripsi = "Auto dari teks bukti transaksi",
                        jumlah = parsedAmount,
                        sumber = "proof_text",
                        akun = resolvedAkun
                    )
                    container.repository.saveAndSync(tx, notify = true)
                    screenCaptureDao.insert(
                        ScreenCaptureEntity(
                            rawText = rawText.take(500),
                            parsedMerchant = tx.merchant,
                            parsedAmount = tx.jumlah,
                            parsedType = tx.tipe,
                            parsedKategori = tx.kategori,
                            parsedDeskripsi = tx.deskripsi,
                            appPackage = "clipboard",
                            autoSaved = true,
                            transactionId = txId,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                    tx
                }
            }
            _uiState.update {
                it.copy(
                    processingProof = false,
                    statusMessage = res.fold(
                        onSuccess = { tx -> "Tersimpan: ${tx.tipe} ${formatRupiah(tx.jumlah)} (${tx.merchant})" },
                        onFailure = { e -> "Gagal: ${e.message}" }
                    ),
                    statusIsError = res.isFailure
                )
            }
        }
    }

    fun clearScreenCaptures() {
        viewModelScope.launch {
            screenCaptureDao.deleteAll()
        }
    }

    fun setMacroDroidEnabled(enabled: Boolean) {
        container.settingsRepository.setMacroDroidEnabled(enabled)
        _uiState.update {
            it.copy(
                statusMessage = if (enabled) {
                    "Penerima MacroDroid aktif. Token & panduannya siap disalin di bawah."
                } else {
                    "Penerima MacroDroid dimatikan."
                },
                statusIsError = false
            )
        }
    }

    fun setMacroDroidAutoSave(autoSave: Boolean) {
        container.settingsRepository.setMacroDroidAutoSave(autoSave)
        _uiState.update {
            it.copy(
                statusMessage = if (autoSave) {
                    "Mode Simpan Otomatis aktif: notifikasi transaksi langsung masuk saldo."
                } else {
                    "Mode Konfirmasi aktif: notifikasi ditampung dulu di daftar di bawah."
                },
                statusIsError = false
            )
        }
    }

    fun regenerateMacroDroidToken() {
        container.settingsRepository.regenerateMacroDroidToken()
        _uiState.update {
            it.copy(
                statusMessage = "Token MacroDroid diperbarui. Jangan lupa update ekstra 'token' di MacroDroid.",
                statusIsError = false
            )
        }
    }

    fun setMacroDroidToken(rawToken: String) {
        val ok = container.settingsRepository.setMacroDroidToken(rawToken)
        _uiState.update {
            it.copy(
                statusMessage = if (ok) {
                    "Token MacroDroid berhasil diperbarui dan langsung aktif."
                } else {
                    "Token minimal 6 karakter tanpa spasi."
                },
                statusIsError = !ok
            )
        }
    }

    fun confirmPendingCapture(capture: ScreenCaptureEntity) {
        if (capture.autoSaved || capture.parsedAmount <= 0.0) return
        viewModelScope.launch {
            _uiState.update { it.copy(processingProof = true, statusMessage = null) }
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val wallet = MacroDroidParser.extractWalletFromSourceMeta(capture.appPackage)
                        .ifBlank { "Lainnya" }
                    if (!wallet.equals("Lainnya", ignoreCase = true)) {
                        container.settingsRepository.addAccount(wallet)
                    }
                    val isCashTransfer = !wallet.equals("Tunai", ignoreCase = true) && (
                        capture.parsedMerchant.equals("Transfer ke Tunai", ignoreCase = true) ||
                            MacroDroidParser.isCashWithdrawalNotification(
                                "",
                                "${capture.parsedMerchant} ${capture.parsedDeskripsi} ${capture.rawText}"
                            )
                        )
                    if (isCashTransfer) {
                        container.settingsRepository.addAccount("Tunai")
                        val (outTx, inTx) = container.repository.saveTransferLocal(
                            fromAkun = wallet,
                            toAkun = "Tunai",
                            jumlah = capture.parsedAmount,
                            tanggal = todayIso(),
                            deskripsi = capture.parsedDeskripsi.ifBlank { "Tarik tunai dari $wallet" },
                            jam = nowHHmm()
                        )
                        container.repository.syncTransferPair(outTx, inTx, notify = true, announce = true)
                        screenCaptureDao.markSaved(capture.id, outTx.id)
                        outTx to true
                    } else {
                        val txId = UUID.randomUUID().toString()
                        val tx = TransactionEntity(
                            id = txId,
                            tanggal = todayIso(),
                            jam = nowHHmm(),
                            tipe = capture.parsedType.ifBlank { "Pengeluaran" },
                            kategori = capture.parsedKategori.ifBlank { "Lainnya" },
                            merchant = capture.parsedMerchant.ifBlank { "MacroDroid" },
                            deskripsi = capture.parsedDeskripsi.ifBlank { "Dikonfirmasi dari notifikasi MacroDroid" },
                            jumlah = capture.parsedAmount,
                            sumber = MacroDroidParser.SOURCE_TAG,
                            akun = wallet
                        )
                        container.repository.saveAndSync(tx, notify = true)
                        screenCaptureDao.markSaved(capture.id, txId)
                        tx to false
                    }
                }
            }
            _uiState.update {
                it.copy(
                    processingProof = false,
                    statusMessage = res.fold(
                        onSuccess = { (tx, isCashTransfer) ->
                            if (isCashTransfer) {
                                "Transfer tarik tunai tersimpan: ${tx.akun} → Tunai (${formatRupiah(tx.jumlah)})"
                            } else {
                                "Tersimpan ke ${tx.akun}: ${tx.tipe} ${formatRupiah(tx.jumlah)}"
                            }
                        },
                        onFailure = { e -> "Gagal menyimpan: ${e.message}" }
                    ),
                    statusIsError = res.isFailure
                )
            }
        }
    }

    fun dismissCapture(captureId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { screenCaptureDao.deleteById(captureId) }
        }
    }

    fun addCustomBlockRule(
        pattern: String,
        appFilter: String = "",
        deleteTxId: String? = null,
        deleteCaptureId: String? = null
    ) {
        viewModelScope.launch {
            val saved = container.settingsRepository.addCustomBlockRule(pattern, appFilter)
            if (saved == null) {
                _uiState.update {
                    it.copy(
                        statusMessage = "Pola blokir minimal 2 karakter.",
                        statusIsError = true
                    )
                }
                return@launch
            }
            var txDeleted = false
            withContext(Dispatchers.IO) {
                if (!deleteTxId.isNullOrBlank()) {
                    runCatching {
                        container.repository.delete(deleteTxId)
                        txDeleted = true
                    }
                }
                if (!deleteCaptureId.isNullOrBlank()) {
                    runCatching { screenCaptureDao.deleteById(deleteCaptureId) }
                }
            }
            val scopeLabel = if (saved.appFilter.isBlank()) "semua app" else saved.appFilter
            _uiState.update {
                it.copy(
                    statusMessage = buildString {
                        append("Filter blokir aktif: \"${saved.pattern}\" ($scopeLabel)")
                        if (txDeleted) append(" · transaksi terkait ikut dihapus")
                    },
                    statusIsError = false
                )
            }
        }
    }

    fun removeCustomBlockRule(id: String) {
        container.settingsRepository.removeCustomBlockRule(id)
        _uiState.update {
            it.copy(statusMessage = "Aturan blokir dihapus.", statusIsError = false)
        }
    }

    fun testNotificationBlock(appName: String, rawText: String): Pair<Boolean, String> {
        val cleanText = rawText.trim()
        if (cleanText.isBlank()) return false to "Masukkan teks notifikasi untuk diuji."
        val payload = MacroDroidNotificationPayload(
            appName = appName.trim(),
            title = "",
            text = cleanText
        )
        val rules = container.settingsRepository.get().customBlockRules
        MacroDroidParser.matchesCustomBlockRule(payload, rules)?.let { matched ->
            val scope = if (matched.appFilter.isBlank()) "semua app" else matched.appFilter
            return true to "TERBLOKIR oleh filter mandiri: \"${matched.pattern}\" ($scope)"
        }
        if (MacroDroidParser.isIgnoredNotification("", cleanText, "")) {
            return true to "TERBLOKIR otomatis oleh filter anti-iklan bawaan Catalyst."
        }
        val parsed = MacroDroidParser.parseLocally(payload)
        return if (parsed == null) {
            true to "DIABAIKAN (tidak terdeteksi sebagai transaksi keuangan selesai)."
        } else if (parsed.isCashWithdrawal) {
            false to "LOLOS filter → akan dicatat sebagai Transfer Tarik Tunai ${formatRupiah(parsed.amount)} (${parsed.wallet} → Tunai)."
        } else {
            false to "LOLOS filter → akan dicatat sebagai ${parsed.type.display} ${formatRupiah(parsed.amount)} (${parsed.wallet})."
        }
    }

    fun simulateMacroDroidTest() {
        viewModelScope.launch {
            _uiState.update { it.copy(processingProof = true, statusMessage = null) }
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    MacroDroidProcessor.process(
                        container = container,
                        payload = MacroDroidNotificationPayload(
                            appName = "DANA",
                            appPackage = "id.dana",
                            title = "Simulasi QRIS Berhasil",
                            text = "Kamu berhasil membayar Rp 25.000 di Kopi Kenangan menggunakan saldo DANA."
                        )
                    )
                }
            }
            _uiState.update {
                it.copy(
                    processingProof = false,
                    statusMessage = res.fold(
                        onSuccess = { out ->
                            when (out) {
                                is MacroDroidProcessResult.Saved ->
                                    "Simulasi tersimpan otomatis ke ${out.tx.akun}: ${formatRupiah(out.tx.jumlah)}"
                                is MacroDroidProcessResult.PendingReview ->
                                    "Simulasi masuk antrean konfirmasi (${out.capture.parsedMerchant} · ${formatRupiah(out.capture.parsedAmount)})."
                                is MacroDroidProcessResult.Ignored ->
                                    "Simulasi diabaikan: ${out.reason}"
                            }
                        },
                        onFailure = { e -> "Simulasi gagal: ${e.message}" }
                    ),
                    statusIsError = res.isFailure
                )
            }
        }
    }

    companion object {
        fun factory(container: AppContainer, app: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AutoCaptureViewModel(
                    app = app,
                    container = container,
                    screenCaptureDao = container.screenCaptureDao
                )
            }
        }
    }
}
