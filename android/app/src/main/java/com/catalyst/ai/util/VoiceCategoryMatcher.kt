package com.catalyst.ai.util

import com.catalyst.ai.data.CustomCategoryDto
import com.catalyst.ai.data.ReceiptParseResult
import com.catalyst.ai.ui.CategoryList
import kotlin.math.abs

/**
 * Pencocok kategori kustom & bawaan khusus untuk pencatatan suara Bahasa Indonesia.
 * Mendukung:
 * 1. Penyebutan eksplisit ("kategori kopi", "masuk kategori skincare", "buat kucing")
 * 2. Pencocokan nama kategori kustom langsung & kata-kata turunan / sinonim Indonesia sehari-hari
 * 3. Toleransi typo ringan hasil Speech-to-Text (Levenshtein <= 1 untuk kata >= 5 huruf)
 * 4. Pembuatan aturan prompt Gemini AI agar AI memprioritaskan kategori kustom pengguna
 */
object VoiceCategoryMatcher {

    private data class SemanticCluster(
        val nameHints: List<String>,
        val spokenKeywords: List<String>
    )

    private val SEMANTIC_CLUSTERS = listOf(
        SemanticCluster(
            nameHints = listOf("kopi", "ngopi", "coffee", "kafe", "cafe", "minuman", "boba", "teh"),
            spokenKeywords = listOf(
                "kopi", "ngopi", "coffee", "latte", "americano", "espresso", "cappuccino", "matcha",
                "kenangan", "janji jiwa", "fore", "starbucks", "tuku", "point coffee", "mixue",
                "chatime", "boba", "es teh", "kafe", "cafe", "warkop"
            )
        ),
        SemanticCluster(
            nameHints = listOf("kucing", "anabul", "pet", "hewan", "anjing", "peliharaan"),
            spokenKeywords = listOf(
                "kucing", "anabul", "whiskas", "royal canin", "me-o", "bolt", "pasir kucing",
                "petshop", "pet shop", "grooming", "dokter hewan", "vet", "pakan", "wet food", "dry food", "anjing"
            )
        ),
        SemanticCluster(
            nameHints = listOf("skincare", "kosmetik", "kecantikan", "beauty", "perawatan", "salon", "barber"),
            spokenKeywords = listOf(
                "skincare", "skinker", "sunscreen", "serum", "toner", "moisturizer", "facial wash",
                "sabun muka", "kosmetik", "makeup", "make up", "lipstik", "bedak", "salon",
                "potong rambut", "barber", "creambath", "lulur", "parfum", "sociolla"
            )
        ),
        SemanticCluster(
            nameHints = listOf("sedekah", "infak", "infaq", "zakat", "donasi", "amal", "sosial"),
            spokenKeywords = listOf(
                "sedekah", "shodaqoh", "infak", "infaq", "zakat", "donasi", "amal", "kotak amal",
                "masjid", "jumat berkah", "yatim", "sumbangan", "kitabisa", "baznas"
            )
        ),
        SemanticCluster(
            nameHints = listOf("rokok", "vape", "tembakau", "udud"),
            spokenKeywords = listOf(
                "rokok", "udud", "sampoerna", "surya", "gudang garam", "marlboro", "djarum",
                "vape", "liquid", "coil", "catridge", "cartridge", "pod", "foom", "relX"
            )
        ),
        SemanticCluster(
            nameHints = listOf("olahraga", "gym", "fitness", "sport", "lari", "futsal", "badminton", "padel"),
            spokenKeywords = listOf(
                "gym", "fitness", "olahraga", "futsal", "badminton", "bulutangkis", "padel",
                "tenis", "renang", "lari", "sepeda", "sewa lapangan", "membership gym", "whey", "protein"
            )
        ),
        SemanticCluster(
            nameHints = listOf("anak", "bayi", "balita", "susu", "sekolah", "pendidikan", "kuliah", "kursus"),
            spokenKeywords = listOf(
                "popok", "pampers", "diapers", "susu formula", "susu anak", "mainan", "uang saku",
                "jajan anak", "spp", "uang sekolah", "buku pelajaran", "les", "kursus", "bimbel", "ukt", "kuliah"
            )
        ),
        SemanticCluster(
            nameHints = listOf("motor", "mobil", "kendaraan", "servis", "bengkel", "bensin", "bbm", "parkir"),
            spokenKeywords = listOf(
                "oli", "ganti oli", "servis", "service", "bengkel", "cuci motor", "cuci mobil",
                "tambal ban", "ban bocor", "pertamax", "pertalite", "pertamina", "shell", "bensin", "bbm", "spbu", "tol", "parkir"
            )
        ),
        SemanticCluster(
            nameHints = listOf("orang tua", "ortu", "keluarga", "mama", "ibu", "ayah", "bapak", "istri", "suami", "pasangan", "pacar", "kencan", "dating"),
            spokenKeywords = listOf(
                "orang tua", "ortu", "mama", "ibu", "bapak", "ayah", "keluarga", "kiriman rumah",
                "istri", "suami", "pasangan", "pacar", "nge-date", "ngedate", "kencan", "anniversary"
            )
        ),
        SemanticCluster(
            nameHints = listOf("laundry", "londri", "cuci", "rumah", "kos", "kost", "kontrakan", "sewa"),
            spokenKeywords = listOf(
                "laundry", "londri", "cuci baju", "setrika", "bayar kos", "bayar kost",
                "uang kos", "kontrakan", "sewa kamar", "galon", "aqua", "gas elpiji", "lpg", "token listrik"
            )
        ),
        SemanticCluster(
            nameHints = listOf("hobi", "game", "gaming", "topup", "top up", "buku", "koleksi", "musik"),
            spokenKeywords = listOf(
                "top up", "topup", "diamond", "mobile legends", "mlbb", "valorant", "steam",
                "genshin", "ps5", "nintendo", "komik", "novel", "gramedia", "konser", "gitar"
            )
        ),
        SemanticCluster(
            nameHints = listOf("nikah", "wedding", "resepsi", "kondangan", "kado", "hadiah"),
            spokenKeywords = listOf(
                "kondangan", "amplop", "kado", "hadiah", "nikah", "wedding", "seserahan", "resepsi", "ulang tahun", "ultah"
            )
        ),
        SemanticCluster(
            nameHints = listOf("bisnis", "usaha", "jualan", "modal", "stok", "bahan", "kerja", "kantor"),
            spokenKeywords = listOf(
                "modal usaha", "stok barang", "bahan baku", "packing", "lakban", "kardus",
                "ongkir", "iklan", "ads", "kantor", "print", "fotokopi", "atk"
            )
        ),
        SemanticCluster(
            nameHints = listOf("jajan", "cemilan", "camilan", "snack", "martabak", "eskrim", "es krim"),
            spokenKeywords = listOf(
                "jajan", "cemilan", "camilan", "snack", "martabak", "seblak", "cilok", "batagor",
                "gorengan", "eskrim", "es krim", "donat", "kue", "roti", "bakery", "chitato"
            )
        )
    )

