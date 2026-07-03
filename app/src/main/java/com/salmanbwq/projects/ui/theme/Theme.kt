package com.salmanbwq.projects.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(

    primary            = SoftBlue,
    onPrimary          = PureWhite,
    primaryContainer   = PaleBlue,
    onPrimaryContainer = SoftBlue20,


    secondary            = SoftGreen,
    onSecondary          = PureWhite,
    secondaryContainer   = PaleGreen,
    onSecondaryContainer = SoftGreen20,


    tertiary            = SoftRed,
    onTertiary          = PureWhite,
    tertiaryContainer   = PaleRed,
    onTertiaryContainer = SoftRed20,


    background   = OffWhite,
    onBackground = TextPrimary,

    surface          = PureWhite,
    onSurface        = TextPrimary,
    surfaceVariant   = LightGray,
    onSurfaceVariant = TextSecondary,


    surfaceContainer       = PureWhite,
    surfaceContainerHigh   = OffWhite,
    surfaceContainerHighest = LightGray,


    error          = SoftRed,
    onError        = PureWhite,
    errorContainer = PaleRed,
    onErrorContainer = SoftRed20,


    outline        = MediumGray,
    outlineVariant = LightGray
)

private val DarkColorScheme = darkColorScheme(
    primary            = SoftBlue80,
    onPrimary          = DarkBackground,
    primaryContainer   = SoftBlue20,
    onPrimaryContainer = SoftBlue80,


    secondary            = SoftGreen80,
    onSecondary          = DarkBackground,
    secondaryContainer   = SoftGreen20,
    onSecondaryContainer = SoftGreen80,


    tertiary            = SoftRed80,
    onTertiary          = DarkBackground,
    tertiaryContainer   = SoftRed20,
    onTertiaryContainer = SoftRed80,


    background   = DarkBackground,
    onBackground = PureWhite,


    surface          = DarkSurface,
    onSurface        = PureWhite,
    surfaceVariant   = DarkSurfaceVariant,
    onSurfaceVariant = LightGray,

    surfaceContainer       = DarkSurface,
    surfaceContainerHigh   = DarkSurfaceVariant,
    surfaceContainerHighest = Color(0xFF3A3D43),


    error          = SoftRed80,
    onError        = DarkBackground,
    errorContainer = SoftRed20,
    onErrorContainer = SoftRed80,


    outline        = DarkGray,
    outlineVariant = Color(0xFF3A3D43)
)

@Composable
fun OBD2ScannerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.surface.toArgb()
            window.navigationBarColor = colorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}