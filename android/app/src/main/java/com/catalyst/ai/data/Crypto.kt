package com.catalyst.ai.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Aset atau watchlist cryptocurrency user.
 * Terpisah dari saldo uang tunai/bank kecuali user mencentang "Catat juga ke transaksi dompet".
 */
@Entity(
    tableName = "crypto_assets",
    indices = [Index(value = ["coinId"], unique = true)]
)
@Serializable
data class CryptoAssetEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val coinId: String,                        // id CoinGecko (mis. "bitcoin")
    val symbol: String,                        // simbol uppercase (mis. "BTC")
    val name: String,                          // nama tampil (mis. "Bitcoin")
    val quantity: Double = 0.0,                // 0.0 = Watchlist saja
    val avgBuyPriceIdr: Double = 0.0,          // harga beli rata-rata dalam IDR
    val catatan: String = "",
    val alertHighIdr: Double = 0.0,            // alert target naik (> 0 aktif)
    val alertLowIdr: Double = 0.0,             // alert target turun (> 0 aktif)
    val alertEnabled: Boolean = false,
    val lastAlertedAt: Long = 0L,
    // Cache harga pasar terakhir agar instan saat offline / buka ulang aplikasi
    val lastPriceIdr: Double = 0.0,
    val lastPriceUsd: Double = 0.0,
    val change24hPct: Double = 0.0,
    val high24hIdr: Double = 0.0,
    val low24hIdr: Double = 0.0,
    val marketCapRank: Int = 0,
    val sparklineCsv: String = "",
    val priceSource: String = "",
    val priceUpdatedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isHolding: Boolean get() = quantity > 1e-12
    val currentValueIdr: Double get() = if (isHolding) quantity * lastPriceIdr else 0.0
    val currentValueUsd: Double get() = if (isHolding) quantity * lastPriceUsd else 0.0
    val costBasisIdr: Double get() = if (isHolding && avgBuyPriceIdr > 0.0) quantity * avgBuyPriceIdr else 0.0
    val profitLossIdr: Double
        get() = if (isHolding && costBasisIdr > 0.0 && lastPriceIdr > 0.0) currentValueIdr - costBasisIdr else 0.0
    val profitLossPct: Double
        get() = if (costBasisIdr > 0.0 && lastPriceIdr > 0.0) (profitLossIdr / costBasisIdr) * 100.0 else 0.0

    fun sparklinePoints(): List<Double> =
        sparklineCsv.split(',')
            .mapNotNull { it.trim().toDoubleOrNull() }
            .filter { it.isFinite() && it > 0.0 }
}

/** Hitung harga beli rata-rata tertimbang saat menambah kepemilikan koin. */
fun computeWeightedAvgBuyPrice(
    oldQty: Double,
    oldAvg: Double,
    buyQty: Double,
    buyPrice: Double
): Double {
    if (buyQty <= 0.0) return oldAvg.coerceAtLeast(0.0)
    val cleanOldQty = oldQty.coerceAtLeast(0.0)
    val totalQty = cleanOldQty + buyQty
    if (totalQty <= 0.0) return buyPrice.coerceAtLeast(0.0)
    val oldCost = if (oldAvg > 0.0) cleanOldQty * oldAvg else 0.0
    val newCost = buyQty * buyPrice.coerceAtLeast(0.0)
    return if (oldAvg <= 0.0 && cleanOldQty > 0.0) {
        buyPrice.coerceAtLeast(0.0)
    } else {
        (oldCost + newCost) / totalQty
    }
}