    private val STOP_WORDS = setOf(
        "dan", "atau", "yang", "untuk", "buat", "dari", "ke", "di", "pakai", "pake", "lewat", "via",
        "beli", "bayar", "uang", "biaya", "dana", "biar", "masuk", "keluar", "transaksi", "kategori",
        "tadi", "kemarin", "hari", "ini", "barusan", "ribu", "juta", "rupiah", "rp"
    )

    private val BUILTIN_RULES: List<Pair<String, Regex>> = listOf(
        "Gaji" to Regex("""\b(gaji|payroll|honor|upah)\b""", RegexOption.IGNORE_CASE),
        "Bonus" to Regex("""\b(bonus|thr|insentif|cashback|hadiah|dividen|komisi)\b""", RegexOption.IGNORE_CASE),
        "Investasi" to Regex("""\b(saham|reksadana|reksa dana|bibit|pluang|emas|logam mulia|crypto|bitcoin|deposito|investasi|nabung)\b""", RegexOption.IGNORE_CASE),
        "Transfer" to Regex("""\b(transfer|tf|kirim uang|top up|topup|tarik tunai|penarikan tunai|ambil tunai|narik tunai|tarik atm|penarikan atm|cash withdrawal|atm withdrawal)\b""", RegexOption.IGNORE_CASE),
        "Transportasi" to Regex("""\b(bensin|bbm|pertamax|pertalite|pertamina|shell|spbu|parkir|tol|ojek|gojek|grab|maxim|kereta|krl|mrt|bus|transjakarta|tiket pesawat|transport|bengkel|servis|oli)\b""", RegexOption.IGNORE_CASE),
        "Tagihan" to Regex("""\b(listrik|pln|token|air|pdam|wifi|indihome|biznet|internet|pulsa|paket data|kuota|bpjs|tagihan|cicilan|kredivo|akulaku|paylater|kartu kredit|pajak|kos|kost|kontrakan)\b""", RegexOption.IGNORE_CASE),
        "Kesehatan" to Regex("""\b(obat|apotek|kimia farma|k24|dokter|klinik|rumah sakit|rs|halodoc|vitamin|checkup|cek lab|gigi|sehat)\b""", RegexOption.IGNORE_CASE),
        "Hiburan" to Regex("""\b(nonton|bioskop|xxi|cgv|netflix|spotify|youtube premium|disney|game|hiburan|tiket|konser|karaoke|hotel|liburan|wisata)\b""", RegexOption.IGNORE_CASE),
        "Belanja" to Regex("""\b(belanja|indomaret|alfamart|alfamidi|supermarket|superindo|hypermart|transmart|tokopedia|shopee|lazada|blibli|baju|sepatu|tas|elektronik|toko)\b""", RegexOption.IGNORE_CASE),
        "Makanan" to Regex("""\b(makan|sarapan|makan siang|makan malam|kopi|ngopi|resto|restoran|cafe|kafe|warung|warteg|nasi|padang|mie|bakmie|gacoan|ayam|geprek|soto|sate|bakso|minum|jajan|snack|kfc|mcd|hokben|mixue|gofood|grabfood|shopeefood)\b""", RegexOption.IGNORE_CASE)
    )

