package com.catalyst.ai.service

import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.CustomBlockRuleDto
import com.catalyst.ai.data.ScreenCaptureEntity
import com.catalyst.ai.data.TransactionEntity
import com.catalyst.ai.data.TransactionType
import com.catalyst.ai.ui.canonicalAccountName
import com.catalyst.ai.ui.matchWalletFromText
import com.catalyst.ai.util.BankVaultCalculator
import com.catalyst.ai.util.nowHHmm
import com.catalyst.ai.util.sanitizeIsoDate
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

data class MacroDroidNotificationPayload(
    val appName: String = "",
    val appPackage: String = "",
    val title: String = "",
    val text: String = "",
    val channel: String = "",
    val explicitAccount: String = "",
    val autoSaveOverride: Boolean? = null
)

data class ParsedMacroTransaction(
    val amount: Double,
    val type: TransactionType,
    val category: String,
    val merchant: String,
    val deskripsi: String,
    val wallet: String,
    val tanggal: String = todayIso(),
    val usedGemini: Boolean = false,
    val isCashWithdrawal: Boolean = false
)

sealed class MacroDroidProcessResult {
    data class Saved(val tx: TransactionEntity) : MacroDroidProcessResult()
    data class PendingReview(val capture: ScreenCaptureEntity) : MacroDroidProcessResult()
    data class Ignored(val reason: String) : MacroDroidProcessResult()
}

/**
 * Parser murni Kotlin (tanpa android.util.Log) untuk memproses notifikasi transaksi MacroDroid.
 * Bisa diuji langsung lewat JVM unit test maupun dipanggil dari BroadcastReceiver.
 */
object MacroDroidParser {

    const val SOURCE_TAG = "macrodroid"

    /** Pemetaan package ID aplikasi perbankan & e-wallet Indonesia → nama akun kanonik Catalyst. */
    val PACKAGE_TO_WALLET: Map<String, String> = mapOf(
        // E-Wallet
        "id.dana" to "DANA",
        "com.gojek.app" to "GoPay",
        "com.gopay.app" to "GoPay",
        "ovo.id" to "OVO",
        "com.shopee.id" to "ShopeePay",
        "com.shopeepay.id" to "ShopeePay",
        "com.telkom.mwallet" to "LinkAja",
        "com.indomaret.isaku" to "i.Saku",
        "com.bca.sakuku" to "Sakuku",
        "com.astrapay.app" to "AstraPay",
        "com.mnc.motionpay" to "MotionPay",
        "com.dokuwallet.android" to "DOKU",
        "com.paypal.android.p2pmobile" to "PayPal",
        // Bank Digital
        "com.jago.digitalbanking" to "Bank Jago",
        "id.co.bankbkemobile.digitalbank" to "SeaBank",
        "id.krom.mobile" to "Krom Bank",
        "com.krom.android" to "Krom Bank",
        "com.gojek.gopay" to "GoPay",
        "com.finaccel.android" to "Kredivo",
        "com.emasdigi" to "Pluang",
        "com.bcadigital.blu" to "Blu by BCA",
        "com.btpn.dc" to "Jenius",
        "com.bnc.finance" to "Bank Neo (BNC)",
        "com.allo.bank" to "Allo Bank",
        "com.allobank.app" to "Allo Bank",
        "id.co.superbank.app" to "Superbank",
        "id.co.bjj.saqu" to "Bank Saqu",
        "com.hanabank.ebk.channel.android.hananbank" to "LINE Bank",
        "com.linebank" to "LINE Bank",
        "id.co.bankraya.app" to "Bank Raya",
        "com.aladinbank.app" to "Aladin Bank",
        "id.co.hibank.mobile" to "Hibank",
        "com.tunaiku.app" to "Amar Bank",
        "id.co.motionbank.app" to "MotionBank",
        // Bank Konvensional
        "com.bca" to "BCA",
        "com.bca.mybca.omni.android" to "BCA",
        "id.bmri.livin" to "Mandiri",
        "com.bankmandiri.mandirionline" to "Mandiri",
        "id.co.bri.brimo" to "BRI",
        "bri.delivery.brimobile" to "BRI",
        "id.bni.wondr" to "BNI",
        "src.com.bni" to "BNI",
        "com.bsm.activity2" to "BSI",
        "id.co.bankbsi.superapp" to "BSI",
        "id.co.cimbniaga.mobile.android" to "CIMB Niaga",
        "id.co.bankdanamon.dbank" to "Danamon",
        "net.myinfosys.permatamobilex" to "Permata",
        "id.co.btn.mobilebanking.android" to "BTN",
        "com.ocbc.onemobile" to "OCBC",
        "com.maybank2u.life" to "Maybank",
        "com.bankmega.msmile" to "Bank Mega",
        "com.bankdki.jakone" to "Bank DKI",
        "id.co.bankbjb.mobile" to "BJB"
    )

    private val PROMO_CHANNEL_KEYWORDS = listOf(
        "promo", "marketing", "campaign", "iklan", "offer", "ads", "announcement", "digest"
    )

