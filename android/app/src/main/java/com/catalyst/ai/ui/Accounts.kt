package com.catalyst.ai.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.concurrent.ConcurrentHashMap

enum class AccountGroup(val tabLabel: String, val sectionTitle: String) {
    EWALLET("E-Wallet", "E-Wallet"),
    DIGITAL_BANK("Bank Digital", "Bank Digital"),
    BANK("Bank", "Bank Konvensional"),
    OTHER("Lainnya", "Tunai & Lainnya")
}

data class AccountStyle(
    val name: String,
    val icon: ImageVector,
    val tint: Color,
    val background: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
    val group: AccountGroup = AccountGroup.OTHER,
    val categoryLabel: String = group.tabLabel,
    val logoKey: String = "",
    val logoText: String = "",
    val accentColor: Color = Color.White,
    val aliases: List<String> = emptyList()
)

val AccountCatalog: List<AccountStyle> = listOf(
    // ================= E-WALLET =================
    AccountStyle(
        name = "DANA",
        icon = Icons.Filled.AccountBalanceWallet,
        tint = Color(0xFF118EEA),
        background = Color(0xFFDBEAFE),
        gradientStart = Color(0xFF29A8FF),
        gradientEnd = Color(0xFF0E74D1),
        group = AccountGroup.EWALLET,
        logoKey = "dana",
        logoText = "DANA",
        aliases = listOf("id.dana", "dana id", "dompet dana")
    ),
    AccountStyle(
        name = "GoPay",
        icon = Icons.Filled.AccountBalanceWallet,
        tint = Color(0xFF0099C6),
        background = Color(0xFFCFFAFE),
        gradientStart = Color(0xFF00C2E8),
        gradientEnd = Color(0xFF008EB8),
        group = AccountGroup.EWALLET,
        logoKey = "gopay",
        logoText = "GP",
        aliases = listOf("go-pay", "gojek", "com.gojek.app", "gopay tabungan")
    ),
    AccountStyle(
        name = "OVO",
        icon = Icons.Filled.AccountBalanceWallet,
        tint = Color(0xFF4C3494),
        background = Color(0xFFEDE9FE),
        gradientStart = Color(0xFF6D4AFF),
        gradientEnd = Color(0xFF3E2480),
        group = AccountGroup.EWALLET,
        logoKey = "ovo",
        logoText = "OVO",
        aliases = listOf("ovo cash", "ovo.id", "ovocash", "ovo.id")
    ),
    AccountStyle(
        name = "ShopeePay",
        icon = Icons.Filled.AccountBalanceWallet,
        tint = Color(0xFFEE4D2D),
        background = Color(0xFFFFEDD5),
        gradientStart = Color(0xFFFF6633),
        gradientEnd = Color(0xFFDC3818),
        group = AccountGroup.EWALLET,
        logoKey = "shopeepay",
        logoText = "SP",
        aliases = listOf("shopee pay", "com.shopee", "airpay", "spay")
    ),
    AccountStyle(
        name = "LinkAja",
        icon = Icons.Filled.AccountBalanceWallet,
        tint = Color(0xFFE11D48),
        background = Color(0xFFFFE4E6),
        gradientStart = Color(0xFFEF2D32),
        gradientEnd = Color(0xFFC8141A),
        group = AccountGroup.EWALLET,
        logoKey = "linkaja",
        logoText = "Link",
        aliases = listOf("link aja", "linkaja!", "finarya")
    ),
    AccountStyle(
        name = "i.Saku",
        icon = Icons.Filled.AccountBalanceWallet,
        tint = Color(0xFF0284C7),
        background = Color(0xFFE0F2FE),
        gradientStart = Color(0xFF0EA5E9),
        gradientEnd = Color(0xFF0369A1),
        group = AccountGroup.EWALLET,
        logoKey = "isaku",
        logoText = "iS",
        accentColor = Color(0xFFFACC15),
        aliases = listOf("isaku", "i saku", "indomaret")
    ),
    AccountStyle(
        name = "Sakuku",
        icon = Icons.Filled.AccountBalanceWallet,
        tint = Color(0xFF0284C7),
        background = Color(0xFFE0F2FE),
        gradientStart = Color(0xFF38BDF8),
        gradientEnd = Color(0xFF0284C7),
        group = AccountGroup.EWALLET,
        logoKey = "sakuku",
        logoText = "SKK",
        aliases = listOf("sakuku bca")
    ),
    AccountStyle(
        name = "AstraPay",
        icon = Icons.Filled.AccountBalanceWallet,
        tint = Color(0xFF1E3A8A),
        background = Color(0xFFDBEAFE),
        gradientStart = Color(0xFF1D4ED8),
        gradientEnd = Color(0xFF0F2B6B),
        group = AccountGroup.EWALLET,
        logoKey = "astrapay",
        logoText = "AP",
        accentColor = Color(0xFF38BDF8),
        aliases = listOf("astra pay")
    ),
    AccountStyle(
        name = "MotionPay",
        icon = Icons.Filled.AccountBalanceWallet,
        tint = Color(0xFFBE123C),
        background = Color(0xFFFFE4E6),
        gradientStart = Color(0xFFE11D48),
        gradientEnd = Color(0xFF9F1239),
        group = AccountGroup.EWALLET,
        logoKey = "motionpay",
        logoText = "MP",
        accentColor = Color(0xFFFBBF24),
        aliases = listOf("motion pay", "mnc")
    ),
    AccountStyle(
        name = "DOKU",
        icon = Icons.Filled.AccountBalanceWallet,
        tint = Color(0xFFDC2626),
        background = Color(0xFFFEE2E2),
        gradientStart = Color(0xFFEF4444),
        gradientEnd = Color(0xFFB91C1C),
        group = AccountGroup.EWALLET,
        logoKey = "doku",
        logoText = "DK",
        aliases = listOf("doku wallet")
    ),
    AccountStyle(
        name = "PayPal",
        icon = Icons.Filled.AccountBalanceWallet,
        tint = Color(0xFF003087),
        background = Color(0xFFDBEAFE),
        gradientStart = Color(0xFF0070BA),
        gradientEnd = Color(0xFF003087),
        group = AccountGroup.EWALLET,
        logoKey = "paypal",
        logoText = "PP",
        accentColor = Color(0xFF38BDF8),
        aliases = listOf("pay pal")
    ),
    AccountStyle(
        name = "e-Money Mandiri",
        icon = Icons.Filled.CreditCard,
        tint = Color(0xFF003D79),
        background = Color(0xFFE0F2FE),
        gradientStart = Color(0xFF00529B),
        gradientEnd = Color(0xFF003060),
        group = AccountGroup.EWALLET,
        logoKey = "emoney",
        logoText = "eM",
        accentColor = Color(0xFFF59E0B),
        aliases = listOf("emoney", "e money", "mandiri e-money")
    ),
    AccountStyle(
        name = "Flazz BCA",
        icon = Icons.Filled.CreditCard,
        tint = Color(0xFF0057A8),
        background = Color(0xFFDBEAFE),
        gradientStart = Color(0xFF0072CE),
        gradientEnd = Color(0xFF00478F),
        group = AccountGroup.EWALLET,
        logoKey = "flazz",
        logoText = "Flz",
        accentColor = Color(0xFF38BDF8),
        aliases = listOf("flazz")
    ),
    AccountStyle(
        name = "Brizzi",
        icon = Icons.Filled.CreditCard,
        tint = Color(0xFF00529B),
        background = Color(0xFFDBEAFE),
        gradientStart = Color(0xFF0B66B8),
        gradientEnd = Color(0xFF003E78),
        group = AccountGroup.EWALLET,
        logoKey = "brizzi",
        logoText = "BRZ",
        accentColor = Color(0xFFF97316),
        aliases = listOf("brizzi bri")
    ),
    AccountStyle(
        name = "TapCash BNI",
        icon = Icons.Filled.CreditCard,
        tint = Color(0xFF005E6A),
        background = Color(0xFFCCFBF1),
        gradientStart = Color(0xFF007A88),
        gradientEnd = Color(0xFF004C56),
        group = AccountGroup.EWALLET,
        logoKey = "tapcash",
        logoText = "Tap",
        accentColor = Color(0xFFF15A22),
        aliases = listOf("tapcash", "tap cash")
    ),

    // ================= BANK DIGITAL =================
    AccountStyle(
        name = "Krom Bank",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF6339CB),
        background = Color(0xFFEDE9FE),
        gradientStart = Color(0xFF6339CB),
        gradientEnd = Color(0xFF4B24A8),
        group = AccountGroup.DIGITAL_BANK,
        logoKey = "krom",
        logoText = "K",
        accentColor = Color(0xFFA3E635),
        aliases = listOf("krom", "krom bank indonesia", "bank krom")
    ),
    AccountStyle(
        name = "Bank Jago",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFFD97706),
        background = Color(0xFFFEF3C7),
        gradientStart = Color(0xFFFBBF24),
        gradientEnd = Color(0xFFF59E0B),
        group = AccountGroup.DIGITAL_BANK,
        logoKey = "jago",
        logoText = "Jago",
        accentColor = Color(0xFF3B0764),
        aliases = listOf("jago", "bank jago syariah", "jago syariah", "artos")
    ),
    AccountStyle(
        name = "SeaBank",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFFEA580C),
        background = Color(0xFFFFEDD5),
        gradientStart = Color(0xFFFB923C),
        gradientEnd = Color(0xFFEA580C),
        group = AccountGroup.DIGITAL_BANK,
        logoKey = "seabank",
        logoText = "Sea",
        aliases = listOf("sea bank", "seabank indonesia", "bank kesejahteraan ekonomi")
    ),
    AccountStyle(
        name = "Blu by BCA",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF0284C7),
        background = Color(0xFFE0F2FE),
        gradientStart = Color(0xFF06B6D4),
        gradientEnd = Color(0xFF0284C7),
        group = AccountGroup.DIGITAL_BANK,
        logoKey = "blu",
        logoText = "blu",
        aliases = listOf("blu", "bca digital", "blubca")
    ),
    AccountStyle(
        name = "Jenius",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF0284C7),
        background = Color(0xFFE0F2FE),
        gradientStart = Color(0xFF00AEEF),
        gradientEnd = Color(0xFF0077C8),
        group = AccountGroup.DIGITAL_BANK,
        logoKey = "jenius",
        logoText = "J",
        accentColor = Color(0xFFFACC15),
        aliases = listOf("jenius btpn", "btpn jenius", "smbc jenius")
    ),
    AccountStyle(
        name = "Bank Neo (BNC)",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFFCA8A04),
        background = Color(0xFFFEF9C3),
        gradientStart = Color(0xFFFDE047),
        gradientEnd = Color(0xFFFACC15),
        group = AccountGroup.DIGITAL_BANK,
        logoKey = "neobank",
        logoText = "neo",
        accentColor = Color(0xFF1E1B4B),
        aliases = listOf("neobank", "neo bank", "bnc", "bank neo commerce", "neo+")
    ),
    AccountStyle(
        name = "Allo Bank",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF7C3AED),
        background = Color(0xFFF3E8FF),
        gradientStart = Color(0xFF7C3AED),
        gradientEnd = Color(0xFFDB2777),
        group = AccountGroup.DIGITAL_BANK,
        logoKey = "allo",
        logoText = "allo",
        aliases = listOf("allobank", "allo", "allo bank indonesia")
    ),
    AccountStyle(
        name = "Superbank",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF4D7C0F),
        background = Color(0xFFECFCCB),
        gradientStart = Color(0xFFA3E635),
        gradientEnd = Color(0xFF65A30D),
        group = AccountGroup.DIGITAL_BANK,
        logoKey = "superbank",
        logoText = "SB",
        accentColor = Color(0xFF14532D),
        aliases = listOf("super bank", "superbank indonesia")
    ),
    AccountStyle(
        name = "Bank Saqu",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFFEA580C),
        background = Color(0xFFFFEDD5),
        gradientStart = Color(0xFFF97316),
        gradientEnd = Color(0xFFD9480F),
        group = AccountGroup.DIGITAL_BANK,
        logoKey = "saqu",
        logoText = "Saqu",
        accentColor = Color(0xFF1E293B),
        aliases = listOf("saqu", "bank jasa jakarta", "bjj")
    ),
    AccountStyle(
        name = "LINE Bank",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF16A34A),
        background = Color(0xFFDCFCE7),
        gradientStart = Color(0xFF06C755),
        gradientEnd = Color(0xFF049D42),
        group = AccountGroup.DIGITAL_BANK,
        logoKey = "linebank",
        logoText = "LINE",
        aliases = listOf("line bank hana", "hana line")
    ),
    AccountStyle(
        name = "Bank Raya",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF1D4ED8),
        background = Color(0xFFDBEAFE),
        gradientStart = Color(0xFF2563EB),
        gradientEnd = Color(0xFF1E3A8A),
        group = AccountGroup.DIGITAL_BANK,
        logoKey = "raya",
        logoText = "Raya",
        accentColor = Color(0xFFF97316),
        aliases = listOf("raya", "bri agro")
    ),
    AccountStyle(
        name = "Aladin Bank",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF0F766E),
        background = Color(0xFFCCFBF1),
        gradientStart = Color(0xFF14B8A6),
        gradientEnd = Color(0xFF0F766E),
        group = AccountGroup.DIGITAL_BANK,
        logoKey = "aladin",
        logoText = "AL",
        aliases = listOf("aladin", "bank aladin syariah")
    ),
    AccountStyle(
        name = "Hibank",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF0E7490),
        background = Color(0xFFCFFAFE),
        gradientStart = Color(0xFF06B6D4),
        gradientEnd = Color(0xFF0E7490),
        group = AccountGroup.DIGITAL_BANK,
        logoKey = "hibank",
        logoText = "hi!",
        aliases = listOf("hi bank", "hibank indonesia")
    ),
    AccountStyle(
        name = "Amar Bank",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF1D4ED8),
        background = Color(0xFFDBEAFE),
        gradientStart = Color(0xFF3B82F6),
        gradientEnd = Color(0xFF1E40AF),
        group = AccountGroup.DIGITAL_BANK,
        logoKey = "amar",
        logoText = "Amar",
        aliases = listOf("tunaiku", "bank amar")
    ),
    AccountStyle(
        name = "MotionBank",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFFBE123C),
        background = Color(0xFFFFE4E6),
        gradientStart = Color(0xFFE11D48),
        gradientEnd = Color(0xFF881337),
        group = AccountGroup.DIGITAL_BANK,
        logoKey = "motionbank",
        logoText = "MB",
        accentColor = Color(0xFFFACC15),
        aliases = listOf("motion bank", "mnc bank")
    ),

    // ================= BANK KONVENSIONAL =================
    AccountStyle(
        name = "BCA",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF0060AF),
        background = Color(0xFFDBEAFE),
        gradientStart = Color(0xFF0066B3),
        gradientEnd = Color(0xFF004580),
        group = AccountGroup.BANK,
        logoKey = "bca",
        logoText = "BCA",
        aliases = listOf("mybca", "klikbca", "bank central asia")
    ),
    AccountStyle(
        name = "Mandiri",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF003D79),
        background = Color(0xFFE0F2FE),
        gradientStart = Color(0xFF004B91),
        gradientEnd = Color(0xFF002D5A),
        group = AccountGroup.BANK,
        logoKey = "mandiri",
        logoText = "mdr",
        accentColor = Color(0xFFF59E0B),
        aliases = listOf("bank mandiri", "livin", "livin by mandiri", "kopra")
    ),
    AccountStyle(
        name = "BRI",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF00529B),
        background = Color(0xFFDBEAFE),
        gradientStart = Color(0xFF0B62B3),
        gradientEnd = Color(0xFF003B73),
        group = AccountGroup.BANK,
        logoKey = "bri",
        logoText = "BRI",
        accentColor = Color(0xFFF97316),
        aliases = listOf("bank bri", "brimo", "id.co.bri", "britama", "simpedes")
    ),
    AccountStyle(
        name = "BNI",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF005E6A),
        background = Color(0xFFCCFBF1),
        gradientStart = Color(0xFF007584),
        gradientEnd = Color(0xFF004A54),
        group = AccountGroup.BANK,
        logoKey = "bni",
        logoText = "BNI",
        accentColor = Color(0xFFF15A22),
        aliases = listOf("bank bni", "wondr", "com.bni", "id.bni")
    ),
    AccountStyle(
        name = "BSI",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF00A39D),
        background = Color(0xFFCCFBF1),
        gradientStart = Color(0xFF00B4AC),
        gradientEnd = Color(0xFF007F79),
        group = AccountGroup.BANK,
        logoKey = "bsi",
        logoText = "BSI",
        accentColor = Color(0xFFFBBF24),
        aliases = listOf("bank syariah indonesia", "byond", "bsi mobile")
    ),
    AccountStyle(
        name = "CIMB Niaga",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF991B1B),
        background = Color(0xFFFEE2E2),
        gradientStart = Color(0xFFB91C1C),
        gradientEnd = Color(0xFF7F1D1D),
        group = AccountGroup.BANK,
        logoKey = "cimb",
        logoText = "CIMB",
        aliases = listOf("cimb", "octo", "octo mobile", "niaga")
    ),
    AccountStyle(
        name = "Danamon",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFFEA580C),
        background = Color(0xFFFFEDD5),
        gradientStart = Color(0xFFF97316),
        gradientEnd = Color(0xFFC2410C),
        group = AccountGroup.BANK,
        logoKey = "danamon",
        logoText = "DNM",
        accentColor = Color(0xFF16A34A),
        aliases = listOf("bank danamon", "d-bank", "dbank")
    ),
    AccountStyle(
        name = "Permata",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF15803D),
        background = Color(0xFFDCFCE7),
        gradientStart = Color(0xFF16A34A),
        gradientEnd = Color(0xFF14532D),
        group = AccountGroup.BANK,
        logoKey = "permata",
        logoText = "P",
        aliases = listOf("permata bank", "permatame", "permata mobile")
    ),
    AccountStyle(
        name = "BTN",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF1D4ED8),
        background = Color(0xFFDBEAFE),
        gradientStart = Color(0xFF1D4ED8),
        gradientEnd = Color(0xFF1E3A8A),
        group = AccountGroup.BANK,
        logoKey = "btn",
        logoText = "BTN",
        accentColor = Color(0xFFF59E0B),
        aliases = listOf("bank btn", "balé by btn")
    ),
    AccountStyle(
        name = "OCBC",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFFDC2626),
        background = Color(0xFFFEE2E2),
        gradientStart = Color(0xFFE11D48),
        gradientEnd = Color(0xFF991B1B),
        group = AccountGroup.BANK,
        logoKey = "ocbc",
        logoText = "OCBC",
        aliases = listOf("ocbc nisp", "nyala", "one mobile")
    ),
    AccountStyle(
        name = "Maybank",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFFCA8A04),
        background = Color(0xFFFEF9C3),
        gradientStart = Color(0xFFFACC15),
        gradientEnd = Color(0xFFEAB308),
        group = AccountGroup.BANK,
        logoKey = "maybank",
        logoText = "MBB",
        accentColor = Color(0xFF111827),
        aliases = listOf("m2u", "maybank2u")
    ),
    AccountStyle(
        name = "Panin Bank",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF0369A1),
        background = Color(0xFFE0F2FE),
        gradientStart = Color(0xFF0284C7),
        gradientEnd = Color(0xFF0C4A6E),
        group = AccountGroup.BANK,
        logoKey = "panin",
        logoText = "PNB",
        accentColor = Color(0xFFEF4444),
        aliases = listOf("panin")
    ),
    AccountStyle(
        name = "Bank Mega",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFFB45309),
        background = Color(0xFFFEF3C7),
        gradientStart = Color(0xFFF59E0B),
        gradientEnd = Color(0xFF92400E),
        group = AccountGroup.BANK,
        logoKey = "mega",
        logoText = "Mega",
        aliases = listOf("m-smile", "mega syariah")
    ),
    AccountStyle(
        name = "KB Bank",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFFCA8A04),
        background = Color(0xFFFEF3C7),
        gradientStart = Color(0xFFF59E0B),
        gradientEnd = Color(0xFFB45309),
        group = AccountGroup.BANK,
        logoKey = "kbbank",
        logoText = "KB",
        aliases = listOf("kb bukopin", "bukopin", "wokee")
    ),
    AccountStyle(
        name = "Bank Sinarmas",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFFB91C1C),
        background = Color(0xFFFEE2E2),
        gradientStart = Color(0xFFDC2626),
        gradientEnd = Color(0xFF991B1B),
        group = AccountGroup.BANK,
        logoKey = "sinarmas",
        logoText = "SM",
        aliases = listOf("sinarmas", "simobiplus")
    ),
    AccountStyle(
        name = "Bank Muamalat",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF6D28D9),
        background = Color(0xFFEDE9FE),
        gradientStart = Color(0xFF7C3AED),
        gradientEnd = Color(0xFF4C1D95),
        group = AccountGroup.BANK,
        logoKey = "muamalat",
        logoText = "MDN",
        aliases = listOf("muamalat", "muamalat din")
    ),
    AccountStyle(
        name = "BJB",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF0369A1),
        background = Color(0xFFE0F2FE),
        gradientStart = Color(0xFF0284C7),
        gradientEnd = Color(0xFF075985),
        group = AccountGroup.BANK,
        logoKey = "bjb",
        logoText = "bjb",
        accentColor = Color(0xFFFACC15),
        aliases = listOf("bank bjb", "bjb digi")
    ),
    AccountStyle(
        name = "Bank DKI",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFFDC2626),
        background = Color(0xFFFEE2E2),
        gradientStart = Color(0xFFEF4444),
        gradientEnd = Color(0xFFB91C1C),
        group = AccountGroup.BANK,
        logoKey = "bankdki",
        logoText = "DKI",
        aliases = listOf("jakone", "jakone mobile")
    ),
    AccountStyle(
        name = "Bank Jatim",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFFBE123C),
        background = Color(0xFFFFE4E6),
        gradientStart = Color(0xFFE11D48),
        gradientEnd = Color(0xFF881337),
        group = AccountGroup.BANK,
        logoKey = "bankjatim",
        logoText = "JTM",
        aliases = listOf("jconnect", "jatim")
    ),
    AccountStyle(
        name = "Bank Jateng",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF1E40AF),
        background = Color(0xFFDBEAFE),
        gradientStart = Color(0xFF2563EB),
        gradientEnd = Color(0xFF1E3A8A),
        group = AccountGroup.BANK,
        logoKey = "bankjateng",
        logoText = "JTG",
        accentColor = Color(0xFFFBBF24),
        aliases = listOf("bima", "jateng")
    ),
    AccountStyle(
        name = "DBS / digibank",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFFDC2626),
        background = Color(0xFFFEE2E2),
        gradientStart = Color(0xFFEF4444),
        gradientEnd = Color(0xFF991B1B),
        group = AccountGroup.BANK,
        logoKey = "dbs",
        logoText = "DBS",
        aliases = listOf("dbs", "digibank")
    ),
    AccountStyle(
        name = "UOB",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF1E3A8A),
        background = Color(0xFFDBEAFE),
        gradientStart = Color(0xFF1D4ED8),
        gradientEnd = Color(0xFF0F265C),
        group = AccountGroup.BANK,
        logoKey = "uob",
        logoText = "UOB",
        accentColor = Color(0xFFEF4444),
        aliases = listOf("uob tmrw", "tmrw")
    ),
    AccountStyle(
        name = "HSBC",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFFDC2626),
        background = Color(0xFFFEE2E2),
        gradientStart = Color(0xFFFFFFFF),
        gradientEnd = Color(0xFFF3F4F6),
        group = AccountGroup.BANK,
        logoKey = "hsbc",
        logoText = "HSBC",
        accentColor = Color(0xFFDC2626),
        aliases = listOf("hsbc indonesia")
    ),
    AccountStyle(
        name = "BCA Syariah",
        icon = Icons.Filled.AccountBalance,
        tint = Color(0xFF007A6E),
        background = Color(0xFFCCFBF1),
        gradientStart = Color(0xFF009688),
        gradientEnd = Color(0xFF005B9F),
        group = AccountGroup.BANK,
        logoKey = "bcasyariah",
        logoText = "BCAs",
        aliases = listOf("bsya", "bca syariah mobile")
    ),

    // ================= TUNAI & LAINNYA =================
    AccountStyle(
        name = "Tunai",
        icon = Icons.Filled.Payments,
        tint = Color(0xFF15803D),
        background = Color(0xFFDCFCE7),
        gradientStart = Color(0xFF16A34A),
        gradientEnd = Color(0xFF15803D),
        group = AccountGroup.OTHER,
        categoryLabel = "Tunai",
        logoKey = "tunai",
        aliases = listOf("cash", "uang tunai", "dompet tunai")
    ),
    AccountStyle(
        name = "Kartu Kredit",
        icon = Icons.Filled.CreditCard,
        tint = Color(0xFFBE123C),
        background = Color(0xFFFFE4E6),
        gradientStart = Color(0xFFF43F5E),
        gradientEnd = Color(0xFFBE123C),
        group = AccountGroup.OTHER,
        categoryLabel = "Kartu",
        logoKey = "kartu_kredit",
        aliases = listOf("credit card", "cc", "visa", "mastercard")
    ),
    AccountStyle(
        name = "PayLater",
        icon = Icons.Filled.ShoppingBag,
        tint = Color(0xFF7C3AED),
        background = Color(0xFFEDE9FE),
        gradientStart = Color(0xFF8B5CF6),
        gradientEnd = Color(0xFF6D28D9),
        group = AccountGroup.OTHER,
        categoryLabel = "PayLater",
        logoKey = "paylater",
        aliases = listOf("spaylater", "gopaylater", "kredivo", "akulaku")
    ),
    AccountStyle(
        name = "Tabungan",
        icon = Icons.Filled.Savings,
        tint = Color(0xFF0F766E),
        background = Color(0xFFCCFBF1),
        gradientStart = Color(0xFF14B8A6),
        gradientEnd = Color(0xFF0F766E),
        group = AccountGroup.OTHER,
        categoryLabel = "Tabungan",
        logoKey = "tabungan",
        aliases = listOf("celengan", "deposito", "rdn")
    ),
    AccountStyle(
        name = "Lainnya",
        icon = Icons.Filled.Wallet,
        tint = Color(0xFF475569),
        background = Color(0xFFE2E8F0),
        gradientStart = Color(0xFF64748B),
        gradientEnd = Color(0xFF334155),
        group = AccountGroup.OTHER,
        categoryLabel = "Lainnya",
        logoKey = "lainnya"
    )
)

