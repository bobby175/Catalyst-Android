package com.catalyst.ai.ui

import android.graphics.Matrix
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.graphics.PathParser
import com.catalyst.ai.data.CustomCategoryDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.ConcurrentHashMap

data class CategoryStyle(
    val icon: ImageVector,
    val tint: Color,
    val background: Color,
    val svgPath: String = "",
    val emoji: String = "",
    val isCustom: Boolean = false
)

private val MAP = mapOf(
    "Makanan" to CategoryStyle(Icons.Filled.Restaurant, Color(0xFFEA580C), Color(0xFFFFEDD5)),
    "Belanja" to CategoryStyle(Icons.Filled.ShoppingBag, Color(0xFFDB2777), Color(0xFFFCE7F3)),
    "Transportasi" to CategoryStyle(Icons.Filled.DirectionsCar, Color(0xFF2563EB), Color(0xFFDBEAFE)),
    "Kesehatan" to CategoryStyle(Icons.Filled.LocalHospital, Color(0xFF059669), Color(0xFFD1FAE5)),
    "Hiburan" to CategoryStyle(Icons.Filled.Movie, Color(0xFF7C3AED), Color(0xFFEDE9FE)),
    "Tagihan" to CategoryStyle(Icons.Filled.Receipt, Color(0xFF0891B2), Color(0xFFCFFAFE)),
    "Gaji" to CategoryStyle(Icons.Filled.AttachMoney, Color(0xFF15803D), Color(0xFFDCFCE7)),
    "Bonus" to CategoryStyle(Icons.Filled.CardGiftcard, Color(0xFFCA8A04), Color(0xFFFEF9C3)),
    "Hutang" to CategoryStyle(Icons.Filled.Receipt, Color(0xFFE11D48), Color(0xFFFFE4E6)),
    "Piutang" to CategoryStyle(Icons.Filled.Wallet, Color(0xFF047857), Color(0xFFD1FAE5)),
    "Investasi" to CategoryStyle(Icons.AutoMirrored.Filled.TrendingUp, Color(0xFF8E5BD8), Color(0xFFEFE4FF)),
    "Transfer" to CategoryStyle(Icons.Filled.SwapHoriz, Color(0xFF7C3AED), Color(0xFFEDE9FE)),
    "Saldo Awal" to CategoryStyle(Icons.Filled.Wallet, Color(0xFF059669), Color(0xFFD1FAE5)),
    "Penyesuaian Saldo" to CategoryStyle(Icons.Filled.Wallet, Color(0xFF0284C7), Color(0xFFE0F2FE)),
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

val CategoryList = listOf(
    "Makanan", "Belanja", "Transportasi", "Kesehatan",
    "Hiburan", "Tagihan", "Gaji", "Bonus", "Lainnya"
)

private val ICON_KEY_MAP: Map<String, ImageVector> = mapOf(
    "coffee" to Icons.Filled.Coffee,
    "pets" to Icons.Filled.Pets,
    "fitness" to Icons.Filled.FitnessCenter,
    "spa" to Icons.Filled.Spa,
    "build" to Icons.Filled.Build,
    "school" to Icons.Filled.School,
    "flight" to Icons.Filled.Flight,
    "home" to Icons.Filled.Home,
    "phone" to Icons.Filled.PhoneAndroid,
    "child" to Icons.Filled.ChildCare,
    "clothing" to Icons.Filled.Checkroom,
    "game" to Icons.Filled.SportsEsports,
    "charity" to Icons.Filled.VolunteerActivism,
    "fuel" to Icons.Filled.LocalGasStation,
    "book" to Icons.AutoMirrored.Filled.MenuBook,
    "music" to Icons.Filled.MusicNote,
    "savings" to Icons.Filled.Savings,
    "work" to Icons.Filled.Work,
    "store" to Icons.Filled.Storefront,
    "grocery" to Icons.Filled.LocalGroceryStore,
    "bakery" to Icons.Filled.BakeryDining,
    "drink" to Icons.Filled.LocalBar,
    "electric" to Icons.Filled.ElectricBolt,
    "water" to Icons.Filled.WaterDrop,
    "wifi" to Icons.Filled.Wifi,
    "card" to Icons.Filled.CreditCard,
    "diamond" to Icons.Filled.Diamond,
    "beach" to Icons.Filled.BeachAccess,
    "bike" to Icons.Filled.DirectionsBike,
    "camera" to Icons.Filled.CameraAlt,
    "art" to Icons.Filled.Brush,
    "star" to Icons.Filled.Star,
    "heart" to Icons.Filled.Favorite,
    "gift" to Icons.Filled.CardGiftcard,
    "medical" to Icons.Filled.LocalHospital,
    "movie" to Icons.Filled.Movie,
    "car" to Icons.Filled.DirectionsCar,
    "restaurant" to Icons.Filled.Restaurant,
    "shopping" to Icons.Filled.ShoppingBag,
    "receipt" to Icons.Filled.Receipt,
    "wallet" to Icons.Filled.Wallet,
    "trending" to Icons.AutoMirrored.Filled.TrendingUp,
    "category" to Icons.Filled.Category
)

val SUPPORTED_CATEGORY_ICON_KEYS: List<String> = ICON_KEY_MAP.keys.toList()

fun resolveCategoryIconKey(key: String?): ImageVector =
    ICON_KEY_MAP[key?.trim()?.lowercase().orEmpty()] ?: Icons.Filled.Category

private val SAFE_SVG_PATH_REGEX = Regex("""^[MmLlHhVvCcSsQqTtAaZz0-9.,\s+\-]+$""")
private val SAFE_HEX_REGEX = Regex("""^#[0-9A-Fa-f]{6}$""")

fun isSafeSvgPathSyntax(raw: String?): Boolean {
    val clean = raw?.trim().orEmpty()
    if (clean.length < 4 || clean.length > 1200) return false
    if (!clean.startsWith("M", ignoreCase = true)) return false
    return SAFE_SVG_PATH_REGEX.matches(clean)
}

fun sanitizeHexColor(raw: String?, fallback: String): String {
    val clean = raw?.trim().orEmpty()
    return if (SAFE_HEX_REGEX.matches(clean)) clean.uppercase() else fallback
}

fun parseHexColorOrNull(hex: String?): Color? {
    val clean = hex?.trim()?.removePrefix("#").orEmpty()
    if (clean.length != 6) return null
    val rgb = clean.toLongOrNull(16) ?: return null
    return Color(0xFF000000L or rgb)
}

fun sanitizeCustomCategory(item: CustomCategoryDto): CustomCategoryDto? {
    val cleanName = item.name.trim().replace(Regex("""\s+"""), " ").take(32)
    if (cleanName.isBlank()) return null
    val cleanSvg = item.svgPath.trim().takeIf { isSafeSvgPathSyntax(it) }.orEmpty()
    val cleanIconKey = item.iconKey.trim().lowercase().replace(Regex("[^a-z0-9_]"), "").take(32)
    val cleanTint = sanitizeHexColor(item.tintHex, "#7C3AED")
    val cleanBg = sanitizeHexColor(item.bgHex, "#EDE9FE")
    return CustomCategoryDto(
        name = cleanName,
        svgPath = cleanSvg,
        iconKey = cleanIconKey.ifBlank { "category" },
        emoji = item.emoji.trim().take(8),
        tintHex = cleanTint,
        bgHex = cleanBg,
        createdAt = item.createdAt
    )
}

fun normalizeCustomCategories(raw: List<CustomCategoryDto>): List<CustomCategoryDto> {
    val map = LinkedHashMap<String, CustomCategoryDto>()
    raw.forEach { item ->
        val clean = sanitizeCustomCategory(item) ?: return@forEach
        val key = clean.name.lowercase()
        if (key !in map && map.size < 60) {
            map[key] = clean
        }
    }
    return map.values.toList()
}

object CustomCategoryRegistry {
    private val _flow = MutableStateFlow<List<CustomCategoryDto>>(emptyList())
    val flow: StateFlow<List<CustomCategoryDto>> = _flow
    private val byLower = ConcurrentHashMap<String, CustomCategoryDto>()

    fun update(items: List<CustomCategoryDto>) {
        val clean = normalizeCustomCategories(items)
        byLower.clear()
        clean.forEach { byLower[it.name.lowercase()] = it }
        _flow.value = clean
    }

    fun current(): List<CustomCategoryDto> = _flow.value

    fun find(name: String?): CustomCategoryDto? {
        val key = name?.trim()?.lowercase().orEmpty()
        if (key.isBlank()) return null
        return byLower[key]
    }
}

fun allCategoryNames(customCategories: List<CustomCategoryDto> = CustomCategoryRegistry.current()): List<String> {
    val base = CategoryList.filterNot { it.equals("Lainnya", ignoreCase = true) }
    val seen = base.mapTo(HashSet()) { it.lowercase() }
    val customs = customCategories
        .map { it.name.trim() }
        .filter { it.isNotBlank() && !it.equals("Lainnya", ignoreCase = true) && seen.add(it.lowercase()) }
    return base + customs + listOf("Lainnya")
}

@Composable
fun rememberCategoryOptions(): List<String> {
    val customs by CustomCategoryRegistry.flow.collectAsState()
    return remember(customs) { allCategoryNames(customs) }
}

fun styleForCategory(name: String?): CategoryStyle {
    if (name == null) return DEFAULT
    MAP.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.let { return it }
    CustomCategoryRegistry.find(name)?.let { dto ->
        val tint = parseHexColorOrNull(dto.tintHex) ?: Color(0xFF7C3AED)
        val bg = parseHexColorOrNull(dto.bgHex) ?: Color(0xFFEDE9FE)
        return CategoryStyle(
            icon = resolveCategoryIconKey(dto.iconKey),
            tint = tint,
            background = bg,
            svgPath = dto.svgPath,
            emoji = dto.emoji,
            isCustom = true
        )
    }
    return DEFAULT
}

private val parsedAndroidPathCache = ConcurrentHashMap<String, android.graphics.Path?>()

private fun parseCachedAndroidPath(svgPath: String): android.graphics.Path? {
    if (!isSafeSvgPathSyntax(svgPath)) return null
    if (parsedAndroidPathCache.containsKey(svgPath)) return parsedAndroidPathCache[svgPath]
    val parsed = runCatching {
        val p = PathParser.createPathFromPathData(svgPath) ?: return@runCatching null
        val bounds = RectF()
        p.computeBounds(bounds, true)
        if (bounds.isEmpty || bounds.width() < 1f || bounds.height() < 1f) return@runCatching null
        if (bounds.left < -12f || bounds.top < -12f || bounds.right > 40f || bounds.bottom > 40f) {
            return@runCatching null
        }
        p
    }.getOrNull()
    parsedAndroidPathCache[svgPath] = parsed
    return parsed
}

/**
 * Validasi path SVG pada runtime Android (memastikan PathParser bisa menggambarnya dengan bersih).
 * Jika gagal / kosong, kembalikan string kosong agar fallback ke iconKey Material otomatis dipakai.
 */
fun validateAndroidSvgPath(svgPath: String?): String {
    val clean = svgPath?.trim().orEmpty()
    if (!isSafeSvgPathSyntax(clean)) return ""
    return if (parseCachedAndroidPath(clean) != null) clean else ""
}

/**
 * Merender ikon kategori: bila kategori custom punya vector SVG hasil generate AI yang valid,
 * gambar tajam pada Canvas 24×24; selain itu pakai Material ImageVector.
 */
@Composable
fun CategoryIcon(
    style: CategoryStyle,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val parsedPath = remember(style.svgPath) {
        if (style.svgPath.isNotBlank()) parseCachedAndroidPath(style.svgPath) else null
    }
    if (parsedPath != null) {
        Canvas(modifier = modifier) {
            val scaleX = size.width / 24f
            val scaleY = size.height / 24f
            val matrix = Matrix().apply { setScale(scaleX, scaleY) }
            val transformed = android.graphics.Path()
            parsedPath.transform(matrix, transformed)
            drawPath(path = transformed.asComposePath(), color = tint)
        }
    } else {
        Icon(
            imageVector = style.icon,
            contentDescription = null,
            tint = tint,
            modifier = modifier
        )
    }
}

/**
 * Generator lokal cerdas ketika offline atau Gemini API key belum diatur,
 * memetakan kata kunci Indonesia/Inggris ke ikon, emoji, dan palet warna harmonis.
 */
fun generateCategoryIconLocally(rawName: String): CustomCategoryDto {
    val clean = rawName.trim().replace(Regex("""\s+"""), " ").take(32).ifBlank { "Kategori" }
    val low = clean.lowercase()

    data class Preset(val key: String, val emoji: String, val tint: String, val bg: String)

    val preset = when {
        low.containsAny("kopi", "coffee", "cafe", "kafe", "ngopi", "teh", "boba", "minum") ->
            Preset("coffee", "☕", "#92400E", "#FEF3C7")
        low.containsAny("kucing", "anjing", "pet", "hewan", "pakan", "whiskas", "grooming") ->
            Preset("pets", "🐾", "#C2410C", "#FFEDD5")
        low.containsAny("gym", "olahraga", "fitness", "lari", "futsal", "badminton", "renang", "padel") ->
            Preset("fitness", "🏋️", "#0F766E", "#CCFBF1")
        low.containsAny("skincare", "kosmetik", "makeup", "salon", "barber", "potong rambut", "spa", "perawatan", "parfum") ->
            Preset("spa", "🧴", "#BE185D", "#FCE7F3")
        low.containsAny("motor", "mobil", "servis", "service", "bengkel", "oli", "ban", "cuci motor", "cuci mobil") ->
            Preset("build", "🔧", "#1D4ED8", "#DBEAFE")
        low.containsAny("bensin", "bbm", "pertamax", "pertalite", "spbu", "solar") ->
            Preset("fuel", "⛽", "#B45309", "#FEF3C7")
        low.containsAny("kuliah", "sekolah", "kursus", "les", "pendidikan", "ukt", "spp", "belajar") ->
            Preset("school", "🎓", "#4338CA", "#E0E7FF")
        low.containsAny("buku", "ebook", "novel", "alat tulis", "atk") ->
            Preset("book", "📚", "#6D28D9", "#EDE9FE")
        low.containsAny("travel", "liburan", "pesawat", "tiket", "hotel", "wisata", "jalan") ->
            Preset("flight", "✈️", "#0369A1", "#E0F2FE")
        low.containsAny("kos", "kontrakan", "rumah", "sewa", "furniture", "perabot", "dekor") ->
            Preset("home", "🏠", "#047857", "#D1FAE5")
        low.containsAny("pulsa", "kuota", "hp", "gadget", "elektronik", "charger", "laptop") ->
            Preset("phone", "📱", "#0E7490", "#CFFAFE")
        low.containsAny("wifi", "internet", "indihome", "biznet") ->
            Preset("wifi", "📶", "#0284C7", "#E0F2FE")
        low.containsAny("listrik", "pln", "token") ->
            Preset("electric", "⚡", "#CA8A04", "#FEF9C3")
        low.containsAny("air", "pdam", "galon") ->
            Preset("water", "💧", "#0284C7", "#E0F2FE")
        low.containsAny("anak", "bayi", "popok", "susu", "mainan", "pampers") ->
            Preset("child", "🍼", "#DB2777", "#FCE7F3")
        low.containsAny("baju", "pakaian", "sepatu", "fashion", "celana", "tas", "laundry") ->
            Preset("clothing", "👕", "#7C3AED", "#EDE9FE")
        low.containsAny("game", "steam", "mlbb", "valorant", "topup", "top up", "playstation", "nintendo") ->
            Preset("game", "🎮", "#4F46E5", "#E0E7FF")
        low.containsAny("sedekah", "zakat", "infaq", "infak", "donasi", "amal", "sosial", "kondangan") ->
            Preset("charity", "🤲", "#059669", "#D1FAE5")
        low.containsAny("musik", "spotify", "konser", "gitar", "audio") ->
            Preset("music", "🎵", "#9333EA", "#F3E8FF")
        low.containsAny("roti", "kue", "bakery", "snack", "cemilan", "jajan", "dessert") ->
            Preset("bakery", "🥐", "#D97706", "#FEF3C7")
        low.containsAny("grocer", "sembako", "pasar", "supermarket", "sayur", "buah", "dapur") ->
            Preset("grocery", "🛒", "#15803D", "#DCFCE7")
        low.containsAny("emas", "perhiasan", "cincin", "nikah", "wedding", "mewah") ->
            Preset("diamond", "💎", "#B45309", "#FEF3C7")
        low.containsAny("kerja", "kantor", "bisnis", "freelance", "proyek", "usaha", "sidejob") ->
            Preset("work", "💼", "#334155", "#E2E8F0")
        low.containsAny("tabung", "simpan", "darurat", "dana") ->
            Preset("savings", "💰", "#047857", "#D1FAE5")
        low.containsAny("kamera", "foto", "video", "konten") ->
            Preset("camera", "📷", "#374151", "#F3F4F6")
        low.containsAny("hobi", "lukis", "desain", "kreatif") ->
            Preset("art", "🎨", "#C026D3", "#FAE8FF")
        low.containsAny("sepeda", "gowes") ->
            Preset("bike", "🚲", "#0D9488", "#CCFBF1")
        low.containsAny("pantai", "healing") ->
            Preset("beach", "🏖️", "#0284C7", "#E0F2FE")
        low.containsAny("kado", "hadiah", "ultah", "pacar", "pasangan", "keluarga", "ortu") ->
            Preset("heart", "❤️", "#E11D48", "#FFE4E6")
        else -> {
            val palettes = listOf(
                Preset("category", "🏷️", "#7C3AED", "#EDE9FE"),
                Preset("star", "⭐", "#0284C7", "#E0F2FE"),
                Preset("store", "🏪", "#059669", "#D1FAE5"),
                Preset("card", "💳", "#DB2777", "#FCE7F3"),
                Preset("savings", "✨", "#D97706", "#FEF3C7")
            )
            palettes[kotlin.math.abs(low.hashCode()) % palettes.size]
        }
    }
    return CustomCategoryDto(
        name = clean,
        svgPath = "",
        iconKey = preset.key,
        emoji = preset.emoji,
        tintHex = preset.tint,
        bgHex = preset.bg,
        createdAt = System.currentTimeMillis()
    )
}

private fun String.containsAny(vararg tokens: String): Boolean = tokens.any { this.contains(it) }