    private val OTP_AND_PROMO_KEYWORDS = listOf(
        // OTP / Keamanan / Login / Kode tarik tunai tanpa kartu (belum ditarik)
        "otp", "kode verifikasi", "verification code", "kode rahasia", "kode keamanan",
        "kode tarik tunai", "kode penarikan", "berlaku sampai", "berlaku hingga",
        "jangan bagikan", "do not share", "kode pin", "reset password", "ganti password",
        "login baru", "perangkat baru", "percobaan login", "verifikasi akun", "ubah pin",
        // Transaksi gagal / batal / pending / belum dibayar
        "transaksi gagal", "pembayaran gagal", "transfer gagal", "top up gagal", "topup gagal",
        "gagal diproses", "dibatalkan", "tidak berhasil",
        "menunggu pembayaran", "belum dibayar", "kedaluwarsa", "kadaluarsa", "expired", "declined",
        // Pengingat, dormant, limit, pinjaman, pengumuman fitur / pemeliharaan
        "tidak aktif", "akan tidak aktif", "tidak ada transaksi", "dormant",
        "limit baru", "limit buat", "kenaikan limit", "tambah limit", "naikkan limit",
        "batas transaksi", "ubah limit", "tingkatkan limit", "sisa limit", "limit tersedia",
        "limit paylater", "limit kredit", "limit pinjaman", "limit cicilan", "limit qris",
        "gopay pinjam", "gopaylater cicil", "pinjaman hingga", "dana tunai",
        "cairkan sekarang", "ajukan sekarang", "pinjam sekarang", "mulai hari ini",
        "fitur baru", "update aplikasi", "pemeliharaan sistem", "maintenance",
        "syarat dan ketentuan", "kebijakan privasi", "suku bunga baru",
        "jatuh tempo tagihan", "pengingat tagihan", "jangan lupa bayar", "segera bayar",
        "waktunya bayar", "bayar sebelum", "sebelum jatuh tempo", "akan jatuh tempo", "hampir jatuh tempo",
        "total tagihan", "bisa dilunasi", "dibagi jadi cicilan", "ubah jadi cicilan",
        "ubah ke cicilan", "jadikan cicilan", "cicilan 0%", "tagihan bulan ini",
        "tagihan sudah terbit", "tagihan sudah keluar", "tagihan tersedia", "rincian tagihan",
        "cek tagihan", "bayar tagihanmu", "lunasi tagihan", "hindari denda",
        "klik di sini buat cek", "klik disini buat cek", "klik buat cek",
        // Promo, iklan, diskon, voucher, game, giveaway, ajakan marketing
        "promo", "diskon", "potongan harga", "voucher", "kupon", "coupon",
        "flash sale", "big sale", "super sale", "mega sale", "harbolnas", "payday",
        "special offer", "penawaran spesial", "penawaran terbatas", "penawaran eksklusif",
        "gratis ongkir", "bebas ongkir", "ongkir gratis", "bebas admin", "gratis biaya",
        "hemat hingga", "hemat s/d", "hemat sampai",
        "cashback s/d", "cashback hingga", "cashback sampai",
        "dapat cashback", "dapatkan cashback", "dapet cashback", "raih cashback",
        "bonus hingga", "bonus s/d", "hadiah hingga", "hadiah s/d",
        "siap dikirim", "siap kamu klaim", "siap diklaim",
        "klaim sekarang", "klaim hadiah", "klaim voucher", "klaim saldo", "klaim diskon", "klaim cashback",
        "serbu sekarang", "gunakan sekarang", "pakai sekarang", "beli sekarang",
        "belanja sekarang", "coba sekarang", "aktifkan sekarang", "aktivasi sekarang",
        "daftar sekarang", "upgrade sekarang", "buka sekarang", "tonton sekarang",
        "mainkan sekarang", "cek sekarang", "cek infonya", "cek promo", "intip promo",
        "buruan", "jangan lewatkan", "jangan sampai ketinggalan", "kesempatan terbatas",
        "khusus hari ini", "hanya hari ini", "cuma hari ini", "khusus untukmu",
        "spesial untukmu", "eksklusif untukmu",
        "main game", "menangin", "menangkan", "berhadiah", "undian", "giveaway",
        "rebutan", "daget", "dana kaget", "koin gratis", "saldo gratis",
        "dijamin", "dapatkan kompensasi", "kompensasi", "nikmati ", "aktivasi ", "aktifkan ",
        "ikutin ", "lumi drama", "fitur komunitas"
    )

    private val PROMO_REGEX_PATTERNS = listOf(
        // Batas promo ("s/d Rp250Rb", "hingga 50%", "mulai dari Rp10.000", "cuma Rp500")
        Regex(
            """\b(?:s/d|s\.d\.?|hingga|sampai(?:\s+dengan)?|up\s+to|maks(?:imal)?\.?|mulai\s+dari|cuma|hanya|hemat|diskon|potongan|voucher)\s+(?:rp\.?\s*)?\d""",
            RegexOption.IGNORE_CASE
        ),
        // Kata ajakan mendapatkan reward ("dapat cashback 25RB", "menangin saldo", "klaim diskon")
        Regex(
            """\b(?:dapat|dapatkan|dapet|raih|nikmati|menang(?:kan|in)?|klaim|rebut|serbu)\s+(?:cashback|voucher|diskon|bonus|hadiah|saldo|kompensasi|potongan|koin|poin)\b""",
            RegexOption.IGNORE_CASE
        ),
        // Angka singkatan marketing dekat konteks reward/limit ("CASHBACK 25RB", "kompensasi sebesar 50RB", "limit Rp 250 Juta")
        Regex(
            """\b(?:cashback|kompensasi|saldo|diskon|voucher|hadiah|bonus|limit)\b[^.!?\n]{0,30}\b(?:rp\.?\s*)?\d+(?:[.,]\d+)?\s*(?:rb|ribu|jt|juta|k|%)\b""",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            """\b(?:rp\.?\s*)?\d+(?:[.,]\d+)?\s*(?:rb|ribu|jt|juta|k|%)\b[^.!?\n]{0,25}\b(?:siap\s+dikirim|siap\s+diklaim|siap\s+kamu\s+klaim|cashback|diskon|voucher|gratis|menang|klaim)\b""",
            RegexOption.IGNORE_CASE
        ),
        // Ajakan kasual marketing ("Yuk, gunakan sekarang!", "menangin yuk🍀", "Yuk bayar pakai QRIS")
        Regex(
            """(?:\byuk\s*(?:[!,.?]|$|[\uD800-\uDFFF])|\byuk\s+(?:bayar|gunakan|pakai|beli|belanja|coba|aktifkan|aktivasi|top\s*up|klaim|cek|main|menang|ikut|nonton|transaksi|kirim|transfer|buka|daftar|upgrade|nabung)\b|(?:menangin|ikutin|drama|klaim|cek|cobain|serbu|buruan|aja)\s+yuk\b)""",
            RegexOption.IGNORE_CASE
        ),
        // Kenaikan / penawaran limit paylater/kredit/QRIS ("Limit buat kamu bayar QRIS nambah Rp500.000")
        Regex(
            """\blimit\b[^.!?\n]{0,55}\b(?:nambah|bertambah|naik|meningkat|baru|hingga|sampai|s/d|tersedia|tambahan|ekstra|extra|khusus)\b""",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            """\b(?:nambah|bertambah|naik|tambah|naikkan|tingkatkan)\s+(?:hingga\s+)?limit\b""",
            RegexOption.IGNORE_CASE
        ),
        // Ringkasan tagihan / tawaran cicilan ("Total tagihan Rp60.871 bisa dilunasi atau dibagi jadi cicilan")
        Regex(
            """\b(?:total\s+)?tagihan\b[^.!?\n]{0,60}\b(?:bisa\s+dilunasi|bisa\s+dicicil|dibagi\s+jadi\s+cicilan|ubah\s+(?:jadi|ke)\s+cicilan|cicilan|dicicil|jatuh\s+tempo|terbit|tersedia|keluar|belum\s+dibayar|cek\s+detail|lunasi)\b""",
            RegexOption.IGNORE_CASE
        ),
        // Saldo tidak cukup/mencukupi untuk transaksi gagal (tetap izinkan biaya eksplisit "biaya saldo tidak mencukupi")
        Regex(
            """(?<!biaya\s)\bsaldo\s+(?:tidak\s+(?:cukup|mencukupi)|kurang)\b""",
            RegexOption.IGNORE_CASE
        ),
        // Transaksi gagal / batal / kedaluwarsa (meski terpisah oleh nominal, mis. "Pembayaran Rp 50.000 gagal")
        Regex(
            """\b(?:gagal|failed|ditolak|declined|dibatalkan|kadaluarsa|kedaluwarsa|expired)\b""",
            RegexOption.IGNORE_CASE
        )
    )

