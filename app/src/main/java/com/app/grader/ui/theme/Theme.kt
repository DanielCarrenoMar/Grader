package com.app.grader.ui.theme

import android.app.Activity
import android.os.Build
import android.view.Window
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.app.grader.domain.model.AppColorPalette

val LocalAppColorPalette = staticCompositionLocalOf { AppColorPalette.default() }

fun AppColorPalette.toLightColorScheme(): ColorScheme = lightColorScheme(
    primary = Color(primaryLight),
    secondary = Color(secondary400),
    background = Color(backgroundLight),
    inverseSurface = Color(backgroundLightInvert),
    surfaceVariant = Color(backgroundLightVar),
    onBackground = Color(neutral900),
    tertiary = Color(successLight),
    error = Color(error500),
    surface = Color(shadow50),
    onSurface = Color(neutral600),
)

fun AppColorPalette.toDarkColorScheme(): ColorScheme = darkColorScheme(
    primary = Color(primaryDark),
    secondary = Color(secondary200),
    background = Color(backgroundDark),
    inverseSurface = Color(backgroundDarkInvert),
    surfaceVariant = Color(backgroundDarkVar),
    onBackground = Color(shadow50),
    tertiary = Color(successDark),
    error = Color(error500),
    surface = Color(surfaceDark),
    onSurface = Color(neutral200),
)

val replyShapes = Shapes(

)

fun setStatusBarColor(window: Window, color: Int) {
    // Edge-to-edge (enableEdgeToEdge + targetSdk 35+): Scaffold/TopAppBar ya aplican
    // WindowInsets.statusBars. No aplicar padding manual en decorView: duplicaba el inset
    // y empujaba el header hacia abajo en modelos con status bar alta (notch/cutout grande).
    window.decorView.setOnApplyWindowInsetsListener(null)
    window.decorView.setBackgroundColor(color)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        // Solo pre-Android 15: en 15+ statusBarColor se ignora en edge-to-edge
        window.statusBarColor = color
    }
}

@Composable
fun NavigationGuideTheme(
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    palette: AppColorPalette = AppColorPalette.default(),
    content: @Composable () -> Unit
) {
    val colorScheme = remember(isDarkTheme, palette) {
        if (isDarkTheme) palette.toDarkColorScheme() else palette.toLightColorScheme()
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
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