    private val EXPLICIT_CATEGORY_CUE = Regex(
        """(?:masuk\s+kategori|kategori|pos\s+anggaran|pos)\s+([a-z0-9][a-z0-9\s&-]{1,28})""",
        RegexOption.IGNORE_CASE
    )

    private val CASH_WITHDRAWAL_SPEECH_REGEX = Regex(
        """\b(?:tarik\s+tunai|penarikan\s+tunai|ambil\s+tunai|ambil\s+uang(?:\s+tunai|\s+di\s+atm)?|narik\s+tunai|tarik\s+(?:uang\s+)?(?:di\s+)?atm|narik\s+(?:uang\s+)?(?:di\s+)?atm|penarikan\s+(?:uang\s+|dana\s+)?(?:di\s+)?atm|cash\s+withdrawal|atm\s+withdrawal)\b""",
        RegexOption.IGNORE_CASE
    )

    /** Deteksi perintah suara tarik tunai / ambil uang ATM agar dicatat sebagai Transfer (<Bank> → Tunai). */
    fun isCashWithdrawalSpeech(spokenText: String): Boolean {
        val clean = spokenText.trim()
        if (clean.isBlank()) return false
        return CASH_WITHDRAWAL_SPEECH_REGEX.containsMatchIn(clean)
    }

    /** Deteksi hasil parse suara yang merupakan perpindahan saldo tarik tunai ke dompet Tunai. */
    fun isCashWithdrawalResult(res: ReceiptParseResult): Boolean {
        if (res.akun.isBlank() || res.akun.equals("Tunai", ignoreCase = true)) return false
        if (res.kategori.equals("Transfer", ignoreCase = true) &&
            res.merchant.equals("Transfer ke Tunai", ignoreCase = true)
        ) return true
        return isCashWithdrawalSpeech("${res.merchant} ${res.deskripsi}")
    }