    /**
     * Hanya menerima nominal Rupiah / IDR eksplisit (bukan tahun 2026, kode OTP, atau singkatan marketing Rp250Rb / Rp250 Juta).
     */
    private val CURRENCY_AMOUNT_REGEX = Regex(
        """(?:Rp\.?\s*|IDR\s*)(\d{1,3}(?:[.,]\d{3})*(?:[.,]\d{1,2})?|\d+)(?!\d)(?![.,]\d)(?!\s*(?:rb|ribu|k|jt|juta|m|miliar|milyar|%)\b)""",
        RegexOption.IGNORE_CASE
    )

    /** Frasa tegas yang membuktikan transaksi PEMASUKAN benar-benar sudah selesai terjadi. */
    private val COMPLETED_INCOME_SIGNALS = listOf(
        "transfer masuk", "dana masuk", "saldo masuk", "uang masuk", "pembayaran masuk",
        "setoran masuk", "kredit masuk", "mutasi kredit", "transaksi kredit", "incoming transfer",
        "sudah masuk", "udah masuk", "telah masuk", "berhasil masuk",
        "masuk ke rekening", "masuk ke kantong", "masuk ke saldo", "masuk rekening",
        "telah menerima", "kamu menerima", "anda menerima", "berhasil menerima",
        "menerima transfer", "menerima dana", "menerima pembayaran", "diterima", "received",
        "top up berhasil", "berhasil top up", "berhasil topup", "topup berhasil",
        "isi saldo berhasil", "berhasil isi saldo", "top up masuk", "saldo bertambah",
        "bonus cashback", "cashback diterima", "cashback masuk", "cashback sebesar",
        "cashback telah", "cashback berhasil",
        "refund berhasil", "refund masuk", "pengembalian dana", "pengembalian saldo",
        "dikreditkan", "kredit sebesar", "bunga tabungan", "bunga deposito",
        "pencairan deposito", "gaji masuk", "payroll"
    )

    /** Frasa tegas yang membuktikan transaksi PENGELUARAN benar-benar sudah selesai terjadi. */
    private val COMPLETED_EXPENSE_SIGNALS = listOf(
        "transaksi berhasil", "trx berhasil", "pembayaran berhasil", "pembayaran qris berhasil",
        "transaksi qris berhasil", "qris berhasil", "berhasil dibayar", "berhasil membayar",
        "berhasil bayar", "telah membayar", "sudah dibayar", "telah dibayar",
        "telah melakukan pembayaran", "melakukan pembayaran sebesar",
        "kamu sudah bayar", "kamu telah bayar", "kamu baru saja bayar", "kamu baru saja membayar",
        "anda sudah bayar", "anda telah bayar", "anda baru saja membayar",
        "berhasil ditransfer", "transfer berhasil", "berhasil transfer",
        "berhasil mengirim", "berhasil kirim", "pengiriman berhasil",
        "kamu mengirim", "anda mengirim", "telah mengirim",
        "pembelian berhasil", "berhasil membeli", "kamu membeli",
        "penarikan berhasil", "penarikan tunai berhasil", "penarikan tunai sebesar", "penarikan tunai di",
        "tarik tunai berhasil", "tarik tunai atm", "tarik tunai di", "tarik tunai tanpa kartu berhasil",
        "cash withdrawal", "atm withdrawal", "telah berhasil",
        "didebit", "terdebit", "debit dari", "debet dari", "mendebit",
        "mutasi debit", "transaksi debit", "pemotongan saldo", "saldo terpotong", "saldo berkurang",
        "biaya saldo tidak mencukupi", "dikenakan biaya",
        "dana keluar", "uang keluar", "transfer keluar", "pengeluaran",
        "transaksi qris di", "transaksi qris ke", "pembayaran qris ke", "pembayaran qris di",
        "pembayaran ke", "pembayaran di", "pembelian di",
        "tarik tunai sebesar", "penarikan sebesar", "auto-debit", "autodebit",
        "payment successful", "payment to"
    )

    private val COMPLETION_WORDS = listOf(
        "berhasil", "sukses", "succeeded", "completed",
        "telah ", "sudah ", "udah ", "diterima", "didebit", "terdebit",
        "dikreditkan", "terpotong", "bertambah", "berkurang"
    )

    private val INCOME_ACTION_WORDS = listOf(
        "top up", "topup", "isi saldo", "menerima", "diterima", "dana masuk",
        "transfer masuk", "saldo masuk", "uang masuk", "sudah masuk", "udah masuk",
        "telah masuk", "cashback", "refund", "pengembalian", "bunga", "gaji",
        "dividen", "dikreditkan"
    )

    private val EXPENSE_ACTION_WORDS = listOf(
        "pembayaran", "membayar", "dibayar", "bayar", "transfer", "mengirim", "kirim",
        "pembelian", "membeli", "beli", "pembelanjaan", "tarik tunai", "penarikan",
        "withdraw", "transaksi", "trx", "debit", "debet", "potong",
        "autodebit", "auto-debit"
    )

    private val MERCHANT_REGEX = Regex(
        """(?:(?:ke|di|dari|at|to|from|merchant)\s+)([A-Z0-9][A-Za-z0-9 ._\-&]{1,49})""",
        RegexOption.IGNORE_CASE
    )

    private val PLACEHOLDER_REGEX = Regex(
        """[\{\[](?:not_text|not_title|notification|not_app_name|not_app_package|not_text_big)[\}\]]""",
        RegexOption.IGNORE_CASE
    )

