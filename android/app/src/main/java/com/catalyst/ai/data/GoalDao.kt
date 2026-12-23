package com.catalyst.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {

    @Query("SELECT * FROM goals WHERE enabled = 1 ORDER BY deadline ASC")
    fun observeActive(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals ORDER BY enabled DESC, deadline ASC")
    fun observeAll(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals ORDER BY enabled DESC, deadline ASC")
    suspend fun getAll(): List<GoalEntity>

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): GoalEntity?

    @Query("SELECT * FROM goals WHERE enabled = 1 AND autoDebit = 1 AND monthlyAllocation > 0")
    suspend fun getAutoAllocGoals(): List<GoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: GoalEntity)

    @Update
    suspend fun update(goal: GoalEntity)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM goals")
    suspend fun deleteAll()

    @Query("DELETE FROM goals WHERE id NOT IN (:ids)")
    suspend fun deleteNotIn(ids: List<String>)

    @Query("UPDATE goals SET currentAmount = :amount, updatedAt = :ts WHERE id = :id")
    suspend fun setCurrentAmount(id: String, amount: Double, ts: Long)

    @Query("UPDATE goals SET milestonesNotified = :csv, updatedAt = :ts WHERE id = :id")
    suspend fun setMilestones(id: String, csv: String, ts: Long)

    // ----- Contributions -----
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContribution(c: GoalContributionEntity)

    @Query("DELETE FROM goal_contributions WHERE id = :id")
    suspend fun deleteContribution(id: String)

    @Query("DELETE FROM goal_contributions")
    suspend fun deleteAllContributions()

    @Query("DELETE FROM goal_contributions WHERE goalId NOT IN (:goalIds)")
    suspend fun deleteContributionsNotInGoals(goalIds: List<String>)

    @Query("DELETE FROM goal_contributions WHERE goalId = :goalId")
    suspend fun deleteContributionsByGoal(goalId: String)

    @Query("DELETE FROM goal_contributions WHERE linkedTxId = :txId")
    suspend fun deleteContributionsByTx(txId: String)

    @Query("SELECT * FROM goal_contributions WHERE goalId = :goalId ORDER BY tanggal DESC")
    fun observeByGoal(goalId: String): Flow<List<GoalContributionEntity>>

    @Query("SELECT * FROM goal_contributions ORDER BY tanggal DESC")
    suspend fun getAllContributions(): List<GoalContributionEntity>

    @Query("SELECT * FROM goal_contributions WHERE linkedTxId = :txId")
    suspend fun findContributionsByTx(txId: String): List<GoalContributionEntity>

    @Query("SELECT IFNULL(SUM(amount), 0) FROM goal_contributions WHERE goalId = :goalId")
    suspend fun sumByGoal(goalId: String): Double

    @Query(
        "SELECT COUNT(*) FROM goal_contributions " +
        "WHERE goalId = :goalId AND sourceType = 'auto' AND tanggal LIKE :monthPrefix || '%'"
    )
    suspend fun countAutoForMonth(goalId: String, monthPrefix: String): Int
}
