package com.catalyst.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CryptoDao {

    @Query(
        "SELECT * FROM crypto_assets " +
            "ORDER BY CASE WHEN quantity > 0 THEN 0 ELSE 1 END ASC, " +
            "(quantity * lastPriceIdr) DESC, " +
            "CASE WHEN marketCapRank > 0 THEN marketCapRank ELSE 999999 END ASC, " +
            "symbol ASC"
    )
    fun observeAll(): Flow<List<CryptoAssetEntity>>

    @Query("SELECT * FROM crypto_assets ORDER BY updatedAt DESC")
    suspend fun getAll(): List<CryptoAssetEntity>

    @Query("SELECT * FROM crypto_assets WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): CryptoAssetEntity?

    @Query("SELECT * FROM crypto_assets WHERE coinId = :coinId LIMIT 1")
    suspend fun findByCoinId(coinId: String): CryptoAssetEntity?

    @Query("SELECT * FROM crypto_assets WHERE alertEnabled = 1 AND (alertHighIdr > 0 OR alertLowIdr > 0)")
    suspend fun getAlertEnabled(): List<CryptoAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CryptoAssetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CryptoAssetEntity>)

    @Query("UPDATE crypto_assets SET lastAlertedAt = :ts WHERE id = :id")
    suspend fun updateLastAlerted(id: String, ts: Long)

    @Query("DELETE FROM crypto_assets WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM crypto_assets")
    suspend fun deleteAll()
}