    fun hasUnexpandedPlaceholder(title: String, text: String): Boolean {
        if (!PLACEHOLDER_REGEX.containsMatchIn(title) && !PLACEHOLDER_REGEX.containsMatchIn(text)) {
            return false
        }
        return parseAmountPure("$title $text") == null
    }

    fun resolveWallet(
        appPackage: String,
        appName: String,
        text: String,
        explicitAccount: String = ""
    ): String {
        val cleanExplicit = explicitAccount.trim()
        if (cleanExplicit.isNotBlank()) {
            return matchWalletFromText(cleanExplicit, treatAnyNonBlankAsOtherWallet = true)
                ?: canonicalAccountName(cleanExplicit)
        }
        val cleanPkg = appPackage.trim().lowercase()
        if (cleanPkg.isNotBlank()) {
            PACKAGE_TO_WALLET[cleanPkg]?.let { return it }
            PACKAGE_TO_WALLET.entries.firstOrNull { (pkg, _) ->
                cleanPkg.startsWith("$pkg.") || cleanPkg.contains(pkg)
            }?.let { return it.value }
        }
        val sanitizedWalletText = text.replace(CASH_WITHDRAWAL_REGEX, " ")
        matchWalletFromText("$appName $cleanPkg $sanitizedWalletText", treatAnyNonBlankAsOtherWallet = false)?.let {
            return it
        }
        return "Lainnya"
    }

    private val CASH_WITHDRAWAL_REGEX = Regex(
        """\b(?:tarik\s+tunai|penarikan\s+tunai|tarik\s+(?:uang\s+)?(?:di\s+)?atm|penarikan\s+(?:uang\s+|dana\s+)?(?:di\s+)?atm|cash\s+withdrawal|atm\s+withdrawal)\b""",
        RegexOption.IGNORE_CASE
    )

    fun isCashWithdrawalNotification(title: String, text: String): Boolean {
        val combined = "$title $text".trim().lowercase()
        if (combined.isBlank()) return false
        if (CASH_WITHDRAWAL_REGEX.containsMatchIn(combined)) return true
        return combined.contains("penarikan") && combined.contains("atm")
    }

    fun isIgnoredNotification(title: String, text: String, channel: String = ""): Boolean {
        val cleanChannel = channel.trim().lowercase()
        if (cleanChannel.isNotBlank() && PROMO_CHANNEL_KEYWORDS.any { cleanChannel.contains(it) }) {
            return true
        }
        val combined = "$title $text".trim().lowercase()
        if (combined.isBlank()) return true
        val isInsufficientBalanceFee = combined.contains("biaya saldo tidak")
        if (OTP_AND_PROMO_KEYWORDS.any { combined.contains(it) }) return true
        if (PROMO_REGEX_PATTERNS.any { pattern ->
                if (isInsufficientBalanceFee && pattern.pattern.contains("saldo")) false
                else pattern.containsMatchIn(combined)
            }
        ) return true
        return false
    }

    fun isCashbackNotification(title: String, text: String): Boolean {
        val combined = "$title $text".trim().lowercase()
        return combined.contains("cashback") || combined.contains("kantong extra")
    }

    fun parseAmountPure(text: String): Double? {
        if (text.isBlank()) return null
        val match = CURRENCY_AMOUNT_REGEX.find(text) ?: return null
        val raw = match.groupValues.getOrNull(1)?.trim().orEmpty()
        val normalized = normalizeAmount(raw)
        return normalized?.takeIf { it > 0.0 }
    }

    private fun normalizeAmount(raw: String): Double? {
        if (raw.isBlank()) return null
        val trimmed = raw.trim()
        val hasDecimalComma = trimmed.matches(Regex(""".*,\d{2}$"""))
        val hasDecimalDot = trimmed.matches(Regex(""".*\.\d{2}$"""))
        val cleaned = when {
            hasDecimalComma -> trimmed.replace(".", "").replace(",", ".")
            hasDecimalDot -> trimmed.replace(",", "")
            else -> trimmed.replace(".", "").replace(",", "")
        }
        return cleaned.toDoubleOrNull()
    }

    /**
     * Menentukan tipe transaksi HANYA jika ada bukti tegas transaksi benar-benar selesai terjadi.
     * Mengembalikan null (bukan default PENGELUARAN) jika teks hanya berupa info/pengumuman/iklan.
     */
    fun detectStrictTransactionType(title: String, text: String): TransactionType? {
        val lower = "$title $text".trim().lowercase()
        if (lower.isBlank()) return null

        val isCashback = lower.contains("cashback")
        val hasStrongIncome = COMPLETED_INCOME_SIGNALS.any { lower.contains(it) }
        val hasStrongExpense = COMPLETED_EXPENSE_SIGNALS.any { sig ->
            if (isCashback && sig.contains("qris")) false else lower.contains(sig)
        }

        val hasCompletion = COMPLETION_WORDS.any { lower.contains(it) }
        val hasCompletedIncome = hasStrongIncome || (hasCompletion && INCOME_ACTION_WORDS.any { lower.contains(it) })
        val hasCompletedExpense = hasStrongExpense || (hasCompletion && EXPENSE_ACTION_WORDS.any { lower.contains(it) })

        return when {
            hasCompletedIncome && !hasCompletedExpense -> TransactionType.PEMASUKAN
            hasCompletedExpense && !hasCompletedIncome -> TransactionType.PENGELUARAN
            hasCompletedIncome && hasCompletedExpense -> {
                // Jika cashback diterima atau top up/dana masuk bersamaan dengan "transaksi berhasil", prioritaskan PEMASUKAN
                val hasExplicitExpenseVerb = listOf(
                    "pembayaran", "membayar", "dibayar", "didebit", "terdebit",
                    "transfer keluar", "uang keluar", "dana keluar", "kirim ke",
                    "pembelian", "tarik tunai", "penarikan", "saldo terpotong", "saldo berkurang"
                ).any { lower.contains(it) }
                if (!hasExplicitExpenseVerb) return TransactionType.PEMASUKAN

                val incIdx = (COMPLETED_INCOME_SIGNALS + INCOME_ACTION_WORDS)
                    .mapNotNull { lower.indexOf(it).takeIf { i -> i >= 0 } }.minOrNull() ?: Int.MAX_VALUE
                val expIdx = (COMPLETED_EXPENSE_SIGNALS + EXPENSE_ACTION_WORDS)
                    .mapNotNull { lower.indexOf(it).takeIf { i -> i >= 0 } }.minOrNull() ?: Int.MAX_VALUE
                if (incIdx <= expIdx) TransactionType.PEMASUKAN else TransactionType.PENGELUARAN
            }
            else -> null
        }
    }

