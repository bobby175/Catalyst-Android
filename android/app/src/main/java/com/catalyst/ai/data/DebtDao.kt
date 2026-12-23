package com.catalyst.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtDao {

    @Query("SELECT * FROM debts ORDER BY settled ASC, CASE WHEN dueDate = '' THEN '9999-99-99' ELSE dueDate END ASC, updatedAt DESC")
    fun observeAll(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts ORDER BY settled ASC, updatedAt DESC")
    suspend fun getAll(): List<DebtEntity>

    @Query("SELECT * FROM debts WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): DebtEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(debt: DebtEntity)

    @Query("DELETE FROM debts WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM debts")
    suspend fun deleteAll()

    // ----- Riwayat Pembayaran / Cicilan -----

    @Query("SELECT * FROM debt_payments ORDER BY tanggal DESC, jam DESC, createdAt DESC")
    fun observeAllPayments(): Flow<List<DebtPaymentEntity>>

    @Query("SELECT * FROM debt_payments WHERE debtId = :debtId ORDER BY tanggal DESC, jam DESC, createdAt DESC")
    fun observePaymentsByDebt(debtId: String): Flow<List<DebtPaymentEntity>>

    @Query("SELECT * FROM debt_payments ORDER BY tanggal DESC, jam DESC, createdAt DESC")
    suspend fun getAllPayments(): List<DebtPaymentEntity>

    @Query("SELECT * FROM debt_payments WHERE debtId = :debtId ORDER BY tanggal DESC, jam DESC, createdAt DESC")
    suspend fun getPaymentsByDebt(debtId: String): List<DebtPaymentEntity>

    @Query("SELECT * FROM debt_payments WHERE id = :id LIMIT 1")
    suspend fun findPaymentById(id: String): DebtPaymentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayment(payment: DebtPaymentEntity)

    @Query("DELETE FROM debt_payments WHERE id = :id")
    suspend fun deletePayment(id: String)

    @Query("DELETE FROM debt_payments WHERE debtId = :debtId")
    suspend fun deletePaymentsByDebt(debtId: String)

    @Query("DELETE FROM debt_payments")
    suspend fun deleteAllPayments()

    @Query("SELECT IFNULL(SUM(amount), 0) FROM debt_payments WHERE debtId = :debtId")
    suspend fun sumPaymentsByDebt(debtId: String): Double
}
