package com.catalyst.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class AccountBalance(
    val akun: String,
    val saldo: Double
)

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions ORDER BY tanggal DESC, createdAt DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY tanggal DESC, createdAt DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE synced = 0")
    suspend fun getPendingSync(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tx: TransactionEntity)

    @Query("UPDATE transactions SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: String)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    @Query("SELECT * FROM transactions WHERE merchant != '' LIMIT 500")
    suspend fun allForSuggester(): List<TransactionEntity>

    @Query(
        "SELECT IFNULL(SUM(CASE WHEN tipe = 'Pemasukan' THEN jumlah ELSE 0 END), 0) - " +
        "IFNULL(SUM(CASE WHEN tipe = 'Pengeluaran' THEN jumlah ELSE 0 END), 0) FROM transactions"
    )
    fun observeBalance(): Flow<Double>

    @Query(
        "SELECT akun, " +
        "IFNULL(SUM(CASE WHEN tipe = 'Pemasukan' THEN jumlah ELSE -jumlah END), 0) AS saldo " +
        "FROM transactions GROUP BY akun ORDER BY akun"
    )
    fun observeBalanceByAccount(): Flow<List<AccountBalance>>

    @Query(
        "SELECT IFNULL(SUM(jumlah), 0) FROM transactions " +
        "WHERE tipe = 'Pengeluaran' AND kategori = :kategori " +
        "AND tanggal BETWEEN :startIso AND :endIso AND kategori != 'Transfer'"
    )
    suspend fun sumExpenseByKategoriRange(kategori: String, startIso: String, endIso: String): Double?

    @Query(
        "SELECT COUNT(*) FROM transactions WHERE tanggal = :iso"
    )
    suspend fun countByDate(iso: String): Int

    @Query("SELECT * FROM transactions WHERE tanggal BETWEEN :startIso AND :endIso ORDER BY tanggal DESC")
    suspend fun getInRange(startIso: String, endIso: String): List<TransactionEntity>
}
