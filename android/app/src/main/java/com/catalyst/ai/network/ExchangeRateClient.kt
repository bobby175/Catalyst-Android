package com.catalyst.ai.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

class ExchangeRateClient(
    private val http: OkHttpClient,
    private val json: Json
) {
    suspend fun fetchUsdToIdr(): ExchangeRate = withContext(Dispatchers.IO) {
        cachedRate?.takeIf { System.currentTimeMillis() - cachedAt < CACHE_MS }?.let { return@withContext it }

        val req = Request.Builder()
            .url("https://open.er-api.com/v6/latest/USD")
            .get()
            .build()

        http.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Gagal mengambil kurs: HTTP ${resp.code}")

            val parsed = json.decodeFromString(ExchangeRateApiResponse.serializer(), body)
            val rate = parsed.rates["IDR"] ?: throw IOException("Kurs IDR tidak tersedia")
            if (rate <= 0.0) throw IOException("Kurs IDR tidak valid")

            ExchangeRate(
                usdToIdr = rate,
                date = parsed.time_last_update_utc.ifBlank { parsed.time_next_update_utc }
            ).also {
                cachedRate = it
                cachedAt = System.currentTimeMillis()
            }
        }
    }

    companion object {
        private const val CACHE_MS = 60L * 60L * 1000L

        @Volatile
        private var cachedRate: ExchangeRate? = null

        @Volatile
        private var cachedAt: Long = 0L
    }
}

data class ExchangeRate(
    val usdToIdr: Double,
    val date: String
)

@Serializable
private data class ExchangeRateApiResponse(
    val result: String = "",
    val time_last_update_utc: String = "",
    val time_next_update_utc: String = "",
    val rates: Map<String, Double> = emptyMap()
)
