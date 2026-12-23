package com.catalyst.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: NotificationLogEntity)

    @Query("SELECT * FROM notification_logs ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentLogs(limit: Int = 100): Flow<List<NotificationLogEntity>>

    @Query("SELECT * FROM notification_logs ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): Flow<List<NotificationLogEntity>> = getRecentLogs(limit)

    @Query("SELECT * FROM notification_logs ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentLogsOnce(limit: Int = 100): List<NotificationLogEntity>

    @Query("DELETE FROM notification_logs WHERE timestamp < :olderThan")
    suspend fun clearOld(olderThan: Long)

    @Query("DELETE FROM notification_logs")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM notification_logs WHERE packageName = :pkg AND timestamp > :since")
    suspend fun countRecentFromPackage(pkg: String, since: Long): Int
}
