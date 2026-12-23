package com.catalyst.ai.service

import com.catalyst.ai.data.TransactionType

/**
 * Klasifier kategori murni Kotlin (bebas dependency Android) untuk menebak kategori
 * transaksi Indonesia dari judul/isi notifikasi maupun deskripsi merchant.
 */
object CategoryClassifier {

    private data class Rule(val category: String, val pattern: Regex)

    private val RULES = listOf(
        Rule(
            "Makanan",
            Regex(
                """(?:gofood|grabfood|shopeefood|makan(?:an)?|\bfood\b|resto(?:ran)?|restaurant|cafe|kafe|kopi|coffee|warung|warteg|padang|kantin|kuliner|bakery|roti|\bkue\b|boba|es\s*teh|soto|bakso|\bmie\b|gacoan|ayam|geprek|nasi|sate|pecel|seblak|dimsum|ramen|sushi|pizza|burger|\bkfc\b|\bmcd\b|mcdonald|hokben|solaria|richeese|j\.?co|dunkin|starbucks|sbux|fore\s*coffee|kenangan|janji\s*jiwa|\btuku\b|point\s*coffee|mixue|chatime|momoyo|wedrink|holland\s*bakery|breadtalk|es\s*krim|ice\s*cream|gelato|catering|katering|jajan|snack|minuman|kedai|angkringan|pujasera|bebek|steak|seafood|martabak)""",
                RegexOption.IGNORE_CASE
            )
        ),
        Rule(
            "Transportasi",
            Regex(
                """(?:\bspbu\b|pertamina|pertashop|mypertamina|pertalite|pertamax|dexlite|\bsolar\b|\bshell\b|bp[\s-]?akr|vivo\s*energy|bensin|\bbbm\b|e-?toll|\btol\b|jasa\s*marga|flazz|e-?money|brizzi|tapcash|parkir|parkee|secure\s*parking|centre\s*park|sky\s*parking|goride|gocar|gobluebird|grabcar|grabbike|\bgrab\b|\bgojek\b|maxim|indrive|blue\s*bird|taksi|taxi|kereta|\bkai\b|\bkrl\b|commuter|\bmrt\b|\blrt\b|whoosh|transjakarta|busway|damri|garuda\s*indonesia|citilink|lion\s*air|airasia|bengkel|ahass|shop\s*&\s*drive|ganti\s*oli|\boli\b|tambal\s*ban|cuci\s*motor|cuci\s*mobil|ojek|ojol|transport)""",
                RegexOption.IGNORE_CASE
            )
        ),
        Rule(
            "Tagihan",
            Regex(
                """(?:listrik|\bpln\b|pdam|pam\s*jaya|indihome|biznet|myrepublic|first\s*media|iconnet|oxygen|wifi|internet|pulsa|paket\s*data|kuota|telkomsel|indosat|\bim3\b|smartfren|\bxl\b|\baxis\b|by\.?u|pascabayar|postpaid|bpjs|asuransi|premi|prudential|allianz|manulife|cicilan|angsuran|paylater|kredivo|akulaku|spaylater|gopaylater|indodana|home\s*credit|adira|leasing|pajak|\bpbb\b|samsat|stnk|\bipl\b|\bkost?\b|kontrakan|telkom)""",
                RegexOption.IGNORE_CASE
            )
        ),
        Rule(
            "Kesehatan",
            Regex(
                """(?:kesehatan|apotek|apotik|farmasi|pharmacy|kimia\s*farma|k-?24|guardian|watsons|century|\bobat\b|vitamin|suplemen|dokter|klinik|clinic|puskesmas|rumah\s*sakit|\brsud\b|\brsia\b|\brsu\b|hospital|siloam|hermina|mitra\s*keluarga|prodia|halodoc|alodokter|dental|\bgigi\b|optik|kacamata|medical)""",
                RegexOption.IGNORE_CASE
            )
        ),
        Rule(
            "Hiburan",
            Regex(
                """(?:hiburan|bioskop|cinema|\bxxi\b|\bcgv\b|cinepolis|tix\s*id|m-?tix|nonton|netflix|spotify|youtube\s*premium|yt\s*premium|disney|vidio|\bviu\b|iqiyi|wetv|apple\s*music|icloud|google\s*one|chatgpt|openai|canva|steam|playstation|xbox|nintendo|roblox|mobile\s*legends|mlbb|free\s*fire|pubg|valorant|genshin|codashop|unipin|voucher\s*game|top\s*up\s*game|\bgame\b|karaoke|billiard|bowling|\bgym\b|fitness|dufan|ancol|wisata|rekreasi|hotel|staycation|konser)""",
                RegexOption.IGNORE_CASE
            )
        ),
        Rule(
            "Investasi",
            Regex(
                """(?:investasi|reksa\s*dana|saham|obligasi|\bsbn\b|sukuk|\bemas\b|antam|pegadaian|bibit|bareksa|ajaib|stockbit|pluang|pintu|indodax|tokocrypto|reku|triv|binance|kripto|crypto|deposito)""",
                RegexOption.IGNORE_CASE
            )
        ),
        Rule(
            "Belanja",
            Regex(
                """(?:belanja|minimarket|supermarket|hypermarket|swalayan|toserba|indomaret|alfamart|alfamidi|lawson|familymart|circle\s*k|superindo|hypermart|transmart|lotte|ranch\s*market|farmers\s*market|\baeon\b|mr\.?\s*diy|ace\s*hardware|azko|ikea|informa|miniso|uniqlo|matahari|gramedia|decathlon|erafone|ibox|digimap|tokopedia|\bshopee(?!pay)\b|lazada|blibli|tiktok\s*shop|zalora|sociolla|sephora|skincare|kosmetik|baju|pakaian|sepatu|elektronik|gadget|perabot|laundry|sembako|groceries|\btoko\b|\bstore\b|\bmart\b|market)""",
                RegexOption.IGNORE_CASE
            )
        ),
        Rule(
            "Tagihan",
            Regex(
                """(?:tagihan|billing|invoice|\biuran\b|\bkredit\b)""",
                RegexOption.IGNORE_CASE
            )
        ),
        Rule(
            "Gaji",
            Regex(
                """(?:\bgaji\b|salary|payroll|\bupah\b|\bhonor\b)""",
                RegexOption.IGNORE_CASE
            )
        ),
        Rule(
            "Bonus",
            Regex(
                """(?:bonus|insentif|komisi|\bthr\b|reward|cashback|hadiah|dividen|bunga\s*tabungan|bagi\s*hasil)""",
                RegexOption.IGNORE_CASE
            )
        ),
        Rule(
            "Transfer",
            Regex(
                """(?:top\s*up|topup|isi\s*saldo|transfer|e-?wallet|bi-?fast|kirim\s*dana|kirim\s*uang|pindah\s*saldo|tarik\s*tunai)""",
                RegexOption.IGNORE_CASE
            )
        )
    )

