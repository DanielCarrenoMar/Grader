package com.app.grader.infrastructure.database

import androidx.sqlite.db.SupportSQLiteDatabase
import com.app.grader.domain.model.AppColorPalette

fun seedTypeGrade(db: SupportSQLiteDatabase) {
    db.execSQL("INSERT OR IGNORE INTO type_grade (id, title, max, min_to_pass, is_from_system, is_direct_percentage, active, sync_id, updated_at) VALUES (1, 'Base 7 (0-7)', 7, 4.0, 1, 0, 1, 'system:type_grade:1', 0)")
    db.execSQL("INSERT OR IGNORE INTO type_grade (id, title, max, min_to_pass, is_from_system, is_direct_percentage, active, sync_id, updated_at) VALUES (2, 'Base 10 (0-10)', 10, 4.0, 1, 0, 1, 'system:type_grade:2', 0)")
    db.execSQL("INSERT OR IGNORE INTO type_grade (id, title, max, min_to_pass, is_from_system, is_direct_percentage, active, sync_id, updated_at) VALUES (3, 'Base 20 (0-20)', 20, 9.5, 1, 0, 1, 'system:type_grade:3', 0)")
    db.execSQL("INSERT OR IGNORE INTO type_grade (id, title, max, min_to_pass, is_from_system, is_direct_percentage, active, sync_id, updated_at) VALUES (4, 'Base 100 (0-100)', 100, 50.0, 1, 0, 1, 'system:type_grade:4', 0)")
}

fun seedThemePalettes(db: SupportSQLiteDatabase) {
    val light = AppColorPalette.defaultLight()
    val dark = AppColorPalette.defaultDark()

    db.execSQL(
        """
        INSERT OR IGNORE INTO theme_palette (
            id, title, is_dark, is_from_system,
            primary_color, secondary_color, success_color, warning_color, error_color,
            background_color, surface_color, surface_variant_color, inverse_surface_color,
            on_background_color, on_surface_color, sync_id, updated_at
        ) VALUES (
            ?, ?, ?, ?,
            ?, ?, ?, ?, ?,
            ?, ?, ?, ?,
            ?, ?, ?, ?
        )
        """.trimIndent(),
        arrayOf<Any>(
            light.id, light.title, 0, 1,
            light.primaryColor, light.secondaryColor, light.successColor, light.warningColor, light.errorColor,
            light.backgroundColor, light.surfaceColor, light.surfaceVariantColor, light.inverseSurfaceColor,
            light.onBackgroundColor, light.onSurfaceColor, "system:theme_palette:${light.id}", 0L,
        ),
    )

    db.execSQL(
        """
        INSERT OR IGNORE INTO theme_palette (
            id, title, is_dark, is_from_system,
            primary_color, secondary_color, success_color, warning_color, error_color,
            background_color, surface_color, surface_variant_color, inverse_surface_color,
            on_background_color, on_surface_color, sync_id, updated_at
        ) VALUES (
            ?, ?, ?, ?,
            ?, ?, ?, ?, ?,
            ?, ?, ?, ?,
            ?, ?, ?, ?
        )
        """.trimIndent(),
        arrayOf<Any>(
            dark.id, dark.title, 1, 1,
            dark.primaryColor, dark.secondaryColor, dark.successColor, dark.warningColor, dark.errorColor,
            dark.backgroundColor, dark.surfaceColor, dark.surfaceVariantColor, dark.inverseSurfaceColor,
            dark.onBackgroundColor, dark.onSurfaceColor, "system:theme_palette:${dark.id}", 0L,
        ),
    )
}
