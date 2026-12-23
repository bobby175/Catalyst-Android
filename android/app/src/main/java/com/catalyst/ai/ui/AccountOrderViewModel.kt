package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.SettingsRepository
import com.catalyst.ai.data.TransactionRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class AccountOrderViewModel(
    private val settingsRepository: SettingsRepository,
    transactionRepository: TransactionRepository
) : ViewModel() {

    val addedAccounts: StateFlow<List<String>> = settingsRepository.settings
        .map { it.addedAccounts }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = settingsRepository.get().addedAccounts
        )

    val txAccounts: StateFlow<Set<String>> = transactionRepository.observeAccountBalances()
        .map { list -> list.map { canonicalAccountName(it.akun.ifBlank { "Tunai" }) }.toSet() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptySet()
        )

    val accountOrder: StateFlow<List<String>> = combine(
        settingsRepository.settings,
        txAccounts
    ) { s, txSet ->
        buildActiveAccountList(
            addedAccounts = s.addedAccounts,
            txAccounts = txSet.toList(),
            accountOrder = s.accountOrder,
            fallbackToStarterIfEmpty = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = buildActiveAccountList(
            addedAccounts = settingsRepository.get().addedAccounts,
            txAccounts = emptyList(),
            accountOrder = settingsRepository.get().accountOrder,
            fallbackToStarterIfEmpty = false
        )
    )

    fun moveTo(account: String, targetIndex: Int) {
        val current = accountOrder.value.toMutableList()
        val from = current.indexOf(account)
        if (from == -1 || targetIndex !in current.indices || from == targetIndex) return
        val moved = current.removeAt(from)
        current.add(targetIndex, moved)
        settingsRepository.setAccountOrder(current)
    }

    fun addAccount(name: String, group: AccountGroup? = null): String? =
        settingsRepository.addAccount(name, group)

    fun removeAccount(name: String) {
        settingsRepository.removeAccount(name)
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AccountOrderViewModel(
                    settingsRepository = container.settingsRepository,
                    transactionRepository = container.repository
                ) as T
        }
    }
}
