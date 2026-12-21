package com.app.grader.domain.repository

import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.types.ThemeType
import kotlinx.coroutines.flow.StateFlow

interface AppConfigRepository {
    val themeTypeFlow: StateFlow<ThemeType>
    val colorPaletteFlow: StateFlow<AppColorPalette>

    fun getTypeTheme(): ThemeType
    fun setTypeTheme(themeType: ThemeType)

    fun getSelectedPaletteId(): String
    fun setSelectedPaletteId(paletteId: String)

    fun getCustomColorPalette(): AppColorPalette
    fun setCustomColorPalette(palette: AppColorPalette)

    fun getActiveColorPalette(): AppColorPalette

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
}