    fun parseLocally(payload: MacroDroidNotificationPayload): ParsedMacroTransaction? {
        if (isIgnoredNotification(payload.title, payload.text, payload.channel)) return null
        if (hasUnexpandedPlaceholder(payload.title, payload.text)) return null

        val amount = parseAmountPure("${payload.title} ${payload.text}") ?: return null
        if (amount <= 0.0) return null

        val type = detectStrictTransactionType(payload.title, payload.text) ?: return null

        val category = CategoryClassifier.classify("${payload.title} ${payload.text}", type)

        val wallet = resolveWallet(
            appPackage = payload.appPackage,
            appName = payload.appName,
            text = "${payload.title} ${payload.text}",
            explicitAccount = payload.explicitAccount
        )

        val isCashWithdrawal = type == TransactionType.PENGELUARAN &&
            isCashWithdrawalNotification(payload.title, payload.text) &&
            !wallet.equals("Tunai", ignoreCase = true)

        val finalCategory = if (isCashWithdrawal) "Transfer" else category
        val merchant = when {
            isCashWithdrawal -> "Transfer ke Tunai"
            type == TransactionType.PEMASUKAN && isCashbackNotification(payload.title, payload.text) -> {
                if ("${payload.title} ${payload.text}".lowercase().contains("qris")) {
                    "Cashback QRIS $wallet"
                } else {
                    "Cashback $wallet"
                }
            }
            else -> {
                extractMerchant(payload.title, payload.text, wallet)
                    .ifBlank { if (type == TransactionType.PEMASUKAN) "Pemasukan $wallet" else "Transaksi $wallet" }
            }
        }

        val rawDesc = payload.text.ifBlank { payload.title }.trim()
        val cleanDesc = if (isCashWithdrawal) {
            stripNotificationBoilerplate(rawDesc).ifBlank { "Tarik tunai ATM dari $wallet" }
        } else {
            rawDesc
        }

        return ParsedMacroTransaction(
            amount = amount,
            type = type,
            category = finalCategory,
            merchant = merchant.take(60),
            deskripsi = cleanDesc.take(120),
            wallet = wallet,
            tanggal = todayIso(),
            usedGemini = false,
            isCashWithdrawal = isCashWithdrawal
        )
    }

    private val GENERIC_MERCHANT_REGEX = Regex(
        """^(?:rek\.?|rekening|saldo|akun|dompet|mutasi|transaksi|aplikasi|kantong|sini|disini|detailnya|livin'?|mandiri|bca|bri|bni|bsi|dana|gopay|ovo|jago|krom|seabank|shopeepay|linkaja)\b.*""",
        RegexOption.IGNORE_CASE
    )

    private val GENERIC_TITLE_REGEX = Regex(
        """^(?:notifikasi|ini dia transaksi terbaru.*|transaksi berhasil|transaksi qris berhasil|pembayaran berhasil|pembayaran qris berhasil|info transaksi|mutasi transaksi|top up berhasil|pembayaran kartu debit|transaksi kartu debit)$""",
        RegexOption.IGNORE_CASE
    )

    private val BOILERPLATE_TAIL_REGEX = Regex(
        """(?:\bbutuh\s+bantuan\b|\bsilakan\s+(?:tanya|hubungi)\b|\bjika\s+tidak\s+melakukan\b|\bhubungi\s+(?:kami|call\s+center|cs|\d)|\bklik\s+(?:di\s*sini|buat|untuk)\b|\blihat\s+detail\b|\bcek\s+detail\b|\btap\s+(?:di\s*sini|untuk)\b).*$""",
        RegexOption.IGNORE_CASE
    )

    private val FOR_TX_MERCHANT_REGEX = Regex(
        """\buntuk\s+transaksi\s+([A-Z0-9][A-Za-z0-9 ._\-*&]{1,49})""",
        RegexOption.IGNORE_CASE
    )

    private val INVALID_MERCHANT_PLACEHOLDERS = setOf(
        "-", "—", "–", "n/a", "na", "none", "null", "unknown", "tidak diketahui",
        "bukti transfer", "transaksi", "pembayaran", "sini", "disini"
    )

    private val BILL_RECEIVER_WALLETS = setOf(
        "kredivo", "akulaku", "indodana", "atome", "home credit", "spaylater", "gopay later"
    )

    fun stripNotificationBoilerplate(text: String): String =
        text.replace(BOILERPLATE_TAIL_REGEX, "").trim()

    fun isInvalidMerchantName(raw: String): Boolean {
        val clean = raw.trim().trimEnd('.', ',', '-', ':')
        if (clean.length < 2) return true
        val lower = clean.lowercase()
        if (lower in INVALID_MERCHANT_PLACEHOLDERS) return true
        // Tolak nomor telepon / hotline call center (mis. "1500 746", "021-5099-6920", "14000")
        val digitsCheck = clean.replace(Regex("""[\s\-().+]"""), "")
        if (digitsCheck.isNotEmpty() && digitsCheck.all(Char::isDigit)) return true
        // Tolak potongan kalimat CTA/bantuan
        val badFragments = listOf(
            "klik ", "di sini", "disini", "cek detail", "lihat detail",
            "tanya jago", "butuh bantuan", "hubungi ", "limit buat"
        )
        if (badFragments.any { lower.contains(it) }) return true
        return false
    }

    fun isBillReceiverWallet(wallet: String): Boolean {
        val w = wallet.trim().lowercase()
        return BILL_RECEIVER_WALLETS.any { w == it || w.contains(it) }
    }