/** Daftar bawaan awal (kompatibilitas mundur bagi form / widget / onboarding baru). */
val DefaultAccounts: List<AccountStyle> = listOf(
    "Tunai", "DANA", "GoPay", "OVO", "ShopeePay",
    "BCA", "Mandiri", "BRI", "BNI", "Kartu Kredit", "Lainnya"
).mapNotNull { target -> AccountCatalog.firstOrNull { it.name == target } }

val AccountList: List<String> = DefaultAccounts.map { it.name }

private val DEFAULT_OTHER = AccountCatalog.last()

private val customGroupOverrides = ConcurrentHashMap<String, AccountGroup>()

/** Daftarkan grup akun kustom buatan user agar muncul rapi di kategori yang sesuai. */
fun updateCustomAccountGroups(map: Map<String, String>) {
    customGroupOverrides.clear()
    map.forEach { (name, groupName) ->
        val parsed = runCatching { AccountGroup.valueOf(groupName) }.getOrNull()
        if (name.isNotBlank() && parsed != null) {
            customGroupOverrides[name.trim().lowercase()] = parsed
        }
    }
}

private data class CustomPalette(val tint: Color, val bg: Color, val gStart: Color, val gEnd: Color)
private val customPalettes = listOf(
    CustomPalette(Color(0xFF7C3AED), Color(0xFFEDE9FE), Color(0xFF8B5CF6), Color(0xFF6D28D9)),
    CustomPalette(Color(0xFF0284C7), Color(0xFFE0F2FE), Color(0xFF0EA5E9), Color(0xFF0369A1)),
    CustomPalette(Color(0xFF0F766E), Color(0xFFCCFBF1), Color(0xFF14B8A6), Color(0xFF0F766E)),
    CustomPalette(Color(0xFFC2410C), Color(0xFFFFEDD5), Color(0xFFF97316), Color(0xFFC2410C)),
    CustomPalette(Color(0xFFBE123C), Color(0xFFFFE4E6), Color(0xFFF43F5E), Color(0xFFBE123C)),
    CustomPalette(Color(0xFF15803D), Color(0xFFDCFCE7), Color(0xFF22C55E), Color(0xFF15803D))
)

