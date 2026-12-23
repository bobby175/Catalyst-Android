package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AccountBalance
import com.catalyst.ai.data.AppContainer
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
import kotlinx.coroutines.launch

data class Summary(
    val balance: Double = 0.0,
    val income: Double = 0.0,
    val expense: Double = 0.0,
    val prevIncome: Double = 0.0,
    val prevExpense: Double = 0.0,
    val accounts: List<AccountBalance> = emptyList(),
    val vaultMetaByBank: Map<String, BankVaultBadge> = emptyMap()
) {
    /** Pertumbuhan aset bulanan (Pemasukan - Pengeluaran bulan ini; mengecualikan Transfer & Saldo Awal). */
    val monthlyGrowth: Double get() = income - expense
}

enum class TransactionSort(val label: String) {
    NEWEST("Terbaru"),
    OLDEST("Terlama"),
    AMOUNT_DESC("Nominal Terbesar"),
    AMOUNT_ASC("Nominal Terkecil")
}

fun sortTransactions(list: List<TransactionEntity>, sort: TransactionSort): List<TransactionEntity> =
    when (sort) {
        TransactionSort.NEWEST -> list.sortedByDescending { "${it.tanggal} ${it.jam}" }
        TransactionSort.OLDEST -> list.sortedBy { "${it.tanggal} ${it.jam}" }
        TransactionSort.AMOUNT_DESC -> list.sortedWith(
            compareByDescending<TransactionEntity> { it.jumlah }.thenByDescending { "${it.tanggal} ${it.jam}" }
        )
        TransactionSort.AMOUNT_ASC -> list.sortedWith(
            compareBy<TransactionEntity> { it.jumlah }.thenByDescending { "${it.tanggal} ${it.jam}" }
        )
    }

data class HomeFilter(
    val query: String = "",
    val akun: String? = null,        // null = semua
    val kategori: String? = null,
    val tipe: String? = null,        // "Pemasukan" | "Pengeluaran" | null
    val sort: TransactionSort = TransactionSort.NEWEST
)

