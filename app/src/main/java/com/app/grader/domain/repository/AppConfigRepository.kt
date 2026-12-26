package com.app.grader.domain.repository

import com.app.grader.domain.types.ThemeType
import kotlinx.coroutines.flow.StateFlow

interface AppConfigRepository {
    val selectedThemePaletteIdFlow: StateFlow<Int>

    fun getSelectedThemePaletteId(): Int
    fun setSelectedThemePaletteId(paletteId: Int)

    /**
     * Deprecado desde la versión 2.2.0: el modo claro/oscuro ahora es un atributo (`isDark`)
     * de cada paleta almacenada en la base de datos Room (`theme_palette`).
     * Usa [getSelectedThemePaletteId] y [setSelectedThemePaletteId] en su lugar.
     */
    @Deprecated("Replaced by selectedThemePaletteId in Room (theme_palette). Deprecated in version 2.2.0.")
    fun getTypeTheme(): ThemeType

    /**
     * Deprecado desde la versión 2.2.0: el modo claro/oscuro ahora es un atributo (`isDark`)
     * de cada paleta almacenada en la base de datos Room (`theme_palette`).
     * Usa [getSelectedThemePaletteId] y [setSelectedThemePaletteId] en su lugar.
     */
    @Deprecated("Replaced by selectedThemePaletteId in Room (theme_palette). Deprecated in version 2.2.0.")
    fun setTypeTheme(themeType: ThemeType)

    fun getLanguageTag(): String
    fun setLanguageTag(languageTag: String)

    fun isRoundFinalCourseAverage(): Boolean
    fun setRoundFinalCourseAverage(enabled: Boolean)

    fun isSoundEffectsEnabled(): Boolean
    fun setSoundEffectsEnabled(enabled: Boolean)

    fun getDefaultTypeGradeId(): Int
    fun setDefaultTypeGradeId(id: Int)

    fun getLaunchCount(): Int
    fun setLaunchCount(count: Int)
    fun getFirstLaunchTime(): Long

    fun getReviewAskedCount(): Int
    fun setReviewAskedCount(count: Int)
    fun getLastReviewAskedTime(): Long
    fun setLastReviewAskedTime(timeMills: Long)

    fun isReviewCompleted(): Boolean
    fun setReviewCompleted(completed: Boolean)

    fun applyBackupPreferences(
        selectedThemePaletteId: Int,
        languageTag: String,
        roundFinalCourseAverage: Boolean,
        soundEffectsEnabled: Boolean,
        defaultTypeGradeId: Int,
    ) {
        setSelectedThemePaletteId(selectedThemePaletteId)
        setLanguageTag(languageTag)
        setRoundFinalCourseAverage(roundFinalCourseAverage)
        setSoundEffectsEnabled(soundEffectsEnabled)
        setDefaultTypeGradeId(defaultTypeGradeId)
    }
}
