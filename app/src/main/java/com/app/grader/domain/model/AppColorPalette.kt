package com.app.grader.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class AppColorPalette(
    val id: Int = 0,
    val title: String = "",
    val isDark: Boolean = false,
    val isFromSystem: Boolean = false,
    val primaryColor: Long = 0xFF8B23CC,
    val secondaryColor: Long = 0xFF2750CC,
    val successColor: Long = 0xFF24AB3D,
    val warningColor: Long = 0xFFF2B705,
    val errorColor: Long = 0xFFF33E3E,
    val backgroundColor: Long = 0xFFE7EFFA,
    val surfaceColor: Long = 0xFFFFFFFF,
    val surfaceVariantColor: Long = 0xFFCED8F2,
    val inverseSurfaceColor: Long = 0xFFDFD7F5,
    val onBackgroundColor: Long = 0xFF17181C,
    val onSurfaceColor: Long = 0xFF5D5F6F,
) {
    fun getToken(key: ColorTokenKey): Long = when (key) {
        ColorTokenKey.PRIMARY -> primaryColor
        ColorTokenKey.SECONDARY -> secondaryColor
        ColorTokenKey.SUCCESS -> successColor
        ColorTokenKey.WARNING -> warningColor
        ColorTokenKey.ERROR -> errorColor
        ColorTokenKey.BACKGROUND -> backgroundColor
        ColorTokenKey.SURFACE -> surfaceColor
        ColorTokenKey.SURFACE_VARIANT -> surfaceVariantColor
        ColorTokenKey.INVERSE_SURFACE -> inverseSurfaceColor
        ColorTokenKey.ON_BACKGROUND -> onBackgroundColor
        ColorTokenKey.ON_SURFACE -> onSurfaceColor
    }

    fun withToken(key: ColorTokenKey, argb: Long): AppColorPalette = when (key) {
        ColorTokenKey.PRIMARY -> copy(primaryColor = argb)
        ColorTokenKey.SECONDARY -> copy(secondaryColor = argb)
        ColorTokenKey.SUCCESS -> copy(successColor = argb)
        ColorTokenKey.WARNING -> copy(warningColor = argb)
        ColorTokenKey.ERROR -> copy(errorColor = argb)
        ColorTokenKey.BACKGROUND -> copy(backgroundColor = argb)
        ColorTokenKey.SURFACE -> copy(surfaceColor = argb)
        ColorTokenKey.SURFACE_VARIANT -> copy(surfaceVariantColor = argb)
        ColorTokenKey.INVERSE_SURFACE -> copy(inverseSurfaceColor = argb)
        ColorTokenKey.ON_BACKGROUND -> copy(onBackgroundColor = argb)
        ColorTokenKey.ON_SURFACE -> copy(onSurfaceColor = argb)
    }

    companion object {
        const val DEFAULT_LIGHT_ID = 1
        const val DEFAULT_DARK_ID = 2

        fun defaultLight(): AppColorPalette = AppColorPalette(
            id = DEFAULT_LIGHT_ID,
            title = "Grader Claro",
            isDark = false,
            isFromSystem = true,
            primaryColor = 0xFF8B23CC,
            secondaryColor = 0xFF2750CC,
            successColor = 0xFF24AB3D,
            warningColor = 0xFFF2B705,
            errorColor = 0xFFF33E3E,
            backgroundColor = 0xFFE7EFFA,
            surfaceColor = 0xFFFFFFFF,
            surfaceVariantColor = 0xFFCED8F2,
            inverseSurfaceColor = 0xFFDFD7F5,
            onBackgroundColor = 0xFF17181C,
            onSurfaceColor = 0xFF5D5F6F,
        )

        fun defaultDark(): AppColorPalette = AppColorPalette(
            id = DEFAULT_DARK_ID,
            title = "Grader Oscuro",
            isDark = true,
            isFromSystem = true,
            primaryColor = 0xFFBB73E6,
            secondaryColor = 0xFF9FC3F9,
            successColor = 0xFF3AC922,
            warningColor = 0xFFF2B705,
            errorColor = 0xFFF33E3E,
            backgroundColor = 0xFF1B1B1D,
            surfaceColor = 0xFF222328,
            surfaceVariantColor = 0xFF2C2F38,
            inverseSurfaceColor = 0xFF38313D,
            onBackgroundColor = 0xFFFFFFFF,
            onSurfaceColor = 0xFFC7C8D1,
        )

        fun default(isDark: Boolean = false): AppColorPalette =
            if (isDark) defaultDark() else defaultLight()

        fun formatHex(argb: Long): String {
            val rgb = argb and 0xFFFFFFL
            return "#%06X".format(rgb)
        }

        fun parseHexOrNull(hex: String): Long? {
            val cleaned = hex.trim().removePrefix("#")
            if (cleaned.length != 6) return null
            val rgb = cleaned.toLongOrNull(16) ?: return null
            return 0xFF000000L or rgb
        }
    }
}

enum class ColorTokenGroup {
    BRAND,
    STATES,
    SURFACES,
    TEXT,
}

enum class ColorTokenKey(
    val tokenName: String,
    val group: ColorTokenGroup,
) {
    PRIMARY("Primary", ColorTokenGroup.BRAND),
    SECONDARY("Secondary", ColorTokenGroup.BRAND),

    SUCCESS("Success", ColorTokenGroup.STATES),
    WARNING("Warning", ColorTokenGroup.STATES),
    ERROR("Error", ColorTokenGroup.STATES),

    BACKGROUND("Background", ColorTokenGroup.SURFACES),
    SURFACE("Surface", ColorTokenGroup.SURFACES),
    SURFACE_VARIANT("SurfaceVariant", ColorTokenGroup.SURFACES),
    INVERSE_SURFACE("InverseSurface", ColorTokenGroup.SURFACES),

    ON_BACKGROUND("OnBackground", ColorTokenGroup.TEXT),
    ON_SURFACE("OnSurface", ColorTokenGroup.TEXT),
}
