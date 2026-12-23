package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.ReceiptParseResult
import com.catalyst.ai.data.TransactionEntity
import com.catalyst.ai.data.TransactionRepository
import com.catalyst.ai.data.TransactionType
import com.catalyst.ai.util.nowHHmm
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

class AddEditViewModel(
    private val repo: TransactionRepository,
    private val telegram: com.catalyst.ai.network.TelegramClient,
    private val suggester: com.catalyst.ai.data.MerchantSuggester,
    private val exchangeRateClient: com.catalyst.ai.network.ExchangeRateClient,
    private val source: String,
    prefill: String,
    private val editId: String?,
    initialAkun: String? = null
) : ViewModel() {

    enum class Currency { IDR, USD }

    data class FormState(
        val tanggal: String = todayIso(),
        val jam: String = nowHHmm(),
        val tipe: TransactionType = TransactionType.PENGELUARAN,
        val kategori: String = "Lainnya",
        val kategoriUserEdited: Boolean = false,
        val akun: String = "Tunai",
        val merchant: String = "",
        val deskripsi: String = "",
        val jumlahText: String = "",
        val currency: Currency = Currency.IDR,
        val usdToIdrRate: Double? = null,
        val exchangeRateDate: String = "",
        val exchangeRateLoading: Boolean = false,
        val exchangeRateError: String? = null,
        val saving: Boolean = false,
        val deleting: Boolean = false,
        val error: String? = null,
        val saved: Boolean = false,
        val syncWarning: String? = null,
        val isEdit: Boolean = false,
        val originalId: String? = null,
        val originalCreatedAt: Long = System.currentTimeMillis(),
        val originalJumlah: Double = 0.0,
        val originalTipe: TransactionType = TransactionType.PENGELUARAN,
        val originalAkun: String = ""
    )

    private val json = Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow(FormState(isEdit = editId != null, originalId = editId))
    val state: StateFlow<FormState> = _state

    /** Saldo per akun (real-time), untuk menampilkan sisa saldo & validasi pengeluaran. */
    val balances: StateFlow<List<com.catalyst.ai.data.AccountBalance>> =
        repo.observeAccountBalances()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Saldo akun yang sedang dipilih di form. */
    val selectedBalance: StateFlow<Double> =
        combine(balances, _state) { list, s ->
            list.firstOrNull { it.akun.equals(s.akun, true) }?.saldo ?: 0.0
        }.stateIn(viewModelScope, SharingStarted.Eagerly, 0.0)

    init {
        refreshExchangeRate()

        if (editId != null) {
            // Mode edit: load dari Room
            viewModelScope.launch {
                val existing = repo.findById(editId)
                if (existing != null) {
                    _state.value = _state.value.copy(
                        tanggal = existing.tanggal,
                        jam = existing.jam.ifBlank { nowHHmm() },
                        tipe = TransactionType.fromDisplay(existing.tipe),
                        kategori = existing.kategori.ifBlank { "Lainnya" },
                        akun = existing.akun.ifBlank { "Tunai" },
                        merchant = existing.merchant,
                        deskripsi = existing.deskripsi,
                        jumlahText = existing.jumlah.toLong().toString(),
                        originalCreatedAt = existing.createdAt,
                        originalJumlah = existing.jumlah,
                        originalTipe = TransactionType.fromDisplay(existing.tipe),
                        originalAkun = existing.akun.ifBlank { "Tunai" }
                    )
                }
            }
        } else if (prefill.isNotBlank()) {
            runCatching { json.decodeFromString<ReceiptParseResult>(prefill) }
                .getOrNull()?.let { r ->
                    _state.value = _state.value.copy(
                        tanggal = r.tanggal.ifBlank { todayIso() }, tipe = if (r.tipe.isNotBlank()) TransactionType.fromDisplay(r.tipe) else _state.value.tipe, akun = resolveWalletAccount(aiAkun = r.akun, fallbackText = "${r.merchant} ${r.deskripsi}", defaultAccount = _state.value.akun),
                        kategori = r.kategori.ifBlank { "Lainnya" },
                        merchant = r.merchant,
                        deskripsi = r.deskripsi,
                        jumlahText = if (r.total > 0) r.total.toLong().toString() else ""
                    )
                }
        } else if (!initialAkun.isNullOrBlank()) {
            val matched = canonicalAccountName(initialAkun).ifBlank { initialAkun }
            _state.value = _state.value.copy(akun = matched)
        }
    }

    fun update(transform: (FormState) -> FormState) {
        val before = _state.value
        val after = transform(before)
        _state.value = after

        // Auto-suggest kategori dari history merchant
        // Hanya kalau user belum mengubah kategori secara manual (masih default "Lainnya"
        // atau hasil prefill scan), dan merchant berubah signifikan
        if (after.merchant != before.merchant && after.merchant.length >= 3 && !after.kategoriUserEdited) {
            viewModelScope.launch {
                kotlinx.coroutines.delay(350)
                if (_state.value.merchant == after.merchant && !_state.value.kategoriUserEdited) {
                    val suggestion = suggester.suggestCategory(after.merchant)
                    if (suggestion != null && suggestion != _state.value.kategori) {
                        _state.value = _state.value.copy(kategori = suggestion)
                    }
                }
            }
        }
    }

    /** Dipanggil saat user secara eksplisit pilih kategori dari row chip. */
    fun setKategori(kategori: String) {
        _state.value = _state.value.copy(kategori = kategori, kategoriUserEdited = true)
    }

    fun setCurrency(currency: Currency) {
        val before = _state.value
        if (before.currency == currency) return
        val rate = before.usdToIdrRate
        val amount = before.inputAmount()
        val convertedText = if (rate != null && amount != null) {
            when {
                before.currency == Currency.IDR && currency == Currency.USD ->
                    formatUsdInput(amount / rate)
                before.currency == Currency.USD && currency == Currency.IDR ->
                    (amount * rate).toLong().toString()
                else -> before.jumlahText
            }
        } else {
            before.jumlahText
        }
        _state.value = before.copy(currency = currency, jumlahText = convertedText, error = null)
        if (currency == Currency.USD && _state.value.usdToIdrRate == null) {
            refreshExchangeRate()
        }
    }

    fun refreshExchangeRate() {
        if (_state.value.exchangeRateLoading) return
        _state.value = _state.value.copy(exchangeRateLoading = true, exchangeRateError = null)
        viewModelScope.launch {
            val result = runCatching { exchangeRateClient.fetchUsdToIdr() }
            _state.value = _state.value.copy(
                usdToIdrRate = result.getOrNull()?.usdToIdr ?: _state.value.usdToIdrRate,
                exchangeRateDate = result.getOrNull()?.date ?: _state.value.exchangeRateDate,
                exchangeRateLoading = false,
                exchangeRateError = result.exceptionOrNull()?.message
            )
        }
    }

    /**
     * Saat edit, jumlah pengeluaran lama (di akun yang sama) sudah ikut memotong saldo.
     * Kembalikan nilainya agar perhitungan "saldo tersedia" adil.
     */
    private fun originalExpenseAmount(s: FormState): Double {
        if (!s.isEdit) return 0.0
        if (s.originalTipe != TransactionType.PENGELUARAN) return 0.0
        if (!s.originalAkun.equals(s.akun, true)) return 0.0
        return s.originalJumlah
    }

    fun save() {
        val s = _state.value
        val inputAmount = s.inputAmount()
        if (inputAmount == null || inputAmount <= 0) {
            _state.value = s.copy(error = "Jumlah harus lebih dari 0")
            return
        }
        if (s.currency == Currency.USD && s.usdToIdrRate == null) {
            _state.value = s.copy(error = "Kurs USD ke IDR belum tersedia. Coba refresh kurs atau pakai IDR.")
            refreshExchangeRate()
            return
        }
        val jumlah = s.jumlahIdr()
        if (jumlah == null || jumlah <= 0) {
            _state.value = s.copy(error = "Jumlah harus lebih dari 0")
            return
        }

        // Validasi saldo: pengeluaran tidak boleh melebihi saldo akun.
        if (s.tipe == TransactionType.PENGELUARAN) {
            val current = balances.value.firstOrNull { it.akun.equals(s.akun, true) }?.saldo ?: 0.0
            // Saat edit, transaksi lama sudah mengurangi saldo; kembalikan dulu agar adil.
            val available = if (s.isEdit) current + originalExpenseAmount(s) else current
            if (available <= 0.0) {
                _state.value = s.copy(error = "Saldo ${s.akun} kosong, tidak bisa menambah pengeluaran.")
                return
            }
            if (jumlah > available) {
                _state.value = s.copy(
                    error = "Saldo ${s.akun} tidak cukup. Sisa: " +
                        "Rp " + "%,d".format(available.toLong()).replace(",", ".")
                )
                return
            }
        }

        val tx = TransactionEntity(
            id = s.originalId ?: java.util.UUID.randomUUID().toString(),
            tanggal = s.tanggal,
            jam = s.jam.ifBlank { nowHHmm() },
            tipe = s.tipe.display,
            kategori = s.kategori.ifBlank { "Lainnya" },
            akun = s.akun.ifBlank { "Tunai" },
            merchant = s.merchant.trim(),
            deskripsi = s.deskripsi.trim(),
            jumlah = jumlah,
            sumber = source,
            createdAt = s.originalCreatedAt
        )
        _state.value = s.copy(saving = true, error = null)
        viewModelScope.launch {
            // Untuk scan: jangan kirim notif teks dari server — cukup foto struk (1x) dgn caption lengkap.
            val isNewScan = !s.isEdit && source == "scan"
            val result = when {
                s.isEdit -> repo.updateAndSync(tx)
                isNewScan -> repo.saveAndSync(tx, notify = false)
                else -> repo.saveAndSync(tx)
            }

            // Forward foto struk hanya kalau ini scan baru (bukan edit)
            if (isNewScan) {
                val photo = com.catalyst.ai.data.ScanCache.take()
                if (photo != null) {
                    val snapshot = runCatching { repo.balanceSnapshot() }.getOrNull()
                    val caption = buildPhotoCaption(tx, snapshot)
                    runCatching { telegram.sendPhoto(photo, caption) }
                }
            }

            _state.value = _state.value.copy(
                saving = false,
                saved = true,
                syncWarning = result.exceptionOrNull()
                    ?.let { "Tersimpan offline. Sync gagal: ${it.message}" }
            )
        }
    }

    fun delete() {
        val id = _state.value.originalId ?: return
        _state.value = _state.value.copy(deleting = true, error = null)
        viewModelScope.launch {
            val result = repo.deleteAndSync(id)
            _state.value = _state.value.copy(
                deleting = false,
                saved = true,
                syncWarning = result.exceptionOrNull()?.let {
                    "Terhapus lokal. Sync gagal: ${it.message}"
                }
            )
        }
    }

    private fun buildPhotoCaption(tx: TransactionEntity, balances: com.catalyst.ai.data.BalanceSnapshot? = null): String {
        val tanda = if (tx.tipe.equals("Pemasukan", true)) "+" else "-"
        val emoji = if (tx.tipe.equals("Pemasukan", true)) "🟢" else "🔴"
        val rupiah = "Rp " + tx.jumlah.toLong().let {
            "%,d".format(it).replace(",", ".")
        }
        val lines = mutableListOf(
            "$emoji *Bukti Struk*",
            "",
            "*Tanggal:* ${tx.tanggal} ${tx.jam}",
            "*Kategori:* ${tx.kategori}",
            "*Akun:* ${tx.akun}",
            "*Merchant:* ${tx.merchant.ifBlank { "-" }}",
            "*Jumlah:* $tanda $rupiah"
        )
        if (tx.deskripsi.isNotBlank()) lines += "*Catatan:* ${tx.deskripsi}"

        if (balances != null) {
            fun fmt(v: Double) = "Rp " + "%,d".format(v.toLong()).replace(",", ".")
            lines += ""
            lines += "💰 *Total Aset:* ${fmt(balances.total)}"
            val akunSaldo = balances.byAccount[tx.akun]
            if (akunSaldo != null) lines += "🏷 Sisa ${tx.akun}: ${fmt(akunSaldo)}"

            val others = balances.byAccount
                .filterKeys { !it.equals(tx.akun, true) }
                .filterValues { it != 0.0 }
                .toList()
                .sortedBy { it.first }
            if (others.isNotEmpty()) {
                lines += ""
                lines += "*Akun Lain:*"
                others.forEach { (akun, saldo) -> lines += "   $akun: ${fmt(saldo)}" }
            }
        }
        return lines.joinToString("\n")
    }

    companion object {
        fun factory(
            container: AppContainer,
            source: String,
            prefill: String,
            editId: String? = null,
            initialAkun: String? = null
        ) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AddEditViewModel(
                        container.repository,
                        container.telegramClient,
                        container.merchantSuggester,
                        container.exchangeRateClient,
                        source,
                        prefill,
                        editId,
                        initialAkun
                    ) as T
            }
    }

    private fun formatUsdInput(value: Double): String {
        val raw = java.lang.String.format(java.util.Locale.US, "%.2f", value)
        return raw.trimEnd('0').trimEnd('.')
    }
}

fun AddEditViewModel.FormState.inputAmount(): Double? =
    when (currency) {
        AddEditViewModel.Currency.IDR -> jumlahText.replace(".", "").replace(",", "").toDoubleOrNull()
        AddEditViewModel.Currency.USD -> jumlahText.replace(",", ".").toDoubleOrNull()
    }

fun AddEditViewModel.FormState.jumlahIdr(): Double? {
    val amount = inputAmount() ?: return null
    return when (currency) {
        AddEditViewModel.Currency.IDR -> amount
        AddEditViewModel.Currency.USD -> usdToIdrRate?.let { amount * it }
    }
}

fun AddEditViewModel.FormState.convertedUsd(): Double? =
    usdToIdrRate?.takeIf { it > 0.0 }?.let { rate ->
        when (currency) {
            AddEditViewModel.Currency.IDR -> inputAmount()?.div(rate)
            AddEditViewModel.Currency.USD -> inputAmount()
        }
    }
