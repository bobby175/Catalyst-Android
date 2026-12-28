package com.catalyst.ai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.ui.theme.AppColorTheme
import com.catalyst.ai.ui.theme.brandHeaderBackground

/**
 * Menu khusus "Tema & Animasi" (All Tema) yang dibuka dari Pengaturan,
 * menampilkan live preview animasi, pemilih Mode Terang/Gelap/Sistem,
 * 5 Tema Animasi Lucu (Kucing Neko, Shiba, Sakura & Kelinci, Kucing Astronot, Paus),
 * dan 6 Tema Klasik & Elegan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeGallerySheet(
    currentThemeMode: String,
    currentPaletteId: String,
    onChangeThemeMode: (String) -> Unit,
    onChangePalette: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activePalette = AppColorTheme.fromId(currentPaletteId)
    val sysDark = isSystemInDarkTheme()
    val previewDark = currentThemeMode == "dark" || (currentThemeMode == "system" && sysDark)
    var filterTab by remember { mutableIntStateOf(0) } // 0 = Semua, 1 = Animasi, 2 = Klasik

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Judul Sheet
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Tema & Animasi",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Pilih gaya tampilan & animasi lucu untuk seluruh layar Catalyst.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Live Animated Hero Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
                    .brandHeaderBackground(
                        shape = RoundedCornerShape(22.dp),
                        overrideTheme = activePalette,
                        useDarkGradient = previewDark
                    )
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.align(Alignment.CenterStart),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(activePalette.emoji, fontSize = 18.sp)
                        Text(
                            activePalette.label,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (activePalette.animated) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "ANIMASI",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    Text(
                        activePalette.subtitle,
                        color = Color.White.copy(alpha = 0.90f),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2
                    )
                    Text(
                        "Pratinjau langsung · ${themeModeLabel(currentThemeMode)}",
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            // Mode Terang / Gelap / Sistem
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Mode Layar",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModePill("system", currentThemeMode, "🌗 Sistem", onChangeThemeMode, Modifier.weight(1f))
                    ModePill("light", currentThemeMode, "☀️ Terang", onChangeThemeMode, Modifier.weight(1f))
                    ModePill("dark", currentThemeMode, "🌙 Gelap", onChangeThemeMode, Modifier.weight(1f))
                }
            }

            // Filter Kategori Tema
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipPill("Semua (${AppColorTheme.entries.size})", filterTab == 0, { filterTab = 0 })
                FilterChipPill("✨ Animasi (${AppColorTheme.animatedThemes.size})", filterTab == 1, { filterTab = 1 })
                FilterChipPill("🎨 Klasik (${AppColorTheme.classicThemes.size})", filterTab == 2, { filterTab = 2 })
            }

            // Bagian 1: Tema Animasi Lucu
            if (filterTab == 0 || filterTab == 1) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        "Tema Animasi Lucu",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                ThemeGrid(
                    themes = AppColorTheme.animatedThemes,
                    activePalette = activePalette,
                    previewDark = previewDark,
                    onSelect = onChangePalette
                )
            }

            // Bagian 2: Tema Klasik & Elegan
            if (filterTab == 0 || filterTab == 2) {
                Text(
                    "Tema Klasik & Elegan",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                ThemeGrid(
                    themes = AppColorTheme.classicThemes,
                    activePalette = activePalette,
                    previewDark = previewDark,
                    onSelect = onChangePalette
                )
            }
        }
    }
}

@Composable
private fun ThemeGrid(
    themes: List<AppColorTheme>,
    activePalette: AppColorTheme,
    previewDark: Boolean,
    onSelect: (String) -> Unit
) {
    val rows = themes.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { pal ->
                    val selected = pal == activePalette
                    Surface(
                        onClick = { onSelect(pal.id) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                        },
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (pal.animated) 62.dp else 36.dp)
                                    .then(
                                        if (pal.animated) {
                                            Modifier.brandHeaderBackground(
                                                shape = RoundedCornerShape(12.dp),
                                                overrideTheme = pal,
                                                useDarkGradient = previewDark
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        if (previewDark) pal.darkGradient else pal.lightGradient
                                                    )
                                                )
                                        }
                                    )
                            ) {
                                if (pal.animated) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.22f))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            "${pal.emoji} LIVE",
                                            color = Color.White,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.94f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Aktif",
                                            tint = pal.lightGradient.first(),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (pal.animated) "${pal.emoji} ${pal.label}" else pal.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pal.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ModePill(
    value: String,
    current: String,
    label: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val active = value == current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .clickable { onChange(value) }
            .padding(vertical = 9.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

fun themeModeLabel(mode: String): String = when (mode.lowercase()) {
    "light" -> "Mode Terang"
    "dark" -> "Mode Gelap"
    else -> "Ikuti Sistem"
}
