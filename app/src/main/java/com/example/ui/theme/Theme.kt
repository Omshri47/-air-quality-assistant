package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ClearAirLightColorScheme = lightColorScheme(
    primary = SpruceDeep,
    onPrimary = Color.White,
    primaryContainer = SpruceContainer,
    onPrimaryContainer = OnSpruceContainer,
    secondary = TerracottaWarm,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = SageClean,
    onTertiary = Color.White,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = OnSageContainer,
    background = PaperIvory,
    onBackground = InkCharcoal,
    surface = CardCream,
    onSurface = InkCharcoal,
    surfaceVariant = WarmSand,
    onSurfaceVariant = InkMuted,
    outline = SoftBorder,
    outlineVariant = Color(0xFFE5E0D5),
    error = AqiUnhealthy,
    onError = Color.White
)

private val ClearAirDarkColorScheme = darkColorScheme(
    primary = MintGlow,
    onPrimary = MintOnDark,
    primaryContainer = SpruceMedium,
    onPrimaryContainer = Color(0xFFD8F3EC),
    secondary = AmberSoft,
    onSecondary = Color(0xFF3E1807),
    secondaryContainer = Color(0xFF5A2A15),
    onSecondaryContainer = Color(0xFFFFE1D3),
    tertiary = Color(0xFF7FD1B9),
    onTertiary = Color(0xFF072B21),
    tertiaryContainer = Color(0xFF1F4D40),
    onTertiaryContainer = Color(0xFFD5EFE6),
    background = PineNightBg,
    onBackground = PaperOnDark,
    surface = PineNightSurface,
    onSurface = PaperOnDark,
    surfaceVariant = PineNightElevated,
    onSurfaceVariant = MutedOnDark,
    outline = DarkOutline,
    outlineVariant = Color(0xFF24383C),
    error = Color(0xFFFF8982),
    onError = Color(0xFF490D0B)
)

@Composable
fun ClearAirTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ClearAirDarkColorScheme else ClearAirLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
