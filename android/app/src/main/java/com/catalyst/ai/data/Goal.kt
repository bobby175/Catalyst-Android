package com.catalyst.ai.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.UUID

@Entity(tableName = "goals")
@Serializable
data class GoalEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val targetAmount: Double,
    val deadline: String,                // YYYY-MM-DD
    val monthlyAllocation: Double = 0.0,
    val autoDebit: Boolean = false,      // kalau true + alokasi>0, auto tarik tiap awal bulan
    val currentAmount: Double = 0.0,
    val sourceAkun: String = "Tunai",    // akun yang dipotong saat menabung
    val goalAkun: String = "",           // akun virtual penampung tabungan goal
    val enabled: Boolean = true,
    val milestonesNotified: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "goal_contributions",
    indices = [Index(value = ["goalId"])]
)
@Serializable
data class GoalContributionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val goalId: String,
    val amount: Double,
    val tanggal: String,                 // YYYY-MM-DD
    val sourceType: String,              // "manual" | "auto"
    val linkedTxId: String? = null
)