    /**
     * Daftar lengkap nama kategori yang tersedia (bawaan + kustom pengguna).
     */
    fun availableCategoryNames(customCategories: List<CustomCategoryDto>): List<String> {
        val base = CategoryList.filterNot { it.equals("Lainnya", ignoreCase = true) }
        val seen = base.mapTo(HashSet()) { it.lowercase() }
        val customs = customCategories
            .map { it.name.trim() }
            .filter { it.isNotBlank() && !it.equals("Lainnya", ignoreCase = true) && seen.add(it.lowercase()) }
        return base + customs + listOf("Lainnya")
    }

    /**
     * Bangun instruksi kategori dinamis untuk prompt Gemini AI (suara teks & audio)
     * agar AI mengetahui seluruh kategori kustom pengguna dan memprioritaskannya saat kata-katanya cocok.
     */
    fun buildGeminiCategoryPromptRule(customCategories: List<CustomCategoryDto>): String {
        val allNames = availableCategoryNames(customCategories)
        val customNames = customCategories
            .map { it.name.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
        return if (customNames.isEmpty()) {
            "- Kategori WAJIB salah satu dari: ${allNames.joinToString(", ")}."
        } else {
            buildString {
                append("- Kategori WAJIB persis salah satu dari daftar ini: ${allNames.joinToString(", ")}.\n")
                append("- PRIORITAS KATEGORI KUSTOM PENGGUNA: Pengguna memiliki kategori kustom berikut: ${customNames.joinToString(", ")}. ")
                append("Jika ucapan pengguna menyebut nama kategori kustom tersebut secara langsung (misal \"kategori ...\") ATAU menyebut barang/aktivitas/merchant yang erat kaitannya dengan kategori kustom tersebut, WAJIB pilih nama kategori kustom tersebut dibanding kategori umum (Makanan/Belanja/Lainnya).")
            }
        }
    }

    /**
     * Cocokkan kategori terbaik dari ucapan suara pengguna secara lokal (offline/instant).
     * Kategori kustom pengguna diprioritaskan di atas kategori bawaan apabila cocok!
     */
    fun matchCategoryFromSpeech(
        spokenText: String,
        customCategories: List<CustomCategoryDto>,
        isIncome: Boolean = false
    ): String {
        val clean = spokenText.trim()
        if (clean.isBlank()) return if (isIncome) "Gaji" else "Lainnya"
        val lower = normalizeText(clean)
        val allNames = availableCategoryNames(customCategories)

        // 1. Penyebutan eksplisit: "kategori <nama>" / "masuk kategori <nama>"
        EXPLICIT_CATEGORY_CUE.find(lower)?.let { m ->
            val cuePhrase = m.groupValues[1].trim()
            matchByBestName(cuePhrase, customCategories.map { it.name })?.let { return it }
            matchByBestName(cuePhrase, allNames)?.let { return it }
        }

        // 2. Cocokkan kategori KUSTOM (skor exact phrase > token > sinonim semantik > fuzzy)
        matchCustomCategoryScore(lower, customCategories)?.let { return it }

        // 3. Cocokkan kategori bawaan berdasarkan kata kunci
        for ((catName, regex) in BUILTIN_RULES) {
            if (regex.containsMatchIn(lower)) {
                return catName
            }
        }

        return if (isIncome) "Gaji" else "Lainnya"
    }

    /**
     * Rekonsiliasi hasil kategori dari Gemini AI agar:
     * - Ejaan & huruf besar/kecil sama persis dengan daftar kategori kustom/bawaan pengguna
     * - Jika pengguna menyebut eksplisit atau kata-katanya jelas cocok dengan kategori kustom
     *   namun AI malah memilih kategori umum ("Lainnya", "Makanan", "Belanja"), kategori kustom tetap menang.
     */
    fun reconcileAiCategory(
        aiCategory: String?,
        spokenText: String,
        customCategories: List<CustomCategoryDto>,
        isIncome: Boolean = false
    ): String {
        val allNames = availableCategoryNames(customCategories)
        val rawAi = aiCategory?.trim().orEmpty()
        val exactFromAll = allNames.firstOrNull { it.equals(rawAi, ignoreCase = true) }

        val lower = normalizeText(spokenText)
        // Jika user menyebut eksplisit "kategori <x>", selalu hormati
        EXPLICIT_CATEGORY_CUE.find(lower)?.let { m ->
            val cuePhrase = m.groupValues[1].trim()
            matchByBestName(cuePhrase, customCategories.map { it.name })?.let { return it }
            matchByBestName(cuePhrase, allNames)?.let { return it }
        }

        // Jika AI sudah tepat memilih salah satu kategori kustom, langsung pakai
        val aiIsCustom = customCategories.any { it.name.equals(exactFromAll, ignoreCase = true) }
        if (aiIsCustom && exactFromAll != null) return exactFromAll

        // Jika ucapan punya kecocokan kuat dengan kategori kustom pengguna, utamakan kategori kustom
        val strongCustom = matchCustomCategoryScore(lower, customCategories, minScore = 60)
        if (strongCustom != null && (exactFromAll == null || exactFromAll.equals("Lainnya", true) || exactFromAll.equals("Makanan", true) || exactFromAll.equals("Belanja", true))) {
            return strongCustom
        }

        // Jika AI mengembalikan nama mendekati kategori kustom (mis. typo kecil)
        if (rawAi.isNotBlank() && exactFromAll == null) {
            matchByBestName(normalizeText(rawAi), customCategories.map { it.name })?.let { return it }
            matchByBestName(normalizeText(rawAi), allNames)?.let { return it }
        }

        if (exactFromAll != null && !exactFromAll.equals("Lainnya", ignoreCase = true)) {
            return exactFromAll
        }

        return matchCategoryFromSpeech(spokenText, customCategories, isIncome)
    }

    /**
     * Bersihkan frasa "kategori <nama>" atau nama kategori kustom yang hanya diucapkan sebagai penanda
     * agar nama merchant di hasil suara tetap rapi.
     */
    fun stripSpokenCategoryCue(rawText: String, matchedCategory: String): String {
        var out = rawText
        if (matchedCategory.isNotBlank()) {
            val escaped = Regex.escape(matchedCategory.trim())
            out = out.replace(
                Regex("""\b(?:masuk\s+kategori|kategori|pos\s+anggaran|pos)\s+$escaped\b""", RegexOption.IGNORE_CASE),
                " "
            )
        }
        out = out.replace(Regex("""\b(?:masuk\s+kategori|kategori|pos\s+anggaran)\b""", RegexOption.IGNORE_CASE), " ")
        return out.replace(Regex("""\s+"""), " ").trim()
    }

    /**
     * Buat contoh kalimat suara dinamis yang menyertakan kategori kustom milik pengguna jika ada.
     */
    fun buildVoiceSamplePrompts(customCategories: List<CustomCategoryDto>): List<String> {
        val base = mutableListOf<String>()
        customCategories
            .map { it.name.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(2)
            .forEachIndexed { idx, name ->
                val sample = if (idx == 0) {
                    "Bayar $name 35rb pakai DANA"
                } else {
                    "Beli keperluan $name 50 ribu tunai"
                }
                base += sample
            }
        val defaults = listOf(
            "Beli kopi kenangan 28rb pakai DANA",
            "Makan siang nasi padang 35 ribu tunai",
            "Bayar tagihan listrik 350rb lewat BCA",
            "Terima gaji 8 juta masuk Mandiri"
        )
        for (d in defaults) {
            if (base.size >= 4) break
            base += d
        }
        return base
    }

    // ---------------- Internal scoring ----------------

    private fun matchCustomCategoryScore(
        normalizedSpeech: String,
        customCategories: List<CustomCategoryDto>,
        minScore: Int = 45
    ): String? {
        if (customCategories.isEmpty() || normalizedSpeech.isBlank()) return null
        val speechTokens = tokenize(normalizedSpeech)
        var bestName: String? = null
        var bestScore = 0

        for (cat in customCategories) {
            val cleanName = cat.name.trim()
            if (cleanName.isBlank()) continue
            val normName = normalizeText(cleanName)
            if (normName.isBlank()) continue

            var score = 0

            // A. Exact full phrase match dengan batas kata (paling kuat)
            val phraseRe = Regex("""(?:^|\s)${Regex.escape(normName)}(?:\s|$)""")
            if (phraseRe.containsMatchIn(normalizedSpeech)) {
                score = maxOf(score, 100 + normName.length)
            }

            // B. Semua token bermakna dari nama kategori muncul di ucapan
            val nameTokens = tokenize(normName).filter { it.length >= 2 && it !in STOP_WORDS }
            if (nameTokens.isNotEmpty()) {
                var matchedTokens = 0
                var fuzzyMatchedTokens = 0
                for (nt in nameTokens) {
                    if (speechTokens.any { it == nt || (nt.length >= 4 && (it.startsWith(nt) || nt.startsWith(it))) }) {
                        matchedTokens++
                    } else if (nt.length >= 5 && speechTokens.any { levenshteinAtMost1(it, nt) }) {
                        fuzzyMatchedTokens++
                    }
                }
                if (matchedTokens == nameTokens.size) {
                    score = maxOf(score, 90 + nameTokens.size * 5)
                } else if (matchedTokens > 0) {
                    val ratio = matchedTokens.toFloat() / nameTokens.size.toFloat()
                    score = maxOf(score, (60 * ratio).toInt() + matchedTokens * 8)
                } else if (fuzzyMatchedTokens > 0) {
                    score = maxOf(score, 52 + fuzzyMatchedTokens * 6)
                }
            }

            // C. Semantic cluster match (mis. kategori "Kopi" cocok dengan "latte", "starbucks"; "Kucing" cocok dengan "whiskas")
            for (cluster in SEMANTIC_CLUSTERS) {
                val catInCluster = cluster.nameHints.any { hint ->
                    normName == hint ||
                        normName.contains(hint) ||
                        nameTokens.any { it == hint }
                }
                if (catInCluster) {
                    val hitCount = cluster.spokenKeywords.count { kw ->
                        Regex("""(?:^|\s)${Regex.escape(kw)}(?:\s|$)""").containsMatchIn(normalizedSpeech)
                    }
                    if (hitCount > 0) {
                        score = maxOf(score, 68 + hitCount * 10)
                    }
                }
            }

            if (score > bestScore) {
                bestScore = score
                bestName = cleanName
            }
        }

        return if (bestScore >= minScore) bestName else null
    }

    private fun matchByBestName(cuePhrase: String, candidates: List<String>): String? {
        val normCue = normalizeText(cuePhrase)
        if (normCue.isBlank()) return null
        val cueTokens = tokenize(normCue)
        // Urutkan kandidat terpanjang dulu agar "Kopi Susu" menang atas "Kopi"
        val sorted = candidates.map { it.trim() }.filter { it.isNotBlank() }.sortedByDescending { it.length }
        for (cand in sorted) {
            val nc = normalizeText(cand)
            if (normCue == nc || normCue.startsWith("$nc ") || normCue.contains(" $nc ") || normCue.endsWith(" $nc")) {
                return cand
            }
        }
        for (cand in sorted) {
            val nc = normalizeText(cand)
            val candTokens = tokenize(nc).filter { it.length >= 3 && it !in STOP_WORDS }
            if (candTokens.isNotEmpty() && candTokens.any { ct ->
                    cueTokens.any { it == ct || (ct.length >= 5 && levenshteinAtMost1(it, ct)) }
                }
            ) {
                return cand
            }
        }
        return null
    }

    private fun normalizeText(raw: String): String =
        raw.lowercase()
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

    private fun tokenize(norm: String): List<String> =
        if (norm.isBlank()) emptyList() else norm.split(" ").filter { it.isNotBlank() }

    private fun levenshteinAtMost1(a: String, b: String): Boolean {
        if (a == b) return true
        val diff = abs(a.length - b.length)
        if (diff > 1) return false
        var i = 0
        var j = 0
        var edits = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) {
                i++; j++
            } else {
                edits++
                if (edits > 1) return false
                when {
                    a.length > b.length -> i++
                    b.length > a.length -> j++
                    else -> { i++; j++ }
                }
            }
        }
        if (i < a.length || j < b.length) edits++
        return edits <= 1
    }
}
