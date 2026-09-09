package com.vclass.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

// Custom colors for VClass (Modern Clean SaaS / File Manager Theme)
val GunadarmaBlue = Color(0xFF2F65F6) // Vibrant Electric Blue from reference
val GunadarmaDarkBlue = Color(0xFF1E48C8)
val GunadarmaLightBlue = Color(0xFF5B8DF8)
val SuccessGreen = Color(0xFF10B981)
val WarningOrange = Color(0xFFF59E0B)
val ErrorRed = Color(0xFFEF4444)
val BackgroundGray = Color(0xFFF5F7FB) // Soft clean light grey
val CardWhite = Color(0xFFFFFFFF)
val TextDark = Color(0xFF1E293B) // High-contrast rich charcoal
val TextGray = Color(0xFF8E9AA8) // Soft muted slate grey
val BorderSubtle = Color(0xFFE2E8F0)

// Soft Pastel Accent Colors (Inspired by reference tags & quick access cards)
val PastelBlueBg = Color(0xFFEEF4FF)
val PastelBlueText = Color(0xFF2F65F6)
val PastelYellowBg = Color(0xFFFEF3C7)
val PastelYellowText = Color(0xFFD97706)
val PastelGreenBg = Color(0xFFDCFCE7)
val PastelGreenText = Color(0xFF16A34A)
val PastelRedBg = Color(0xFFFEE2E2)
val PastelRedText = Color(0xFFDC2626)
val PastelPurpleBg = Color(0xFFF3E8FF)
val PastelPurpleText = Color(0xFF7C3AED)
val PastelOrangeBg = Color(0xFFFFEDD5)
val PastelOrangeText = Color(0xFFEA580C)

// Dark theme colors
val DarkBackground = Color(0xFF0F172A)
val DarkSurface = Color(0xFF1E293B)
val DarkCard = Color(0xFF1E293B)
val DarkBorder = Color(0xFF334155)
val DarkTextPrimary = Color(0xFFF8FAFC)
val DarkTextSecondary = Color(0xFF94A3B8)
val DarkGunadarmaBlue = Color(0xFF60A5FA)
val DarkGunadarmaLightBlue = Color(0xFF93C5FD)
val DarkSuccessGreen = Color(0xFF34D399)
val DarkWarningOrange = Color(0xFFFBBF24)
val DarkErrorRed = Color(0xFFF87171)

private val LightColorScheme = lightColorScheme(
    primary = GunadarmaBlue,
    onPrimary = Color.White,
    primaryContainer = PastelBlueBg,
    onPrimaryContainer = PastelBlueText,
    secondary = GunadarmaLightBlue,
    onSecondary = Color.White,
    background = BackgroundGray,
    surface = CardWhite,
    onBackground = TextDark,
    onSurface = TextDark,
    error = ErrorRed,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = TextGray
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkGunadarmaBlue,
    onPrimary = Color(0xFF0B1727),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = DarkGunadarmaLightBlue,
    onSecondary = Color(0xFF0B1727),
    background = DarkBackground,
    surface = DarkSurface,
    onBackground = DarkTextPrimary,
    onSurface = DarkTextPrimary,
    error = DarkErrorRed,
    surfaceVariant = DarkCard,
    onSurfaceVariant = DarkTextSecondary
)

@Composable
fun VClassTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}
