package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.DebtEntity
import com.catalyst.ai.data.DebtPaymentEntity
import com.catalyst.ai.data.DebtRepository
import com.catalyst.ai.data.DebtType
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DebtSummaryUi(
    val items: List<DebtEntity> = emptyList(),
    val paymentsByDebt: Map<String, List<DebtPaymentEntity>> = emptyMap(),
    val totalHutangSaya: Double = 0.0,
    val totalHutangOrang: Double = 0.0,
    val activeHutangCount: Int = 0,
    val activePiutangCount: Int = 0
)

class DebtViewModel(
    private val container: AppContainer,
    private val repo: DebtRepository
) : ViewModel() {

    val legacyServerWarning: StateFlow<String?> = container.legacyServerWarning
    private val _reloading = MutableStateFlow(false)
    val reloading: StateFlow<Boolean> = _reloading

    val uiState: StateFlow<DebtSummaryUi> = combine(
        repo.observeAll(),
        repo.observeAllPayments()
    ) { list, payments ->
        val activeHutang = list.filter { !it.settled && it.debtType == DebtType.HUTANG }
        val activePiutang = list.filter { !it.settled && it.debtType == DebtType.PIUTANG }
        DebtSummaryUi(
            items = list,
            paymentsByDebt = payments.groupBy { it.debtId },
            totalHutangSaya = activeHutang.sumOf { it.remaining },
            totalHutangOrang = activePiutang.sumOf { it.remaining },
            activeHutangCount = activeHutang.size,
            activePiutangCount = activePiutang.size
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, DebtSummaryUi())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
    fun consumeMessage() { _message.value = null }

    fun save(debt: DebtEntity, recordInitialTransaction: Boolean) {
        viewModelScope.launch {
            runCatching { repo.upsert(debt, recordInitialTransaction) }
                .onSuccess { _message.value = "${debt.debtType.label} tersimpan" }
                .onFailure { _message.value = "Gagal: ${it.message}" }
        }
    }

    fun recordPayment(
        debtId: String,
        payAmount: Double,
        tanggal: String = todayIso(),
        akun: String,
        note: String,
        recordTransaction: Boolean
    ) {
        viewModelScope.launch {
            repo.recordPayment(debtId, payAmount, tanggal, akun, note, recordTransaction)
                .onSuccess { updated ->
                    _message.value = if (updated.settled) {
                        "${updated.debtType.label} dengan ${updated.personName} lunas!"
                    } else {
                        "Cicilan tercatat. Sisa Rp ${updated.remaining.toLong()}"
                    }
                }
                .onFailure { _message.value = "Gagal: ${it.message}" }
        }
    }

    fun deletePayment(paymentId: String) {
        viewModelScope.launch {
            repo.deletePayment(paymentId)
                .onSuccess { _message.value = "Riwayat pembayaran dihapus" }
                .onFailure { _message.value = "Gagal: ${it.message}" }
        }
    }

    fun markSettled(debtId: String) {
        viewModelScope.launch {
            runCatching { repo.markSettled(debtId) }
                .onSuccess { _message.value = "Ditandai lunas" }
                .onFailure { _message.value = "Gagal: ${it.message}" }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            runCatching { repo.delete(id) }
                .onSuccess { _message.value = "Catatan dihapus" }
                .onFailure { _message.value = "Gagal: ${it.message}" }
        }
    }

    fun retrySyncFromCloud() {
        if (_reloading.value) return
        viewModelScope.launch {
            _reloading.value = true
            val res = runCatching {
                container.launchReloadAllFromCloud(
                    clearLocalFirst = false,
                    pushPendingFirst = true,
                    skipIfRecentMs = 0L
                ).await()
            }.getOrNull()
            _reloading.value = false
            _message.value = when {
                res == null -> "Gagal terhubung ke cloud"
                res.errors.containsKey("Hutang/Piutang") ->
                    "Gagal memuat Hutang/Piutang: ${res.errors["Hutang/Piutang"]}"
                else -> "Sinkronisasi selesai (${res.debts} hutang/piutang dimuat)"
            }
        }
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                DebtViewModel(container = container, repo = container.debtRepository) as T
        }
    }
}