fun styleForAccount(name: String?): AccountStyle {
    val clean = name?.trim().orEmpty()
    if (clean.isBlank()) return DEFAULT_OTHER

    AccountCatalog.firstOrNull {
        it.name.equals(clean, ignoreCase = true) ||
            it.aliases.any { a -> a.equals(clean, ignoreCase = true) }
    }?.let { return it }

    val customGroup = customGroupOverrides[clean.lowercase()] ?: AccountGroup.OTHER
    val idx = (clean.lowercase().hashCode() and 0x7FFFFFFF) % customPalettes.size
    val p = customPalettes[idx]
    val initials = clean.split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { clean.take(2).uppercase() }

    val icon = when (customGroup) {
        AccountGroup.EWALLET -> Icons.Filled.AccountBalanceWallet
        AccountGroup.DIGITAL_BANK, AccountGroup.BANK -> Icons.Filled.AccountBalance
        AccountGroup.OTHER -> Icons.Filled.Wallet
    }
    return AccountStyle(
        name = clean,
        icon = icon,
        tint = p.tint,
        background = p.bg,
        gradientStart = p.gStart,
        gradientEnd = p.gEnd,
        group = customGroup,
        categoryLabel = customGroup.tabLabel,
        logoKey = "custom",
        logoText = initials
    )
}

