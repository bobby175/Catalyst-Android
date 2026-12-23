package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.RecurringRepository
import com.catalyst.ai.data.RecurringRuleEntity
import com.catalyst.ai.notification.SuccessNotifier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RecurringViewModel(
    private val repo: RecurringRepository,
    private val notifier: SuccessNotifier
) : ViewModel() {

    val rules: StateFlow<List<RecurringRuleEntity>> = repo.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
    fun consumeMessage() { _message.value = null }

    fun upsert(rule: RecurringRuleEntity) {
        viewModelScope.launch {
            runCatching { repo.upsert(rule) }
                .onSuccess { _message.value = "Aturan tersimpan" }
                .onFailure { _message.value = "Gagal: ${it.message}" }
        }
    }

    fun setEnabled(id: String, enabled: Boolean) {
        viewModelScope.launch { repo.setEnabled(id, enabled) }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            repo.delete(id)
            _message.value = "Aturan dihapus"
        }
    }

    fun runNow() {
        viewModelScope.launch {
            val summary = repo.runDue()
            val n = summary.count
            _message.value = if (n > 0) "$n transaksi dibuat" else "Tidak ada yang due"
            notifier.announceAutoAsync(summary)
        }
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                RecurringViewModel(container.recurringRepository, container.successNotifier) as T
        }
    }
}
