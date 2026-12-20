package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class CricketAccents(
    val fourBlue: Color = RoyalBlueFour,
    val sixGold: Color = ChampionshipGold,
    val sixMagenta: Color = ElectricMagenta,
    val wicketRed: Color = WicketCrimson,
    val widePurple: Color = ExtraPurple,
    val noBallOrange: Color = SunsetOrange,
    val byeTeal: Color = ExtraTeal,
    val cyanGlow: Color = CyanGlow,
    val gold: Color = ChampionshipGold,
    val emerald: Color = EmeraldPrimary,          // Sky Blue in dark, Royal Blue in light (non-green!)
    val buttonBg: Color = Color(0xFFFFB300),      // Vibrant Sunset Gold in dark / Royal Blue in light
    val onButton: Color = Color(0xFF091524),      // Crisp guaranteed-contrast button text
    val cardBorder: Color = StadiumBorder,
    val heroTint: Color = StadiumDeepNight,
    val isDark: Boolean = false
)

val LocalCricketAccents = staticCompositionLocalOf { CricketAccents(isDark = false) }

private val DarkStadiumScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF051829),
    primaryContainer = EmeraldDeepContainer,
    onPrimaryContainer = Color(0xFFBFE9FF),
    secondary = SunsetOrange,
    onSecondary = Color(0xFF1F0D00),
    secondaryContainer = Color(0xFF4D2508),
    onSecondaryContainer = Color(0xFFFFD8BA),
    tertiary = ChampionshipGold,
    onTertiary = Color(0xFF211600),
    tertiaryContainer = Color(0xFF4A3700),
    onTertiaryContainer = ChampionshipGold,
    background = StadiumDeepNight,
    onBackground = StadiumTextPrimary,
    surface = StadiumNightSurface,
    onSurface = StadiumTextPrimary,
    surfaceVariant = StadiumCardElevated,
    onSurfaceVariant = StadiumTextSecondary,
    surfaceContainerLowest = Color(0xFF050C16),
    surfaceContainerLow = StadiumNightSurface,
    surfaceContainer = StadiumCardElevated,
    surfaceContainerHigh = StadiumCardHighlight,
    surfaceContainerHighest = Color(0xFF294970),
    outline = StadiumBorder,
    outlineVariant = Color(0xFF234061),
    error = WicketCrimson,
    onError = Color.White,
    errorContainer = WicketDarkContainer,
    onErrorContainer = Color(0xFFFFA8B8)
)

private val LightPitchScheme = lightColorScheme(
    primary = PitchLightPrimary,
    onPrimary = PitchLightOnPrimary,
    primaryContainer = Color(0xFFD0E4FF),
    onPrimaryContainer = Color(0xFF002759),
    secondary = PitchLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDFD1),
    onSecondaryContainer = Color(0xFF5A1600),
    tertiary = PitchLightTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC3F2EA),
    onTertiaryContainer = Color(0xFF003830),
    background = PitchLightBg,
    onBackground = PitchLightText,
    surface = PitchLightSurface,
    onSurface = PitchLightText,
    surfaceVariant = PitchLightSurfaceVariant,
    onSurfaceVariant = PitchLightTextMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7FBFF),
    surfaceContainer = PitchLightSurface,
    surfaceContainerHigh = Color(0xFFE5F1FC),
    surfaceContainerHighest = Color(0xFFD0E5F9),
    outline = PitchLightBorder,
    outlineVariant = Color(0xFFC0DAF0),
    error = Color(0xFFC50026),
    onError = Color.White,
    errorContainer = Color(0xFFFFD8DE),
    onErrorContainer = Color(0xFF6B0018)
)

val CricketShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun CricketPulseTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkStadiumScheme else LightPitchScheme
    val accents = if (darkTheme) {
        CricketAccents(
            fourBlue = Color(0xFF60A5FA),
            sixGold = Color(0xFFFFD54F),
            sixMagenta = Color(0xFFF0ABFC),
            wicketRed = Color(0xFFFF4769),
            widePurple = Color(0xFFC4B5FD),
            noBallOrange = Color(0xFFFFA057),
            byeTeal = Color(0xFF5EEAD4),
            cyanGlow = Color(0xFF67E8F9),
            gold = Color(0xFFFFD54F),
            emerald = Color(0xFF38BDF8),         // Crisp bright Sky Blue in Dark Mode
            buttonBg = Color(0xFFFFB300),        // Vibrant Sunset Amber button
            onButton = Color(0xFF0A1628),        // Ultra-sharp dark ink on gold button
            cardBorder = StadiumBorder,
            heroTint = StadiumDeepNight,
            isDark = true
        )
    } else {
        CricketAccents(
            fourBlue = Color(0xFF1565C0),
            sixGold = Color(0xFFD97706),
            sixMagenta = Color(0xFFAD1457),
            wicketRed = Color(0xFFC50026),
            widePurple = Color(0xFF5E35B1),
            noBallOrange = Color(0xFFD84315),
            byeTeal = Color(0xFF00695C),
            cyanGlow = Color(0xFF00738A),
            gold = Color(0xFFB45309),
            emerald = Color(0xFF1565C0),         // Crisp Royal Blue in Light Mode
            buttonBg = Color(0xFF1565C0),        // Bold Royal Blue button
            onButton = Color(0xFFFFFFFF),        // Pure crisp White text on blue button
            cardBorder = PitchLightBorder,
            heroTint = Color(0xFF0C2234),
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalCricketAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CricketTypography,
            shapes = CricketShapes,
            content = content
        )
    }
}

object CricketTheme {
    val accents: CricketAccents
        @Composable get() = LocalCricketAccents.current
}