fun canonicalAccountName(raw: String): String {
    val clean = raw.trim()
    if (clean.isBlank()) return ""
    return AccountCatalog.firstOrNull {
        it.name.equals(clean, ignoreCase = true) ||
            it.aliases.any { a -> a.equals(clean, ignoreCase = true) }
    }?.name ?: clean
}

/**
 * Susun daftar dompet & akun aktif yang tampil di Home & form:
 * hanya akun yang sudah ditambahkan user (`addedAccounts`) ditambah akun yang sudah memiliki transaksi (`txAccounts`),
 * diurutkan mengikuti `accountOrder`.
 */
fun buildActiveAccountList(
    addedAccounts: List<String>,
    txAccounts: List<String>,
    accountOrder: List<String>,
    fallbackToStarterIfEmpty: Boolean = true
): List<String> {
    val dedup = LinkedHashMap<String, String>()
    fun addItem(raw: String) {
        val canon = canonicalAccountName(raw)
        if (canon.isNotBlank()) {
            dedup.putIfAbsent(canon.lowercase(), canon)
        }
    }
    addedAccounts.forEach(::addItem)
    txAccounts.forEach(::addItem)
    if (dedup.isEmpty() && fallbackToStarterIfEmpty) {
        addItem("Tunai")
    }
    val orderIdx = accountOrder.withIndex().associate { it.value.trim().lowercase() to it.index }
    return dedup.values.sortedWith(
        compareBy<String> { orderIdx[it.lowercase()] ?: Int.MAX_VALUE }
            .thenBy { it.lowercase() }
    )
}

