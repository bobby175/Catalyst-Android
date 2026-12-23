package com.catalyst.ai.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.UUID

enum class RecurringFreq { DAILY, WEEKLY, MONTHLY, YEARLY }

@Entity(
    tableName = "recurring_rules",
    indices = [Index(value = ["enabled", "nextRunDate"])]
)
@Serializable
data class RecurringRuleEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val tipe: String,                    // Pemasukan | Pengeluaran
    val kategori: String,
    val merchant: String = "",
    val deskripsi: String = "",
    val jumlah: Double,
    val akun: String = "Tunai",
    val frequency: String,               // DAILY/WEEKLY/MONTHLY/YEARLY
    val dayOfMonth: Int = 1,             // 1-31 (MONTHLY/YEARLY)
    val dayOfWeek: Int = 1,              // 1-7 (WEEKLY); Mon=1
    val monthOfYear: Int = 1,            // 1-12 (YEARLY)
    val startDate: String,               // YYYY-MM-DD
    val endDate: String? = null,         // YYYY-MM-DD opsional
    val enabled: Boolean = true,
    val lastRunDate: String? = null,
    val nextRunDate: String,
    val createdAt: Long = System.currentTimeMillis()
)
