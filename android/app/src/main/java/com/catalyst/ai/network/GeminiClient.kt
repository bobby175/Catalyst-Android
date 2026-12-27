package com.catalyst.ai.network

import android.util.Base64
import com.catalyst.ai.data.CustomCategoryDto
import com.catalyst.ai.data.ReceiptParseResult
import com.catalyst.ai.service.ScreenTextExtractor
import com.catalyst.ai.ui.SUPPORTED_CATEGORY_ICON_KEYS
import com.catalyst.ai.ui.generateCategoryIconLocally
import com.catalyst.ai.ui.matchWalletFromText
import com.catalyst.ai.ui.sanitizeHexColor
import com.catalyst.ai.ui.validateAndroidSvgPath
import com.catalyst.ai.util.normalizeIsoDate
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Klien Gemini yang minim: pakai HTTP langsung agar tidak menambah dependency SDK.
 * Mengirim foto struk / bukti transfer M-Banking + prompt JSON-only, lalu parse hasilnya.
 */
class GeminiClient(
    private val http: OkHttpClient,
    private val json: Json,
    private val settings: com.catalyst.ai.data.SettingsRepository,
    private val model: String = "gemini-2.5-flash"
) {
    suspend fun generateText(prompt: String): String = withContext(Dispatchers.IO) {
        val apiKey = settings.get().geminiKey
        require(apiKey.isNotBlank()) { "Gemini API key belum diatur. Buka Pengaturan." }

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(parts = listOf(GeminiPart(text = prompt)))
            ),
            generationConfig = GenerationConfig(
                temperature = 0.35f,
                thinkingConfig = ThinkingConfig(thinkingBudget = 0)
            )
        )

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
        val body = json.encodeToString(request)
            .toRequestBody("application/json".toMediaType())

        val req = Request.Builder().url(url).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IOException(friendlyGeminiError(resp.code, text))
            }
            extractText(text)
        }
    }

    /**
     * Klien dengan batas waktu total yang ketat untuk teks pendek (pesan notifikasi).
     * Pakai callTimeout OkHttp, bukan withTimeout coroutine: execute() yang memblokir
     * tidak ikut berhenti saat coroutine dibatalkan.
     */
    private val quickHttp: OkHttpClient by lazy {
        http.newBuilder().callTimeout(8, TimeUnit.SECONDS).build()
    }

    private val fastTextHttp: OkHttpClient by lazy {
        http.newBuilder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .writeTimeout(3, TimeUnit.SECONDS)
            .callTimeout(4, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Teks pendek & bervariasi (mis. pesan notifikasi "pencatatan berhasil").
     * Gagal cepat (maks ~8 detik); pemanggil wajib menyiapkan teks cadangan.
     */
    suspend fun generateShortText(prompt: String, maxOutputTokens: Int = 100): String =
        withContext(Dispatchers.IO) {
            val apiKey = settings.get().geminiKey
            require(apiKey.isNotBlank()) { "Gemini API key belum diatur." }

            val request = GeminiRequest(
                contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                generationConfig = GenerationConfig(
                    temperature = 0.9f,
                    maxOutputTokens = maxOutputTokens,
                    thinkingConfig = ThinkingConfig(thinkingBudget = 0)
                )
            )
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
            val body = json.encodeToString(request).toRequestBody("application/json".toMediaType())
            val req = Request.Builder().url(url).post(body).build()
            quickHttp.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IOException("Gemini ${resp.code}")
                extractText(text)
            }
        }

    suspend fun parseReceipt(imageBytes: ByteArray): ReceiptParseResult = withContext(Dispatchers.IO) {
        val apiKey = settings.get().geminiKey
        require(apiKey.isNotBlank()) { "Gemini API key belum diatur. Buka Pengaturan → AI Scan untuk mengisinya." }

        val base64 = Base64.encodeToString(imageBytes, Base64.NO_WRAP)

        val today = todayIso()
        val prompt = """
            Kamu adalah asisten keuangan yang mengekstrak data dari foto struk belanja ATAU gambar bukti transfer M-Banking / E-Wallet Indonesia (seperti DANA, GoPay, OVO, ShopeePay, BCA, BRImo/BRI, Livin Mandiri, BNI/Wondr, SeaBank, Bank Jago, BSI, CIMB OCTO, Flip, Jenius, Permata, BTN, NeoBank, QRIS, BI-FAST).
            Tanggal hari ini: $today.
            Perhatikan logo, header, warna khas (misal DANA warna biru / logo DANA / "DANA Protection", GoPay, OVO, ShopeePay, BCA, Livin Mandiri, BRImo, BNI, SeaBank, Jago, dll.), watermark, atau teks aplikasi pengirim pada gambar untuk mendeteksi nama dompet/bank sumber dana.
            Balas HANYA dengan JSON valid (tanpa code fence, tanpa penjelasan) dengan skema:
            {
              "merchant": string (nama toko/merchant, atau untuk bukti transfer isi "Transfer ke <Nama Penerima>" / nama tujuan),
              "tanggal": string format yyyy-MM-dd (jika tanggal tidak tertera pada bukti/struk, WAJIB isi "$today", JANGAN isi null atau string kosong),
              "total": number (nominal utama transaksi dalam rupiah, tanpa pemisah ribuan, tanpa simbol; tambahkan biaya admin jika tertera pada bukti transfer),
              "kategori": string (salah satu: Makanan, Belanja, Transportasi, Kesehatan, Hiburan, Tagihan, Investasi, Transfer, Gaji, Bonus, Lainnya. Panduan: SPBU/Pertamina/Shell/BBM/Tol/Parkir/Ojek/Kereta/Bengkel -> Transportasi; Warteg/Resto/Kopi/KFC/Gacoan/Mixue/GoFood -> Makanan; Alfamart/Indomaret/Tokopedia/Shopee/Supermarket -> Belanja; PLN/PDAM/Pulsa/Kuota/WiFi/BPJS/Cicilan -> Tagihan; Apotek/Kimia Farma/Klinik/RS/Halodoc -> Kesehatan; XXI/CGV/Netflix/Spotify/Game/Hotel -> Hiburan; Bibit/Pluang/Saham/Emas/Crypto -> Investasi; Top up/Transfer antar rekening -> Transfer; Gaji/Payroll -> Gaji; Bonus/THR/Cashback -> Bonus. Hindari "Lainnya" bila merchant jelas),
              "deskripsi": string (ringkasan item belanja, atau berita/catatan transfer + bank tujuan, maksimal 120 karakter),
              "tipe": string ("Pengeluaran" atau "Pemasukan", default "Pengeluaran" untuk bukti transfer keluar/pembayaran),
              "akun": string (nama aplikasi e-wallet atau bank sumber pengirim yang mengeluarkan bukti transaksi ini, contoh: "DANA", "GoPay", "OVO", "ShopeePay", "BCA", "Mandiri", "BRI", "BNI", "Kartu Kredit", "Tunai", atau tulis nama bank aslinya seperti "SeaBank", "Bank Jago", "Krom Bank", "BSI", "CIMB", "Flip", "Lainnya" jika berasal dari bank/dompet lain)
            }
            Jika suatu field teks tidak yakin, isi dengan "" (JANGAN pernah isi null), kecuali total isi 0 dan tanggal isi "$today".
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(text = prompt),
                        GeminiPart(inlineData = InlineData(mimeType = "image/jpeg", data = base64))
                    )
                )
            ),
            generationConfig = GenerationConfig(
                temperature = 0.1f,
                responseMimeType = "application/json",
                thinkingConfig = ThinkingConfig(thinkingBudget = 0)
            )
        )

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
        val body = json.encodeToString(request)
            .toRequestBody("application/json".toMediaType())

        val req = Request.Builder().url(url).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IOException(friendlyGeminiError(resp.code, text))
            }
            extractParsedJson(text)
        }
    }

    /**
     * Hasil klasifikasi + ekstraksi AI khusus notifikasi MacroDroid.
     * [isTransaction] = false menandakan AI mengonfirmasi notifikasi adalah iklan/promo/info/reminder.
     */
    data class NotificationAiResult(
        val isTransaction: Boolean,
        val parsed: ReceiptParseResult? = null
    )

    /**
     * Verifikasi & perkaya notifikasi MacroDroid dengan Gemini (batas waktu ketat 4 detik).
     * TIDAK pernah jatuh ke ScreenTextExtractor regex fallback; jika jaringan gagal/timeout return null
     * agar pemanggil tetap memakai hasil [MacroDroidParser.parseLocally] yang sudah tervalidasi.
     */
    suspend fun enrichMacroNotification(rawText: String): NotificationAiResult? = withContext(Dispatchers.IO) {
        val apiKey = settings.get().geminiKey
        if (apiKey.isBlank()) return@withContext null
        val today = todayIso()
        runCatching {
            val prompt = """
                Kamu adalah filter & parser notifikasi transaksi perbankan/e-wallet Indonesia yang SANGAT KETAT.
                Tanggal hari ini: $today.
                Notifikasi:
                \"\"\"$rawText\"\"\"

                ATURAN WAJIB:
                1. Tentukan dulu apakah notifikasi ini adalah BUKTI TRANSAKSI KEUANGAN YANG SUDAH BENAR-BENAR SELESAI TERJADI (uang benar-benar keluar/masuk/terdebit/terkredit/cashback sudah diterima/biaya resmi bank terpotong).
                2. WAJIB set "is_transaction": false dan "total": 0 jika notifikasi berupa:
                   - Iklan, promo, diskon, voucher, kupon, penawaran cashback ("dapat cashback", "s/d Rp...", "klaim"), game berhadiah, undian, drama/konten/komunitas.
                   - Kenaikan atau penawaran limit ("Limit buat kamu bayar QRIS nambah Rp500.000", "limit baru/naik/bertambah", "limit paylater/pinjaman").
                   - Ringkasan/pengingat tagihan atau tawaran ubah cicilan ("Total tagihan Rp... bisa dilunasi atau dibagi jadi cicilan", "tagihan bulan ini", "jatuh tempo", "klik buat cek detailnya").
                   - Pengingat kantong/rekening tidak aktif/dormant, info fitur baru, pengumuman suku bunga, ajakan pakai/bayar ("Yuk...").
                   - OTP, kode verifikasi, info login, atau transaksi GAGAL/dibatalkan/menunggu pembayaran (kecuali jika eksplisit menyebut potongan "Biaya saldo tidak mencukupi").
                3. Hanya jika "is_transaction": true, isi detail transaksi dengan akurat (JANGAN pernah isi null untuk field string).
                4. Untuk field "merchant": JANGAN pernah mengisi nomor call center/telepon (seperti "1500 746", "021-...", "14000"), tanda strip "-", atau potongan kalimat ajakan ("Klik di sini", "cicilan. Klik buat"). Jika nama merchant tidak tertulis di notifikasi, isi nama metode/bank singkat seperti "Kartu Debit Jago" atau "Transaksi Bank Jago".

                Balas HANYA dengan JSON valid:
                {
                  "is_transaction": boolean,
                  "merchant": string,
                  "tanggal": string (yyyy-MM-dd, default "$today"),
                  "total": number (rupiah, 0 jika bukan transaksi),
                  "kategori": string (Makanan, Belanja, Transportasi, Kesehatan, Hiburan, Tagihan, Investasi, Transfer, Gaji, Bonus, Lainnya),
                  "deskripsi": string (ringkas maks 120 karakter, JANGAN salin mentah label "Aplikasi: ... Judul: ..."),
                  "tipe": string ("Pengeluaran" atau "Pemasukan"),
                  "akun": string (contoh: "DANA", "GoPay", "OVO", "ShopeePay", "BCA", "Mandiri", "BRI", "BNI", "Krom Bank", "Bank Jago", "SeaBank")
                }
            """.trimIndent()
            val request = GeminiRequest(
                contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                generationConfig = GenerationConfig(
                    temperature = 0.05f,
                    responseMimeType = "application/json",
                    thinkingConfig = ThinkingConfig(thinkingBudget = 0)
                )
            )
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
            val body = json.encodeToString(request).toRequestBody("application/json".toMediaType())
            val req = Request.Builder().url(url).post(body).build()
            fastTextHttp.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IOException("Gemini ${resp.code}")
                val raw = extractText(text).trim()
                val cleaned = raw.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
                val obj = json.parseToJsonElement(cleaned).jsonObject
                val isTx = obj["is_transaction"]?.jsonPrimitive?.content?.trim()?.lowercase()
                if (isTx == "false" || isTx == "0") {
                    return@use NotificationAiResult(isTransaction = false, parsed = null)
                }
                val parsed = parseReceiptJsonObject(cleaned)
                if (parsed.total <= 0.0) {
                    NotificationAiResult(isTransaction = false, parsed = null)
                } else {
                    NotificationAiResult(isTransaction = true, parsed = parsed)
                }
            }
        }.getOrNull()
    }

    /**
     * Ekstrak bukti transfer yang dibagikan dalam bentuk teks (text/plain).
     * Menggunakan Gemini jika API key tersedia, atau fallback ke parser regex lokal.
     */
    suspend fun parseReceiptText(rawText: String, fastTimeout: Boolean = false): ReceiptParseResult = withContext(Dispatchers.IO) {
        val apiKey = settings.get().geminiKey
        val today = todayIso()
        if (apiKey.isNotBlank()) {
            runCatching {
                val prompt = """
                    Kamu adalah asisten keuangan yang mengekstrak data dari teks bukti transfer M-Banking / E-Wallet / struk transaksi / notifikasi bank Indonesia berikut:
                    Tanggal hari ini: $today.
                    \"\"\"$rawText\"\"\"
                    Balas HANYA dengan JSON valid (tanpa code fence) dengan skema:
                    {
                      "merchant": string,
                      "tanggal": string format yyyy-MM-dd (jika tanggal tidak tertera pada teks/notifikasi, WAJIB isi "$today", JANGAN isi null atau kosong),
                      "total": number (rupiah),
                      "kategori": string (salah satu: Makanan, Belanja, Transportasi, Kesehatan, Hiburan, Tagihan, Investasi, Transfer, Gaji, Bonus, Lainnya. Pemetaan wajib: SPBU/Pertamina/Shell/BBM/Tol/Parkir/Ojek/Kereta/Bengkel -> Transportasi; Warteg/Resto/Kopi/KFC/Gacoan/Mixue/GoFood -> Makanan; Alfamart/Indomaret/Tokopedia/Shopee/Supermarket -> Belanja; PLN/PDAM/Pulsa/Kuota/WiFi/BPJS/Cicilan -> Tagihan; Apotek/Kimia Farma/Klinik/RS/Halodoc -> Kesehatan; XXI/CGV/Netflix/Spotify/Game/Hotel -> Hiburan; Bibit/Pluang/Saham/Emas/Crypto -> Investasi; Top up/Transfer antar rekening -> Transfer; Gaji/Payroll -> Gaji; Bonus/THR/Cashback -> Bonus. Hindari "Lainnya" jika nama merchant/tujuan terlihat),
                      "deskripsi": string,
                      "tipe": string ("Pengeluaran" untuk pembayaran/QRIS/transfer keluar/transaksi e-wallet berhasil dari bank pengirim; "Pemasukan" untuk dana masuk/terima/berhasil top up/top up masuk/refund/gaji/bonus),
                      "akun": string (nama e-wallet atau bank pemilik notifikasi, contoh: "DANA", "GoPay", "OVO", "ShopeePay", "BCA", "Mandiri", "BRI", "BNI", "Krom Bank", "Bank Jago", atau nama bank lainnya)
                    }
                    Jangan pernah mengembalikan nilai JSON null untuk field string.
                """.trimIndent()
                val request = GeminiRequest(
                    contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                    generationConfig = GenerationConfig(
                        temperature = 0.1f,
                        responseMimeType = "application/json",
                        thinkingConfig = ThinkingConfig(thinkingBudget = 0)
                    )
                )
                val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
                val body = json.encodeToString(request).toRequestBody("application/json".toMediaType())
                val req = Request.Builder().url(url).post(body).build()
                val client = if (fastTimeout) fastTextHttp else http
                client.newCall(req).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IOException("Gemini ${resp.code}")
                    extractParsedJson(text)
                }
            }.getOrNull()?.let { if (it.total > 0) return@withContext it }
        }

        // Fallback ke parser regex lokal jika tidak ada Gemini API key
        val parsed = ScreenTextExtractor.parseFinancialText(rawText)
        val detectedWallet = matchWalletFromText(rawText, treatAnyNonBlankAsOtherWallet = false).orEmpty()
        ReceiptParseResult(
            merchant = parsed.merchant.ifBlank { "Bukti Transfer" },
            tanggal = todayIso(),
            total = parsed.amount ?: 0.0,
            kategori = parsed.category.ifBlank { "Lainnya" },
            deskripsi = rawText.trim().replace("\n", " ").take(120),
            tipe = parsed.type?.display ?: "Pengeluaran",
            akun = detectedWallet
        )
    }

    /**
     * Ekstrak perintah suara bahasa Indonesia menjadi transaksi terstruktur.
     * Pair<ReceiptParseResult, usedGemini>.
     */
    suspend fun parseVoiceCommand(spokenText: String): Pair<ReceiptParseResult, Boolean> =
        withContext(Dispatchers.IO) {
            val clean = spokenText.trim()
            require(clean.isNotBlank()) { "Kalimat suara kosong." }
            val today = todayIso()
            val yesterday = relativeIsoDate(-1)

            val apiKey = settings.get().geminiKey
            if (apiKey.isNotBlank()) {
                val aiRes = runCatching {
                    val prompt = """
                        Kamu adalah asisten pencatatan keuangan pribadi di Indonesia yang mengubah perintah suara menjadi data transaksi JSON.
                        Tanggal hari ini: $today. Tanggal kemarin: $yesterday.
                        Kalimat pengguna: "$clean"
                        Aturan:
                        - Pahami angka lisan/singkatan (contoh: "dua puluh lima ribu" = 25000, "25rb" = 25000, "50k" = 50000, "1,5 juta" = 1500000, "setengah juta" = 500000, "gocap" = 50000, "ceban" = 10000, "goban" = 50000).
                        - Jika menyebut "kemarin", pakai tanggal $yesterday; selain itu default $today.
                        - Pahami tipe ("Pemasukan" bila terima/gaji/dapat/bonus/pemasukan/refund/masuk, selain itu "Pengeluaran").
                        - Kategori WAJIB salah satu dari: Makanan, Belanja, Transportasi, Kesehatan, Hiburan, Tagihan, Gaji, Bonus, Lainnya.
                        - Akun/dompet jika disebut: "DANA", "GoPay", "OVO", "ShopeePay", "BCA", "Mandiri", "BRI", "BNI", "Kartu Kredit", "Tunai", atau nama bank lain (misal SeaBank, Bank Jago, BSI). Jika tidak disebut, isi "".
                        Balas HANYA dengan JSON valid tanpa penjelasan atau markdown:
                        {
                          "merchant": string,
                          "tanggal": string (yyyy-MM-dd),
                          "total": number,
                          "kategori": string,
                          "deskripsi": string (ringkasan singkat maks 120 karakter),
                          "tipe": string ("Pengeluaran" atau "Pemasukan"),
                          "akun": string
                        }
                    """.trimIndent()
                    val request = GeminiRequest(
                        contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                        generationConfig = GenerationConfig(
                            temperature = 0.1f,
                            responseMimeType = "application/json",
                            thinkingConfig = ThinkingConfig(thinkingBudget = 0)
                        )
                    )
                    val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
                    val body = json.encodeToString(request).toRequestBody("application/json".toMediaType())
                    val req = Request.Builder().url(url).post(body).build()
                    http.newCall(req).execute().use { resp ->
                        val text = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) throw IOException("Gemini ${resp.code}")
                        extractParsedJson(text)
                    }
                }.getOrNull()

                if (aiRes != null && (aiRes.total > 0 || aiRes.merchant.isNotBlank())) {
                    return@withContext aiRes.copy(
                        tanggal = aiRes.tanggal.ifBlank { today }
                    ) to true
                }
            }

            // Fallback parser lokal cerdas jika offline atau Gemini API key belum diatur
            parseVoiceLocally(clean, today, yesterday) to false
        }

    /**
     * Fallback audio multimodal langsung ke Gemini jika SpeechRecognizer perangkat tidak tersedia.
     */
    suspend fun parseVoiceAudio(audioBytes: ByteArray, mimeType: String = "audio/mp4"): ReceiptParseResult =
        withContext(Dispatchers.IO) {
            val apiKey = settings.get().geminiKey
            require(apiKey.isNotBlank()) { "Gemini API key diperlukan untuk memproses rekaman audio langsung." }
            val today = todayIso()
            val yesterday = relativeIsoDate(-1)
            val base64 = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
            val prompt = """
                Dengarkan rekaman suara catatan keuangan bahasa Indonesia ini, lalu ubah menjadi JSON transaksi.
                Tanggal hari ini: $today. Tanggal kemarin: $yesterday.
                Balas HANYA dengan JSON valid:
                {
                  "merchant": string,
                  "tanggal": string (yyyy-MM-dd),
                  "total": number,
                  "kategori": string (Makanan, Belanja, Transportasi, Kesehatan, Hiburan, Tagihan, Gaji, Bonus, Lainnya),
                  "deskripsi": string (ringkasan isi ucapan maks 120 karakter),
                  "tipe": string ("Pengeluaran" atau "Pemasukan"),
                  "akun": string (DANA, GoPay, OVO, ShopeePay, BCA, Mandiri, BRI, BNI, Tunai, Kartu Kredit, atau bank lain; "" jika tidak disebut)
                }
            """.trimIndent()
            val request = GeminiRequest(
                contents = listOf(
                    GeminiContent(
                        parts = listOf(
                            GeminiPart(text = prompt),
                            GeminiPart(inlineData = InlineData(mimeType = mimeType, data = base64))
                        )
                    )
                ),
                generationConfig = GenerationConfig(
                    temperature = 0.1f,
                    responseMimeType = "application/json",
                    thinkingConfig = ThinkingConfig(thinkingBudget = 0)
                )
            )
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
            val body = json.encodeToString(request).toRequestBody("application/json".toMediaType())
            val req = Request.Builder().url(url).post(body).build()
            http.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IOException("Gemini ${resp.code}: ${text.take(300)}")
                }
                extractParsedJson(text)
            }
        }

    private fun parseVoiceLocally(
        rawText: String,
        today: String,
        yesterday: String
    ): ReceiptParseResult {
        val lower = rawText.lowercase()
        val parsed = ScreenTextExtractor.parseFinancialText(rawText)
        val spokenAmt = parseIndonesianAmount(lower) ?: parsed.amount ?: 0.0
        val isIncome = lower.contains("gaji") ||
            lower.contains("terima") ||
            lower.contains("dapat") ||
            lower.contains("pemasukan") ||
            lower.contains("bonus") ||
            lower.contains("masuk") ||
            lower.contains("refund") ||
            lower.contains("jual")
        val tipe = if (isIncome) "Pemasukan" else (parsed.type?.display ?: "Pengeluaran")
        val tanggal = if (lower.contains("kemarin")) yesterday else today
        val wallet = matchWalletFromText(rawText, treatAnyNonBlankAsOtherWallet = false).orEmpty()
        val merchantGuess = cleanVoiceMerchant(rawText)
        return ReceiptParseResult(
            merchant = merchantGuess.ifBlank { parsed.category },
            tanggal = tanggal,
            total = spokenAmt,
            kategori = parsed.category.ifBlank { if (isIncome) "Gaji" else "Lainnya" },
            deskripsi = rawText.trim().take(120),
            tipe = tipe,
            akun = wallet
        )
    }

    private fun parseIndonesianAmount(lower: String): Double? {
        if (lower.contains("setengah juta")) return 500_000.0
        Regex("""(\d+(?:[.,]\d+)?)\s*(?:jt|juta)\b""").find(lower)?.let { m ->
            val v = m.groupValues[1].replace(",", ".").toDoubleOrNull()
            if (v != null && v > 0) return v * 1_000_000.0
        }
        Regex("""(\d+(?:[.,]\d+)?)\s*(?:rb|ribu|k)\b""").find(lower)?.let { m ->
            val v = m.groupValues[1].replace(",", ".").toDoubleOrNull()
            if (v != null && v > 0) return v * 1_000.0
        }
        // Angka kata sederhana bahasa Indonesia (mis. "dua puluh lima ribu", "seratus ribu")
        val wordUnits = mapOf(
            "satu" to 1, "se" to 1, "dua" to 2, "tiga" to 3, "empat" to 4,
            "lima" to 5, "enam" to 6, "tujuh" to 7, "delapan" to 8, "sembilan" to 9
        )
        var total = 0.0
        var cur = 0.0
        val tokens = lower.replace("-", " ").split(Regex("""\s+"""))
        var matchedWordNum = false
        for (tok in tokens) {
            when {
                tok == "seribu" -> { cur += 1000; matchedWordNum = true }
                tok == "seratus" -> { cur += 100; matchedWordNum = true }
                tok == "sepuluh" -> { cur += 10; matchedWordNum = true }
                tok == "sebelas" -> { cur += 11; matchedWordNum = true }
                tok == "belas" -> { cur += 10; matchedWordNum = true }
                tok == "puluh" -> { cur = (if (cur == 0.0) 1.0 else cur) * 10; matchedWordNum = true }
                tok == "ratus" -> { cur = (if (cur == 0.0) 1.0 else cur) * 100; matchedWordNum = true }
                tok == "ribu" || tok == "rb" -> {
                    total += (if (cur == 0.0) 1.0 else cur) * 1000
                    cur = 0.0
                    matchedWordNum = true
                }
                tok == "juta" || tok == "jt" -> {
                    total += (if (cur == 0.0) 1.0 else cur) * 1_000_000
                    cur = 0.0
                    matchedWordNum = true
                }
                tok in wordUnits -> {
                    cur += wordUnits.getValue(tok)
                    matchedWordNum = true
                }
                tok.toDoubleOrNull() != null && cur == 0.0 && total == 0.0 -> {
                    cur = tok.toDouble()
                }
            }
        }
        val combined = total + cur
        if (matchedWordNum && combined >= 100) return combined
        if (lower.contains("ceban")) return 10_000.0
        if (lower.contains("gocap") || lower.contains("goban")) return 50_000.0
        if (lower.contains("goceng")) return 5_000.0
        if (lower.contains("seceng")) return 1_000.0
        return null
    }

    private fun cleanVoiceMerchant(rawText: String): String {
        val cleaned = rawText
            .replace(Regex("""\b(tadi|kemarin|hari ini|barusan|beli|bayar|jajan|terima|dapat|masuk|pakai|pake|via|lewat|menggunakan|dari|ke|uang|saldo|seharga|sebesar|senilai|rp)\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\d+(?:[.,]\d+)?\s*(?:rb|ribu|k|jt|juta)?""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\b(dana|gopay|ovo|shopeepay|bca|mandiri|bri|bni|tunai|cash|kartu kredit)\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return cleaned.take(40).split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
    }

    private fun relativeIsoDate(deltaDays: Int): String {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, deltaDays)
        return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time)
    }

    private fun friendlyGeminiError(code: Int, rawBody: String): String {
        val lower = rawBody.lowercase()
        return when {
            lower.contains("reported as leaked") || lower.contains("leaked") ->
                "API Key Gemini ini sudah diblokir Google karena terdeteksi bocor. Buat API Key baru gratis di aistudio.google.com/apikey lalu ganti di Pengaturan → AI Scan."
            lower.contains("api_key_invalid") || lower.contains("api key not valid") || (code == 400 && lower.contains("api key")) ->
                "API Key Gemini tidak valid. Buat kunci baru di aistudio.google.com/apikey lalu simpan di Pengaturan → AI Scan."
            code == 429 || lower.contains("resource_exhausted") || lower.contains("quota") ->
                "Kuota Gemini AI sedang penuh sementara. Coba lagi beberapa saat lagi."
            code == 403 ->
                "Akses Gemini AI ditolak (403). Periksa atau ganti API Key Gemini di Pengaturan → AI Scan."
            else -> "Gemini $code: ${rawBody.take(240)}"
        }
    }

    private fun extractText(rawResponse: String): String {
        val root = json.parseToJsonElement(rawResponse).jsonObject
        val candidate = root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
            ?: throw IOException("Gemini: tidak ada kandidat respons")
        val parts = candidate["content"]?.jsonObject?.get("parts")?.jsonArray
            ?: throw IOException("Gemini: format respons tak dikenal")

        return parts.mapNotNull { p ->
            p.jsonObject["text"]?.jsonPrimitive?.contentOrNullSafe()
        }.joinToString("\n").trim().ifBlank {
            throw IOException("Gemini: tidak ada teks")
        }
    }

    private fun extractParsedJson(rawResponse: String): ReceiptParseResult {
        val root = json.parseToJsonElement(rawResponse).jsonObject
        val candidate = root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
            ?: throw IOException("Gemini: tidak ada kandidat respons")
        val parts = candidate["content"]?.jsonObject?.get("parts")?.jsonArray
            ?: throw IOException("Gemini: format respons tak dikenal")

        val textJson = parts.firstNotNullOfOrNull { p ->
            p.jsonObject["text"]?.jsonPrimitive?.contentOrNullSafe()
        } ?: throw IOException("Gemini: tidak ada teks")

        val cleaned = textJson.trim().removeSurrounding("```json", "```").removeSurrounding("```").trim()
        return parseReceiptJsonObject(cleaned)
    }

    /**
     * Memindai halaman buku tamu / buku catatan amplop/buwuh lama (tulisan tangan atau cetak)
     * menggunakan Gemini Vision. Mengembalikan banyak baris sekaligus agar bisa direview sebelum disimpan.
     */
    suspend fun parseReceptionBook(
        imageBytes: ByteArray,
        isGiftMode: Boolean
    ): List<ScannedReceptionRow> = withContext(Dispatchers.IO) {
        val apiKey = settings.get().geminiKey
        require(apiKey.isNotBlank()) { "Gemini API key belum diatur. Isi di Pengaturan untuk memakai Scan Buku Lama." }

        val base64 = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
        val prompt = if (isGiftMode) {
            """
            Kamu membaca foto halaman buku catatan pemberian kado/amplop kondangan (orang Indonesia menghadiri acara teman/manten).
            Ekstrak SEMUA baris data yang terbaca secara berurutan dari atas ke bawah.
            Balas HANYA dengan JSON Array valid (tanpa code fence, tanpa teks lain) berisi objek dengan format:
            [
              {
                "name": "nama manten/penerima/tuan rumah",
                "address": "alamat atau kota jika tertera (kosongkan jika tidak ada)",
                "amount": angka rupiah bulat tanpa titik/simbol (contoh "100rb" -> 100000, "1jt" -> 1000000; 0 jika hanya barang),
                "detailKado": "nama barang kado jika ada (kosongkan jika hanya uang)",
                "eventName": "jenis acara misal Pernikahan / Khitanan / Syukuran jika tertera, default Pernikahan",
                "tanggal": "yyyy-MM-dd jika tertulis tanggal, kosongkan jika tidak jelas",
                "catatan": "keterangan tambahan singkat jika ada"
              }
            ]
            Abaikan baris judul kolom tabel seperti No/Nama/Alamat/Jumlah. Jika tidak ada data terbaca, balas [].
            """.trimIndent()
        } else {
            """
            Kamu membaca foto halaman buku tamu / buku catatan amplop resepsi Indonesia (sering berupa tulisan tangan atau tabel).
            Ekstrak SEMUA baris nama tamu dan nominal amplop yang terbaca berurutan dari atas ke bawah.
            Balas HANYA dengan JSON Array valid (tanpa code fence, tanpa teks lain) berisi objek dengan format:
            [
              {
                "name": "nama lengkap tamu/pemberi",
                "address": "alamat/kampung/daerah jika tertera (kosongkan jika tidak ada)",
                "amount": angka rupiah bulat tanpa titik/koma/simbol (contoh "50rb"/"50.000"/"50k" -> 50000; jika hanya tertulis angka kecil seperti "100" pada kolom ribuan rupiah sesuaikan konteks tabel, jika ragu baca angka apa adanya),
                "detailKado": "isi jika berupa kado barang non-tunai",
                "eventName": "",
                "tanggal": "yyyy-MM-dd jika tertulis tanggal pada baris, kosongkan jika tidak ada",
                "catatan": "keterangan singkat jika ada"
              }
            ]
            Abaikan judul kolom seperti No/Nama/Alamat/Nominal. Jika tidak ada data terbaca, balas [].
            """.trimIndent()
        }

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(text = prompt),
                        GeminiPart(inlineData = InlineData(mimeType = "image/jpeg", data = base64))
                    )
                )
            ),
            generationConfig = GenerationConfig(
                temperature = 0.1f,
                responseMimeType = "application/json",
                thinkingConfig = ThinkingConfig(thinkingBudget = 0)
            )
        )

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
        val body = json.encodeToString(request).toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(url).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IOException(friendlyGeminiError(resp.code, text))
            }
            extractScannedReceptionRows(text)
        }
    }

    /**
     * Menghasilkan desain ikon vektor 24×24 (SVG path) + fallback iconKey + palet warna harmonis
     * untuk kategori custom menggunakan Gemini AI, dengan fallback lokal cerdas bila offline / tanpa API key.
     * Pair<CustomCategoryDto, usedAi>.
     */
    suspend fun generateCategoryIcon(categoryName: String): Pair<CustomCategoryDto, Boolean> =
        withContext(Dispatchers.IO) {
            val cleanName = categoryName.trim().replace(Regex("""\s+"""), " ").take(32)
            require(cleanName.isNotBlank()) { "Nama kategori tidak boleh kosong." }

            val localFallback = generateCategoryIconLocally(cleanName)
            val apiKey = settings.get().geminiKey.trim()
            if (apiKey.isBlank()) {
                return@withContext localFallback to false
            }

            val allowedKeys = SUPPORTED_CATEGORY_ICON_KEYS.joinToString(", ")
            val prompt = """
                Kamu adalah desainer ikon Material Design 24x24 untuk aplikasi keuangan pribadi di Indonesia.
                Desainkan 1 logo kategori minimal, tegas, dan mudah dikenali untuk kategori: "$cleanName".

                Balas HANYA JSON valid tanpa markdown dengan skema:
                {
                  "svgPath": "string path SVG valid untuk viewBox 0 0 24 24 (gaya siluet solid seperti Material Icons, koordinat di dalam 2..22, perintah M/L/H/V/C/Q/A/Z, maks 420 karakter)",
                  "iconKey": "pilih SATU kunci paling cocok dari: $allowedKeys",
                  "emoji": "1 emoji tunggal yang paling cocok",
                  "tintHex": "#RRGGBB warna aksen tegas & kontras tinggi (jangan putih/terlalu terang)",
                  "bgHex": "#RRGGBB warna pastel lembut yang serasi dengan tintHex"
                }
            """.trimIndent()

            val aiResult = runCatching {
                val request = GeminiRequest(
                    contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                    generationConfig = GenerationConfig(
                        temperature = 0.35f,
                        responseMimeType = "application/json",
                        thinkingConfig = ThinkingConfig(thinkingBudget = 0)
                    )
                )
                val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
                val body = json.encodeToString(request).toRequestBody("application/json".toMediaType())
                val req = Request.Builder().url(url).post(body).build()
                quickHttp.newCall(req).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IOException(friendlyGeminiError(resp.code, text))
                    parseCategoryIconResponse(cleanName, text, localFallback)
                }
            }.getOrNull()

            if (aiResult != null) aiResult to true else localFallback to false
        }

    private fun parseCategoryIconResponse(
        categoryName: String,
        rawResponse: String,
        fallback: CustomCategoryDto
    ): CustomCategoryDto {
        val raw = extractText(rawResponse)
        val cleaned = raw.trim().removeSurrounding("```json", "```").removeSurrounding("```").trim()
        val obj = parseJson.parseToJsonElement(cleaned).jsonObject
        val rawSvg = obj["svgPath"]?.jsonPrimitive?.contentOrNullSafe().orEmpty()
        val validSvg = validateAndroidSvgPath(rawSvg)
        val rawKey = obj["iconKey"]?.jsonPrimitive?.contentOrNullSafe()?.lowercase().orEmpty()
        val safeKey = if (rawKey in SUPPORTED_CATEGORY_ICON_KEYS) rawKey else fallback.iconKey
        val emoji = obj["emoji"]?.jsonPrimitive?.contentOrNullSafe()?.take(8).orEmpty().ifBlank { fallback.emoji }
        val tintHex = sanitizeHexColor(obj["tintHex"]?.jsonPrimitive?.contentOrNullSafe(), fallback.tintHex)
        val bgHex = sanitizeHexColor(obj["bgHex"]?.jsonPrimitive?.contentOrNullSafe(), fallback.bgHex)
        return CustomCategoryDto(
            name = categoryName,
            svgPath = validSvg,
            iconKey = safeKey,
            emoji = emoji,
            tintHex = tintHex,
            bgHex = bgHex,
            createdAt = System.currentTimeMillis()
        )
    }

    private fun extractScannedReceptionRows(rawResponse: String): List<ScannedReceptionRow> {
        val raw = extractText(rawResponse)
        val cleaned = raw.trim().removeSurrounding("```json", "```").removeSurrounding("```").trim()
        val arr = json.parseToJsonElement(cleaned).jsonArray
        return arr.mapNotNull { el ->
            val obj = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
            val name = obj["name"]?.jsonPrimitive?.contentOrNullSafe()?.trim().orEmpty()
            if (name.isBlank()) return@mapNotNull null
            val rawAmt = obj["amount"]?.jsonPrimitive?.contentOrNullSafe()?.replace("[^0-9.]".toRegex(), "").orEmpty()
            ScannedReceptionRow(
                name = name,
                address = obj["address"]?.jsonPrimitive?.contentOrNullSafe()?.trim().orEmpty(),
                amount = rawAmt.toDoubleOrNull() ?: 0.0,
                detailKado = obj["detailKado"]?.jsonPrimitive?.contentOrNullSafe()?.trim().orEmpty(),
                eventName = obj["eventName"]?.jsonPrimitive?.contentOrNullSafe()?.trim().orEmpty(),
                tanggal = obj["tanggal"]?.jsonPrimitive?.contentOrNullSafe()?.trim().orEmpty(),
                catatan = obj["catatan"]?.jsonPrimitive?.contentOrNullSafe()?.trim().orEmpty()
            )
        }
    }

    /**
     * Asisten AI Finance Coach: menjawab pertanyaan keuangan pengguna berdasarkan ringkasan
     * data aktual (aset, arus kas, budget, goal, kantong, kartu kredit, hutang, crypto).
     */
    suspend fun askFinanceCoach(
        financialContext: String,
        history: List<Pair<String, String>>,
        question: String
    ): String = withContext(Dispatchers.IO) {
        val apiKey = settings.get().geminiKey.trim()
        require(apiKey.isNotBlank()) { "Gemini API Key belum diatur di Pengaturan." }

        val systemInstruction = """
            Kamu adalah Catalyst AI Finance, penasihat keuangan pribadi yang jujur, ringkas, praktis, dan memakai bahasa Indonesia yang natural.
            Aturan WAJIB:
            1. Gunakan HANYA angka dari DATA KEUANGAN PENGGUNA di bawah. Jangan mengarang transaksi atau angka yang tidak ada.
            2. Jawab terstruktur, langsung ke inti (pakai poin singkat + nominal Rp yang rapi), maksimal ~180 kata kecuali pengguna meminta simulasi detail.
            3. Berikan 1–2 saran konkret yang bisa langsung dilakukan minggu ini.
            4. Jika data untuk pertanyaan tertentu kosong, katakan jujur dan sarankan data apa yang perlu dicatat.

            $financialContext
        """.trimIndent()

        val recentHistory = history.takeLast(6).joinToString("\n") { (role, msg) ->
            "${if (role == "user") "Pengguna" else "Catalyst AI"}: ${msg.take(400)}"
        }
        val fullPrompt = buildString {
            appendLine(systemInstruction)
            if (recentHistory.isNotBlank()) {
                appendLine()
                appendLine("=== RIWAYAT PERCAKAPAN SEBELUMNYA ===")
                appendLine(recentHistory)
            }
            appendLine()
            appendLine("=== PERTANYAAN PENGGUNA SAAT INI ===")
            appendLine(question.trim())
        }

        val request = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = fullPrompt)))),
            generationConfig = GenerationConfig(
                temperature = 0.35f,
                maxOutputTokens = 700,
                thinkingConfig = ThinkingConfig(thinkingBudget = 0)
            )
        )
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
        val body = json.encodeToString(request).toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(url).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IOException(friendlyGeminiError(resp.code, text))
            }
            val root = json.parseToJsonElement(text).jsonObject
            val reply = root["candidates"]?.jsonArray
                ?.firstOrNull()?.jsonObject
                ?.get("content")?.jsonObject
                ?.get("parts")?.jsonArray
                ?.firstOrNull()?.jsonObject
                ?.get("text")?.jsonPrimitive?.content
                ?.trim()
                .orEmpty()
            if (reply.isBlank()) throw IOException("Respons Gemini kosong.")
            reply
        }
    }

    companion object {
        private val NULLISH_TEXT = setOf("null", "undefined", "n/a", "none", "nan")
        private val STRICT_ISO_DATE = Regex("""^\d{4}-\d{2}-\d{2}$""")
        private val parseJson = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }

        internal fun kotlinx.serialization.json.JsonPrimitive.contentOrNullSafe(): String? {
            if (this is JsonNull) return null
            val raw = runCatching { content }.getOrNull()?.trim() ?: return null
            if (raw.isEmpty() || raw.lowercase() in NULLISH_TEXT) return null
            return raw
        }

        internal fun parseReceiptJsonObject(cleaned: String): ReceiptParseResult {
            val obj: JsonObject = parseJson.parseToJsonElement(cleaned).jsonObject
            val rawDate = obj["tanggal"]?.jsonPrimitive?.contentOrNullSafe().orEmpty()
            val safeDate = normalizeIsoDate(rawDate).takeIf { STRICT_ISO_DATE.matches(it) }.orEmpty()
            return ReceiptParseResult(
                merchant = obj["merchant"]?.jsonPrimitive?.contentOrNullSafe().orEmpty(),
                tanggal = safeDate,
                total = obj["total"]?.jsonPrimitive?.contentOrNullSafe()?.toDoubleOrNull() ?: 0.0,
                kategori = obj["kategori"]?.jsonPrimitive?.contentOrNullSafe().orEmpty(),
                deskripsi = obj["deskripsi"]?.jsonPrimitive?.contentOrNullSafe().orEmpty(),
                tipe = obj["tipe"]?.jsonPrimitive?.contentOrNullSafe().orEmpty(),
                akun = obj["akun"]?.jsonPrimitive?.contentOrNullSafe().orEmpty()
            )
        }
    }

    /**
     * Memverifikasi format + melakukan pengecekan live ke server Google Gemini (1 token)
     * SEBELUM menyimpan API Key, sehingga key salah format, tidak valid, atau diblokir/bocor
     * tidak akan pernah tersimpan.
     */
    suspend fun validateApiKey(rawKey: String): GeminiKeyValidationResult = withContext(Dispatchers.IO) {
        val clean = rawKey.trim()
        val fmt = GeminiApiKeyValidator.validateFormat(clean)
        if (fmt is GeminiKeyValidationResult.Invalid) return@withContext fmt

        val probeReq = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = "ok")))),
            generationConfig = GenerationConfig(
                maxOutputTokens = 1,
                thinkingConfig = ThinkingConfig(thinkingBudget = 0)
            )
        )
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$clean"
        val body = json.encodeToString(probeReq).toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(url).post(body).build()

        runCatching {
            quickHttp.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    GeminiKeyValidationResult.Valid("API Key Gemini valid & aktif ✓")
                } else {
                    GeminiApiKeyValidator.classifyHttpError(resp.code, text)
                }
            }
        }.getOrElse { err ->
            GeminiKeyValidationResult.Invalid(
                "Gagal menghubungi server Google Gemini untuk verifikasi (${err.message ?: "offline"}). Periksa internet lalu coba lagi."
            )
        }
    }
}

