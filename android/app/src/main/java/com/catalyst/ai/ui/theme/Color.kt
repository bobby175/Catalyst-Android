package com.catalyst.ai.ui.theme

import androidx.compose.ui.graphics.Color

// =====================================================================
// Tema "Candy Pastel": berry pink + lavender + mint di atas krem lembut.
// Kontras teks utama sudah dicek >= 4.5:1 (WCAG AA) untuk teks kecil.
// =====================================================================

// Brand — Berry (pink utama)
val Berry50  = Color(0xFFFFF0F7)
val Berry100 = Color(0xFFFFE3F0)
val Berry200 = Color(0xFFFFC9E1)
val Berry400 = Color(0xFFFF8CC6)   // primary di dark mode
val Berry500 = Color(0xFFD63F86)   // awal gradient header
val Berry600 = Color(0xFFC9367A)   // primary di light mode (putih di atasnya 4.9:1)
val Berry800 = Color(0xFF7A1E4D)
val Berry900 = Color(0xFF4A0F2C)

// Brand — Orchid & Periwinkle (tengah & akhir gradient)
val Orchid500     = Color(0xFFA04FD6)
val Periwinkle500 = Color(0xFF6F5BEA)

// Lavender (secondary)
val Lavender100 = Color(0xFFEFE4FF)
val Lavender300 = Color(0xFFC4B5FD)
val Lavender600 = Color(0xFF8E5BD8)
val Lavender700 = Color(0xFF4B2E83)
val Lavender800 = Color(0xFF4B2386)
val Lavender900 = Color(0xFF2E1065)

// Mint (tertiary)
val Mint100 = Color(0xFFD5F7EF)
val Mint300 = Color(0xFF6EE7B7)
val Mint700 = Color(0xFF0F766E)
val Mint800 = Color(0xFF0B4F49)
val Mint900 = Color(0xFF003828)

// Aksen manis untuk dekorasi
val Peach300  = Color(0xFFFFC7A8)
val Butter300 = Color(0xFFFFE08A)
val Amber500  = Color(0xFFF59E0B)   // status "hampir habis"

// Income / Expense (semantik, sengaja tetap hijau & merah agar mudah dibaca)
val Emerald100 = Color(0xFFD1FAE5)
val Emerald500 = Color(0xFF10B981)
val Emerald700 = Color(0xFF047857)

val Rose100 = Color(0xFFFFE4E6)
val Rose500 = Color(0xFFF43F5E)
val Rose600 = Color(0xFFE11D48)
val Rose700 = Color(0xFFBE123C)
val Rose800 = Color(0xFF9F1239)

// Netral hangat (light)
val Cream50   = Color(0xFFFFF7FA)   // background
val Blush100  = Color(0xFFFBEAF2)   // surfaceVariant
val Blush200  = Color(0xFFF0DCE7)   // outlineVariant
val Mauve300  = Color(0xFFD9B8CB)   // outline
val Mauve500  = Color(0xFF7A5C72)   // teks sekunder
val Plum900   = Color(0xFF3D2A3F)   // teks utama

// Netral malam (dark)
val Night950  = Color(0xFF160F1D)
val Night900  = Color(0xFF1C1424)   // background
val Night850  = Color(0xFF221829)
val Night800  = Color(0xFF271C30)   // surface
val Night750  = Color(0xFF30233A)
val Night700  = Color(0xFF392B44)
val Night650  = Color(0xFF3A2A45)   // surfaceVariant
val Night600  = Color(0xFF3F3049)
val Night500  = Color(0xFF4A3752)   // outlineVariant
val Night400  = Color(0xFF6B5470)   // outline
val MistPink  = Color(0xFFF5E6F0)   // teks utama
val MistMauve = Color(0xFFCDB6C8)   // teks sekunder

/** Warna gradient brand (berry → orchid → periwinkle) untuk header, FAB, layar kunci. */
val BrandGradientColors: List<Color> = listOf(Berry500, Orchid500, Periwinkle500)
