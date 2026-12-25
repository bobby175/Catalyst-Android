package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.CreditCardEntity
import com.catalyst.ai.data.CreditInstallmentEntity
import com.catalyst.ai.util.CreditCardCalculator
import com.catalyst.ai.util.CreditCardSummary
import com.catalyst.ai.util.formatRupiah
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CreditCardUiState(
    val cards: List<CreditCardSummary> = emptyList(),
    val allInstallments: List<CreditInstallmentEntity> = emptyList(),
    val totalLimit: Double = 0.0,
    val totalUsed: Double = 0.0,
    val totalAvailable: Double = 0.0,
    val overallUtilizationPct: Double = 0.0,
    val totalMonthlyInstallments: Double = 0.0,
    val availablePaySources: List<String> = listOf("Tunai", "BCA", "Mandiri", "Krom Bank", "DANA"),
    val hideBalance: Boolean = false,
    val message: String? = null
)

class CreditCardViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreditCardUiState())
    val uiState: StateFlow<CreditCardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                container.creditCardRepository.observeCards(),
                container.creditCardRepository.observeInstallments(),
                container.database.transactionDao().observeAll(),
                container.settingsRepository.settings
            ) { cards, installments, txs, settings ->
                val summaries = cards.filter { it.active }.map { c ->
                    CreditCardCalculator.summarizeCard(c, txs, installments)
                }.sortedBy { it.daysUntilDue }

                val totalLimit = summaries.sumOf { it.card.creditLimit }
                val totalUsed = summaries.sumOf { it.totalUsed }
                val totalAvail = (totalLimit - totalUsed).coerceAtLeast(0.0)
                val utilPct = if (totalLimit > 0.0) (totalUsed / totalLimit) * 100.0 else 0.0
                val monthlyInst = summaries.sumOf { it.monthlyInstallmentDue }
                val paySources = (settings.addedAccounts + txs.map { it.akun } + listOf("Tunai", "BCA", "Krom Bank", "DANA"))
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(24)

                _uiState.value.copy(
                    cards = summaries,
                    allInstallments = installments,
                    totalLimit = totalLimit,
                    totalUsed = totalUsed,
                    totalAvailable = totalAvail,
                    overallUtilizationPct = utilPct,
                    totalMonthlyInstallments = monthlyInst,
                    availablePaySources = paySources,
                    hideBalance = settings.hideBalance
                )
            }.collect { next ->
                _uiState.value = next
            }
        }
    }

    fun saveCard(card: CreditCardEntity) {
        viewModelScope.launch {
            container.creditCardRepository.saveCard(card)
            _uiState.update { it.copy(message = "Kartu ${card.name} tersimpan.") }
        }
    }

    fun deleteCard(id: String) {
        viewModelScope.launch {
            container.creditCardRepository.deleteCard(id)
            _uiState.update { it.copy(message = "Kartu dihapus.") }
        }
    }

    fun saveInstallment(item: CreditInstallmentEntity) {
        viewModelScope.launch {
            container.creditCardRepository.saveInstallment(item)
            _uiState.update { it.copy(message = "Cicilan \"${item.title}\" tersimpan.") }
        }
    }

    fun advanceInstallment(id: String) {
        viewModelScope.launch {
            val updated = container.creditCardRepository.advanceInstallmentMonth(id)
            if (updated != null) {
                val msg = if (updated.isCompleted) {
                    "Cicilan \"${updated.title}\" LUNAS! 🎉"
                } else {
                    "Cicilan \"${updated.title}\" dicatat (${updated.safePaid}/${updated.safeTenor} bln)."
                }
                _uiState.update { it.copy(message = msg) }
            }
        }
    }

    fun deleteInstallment(id: String) {
        viewModelScope.launch {
            container.creditCardRepository.deleteInstallment(id)
            _uiState.update { it.copy(message = "Cicilan dihapus.") }
        }
    }

    fun payBill(
        card: CreditCardEntity,
        sourceAccount: String,
        amount: Double,
        note: String,
        advanceInstallments: Boolean
    ) {
        viewModelScope.launch {
            val res = container.creditCardRepository.payBill(
                card = card,
                sourceAccount = sourceAccount,
                amount = amount,
                note = note,
                advanceActiveInstallments = advanceInstallments
            )
            _uiState.update {
                it.copy(
                    message = res.fold(
                        onSuccess = { "Tagihan ${card.name} (${formatRupiah(amount)}) dibayar dari $sourceAccount." },
                        onFailure = { e -> "Gagal bayar tagihan: ${e.message}" }
                    )
                )
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { CreditCardViewModel(container) }
        }
    }
}
