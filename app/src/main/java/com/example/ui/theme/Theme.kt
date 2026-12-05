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

private val SaveWiseLightColorScheme = lightColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = Color.White,
    primaryContainer = PastelMint,
    onPrimaryContainer = PastelInk,
    secondary = Color(0xFF6D5BD0),
    onSecondary = Color.White,
    secondaryContainer = PastelLavender,
    onSecondaryContainer = PastelInk,
    tertiary = Color(0xFF8C6D3F),
    onTertiary = Color.White,
    tertiaryContainer = PastelCream,
    onTertiaryContainer = PastelInk,
    background = PureWhiteBackground,
    onBackground = CharcoalText,
    surface = PureWhiteBackground,
    onSurface = CharcoalText,
    surfaceVariant = SoftGreyCard,
    onSurfaceVariant = SlateSecondaryText,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = SoftOffWhiteSurface,
    surfaceContainer = SoftGreyCard,
    surfaceContainerHigh = Color(0xFFE2E6EC),
    outline = SubtleOutline,
    outlineVariant = SubtleOutline,
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = PastelBlush,
    onErrorContainer = PastelInk
)

private val SaveWiseDarkColorScheme = darkColorScheme(
    primary = PastelMint,
    onPrimary = PastelInk,
    primaryContainer = ObsidianCardElevated,
    onPrimaryContainer = PastelMint,
    secondary = PastelLavender,
    onSecondary = PastelInk,
    secondaryContainer = Color(0xFF332E45),
    onSecondaryContainer = PastelLavender,
    tertiary = PastelCream,
    onTertiary = PastelInk,
    tertiaryContainer = Color(0xFF3A352A),
    onTertiaryContainer = PastelCream,
    background = ObsidianBackground,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianCardElevated,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianCard,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardElevated,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder,
    error = PastelBlush,
    onError = PastelInk,
    errorContainer = Color(0xFF422A2E),
    onErrorContainer = PastelBlush
)

val SaveWiseShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SaveWiseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SaveWiseDarkColorScheme else SaveWiseLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SaveWiseTypography,
        shapes = SaveWiseShapes,
        content = content
    )
}