sealed class GeminiKeyValidationResult {
    data class Valid(val message: String) : GeminiKeyValidationResult()
    data class Invalid(val message: String) : GeminiKeyValidationResult()
}

object GeminiApiKeyValidator {
    private val VALID_KEY_REGEX = Regex("""^AIza[0-9A-Za-z_\-]{31,60}$""")

    fun validateFormat(rawKey: String): GeminiKeyValidationResult {
        val clean = rawKey.trim()
        if (clean.isEmpty()) {
            return GeminiKeyValidationResult.Invalid("API Key Gemini kosong.")
        }
        if (clean.any { it.isWhitespace() }) {
            return GeminiKeyValidationResult.Invalid(
                "API Key tidak boleh mengandung spasi atau baris baru. Salin ulang key utuh dari aistudio.google.com/apikey."
            )
        }
        if (!clean.startsWith("AIza")) {
            return GeminiKeyValidationResult.Invalid(
                "Format API Key Gemini tidak valid — harus diawali \"AIza...\" dari aistudio.google.com/apikey."
            )
        }
        if (!VALID_KEY_REGEX.matches(clean)) {
            return GeminiKeyValidationResult.Invalid(
                "Panjang atau karakter API Key Gemini tidak valid (${clean.length} karakter). Pastikan key disalin utuh."
            )
        }
        return GeminiKeyValidationResult.Valid("Format valid")
    }

