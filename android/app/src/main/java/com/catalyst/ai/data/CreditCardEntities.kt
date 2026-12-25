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
 * Kartu Kredit atau akun PayLater dengan batas limit, tanggal cetak tagihan, dan tanggal jatuh tempo.
 * Transaksi belanja harian dicatat memakai [linkedAccount] di tabel `transactions` sehingga saldo
 * terpakai dan riwayat transaksi tersinkron otomatis.
 */
@Entity(
    tableName = "credit_cards",
    indices = [Index(value = ["active"])]
)
@Serializable
data class CreditCardEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val issuer: String = "",
    /** "CREDIT_CARD" | "PAYLATER" */
    val cardType: String = TYPE_CREDIT_CARD,
    val lastFour: String = "",
    val creditLimit: Double = 0.0,
    /** Tanggal cetak tagihan bulanan (1..28). */
    val billingDay: Int = 15,
    /** Tanggal jatuh tempo pembayaran (1..28). */
    val dueDay: Int = 5,
    /** Nama akun dompet yang terkait di `transactions` (mis. "Kartu Kredit", "Kredivo", "SPayLater"). */
    val linkedAccount: String = "",
    val accentHex: String = "#1E3A8A",
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val effectiveAccount: String
        get() = linkedAccount.trim().ifBlank { name.trim().ifBlank { "Kartu Kredit" } }

    companion object {
        const val TYPE_CREDIT_CARD = "CREDIT_CARD"
        const val TYPE_PAYLATER = "PAYLATER"
    }
}

/**
 * Cicilan aktif pada Kartu Kredit atau PayLater (mis. 3x, 6x, 12x cicilan 0% atau berbunga).
 */
@Entity(
    tableName = "credit_installments",
    indices = [Index(value = ["cardId", "active"])]
)
@Serializable
data class CreditInstallmentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val cardId: String,
    val title: String,
    val totalAmount: Double,
    val tenorMonths: Int = 3,
    val paidMonths: Int = 0,
    val monthlyAmount: Double = 0.0,
    val interestRateMonthly: Double = 0.0,
    val startDate: String = "",
    val catatan: String = "",
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val safeTenor: Int get() = tenorMonths.coerceAtLeast(1)
    val safePaid: Int get() = paidMonths.coerceIn(0, safeTenor)
    val remainingMonths: Int get() = (safeTenor - safePaid).coerceAtLeast(0)
    val effectiveMonthly: Double
        get() = if (monthlyAmount > 0.0) monthlyAmount else (totalAmount / safeTenor)
    val remainingPrincipal: Double
        get() = if (!active || remainingMonths <= 0) 0.0 else (effectiveMonthly * remainingMonths).coerceAtLeast(0.0)
    val isCompleted: Boolean get() = safePaid >= safeTenor
}

@Dao
interface CreditCardDao {
    @Query("SELECT * FROM credit_cards ORDER BY active DESC, name ASC")
    fun observeCards(): Flow<List<CreditCardEntity>>

    @Query("SELECT * FROM credit_cards ORDER BY active DESC, name ASC")
    suspend fun getAllCards(): List<CreditCardEntity>

    @Query("SELECT * FROM credit_cards WHERE id = :id LIMIT 1")
    suspend fun getCardById(id: String): CreditCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCard(card: CreditCardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllCards(cards: List<CreditCardEntity>)

    @Query("DELETE FROM credit_cards WHERE id = :id")
    suspend fun deleteCard(id: String)

    @Query("DELETE FROM credit_cards")
    suspend fun clearCards()

    @Query("SELECT * FROM credit_installments ORDER BY active DESC, createdAt DESC")
    fun observeInstallments(): Flow<List<CreditInstallmentEntity>>

    @Query("SELECT * FROM credit_installments ORDER BY active DESC, createdAt DESC")
    suspend fun getAllInstallments(): List<CreditInstallmentEntity>

    @Query("SELECT * FROM credit_installments WHERE cardId = :cardId ORDER BY active DESC, createdAt DESC")
    suspend fun getInstallmentsByCard(cardId: String): List<CreditInstallmentEntity>

    @Query("SELECT * FROM credit_installments WHERE id = :id LIMIT 1")
    suspend fun getInstallmentById(id: String): CreditInstallmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInstallment(item: CreditInstallmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllInstallments(items: List<CreditInstallmentEntity>)

    @Query("DELETE FROM credit_installments WHERE id = :id")
    suspend fun deleteInstallment(id: String)

    @Query("DELETE FROM credit_installments WHERE cardId = :cardId")
    suspend fun deleteInstallmentsForCard(cardId: String)

    @Query("DELETE FROM credit_installments")
    suspend fun clearInstallments()
}
