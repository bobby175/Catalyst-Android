package com.catalyst.ai.data

import com.catalyst.ai.network.WebhookClient
import com.catalyst.ai.ui.AccountGroup
import com.catalyst.ai.ui.canonicalAccountName
import com.catalyst.ai.util.BankVaultCalculator
import com.catalyst.ai.util.currentMonthYM
import com.catalyst.ai.util.nowHHmm
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.Flow
import java.util.Locale

class BankVaultRepository(
    private val dao: BankVaultDao,
    private val txDao: TransactionDao,
    private val txRepo: TransactionRepository,
    private val settings: SettingsRepository,
    private val webhook: WebhookClient,
    private val pendingPockets: PendingIdStore,
    private val pendingDeposits: PendingIdStore
) {
    fun observeActivePockets(): Flow<List<BankPocketEntity>> = dao.observeActivePockets()

    fun observeAllDeposits(): Flow<List<BankDepositEntity>> = dao.observeAllDeposits()

    suspend fun getAllPockets(): List<BankPocketEntity> = dao.getAllPockets()

    suspend fun getAllDeposits(): List<BankDepositEntity> = dao.getAllDeposits()

    suspend fun findCashbackPocketForBank(bankName: String): BankPocketEntity? {
        val clean = bankName.trim()
        if (clean.isBlank()) return null
        val parent = BankVaultCalculator.parentBankOf(clean)
        return dao.findCashbackPocket(clean)
            ?: if (!parent.equals(clean, ignoreCase = true)) dao.findCashbackPocket(parent) else null
    }

    suspend fun upsertPocket(pocket: BankPocketEntity): Result<BankPocketEntity> = runCatching {
        val rawBank = BankVaultCalculator.parentBankOf(pocket.bankName)
        val cleanBank = canonicalAccountName(rawBank).ifBlank { rawBank.trim() }
        require(cleanBank.isNotBlank()) { "Nama bank tidak boleh kosong" }
        val cleanName = pocket.name.trim()
        require(cleanName.isNotBlank()) { "Nama kantong tidak boleh kosong" }

        settings.addAccount(cleanBank, AccountGroup.BANK)

        val clean = pocket.copy(
            bankName = cleanBank,
            name = cleanName,
            pocketType = pocket.pocketType.trim().uppercase().ifBlank { BankPocketEntity.TYPE_CUSTOM },
            icon = pocket.icon.ifBlank { "💰" },
            interestRatePa = pocket.interestRatePa.coerceAtLeast(0.0),
            taxRate = pocket.taxRate.coerceIn(0.0, 100.0),
            payoutDay = pocket.payoutDay.coerceIn(1, 28),
            autoTransferAmount = pocket.autoTransferAmount.coerceAtLeast(0.0),
            autoTransferDay = pocket.autoTransferDay.coerceIn(1, 28),
            autoTransferSourceAccount = pocket.autoTransferSourceAccount.trim().ifBlank { cleanBank },
            targetAmount = pocket.targetAmount.coerceAtLeast(0.0),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertPocket(clean)
        pushPocketToCloud(clean)
        clean
    }

    suspend fun deletePocket(id: String) {
        dao.deletePocket(id)
        pendingPockets.remove(id)
        if (webhook.isConfigured) {
            runCatching { webhook.deletePocket(id) }
        }
    }

    /**
     * Pasang preset 4 kantong Krom Bank secara idempoten (tidak membuat duplikat).
     * Mengembalikan jumlah kantong baru yang berhasil dipasang.
     */
    suspend fun installKromPresets(): Int {
        settings.addAccount("Krom Bank", AccountGroup.BANK)
        val existing = dao.getAllPockets()
            .filter { it.bankName.equals("Krom Bank", ignoreCase = true) && it.active }
        val currentYm = currentMonthYM()
        val todayDay = todayDayOfMonth()
        val presets = BankVaultCalculator.kromDefaultPresets(currentYm).map { preset ->
            // Jika dipasang setelah tgl 28, tandai bulan ini sudah lewat agar tidak langsung auto-post mendadak
            if (todayDay > preset.payoutDay) preset.copy(lastInterestMonth = currentYm) else preset
        }
        var created = 0
        for (preset in presets) {
            val dup = existing.any {
                it.name.equals(preset.name, ignoreCase = true) ||
                    (preset.pocketType == BankPocketEntity.TYPE_MAIN &&
                        it.pocketType.equals(BankPocketEntity.TYPE_MAIN, ignoreCase = true))
            }
            if (!dup) {
                dao.upsertPocket(preset)
                pushPocketToCloud(preset)
                created++
            }
        }
        return created
    }

    suspend fun transferBetweenPockets(
        fromAccount: String,
        toAccount: String,
        amount: Double,
        note: String = ""
    ): Result<Unit> = runCatching {
        require(fromAccount.isNotBlank() && toAccount.isNotBlank()) { "Kantong asal dan tujuan wajib diisi" }
        require(!fromAccount.equals(toAccount, ignoreCase = true)) { "Kantong asal dan tujuan tidak boleh sama" }
        require(amount > 0.0) { "Nominal transfer harus lebih dari 0" }
        val desc = note.trim().ifBlank { "Pindah saldo kantong $fromAccount → $toAccount #kantong" }
        txRepo.transfer(
            fromAkun = fromAccount,
            toAkun = toAccount,
            jumlah = amount,
            tanggal = todayIso(),
            deskripsi = desc,
            jam = nowHHmm(),
            notify = true,
            announce = true
        )
        Unit
    }

    suspend fun claimPocketInterest(
        pocketId: String,
        targetYm: String = currentMonthYM(),
        overrideNetAmount: Double? = null,
        announce: Boolean = true
    ): Result<Double> = runCatching {
        val pocket = dao.findPocketById(pocketId) ?: error("Kantong tidak ditemukan")
        val allTx = txDao.getAll()
        val breakdown = BankVaultCalculator.calculatePeriodInterest(
            accountName = pocket.accountName(),
            allTransactions = allTx,
            interestRatePa = pocket.interestRatePa,
            taxRate = pocket.taxRate,
            payoutDay = pocket.payoutDay,
            targetYm = targetYm
        )
        val amount = (overrideNetAmount ?: breakdown.net).coerceAtLeast(0.0)
        require(amount > 0.0) { "Estimasi bunga bersih Rp 0 (belum ada saldo mengendap)" }

        val txDate = todayIso()
        val rateText = formatRate(pocket.interestRatePa)
        val tx = TransactionEntity(
            tanggal = txDate,
            jam = nowHHmm(),
            tipe = "Pemasukan",
            kategori = "Investasi",
            akun = pocket.accountName(),
            merchant = "Bunga ${pocket.bankName}",
            deskripsi = "Bunga kantong ${pocket.name} ($rateText% p.a., pajak ${pocket.taxRate.toInt()}%, $targetYm) #bunga",
            jumlah = amount,
            sumber = "pocket-interest:${pocket.id}:$targetYm"
        )
        txRepo.saveAndSync(tx, notify = true, announce = announce)

        val updated = pocket.copy(
            lastInterestMonth = targetYm,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertPocket(updated)
        pushPocketToCloud(updated)
        amount
    }

    suspend fun openDeposit(
        deposit: BankDepositEntity,
        deductFromSource: Boolean = true
    ): Result<BankDepositEntity> = runCatching {
        val rawBank = BankVaultCalculator.parentBankOf(deposit.bankName)
        val cleanBank = canonicalAccountName(rawBank).ifBlank { rawBank.trim() }
        require(cleanBank.isNotBlank()) { "Nama bank tidak boleh kosong" }
        val cleanTitle = deposit.title.trim()
        require(cleanTitle.isNotBlank()) { "Nama deposito tidak boleh kosong" }
        require(deposit.principal > 0.0) { "Nominal pokok deposito harus lebih dari 0" }
        val safeDays = deposit.tenorDays.coerceAtLeast(1)
        val cleanStart = deposit.startDate.ifBlank { todayIso() }
        val cleanMaturity = BankVaultCalculator.computeMaturityDate(cleanStart, safeDays)
        val cleanSource = deposit.sourceAccount.trim().ifBlank { cleanBank }

        settings.addAccount(cleanBank, AccountGroup.BANK)

        val clean = deposit.copy(
            bankName = cleanBank,
            title = cleanTitle,
            sourceAccount = cleanSource,
            interestRatePa = deposit.interestRatePa.coerceAtLeast(0.0),
            taxRate = deposit.taxRate.coerceIn(0.0, 100.0),
            tenorDays = safeDays,
            tenorLabel = deposit.tenorLabel.trim().ifBlank { "$safeDays Hari" },
            startDate = cleanStart,
            maturityDate = cleanMaturity,
            rolloverMode = deposit.rolloverMode.trim().uppercase().ifBlank { BankDepositEntity.MODE_LIQUIDATE },
            status = BankDepositEntity.STATUS_ACTIVE,
            updatedAt = System.currentTimeMillis()
        )

        if (deductFromSource && !cleanSource.equals(clean.accountName(), ignoreCase = true)) {
            txRepo.transfer(
                fromAkun = cleanSource,
                toAkun = clean.accountName(),
                jumlah = clean.principal,
                tanggal = cleanStart,
                deskripsi = "Buka Deposito ${clean.title} (${clean.tenorLabel}, ${formatRate(clean.interestRatePa)}% p.a.) #deposito",
                jam = nowHHmm(),
                notify = true,
                announce = true
            )
        }

        dao.upsertDeposit(clean)
        pushDepositToCloud(clean)
        clean
    }

    suspend fun updateDeposit(deposit: BankDepositEntity): Result<BankDepositEntity> = runCatching {
        val updated = deposit.copy(
            title = deposit.title.trim().ifBlank { deposit.title },
            interestRatePa = deposit.interestRatePa.coerceAtLeast(0.0),
            taxRate = deposit.taxRate.coerceIn(0.0, 100.0),
            rolloverMode = deposit.rolloverMode.trim().uppercase().ifBlank { BankDepositEntity.MODE_LIQUIDATE },
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertDeposit(updated)
        pushDepositToCloud(updated)
        updated
    }

    suspend fun deleteDeposit(id: String) {
        dao.deleteDeposit(id)
        pendingDeposits.remove(id)
        if (webhook.isConfigured) {
            runCatching { webhook.deleteDeposit(id) }
        }
    }

    /** Pencairan awal (early break): pokok kembali ke rekening sumber, opsional catat bunga cair awal. */
    suspend fun breakDepositEarly(
        depositId: String,
        netInterestReceived: Double = 0.0
    ): Result<BankDepositEntity> = runCatching {
        val deposit = dao.findDepositById(depositId) ?: error("Deposito tidak ditemukan")
        require(deposit.status == BankDepositEntity.STATUS_ACTIVE) { "Deposito sudah tidak aktif" }
        val today = todayIso()

        if (deposit.principal > 0.0 && !deposit.accountName().equals(deposit.sourceAccount, ignoreCase = true)) {
            txRepo.transfer(
                fromAkun = deposit.accountName(),
                toAkun = deposit.sourceAccount,
                jumlah = deposit.principal,
                tanggal = today,
                deskripsi = "Pencairan Awal Deposito ${deposit.title} #deposito",
                jam = nowHHmm(),
                notify = true,
                announce = true
            )
        }

        val cleanInterest = netInterestReceived.coerceAtLeast(0.0)
        if (cleanInterest > 0.0) {
            val tx = TransactionEntity(
                tanggal = today,
                jam = nowHHmm(),
                tipe = "Pemasukan",
                kategori = "Investasi",
                akun = deposit.sourceAccount,
                merchant = "Bunga Deposito ${deposit.bankName}",
                deskripsi = "Bunga cair awal deposito ${deposit.title} (bersih) #deposito",
                jumlah = cleanInterest,
                sumber = "deposit-break:${deposit.id}"
            )
            txRepo.saveAndSync(tx, notify = true, announce = true)
        }

        val updated = deposit.copy(
            status = BankDepositEntity.STATUS_BROKEN,
            earnedInterestNet = deposit.earnedInterestNet + cleanInterest,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertDeposit(updated)
        pushDepositToCloud(updated)
        updated
    }

    suspend fun matureDepositNow(depositId: String): Result<BankDepositEntity> = runCatching {
        val deposit = dao.findDepositById(depositId) ?: error("Deposito tidak ditemukan")
        require(deposit.status == BankDepositEntity.STATUS_ACTIVE) { "Deposito sudah tidak aktif" }
        val (updated, _) = processSingleMaturity(deposit, announce = true)
        updated
    }

    private suspend fun processSingleMaturity(
        deposit: BankDepositEntity,
        announce: Boolean
    ): Pair<BankDepositEntity, Double> {
        val yield = BankVaultCalculator.calculateDepositYield(deposit, today = deposit.maturityDate)
        val net = yield.netInterest
        val eventDate = deposit.maturityDate.ifBlank { todayIso() }
        val rateText = formatRate(deposit.interestRatePa)

        val updated = when (deposit.rolloverMode.uppercase()) {
            BankDepositEntity.MODE_ARO -> {
                if (net >= 1.0) {
                    txRepo.saveAndSync(
                        TransactionEntity(
                            tanggal = eventDate,
                            jam = "08:00",
                            tipe = "Pemasukan",
                            kategori = "Investasi",
                            akun = deposit.sourceAccount,
                            merchant = "Bunga Deposito ${deposit.bankName}",
                            deskripsi = "Bunga ARO ${deposit.title} (${deposit.tenorLabel}, $rateText% - pajak ${deposit.taxRate.toInt()}%) #deposito",
                            jumlah = net,
                            sumber = "deposit-aro:${deposit.id}:$eventDate"
                        ),
                        notify = true,
                        announce = announce
                    )
                }
                val nextMaturity = BankVaultCalculator.computeMaturityDate(eventDate, deposit.tenorDays)
                deposit.copy(
                    startDate = eventDate,
                    maturityDate = nextMaturity,
                    earnedInterestNet = deposit.earnedInterestNet + net,
                    updatedAt = System.currentTimeMillis()
                )
            }

            BankDepositEntity.MODE_ARO_PLUS -> {
                if (net >= 1.0) {
                    txRepo.saveAndSync(
                        TransactionEntity(
                            tanggal = eventDate,
                            jam = "08:00",
                            tipe = "Pemasukan",
                            kategori = "Investasi",
                            akun = deposit.accountName(),
                            merchant = "Bunga Deposito ${deposit.bankName}",
                            deskripsi = "Bunga ARO+ digulung ${deposit.title} (${deposit.tenorLabel}, $rateText% - pajak ${deposit.taxRate.toInt()}%) #deposito",
                            jumlah = net,
                            sumber = "deposit-aroplus:${deposit.id}:$eventDate"
                        ),
                        notify = true,
                        announce = announce
                    )
                }
                val nextMaturity = BankVaultCalculator.computeMaturityDate(eventDate, deposit.tenorDays)
                deposit.copy(
                    principal = deposit.principal + net,
                    startDate = eventDate,
                    maturityDate = nextMaturity,
                    earnedInterestNet = deposit.earnedInterestNet + net,
                    updatedAt = System.currentTimeMillis()
                )
            }

            else -> {
                if (net >= 1.0) {
                    txRepo.saveAndSync(
                        TransactionEntity(
                            tanggal = eventDate,
                            jam = "08:00",
                            tipe = "Pemasukan",
                            kategori = "Investasi",
                            akun = deposit.sourceAccount,
                            merchant = "Bunga Deposito ${deposit.bankName}",
                            deskripsi = "Bunga cair ${deposit.title} (${deposit.tenorLabel}, $rateText% - pajak ${deposit.taxRate.toInt()}%) #deposito",
                            jumlah = net,
                            sumber = "deposit-mature:${deposit.id}:$eventDate"
                        ),
                        notify = true,
                        announce = announce
                    )
                }
                if (deposit.principal > 0.0 && !deposit.accountName().equals(deposit.sourceAccount, ignoreCase = true)) {
                    txRepo.transfer(
                        fromAkun = deposit.accountName(),
                        toAkun = deposit.sourceAccount,
                        jumlah = deposit.principal,
                        tanggal = eventDate,
                        deskripsi = "Cair Pokok Deposito ${deposit.title} #deposito",
                        jam = "08:00",
                        notify = true,
                        announce = announce
                    )
                }
                deposit.copy(
                    status = BankDepositEntity.STATUS_MATURED,
                    earnedInterestNet = deposit.earnedInterestNet + net,
                    updatedAt = System.currentTimeMillis()
                )
            }
        }

        dao.upsertDeposit(updated)
        pushDepositToCloud(updated)
        return updated to net
    }

    /**
     * Eksekusi otomatis semua jadwal jatuh tempo:
     * 1. Auto-Debit / Auto-Topup bulanan antar kantong (mis. Emergency tgl 1, Tabungan Nikah tgl 25)
     * 2. Pembagian bunga bulanan tiap tanggal 28 (dipotong pajak 20%)
     * 3. Jatuh tempo Deposito (LIQUIDATE / ARO / ARO+)
     */
    suspend fun runDueJobs(): AutoRecordSummary {
        val today = todayIso()
        val currentYm = currentMonthYM()
        val todayDay = todayDayOfMonth()
        var summary = AutoRecordSummary()

        // 1) Auto-debit bulanan antar kantong
        val pockets = dao.getAllPockets().filter { it.active }
        val balances = txRepo.observeAccountBalancesSnapshot()
            .associate { it.akun.lowercase() to it.saldo }
            .toMutableMap()

        for (pocket in pockets) {
            if (!pocket.autoTransferEnabled || pocket.autoTransferAmount <= 0.0) continue
            if (todayDay < pocket.autoTransferDay) continue
            if (pocket.lastAutoTransferMonth == currentYm) continue

            val src = pocket.autoTransferSourceAccount.ifBlank { pocket.bankName }
            val dst = pocket.accountName()
            if (src.equals(dst, ignoreCase = true)) continue

            val srcBal = balances[src.lowercase()] ?: 0.0
            if (srcBal < pocket.autoTransferAmount) continue

            val txDate = "%s-%02d".format(Locale.US, currentYm, pocket.autoTransferDay.coerceIn(1, 28))
            runCatching {
                txRepo.transfer(
                    fromAkun = src,
                    toAkun = dst,
                    jumlah = pocket.autoTransferAmount,
                    tanggal = txDate,
                    deskripsi = "Auto-debit bulanan ke ${pocket.name} #kantong #auto",
                    jam = "07:00",
                    notify = true,
                    announce = false
                )
                balances[src.lowercase()] = srcBal - pocket.autoTransferAmount
                balances[dst.lowercase()] = (balances[dst.lowercase()] ?: 0.0) + pocket.autoTransferAmount
                val updated = pocket.copy(
                    lastAutoTransferMonth = currentYm,
                    updatedAt = System.currentTimeMillis()
                )
                dao.upsertPocket(updated)
                pushPocketToCloud(updated)
                summary += AutoRecordSummary(count = 1, saved = pocket.autoTransferAmount)
            }
        }

        // 2) Pembagian bunga bulanan tiap tanggal payoutDay (default tgl 28)
        val refreshedPockets = dao.getAllPockets().filter { it.active }
        val allTx = txDao.getAll()
        for (pocket in refreshedPockets) {
            if (pocket.interestRatePa <= 0.0 || !pocket.autoPostInterest) continue
            if (todayDay < pocket.payoutDay) continue
            if (pocket.lastInterestMonth == currentYm) continue

            val breakdown = BankVaultCalculator.calculatePeriodInterest(
                accountName = pocket.accountName(),
                allTransactions = allTx,
                interestRatePa = pocket.interestRatePa,
                taxRate = pocket.taxRate,
                payoutDay = pocket.payoutDay,
                targetYm = currentYm
            )
            if (breakdown.net < 1.0) continue

            val txDate = "%s-%02d".format(Locale.US, currentYm, pocket.payoutDay.coerceIn(1, 28))
            val rateText = formatRate(pocket.interestRatePa)
            runCatching {
                txRepo.saveAndSync(
                    TransactionEntity(
                        tanggal = txDate,
                        jam = "08:00",
                        tipe = "Pemasukan",
                        kategori = "Investasi",
                        akun = pocket.accountName(),
                        merchant = "Bunga ${pocket.bankName}",
                        deskripsi = "Bunga bulanan ${pocket.name} ($rateText% p.a. - pajak ${pocket.taxRate.toInt()}%, ${breakdown.days} hr) #bunga #auto",
                        jumlah = breakdown.net,
                        sumber = "pocket-interest:${pocket.id}:$currentYm"
                    ),
                    notify = true,
                    announce = false
                )
                val updated = pocket.copy(
                    lastInterestMonth = currentYm,
                    updatedAt = System.currentTimeMillis()
                )
                dao.upsertPocket(updated)
                pushPocketToCloud(updated)
                summary += AutoRecordSummary(count = 1, income = breakdown.net)
            }
        }

        // 3) Jatuh tempo Deposito (maks 12 siklus per panggilan sebagai pengaman)
        val activeDeposits = dao.getAllDeposits().filter { it.status == BankDepositEntity.STATUS_ACTIVE }
        for (initial in activeDeposits) {
            var current = initial
            var guard = 0
            while (current.status == BankDepositEntity.STATUS_ACTIVE &&
                current.maturityDate.isNotBlank() &&
                today >= current.maturityDate &&
                guard < 12
            ) {
                val res = runCatching { processSingleMaturity(current, announce = false) }.getOrNull() ?: break
                current = res.first
                val net = res.second
                summary += AutoRecordSummary(count = 1, income = net)
                guard++
            }
        }

        return summary
    }

    // ---------- Cloud Sync ----------

    private suspend fun pushPocketToCloud(item: BankPocketEntity): Boolean {
        val ok = webhook.isConfigured &&
            runCatching { webhook.syncPocket(item.toDto()) }.getOrDefault(false)
        if (ok) pendingPockets.remove(item.id) else pendingPockets.add(item.id)
        return ok
    }

    private suspend fun pushDepositToCloud(item: BankDepositEntity): Boolean {
        val ok = webhook.isConfigured &&
            runCatching { webhook.syncDeposit(item.toDto()) }.getOrDefault(false)
        if (ok) pendingDeposits.remove(item.id) else pendingDeposits.add(item.id)
        return ok
    }

    suspend fun clearLocal() {
        pendingPockets.resetForNewBackend()
        pendingDeposits.resetForNewBackend()
        dao.deleteAllPockets()
        dao.deleteAllDeposits()
    }

    suspend fun pushPending(): Int {
        if (!webhook.isConfigured) return 0
        pendingPockets.seedOnce(dao.getAllPockets().map { it.id })
        pendingDeposits.seedOnce(dao.getAllDeposits().map { it.id })
        var pushed = 0
        for (id in pendingPockets.all()) {
            val local = dao.findPocketById(id)
            if (local == null) {
                pendingPockets.remove(id)
            } else if (pushPocketToCloud(local)) {
                pushed++
            }
        }
        for (id in pendingDeposits.all()) {
            val local = dao.findDepositById(id)
            if (local == null) {
                pendingDeposits.remove(id)
            } else if (pushDepositToCloud(local)) {
                pushed++
            }
        }
        return pushed
    }

    suspend fun applyRemotePockets(remote: List<BankPocketDto>): Int {
        val valid = remote
            .map { it.copy(id = it.id.trim()) }
            .filter { it.id.isNotBlank() && it.bankName.isNotBlank() && it.name.isNotBlank() }
        val remoteIds = valid.mapTo(HashSet()) { it.id }
        val stillPending = pendingPockets.all()
        dao.getAllPockets()
            .filter { it.id !in remoteIds && it.id !in stillPending }
            .forEach { dao.deletePocket(it.id) }

        var added = 0
        for (dto in valid) {
            val existing = dao.findPocketById(dto.id)
            if (existing == null) {
                dao.upsertPocket(dto.toEntity())
                added++
            } else {
                dao.upsertPocket(dto.toEntity().copy(createdAt = existing.createdAt))
            }
        }
        return added
    }

    suspend fun applyRemoteDeposits(remote: List<BankDepositDto>): Int {
        val valid = remote
            .map { it.copy(id = it.id.trim()) }
            .filter { it.id.isNotBlank() && it.bankName.isNotBlank() && it.title.isNotBlank() }
        val remoteIds = valid.mapTo(HashSet()) { it.id }
        val stillPending = pendingDeposits.all()
        dao.getAllDeposits()
            .filter { it.id !in remoteIds && it.id !in stillPending }
            .forEach { dao.deleteDeposit(it.id) }

        var added = 0
        for (dto in valid) {
            val existing = dao.findDepositById(dto.id)
            if (existing == null) {
                dao.upsertDeposit(dto.toEntity())
                added++
            } else {
                dao.upsertDeposit(dto.toEntity().copy(createdAt = existing.createdAt))
            }
        }
        return added
    }

    private fun todayDayOfMonth(): Int =
        todayIso().takeLast(2).toIntOrNull()?.coerceIn(1, 31) ?: 1

    private fun formatRate(rate: Double): String =
        if (rate % 1.0 == 0.0) rate.toInt().toString()
        else String.format(Locale.US, "%.2f", rate).trimEnd('0').trimEnd('.')
}
