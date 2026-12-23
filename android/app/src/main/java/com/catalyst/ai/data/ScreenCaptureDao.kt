package com.catalyst.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScreenCaptureDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(capture: ScreenCaptureEntity)

    @Query("SELECT * FROM screen_captures ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<ScreenCaptureEntity>>

    @Query("SELECT * FROM screen_captures ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 50): List<ScreenCaptureEntity>

    @Query("UPDATE screen_captures SET autoSaved = 1, transactionId = :transactionId WHERE id = :id")
    suspend fun markSaved(id: String, transactionId: String)

    @Query("DELETE FROM screen_captures WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM screen_captures WHERE timestamp < :olderThan")
    suspend fun deleteOld(olderThan: Long)

    @Query("DELETE FROM screen_captures")
    suspend fun deleteAll()
}
