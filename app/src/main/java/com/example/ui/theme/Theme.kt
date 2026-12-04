package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

object AppColors {
    val Bg0 = Color(0xFF050814)
    val Bg1 = Color(0xFF0B1021)
    val Bg2 = Color(0xFF121A31)
    val Bg3 = Color(0xFF0C1429)
    val Glass = Color(0xB30D1324)
    val GlassStrong = Color(0xCC121B33)
    val Line = Color(0x3D749FFF)
    val LineStrong = Color(0x7374D4FF)
    val TextPrimary = Color(0xFFE9F2FF)
    val TextMuted = Color(0xFF8FA4C7)
    val Electric = Color(0xFF55A6FF)
    val Cyan = Color(0xFF2DD4BF)
    val Amber = Color(0xFFF59E0B)
    val Lime = Color(0xFF22C55E)
    val Rose = Color(0xFFF43F5E)
    val BadgeBlue = Color(0xFF9FCBFF)
    val BadgeCyan = Color(0xFF82F5FF)
    val BadgeGreen = Color(0xFF8CF6BD)
    val BadgeAmber = Color(0xFFFFD782)
    val BadgeRed = Color(0xFFFFB0BA)
    val GridLine = Color(0xFF1E2D45)
}

val SpaceMonoFontFamily = FontFamily(
    Font(R.font.space_mono, FontWeight.Normal),
    Font(R.font.space_mono, FontWeight.Bold)
)

val SoraFontFamily = FontFamily(
    Font(R.font.sora, FontWeight.Normal),
    Font(R.font.sora, FontWeight.Medium),
    Font(R.font.sora, FontWeight.SemiBold),
    Font(R.font.sora, FontWeight.Bold)
)

private val PyClimaDarkColorScheme = darkColorScheme(
    primary = AppColors.Electric,
    onPrimary = AppColors.Bg0,
    primaryContainer = Color(0xFF132A4F),
    onPrimaryContainer = AppColors.BadgeBlue,
    secondary = AppColors.Cyan,
    onSecondary = AppColors.Bg0,
    secondaryContainer = Color(0xFF0F2E34),
    onSecondaryContainer = AppColors.BadgeCyan,
    tertiary = AppColors.Amber,
    onTertiary = AppColors.Bg0,
    background = AppColors.Bg0,
    onBackground = AppColors.TextPrimary,
    surface = AppColors.Bg1,
    onSurface = AppColors.TextPrimary,
    surfaceVariant = AppColors.Bg2,
    onSurfaceVariant = AppColors.TextMuted,
    outline = AppColors.Line,
    outlineVariant = AppColors.LineStrong,
    error = AppColors.Rose,
    onError = Color.White
)

val PyClimaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = SpaceMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = 1.5.sp,
        color = AppColors.TextPrimary
    ),
    headlineLarge = TextStyle(
        fontFamily = SpaceMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.2.sp,
        color = AppColors.TextPrimary
    ),
    headlineMedium = TextStyle(
        fontFamily = SpaceMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        color = AppColors.TextPrimary
    ),
    headlineSmall = TextStyle(
        fontFamily = SpaceMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        color = AppColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = SpaceMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        color = AppColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = SpaceMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = AppColors.TextPrimary
    ),
    titleSmall = TextStyle(
        fontFamily = SoraFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = AppColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = SoraFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        color = AppColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = SoraFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        color = AppColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontFamily = SoraFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = AppColors.TextMuted
    ),
    labelLarge = TextStyle(
        fontFamily = SpaceMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.6.sp,
        color = AppColors.TextPrimary
    ),
    labelSmall = TextStyle(
        fontFamily = SpaceMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.1.sp,
        color = AppColors.TextPrimary
    )
)

@Composable
fun PyClimaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PyClimaDarkColorScheme,
        typography = PyClimaTypography,
        content = content
    )
}
