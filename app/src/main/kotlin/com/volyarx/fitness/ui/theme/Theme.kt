package com.volyarx.fitness.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.volyarx.fitness.core.model.AppLanguage

object VX {
    val Black = Color(0xFF08090B)
    val Graphite = Color(0xFF15181D)
    val Surface = Color(0xFF20242A)
    val SurfaceHigh = Color(0xFF2A2F36)
    val Lime = Color(0xFFB6FA43)
    val LimeDim = Color(0xFF6F9A28)
    val Text = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9CA3AF)
    val Warning = Color(0xFFFFB020)
    val Error = Color(0xFFFF4545)
    val Outline = Color(0xFF30353D)
}

private val scheme = darkColorScheme(
    primary = VX.Lime, onPrimary = VX.Black, primaryContainer = VX.LimeDim, onPrimaryContainer = VX.Black,
    secondary = VX.TextSecondary, onSecondary = VX.Black,
    background = VX.Black, onBackground = VX.Text,
    surface = VX.Graphite, onSurface = VX.Text, surfaceVariant = VX.Surface, onSurfaceVariant = VX.TextSecondary,
    surfaceContainer = VX.Graphite, surfaceContainerHigh = VX.Surface, surfaceContainerHighest = VX.SurfaceHigh,
    surfaceContainerLow = VX.Graphite, surfaceContainerLowest = VX.Black,
    error = VX.Error, onError = VX.Black, outline = VX.Outline, outlineVariant = VX.Outline,
    tertiary = VX.Warning, onTertiary = VX.Black,
)

private val base = Typography()
private val typography = Typography(
    displayLarge = base.displayLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-1).sp),
    displayMedium = base.displayMedium.copy(fontWeight = FontWeight.Black),
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold),
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Black),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
)

/** Tabular-figure style for timers so digits don't jump. */
val TimerStyle = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Black, fontSize = 64.sp, letterSpacing = (-2).sp,
    fontFeatureSettings = "tnum")

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.RU }

@Composable
fun VolyarTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
