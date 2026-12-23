package com.catalyst.ai.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryStyle(
    val icon: ImageVector,
    val tint: Color,
    val background: Color
)

private val MAP = mapOf(
    "Makanan"      to CategoryStyle(Icons.Filled.Restaurant,    Color(0xFFEA580C), Color(0xFFFFEDD5)),
    "Belanja"      to CategoryStyle(Icons.Filled.ShoppingBag,   Color(0xFFDB2777), Color(0xFFFCE7F3)),
    "Transportasi" to CategoryStyle(Icons.Filled.DirectionsCar, Color(0xFF2563EB), Color(0xFFDBEAFE)),
    "Kesehatan"    to CategoryStyle(Icons.Filled.LocalHospital, Color(0xFF059669), Color(0xFFD1FAE5)),
    "Hiburan"      to CategoryStyle(Icons.Filled.Movie,         Color(0xFF7C3AED), Color(0xFFEDE9FE)),
    "Tagihan"      to CategoryStyle(Icons.Filled.Receipt,       Color(0xFF0891B2), Color(0xFFCFFAFE)),
    "Gaji"         to CategoryStyle(Icons.Filled.AttachMoney,   Color(0xFF15803D), Color(0xFFDCFCE7)),
    "Bonus"        to CategoryStyle(Icons.Filled.CardGiftcard,  Color(0xFFCA8A04), Color(0xFFFEF9C3)),
    "Hutang"       to CategoryStyle(Icons.Filled.Receipt,       Color(0xFFE11D48), Color(0xFFFFE4E6)),
    "Piutang"      to CategoryStyle(Icons.Filled.Wallet,        Color(0xFF047857), Color(0xFFD1FAE5)),
    "Investasi"    to CategoryStyle(Icons.AutoMirrored.Filled.TrendingUp, Color(0xFF8E5BD8), Color(0xFFEFE4FF)),
    "Transfer"     to CategoryStyle(Icons.Filled.SwapHoriz,     Color(0xFF7C3AED), Color(0xFFEDE9FE)),
    "Saldo Awal"   to CategoryStyle(Icons.Filled.Wallet,        Color(0xFF059669), Color(0xFFD1FAE5)),
    "Penyesuaian Saldo" to CategoryStyle(Icons.Filled.Wallet,   Color(0xFF0284C7), Color(0xFFE0F2FE)),
)

const val INITIAL_BALANCE_CATEGORY = "Saldo Awal"
const val INITIAL_BALANCE_SOURCE = "saldo-awal"
const val BALANCE_ADJUSTMENT_CATEGORY = "Penyesuaian Saldo"
const val BALANCE_ADJUSTMENT_SOURCE = "penyesuaian-saldo"

fun isBalanceAdjustmentCategory(category: String?): Boolean =
    category.equals("Transfer", ignoreCase = true) ||
        category.equals(INITIAL_BALANCE_CATEGORY, ignoreCase = true) ||
        category.equals(BALANCE_ADJUSTMENT_CATEGORY, ignoreCase = true)

private val DEFAULT = CategoryStyle(Icons.Filled.MoreHoriz, Color(0xFF475569), Color(0xFFE2E8F0))

fun styleForCategory(name: String?): CategoryStyle {
    if (name == null) return DEFAULT
    return MAP.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value ?: DEFAULT
}

val CategoryList = listOf(
    "Makanan", "Belanja", "Transportasi", "Kesehatan",
    "Hiburan", "Tagihan", "Gaji", "Bonus", "Lainnya"
)
