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
    primary = WarmAmber,
    onPrimary = DeepSlate,
    primaryContainer = DeepBronze,
    onPrimaryContainer = SoftGold,
    secondary = SoftGold,
    onSecondary = DeepSlate,
    background = DeepSlate,
    onBackground = WarmCream,
    surface = TwilightIndigo,
    onSurface = WarmCream,
    surfaceVariant = MidnightCard,
    onSurfaceVariant = Color(0xFFCBC4E0),
    outline = DarkOutline,
)

private val LightColorScheme = lightColorScheme(
    primary = TwilightIndigo,
    onPrimary = WarmCream,
    primaryContainer = Color(0xFFEDE7FA),
    onPrimaryContainer = TwilightIndigo,
    secondary = WarmAmber,
    onSecondary = InkCharcoal,
    background = WarmCream,
    onBackground = InkCharcoal,
    surface = WarmCream,
    onSurface = InkCharcoal,
    surfaceVariant = SoftParchment,
    onSurfaceVariant = MutedPlum,
    outline = SubtleOutline,
)

@Composable
fun BasbousaWebTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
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
