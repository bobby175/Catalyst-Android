package com.catalyst.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EnvelopeDao {

    @Query("SELECT * FROM reception_envelopes ORDER BY tanggal DESC, jam DESC, createdAt DESC")
    fun observeAll(): Flow<List<ReceptionEnvelopeEntity>>

    @Query("SELECT * FROM reception_envelopes ORDER BY tanggal DESC, jam DESC, createdAt DESC")
    suspend fun getAll(): List<ReceptionEnvelopeEntity>

    @Query("SELECT * FROM reception_envelopes WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): ReceptionEnvelopeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ReceptionEnvelopeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ReceptionEnvelopeEntity>)

    @Query("DELETE FROM reception_envelopes WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM reception_envelopes")
    suspend fun deleteAll()
}

@Dao
interface ReceptionGiftDao {

    @Query("SELECT * FROM reception_gifts ORDER BY tanggal DESC, jam DESC, createdAt DESC")
    fun observeAll(): Flow<List<ReceptionGiftEntity>>

    @Query("SELECT * FROM reception_gifts ORDER BY tanggal DESC, jam DESC, createdAt DESC")
    suspend fun getAll(): List<ReceptionGiftEntity>

    @Query("SELECT * FROM reception_gifts WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): ReceptionGiftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ReceptionGiftEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ReceptionGiftEntity>)

    @Query("DELETE FROM reception_gifts WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM reception_gifts")
    suspend fun deleteAll()
}
