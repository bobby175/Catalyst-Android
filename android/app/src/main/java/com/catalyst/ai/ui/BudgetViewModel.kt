package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.BudgetEntity
import com.catalyst.ai.data.BudgetRepository
import com.catalyst.ai.data.BudgetView
import com.catalyst.ai.util.addMonths
import com.catalyst.ai.util.currentMonthYM
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetViewModel(
    private val repo: BudgetRepository
) : ViewModel() {

    private val _bulan = MutableStateFlow(currentMonthYM())
    val bulan: StateFlow<String> = _bulan

    val views: StateFlow<List<BudgetView>> = _bulan
        .flatMapLatest { repo.observeMonth(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val copyablePrevCount: StateFlow<Int> = _bulan
        .flatMapLatest { cur ->
            val prev = addMonths(cur, -1)
            kotlinx.coroutines.flow.combine(repo.observeMonth(prev), repo.observeMonth(cur)) { pList, cList ->
                val existing = cList.mapTo(HashSet()) { it.budget.kategori.lowercase() }
                pList.count { it.budget.enabled && it.budget.kategori.lowercase() !in existing }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    fun setBulan(ym: String) { _bulan.value = ym }
    fun nextMonth() { _bulan.value = addMonths(_bulan.value, 1) }
    fun prevMonth() { _bulan.value = addMonths(_bulan.value, -1) }
    fun consumeMessage() { _message.value = null }

    fun upsert(b: BudgetEntity) {
        viewModelScope.launch {
            runCatching { repo.upsert(b) }
                .onSuccess { _message.value = "Budget tersimpan" }
                .onFailure { _message.value = "Gagal: ${it.message}" }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            repo.delete(id)
            _message.value = "Budget dihapus"
        }
    }

    fun copyFromLastMonth() {
        viewModelScope.launch {
            val from = addMonths(_bulan.value, -1)
            val n = repo.copyMonth(from, _bulan.value)
            _message.value = if (n > 0) "$n budget disalin dari $from"
            else "Tidak ada budget di $from untuk disalin"
        }
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                BudgetViewModel(container.budgetRepository) as T
        }
    }
}
