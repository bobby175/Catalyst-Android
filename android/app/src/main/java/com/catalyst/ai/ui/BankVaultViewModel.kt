package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.BankDepositEntity
import com.catalyst.ai.data.BankPocketEntity
import com.catalyst.ai.util.BankVaultCalculator
import com.catalyst.ai.util.DepositYieldSummary
import com.catalyst.ai.util.InterestBreakdown
import com.catalyst.ai.util.currentMonthYM
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BankVaultBadge(
    val pocketCount: Int = 0,
    val activeDepositCount: Int = 0
) {
    val hasVault: Boolean get() = pocketCount > 0 || activeDepositCount > 0

    fun shortLabel(): String = buildList {
        if (pocketCount > 0) add("$pocketCount Kantong")
        if (activeDepositCount > 0) add("$activeDepositCount Dep")
    }.joinToString(" · ")
}

data class BankVaultSummaryItem(
    val bankName: String,
    val pocketCount: Int,
    val activeDepositCount: Int,
    val liquidBalance: Double,
    val lockedBalance: Double,
    val estimatedMonthlyInterestNet: Double
) {
    val totalBalance: Double get() = liquidBalance + lockedBalance
}

data class PocketUiItem(
    val pocket: BankPocketEntity,
    val accountName: String,
    val balance: Double,
    val estimatedMonthlyInterest: InterestBreakdown,
    val dueInterestBreakdown: InterestBreakdown?,
    val targetProgress: Float
)

data class DepositUiItem(
    val deposit: BankDepositEntity,
    val yield: DepositYieldSummary,
    val isDue: Boolean
)

data class VaultScheduleItem(
    val id: String,
    val daySort: Int,
    val badge: String,
    val title: String,
    val subtitle: String,
    val amountText: String,
    val isPositive: Boolean,
    val kind: String // "AUTO_TRANSFER" | "INTEREST" | "DEPOSIT"
)

data class BankVaultUiState(
    val selectedBank: String = "Krom Bank",
    val availableBanks: List<String> = DEFAULT_DIGITAL_BANKS,
    val bankSummaries: List<BankVaultSummaryItem> = emptyList(),
    val pockets: List<PocketUiItem> = emptyList(),
    val activeDeposits: List<DepositUiItem> = emptyList(),
    val historyDeposits: List<DepositUiItem> = emptyList(),
    val scheduleItems: List<VaultScheduleItem> = emptyList(),
    val liquidBalance: Double = 0.0,
    val lockedBalance: Double = 0.0,
    val totalBalance: Double = 0.0,
    val estimatedMonthlyInterestNet: Double = 0.0,
    val totalAllBanksBalance: Double = 0.0,
    val totalAllPocketsCount: Int = 0,
    val totalAllActiveDepositsCount: Int = 0,
    val hideBalance: Boolean = false
) {
    companion object {
        val DEFAULT_DIGITAL_BANKS = listOf(
            "Krom Bank", "Bank Jago", "SeaBank", "Blu by BCA", "Bank Saqu",
            "Superbank", "Jenius", "Bank Neo (BNC)", "Allo Bank",
            "BCA", "Mandiri", "BRI", "BNI"
        )
    }
}

