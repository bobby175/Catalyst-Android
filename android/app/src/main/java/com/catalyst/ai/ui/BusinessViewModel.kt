package com.catalyst.ai.ui

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.AppSettings
import com.catalyst.ai.data.BusinessCashAccounts
import com.catalyst.ai.data.BusinessCategories
import com.catalyst.ai.data.BusinessRepository
import com.catalyst.ai.data.BusinessTransactionEntity
import com.catalyst.ai.data.BusinessTxType
import com.catalyst.ai.data.SettingsRepository
import com.catalyst.ai.data.StatsExporter
import com.catalyst.ai.util.BusinessCalculator
import com.catalyst.ai.util.BusinessPnlSummary
import com.catalyst.ai.util.currentMonthYM
import com.catalyst.ai.util.nowHHmm
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class BusinessTab { TRANSACTIONS, REPORT }

data class BusinessUiState(
    val settings: AppSettings = AppSettings(),
    val activeMonth: String = currentMonthYM(),
    val activeTab: BusinessTab = BusinessTab.TRANSACTIONS,
    val typeFilter: BusinessTxType? = null,
    val searchQuery: String = "",
    val allTransactions: List<BusinessTransactionEntity> = emptyList(),
    val monthTransactions: List<BusinessTransactionEntity> = emptyList(),
    val filteredTransactions: List<BusinessTransactionEntity> = emptyList(),
    val summary: BusinessPnlSummary = BusinessCalculator.computeSummary(emptyList(), currentMonthYM()),
    val availableCashAccounts: List<String> = BusinessCashAccounts.defaults,
    val syncing: Boolean = false,
    val message: String? = null
)

