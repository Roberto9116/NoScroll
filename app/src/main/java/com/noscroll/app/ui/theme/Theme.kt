package com.noscroll.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalNoScrollColors = staticCompositionLocalOf { LightNoScrollColors }
val LocalNoScrollTypography = staticCompositionLocalOf { NoScrollTypography() }
val LocalNoScrollShapes = staticCompositionLocalOf { NoScrollShapes() }

object NsTheme {
    val colors: NoScrollColors
        @Composable get() = LocalNoScrollColors.current
    val type: NoScrollTypography
        @Composable get() = LocalNoScrollTypography.current
    val shapes: NoScrollShapes
        @Composable get() = LocalNoScrollShapes.current
}

@Composable
fun NoScrollTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkNoScrollColors else LightNoScrollColors
    val type = NoScrollTypography()
    val shapes = NoScrollShapes()
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity
            val window = activity?.window ?: return@SideEffect
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalNoScrollColors provides colors,
        LocalNoScrollTypography provides type,
        LocalNoScrollShapes provides shapes
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) {
                darkColorScheme(
                    primary = colors.foreground,
                    onPrimary = colors.background,
                    secondary = colors.muted,
                    onSecondary = colors.foreground,
                    background = colors.background,
                    onBackground = colors.foreground,
                    surface = colors.background,
                    onSurface = colors.foreground,
                    surfaceVariant = colors.card,
                    onSurfaceVariant = colors.mutedForeground,
                    outline = colors.border,
                    error = colors.danger,
                    onError = colors.background
                )
            } else {
                lightColorScheme(
                    primary = colors.foreground,
                    onPrimary = colors.background,
                    secondary = colors.muted,
                    onSecondary = colors.foreground,
                    background = colors.background,
                    onBackground = colors.foreground,
                    surface = colors.background,
                    onSurface = colors.foreground,
                    surfaceVariant = colors.card,
                    onSurfaceVariant = colors.mutedForeground,
                    outline = colors.border,
                    error = colors.danger,
                    onError = colors.background
                )
            },
            typography = materialTypography(type),
            shapes = materialShapes(shapes),
            content = content
        )
    }
}
