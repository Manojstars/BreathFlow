package com.breathflow.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val BreathColors = darkColorScheme(
    primary = Color(0xFFF5B544),      // warm gold
    onPrimary = Color(0xFF241A3E),
    secondary = Color(0xFFC9A0F5),    // lavender
    background = Color(0xFF07060F),   // night sky
    onBackground = Color(0xFFF4F1FF),
    surface = Color(0xFF171238),
    onSurface = Color(0xFFF4F1FF),
    onSurfaceVariant = Color(0xFFC7C1E8)
)

// Display type runs light and large — the phase word and the closing
// "Namaste" are set like posters, not like UI labels.
private val BreathTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.Light, fontSize = 52.sp, lineHeight = 58.sp),
    displayMedium = TextStyle(fontWeight = FontWeight.Light, fontSize = 42.sp, lineHeight = 48.sp),
    displaySmall = TextStyle(fontWeight = FontWeight.Light, fontSize = 34.sp, lineHeight = 40.sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.5.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 1.6.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 15.sp, letterSpacing = 0.6.sp)
)

@Composable
fun BreathFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = BreathColors, typography = BreathTypography, content = content)
}