    /**
     * Deteksi duplikat pembayaran tagihan lintas aplikasi (mis. Krom Bank QRIS ke KREDIVO Rp537.840
     * + notifikasi konfirmasi dari Kredivo Rp537.840 dalam rentang <= 3 menit).
     */
    fun isCrossAppBillDuplicate(
        existingWallet: String,
        existingMerchant: String,
        existingRawText: String,
        existingAmount: Double,
        existingType: String,
        incomingWallet: String,
        incomingMerchant: String,
        incomingRawText: String,
        incomingAmount: Double,
        incomingType: String,
        elapsedMs: Long
    ): Boolean {
        if (elapsedMs > 180_000L) return false
        if (kotlin.math.abs(existingAmount - incomingAmount) >= 1.0) return false
        if (!existingType.equals(TransactionType.PENGELUARAN.display, ignoreCase = true) ||
            !incomingType.equals(TransactionType.PENGELUARAN.display, ignoreCase = true)
        ) return false

        val wA = existingWallet.trim().lowercase()
        val wB = incomingWallet.trim().lowercase()
        if (wA.isBlank() || wB.isBlank() || wA == wB) return false

        val textA = "$existingMerchant $existingRawText".lowercase()
        val textB = "$incomingMerchant $incomingRawText".lowercase()
        val aMentionsB = wB.length >= 3 && textA.contains(wB)
        val bMentionsA = wA.length >= 3 && textB.contains(wA)
        if (!aMentionsB && !bMentionsA) return false

        val oneIsBiller = isBillReceiverWallet(existingWallet) || isBillReceiverWallet(incomingWallet)
        val billContext = textA.contains("tagihan") || textB.contains("tagihan") ||
            textA.contains("cicilan") || textB.contains("cicilan") ||
            textA.contains("qris") || textB.contains("qris")
        return oneIsBiller || billContext
    }