    fun classifyHttpError(code: Int, rawBody: String): GeminiKeyValidationResult.Invalid {
        val lower = rawBody.lowercase()
        val msg = when {
            lower.contains("reported as leaked") || lower.contains("leaked") ->
                "API Key Gemini ini diblokir Google karena terdeteksi bocor. Buat API Key baru gratis di aistudio.google.com/apikey."
            lower.contains("api_key_invalid") || lower.contains("api key not valid") || (code == 400 && lower.contains("api key")) ->
                "API Key Gemini tidak valid. Periksa kembali atau buat kunci baru di aistudio.google.com/apikey."
            code == 429 || lower.contains("resource_exhausted") || lower.contains("quota") ->
                "API Key tidak dapat diverifikasi karena kuota/limit sedang penuh (429). Coba beberapa saat lagi atau gunakan kunci baru."
            code == 403 ->
                "Akses API Key Gemini ditolak Google (403). Pastikan kunci aktif & tidak dibatasi."
            else ->
                "Verifikasi API Key gagal (HTTP $code). Periksa kembali API Key Anda."
        }
        return GeminiKeyValidationResult.Invalid(msg)
    }
}

data class ScannedReceptionRow(
    val id: String = java.util.UUID.randomUUID().toString(),
    val selected: Boolean = true,
    val name: String,
    val address: String = "",
    val amount: Double = 0.0,
    val detailKado: String = "",
    val eventName: String = "",
    val tanggal: String = "",
    val catatan: String = ""
)

@Serializable
private data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GenerationConfig? = null
)

@Serializable
private data class GeminiContent(val parts: List<GeminiPart>)

@Serializable
private data class GeminiPart(
    val text: String? = null,
    val inlineData: InlineData? = null
)

@Serializable
private data class InlineData(val mimeType: String, val data: String)

@Serializable
private data class GenerationConfig(
    val temperature: Float? = null,
    val responseMimeType: String? = null,
    val maxOutputTokens: Int? = null,
    val thinkingConfig: ThinkingConfig? = null
)

@Serializable
private data class ThinkingConfig(
    val thinkingBudget: Int? = null
)
