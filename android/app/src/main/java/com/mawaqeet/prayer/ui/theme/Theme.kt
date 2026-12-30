package com.mawaqeet.prayer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.mawaqeet.prayer.core.AppThemeMode

object MawaqeetColors {
    val Emerald = Color(0xFF0E4D3B)
    val EmeraldLight = Color(0xFF176B53)
    val EmeraldDark = Color(0xFF072B21)
    val Gold = Color(0xFFD9B25F)
    val GoldBright = Color(0xFFF0C96D)
    val Cream = Color(0xFFF6F3EB)
    val SurfaceDark = Color(0xFF11201B)
    val BackgroundDark = Color(0xFF0A1411)
    val CardDark = Color(0xFF142721)
}

private val LightColors = lightColorScheme(
    primary = MawaqeetColors.Emerald,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD4ECE3),
    onPrimaryContainer = Color(0xFF073125),
    secondary = Color(0xFFA67C2E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6E7C3),
    onSecondaryContainer = Color(0xFF422F0A),
    background = MawaqeetColors.Cream,
    onBackground = Color(0xFF10241D),
    surface = Color.White,
    onSurface = Color(0xFF10241D),
    surfaceVariant = Color(0xFFEBE6D9),
    onSurfaceVariant = Color(0xFF4A5D55),
    outline = Color(0xFFCAD4CE)
)

private val DarkColors = darkColorScheme(
    primary = MawaqeetColors.GoldBright,
    onPrimary = Color(0xFF152922),
    primaryContainer = Color(0xFF144B3A),
    onPrimaryContainer = Color(0xFFD7EFE5),
    secondary = Color(0xFF66BBA0),
    onSecondary = Color(0xFF06251C),
    secondaryContainer = Color(0xFF193C31),
    onSecondaryContainer = Color(0xFFD1EAE1),
    background = MawaqeetColors.BackgroundDark,
    onBackground = Color(0xFFEDF4F0),
    surface = MawaqeetColors.SurfaceDark,
    onSurface = Color(0xFFEDF4F0),
    surfaceVariant = MawaqeetColors.CardDark,
    onSurfaceVariant = Color(0xFF9EB4AA),
    outline = Color(0xFF284138)
)

@Composable
fun MawaqeetTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
