package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class WealthExtraColors(
    val isDark: Boolean,
    val primaryBlue: Color,
    val primaryBlueSoft: Color,
    val success: Color,
    val successSoft: Color,
    val indigo: Color,
    val indigoSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val rose: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val hairline: Color
)

private val LightExtraColors = WealthExtraColors(
    isDark = false,
    primaryBlue = WealthBlue,
    primaryBlueSoft = WealthBlueSoft,
    success = WealthSuccess,
    successSoft = WealthSuccessSoft,
    indigo = WealthIndigo,
    indigoSoft = WealthIndigoSoft,
    amber = WealthAmber,
    amberSoft = WealthAmberSoft,
    rose = WealthRose,
    glassSurface = GlassLightSurface,
    glassBorder = GlassLightBorder,
    hairline = LightOutline
)

private val DarkExtraColors = WealthExtraColors(
    isDark = true,
    primaryBlue = WealthBlueBright,
    primaryBlueSoft = WealthBlueSoftDark,
    success = WealthSuccessDark,
    successSoft = WealthSuccessSoftDark,
    indigo = WealthIndigoDark,
    indigoSoft = WealthIndigoSoftDark,
    amber = WealthAmberBright,
    amberSoft = WealthAmberSoftDark,
    rose = WealthRoseDark,
    glassSurface = GlassDarkSurface,
    glassBorder = GlassDarkBorder,
    hairline = DarkOutline
)

val LocalWealthColors = staticCompositionLocalOf { LightExtraColors }

private val LightColorScheme = lightColorScheme(
    primary = WealthBlue,
    onPrimary = Color.White,
    primaryContainer = WealthBlueSoft,
    onPrimaryContainer = WealthBlueDeep,
    secondary = WealthIndigo,
    onSecondary = Color.White,
    secondaryContainer = WealthIndigoSoft,
    onSecondaryContainer = Color(0xFF1F3299),
    tertiary = WealthSuccess,
    onTertiary = Color.White,
    tertiaryContainer = WealthSuccessSoft,
    onTertiaryContainer = Color(0xFF0E4D1F),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = Color(0xFFECEEF2),
    error = WealthRose,
    onError = Color.White,
    errorContainer = WealthRoseSoft,
    onErrorContainer = WealthRose
)

private val DarkColorScheme = darkColorScheme(
    primary = WealthBlueBright,
    onPrimary = Color.White,
    primaryContainer = WealthBlueSoftDark,
    onPrimaryContainer = Color(0xFFA8D1FF),
    secondary = WealthIndigoDark,
    onSecondary = Color.White,
    secondaryContainer = WealthIndigoSoftDark,
    onSecondaryContainer = Color(0xFFC7D2FE),
    tertiary = WealthSuccessDark,
    onTertiary = Color.White,
    tertiaryContainer = WealthSuccessSoftDark,
    onTertiaryContainer = Color(0xFF9BE7AE),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF333537),
    error = WealthRoseDark,
    onError = Color(0xFF2B0B0B),
    errorContainer = Color(0xFF3F1616),
    onErrorContainer = Color(0xFFFCA5A5)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WealthChallengeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extras = if (darkTheme) DarkExtraColors else LightExtraColors

    CompositionLocalProvider(LocalWealthColors provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