class BusinessViewModel(
    private val container: AppContainer,
    private val repo: BusinessRepository,
    private val settingsRepo: SettingsRepository,
    private val exporter: StatsExporter
) : ViewModel() {

    private val activeMonth = MutableStateFlow(currentMonthYM())
    private val activeTab = MutableStateFlow(BusinessTab.TRANSACTIONS)
    private val typeFilter = MutableStateFlow<BusinessTxType?>(null)
    private val searchQuery = MutableStateFlow("")
    private val syncing = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    private val filterFlow = combine(
        activeMonth,
        activeTab,
        typeFilter,
        searchQuery
    ) { ym, tab, filter, q ->
        FilterParams(ym, tab, filter, q)
    }

    val uiState: StateFlow<BusinessUiState> = combine(
        repo.observeAll(),
        settingsRepo.settings,
        filterFlow,
        syncing,
        message
    ) { all, settings, f, isSyncing, msg ->
        val monthItems = all.filter { it.tanggal.startsWith(f.ym) }
        val q = f.query.trim().lowercase()
        val filtered = monthItems.filter { tx ->
            val matchType = f.typeFilter == null || tx.txType == f.typeFilter
            val matchQuery = q.isEmpty() ||
                tx.kategori.lowercase().contains(q) ||
                tx.deskripsi.lowercase().contains(q) ||
                tx.pihak.lowercase().contains(q) ||
                tx.akunKas.lowercase().contains(q)
            matchType && matchQuery
        }
        val summary = BusinessCalculator.computeSummary(all, f.ym)
        val accounts = (BusinessCashAccounts.defaults + all.map { it.akunKas.trim() })
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }

        BusinessUiState(
            settings = settings,
            activeMonth = f.ym,
            activeTab = f.tab,
            typeFilter = f.typeFilter,
            searchQuery = f.query,
            allTransactions = all,
            monthTransactions = monthItems,
            filteredTransactions = filtered,
            summary = summary,
            availableCashAccounts = accounts,
            syncing = isSyncing,
            message = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BusinessUiState(settings = settingsRepo.get())
    )

    init {
        if (settingsRepo.get().isBusinessCloudConfigured) {
            refreshFromCloud(silent = true)
        }
    }

    fun prevMonth() {
        activeMonth.value = BusinessCalculator.addMonthsYm(activeMonth.value, -1)
    }

    fun nextMonth() {
        activeMonth.value = BusinessCalculator.addMonthsYm(activeMonth.value, 1)
    }

    fun setTab(tab: BusinessTab) {
        activeTab.value = tab
    }

    fun setTypeFilter(type: BusinessTxType?) {
        typeFilter.value = if (typeFilter.value == type) null else type
    }

    fun setSearch(query: String) {
        searchQuery.value = query
    }

    fun toggleHideBalance() {
        settingsRepo.setHideBalance(!settingsRepo.get().hideBalance)
    }

    fun clearMessage() {
        message.value = null
    }

    fun saveTransaction(
        existingId: String?,
        jenis: BusinessTxType,
        jumlah: Double,
        kategori: String,
        deskripsi: String,
        pihak: String,
        akunKas: String,
        tanggal: String,
        jam: String
    ) {
        if (jumlah <= 0.0) return
        viewModelScope.launch {
            val existing = existingId?.let { repo.findById(it) }
            val entity = BusinessTransactionEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                tanggal = tanggal.ifBlank { todayIso() },
                jam = jam.ifBlank { nowHHmm().take(5) },
                jenis = jenis.code,
                kategori = kategori.ifBlank { BusinessCategories.defaultFor(jenis) },
                deskripsi = deskripsi.trim(),
                pihak = pihak.trim(),
                jumlah = jumlah,
                akunKas = akunKas.trim().ifBlank { BusinessCashAccounts.defaults.first() },
                sumber = existing?.sumber ?: "manual",
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            val synced = repo.upsert(entity)
            message.value = when {
                existing != null && synced -> "Transaksi bisnis diperbarui ✓"
                existing != null -> "Diperbarui lokal · menunggu sinkron"
                synced -> "${jenis.shortLabel} tercatat & tersinkron ✓"
                settingsRepo.get().isBusinessCloudConfigured -> "${jenis.shortLabel} disimpan lokal · menunggu sinkron"
                else -> "${jenis.shortLabel} tercatat ✓"
            }
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repo.delete(id)
            message.value = "Transaksi bisnis dihapus"
        }
    }

    fun refreshFromCloud(silent: Boolean = false) {
        if (syncing.value) return
        viewModelScope.launch {
            if (!settingsRepo.get().isBusinessCloudConfigured) {
                if (!silent) message.value = "Mode Lokal · data tersimpan di perangkat"
                return@launch
            }
            syncing.value = true
            runCatching {
                container.launchReloadBusinessFromCloud(clearLocalFirst = false).await()
            }.onSuccess {
                if (!silent) message.value = "Data bisnis tersinkron ✓"
            }.onFailure { err ->
                if (!silent) message.value = err.message ?: "Gagal menyinkronkan data bisnis"
            }
            syncing.value = false
        }
    }

    fun loadExportOptions(): com.catalyst.ai.data.ExportOptions = exporter.loadSavedOptions()

    fun exportCsv(): Intent {
        val s = uiState.value
        return exporter.exportBusinessCsv(s.summary, s.monthTransactions)
    }

    fun exportXlsx(): Intent {
        val s = uiState.value
        return exporter.exportBusinessXlsx(s.summary, s.monthTransactions)
    }

    fun exportPdf(options: com.catalyst.ai.data.ExportOptions? = null): Intent {
        val s = uiState.value
        options?.let { exporter.saveOptions(it) }
        return exporter.exportBusinessPdf(s.summary, s.monthTransactions, options)
    }

    private data class FilterParams(
        val ym: String,
        val tab: BusinessTab,
        val typeFilter: BusinessTxType?,
        val query: String
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    BusinessViewModel(
                        container = container,
                        repo = container.businessRepository,
                        settingsRepo = container.settingsRepository,
                        exporter = container.statsExporter
                    ) as T
            }
    }
}
