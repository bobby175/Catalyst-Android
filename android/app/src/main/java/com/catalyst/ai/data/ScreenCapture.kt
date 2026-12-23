package com.catalyst.ai.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Entity untuk menyimpan data tangkapan layar yang sudah di-parse.
 * Setiap capture dicatat supaya bisa di-audit / undo.
 */
@Entity(tableName = "screen_captures")
data class ScreenCaptureEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val rawText: String,
    val parsedMerchant: String = "",
    val parsedAmount: Double = 0.0,
    val parsedType: String = "",
    val parsedKategori: String = "",
    val parsedDeskripsi: String = "",
    val appPackage: String = "",
    val autoSaved: Boolean = false,
    val transactionId: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
