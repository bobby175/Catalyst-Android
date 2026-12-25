package com.catalyst.ai.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TransactionEntity::class,
        BudgetEntity::class,
        GoalEntity::class,
        GoalContributionEntity::class,
        RecurringRuleEntity::class,
        DebtEntity::class,
        DebtPaymentEntity::class,
        ReceptionEnvelopeEntity::class,
        ReceptionGiftEntity::class,
        NotificationLogEntity::class,
        ScreenCaptureEntity::class,
        CryptoAssetEntity::class,
        BankPocketEntity::class,
        BankDepositEntity::class,
        BusinessTransactionEntity::class,
        CreditCardEntity::class,
        CreditInstallmentEntity::class
    ],
    version = 15,
    // Schema diekspor ke app/schemas agar migration manual bisa ditulis ke depan.
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun goalDao(): GoalDao
    abstract fun recurringDao(): RecurringDao
    abstract fun debtDao(): DebtDao
    abstract fun envelopeDao(): EnvelopeDao
    abstract fun giftDao(): ReceptionGiftDao
    abstract fun notificationLogDao(): NotificationLogDao
    abstract fun screenCaptureDao(): ScreenCaptureDao
    abstract fun cryptoDao(): CryptoDao
    abstract fun bankVaultDao(): BankVaultDao
    abstract fun businessDao(): BusinessDao
    abstract fun creditCardDao(): CreditCardDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `debts` (
                        `id` TEXT NOT NULL,
                        `tipe` TEXT NOT NULL,
                        `personName` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `paidAmount` REAL NOT NULL,
                        `tanggal` TEXT NOT NULL,
                        `dueDate` TEXT NOT NULL,
                        `akun` TEXT NOT NULL,
                        `catatan` TEXT NOT NULL,
                        `settled` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_tipe_settled` ON `debts` (`tipe`, `settled`)")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `debt_payments` (
                        `id` TEXT NOT NULL,
                        `debtId` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `tanggal` TEXT NOT NULL,
                        `jam` TEXT NOT NULL,
                        `akun` TEXT NOT NULL,
                        `catatan` TEXT NOT NULL,
                        `linkedTxId` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_payments_debtId` ON `debt_payments` (`debtId`)")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reception_envelopes` (
                        `id` TEXT NOT NULL,
                        `personName` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `tanggal` TEXT NOT NULL,
                        `jam` TEXT NOT NULL,
                        `catatan` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reception_envelopes_tanggal` ON `reception_envelopes` (`tanggal`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reception_envelopes_personName` ON `reception_envelopes` (`personName`)")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `reception_envelopes` ADD COLUMN `isReplied` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `reception_envelopes` ADD COLUMN `repliedAt` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `reception_envelopes` ADD COLUMN `linkedGiftId` TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reception_gifts` (
                        `id` TEXT NOT NULL,
                        `recipientName` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `eventName` TEXT NOT NULL,
                        `giftType` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `giftDetail` TEXT NOT NULL,
                        `tanggal` TEXT NOT NULL,
                        `jam` TEXT NOT NULL,
                        `catatan` TEXT NOT NULL,
                        `isReply` INTEGER NOT NULL,
                        `linkedEnvelopeId` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reception_gifts_tanggal` ON `reception_gifts` (`tanggal`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reception_gifts_recipientName` ON `reception_gifts` (`recipientName`)")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `crypto_assets` (
                        `id` TEXT NOT NULL,
                        `coinId` TEXT NOT NULL,
                        `symbol` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `quantity` REAL NOT NULL,
                        `avgBuyPriceIdr` REAL NOT NULL,
                        `catatan` TEXT NOT NULL,
                        `alertHighIdr` REAL NOT NULL,
                        `alertLowIdr` REAL NOT NULL,
                        `alertEnabled` INTEGER NOT NULL,
                        `lastAlertedAt` INTEGER NOT NULL,
                        `lastPriceIdr` REAL NOT NULL,
                        `lastPriceUsd` REAL NOT NULL,
                        `change24hPct` REAL NOT NULL,
                        `high24hIdr` REAL NOT NULL,
                        `low24hIdr` REAL NOT NULL,
                        `marketCapRank` INTEGER NOT NULL,
                        `sparklineCsv` TEXT NOT NULL,
                        `priceSource` TEXT NOT NULL,
                        `priceUpdatedAt` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_crypto_assets_coinId` ON `crypto_assets` (`coinId`)")
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bank_pockets` (
                        `id` TEXT NOT NULL,
                        `bankName` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `pocketType` TEXT NOT NULL,
                        `icon` TEXT NOT NULL,
                        `interestRatePa` REAL NOT NULL,
                        `taxRate` REAL NOT NULL,
                        `payoutDay` INTEGER NOT NULL,
                        `autoPostInterest` INTEGER NOT NULL,
                        `lastInterestMonth` TEXT NOT NULL,
                        `autoTransferEnabled` INTEGER NOT NULL,
                        `autoTransferAmount` REAL NOT NULL,
                        `autoTransferDay` INTEGER NOT NULL,
                        `autoTransferSourceAccount` TEXT NOT NULL,
                        `lastAutoTransferMonth` TEXT NOT NULL,
                        `targetAmount` REAL NOT NULL,
                        `autoRouteCashback` INTEGER NOT NULL,
                        `active` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bank_pockets_bankName_active` ON `bank_pockets` (`bankName`, `active`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bank_deposits` (
                        `id` TEXT NOT NULL,
                        `bankName` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `sourceAccount` TEXT NOT NULL,
                        `principal` REAL NOT NULL,
                        `interestRatePa` REAL NOT NULL,
                        `taxRate` REAL NOT NULL,
                        `tenorDays` INTEGER NOT NULL,
                        `tenorLabel` TEXT NOT NULL,
                        `startDate` TEXT NOT NULL,
                        `maturityDate` TEXT NOT NULL,
                        `rolloverMode` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `earnedInterestNet` REAL NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bank_deposits_bankName_status` ON `bank_deposits` (`bankName`, `status`)")
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `business_transactions` (
                        `id` TEXT NOT NULL,
                        `tanggal` TEXT NOT NULL,
                        `jam` TEXT NOT NULL,
                        `jenis` TEXT NOT NULL,
                        `kategori` TEXT NOT NULL,
                        `deskripsi` TEXT NOT NULL,
                        `pihak` TEXT NOT NULL,
                        `jumlah` REAL NOT NULL,
                        `akunKas` TEXT NOT NULL,
                        `sumber` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_business_transactions_tanggal` ON `business_transactions` (`tanggal`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_business_transactions_jenis` ON `business_transactions` (`jenis`)")
            }
        }

        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Lampiran foto struk (hybrid Google Drive + lokal HP)
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `receiptLocalPath` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `receiptCloudId` TEXT NOT NULL DEFAULT ''")

                // Kartu Kredit & PayLater
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `credit_cards` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `issuer` TEXT NOT NULL,
                        `cardType` TEXT NOT NULL,
                        `lastFour` TEXT NOT NULL,
                        `creditLimit` REAL NOT NULL,
                        `billingDay` INTEGER NOT NULL,
                        `dueDay` INTEGER NOT NULL,
                        `linkedAccount` TEXT NOT NULL,
                        `accentHex` TEXT NOT NULL,
                        `active` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_credit_cards_active` ON `credit_cards` (`active`)")

                // Cicilan Kartu Kredit / PayLater
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `credit_installments` (
                        `id` TEXT NOT NULL,
                        `cardId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `totalAmount` REAL NOT NULL,
                        `tenorMonths` INTEGER NOT NULL,
                        `paidMonths` INTEGER NOT NULL,
                        `monthlyAmount` REAL NOT NULL,
                        `interestRateMonthly` REAL NOT NULL,
                        `startDate` TEXT NOT NULL,
                        `catatan` TEXT NOT NULL,
                        `active` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_credit_installments_cardId_active` ON `credit_installments` (`cardId`, `active`)")
            }
        }

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "catat_keuangan.db"
            )
                .addMigrations(
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11,
                    MIGRATION_11_12,
                    MIGRATION_12_13,
                    MIGRATION_13_14,
                    MIGRATION_14_15
                )
                .fallbackToDestructiveMigration()
                .build()
                .also { instance = it }
        }
    }
}
