package com.catalyst.ai.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.UUID

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["kategori", "bulan"], unique = true)]
)
@Serializable
data class BudgetEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val kategori: String,
    val bulan: String,            // YYYY-MM
    val limitAmount: Double,
    val enabled: Boolean = true,
    val notified80: Boolean = false,
    val notified100: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
