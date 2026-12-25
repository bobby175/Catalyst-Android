package com.catalyst.ai.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
data class AppBackup(
    val app: String = "Catalyst",
    val formatVersion: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val settings: AppSettings,
    val transactions: List<TransactionEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val goalContributions: List<GoalContributionEntity> = emptyList(),
    val recurringRules: List<RecurringRuleEntity> = emptyList(),
    val debts: List<DebtEntity> = emptyList(),
    val debtPayments: List<DebtPaymentEntity> = emptyList(),
    val envelopes: List<ReceptionEnvelopeEntity> = emptyList(),
    val gifts: List<ReceptionGiftEntity> = emptyList(),
    val cryptoAssets: List<CryptoAssetEntity> = emptyList(),
    val bankPockets: List<BankPocketEntity> = emptyList(),
    val bankDeposits: List<BankDepositEntity> = emptyList(),
    val businessTransactions: List<BusinessTransactionEntity> = emptyList(),
    val creditCards: List<CreditCardEntity> = emptyList(),
    val creditInstallments: List<CreditInstallmentEntity> = emptyList()
)

class BackupManager(
    private val context: Context,
    private val database: AppDatabase,
    private val settings: SettingsRepository
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private suspend fun createBackupPayload(): String {
        val backup = AppBackup(
            settings = settings.get(),
            transactions = database.transactionDao().getAll(),
            budgets = database.budgetDao().getAll(),
            goals = database.goalDao().getAll(),
            goalContributions = database.goalDao().getAllContributions(),
            recurringRules = database.recurringDao().getAll(),
            debts = database.debtDao().getAll(),
            debtPayments = database.debtDao().getAllPayments(),
            envelopes = database.envelopeDao().getAll(),
            gifts = database.giftDao().getAll(),
            cryptoAssets = database.cryptoDao().getAll(),
            bankPockets = database.bankVaultDao().getAllPockets(),
            bankDeposits = database.bankVaultDao().getAllDeposits(),
            businessTransactions = database.businessDao().getAll(),
            creditCards = database.creditCardDao().getAllCards(),
            creditInstallments = database.creditCardDao().getAllInstallments()
        )
        return json.encodeToString(backup)
    }

    suspend fun writeTo(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = createBackupPayload()
            context.contentResolver.openOutputStream(uri, "wt").use { output ->
                requireNotNull(output) { "Tidak bisa membuka tujuan backup" }
                output.bufferedWriter().use { it.write(payload) }
            }
        }
    }

    /**
     * Buat file backup sementara di cache/exports lalu kembalikan Intent Share
     * agar user bisa langsung memilih aplikasi Google Drive untuk upload.
     */
    suspend fun buildDriveShareIntent(): Result<Intent> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = createBackupPayload()
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            val file = File(exportDir, "catalyst-backup-$timestamp.json")
            file.writeText(payload)

            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Backup Catalyst ($timestamp)")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Backup database lokal Catalyst ($timestamp). Simpan di Google Drive pribadi."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            Intent.createChooser(intent, "Simpan Backup ke Google Drive")
        }
    }

    suspend fun restoreFrom(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = context.contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "Tidak bisa membuka file backup" }
                input.bufferedReader().use { it.readText() }
            }
            restoreFromJsonString(payload)
        }
    }

    suspend fun restoreFromJsonString(payload: String) {
        val backup = json.decodeFromString<AppBackup>(payload)
        require(
            backup.app in setOf("Catalyst", "NusaCash", "Catat Keuangan") &&
                backup.formatVersion == 1
        ) {
            "Format file backup tidak didukung"
        }

        database.withTransaction {
            database.goalDao().deleteAllContributions()
            database.transactionDao().deleteAll()
            database.budgetDao().deleteAll()
            database.goalDao().deleteAll()
            database.recurringDao().deleteAll()
            database.debtDao().deleteAllPayments()
            database.debtDao().deleteAll()
            database.envelopeDao().deleteAll()
            database.giftDao().deleteAll()
            database.cryptoDao().deleteAll()
            database.bankVaultDao().deleteAllPockets()
            database.bankVaultDao().deleteAllDeposits()
            database.businessDao().deleteAll()
            database.creditCardDao().clearInstallments()
            database.creditCardDao().clearCards()

            backup.transactions.forEach { database.transactionDao().upsert(it) }
            backup.budgets.forEach { database.budgetDao().upsert(it) }
            backup.goals.forEach { database.goalDao().upsert(it) }
            backup.goalContributions.forEach { database.goalDao().insertContribution(it) }
            backup.recurringRules.forEach { database.recurringDao().upsert(it) }
            backup.debts.forEach { database.debtDao().upsert(it) }
            backup.debtPayments.forEach { database.debtDao().upsertPayment(it) }
            backup.envelopes.forEach { database.envelopeDao().upsert(it) }
            backup.gifts.forEach { database.giftDao().upsert(it) }
            backup.cryptoAssets.forEach { database.cryptoDao().upsert(it) }
            backup.bankPockets.forEach { database.bankVaultDao().upsertPocket(it) }
            backup.bankDeposits.forEach { database.bankVaultDao().upsertDeposit(it) }
            backup.businessTransactions.forEach { database.businessDao().upsert(it) }
            backup.creditCards.forEach { database.creditCardDao().upsertCard(it) }
            backup.creditInstallments.forEach { database.creditCardDao().upsertInstallment(it) }
        }
        settings.restore(backup.settings)
    }
}
