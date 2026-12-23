package com.catalyst.ai.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity Room untuk menyimpan log notifikasi dari aplikasi perbankan/e-wallet.
 * Setiap notifikasi yang terdeteksi disimpan di sini untuk audit trail dan debugging.
 */
@Entity(tableName = "notification_logs")
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val title: String,
    val text: String,
    val parsedAmount: Double? = null,
    val parsedType: String? = null,       // "Pemasukan" / "Pengeluaran"
    val parsedAccount: String? = null,     // Nama akun (BCA, DANA, dll.)
    val autoSaved: Boolean = false,        // true jika sudah otomatis disimpan sebagai transaksi
    val transactionId: String? = null,     // ID transaksi yang terhubung (jika autoSaved)
    val timestamp: Long = System.currentTimeMillis()
)
