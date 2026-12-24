package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val KhuriLightColorScheme = lightColorScheme(
    primary = OasisEmerald,
    onPrimary = Color.White,
    primaryContainer = OasisMist,
    onPrimaryContainer = OasisEmeraldDark,
    secondary = DesertTerracotta,
    onSecondary = Color.White,
    secondaryContainer = DesertClayLight,
    onSecondaryContainer = DeepAdobe,
    tertiary = SaffronGold,
    onTertiary = Color.White,
    tertiaryContainer = SaffronSoft,
    onTertiaryContainer = DeepAmber,
    background = ParchmentBg,
    onBackground = InkCharcoal,
    surface = CardLight,
    onSurface = InkCharcoal,
    surfaceVariant = SandSurface,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = CardLight,
    surfaceContainerLow = ParchmentBg,
    surfaceContainer = SandSurface,
    surfaceContainerHigh = SandContainer,
    surfaceContainerHighest = OutlineSubtle,
    outline = OutlineWarm,
    outlineVariant = OutlineSubtle,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorSoft,
    onErrorContainer = ErrorCrimson,
)

private val KhuriDarkColorScheme = darkColorScheme(
    primary = MintJade,
    onPrimary = DeepPine,
    primaryContainer = OasisEmeraldDark,
    onPrimaryContainer = OasisMist,
    secondary = SoftClay,
    onSecondary = DeepAdobe,
    secondaryContainer = Color(0xFF4A2A1E),
    onSecondaryContainer = DesertClayLight,
    tertiary = WarmAmber,
    onTertiary = DeepAmber,
    tertiaryContainer = Color(0xFF4A3510),
    onTertiaryContainer = SaffronSoft,
    background = DuskBg,
    onBackground = DuskInk,
    surface = DuskSurface,
    onSurface = DuskInk,
    surfaceVariant = DuskCard,
    onSurfaceVariant = DuskInkMuted,
    surfaceContainerLowest = DuskBg,
    surfaceContainerLow = DuskSurface,
    surfaceContainer = DuskCard,
    surfaceContainerHigh = DuskContainer,
    surfaceContainerHighest = DuskOutlineSubtle,
    outline = DuskOutline,
    outlineVariant = DuskOutlineSubtle,
    error = Color(0xFFEF9A9A),
    onError = Color(0xFF4E1414),
    errorContainer = Color(0xFF5D2020),
    onErrorContainer = ErrorSoft,
)

val KhuriShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KhuriDialectTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) KhuriDarkColorScheme else KhuriLightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KhuriTypography,
            shapes = KhuriShapes,
            content = content,
        )
    }
}
