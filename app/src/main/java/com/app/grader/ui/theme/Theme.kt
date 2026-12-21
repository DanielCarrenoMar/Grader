package com.app.grader.ui.theme

import android.app.Activity
import android.os.Build
import android.view.Window
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.app.grader.domain.model.AppColorPalette

val LocalAppColorPalette = staticCompositionLocalOf { AppColorPalette.defaultLight() }

fun AppColorPalette.toColorScheme(): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = Color(primaryColor),
        secondary = Color(secondaryColor),
        tertiary = Color(successColor),
        error = Color(errorColor),
        background = Color(backgroundColor),
        surface = Color(surfaceColor),
        surfaceVariant = Color(surfaceVariantColor),
        inverseSurface = Color(inverseSurfaceColor),
        onBackground = Color(onBackgroundColor),
        onSurface = Color(onSurfaceColor),
    )
} else {
    lightColorScheme(
        primary = Color(primaryColor),
        secondary = Color(secondaryColor),
        tertiary = Color(successColor),
        error = Color(errorColor),
        background = Color(backgroundColor),
        surface = Color(surfaceColor),
        surfaceVariant = Color(surfaceVariantColor),
        inverseSurface = Color(inverseSurfaceColor),
        onBackground = Color(onBackgroundColor),
        onSurface = Color(onSurfaceColor),
    )
}

val replyShapes = Shapes()

fun setStatusBarColor(window: Window, color: Int) {
    window.decorView.setOnApplyWindowInsetsListener(null)
    window.decorView.setBackgroundColor(color)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        window.statusBarColor = color
    }
}

@Composable
fun NavigationGuideTheme(
    palette: AppColorPalette = AppColorPalette.defaultLight(),
    content: @Composable () -> Unit
) {
    val isDarkTheme = palette.isDark
    val colorScheme = remember(palette) {
        palette.toColorScheme()
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(view, isDarkTheme, colorScheme.background) {
            val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
            setStatusBarColor(window, colorScheme.background.toArgb())
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDarkTheme
        }
    }

    CompositionLocalProvider(LocalAppColorPalette provides palette) {
        MaterialTheme(
            shapes = replyShapes,
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
