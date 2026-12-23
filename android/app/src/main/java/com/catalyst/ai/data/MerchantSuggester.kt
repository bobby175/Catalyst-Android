package com.catalyst.ai.data

/**
 * Cari kategori paling sering dipakai untuk merchant tertentu, dari history transaksi.
 * Fuzzy: case-insensitive + cocok kalau merchant baru mengandung sub-string merchant lama
 * atau sebaliknya.
 */
class MerchantSuggester(private val dao: TransactionDao) {

    suspend fun suggestCategory(merchant: String): String? {
        val needle = merchant.trim().lowercase()
        if (needle.length < 2) return null

        val all = dao.allForSuggester()
        val matches = all.filter { tx ->
            val m = tx.merchant.trim().lowercase()
            m.isNotBlank() && (m == needle || m.contains(needle) || needle.contains(m))
        }
        if (matches.isEmpty()) return null

        val byCategory = matches.groupBy { it.kategori.ifBlank { "Lainnya" } }
            .mapValues { it.value.size }
        return byCategory.maxByOrNull { it.value }?.key
    }
}