    private fun extractMerchant(title: String, text: String, wallet: String): String {
        val cleanText = stripNotificationBoilerplate(text)
        val fromForTx = FOR_TX_MERCHANT_REGEX.find(cleanText)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            .replace(Regex("""\b(?:pada|tanggal|tgl|jam|pukul|sebesar|senilai|rp)\b.*$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .trimEnd('.', ',', '-', ':')
        if (!isInvalidMerchantName(fromForTx) && !GENERIC_MERCHANT_REGEX.matches(fromForTx)) {
            return fromForTx.take(50)
        }

        val fromText = MERCHANT_REGEX.find(cleanText)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            .replace(Regex("""\b(?:pada|tanggal|tgl|jam|pukul|menggunakan|via|lewat|sebesar|senilai|rp|untuk|login|cek)\b.*$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .trimEnd('.', ',', '-', ':')
        if (!isInvalidMerchantName(fromText) && !GENERIC_MERCHANT_REGEX.matches(fromText)) return fromText.take(50)

        if (cleanText.contains("kartu debit", ignoreCase = true)) {
            return "Kartu Debit $wallet".take(50)
        }

        val cleanTitle = stripNotificationBoilerplate(title)
        if (cleanTitle.isNotBlank() &&
            !cleanTitle.equals(wallet, ignoreCase = true) &&
            !cleanTitle.lowercase().contains("notifikasi") &&
            !GENERIC_TITLE_REGEX.matches(cleanTitle) &&
            !isInvalidMerchantName(cleanTitle)
        ) {
            return cleanTitle.take(50)
        }
        return ""
    }

    fun encodeSourceMeta(source: String, wallet: String): String {
        val cleanSource = source.trim().ifBlank { SOURCE_TAG }
        val cleanWallet = wallet.trim().ifBlank { "Lainnya" }
        return "$cleanSource|$cleanWallet"
    }

    fun extractWalletFromSourceMeta(appPackage: String): String {
        val parts = appPackage.split("|", limit = 2)
        return if (parts.size == 2 && parts[1].isNotBlank()) parts[1].trim() else "Lainnya"
    }

    fun extractSourceLabel(appPackage: String): String {
        val head = appPackage.substringBefore("|").trim().lowercase()
        return when (head) {
            SOURCE_TAG -> "MacroDroid"
            "screenshot" -> "Screenshot"
            "clipboard" -> "Teks"
            else -> appPackage.ifBlank { "Bukti" }
        }
    }

    /**
     * Cek apakah notifikasi cocok dengan salah satu aturan blokir mandiri pengguna.
     * Mencocokkan `pattern` (case-insensitive substring) pada title/text, dan jika `appFilter`
     * diisi, membatasi hanya pada aplikasi / dompet yang cocok.
     */
    fun matchesCustomBlockRule(
        payload: MacroDroidNotificationPayload,
        rules: List<CustomBlockRuleDto>
    ): CustomBlockRuleDto? {
        if (rules.isEmpty()) return null
        val haystack = "${payload.title} ${payload.text}".trim().lowercase()
        if (haystack.isBlank()) return null
        val resolvedWallet = resolveWallet(
            appPackage = payload.appPackage,
            appName = payload.appName,
            text = haystack,
            explicitAccount = payload.explicitAccount
        )
        val appScope = listOf(payload.appName, payload.appPackage, payload.explicitAccount, resolvedWallet)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .lowercase()

        return rules.firstOrNull { rule ->
            val pat = rule.pattern.trim().lowercase()
            if (pat.length < 2) return@firstOrNull false
            val appFilter = rule.appFilter.trim().lowercase()
            val appMatches = appFilter.isBlank() || appScope.contains(appFilter)
            appMatches && haystack.contains(pat)
        }
    }

    /**
     * Sarankan frasa blokir bersih dari teks notifikasi (buang nominal Rp / angka dinamis agar
     * pola yang diblokir tetap efektif meski nominal promonya berubah).
     */
    fun suggestBlockPattern(rawText: String, merchant: String = "", deskripsi: String = ""): String {
        val candidate = listOf(deskripsi, rawText, merchant)
            .map { it.trim() }
            .firstOrNull { it.length >= 4 }
            .orEmpty()
        val cleaned = candidate
            .replace(Regex("""(?i)rp\.?\s*[\d.,]+(?:\s*(?:rb|ribu|jt|juta|k))?"""), " ")
            .replace(Regex("""\b\d{4,}\b"""), " ")
            .replace(Regex("""[|•]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        val words = cleaned.split(" ").filter { it.length >= 2 }
        return when {
            words.size >= 4 -> words.take(4).joinToString(" ").take(60)
            words.isNotEmpty() -> words.joinToString(" ").take(60)
            else -> candidate.take(40)
        }
    }
}

object MacroDroidProcessor {

    private const val DEDUP_WINDOW_MS = 120_000L
    private val processMutex = Mutex()
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun process(
        container: AppContainer,
        payload: MacroDroidNotificationPayload
    ): MacroDroidProcessResult {
        var syncTx: TransactionEntity? = null
        var syncTransferPair: Pair<TransactionEntity, TransactionEntity>? = null
        val result = processMutex.withLock {
            val customRules = container.settingsRepository.get().customBlockRules
            MacroDroidParser.matchesCustomBlockRule(payload, customRules)?.let { matched ->
                return@withLock MacroDroidProcessResult.Ignored(
                    "Diblokir oleh filter mandiri: \"${matched.pattern}\""
                )
            }
            if (MacroDroidParser.isIgnoredNotification(payload.title, payload.text, payload.channel)) {
                return@withLock MacroDroidProcessResult.Ignored("Notifikasi iklan / promo / info / OTP diabaikan.")
            }
            if (MacroDroidParser.hasUnexpandedPlaceholder(payload.title, payload.text)) {
                return@withLock MacroDroidProcessResult.Ignored(
                    "Magic Text MacroDroid belum ter-expand — pastikan field text memakai {notification}, bukan {not_text}."
                )
            }

            val combinedText = listOf(payload.appName, payload.title, payload.text)
                .filter { it.isNotBlank() }
                .joinToString(" | ")
                .trim()

            // Wajib lolos validasi lokal ketat (nominal Rp valid + bukti transaksi selesai) sebelum disentuh AI
            val localParsed = MacroDroidParser.parseLocally(payload)
                ?: return@withLock MacroDroidProcessResult.Ignored(
                    "Bukan notifikasi transaksi keuangan selesai (nominal Rp valid atau konfirmasi transaksi tidak ditemukan)."
                )
            var parsed = localParsed

            // Jika Gemini key ada, gunakan AI hanya untuk verifikasi veto anti-iklan & memperkaya kategori/merchant
            val settings = container.settingsRepository.get()
            if (settings.geminiKey.isNotBlank()) {
                val aiCheck = runCatching {
                    container.geminiClient.enrichMacroNotification(
                        rawText = "Aplikasi: ${payload.appName} (${payload.appPackage})\nJudul: ${payload.title}\nIsi: ${payload.text}"
                    )
                }.getOrNull()
                if (aiCheck != null) {
                    if (!aiCheck.isTransaction || aiCheck.parsed == null || aiCheck.parsed.total <= 0.0) {
                        if (!localParsed.isCashWithdrawal) {
                            return@withLock MacroDroidProcessResult.Ignored("AI memverifikasi notifikasi ini bukan transaksi keuangan selesai.")
                        }
                    } else {
                        val aiResult = aiCheck.parsed
                        val aiWallet = MacroDroidParser.resolveWallet(
                            appPackage = payload.appPackage,
                            appName = payload.appName,
                            text = "${aiResult.akun} ${payload.title} ${payload.text}",
                            explicitAccount = payload.explicitAccount
                        )
                        val aiType = if (aiResult.tipe.equals("Pemasukan", ignoreCase = true) && !localParsed.isCashWithdrawal) {
                            TransactionType.PEMASUKAN
                        } else {
                            TransactionType.PENGELUARAN
                        }
                        val isCashWithdrawal = (localParsed.isCashWithdrawal ||
                            (aiType == TransactionType.PENGELUARAN && MacroDroidParser.isCashWithdrawalNotification(payload.title, payload.text))) &&
                            !aiWallet.equals("Tunai", ignoreCase = true)
                        val cleanAiDescRaw = aiResult.deskripsi.trim().takeIf {
                            it.isNotBlank() && !it.startsWith("Aplikasi:", ignoreCase = true)
                        } ?: localParsed.deskripsi
                        val cleanAiDesc = if (isCashWithdrawal) {
                            MacroDroidParser.stripNotificationBoilerplate(cleanAiDescRaw)
                                .ifBlank { "Tarik tunai ATM dari $aiWallet" }
                        } else {
                            cleanAiDescRaw
                        }
                        val cleanAiMerchant = if (isCashWithdrawal) {
                            "Transfer ke Tunai"
                        } else {
                            aiResult.merchant.trim().takeIf {
                                !MacroDroidParser.isInvalidMerchantName(it)
                            } ?: localParsed.merchant
                        }
                        parsed = ParsedMacroTransaction(
                            amount = aiResult.total,
                            type = aiType,
                            category = if (isCashWithdrawal) {
                                "Transfer"
                            } else {
                                CategoryClassifier.resolveFinalCategory(
                                    aiCategory = aiResult.kategori,
                                    contextText = "$cleanAiMerchant $cleanAiDesc ${payload.title} ${payload.text}",
                                    type = aiType
                                )
                            },
                            merchant = cleanAiMerchant.take(60),
                            deskripsi = cleanAiDesc.take(120),
                            wallet = aiWallet,
                            tanggal = sanitizeIsoDate(aiResult.tanggal, todayIso()),
                            usedGemini = true,
                            isCashWithdrawal = isCashWithdrawal
                        )
                    }
                }
            }

            val parsedTxData = parsed

            // Auto-routing Cashback QRIS ke Kantong Extra / kantong cashback khusus bank jika dikonfigurasi
            val txData = if (parsedTxData.type == TransactionType.PEMASUKAN &&
                MacroDroidParser.isCashbackNotification(payload.title, payload.text)
            ) {
                val cashbackPocket = runCatching {
                    container.bankVaultRepository.findCashbackPocketForBank(parsedTxData.wallet)
                }.getOrNull()
                if (cashbackPocket != null) {
                    parsedTxData.copy(wallet = cashbackPocket.accountName())
                } else {
                    parsedTxData
                }
            } else {
                parsedTxData
            }

            // Anti-duplikasi 2-3 menit terakhir (hindari double broadcast & dobel bayar tagihan lintas aplikasi)
            val now = System.currentTimeMillis()
            val recent = container.screenCaptureDao.getRecent(20)
            val normalizedCombined = combinedText.lowercase().replace(Regex("""\s+"""), " ")
            val isSameAppDup = recent.any { item ->
                if (now - item.timestamp > DEDUP_WINDOW_MS) return@any false
                val sameRaw = item.rawText.lowercase().replace(Regex("""\s+"""), " ") == normalizedCombined
                val sameTx = kotlin.math.abs(item.parsedAmount - txData.amount) < 1.0 &&
                    item.parsedType.equals(txData.type.display, ignoreCase = true) &&
                    MacroDroidParser.extractWalletFromSourceMeta(item.appPackage).equals(txData.wallet, ignoreCase = true) &&
                    (now - item.timestamp <= 90_000L)
                sameRaw || sameTx
            }
            if (isSameAppDup) {
                return@withLock MacroDroidProcessResult.Ignored("Notifikasi duplikat dalam 2 menit terakhir.")
            }

            // Cek duplikat lintas aplikasi (mis. Krom Bank QRIS ke KREDIVO + konfirmasi tagihan Kredivo)
            val crossDup = recent.firstOrNull { item ->
                val itemWallet = MacroDroidParser.extractWalletFromSourceMeta(item.appPackage)
                MacroDroidParser.isCrossAppBillDuplicate(
                    existingWallet = itemWallet,
                    existingMerchant = item.parsedMerchant,
                    existingRawText = item.rawText,
                    existingAmount = item.parsedAmount,
                    existingType = item.parsedType,
                    incomingWallet = txData.wallet,
                    incomingMerchant = txData.merchant,
                    incomingRawText = combinedText,
                    incomingAmount = txData.amount,
                    incomingType = txData.type.display,
                    elapsedMs = (now - item.timestamp).coerceAtLeast(0L)
                )
            }
            if (crossDup != null) {
                val existingWallet = MacroDroidParser.extractWalletFromSourceMeta(crossDup.appPackage)
                val existingIsBiller = MacroDroidParser.isBillReceiverWallet(existingWallet)
                val incomingIsBiller = MacroDroidParser.isBillReceiverWallet(txData.wallet)
                if (existingIsBiller && !incomingIsBiller) {
                    // Konfirmasi PayLater (mis. Kredivo) datang duluan beberapa detik sebelum Bank sumber dana:
                    // hapus catatan konfirmasi PayLater agar yang tersimpan adalah sumber dana asli (mis. Krom Bank).
                    container.screenCaptureDao.deleteById(crossDup.id)
                    crossDup.transactionId?.takeIf { it.isNotBlank() }?.let { dupTxId ->
                        syncScope.launch {
                            runCatching { container.repository.deleteAndSync(dupTxId) }
                        }
                    }
                } else {
                    return@withLock MacroDroidProcessResult.Ignored(
                        "Duplikat konfirmasi pembayaran lintas aplikasi (sudah tercatat di $existingWallet)."
                    )
                }
            }

            val parentWallet = BankVaultCalculator.parentBankOf(txData.wallet)
            if (!parentWallet.equals("Lainnya", ignoreCase = true)) {
                container.settingsRepository.addAccount(parentWallet)
            }
            val isCashTransfer = txData.isCashWithdrawal && !txData.wallet.equals("Tunai", ignoreCase = true)
            if (isCashTransfer) {
                container.settingsRepository.addAccount("Tunai")
            }

            val autoSave = payload.autoSaveOverride ?: settings.macroDroidAutoSave
            val sourceMeta = MacroDroidParser.encodeSourceMeta(MacroDroidParser.SOURCE_TAG, txData.wallet)

            if (autoSave) {
                if (isCashTransfer) {
                    val (outTx, inTx) = container.repository.saveTransferLocal(
                        fromAkun = txData.wallet,
                        toAkun = "Tunai",
                        jumlah = txData.amount,
                        tanggal = sanitizeIsoDate(txData.tanggal, todayIso()),
                        deskripsi = txData.deskripsi.ifBlank { "Tarik tunai dari ${txData.wallet}" },
                        jam = nowHHmm()
                    )
                    container.screenCaptureDao.insert(
                        ScreenCaptureEntity(
                            rawText = combinedText.take(500),
                            parsedMerchant = outTx.merchant,
                            parsedAmount = outTx.jumlah,
                            parsedType = outTx.tipe,
                            parsedKategori = outTx.kategori,
                            parsedDeskripsi = outTx.deskripsi,
                            appPackage = sourceMeta,
                            autoSaved = true,
                            transactionId = outTx.id,
                            timestamp = now
                        )
                    )
                    container.successNotifier.announceSavedMacroDroid(outTx)
                    syncTransferPair = outTx to inTx
                    MacroDroidProcessResult.Saved(outTx)
                } else {
                    val txId = UUID.randomUUID().toString()
                    val rawTx = TransactionEntity(
                        id = txId,
                        tanggal = sanitizeIsoDate(txData.tanggal, todayIso()),
                        jam = nowHHmm(),
                        tipe = txData.type.display,
                        kategori = txData.category.ifBlank { "Lainnya" },
                        merchant = txData.merchant.ifBlank { "MacroDroid" },
                        deskripsi = txData.deskripsi.ifBlank { "Otomatis dari notifikasi MacroDroid" },
                        jumlah = txData.amount,
                        sumber = MacroDroidParser.SOURCE_TAG,
                        akun = txData.wallet
                    )
                    val savedTx = container.repository.saveLocal(rawTx)
                    container.screenCaptureDao.insert(
                        ScreenCaptureEntity(
                            rawText = combinedText.take(500),
                            parsedMerchant = savedTx.merchant,
                            parsedAmount = savedTx.jumlah,
                            parsedType = savedTx.tipe,
                            parsedKategori = savedTx.kategori,
                            parsedDeskripsi = savedTx.deskripsi,
                            appPackage = sourceMeta,
                            autoSaved = true,
                            transactionId = txId,
                            timestamp = now
                        )
                    )
                    container.successNotifier.announceSavedMacroDroid(savedTx)
                    syncTx = savedTx
                    MacroDroidProcessResult.Saved(savedTx)
                }
            } else {
                val capture = ScreenCaptureEntity(
                    rawText = combinedText.take(500),
                    parsedMerchant = txData.merchant,
                    parsedAmount = txData.amount,
                    parsedType = txData.type.display,
                    parsedKategori = txData.category.ifBlank { "Lainnya" },
                    parsedDeskripsi = txData.deskripsi,
                    appPackage = sourceMeta,
                    autoSaved = false,
                    transactionId = null,
                    timestamp = now
                )
                container.screenCaptureDao.insert(capture)
                container.successNotifier.announcePendingMacroDroid(
                    merchant = txData.merchant,
                    amount = txData.amount,
                    wallet = txData.wallet,
                    isIncome = txData.type == TransactionType.PEMASUKAN
                )
                MacroDroidProcessResult.PendingReview(capture)
            }
        }
        syncTx?.let { txToSync ->
            syncScope.launch {
                runCatching { container.repository.syncSingle(txToSync, notify = true) }
            }
        }
        syncTransferPair?.let { (outTx, inTx) ->
            syncScope.launch {
                runCatching { container.repository.syncTransferPair(outTx, inTx, notify = true, announce = false) }
            }
        }
        return result
    }
}
