package com.catalyst.ai.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.ui.theme.Amber500
import com.catalyst.ai.ui.theme.Berry600
import com.catalyst.ai.ui.theme.Emerald100
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Orchid500
import com.catalyst.ai.util.FlameTier
import com.catalyst.ai.util.StreakStats
import com.catalyst.ai.util.WeekDayState

private fun tierOuterColors(tier: FlameTier, dimmed: Boolean): List<Color> {
    if (dimmed) return listOf(Color(0xFFFBBF24), Color(0xFFD97706))
    return when (tier) {
        FlameTier.SPARK -> listOf(Color(0xFFFCD34D), Color(0xFFF59E0B))
        FlameTier.ORANGE -> listOf(Color(0xFFFFB703), Color(0xFFFF5400))
        FlameTier.BERRY -> listOf(Color(0xFFFF6B8B), Color(0xFFD63F86))
        FlameTier.PURPLE -> listOf(Color(0xFF38BDF8), Color(0xFF8B5CF6), Color(0xFFEC4899))
        FlameTier.RAINBOW -> listOf(Color(0xFFFFD166), Color(0xFFFF4D8D), Color(0xFF8B5CF6), Color(0xFF10B981))
    }
}

private fun tierInnerColors(tier: FlameTier, dimmed: Boolean): List<Color> {
    if (dimmed) return listOf(Color(0xFFFEF3C7), Color(0xFFFDE68A))
    return when (tier) {
        FlameTier.SPARK -> listOf(Color(0xFFFFFBEB), Color(0xFFFDE68A))
        FlameTier.ORANGE -> listOf(Color(0xFFFFF3B0), Color(0xFFFF9E00))
        FlameTier.BERRY -> listOf(Color(0xFFFFE57F), Color(0xFFFF6B6B))
        FlameTier.PURPLE -> listOf(Color(0xFFE0F2FE), Color(0xFFC084FC))
        FlameTier.RAINBOW -> listOf(Color(0xFFFFFFFF), Color(0xFFFFE57F))
    }
}

private fun tierAccentColor(tier: FlameTier): Color = when (tier) {
    FlameTier.SPARK -> Color(0xFFD97706)
    FlameTier.ORANGE -> Color(0xFFEA580C)
    FlameTier.BERRY -> Berry600
    FlameTier.PURPLE -> Orchid500
    FlameTier.RAINBOW -> Color(0xFF9333EA)
}

@Composable
fun CatalystFlameIcon(
    tier: FlameTier,
    dimmed: Boolean = false,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val outerColors = tierOuterColors(tier, dimmed)
    val innerColors = tierInnerColors(tier, dimmed)
    Canvas(modifier = modifier.size(size).alpha(if (dimmed) 0.78f else 1f)) {
        val w = this.size.width
        val h = this.size.height

        // Outer sculpted TikTok-style flame silhouette
        val outer = Path().apply {
            moveTo(w * 0.50f, h * 0.04f)
            cubicTo(w * 0.56f, h * 0.22f, w * 0.77f, h * 0.30f, w * 0.84f, h * 0.50f)
            cubicTo(w * 0.90f, h * 0.72f, w * 0.74f, h * 0.95f, w * 0.50f, h * 0.96f)
            cubicTo(w * 0.25f, h * 0.95f, w * 0.11f, h * 0.74f, w * 0.16f, h * 0.52f)
            cubicTo(w * 0.19f, h * 0.38f, w * 0.29f, h * 0.30f, w * 0.32f, h * 0.22f)
            cubicTo(w * 0.34f, h * 0.32f, w * 0.38f, h * 0.35f, w * 0.42f, h * 0.32f)
            cubicTo(w * 0.44f, h * 0.20f, w * 0.45f, h * 0.11f, w * 0.50f, h * 0.04f)
            close()
        }
        drawPath(
            path = outer,
            brush = Brush.verticalGradient(outerColors)
        )

        // Bright glowing inner core
        val inner = Path().apply {
            moveTo(w * 0.51f, h * 0.40f)
            cubicTo(w * 0.62f, h * 0.52f, w * 0.70f, h * 0.64f, w * 0.67f, h * 0.77f)
            cubicTo(w * 0.64f, h * 0.88f, w * 0.57f, h * 0.92f, w * 0.50f, h * 0.92f)
            cubicTo(w * 0.41f, h * 0.92f, w * 0.33f, h * 0.84f, w * 0.34f, h * 0.73f)
            cubicTo(w * 0.35f, h * 0.60f, w * 0.45f, h * 0.52f, w * 0.51f, h * 0.40f)
            close()
        }
        drawPath(
            path = inner,
            brush = Brush.verticalGradient(innerColors)
        )
    }
}

