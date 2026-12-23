package com.catalyst.ai.util

import com.catalyst.ai.data.BusinessTransactionDto
import com.catalyst.ai.data.BusinessTransactionEntity
import com.catalyst.ai.data.BusinessTxType
import com.catalyst.ai.data.toDto
import com.catalyst.ai.data.toEntity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessCalculatorTest {

    @Test
    fun computeSummary_calculatesPnlAndExcludesModalPriveFromProfit() {
        val txs = listOf(
            // Bulan lalu (2026-11)
            BusinessTransactionEntity(
                id = "prev-1",
                tanggal = "2026-11-10",
                jenis = BusinessTxType.MODAL.code,
                kategori = "Modal Awal",
                jumlah = 5_000_000.0,
                akunKas = "Rekening Usaha"
            ),
            BusinessTransactionEntity(
                id = "prev-2",
                tanggal = "2026-11-15",
                jenis = BusinessTxType.PENJUALAN.code,
                kategori = "Penjualan Produk",
                jumlah = 2_000_000.0,
                akunKas = "QRIS Usaha"
            ),
            BusinessTransactionEntity(
                id = "prev-3",
                tanggal = "2026-11-20",
                jenis = BusinessTxType.BIAYA.code,
                kategori = "Bahan Baku / HPP",
                jumlah = 800_000.0,
                akunKas = "Rekening Usaha"
            ),
            // Bulan aktif (2026-12)
            BusinessTransactionEntity(
                id = "cur-1",
                tanggal = "2026-12-01",
                jenis = BusinessTxType.PENJUALAN.code,
                kategori = "Penjualan Produk",
                jumlah = 3_000_000.0,
                akunKas = "QRIS Usaha"
            ),
            BusinessTransactionEntity(
                id = "cur-2",
                tanggal = "2026-12-02",
                jenis = BusinessTxType.PENJUALAN.code,
                kategori = "Penjualan Jasa",
                jumlah = 1_000_000.0,
                akunKas = "Kas Tunai Toko"
            ),
            BusinessTransactionEntity(
                id = "cur-3",
                tanggal = "2026-12-03",
                jenis = BusinessTxType.BIAYA.code,
                kategori = "Bahan Baku / HPP",
                jumlah = 1_200_000.0,
                akunKas = "Rekening Usaha"
            ),
            BusinessTransactionEntity(
                id = "cur-4",
                tanggal = "2026-12-04",
                jenis = BusinessTxType.BIAYA.code,
                kategori = "Sewa & Listrik",
                jumlah = 800_000.0,
                akunKas = "Kas Tunai Toko"
            ),
            BusinessTransactionEntity(
                id = "cur-5",
                tanggal = "2026-12-05",
                jenis = BusinessTxType.MODAL.code,
                kategori = "Tambah Modal",
                jumlah = 1_500_000.0,
                akunKas = "Rekening Usaha"
            ),
            BusinessTransactionEntity(
                id = "cur-6",
                tanggal = "2026-12-06",
                jenis = BusinessTxType.PRIVE.code,
                kategori = "Tarik Prive",
                jumlah = 500_000.0,
                akunKas = "QRIS Usaha"
            )
        )

        val s = BusinessCalculator.computeSummary(txs, "2026-12")

        // Laba Rugi bulan ini (Modal & Prive TIDAK masuk P&L)
        assertEquals(4_000_000.0, s.omzet, 0.01)
        assertEquals(1_200_000.0, s.hpp, 0.01)
        assertEquals(2_800_000.0, s.labaKotor, 0.01)
        assertEquals(800_000.0, s.biayaOperasional, 0.01)
        assertEquals(2_000_000.0, s.totalBiaya, 0.01)
        assertEquals(2_000_000.0, s.labaBersih, 0.01)
        assertEquals(50.0, s.marginPct, 0.01)

        // Arus kas & ekuitas bulan ini
        assertEquals(1_500_000.0, s.modalMasuk, 0.01)
        assertEquals(500_000.0, s.tarikPrive, 0.01)
        assertEquals(3_000_000.0, s.arusKasBersihBulanIni, 0.01)

        // Bulan lalu (MoM)
        assertEquals(2_000_000.0, s.prevOmzet, 0.01)
        assertEquals(800_000.0, s.prevTotalBiaya, 0.01)
        assertEquals(1_200_000.0, s.prevLabaBersih, 0.01)

        // Saldo Kas Usaha kumulatif semua waktu:
        // Rekening Usaha: +5jt - 800rb - 1.2jt + 1.5jt = 4.5jt
        // QRIS Usaha: +2jt + 3jt - 500rb = 4.5jt
        // Kas Tunai Toko: +1jt - 800rb = 200rb
        // Total = 9.2jt
        assertEquals(9_200_000.0, s.totalSaldoKasUsaha, 0.01)
        val cashMap = s.cashBalances.associate { it.akunKas to it.balance }
        assertEquals(4_500_000.0, cashMap["Rekening Usaha"] ?: 0.0, 0.01)
        assertEquals(4_500_000.0, cashMap["QRIS Usaha"] ?: 0.0, 0.01)
        assertEquals(200_000.0, cashMap["Kas Tunai Toko"] ?: 0.0, 0.01)

        // Breakdown kategori terurut terbesar dulu
        assertEquals("Penjualan Produk", s.revenueByCategory.first().name)
        assertEquals(0.75f, s.revenueByCategory.first().share, 0.001f)
        assertEquals("Bahan Baku / HPP", s.expenseByCategory.first().name)
        assertEquals(0.60f, s.expenseByCategory.first().share, 0.001f)
    }

    @Test
    fun businessDto_roundTripSerialization_preservesFields() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val entity = BusinessTransactionEntity(
            id = "biz-42",
            tanggal = "2026-12-23",
            jam = "14:30",
            jenis = BusinessTxType.PENJUALAN.code,
            kategori = "Penjualan Produk",
            deskripsi = "Paket Kopi 10 cup",
            pihak = "Pelanggan A",
            jumlah = 250_000.0,
            akunKas = "QRIS Usaha",
            sumber = "manual"
        )
        val encoded = json.encodeToString(entity.toDto())
        val decoded = json.decodeFromString<BusinessTransactionDto>(encoded).toEntity()
        assertEquals("biz-42", decoded.id)
        assertEquals("2026-12-23", decoded.tanggal)
        assertEquals(BusinessTxType.PENJUALAN, decoded.txType)
        assertEquals(250_000.0, decoded.jumlah, 0.01)
        assertEquals("QRIS Usaha", decoded.akunKas)
        assertTrue(encoded.contains("\"akunKas\":\"QRIS Usaha\""))
    }
}
