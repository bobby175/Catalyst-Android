package com.catalyst.ai.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.catalyst.ai.util.nowHHmm
import com.catalyst.ai.util.todayIso
import kotlinx.serialization.Serializable
import java.util.UUID

enum class DebtType(val code: String, val label: String) {
    HUTANG("HUTANG", "Hutang Saya"),
    PIUTANG("PIUTANG", "Hutang Orang ke Kita");

    companion object {
        fun fromCode(raw: String?): DebtType =
            if (raw.orEmpty().trim().equals("PIUTANG", ignoreCase = true) ||
                raw.orEmpty().contains("piutang", ignoreCase = true)
            ) PIUTANG else HUTANG
    }
}

@Entity(
    tableName = "debts",
    indices = [Index(value = ["tipe", "settled"])]
)
@Serializable
data class DebtEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val tipe: String = DebtType.HUTANG.code,   // "HUTANG" | "PIUTANG"
    val personName: String,
    val amount: Double,
    val paidAmount: Double = 0.0,
    val tanggal: String = todayIso(),          // YYYY-MM-DD
    val dueDate: String = "",                  // YYYY-MM-DD (opsional)
    val akun: String = "Tunai",
    val catatan: String = "",
    val settled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val debtType: DebtType get() = DebtType.fromCode(tipe)
    val remaining: Double get() = (amount - paidAmount).coerceAtLeast(0.0)
    val progress: Double get() = if (amount > 0) ((paidAmount / amount) * 100.0).coerceIn(0.0, 100.0) else 0.0
    val isOverdue: Boolean get() = !settled && dueDate.isNotBlank() && dueDate < todayIso()
}

@Entity(
    tableName = "debt_payments",
    indices = [Index(value = ["debtId"])]
)
@Serializable
data class DebtPaymentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val debtId: String,
    val amount: Double,
    val tanggal: String = todayIso(),          // YYYY-MM-DD
    val jam: String = nowHHmm(),               // HH:mm:ss
    val akun: String = "Tunai",
    val catatan: String = "",
    val linkedTxId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