/** Pill Api Streak kaca bercahaya di kanan atas HeroBalance (Opsi 1). */
@Composable
fun HeroStreakPill(
    stats: StreakStats,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atRisk = stats.isAtRisk && !stats.loggedToday && stats.currentStreak > 0
    val inactive = stats.currentStreak == 0 && !stats.loggedToday

    Row(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CatalystFlameIcon(
            tier = stats.tier,
            dimmed = atRisk || inactive,
            size = 19.dp
        )
        Text(
            text = stats.currentStreak.toString(),
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold
        )
        if (atRisk) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFDE047))
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StreakDetailSheet(
    stats: StreakStats,
    onCheckInNoSpend: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = tierAccentColor(stats.tier)
    val atRisk = stats.isAtRisk && !stats.loggedToday && stats.currentStreak > 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Emblem api besar bercahaya
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = if (stats.currentStreak > 0) 0.22f else 0.10f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                CatalystFlameIcon(
                    tier = stats.tier,
                    dimmed = atRisk || stats.currentStreak == 0,
                    size = 66.dp
                )
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = "${stats.currentStreak} Hari Beruntun",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.35f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${stats.tier.title} · Level ${stats.tier.level}",
                    color = accent,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(8.dp))

            val statusSubtitle = when {
                stats.loggedToday && stats.tier.nextMilestone != null -> {
                    val left = (stats.tier.nextMilestone - stats.currentStreak).coerceAtLeast(1)
                    "Api hari ini sudah menyala! $left hari lagi menuju tier berikutnya."
                }
                stats.loggedToday -> "Luar biasa! Kamu sudah mencapai tier tertinggi Api Pelangi."
                stats.shieldProtectingYesterday ->
                    "❄️ 1 Perisai melindungi kemarin! Catat hari ini agar api tetap menyala."
                atRisk -> "⏳ Belum tercatat hari ini. Catat 1 transaksi atau Check-in Rp 0 sebelum tengah malam!"
                else -> "Catat 1 transaksi (manual, Scan, MacroDroid, atau Check-in Rp 0) untuk menyalakan api."
            }
            Text(
                text = statusSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (atRisk) Amber500 else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                fontWeight = if (atRisk) FontWeight.SemiBold else FontWeight.Normal
            )

            Spacer(Modifier.height(18.dp))

            // Evolusi Warna Api (4 tier)
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Evolusi Warna Api",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                val milestones = listOf(
                    FlameTier.ORANGE to "3h",
                    FlameTier.BERRY to "10h",
                    FlameTier.PURPLE to "30h",
                    FlameTier.RAINBOW to "100h"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    milestones.forEachIndexed { idx, (tierItem, label) ->
                        val reached = stats.currentStreak >= tierItem.minDays
                        val isCurrent = stats.tier == tierItem
                        val nodeAccent = tierAccentColor(tierItem)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(if (isCurrent) 42.dp else 34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isCurrent) nodeAccent.copy(alpha = 0.16f)
                                        else if (reached) nodeAccent.copy(alpha = 0.08f)
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .then(
                                        if (isCurrent) Modifier.border(2.dp, nodeAccent, CircleShape)
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                CatalystFlameIcon(
                                    tier = tierItem,
                                    dimmed = !reached,
                                    size = if (isCurrent) 24.dp else 18.dp
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (reached) nodeAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (idx < milestones.lastIndex) {
                            val nextMin = milestones[idx + 1].first.minDays
                            val segReached = stats.currentStreak >= nextMin
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(bottom = 16.dp)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (segReached) accent else MaterialTheme.colorScheme.surfaceVariant
                                    )
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Strip 7 Hari (Sen - Min)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    stats.weekDays.forEach { day ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = day.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (day.isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (day.isToday) accent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            when (day.state) {
                                WeekDayState.ACTIVE -> {
                                    if (day.isToday) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Emerald500),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = "Tercatat hari ini",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(accent.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CatalystFlameIcon(tier = stats.tier, size = 19.dp)
                                        }
                                    }
                                }
                                WeekDayState.FROZEN -> {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF0EA5E9).copy(alpha = 0.18f))
                                            .border(1.dp, Color(0xFF38BDF8), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("❄️", fontSize = 14.sp)
                                    }
                                }
                                WeekDayState.TODAY_PENDING -> {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Amber500.copy(alpha = 0.14f))
                                            .border(1.5.dp, Amber500, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CatalystFlameIcon(tier = stats.tier, dimmed = true, size = 17.dp)
                                    }
                                }
                                WeekDayState.MISSED, WeekDayState.FUTURE -> {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 2 Kartu Statistik: Rekor Terbaik & Perisai Streak
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Rekor Terbaik",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "${stats.bestStreak} Hari",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Perisai Streak",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "${stats.shieldsAvailable} ❄️",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "+1 tiap 7 hari (maks 2)",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Lencana Milestone ringkas
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                stats.badges.forEach { badge ->
                    val bg = if (badge.unlocked) accent.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    val fg = if (badge.unlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(bg)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            badge.emoji,
                            fontSize = 12.sp,
                            modifier = Modifier.alpha(if (badge.unlocked) 1f else 0.35f)
                        )
                        Text(
                            badge.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (badge.unlocked) FontWeight.Bold else FontWeight.Medium,
                            color = fg
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Tombol Check-in Hari Tanpa Belanja (Rp 0)
            when {
                !stats.loggedToday -> {
                    Button(
                        onClick = onCheckInNoSpend,
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape,
                        contentPadding = PaddingValues(vertical = 13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        Text(
                            "Hari Ini Tanpa Belanja (Check-in Rp 0)",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                stats.checkedInNoSpendToday -> {
                    OutlinedButton(
                        onClick = onCheckInNoSpend,
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Emerald500),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text(
                            "✓ Check-in Tanpa Belanja Hari Ini (Batalkan)",
                            color = Emerald700,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                else -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape,
                        color = Emerald100
                    ) {
                        Text(
                            "✓ Transaksi hari ini sudah tercatat — Api aman!",
                            color = Emerald700,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp)
                        )
                    }
                }
            }
        }
    }
}
