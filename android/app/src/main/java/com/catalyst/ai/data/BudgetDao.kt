package com.catalyst.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {

    @Query("SELECT * FROM budgets WHERE bulan = :bulan ORDER BY kategori")
    fun observeByMonth(bulan: String): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets ORDER BY bulan DESC, kategori")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets ORDER BY bulan DESC, kategori")
    suspend fun getAll(): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE kategori = :kategori AND bulan = :bulan LIMIT 1")
    suspend fun findByKategoriBulan(kategori: String, bulan: String): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE bulan = :bulan AND enabled = 1")
    suspend fun getEnabledByMonth(bulan: String): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: BudgetEntity)

    @Update
    suspend fun update(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()

    @Query("DELETE FROM budgets WHERE id NOT IN (:ids)")
    suspend fun deleteNotIn(ids: List<String>)

    @Query("UPDATE budgets SET notified80 = :n80, notified100 = :n100, updatedAt = :ts WHERE id = :id")
    suspend fun updateNotifFlags(id: String, n80: Boolean, n100: Boolean, ts: Long)
}