/**
 * Deteksi nama dompet/bank yang cocok di [AccountCatalog] dari string teks, package aplikasi pengirim, atau hasil AI.
 * Kata kunci bank digital spesifik (mis. "Blu by BCA", "BCA Syariah") dicek lebih dulu daripada keyword generik ("BCA").
 */
fun matchWalletFromText(
    raw: String?,
    treatAnyNonBlankAsOtherWallet: Boolean = false,
    activeAccounts: Collection<String>? = null
): String? {
    val clean = raw?.trim().orEmpty()
    if (clean.isBlank()) return null

    // 1. Cocokkan langsung nama atau alias di katalog
    AccountCatalog.firstOrNull {
        it.name.equals(clean, ignoreCase = true) ||
            it.aliases.any { a -> a.equals(clean, ignoreCase = true) }
    }?.let { return it.name }

    val lower = clean.lowercase()

    // 2. Cek keyword yang lebih spesifik terlebih dahulu (Blu by BCA / BCA Syariah / PayLater / e-Money)
    val matched = when {
        // Digital Bank & Produk turunan spesifik
        lower.contains("krom") -> "Krom Bank"
        Regex("""\bjago\b|bank jago|artos""").containsMatchIn(lower) -> "Bank Jago"
        lower.contains("seabank") || lower.contains("sea bank") -> "SeaBank"
        lower.contains("blu ") || lower == "blu" || lower.contains("blubca") || lower.contains("bca digital") -> "Blu by BCA"
        lower.contains("bca syariah") || lower.contains("bsya") -> "BCA Syariah"
        lower.contains("jenius") || lower.contains("btpn") -> "Jenius"
        lower.contains("neobank") || lower.contains("neo bank") || lower.contains("neo commerce") || Regex("""\bbnc\b""").containsMatchIn(lower) -> "Bank Neo (BNC)"
        lower.contains("allobank") || lower.contains("allo bank") || Regex("""\ballo\b""").containsMatchIn(lower) -> "Allo Bank"
        lower.contains("superbank") || lower.contains("super bank") -> "Superbank"
        lower.contains("saqu") -> "Bank Saqu"
        lower.contains("line bank") -> "LINE Bank"
        lower.contains("bank raya") -> "Bank Raya"
        lower.contains("aladin") -> "Aladin Bank"
        lower.contains("hibank") || lower.contains("hi bank") -> "Hibank"
        lower.contains("amar bank") || lower.contains("tunaiku") -> "Amar Bank"
        lower.contains("motionbank") || lower.contains("motion bank") -> "MotionBank"

        // Kartu Uang Elektronik & PayLater spesifik
        lower.contains("e-money") || lower.contains("emoney") -> "e-Money Mandiri"
        lower.contains("flazz") -> "Flazz BCA"
        lower.contains("brizzi") -> "Brizzi"
        lower.contains("tapcash") || lower.contains("tap cash") -> "TapCash BNI"
        lower.contains("paylater") || lower.contains("spaylater") || lower.contains("kredivo") || lower.contains("akulaku") -> "PayLater"

        // E-Wallet populer
        Regex("""\bdana\b|id\.dana""").containsMatchIn(lower) -> "DANA"
        lower.contains("gopay") || lower.contains("go-pay") || lower.contains("gojek") -> "GoPay"
        Regex("""\bovo\b|ovo\.id|ovocash""").containsMatchIn(lower) -> "OVO"
        lower.contains("shopeepay") || lower.contains("shopee pay") || lower.contains("com.shopee") || lower.contains("airpay") || lower.contains("spay") -> "ShopeePay"
        lower.contains("linkaja") || lower.contains("link aja") -> "LinkAja"
        lower.contains("isaku") || lower.contains("i.saku") -> "i.Saku"
        lower.contains("sakuku") -> "Sakuku"
        lower.contains("astrapay") || lower.contains("astra pay") -> "AstraPay"
        lower.contains("motionpay") || lower.contains("motion pay") -> "MotionPay"
        lower.contains("doku") -> "DOKU"
        lower.contains("paypal") -> "PayPal"

        // Bank Konvensional
        lower.contains("kartu kredit") || lower.contains("credit card") -> "Kartu Kredit"
        lower.contains("bca") || lower.contains("mybca") || lower.contains("klikbca") -> "BCA"
        lower.contains("mandiri") || lower.contains("livin") || lower.contains("kopra") -> "Mandiri"
        Regex("""\bbri\b|brimo|id\.co\.bri|britama|simpedes""").containsMatchIn(lower) -> "BRI"
        Regex("""\bbni\b|wondr|com\.bni|id\.bni""").containsMatchIn(lower) -> "BNI"
        Regex("""\bbsi\b|byond|syariah indonesia""").containsMatchIn(lower) -> "BSI"
        lower.contains("cimb") || lower.contains("octo") || lower.contains("niaga") -> "CIMB Niaga"
        lower.contains("danamon") || lower.contains("d-bank") -> "Danamon"
        lower.contains("permata") -> "Permata"
        Regex("""\bbtn\b""").containsMatchIn(lower) -> "BTN"
        lower.contains("ocbc") || lower.contains("nyala") -> "OCBC"
        lower.contains("maybank") || lower.contains("m2u") -> "Maybank"
        lower.contains("panin") -> "Panin Bank"
        lower.contains("bank mega") || lower.contains("m-smile") -> "Bank Mega"
        lower.contains("kb bank") || lower.contains("bukopin") -> "KB Bank"
        lower.contains("sinarmas") || lower.contains("simobi") -> "Bank Sinarmas"
        lower.contains("muamalat") -> "Bank Muamalat"
        Regex("""\bbjb\b""").containsMatchIn(lower) -> "BJB"
        lower.contains("bank dki") || lower.contains("jakone") -> "Bank DKI"
        lower.contains("jatim") -> "Bank Jatim"
        lower.contains("jateng") -> "Bank Jateng"
        lower.contains("dbs") || lower.contains("digibank") -> "DBS / digibank"
        lower.contains("uob") || lower.contains("tmrw") -> "UOB"
        lower.contains("hsbc") -> "HSBC"
        lower.contains("tabungan") -> "Tabungan"
        lower.contains("tunai") || Regex("""\bcash\b""").containsMatchIn(lower) -> "Tunai"
        lower.contains("lainnya") -> "Lainnya"
        else -> null
    }

    if (matched != null) {
        if (!activeAccounts.isNullOrEmpty()) {
            activeAccounts.firstOrNull { it.equals(matched, ignoreCase = true) }?.let { return it }
        }
        return matched
    }
    return if (treatAnyNonBlankAsOtherWallet) "Lainnya" else null
}

/**
 * Resolusi dompet otomatis dari hasil ekstraksi AI + hint aplikasi pengirim + teks bukti transaksi.
 */
fun resolveWalletAccount(
    aiAkun: String?,
    sourceAppHint: String? = null,
    fallbackText: String? = null,
    defaultAccount: String = "Tunai"
): String {
    matchWalletFromText(sourceAppHint, treatAnyNonBlankAsOtherWallet = false)?.let { return it }
    matchWalletFromText(aiAkun, treatAnyNonBlankAsOtherWallet = true)?.let { return it }
    matchWalletFromText(fallbackText, treatAnyNonBlankAsOtherWallet = false)?.let { return it }
    return defaultAccount
}