    private val ALIASES = mapOf(
        "makanan" to "Makanan", "food" to "Makanan", "f&b" to "Makanan", "kuliner" to "Makanan", "makan" to "Makanan", "minuman" to "Makanan",
        "belanja" to "Belanja", "shopping" to "Belanja", "groceries" to "Belanja", "retail" to "Belanja",
        "transportasi" to "Transportasi", "transport" to "Transportasi", "bbm" to "Transportasi", "bensin" to "Transportasi", "fuel" to "Transportasi",
        "tagihan" to "Tagihan", "bills" to "Tagihan", "utilities" to "Tagihan", "utilitas" to "Tagihan",
        "kesehatan" to "Kesehatan", "health" to "Kesehatan", "medical" to "Kesehatan",
        "hiburan" to "Hiburan", "entertainment" to "Hiburan",
        "investasi" to "Investasi", "investment" to "Investasi",
        "transfer" to "Transfer", "topup" to "Transfer", "top up" to "Transfer",
        "gaji" to "Gaji", "salary" to "Gaji",
        "bonus" to "Bonus",
        "lainnya" to "Lainnya", "other" to "Lainnya", "others" to "Lainnya"
    )

    fun normalizeCategory(raw: String): String {
        val clean = raw.trim()
        if (clean.isBlank()) return ""
        return ALIASES[clean.lowercase()] ?: ""
    }

    fun classify(text: String, type: TransactionType = TransactionType.PENGELUARAN): String {
        val clean = text.trim()
        if (clean.isBlank()) return "Lainnya"
        return RULES.firstOrNull { it.pattern.containsMatchIn(clean) }?.category ?: "Lainnya"
    }

    /**
     * Gabungkan kategori hasil AI dengan aturan lokal:
     * - Jika AI mengembalikan kosong/"Lainnya", gunakan hasil deteksi lokal.
     * - Jika AI menebak "Transfer" (sering terjadi pada notif QRIS/VA) padahal ada kata kunci merchant
     *   spesifik (mis. SPBU -> Transportasi, Alfamart -> Belanja), utamakan hasil lokal.
     */
    fun resolveFinalCategory(
        aiCategory: String?,
        contextText: String,
        type: TransactionType
    ): String {
        val local = classify(contextText, type)
        val aiNorm = normalizeCategory(aiCategory.orEmpty())
        if (aiNorm.isBlank() || aiNorm == "Lainnya") return local
        if (aiNorm == "Transfer" && local != "Lainnya" && local != "Transfer") return local
        return aiNorm
    }
}
