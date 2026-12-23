package com.catalyst.ai.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.catalyst.ai.util.nowHHmm
import com.catalyst.ai.util.todayIso
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Catatan amplop / kado resepsi yang terpisah total dari data pencatat keuangan utama
 * sehingga tidak memengaruhi saldo, pemasukan, pengeluaran, maupun statistik keuangan.
 */
@Entity(
    tableName = "reception_envelopes",
    indices = [
        Index(value = ["tanggal"]),
        Index(value = ["personName"])
    ]
)
@Serializable
data class ReceptionEnvelopeEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val personName: String,
    val address: String = "",
    val amount: Double,
    val tanggal: String = todayIso(),      // YYYY-MM-DD
    val jam: String = nowHHmm(),           // HH:mm:ss
    val catatan: String = "",
    val isReplied: Boolean = false,
    val repliedAt: String = "",            // YYYY-MM-DD
    val linkedGiftId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/** Bentuk pemberian kado/amplop ke manten atau teman. */
object GiftType {
    const val MONEY = "UANG"
    const val GIFT = "KADO"
    const val BOTH = "KEDUANYA"

    fun label(code: String): String = when (code.uppercase()) {
        GIFT -> "Kado Barang"
        BOTH -> "Uang + Kado"
        else -> "Amplop Uang"
    }
}

/**
 * Catatan pemberian kado / amplop saat kita kondangan ke manten / teman.
 * Terpisah total dari transaksi keuangan utama & memiliki status apakah pemberian
 * ini sekaligus membalas amplop/kado yang pernah kita terima (isReply = true).
 */
@Entity(
    tableName = "reception_gifts",
    indices = [
        Index(value = ["tanggal"]),
        Index(value = ["recipientName"])
    ]
)
@Serializable
data class ReceptionGiftEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val recipientName: String,
    val address: String = "",
    val eventName: String = "Pernikahan",
    val giftType: String = GiftType.MONEY, // UANG, KADO, KEDUANYA
    val amount: Double = 0.0,
    val giftDetail: String = "",
    val tanggal: String = todayIso(),      // YYYY-MM-DD
    val jam: String = nowHHmm(),           // HH:mm:ss
    val catatan: String = "",
    val isReply: Boolean = false,          // true = Sudah membalas amplop/kado lalu
    val linkedEnvelopeId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
