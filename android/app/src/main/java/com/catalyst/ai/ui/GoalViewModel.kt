package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.GoalEntity
import com.catalyst.ai.data.GoalRepository
import com.catalyst.ai.data.GoalView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GoalViewModel(
    private val repo: GoalRepository
) : ViewModel() {

    val views: StateFlow<List<GoalView>> = repo.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
    fun consumeMessage() { _message.value = null }

    fun upsert(g: GoalEntity) {
        viewModelScope.launch {
            runCatching { repo.upsert(g) }
                .onSuccess { _message.value = "Goal tersimpan" }
                .onFailure { _message.value = "Gagal: ${it.message}" }
        }
    }

    fun delete(goalId: String) {
        viewModelScope.launch {
            repo.delete(goalId)
            _message.value = "Goal dihapus"
        }
    }

    fun tabung(goalId: String, amount: Double) {
        viewModelScope.launch {
            val r = repo.tabung(goalId, amount)
            _message.value = if (r.isSuccess)
                "Tabungan berhasil"
            else "Gagal: ${r.exceptionOrNull()?.message}"
        }
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                GoalViewModel(container.goalRepository) as T
        }
    }
}
