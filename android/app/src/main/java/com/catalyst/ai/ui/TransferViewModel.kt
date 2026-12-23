package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AccountBalance
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.TransactionRepository
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TransferViewModel(
    private val repo: TransactionRepository,
    initialFromAkun: String? = null
) : ViewModel() {

    data class FormState(
        val fromAkun: String = "Tunai",
        val toAkun: String = "DANA",
        val tanggal: String = todayIso(),
        val deskripsi: String = "",
        val jumlahText: String = "",
        val saving: Boolean = false,
        val saved: Boolean = false,
        val error: String? = null,
        val syncWarning: String? = null
    )

    val balances: StateFlow<List<AccountBalance>> = repo.observeAccountBalances()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _state = MutableStateFlow(
        if (!initialFromAkun.isNullOrBlank()) {
            val resolvedFrom = canonicalAccountName(initialFromAkun).ifBlank { initialFromAkun }
            val fallbackTo = if (resolvedFrom.equals("DANA", true)) "Tunai" else "DANA"
            FormState(fromAkun = resolvedFrom, toAkun = fallbackTo)
        } else {
            FormState()
        }
    )
    val state: StateFlow<FormState> = _state

    fun update(transform: (FormState) -> FormState) {
        _state.value = transform(_state.value).copy(error = null)
    }

    fun swap() {
        val s = _state.value
        _state.value = s.copy(fromAkun = s.toAkun, toAkun = s.fromAkun, error = null)
    }

    fun save() {
        val s = _state.value
        val jumlah = s.jumlahText.replace(".", "").replace(",", "").toDoubleOrNull()
        if (jumlah == null || jumlah <= 0) {
            _state.value = s.copy(error = "Jumlah harus lebih dari 0")
            return
        }
        if (s.fromAkun.equals(s.toAkun, ignoreCase = true)) {
            _state.value = s.copy(error = "Akun asal dan tujuan harus berbeda")
            return
        }
        val saldoFrom = balances.value.firstOrNull { it.akun.equals(s.fromAkun, true) }?.saldo ?: 0.0
        if (saldoFrom <= 0.0) {
            _state.value = s.copy(error = "Saldo ${s.fromAkun} kosong, tidak bisa transfer.")
            return
        }
        if (jumlah > saldoFrom) {
            _state.value = s.copy(
                error = "Saldo ${s.fromAkun} tidak cukup. Sisa: " +
                    "Rp " + "%,d".format(saldoFrom.toLong()).replace(",", ".")
            )
            return
        }
        _state.value = s.copy(saving = true)
        viewModelScope.launch {
            val result = repo.transfer(
                fromAkun = s.fromAkun,
                toAkun = s.toAkun,
                jumlah = jumlah,
                tanggal = s.tanggal,
                deskripsi = s.deskripsi.trim()
            )
            _state.value = _state.value.copy(
                saving = false,
                saved = true,
                syncWarning = result.exceptionOrNull()
                    ?.let { "Tersimpan offline. Sync gagal: ${it.message}" }
            )
        }
    }

    companion object {
        fun factory(container: AppContainer, initialFromAkun: String? = null) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TransferViewModel(container.repository, initialFromAkun) as T
        }
    }
}
