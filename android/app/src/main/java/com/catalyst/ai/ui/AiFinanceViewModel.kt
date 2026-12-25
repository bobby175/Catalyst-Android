package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.util.AiFinanceContextBuilder
import com.catalyst.ai.util.FinancialHealthSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isLocalFallback: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class AiFinanceUiState(
    val snapshot: FinancialHealthSnapshot? = null,
    val messages: List<AiChatMessage> = emptyList(),
    val loadingSnapshot: Boolean = true,
    val sending: Boolean = false,
    val hasGeminiKey: Boolean = false,
    val error: String? = null
)

class AiFinanceViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiFinanceUiState())
    val uiState: StateFlow<AiFinanceUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            container.settingsRepository.settings.collect { s ->
                _uiState.update { it.copy(hasGeminiKey = s.geminiKey.isNotBlank()) }
            }
        }
        refreshSnapshot()
    }

    fun refreshSnapshot() {
        viewModelScope.launch {
            _uiState.update { it.copy(loadingSnapshot = true) }
            val snap = withContext(Dispatchers.IO) { buildSnapshotNow() }
            _uiState.update { cur ->
                val greeting = if (cur.messages.isEmpty()) {
                    listOf(
                        AiChatMessage(
                            isUser = false,
                            text = "Halo! Aku sudah membaca ringkasan keuanganmu bulan ini (Skor Kesehatan: ${snap.healthScore}/100 · ${snap.healthLabel}). Pilih pertanyaan cepat di bawah atau ketik apa saja yang ingin kamu evaluasi."
                        )
                    )
                } else {
                    cur.messages
                }
                cur.copy(snapshot = snap, loadingSnapshot = false, messages = greeting)
            }
        }
    }

    fun ask(rawQuestion: String) {
        val q = rawQuestion.trim()
        if (q.isBlank() || _uiState.value.sending) return
        val userMsg = AiChatMessage(isUser = true, text = q)
        val priorHistory = _uiState.value.messages.map { (if (it.isUser) "user" else "model") to it.text }
        _uiState.update {
            it.copy(
                messages = it.messages + userMsg,
                sending = true,
                error = null
            )
        }
        viewModelScope.launch {
            val snap = withContext(Dispatchers.IO) { buildSnapshotNow() }
            val hasKey = container.settingsRepository.get().geminiKey.isNotBlank()
            val (replyText, usedFallback, errText) = if (hasKey) {
                runCatching {
                    container.geminiClient.askFinanceCoach(
                        financialContext = snap.promptContext,
                        history = priorHistory,
                        question = q
                    )
                }.fold(
                    onSuccess = { Triple(it, false, null) },
                    onFailure = { e ->
                        val local = AiFinanceContextBuilder.buildLocalFallbackReply(snap, q)
                        Triple(local, true, e.message)
                    }
                )
            } else {
                Triple(AiFinanceContextBuilder.buildLocalFallbackReply(snap, q), true, null)
            }

            _uiState.update {
                it.copy(
                    snapshot = snap,
                    sending = false,
                    error = errText,
                    messages = it.messages + AiChatMessage(
                        isUser = false,
                        text = replyText,
                        isLocalFallback = usedFallback
                    )
                )
            }
        }
    }

    fun clearChat() {
        val snap = _uiState.value.snapshot
        _uiState.update {
            it.copy(
                error = null,
                messages = if (snap != null) {
                    listOf(
                        AiChatMessage(
                            isUser = false,
                            text = "Percakapan direset. Skor kesehatan keuanganmu saat ini ${snap.healthScore}/100 (${snap.healthLabel}). Ada yang ingin dibahas?"
                        )
                    )
                } else emptyList()
            )
        }
    }

    private suspend fun buildSnapshotNow(): FinancialHealthSnapshot {
        val txs = container.database.transactionDao().getAll()
        val budgets = container.database.budgetDao().getAll()
        val goals = container.database.goalDao().getAll()
        val debts = container.database.debtDao().getAll()
        val crypto = container.database.cryptoDao().getAll()
        val pockets = container.database.bankVaultDao().getAllPockets()
        val deposits = container.database.bankVaultDao().getAllDeposits()
        val cards = container.database.creditCardDao().getAllCards()
        val installments = container.database.creditCardDao().getAllInstallments()
        return AiFinanceContextBuilder.build(
            transactions = txs,
            budgets = budgets,
            goals = goals,
            debts = debts,
            crypto = crypto,
            pockets = pockets,
            deposits = deposits,
            creditCards = cards,
            creditInstallments = installments
        )
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { AiFinanceViewModel(container) }
        }
    }
}
