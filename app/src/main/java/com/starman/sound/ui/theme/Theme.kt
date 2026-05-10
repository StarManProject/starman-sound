package com.starman.sound.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val StarmanColorScheme = darkColorScheme(
    primary = GoldAccent,
    onPrimary = MidnightBase,
    primaryContainer = NebulaPurple,
    onPrimaryContainer = StarWhite,

    secondary = NebulaTeal,
    onSecondary = MidnightBase,
    secondaryContainer = NebulaSurfaceVariant,
    onSecondaryContainer = StarWhite,

    tertiary = NebulaPink,
    onTertiary = MidnightBase,

    background = SpaceBlue,
    onBackground = StarWhite,
    surface = NebulaSurface,
    onSurface = StarWhite,
    surfaceVariant = NebulaSurfaceVariant,
    onSurfaceVariant = StarWhiteDim,

    outline = StarOutline,
    outlineVariant = StarOutline
)

@Composable
fun StarmanSoundTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = SpaceBlue.toArgb()
            window.navigationBarColor = SpaceBlue.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = StarmanColorScheme,
        typography = StarmanTypography,
        content = content
    )
}
