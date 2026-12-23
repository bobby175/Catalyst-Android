package com.catalyst.ai.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import java.util.UUID

enum class BusinessTxType(
    val code: String,
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val cashSign: Int
) {
    PENJUALAN("PENJUALAN", "Penjualan / Omzet", "Penjualan", "Pemasukan dari jualan produk/jasa", +1),
    BIAYA("BIAYA", "Biaya / HPP", "Biaya", "Bahan baku, operasional, gaji, iklan", -1),
    MODAL("MODAL", "Modal Masuk", "Modal", "Suntikan dana awal atau tambah modal", +1),
    PRIVE("PRIVE", "Tarik Prive", "Prive", "Pengambilan pribadi / bagi hasil", -1);

    companion object {
        fun fromCode(raw: String?): BusinessTxType {
            val upper = raw.orEmpty().trim().uppercase()
            return when {
                upper == "PENJUALAN" || upper == "OMZET" || upper == "PENDAPATAN" || upper == "PEMASUKAN" -> PENJUALAN
                upper == "MODAL" || upper == "CAPITAL" -> MODAL
                upper == "PRIVE" || upper == "DIVIDEN" || upper == "DRAWING" -> PRIVE
                else -> BIAYA
            }
        }
    }
}

object BusinessCategories {
    val sales = listOf(
        "Penjualan Produk",
        "Penjualan Jasa",
        "Komisi / Fee",
        "Pendapatan Lain"
    )
    val expenses = listOf(
        "Bahan Baku / HPP",
        "Operasional",
        "Gaji / Upah",
        "Sewa & Listrik",
        "Iklan & Marketing",
        "Ongkir & Packing",
        "Biaya Admin",
        "Biaya Lain"
    )
    val capital = listOf(
        "Modal Awal",
        "Tambah Modal"
    )
    val drawings = listOf(
        "Tarik Prive",
        "Bagi Hasil"
    )

    fun forType(type: BusinessTxType): List<String> = when (type) {
        BusinessTxType.PENJUALAN -> sales
        BusinessTxType.BIAYA -> expenses
        BusinessTxType.MODAL -> capital
        BusinessTxType.PRIVE -> drawings
    }

    fun defaultFor(type: BusinessTxType): String = forType(type).first()

    fun isHppCategory(category: String): Boolean {
        val lower = category.trim().lowercase()
        return lower.contains("hpp") || lower.contains("bahan baku") || lower.contains("kulakan") || lower.contains("modal barang")
    }
}

object BusinessCashAccounts {
    val defaults = listOf(
        "Kas Tunai Toko",
        "QRIS Usaha",
        "Rekening Usaha",
        "Saldo Marketplace"
    )
}

@Entity(
    tableName = "business_transactions",
    indices = [
        Index(value = ["tanggal"]),
        Index(value = ["jenis"])
    ]
)
@Serializable
data class BusinessTransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val tanggal: String,
    val jam: String = "",
    val jenis: String = BusinessTxType.PENJUALAN.code,
    val kategori: String = "",
    val deskripsi: String = "",
    val pihak: String = "",
    val jumlah: Double = 0.0,
    val akunKas: String = "Kas Tunai Toko",
    val sumber: String = "manual",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val txType: BusinessTxType
        get() = BusinessTxType.fromCode(jenis)
}

@Dao
interface BusinessDao {
    @Query("SELECT * FROM business_transactions ORDER BY tanggal DESC, jam DESC, createdAt DESC")
    fun observeAll(): Flow<List<BusinessTransactionEntity>>

    @Query("SELECT * FROM business_transactions ORDER BY tanggal DESC, jam DESC, createdAt DESC")
    suspend fun getAll(): List<BusinessTransactionEntity>

    @Query("SELECT * FROM business_transactions WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): BusinessTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: BusinessTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<BusinessTransactionEntity>)

    @Query("DELETE FROM business_transactions WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM business_transactions")
    suspend fun deleteAll()
}
