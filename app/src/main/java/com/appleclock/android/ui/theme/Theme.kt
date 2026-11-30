package com.appleclock.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object IosColors {
    val Black = Color(0xFF000000)
    val Surface = Color(0xFF1C1C1E)
    val SurfaceElevated = Color(0xFF2C2C2E)
    val SurfaceModal = Color(0xFF1C1C1E)
    val TabBarBackground = Color(0xEB0D0D0D)
    val Separator = Color(0xFF38383A)

    val Orange = Color(0xFFFF9F0A)
    val OrangeContainer = Color(0xFF332005)
    val Green = Color(0xFF30D158)
    val GreenContainer = Color(0xFF0A2A12)
    val Red = Color(0xFFFF453A)
    val RedContainer = Color(0xFF330D0B)
    val Blue = Color(0xFF0A84FF)

    val GrayButton = Color(0xFF333333)
    val GrayButtonDisabled = Color(0xFF1A1A1A)

    val LabelPrimary = Color(0xFFFFFFFF)
    val LabelSecondary = Color(0xFF8E8E93)
    val LabelTertiary = Color(0xFF5A5A5E)
    val SwitchTrackOff = Color(0xFF39393D)
}

private val AppleClockColorScheme = darkColorScheme(
    primary = IosColors.Orange,
    onPrimary = Color.Black,
    secondary = IosColors.Green,
    onSecondary = Color.Black,
    error = IosColors.Red,
    onError = Color.White,
    background = IosColors.Black,
    onBackground = IosColors.LabelPrimary,
    surface = IosColors.Surface,
    onSurface = IosColors.LabelPrimary,
    surfaceVariant = IosColors.SurfaceElevated,
    onSurfaceVariant = IosColors.LabelSecondary,
    outline = IosColors.Separator
)

val AppleClockTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Thin,
        fontSize = 72.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 54.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp
    )
)

@Composable
fun AppleClockTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppleClockColorScheme,
        typography = AppleClockTypography,
        content = content
    )
}
