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

private val ElegantDarkColorScheme = darkColorScheme(
    primary = ElegantBluePrimary,
    onPrimary = ElegantBlueOnPrimary,
    primaryContainer = ElegantBlueContainer,
    onPrimaryContainer = ElegantBlueOnContainer,
    secondary = ElegantBluePrimary,
    onSecondary = ElegantBlueOnPrimary,
    secondaryContainer = ElegantDarkSurfaceVariant,
    onSecondaryContainer = ElegantDarkOnSurface,
    tertiary = OnlineGreen,
    onTertiary = Color(0xFF00391C),
    tertiaryContainer = OnlineGreenContainer,
    onTertiaryContainer = Color(0xFF86EFAC),
    background = ElegantDarkBg,
    onBackground = ElegantDarkOnSurface,
    surface = ElegantDarkSurface,
    onSurface = ElegantDarkOnSurface,
    surfaceVariant = ElegantDarkSurfaceVariant,
    onSurfaceVariant = ElegantDarkOnSurfaceVariant,
    outline = ElegantDarkBorder,
    error = OfflineRed,
    errorContainer = OfflineRedContainer,
    onError = Color.White
)

private val ElegantLightColorScheme = lightColorScheme(
    primary = LightBluePrimary,
    onPrimary = LightBlueOnPrimary,
    primaryContainer = LightBlueContainer,
    onPrimaryContainer = LightBlueOnContainer,
    secondary = LightBluePrimary,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightOnSurface,
    tertiary = OnlineGreen,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCFCE7),
    onTertiaryContainer = Color(0xFF14532D),
    background = LightBg,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightBorder,
    error = OfflineRed,
    errorContainer = Color(0xFFFEE2E2),
    onError = Color.White
)

@Composable
fun NetworkScannerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> ElegantDarkColorScheme
        else -> ElegantLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
