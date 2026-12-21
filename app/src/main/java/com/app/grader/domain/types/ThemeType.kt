package com.app.grader.domain.types

enum class ThemeType {
    LIGHT,
    DARK,
    @Deprecated(
        message = "Deprecated since v2.2.0: Replaced by per-palette isDark attribute stored in Room (theme_palette).",
    )
    SYSTEM_DEFAULT
}