class HomeViewModel(
    private val container: AppContainer,
    private val repo: TransactionRepository,
    private val settings: com.catalyst.ai.data.SettingsRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(HomeFilter())
    val filter: StateFlow<HomeFilter> = _filter

    private val _activeMonth = MutableStateFlow(currentMonthYM())

    /** Semua transaksi bulan ini setelah filter (search/akun/tipe), urut terbaru dulu. */
    private val filtered: StateFlow<List<TransactionEntity>> =
        combine(repo.observeAll(), _filter, _activeMonth) { all, f, homeMonth ->
            val matched = all.filter { tx ->
                if (monthYMOf(tx.tanggal) != homeMonth) return@filter false
                if (f.akun != null && !HistoryViewModel.matchesAccountFilter(tx.akun, f.akun)) return@filter false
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
            sortTransactions(matched, f.sort)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Jumlah total transaksi (setelah filter) — untuk label "Lihat Semua (N)". */
    val totalFilteredCount: StateFlow<Int> =
        filtered.map { it.size }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    /** Home selalu menampilkan 10 transaksi terbaru. Riwayat penuh ada di HistoryScreen. */
    val transactions: StateFlow<List<TransactionEntity>> =
        filtered.map { it.take(RECENT_LIMIT) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun setQuery(q: String) { _filter.value = _filter.value.copy(query = q) }
    fun setAkunFilter(a: String?) { _filter.value = _filter.value.copy(akun = a) }
    fun setKategoriFilter(k: String?) { _filter.value = _filter.value.copy(kategori = k) }
    fun setTipeFilter(t: String?) { _filter.value = _filter.value.copy(tipe = t) }
    fun setSort(s: TransactionSort) { _filter.value = _filter.value.copy(sort = s) }
    fun clearFilters() { _filter.value = HomeFilter() }

    private val vaultMetaFlow = combine(
        container.bankVaultRepository.observeActivePockets(),
        container.bankVaultRepository.observeAllDeposits()
    ) { pockets, deposits ->
        val map = LinkedHashMap<String, BankVaultBadge>()
        pockets.groupBy { it.bankName.lowercase() }.forEach { (key, list) ->
            map[key] = BankVaultBadge(pocketCount = list.size, activeDepositCount = 0)
        }
        deposits.filter { it.status == com.catalyst.ai.data.BankDepositEntity.STATUS_ACTIVE }
            .groupBy { it.bankName.lowercase() }
            .forEach { (key, list) ->
                val prev = map[key]
                map[key] = BankVaultBadge(
                    pocketCount = prev?.pocketCount ?: 0,
                    activeDepositCount = list.size
                )
            }
        val bankNames = (pockets.map { it.bankName } + deposits.map { it.bankName }).distinctBy { it.lowercase() }
        map to bankNames
    }

    val summary: StateFlow<Summary> = combine(
        repo.observeAll(),
        repo.observeAccountBalances(),
        settings.settings,
        _activeMonth,
        vaultMetaFlow
    ) { all, accounts, appSettings, ym, (vaultMap, vaultBanks) ->
        // Saldo total tetap akumulasi semua transaksi (termasuk Saldo Awal; Transfer net-0),
        // sedangkan Pemasukan & Pengeluaran bulanan mengecualikan Transfer & Saldo Awal.
        val nonTransfer = all.filter { !isBalanceAdjustmentCategory(it.kategori) }
        val monthlyNonTransfer = nonTransfer.filter { monthYMOf(it.tanggal) == ym }
        val monthlyIncome = monthlyNonTransfer.filter { it.tipe.equals("Pemasukan", true) }.sumOf { it.jumlah }
        val monthlyExpense = monthlyNonTransfer.filter { it.tipe.equals("Pengeluaran", true) }.sumOf { it.jumlah }

        val prevYm = addMonths(ym, -1)
        val prevNonTransfer = nonTransfer.filter { monthYMOf(it.tanggal) == prevYm }
        val prevIncome = prevNonTransfer.filter { it.tipe.equals("Pemasukan", true) }.sumOf { it.jumlah }
        val prevExpense = prevNonTransfer.filter { it.tipe.equals("Pengeluaran", true) }.sumOf { it.jumlah }

        // Roll-up sub-kantong ("Krom Bank · Emergency") & deposito ("Krom Bank · Dep. ...")
        // ke kartu bank induknya ("Krom Bank") agar Home tetap ringkas tanpa double-count.
        val txMap = LinkedHashMap<String, AccountBalance>()
        accounts.forEach { ab ->
            val parent = com.catalyst.ai.util.BankVaultCalculator.parentBankOf(ab.akun.ifBlank { "Tunai" })
            val canon = canonicalAccountName(parent)
            val key = canon.lowercase()
            val prev = txMap[key]
            txMap[key] = AccountBalance(canon, (prev?.saldo ?: 0.0) + ab.saldo)
        }
        appSettings.addedAccounts.forEach { raw ->
            val parent = com.catalyst.ai.util.BankVaultCalculator.parentBankOf(raw)
            val canon = canonicalAccountName(parent)
            if (canon.isNotBlank()) {
                txMap.putIfAbsent(canon.lowercase(), AccountBalance(canon, 0.0))
            }
        }
        vaultBanks.forEach { rawBank ->
            val canon = canonicalAccountName(rawBank)
            if (canon.isNotBlank()) {
                txMap.putIfAbsent(canon.lowercase(), AccountBalance(canon, 0.0))
            }
        }
        val orderIndex = appSettings.accountOrder.withIndex().associate { it.value.trim().lowercase() to it.index }
        val orderedAccounts = txMap.values.sortedWith(
            compareBy<AccountBalance> { orderIndex[it.akun.lowercase()] ?: Int.MAX_VALUE }
                .thenBy { it.akun.lowercase() }
        )
        Summary(
            balance = orderedAccounts.sumOf { it.saldo },
            income = monthlyIncome,
            expense = monthlyExpense,
            prevIncome = prevIncome,
            prevExpense = prevExpense,
            accounts = orderedAccounts,
            vaultMetaByBank = vaultMap
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Summary())

    val addedAccounts: StateFlow<List<String>> = settings.settings
        .map { it.addedAccounts }
        .stateIn(viewModelScope, SharingStarted.Eagerly, settings.get().addedAccounts)

    val txAccounts: StateFlow<Set<String>> = repo.observeAccountBalances()
        .map { list -> list.map { canonicalAccountName(it.akun.ifBlank { "Tunai" }) }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    fun addAccount(name: String, group: AccountGroup? = null): String? =
        settings.addAccount(name, group)

    fun removeAccount(name: String) {
        settings.removeAccount(name)
    }

    /**
     * Sesuaikan saldo aktual dompet/bank ke nominal target dengan mencatat transaksi
     * kategori "Penyesuaian Saldo" (tidak memengaruhi grafik Pemasukan/Pengeluaran bulanan).
     */
    fun adjustAccountBalance(
        accountName: String,
        currentBalance: Double,
        targetBalance: Double,
        note: String = ""
    ) {
        val diff = targetBalance - currentBalance
        if (kotlin.math.abs(diff) < 0.5) {
            _message.value = "Saldo $accountName sudah sesuai ✓"
            return
        }
        val cleanAcc = accountName.trim().ifBlank { "Tunai" }
        val isPositive = diff > 0.0
        val tx = TransactionEntity(
            id = java.util.UUID.randomUUID().toString(),
            tanggal = com.catalyst.ai.util.todayIso(),
            jam = com.catalyst.ai.util.nowHHmm().take(5),
            tipe = if (isPositive) "Pemasukan" else "Pengeluaran",
            kategori = BALANCE_ADJUSTMENT_CATEGORY,
            merchant = "Penyesuaian Saldo $cleanAcc",
            deskripsi = note.trim().ifBlank {
                "Penyesuaian dari ${com.catalyst.ai.util.formatRupiah(currentBalance)} ke ${com.catalyst.ai.util.formatRupiah(targetBalance)}"
            },
            jumlah = kotlin.math.abs(diff),
            sumber = BALANCE_ADJUSTMENT_SOURCE,
            akun = cleanAcc,
            synced = false
        )
        viewModelScope.launch {
            runCatching {
                repo.saveAndSync(tx, notify = false, announce = false)
            }.onSuccess {
                _message.value = "Saldo $cleanAcc disesuaikan ke ${com.catalyst.ai.util.formatRupiah(targetBalance)} ✓"
            }.onFailure { err ->
                _message.value = "Gagal menyesuaikan saldo: ${err.message}"
            }
        }
    }

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    val hideBalance: StateFlow<Boolean> = settings.settings
        .map { it.hideBalance }
        .stateIn(viewModelScope, SharingStarted.Eagerly, settings.get().hideBalance)

    val streak: StateFlow<com.catalyst.ai.util.StreakStats> = combine(
        repo.observeAll(),
        settings.settings
    ) { all, appSettings ->
        com.catalyst.ai.util.StreakCalculator.calculate(
            transactionDates = all.map { it.tanggal },
            noSpendDates = appSettings.noSpendCheckIns
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, com.catalyst.ai.util.StreakCalculator.calculate(emptyList()))

    fun toggleNoSpendToday() {
        val today = com.catalyst.ai.util.todayIso()
        val added = settings.toggleNoSpendCheckIn(today)
        _message.value = if (added) {
            "🔥 Check-in Hari Tanpa Belanja (Rp 0) dicatat! Api streak tetap menyala."
        } else {
            "Check-in Rp 0 hari ini dibatalkan."
        }
        val cur = settings.get()
        if (cur.isConfigured) {
            viewModelScope.launch {
                runCatching {
                    container.webhookClient.syncStreakNoSpendToggle(today, added)
                }.onSuccess { resp ->
                    resp.noSpendCheckIns?.let { cloudDates ->
                        settings.replaceNoSpendCheckIns(cloudDates, syncedUrl = cur.webhookUrl)
                    }
                    settings.clearPendingNoSpendToggle(today)
                }
            }
        }
    }

    val isBackendConfigured: StateFlow<Boolean> = settings.settings
        .map { it.isConfigured }
        .stateIn(viewModelScope, SharingStarted.Eagerly, settings.get().isConfigured)

    fun toggleHideBalance() {
        settings.setHideBalance(!settings.get().hideBalance)
    }

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing

    init {
        if (settings.get().isConfigured) {
            viewModelScope.launch {
                _syncing.value = true
                runCatching {
                    container.launchReloadAllFromCloud(
                        clearLocalFirst = false,
                        pushPendingFirst = true,
                        skipIfRecentMs = 5_000L
                    ).await()
                }
                _syncing.value = false
            }
        }
    }

    /**
     * Refresh data dari cloud (silent, tidak menampilkan snackbar).
     * Dipanggil saat HomeScreen kembali ke foreground.
     */
    fun refreshSilently() {
        _activeMonth.value = currentMonthYM()
        if (_syncing.value || !settings.get().isConfigured) return
        viewModelScope.launch {
            _syncing.value = true
            runCatching {
                container.launchReloadAllFromCloud(
                    clearLocalFirst = false,
                    pushPendingFirst = true,
                    skipIfRecentMs = 3_000L
                ).await()
            }
            _syncing.value = false
        }
    }

    fun retrySync() {
        _activeMonth.value = currentMonthYM()
        if (!settings.get().isConfigured) {
            _message.value = "Mode Database Lokal aktif — semua data tersimpan di perangkat."
            return
        }
        viewModelScope.launch {
            _syncing.value = true
            val res = runCatching {
                container.launchReloadAllFromCloud(
                    clearLocalFirst = false,
                    pushPendingFirst = true,
                    skipIfRecentMs = 0L
                ).await()
            }.getOrElse { e ->
                _syncing.value = false
                _message.value = formatSyncError(e.message.orEmpty())
                return@launch
            }
            _syncing.value = false
            val txError = res.errors["Transaksi"]
            _message.value = when {
                txError != null && res.totalPulled == 0 -> formatSyncError(txError)
                res.errors.isNotEmpty() ->
                    "Sebagian gagal dimuat (${res.errors.keys.joinToString(", ")}): ${res.errors.values.first()}"
                else -> buildMessage(res.pushedTransactions, res.transactions)
            }
        }
    }

    private fun formatSyncError(raw: String): String = when {
        raw.contains("Unauthorized", ignoreCase = true) || raw.contains(" 401") ->
            "Sync gagal: Webhook Secret tidak cocok. Cek Pengaturan."
        raw.contains("WEBHOOK_URL", ignoreCase = true) || raw.contains("Webhook URL") ->
            "Sync gagal: URL Apps Script belum diatur. Buka Pengaturan."
        else -> "Sync gagal: $raw"
    }

    private fun buildMessage(pushed: Int, pulled: Int): String = when {
        pushed == 0 && pulled == 0 -> "Semua tersinkron"
        pushed > 0 && pulled > 0   -> "Upload $pushed, unduh $pulled"
        pushed > 0                 -> "$pushed transaksi diupload"
        else                       -> "$pulled transaksi diunduh"
    }

    fun consumeMessage() { _message.value = null }

    companion object {
        const val RECENT_LIMIT = 10

        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                HomeViewModel(
                    container = container,
                    repo = container.repository,
                    settings = container.settingsRepository
                ) as T
        }
    }
}
