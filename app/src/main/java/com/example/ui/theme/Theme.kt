package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = OxfordNavy,
    onPrimary = Color.White,
    primaryContainer = OxfordNavyContainer,
    onPrimaryContainer = OxfordNavyDeep,
    secondary = SageEmerald,
    onSecondary = Color.White,
    secondaryContainer = SageEmeraldContainer,
    onSecondaryContainer = Color(0xFF0E3D29),
    tertiary = WarmGold,
    onTertiary = Color(0xFF2B2106),
    tertiaryContainer = WarmGoldContainer,
    onTertiaryContainer = Color(0xFF423107),
    error = AcademicCrimson,
    onError = Color.White,
    errorContainer = AcademicCrimsonContainer,
    onErrorContainer = Color(0xFF6B1E0E),
    background = AlabasterBg,
    onBackground = SlateInk,
    surface = CrispIvorySurface,
    onSurface = SlateInk,
    surfaceVariant = WarmSandSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    outline = HairlineOutline,
    outlineVariant = Color(0xFFE7E2D8)
)

private val DarkColorScheme = darkColorScheme(
    primary = IceBluePrimary,
    onPrimary = OxfordNavyDeep,
    primaryContainer = IceBlueContainer,
    onPrimaryContainer = Color(0xFFD8E6FA),
    secondary = SoftSageDark,
    onSecondary = Color(0xFF0A2E1F),
    secondaryContainer = Color(0xFF174532),
    onSecondaryContainer = Color(0xFFC8F3DF),
    tertiary = SoftGoldDark,
    onTertiary = Color(0xFF2D2206),
    tertiaryContainer = Color(0xFF47360D),
    onTertiaryContainer = Color(0xFFFCE9B8),
    error = SoftCoralDark,
    onError = Color(0xFF4F1307),
    errorContainer = Color(0xFF6E2213),
    onErrorContainer = Color(0xFFFFDAD2),
    background = MidnightSlateBg,
    onBackground = IvoryTextDark,
    surface = MidnightCardSurface,
    onSurface = IvoryTextDark,
    surfaceVariant = MidnightVariantSurface,
    onSurfaceVariant = MutedTextDark,
    outline = OutlineDark,
    outlineVariant = Color(0xFF26334D)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SsoTimetableTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
