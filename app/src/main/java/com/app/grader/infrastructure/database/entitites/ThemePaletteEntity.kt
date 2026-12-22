package com.app.grader.infrastructure.database.entitites

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.app.grader.domain.model.AppColorPalette
import java.util.UUID

@Entity(
    tableName = "theme_palette",
    indices = [Index(value = ["sync_id"], unique = true)],
)
data class ThemePaletteEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Int = 0,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "is_dark") val isDark: Boolean,
    @ColumnInfo(name = "is_from_system") val isFromSystem: Boolean,
    @ColumnInfo(name = "primary_color") val primaryColor: Long,
    @ColumnInfo(name = "secondary_color") val secondaryColor: Long,
    @ColumnInfo(name = "success_color") val successColor: Long,
    @ColumnInfo(name = "warning_color") val warningColor: Long,
    @ColumnInfo(name = "error_color") val errorColor: Long,
    @ColumnInfo(name = "background_color") val backgroundColor: Long,
    @ColumnInfo(name = "surface_color") val surfaceColor: Long,
    @ColumnInfo(name = "surface_variant_color") val surfaceVariantColor: Long,
    @ColumnInfo(name = "inverse_surface_color") val inverseSurfaceColor: Long,
    @ColumnInfo(name = "on_background_color") val onBackgroundColor: Long,
    @ColumnInfo(name = "on_surface_color") val onSurfaceColor: Long,
    @ColumnInfo(name = "sync_id") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0L,
)

fun ThemePaletteEntity.toModel(): AppColorPalette = AppColorPalette(
    id = id,
    title = title,
    isDark = isDark,
    isFromSystem = isFromSystem,
    primaryColor = primaryColor,
    secondaryColor = secondaryColor,
    successColor = successColor,
    warningColor = warningColor,
    errorColor = errorColor,
    backgroundColor = backgroundColor,
    surfaceColor = surfaceColor,
    surfaceVariantColor = surfaceVariantColor,
    inverseSurfaceColor = inverseSurfaceColor,
    onBackgroundColor = onBackgroundColor,
    onSurfaceColor = onSurfaceColor,
)

fun AppColorPalette.toEntity(): ThemePaletteEntity = ThemePaletteEntity(
    id = id,
    title = title,
    isDark = isDark,
    isFromSystem = isFromSystem,
    primaryColor = primaryColor,
    secondaryColor = secondaryColor,
    successColor = successColor,
    warningColor = warningColor,
    errorColor = errorColor,
    backgroundColor = backgroundColor,
    surfaceColor = surfaceColor,
    surfaceVariantColor = surfaceVariantColor,
    inverseSurfaceColor = inverseSurfaceColor,
    onBackgroundColor = onBackgroundColor,
    onSurfaceColor = onSurfaceColor,
)
