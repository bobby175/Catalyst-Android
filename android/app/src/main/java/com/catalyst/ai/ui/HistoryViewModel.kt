package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.SettingsRepository
import com.catalyst.ai.data.TransactionEntity
import com.catalyst.ai.data.TransactionRepository
import com.catalyst.ai.util.addMonths
import com.catalyst.ai.util.currentMonthYM
import com.catalyst.ai.util.monthYMOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** ViewModel untuk halaman Riwayat lengkap (per bulan, dengan filter, swipe, & pencarian). */
class HistoryViewModel(
    private val repo: TransactionRepository,
    private val settings: SettingsRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(HomeFilter())
    val filter: StateFlow<HomeFilter> = _filter

    private val _month = MutableStateFlow(currentMonthYM())
    val month: StateFlow<String> = _month

    data class MonthSummary(
        val income: Double = 0.0,
        val expense: Double = 0.0,
        val count: Int = 0
    )

    val hideBalance: StateFlow<Boolean> =
        settings.settings
            .map { it.hideBalance }
            .stateIn(viewModelScope, SharingStarted.Eagerly, settings.get().hideBalance)

    val accountOrder: StateFlow<List<String>> =
        settings.settings
            .map { it.accountOrder }
            .stateIn(viewModelScope, SharingStarted.Eagerly, settings.get().accountOrder)

    /** Semua transaksi terurut terbaru dulu (dipakai tiap halaman bulan di HorizontalPager). */
    val allTransactions: StateFlow<List<TransactionEntity>> =
        repo.observeAll()
            .map { all -> all.sortedByDescending { it.tanggal + " " + it.jam } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Semua transaksi bulan terpilih, terbaru dulu. Dipakai untuk ringkasan dan settlement. */
    val monthTransactions: StateFlow<List<TransactionEntity>> =
        combine(allTransactions, _month) { all, month ->
            all.filter { monthYMOf(it.tanggal) == month }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Transaksi bulan terpilih, setelah filter, terbaru dulu. */
    val transactions: StateFlow<List<TransactionEntity>> =
        combine(monthTransactions, _filter) { monthly, f ->
            applyHistoryFilter(monthly, f)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Ringkasan bulan terpilih (income/expense/count, kecuali Transfer). */
    val summary: StateFlow<MonthSummary> =
        monthTransactions.combine(_month) { list, _ ->
            summarizeMonth(list)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, MonthSummary())

    /** Daftar akun unik untuk chip filter. */
    val accounts: StateFlow<List<String>> =
        combine(monthTransactions, accountOrder) { monthly, order ->
            sortMonthAccounts(monthly, order)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun setQuery(q: String) { _filter.value = _filter.value.copy(query = q) }
    fun setAkun(a: String?) { _filter.value = _filter.value.copy(akun = a) }
    fun setTipe(t: String?) { _filter.value = _filter.value.copy(tipe = t) }
    fun setSort(s: TransactionSort) { _filter.value = _filter.value.copy(sort = s) }
    fun clearFilters() { _filter.value = HomeFilter() }

    fun setMonth(ym: String) {
        if (ym.isNotBlank() && ym != _month.value) _month.value = ym
    }

    fun prevMonth() { _month.value = addMonths(_month.value, -1) }
    fun nextMonth() { _month.value = addMonths(_month.value, 1) }

    companion object {
        fun matchesAccountFilter(txAkun: String, filterAkun: String): Boolean {
            if (txAkun.equals(filterAkun, ignoreCase = true)) return true
            // Jika filter adalah nama dompet/bank induk (bukan sub-kantong spesifik), ikutkan semua kantong & deposito di bawah bank tersebut
            if (!filterAkun.contains(" · ")) {
                return com.catalyst.ai.util.BankVaultCalculator.parentBankOf(txAkun)
                    .equals(filterAkun, ignoreCase = true)
            }
            return false
        }

        fun applyHistoryFilter(rows: List<TransactionEntity>, f: HomeFilter): List<TransactionEntity> {
            val matched = rows.filter { tx ->
                if (f.akun != null && !matchesAccountFilter(tx.akun, f.akun)) return@filter false
                if (f.kategori != null && !tx.kategori.equals(f.kategori, true)) return@filter false
                if (f.tipe != null && !tx.tipe.equals(f.tipe, true)) return@filter false
                if (f.query.isNotBlank()) {
                    val q = f.query.trim().lowercase()
                    val text = listOf(tx.merchant, tx.deskripsi, tx.kategori, tx.akun)
                        .joinToString(" ").lowercase()
                    if (q !in text) return@filter false
                }
                true
            }
            return sortTransactions(matched, f.sort)
        }

        fun summarizeMonth(list: List<TransactionEntity>): MonthSummary {
            val nonTransfer = list.filter { !it.kategori.equals("Transfer", true) }
            return MonthSummary(
                income = nonTransfer.filter { it.tipe.equals("Pemasukan", true) }.sumOf { it.jumlah },
                expense = nonTransfer.filter { it.tipe.equals("Pengeluaran", true) }.sumOf { it.jumlah },
                count = list.size
            )
        }

        fun sortMonthAccounts(list: List<TransactionEntity>, order: List<String>): List<String> {
            val idx = order.withIndex().associate { it.value.lowercase() to it.index }
            return list.map { it.akun }
                .distinct()
                .sortedWith(compareBy<String> { idx[it.lowercase()] ?: Int.MAX_VALUE }.thenBy { it.lowercase() })
        }

        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                HistoryViewModel(container.repository, container.settingsRepository) as T
        }
    }
}
