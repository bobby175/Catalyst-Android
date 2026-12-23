package com.catalyst.ai.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Kantong / Sub-Akun di dalam sebuah bank digital (mis. Krom Bank: Utama, Extra, Emergency, Tabungan Nikah).
 * - Kantong bertipe MAIN tetap memakai nama akun kanonik bank (mis. "Krom Bank") agar kompatibel 100% dengan riwayat & MacroDroid.
 * - Kantong bertipe EXTRA / CUSTOM memakai format "<Bank> · <Nama>" (mis. "Krom Bank · Emergency").
 */
@Serializable
@Entity(
    tableName = "bank_pockets",
    indices = [Index(value = ["bankName", "active"])]
)
data class BankPocketEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val bankName: String,
    val name: String,
    val pocketType: String = TYPE_CUSTOM,      // "MAIN" | "EXTRA" | "CUSTOM"
    val icon: String = "💰",
    val interestRatePa: Double = 6.25,         // % per tahun
    val taxRate: Double = 20.0,                // % pajak bunga
    val payoutDay: Int = 28,                   // tanggal pembagian bunga (1..28)
    val autoPostInterest: Boolean = true,      // otomatis catat bunga di tanggal payoutDay
    val lastInterestMonth: String = "",        // "YYYY-MM"
    val autoTransferEnabled: Boolean = false,
    val autoTransferAmount: Double = 0.0,
    val autoTransferDay: Int = 1,              // 1..28
    val autoTransferSourceAccount: String = "",
    val lastAutoTransferMonth: String = "",    // "YYYY-MM"
    val targetAmount: Double = 0.0,
    val autoRouteCashback: Boolean = false,    // arahkan notif cashback QRIS MacroDroid ke kantong ini
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun accountName(): String =
        if (pocketType.equals(TYPE_MAIN, ignoreCase = true)) {
            bankName.trim()
        } else {
            "${bankName.trim()} · ${name.trim()}"
        }

    companion object {
        const val TYPE_MAIN = "MAIN"
        const val TYPE_EXTRA = "EXTRA"
        const val TYPE_CUSTOM = "CUSTOM"
    }
}

/**
 * Deposito berjangka di dalam sebuah bank (mis. Krom Bank Deposito 14h / 1-12 bln).
 */
@Serializable
@Entity(
    tableName = "bank_deposits",
    indices = [Index(value = ["bankName", "status"])]
)
data class BankDepositEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val bankName: String,
    val title: String,
    val sourceAccount: String,                 // akun sumber & tujuan cair (biasanya Kantong Utama bank)
    val principal: Double,
    val interestRatePa: Double = 8.25,
    val taxRate: Double = 20.0,
    val tenorDays: Int = 90,
    val tenorLabel: String = "3 Bulan",
    val startDate: String,                     // YYYY-MM-DD
    val maturityDate: String,                  // YYYY-MM-DD
    val rolloverMode: String = MODE_LIQUIDATE, // "LIQUIDATE" | "ARO" | "ARO_PLUS"
    val status: String = STATUS_ACTIVE,        // "ACTIVE" | "MATURED" | "BROKEN"
    val earnedInterestNet: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun accountName(): String = "${bankName.trim()} · Dep. ${title.trim().take(28)}"

    companion object {
        const val MODE_LIQUIDATE = "LIQUIDATE"
        const val MODE_ARO = "ARO"
        const val MODE_ARO_PLUS = "ARO_PLUS"

        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_MATURED = "MATURED"
        const val STATUS_BROKEN = "BROKEN"
    }
}

@Dao
interface BankVaultDao {

    @Query("SELECT * FROM bank_pockets WHERE active = 1 ORDER BY bankName ASC, CASE pocketType WHEN 'MAIN' THEN 0 WHEN 'EXTRA' THEN 1 ELSE 2 END, createdAt ASC")
    fun observeActivePockets(): Flow<List<BankPocketEntity>>

    @Query("SELECT * FROM bank_pockets ORDER BY bankName ASC, CASE pocketType WHEN 'MAIN' THEN 0 WHEN 'EXTRA' THEN 1 ELSE 2 END, createdAt ASC")
    suspend fun getAllPockets(): List<BankPocketEntity>

    @Query("SELECT * FROM bank_pockets WHERE id = :id LIMIT 1")
    suspend fun findPocketById(id: String): BankPocketEntity?

    @Query("SELECT * FROM bank_pockets WHERE active = 1 AND lower(bankName) = lower(:bankName) AND autoRouteCashback = 1 LIMIT 1")
    suspend fun findCashbackPocket(bankName: String): BankPocketEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPocket(pocket: BankPocketEntity)

    @Query("DELETE FROM bank_pockets WHERE id = :id")
    suspend fun deletePocket(id: String)

    @Query("DELETE FROM bank_pockets")
    suspend fun deleteAllPockets()

    @Query("SELECT * FROM bank_deposits ORDER BY CASE status WHEN 'ACTIVE' THEN 0 ELSE 1 END, maturityDate ASC")
    fun observeAllDeposits(): Flow<List<BankDepositEntity>>

    @Query("SELECT * FROM bank_deposits ORDER BY maturityDate ASC")
    suspend fun getAllDeposits(): List<BankDepositEntity>

    @Query("SELECT * FROM bank_deposits WHERE id = :id LIMIT 1")
    suspend fun findDepositById(id: String): BankDepositEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeposit(deposit: BankDepositEntity)

    @Query("DELETE FROM bank_deposits WHERE id = :id")
    suspend fun deleteDeposit(id: String)

    @Query("DELETE FROM bank_deposits")
    suspend fun deleteAllDeposits()
}
