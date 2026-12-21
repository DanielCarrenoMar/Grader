package com.app.grader.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class AppColorPalette(
    val neutral50: Long = 0xFFF1F1F3,
    val neutral100: Long = 0xFFC7C8D1,
    val neutral200: Long = 0xFFC7C8D1,
    val neutral600: Long = 0xFF5D5F6F,
    val neutral900: Long = 0xFF17181C,

    val primaryDark: Long = 0xFFBB73E6,
    val primaryLight: Long = 0xFF8B23CC,

    val secondary200: Long = 0xFF9FC3F9,
    val secondary400: Long = 0xFF2750CC,

    val successLight: Long = 0xFF24AB3D,
    val successDark: Long = 0xFF3AC922,
    val warning: Long = 0xFFF2B705,
    val error500: Long = 0xFFF33E3E,

    val shadow50: Long = 0xFFFFFFFF,
    val shadow100: Long = 0xFF000000,

    val surfaceDark: Long = 0xFF222328,

    val backgroundLight: Long = 0xFFE7EFFA,
    val backgroundLightVar: Long = 0xFFCED8F2,
    val backgroundLightInvert: Long = 0xFFDFD7F5,

    val backgroundDark: Long = 0xFF1B1B1D,
    val backgroundDarkVar: Long = 0xFF2C2F38,
    val backgroundDarkInvert: Long = 0xFF38313D,
) {
    fun getToken(key: ColorTokenKey): Long = when (key) {
        ColorTokenKey.NEUTRAL_50 -> neutral50
        ColorTokenKey.NEUTRAL_100 -> neutral100
        ColorTokenKey.NEUTRAL_200 -> neutral200
        ColorTokenKey.NEUTRAL_600 -> neutral600
        ColorTokenKey.NEUTRAL_900 -> neutral900
        ColorTokenKey.PRIMARY_LIGHT -> primaryLight
        ColorTokenKey.PRIMARY_DARK -> primaryDark
        ColorTokenKey.SECONDARY_200 -> secondary200
        ColorTokenKey.SECONDARY_400 -> secondary400
        ColorTokenKey.SUCCESS_LIGHT -> successLight
        ColorTokenKey.SUCCESS_DARK -> successDark
        ColorTokenKey.WARNING -> warning
        ColorTokenKey.ERROR_500 -> error500
        ColorTokenKey.SHADOW_50 -> shadow50
        ColorTokenKey.SHADOW_100 -> shadow100
        ColorTokenKey.SURFACE_DARK -> surfaceDark
        ColorTokenKey.BACKGROUND_LIGHT -> backgroundLight
        ColorTokenKey.BACKGROUND_LIGHT_VAR -> backgroundLightVar
        ColorTokenKey.BACKGROUND_LIGHT_INVERT -> backgroundLightInvert
        ColorTokenKey.BACKGROUND_DARK -> backgroundDark
        ColorTokenKey.BACKGROUND_DARK_VAR -> backgroundDarkVar
        ColorTokenKey.BACKGROUND_DARK_INVERT -> backgroundDarkInvert
    }

    fun withToken(key: ColorTokenKey, argb: Long): AppColorPalette = when (key) {
        ColorTokenKey.NEUTRAL_50 -> copy(neutral50 = argb)
        ColorTokenKey.NEUTRAL_100 -> copy(neutral100 = argb)
        ColorTokenKey.NEUTRAL_200 -> copy(neutral200 = argb)
        ColorTokenKey.NEUTRAL_600 -> copy(neutral600 = argb)
        ColorTokenKey.NEUTRAL_900 -> copy(neutral900 = argb)
        ColorTokenKey.PRIMARY_LIGHT -> copy(primaryLight = argb)
        ColorTokenKey.PRIMARY_DARK -> copy(primaryDark = argb)
        ColorTokenKey.SECONDARY_200 -> copy(secondary200 = argb)
        ColorTokenKey.SECONDARY_400 -> copy(secondary400 = argb)
        ColorTokenKey.SUCCESS_LIGHT -> copy(successLight = argb)
        ColorTokenKey.SUCCESS_DARK -> copy(successDark = argb)
        ColorTokenKey.WARNING -> copy(warning = argb)
        ColorTokenKey.ERROR_500 -> copy(error500 = argb)
        ColorTokenKey.SHADOW_50 -> copy(shadow50 = argb)
        ColorTokenKey.SHADOW_100 -> copy(shadow100 = argb)
        ColorTokenKey.SURFACE_DARK -> copy(surfaceDark = argb)
        ColorTokenKey.BACKGROUND_LIGHT -> copy(backgroundLight = argb)
        ColorTokenKey.BACKGROUND_LIGHT_VAR -> copy(backgroundLightVar = argb)
        ColorTokenKey.BACKGROUND_LIGHT_INVERT -> copy(backgroundLightInvert = argb)
        ColorTokenKey.BACKGROUND_DARK -> copy(backgroundDark = argb)
        ColorTokenKey.BACKGROUND_DARK_VAR -> copy(backgroundDarkVar = argb)
        ColorTokenKey.BACKGROUND_DARK_INVERT -> copy(backgroundDarkInvert = argb)
    }

    companion object {
        fun default(): AppColorPalette = AppColorPalette()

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
    LIGHT_BACKGROUNDS,
    DARK_BACKGROUNDS,
    SURFACES_AND_SHADOWS,
    NEUTRALS,
}

enum class ColorTokenKey(
    val tokenName: String,
    val group: ColorTokenGroup,
) {
    PRIMARY_LIGHT("PrimaryLight", ColorTokenGroup.BRAND),
    PRIMARY_DARK("PrimaryDark", ColorTokenGroup.BRAND),
    SECONDARY_400("Secondary400", ColorTokenGroup.BRAND),
    SECONDARY_200("Secondary200", ColorTokenGroup.BRAND),

    SUCCESS_LIGHT("SuccessLight", ColorTokenGroup.STATES),
    SUCCESS_DARK("SuccessDark", ColorTokenGroup.STATES),
    WARNING("Warning", ColorTokenGroup.STATES),
    ERROR_500("Error500", ColorTokenGroup.STATES),

    BACKGROUND_LIGHT("BackgroundLight", ColorTokenGroup.LIGHT_BACKGROUNDS),
    BACKGROUND_LIGHT_VAR("BackgroundLightVar", ColorTokenGroup.LIGHT_BACKGROUNDS),
    BACKGROUND_LIGHT_INVERT("BackgroundLightInvert", ColorTokenGroup.LIGHT_BACKGROUNDS),

    BACKGROUND_DARK("BackgroundDark", ColorTokenGroup.DARK_BACKGROUNDS),
    BACKGROUND_DARK_VAR("BackgroundDarkVar", ColorTokenGroup.DARK_BACKGROUNDS),
    BACKGROUND_DARK_INVERT("BackgroundDarkInvert", ColorTokenGroup.DARK_BACKGROUNDS),

    SHADOW_50("Shadow50", ColorTokenGroup.SURFACES_AND_SHADOWS),
    SHADOW_100("Shadow100", ColorTokenGroup.SURFACES_AND_SHADOWS),
    SURFACE_DARK("SurfaceDark", ColorTokenGroup.SURFACES_AND_SHADOWS),

    NEUTRAL_50("Neutral50", ColorTokenGroup.NEUTRALS),
    NEUTRAL_100("Neutral100", ColorTokenGroup.NEUTRALS),
    NEUTRAL_200("Neutral200", ColorTokenGroup.NEUTRALS),
    NEUTRAL_600("Neutral600", ColorTokenGroup.NEUTRALS),
    NEUTRAL_900("Neutral900", ColorTokenGroup.NEUTRALS),
}

enum class PalettePreset(
    val id: String,
    val palette: AppColorPalette,
) {
    DEFAULT(
        id = "DEFAULT",
        palette = AppColorPalette.default(),
    ),
    OCEAN(
        id = "OCEAN",
        palette = AppColorPalette(
            neutral50 = 0xFFF0F5F9,
            neutral100 = 0xFFB8C7D6,
            neutral200 = 0xFFC5D4E2,
            neutral600 = 0xFF4C6073,
            neutral900 = 0xFF10202E,
            primaryLight = 0xFF0077B6,
            primaryDark = 0xFF48CAE4,
            secondary400 = 0xFF023E8A,
            secondary200 = 0xFF90E0EF,
            successLight = 0xFF1B9E68,
            successDark = 0xFF34D399,
            warning = 0xFFF59E0B,
            error500 = 0xFFE63946,
            shadow50 = 0xFFFFFFFF,
            shadow100 = 0xFF000000,
            surfaceDark = 0xFF182430,
            backgroundLight = 0xFFE6F4FA,
            backgroundLightVar = 0xFFCCE6F4,
            backgroundLightInvert = 0xFFD2ECF5,
            backgroundDark = 0xFF0F1922,
            backgroundDarkVar = 0xFF1D2E3E,
            backgroundDarkInvert = 0xFF1F3545,
        ),
    ),
    FOREST(
        id = "FOREST",
        palette = AppColorPalette(
            neutral50 = 0xFFF2F6F3,
            neutral100 = 0xFFBECBC1,
            neutral200 = 0xFFC7D3CA,
            neutral600 = 0xFF4F6255,
            neutral900 = 0xFF152018,
            primaryLight = 0xFF2D6A4F,
            primaryDark = 0xFF74C69D,
            secondary400 = 0xFF40916C,
            secondary200 = 0xFF95D5B2,
            successLight = 0xFF24AB3D,
            successDark = 0xFF4ADE80,
            warning = 0xFFE9A820,
            error500 = 0xFFD94343,
            shadow50 = 0xFFFFFFFF,
            shadow100 = 0xFF000000,
            surfaceDark = 0xFF1C2620,
            backgroundLight = 0xFFEAF5EE,
            backgroundLightVar = 0xFFD3E9DB,
            backgroundLightInvert = 0xFFD8EFE2,
            backgroundDark = 0xFF121A15,
            backgroundDarkVar = 0xFF223027,
            backgroundDarkInvert = 0xFF24382C,
        ),
    ),
    SUNSET(
        id = "SUNSET",
        palette = AppColorPalette(
            neutral50 = 0xFFFAF4F0,
            neutral100 = 0xFFD6C5BB,
            neutral200 = 0xFFDDD0C7,
            neutral600 = 0xFF6E5A50,
            neutral900 = 0xFF231814,
            primaryLight = 0xFFD94F30,
            primaryDark = 0xFFFF8C69,
            secondary400 = 0xFFB85D19,
            secondary200 = 0xFFFFBA82,
            successLight = 0xFF289E50,
            successDark = 0xFF4CD97B,
            warning = 0xFFF0AD00,
            error500 = 0xFFE03131,
            shadow50 = 0xFFFFFFFF,
            shadow100 = 0xFF000000,
            surfaceDark = 0xFF281F1D,
            backgroundLight = 0xFFFCF0E8,
            backgroundLightVar = 0xFFF5DDCB,
            backgroundLightInvert = 0xFFF7E1D7,
            backgroundDark = 0xFF1C1614,
            backgroundDarkVar = 0xFF332622,
            backgroundDarkInvert = 0xFF3E2924,
        ),
    ),
    ROSE(
        id = "ROSE",
        palette = AppColorPalette(
            neutral50 = 0xFFFAF2F6,
            neutral100 = 0xFFD5C1CB,
            neutral200 = 0xFFDECBD4,
            neutral600 = 0xFF6B5562,
            neutral900 = 0xFF21151C,
            primaryLight = 0xFFC2185B,
            primaryDark = 0xFFF472B6,
            secondary400 = 0xFF7B2CBF,
            secondary200 = 0xFFD8B4FE,
            successLight = 0xFF22A06B,
            successDark = 0xFF4ADE80,
            warning = 0xFFF2B705,
            error500 = 0xFFE11D48,
            shadow50 = 0xFFFFFFFF,
            shadow100 = 0xFF000000,
            surfaceDark = 0xFF271D23,
            backgroundLight = 0xFFFBEBF2,
            backgroundLightVar = 0xFFF2D5E3,
            backgroundLightInvert = 0xFFEDD8F0,
            backgroundDark = 0xFF1A1317,
            backgroundDarkVar = 0xFF31222B,
            backgroundDarkInvert = 0xFF3B2434,
        ),
    ),
    MONOCHROME(
        id = "MONOCHROME",
        palette = AppColorPalette(
            neutral50 = 0xFFF4F4F5,
            neutral100 = 0xFFC7C7CC,
            neutral200 = 0xFFD1D1D6,
            neutral600 = 0xFF52525B,
            neutral900 = 0xFF18181B,
            primaryLight = 0xFF27272A,
            primaryDark = 0xFFE4E4E7,
            secondary400 = 0xFF52525B,
            secondary200 = 0xFFA1A1AA,
            successLight = 0xFF24AB3D,
            successDark = 0xFF3AC922,
            warning = 0xFFF2B705,
            error500 = 0xFFE53935,
            shadow50 = 0xFFFFFFFF,
            shadow100 = 0xFF000000,
            surfaceDark = 0xFF202024,
            backgroundLight = 0xFFEEEEF0,
            backgroundLightVar = 0xFFDFDFE4,
            backgroundLightInvert = 0xFFE5E5EA,
            backgroundDark = 0xFF141416,
            backgroundDarkVar = 0xFF27272B,
            backgroundDarkInvert = 0xFF2F2F35,
        ),
    );

    companion object {
        const val CUSTOM_ID = "CUSTOM"

        fun fromId(id: String): PalettePreset? = entries.firstOrNull { it.id == id }
    }
}
