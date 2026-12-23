package com.catalyst.ai.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = Berry600,
    onPrimary = Color.White,
    primaryContainer = Berry100,
    onPrimaryContainer = Berry800,
    inversePrimary = Berry400,
    secondary = Lavender600,
    onSecondary = Color.White,
    secondaryContainer = Lavender100,
    onSecondaryContainer = Lavender800,
    tertiary = Mint700,
    onTertiary = Color.White,
    tertiaryContainer = Mint100,
    onTertiaryContainer = Mint800,
    background = Cream50,
    onBackground = Plum900,
    surface = Color.White,
    onSurface = Plum900,
    surfaceVariant = Blush100,
    onSurfaceVariant = Mauve500,
    surfaceTint = Berry600,
    inverseSurface = Plum900,
    inverseOnSurface = Color(0xFFFFF0F6),
    outline = Mauve300,
    outlineVariant = Blush200,
    error = Rose600,
    onError = Color.White,
    errorContainer = Rose100,
    onErrorContainer = Rose800,
    surfaceBright = Cream50,
    surfaceDim = Color(0xFFF1DCE6),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFF4F8),
    surfaceContainer = Color(0xFFFDEEF5),
    surfaceContainerHigh = Color(0xFFFBE8F1),
    surfaceContainerHighest = Color(0xFFF8E2ED),
)

private val DarkColors = darkColorScheme(
    primary = Berry400,
    onPrimary = Berry900,
    primaryContainer = Berry800,
    onPrimaryContainer = Color(0xFFFFD9EA),
    inversePrimary = Berry600,
    secondary = Lavender300,
    onSecondary = Lavender900,
    secondaryContainer = Lavender700,
    onSecondaryContainer = Color(0xFFEBDDFF),
    tertiary = Mint300,
    onTertiary = Mint900,
    tertiaryContainer = Mint800,
    onTertiaryContainer = Color(0xFFC8F7E6),
    background = Night900,
    onBackground = MistPink,
    surface = Night800,
    onSurface = MistPink,
    surfaceVariant = Night650,
    onSurfaceVariant = MistMauve,
    surfaceTint = Berry400,
    inverseSurface = MistPink,
    inverseOnSurface = Color(0xFF2A1F31),
    outline = Night400,
    outlineVariant = Night500,
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF5B1A2A),
    onErrorContainer = Color(0xFFFFD9DE),
    surfaceBright = Night600,
    surfaceDim = Night900,
    surfaceContainerLowest = Night950,
    surfaceContainerLow = Night850,
    surfaceContainer = Night800,
    surfaceContainerHigh = Night750,
    surfaceContainerHighest = Night700,
)

/** Sudut lebih membulat supaya kartu, field, dialog, dan chip terasa lembut & "lucu". */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun CatalystTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