class BankVaultViewModel(
    private val container: AppContainer,
    initialBank: String = ""
) : ViewModel() {

    private val vaultRepo = container.bankVaultRepository
    private val txRepo = container.repository
    private val settingsRepo = container.settingsRepository

    private val _selectedBank = MutableStateFlow(
        BankVaultCalculator.parentBankOf(initialBank).ifBlank { "Krom Bank" }
    )
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy

    val uiState: StateFlow<BankVaultUiState> = combine(
        _selectedBank,
        vaultRepo.observeActivePockets(),
        vaultRepo.observeAllDeposits(),
        txRepo.observeAll(),
        settingsRepo.settings
    ) { selectedRaw, allPockets, allDeposits, allTxs, appSettings ->
        val today = todayIso()
        val currentYm = currentMonthYM()
        val todayDay = today.takeLast(2).toIntOrNull() ?: 1

        // Hitung saldo aktual per akun dari semua transaksi
        val balanceByAccount = HashMap<String, Double>()
        for (tx in allTxs) {
            val key = tx.akun.trim().lowercase()
            val signed = if (tx.tipe.equals("Pemasukan", ignoreCase = true)) tx.jumlah else -tx.jumlah
            balanceByAccount[key] = (balanceByAccount[key] ?: 0.0) + signed
        }

        // Kumpulan bank yang tersedia untuk dipilih
        val bankSet = LinkedHashSet<String>()
        bankSet.add(selectedRaw.ifBlank { "Krom Bank" })
        allPockets.forEach { bankSet.add(it.bankName) }
        allDeposits.forEach { bankSet.add(it.bankName) }
        appSettings.addedAccounts.forEach { acc ->
            val parent = BankVaultCalculator.parentBankOf(acc)
            val grp = styleForAccount(parent).group
            if (grp == AccountGroup.DIGITAL_BANK || grp == AccountGroup.BANK) {
                bankSet.add(parent)
            }
        }
        BankVaultUiState.DEFAULT_DIGITAL_BANKS.forEach { bankSet.add(it) }

        val selectedBank = selectedRaw.ifBlank {
            allPockets.firstOrNull()?.bankName
                ?: allDeposits.firstOrNull()?.bankName
                ?: "Krom Bank"
        }

        // Ringkasan per bank yang memiliki kantong/deposito
        val vaultBanks = (allPockets.map { it.bankName } + allDeposits.map { it.bankName })
            .distinctBy { it.lowercase() }
        val bankSummaries = vaultBanks.map { bank ->
            val bPockets = allPockets.filter { it.bankName.equals(bank, ignoreCase = true) }
            val bActiveDeps = allDeposits.filter {
                it.bankName.equals(bank, ignoreCase = true) && it.status == BankDepositEntity.STATUS_ACTIVE
            }
            val liquid = if (bPockets.isEmpty()) {
                balanceByAccount[bank.lowercase()] ?: 0.0
            } else {
                bPockets.sumOf { balanceByAccount[it.accountName().lowercase()] ?: 0.0 }
            }
            val locked = bActiveDeps.sumOf { it.principal }
            val estInt = bPockets.sumOf { p ->
                val bal = balanceByAccount[p.accountName().lowercase()] ?: 0.0
                BankVaultCalculator.estimateMonthlyInterest(bal, p.interestRatePa, p.taxRate, 30).net
            }
            BankVaultSummaryItem(
                bankName = bank,
                pocketCount = bPockets.size,
                activeDepositCount = bActiveDeps.size,
                liquidBalance = liquid,
                lockedBalance = locked,
                estimatedMonthlyInterestNet = estInt
            )
        }.sortedByDescending { it.totalBalance }

        // Detail bank terpilih
        val bankPockets = allPockets.filter { it.bankName.equals(selectedBank, ignoreCase = true) }
        val pocketItems = bankPockets.map { pocket ->
            val accName = pocket.accountName()
            val bal = balanceByAccount[accName.lowercase()] ?: 0.0
            val est = BankVaultCalculator.estimateMonthlyInterest(bal, pocket.interestRatePa, pocket.taxRate, 30)
            val due = if (pocket.interestRatePa > 0.0 &&
                todayDay >= pocket.payoutDay &&
                pocket.lastInterestMonth != currentYm
            ) {
                BankVaultCalculator.calculatePeriodInterest(
                    accountName = accName,
                    allTransactions = allTxs,
                    interestRatePa = pocket.interestRatePa,
                    taxRate = pocket.taxRate,
                    payoutDay = pocket.payoutDay,
                    targetYm = currentYm
                ).takeIf { it.net >= 1.0 }
            } else null
            val progress = if (pocket.targetAmount > 0.0) {
                (bal / pocket.targetAmount).toFloat().coerceIn(0f, 1f)
            } else 0f
            PocketUiItem(
                pocket = pocket,
                accountName = accName,
                balance = bal,
                estimatedMonthlyInterest = est,
                dueInterestBreakdown = due,
                targetProgress = progress
            )
        }

        val bankDeposits = allDeposits.filter { it.bankName.equals(selectedBank, ignoreCase = true) }
        val activeDepItems = bankDeposits
            .filter { it.status == BankDepositEntity.STATUS_ACTIVE }
            .map { dep ->
                val y = BankVaultCalculator.calculateDepositYield(dep, today)
                DepositUiItem(
                    deposit = dep,
                    yield = y,
                    isDue = dep.maturityDate.isNotBlank() && today >= dep.maturityDate
                )
            }
            .sortedBy { it.deposit.maturityDate }

        val historyDepItems = bankDeposits
            .filter { it.status != BankDepositEntity.STATUS_ACTIVE }
            .map { dep ->
                DepositUiItem(
                    deposit = dep,
                    yield = BankVaultCalculator.calculateDepositYield(dep, today),
                    isDue = false
                )
            }
            .sortedByDescending { it.deposit.updatedAt }

        val liquidTotal = if (pocketItems.isEmpty()) {
            balanceByAccount[selectedBank.lowercase()] ?: 0.0
        } else {
            pocketItems.sumOf { it.balance }
        }
        val lockedTotal = activeDepItems.sumOf { it.deposit.principal }
        val estMonthlyNet = pocketItems.sumOf { it.estimatedMonthlyInterest.net }

        // Bangun daftar Jadwal untuk bank terpilih
        val schedules = ArrayList<VaultScheduleItem>()
        pocketItems.forEach { item ->
            val p = item.pocket
            if (p.autoTransferEnabled && p.autoTransferAmount > 0.0) {
                val doneThisMonth = p.lastAutoTransferMonth == currentYm
                schedules.add(
                    VaultScheduleItem(
                        id = "auto_${p.id}",
                        daySort = p.autoTransferDay,
                        badge = "Tgl ${p.autoTransferDay}",
                        title = "Auto-Debit → ${p.name}",
                        subtitle = "Dari ${p.autoTransferSourceAccount.ifBlank { p.bankName }}" +
                            if (doneThisMonth) " · Sudah jalan bulan ini" else " · Rutin tiap bulan",
                        amountText = com.catalyst.ai.util.formatRupiah(p.autoTransferAmount),
                        isPositive = false,
                        kind = "AUTO_TRANSFER"
                    )
                )
            }
        }
        val byPayoutDay = pocketItems.filter { it.pocket.interestRatePa > 0.0 }
            .groupBy { it.pocket.payoutDay }
        byPayoutDay.forEach { (day, list) ->
            val sumNet = list.sumOf { it.estimatedMonthlyInterest.net }
            schedules.add(
                VaultScheduleItem(
                    id = "int_$day",
                    daySort = day,
                    badge = "Tgl $day",
                    title = "Bunga ${list.size} Kantong",
                    subtitle = "Estimasi bersih setelah pajak ${list.first().pocket.taxRate.toInt()}% (saldo harian)",
                    amountText = "+${com.catalyst.ai.util.formatRupiah(sumNet)}",
                    isPositive = true,
                    kind = "INTEREST"
                )
            )
        }
        activeDepItems.forEach { item ->
            val d = item.deposit
            val modeLabel = when (d.rolloverMode) {
                BankDepositEntity.MODE_ARO -> "ARO (Pokok diperpanjang)"
                BankDepositEntity.MODE_ARO_PLUS -> "ARO+ (Pokok+Bunga digulung)"
                else -> "Cair ke ${d.sourceAccount}"
            }
            schedules.add(
                VaultScheduleItem(
                    id = "dep_${d.id}",
                    daySort = 100 + item.yield.daysRemaining,
                    badge = if (item.isDue) "HARI INI" else "${item.yield.daysRemaining} hr lagi",
                    title = "Jatuh Tempo: ${d.title}",
                    subtitle = "${com.catalyst.ai.util.formatTanggalReadable(d.maturityDate)} · $modeLabel",
                    amountText = "+${com.catalyst.ai.util.formatRupiah(item.yield.netInterest)}",
                    isPositive = true,
                    kind = "DEPOSIT"
                )
            )
        }

        BankVaultUiState(
            selectedBank = selectedBank,
            availableBanks = bankSet.toList(),
            bankSummaries = bankSummaries,
            pockets = pocketItems,
            activeDeposits = activeDepItems,
            historyDeposits = historyDepItems,
            scheduleItems = schedules.sortedBy { it.daySort },
            liquidBalance = liquidTotal,
            lockedBalance = lockedTotal,
            totalBalance = liquidTotal + lockedTotal,
            estimatedMonthlyInterestNet = estMonthlyNet,
            totalAllBanksBalance = bankSummaries.sumOf { it.totalBalance },
            totalAllPocketsCount = allPockets.size,
            totalAllActiveDepositsCount = allDeposits.count { it.status == BankDepositEntity.STATUS_ACTIVE },
            hideBalance = appSettings.hideBalance
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, BankVaultUiState())

    fun selectBank(bank: String) {
        val clean = BankVaultCalculator.parentBankOf(bank)
        if (clean.isNotBlank()) _selectedBank.value = clean
    }

    fun installKromPresets() {
        viewModelScope.launch {
            _busy.value = true
            val count = runCatching { vaultRepo.installKromPresets() }.getOrDefault(0)
            _busy.value = false
            _selectedBank.value = "Krom Bank"
            _message.value = if (count > 0) {
                "✨ $count kantong preset Krom Bank berhasil dipasang!"
            } else {
                "Semua preset kantong Krom Bank sudah terpasang."
            }
        }
    }

    fun savePocket(pocket: BankPocketEntity) {
        viewModelScope.launch {
            _busy.value = true
            val res = vaultRepo.upsertPocket(pocket)
            _busy.value = false
            _message.value = res.fold(
                onSuccess = { "Kantong \"${it.name}\" tersimpan." },
                onFailure = { it.message ?: "Gagal menyimpan kantong." }
            )
        }
    }

    fun deletePocket(id: String) {
        viewModelScope.launch {
            vaultRepo.deletePocket(id)
            _message.value = "Kantong dihapus (riwayat transaksi tetap aman)."
        }
    }

    fun transferBetweenPockets(fromAccount: String, toAccount: String, amount: Double, note: String) {
        viewModelScope.launch {
            _busy.value = true
            val res = vaultRepo.transferBetweenPockets(fromAccount, toAccount, amount, note)
            _busy.value = false
            _message.value = res.fold(
                onSuccess = { "Berhasil pindah ${com.catalyst.ai.util.formatRupiah(amount)} antar kantong." },
                onFailure = { it.message ?: "Gagal memindahkan saldo." }
            )
        }
    }

    fun claimPocketInterest(pocketId: String, overrideNet: Double? = null) {
        viewModelScope.launch {
            _busy.value = true
            val res = vaultRepo.claimPocketInterest(pocketId, overrideNetAmount = overrideNet)
            _busy.value = false
            _message.value = res.fold(
                onSuccess = { "✨ Bunga ${com.catalyst.ai.util.formatRupiah(it)} berhasil dicatat!" },
                onFailure = { it.message ?: "Gagal mencatat bunga." }
            )
        }
    }

    fun openDeposit(deposit: BankDepositEntity, deductFromSource: Boolean) {
        viewModelScope.launch {
            _busy.value = true
            val res = vaultRepo.openDeposit(deposit, deductFromSource)
            _busy.value = false
            _message.value = res.fold(
                onSuccess = { "🔒 Deposito \"${it.title}\" dibuka hingga ${com.catalyst.ai.util.formatTanggalReadable(it.maturityDate)}." },
                onFailure = { it.message ?: "Gagal membuka deposito." }
            )
        }
    }

    fun updateDeposit(deposit: BankDepositEntity) {
        viewModelScope.launch {
            _busy.value = true
            val res = vaultRepo.updateDeposit(deposit)
            _busy.value = false
            _message.value = res.fold(
                onSuccess = { "Deposito \"${it.title}\" diperbarui." },
                onFailure = { it.message ?: "Gagal memperbarui deposito." }
            )
        }
    }

    fun deleteDeposit(id: String) {
        viewModelScope.launch {
            vaultRepo.deleteDeposit(id)
            _message.value = "Data deposito dihapus."
        }
    }

    fun breakDepositEarly(depositId: String, netInterest: Double) {
        viewModelScope.launch {
            _busy.value = true
            val res = vaultRepo.breakDepositEarly(depositId, netInterest)
            _busy.value = false
            _message.value = res.fold(
                onSuccess = { "Deposito \"${it.title}\" dicairkan awal ke ${it.sourceAccount}." },
                onFailure = { it.message ?: "Gagal mencairkan deposito." }
            )
        }
    }

    fun matureDepositNow(depositId: String) {
        viewModelScope.launch {
            _busy.value = true
            val res = vaultRepo.matureDepositNow(depositId)
            _busy.value = false
            _message.value = res.fold(
                onSuccess = { "✨ Jatuh tempo \"${it.title}\" diproses!" },
                onFailure = { it.message ?: "Gagal memproses jatuh tempo." }
            )
        }
    }

    fun runDueJobsNow() {
        viewModelScope.launch {
            _busy.value = true
            val summary = runCatching { vaultRepo.runDueJobs() }.getOrNull()
            _busy.value = false
            _message.value = when {
                summary == null -> "Gagal memeriksa jadwal otomatis."
                summary.isEmpty -> "Semua jadwal (auto-debit, bunga tgl 28, deposito) sudah up-to-date."
                else -> "⚡ ${summary.count} jadwal dieksekusi (Bunga/Cair: ${com.catalyst.ai.util.formatRupiah(summary.income)}, Auto-Debit: ${com.catalyst.ai.util.formatRupiah(summary.saved)})."
            }
        }
    }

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
        val cleanAcc = accountName.trim().ifBlank { _selectedBank.value }
        val isPositive = diff > 0.0
        val tx = com.catalyst.ai.data.TransactionEntity(
            id = java.util.UUID.randomUUID().toString(),
            tanggal = todayIso(),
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
            _busy.value = true
            runCatching {
                txRepo.saveAndSync(tx, notify = false, announce = false)
            }.onSuccess {
                _message.value = "Saldo $cleanAcc disesuaikan ke ${com.catalyst.ai.util.formatRupiah(targetBalance)} ✓"
            }.onFailure { err ->
                _message.value = err.message ?: "Gagal menyesuaikan saldo."
            }
            _busy.value = false
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    companion object {
        fun factory(container: AppContainer, initialBank: String = "") = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                BankVaultViewModel(container, initialBank) as T
        }
    }
}
