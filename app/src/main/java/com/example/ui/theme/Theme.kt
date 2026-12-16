package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = SamsungBlue,
    onPrimary = Color.White,
    primaryContainer = SamsungBlueContainerDark,
    onPrimaryContainer = Color(0xFF9ED0FF),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF061524),
    background = OneUiDarkBg,
    onBackground = Color(0xFFF8FAFC),
    surface = OneUiDarkSurface,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = OneUiDarkCard,
    onSurfaceVariant = Color(0xFFBAC5DB),
    outline = OneUiDarkOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF451218),
    onErrorContainer = Color(0xFFFECACA),
)

private val LightColorScheme = lightColorScheme(
    primary = SamsungBlue,
    onPrimary = Color.White,
    primaryContainer = SamsungBlueContainerLight,
    onPrimaryContainer = Color(0xFF002B5C),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    background = OneUiLightBg,
    onBackground = InkCharcoal,
    surface = OneUiLightSurface,
    onSurface = InkCharcoal,
    surfaceVariant = OneUiLightCard,
    onSurfaceVariant = MutedPlum,
    outline = OneUiLightOutline,
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

@Composable
fun BasbousaWebTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
