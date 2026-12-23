package com.catalyst.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringDao {

    @Query("SELECT * FROM recurring_rules ORDER BY enabled DESC, nextRunDate ASC")
    fun observeAll(): Flow<List<RecurringRuleEntity>>

    @Query("SELECT * FROM recurring_rules ORDER BY enabled DESC, nextRunDate ASC")
    suspend fun getAll(): List<RecurringRuleEntity>

    @Query("DELETE FROM recurring_rules")
    suspend fun deleteAll()

    @Query("SELECT * FROM recurring_rules WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): RecurringRuleEntity?

    @Query("SELECT * FROM recurring_rules WHERE enabled = 1 AND nextRunDate <= :today AND (endDate IS NULL OR endDate >= :today)")
    suspend fun getDue(today: String): List<RecurringRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: RecurringRuleEntity)

    @Update
    suspend fun update(rule: RecurringRuleEntity)

    @Query("DELETE FROM recurring_rules WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE recurring_rules SET lastRunDate = :last, nextRunDate = :next WHERE id = :id")
    suspend fun setRunDates(id: String, last: String, next: String)

    @Query("UPDATE recurring_rules SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)
}
