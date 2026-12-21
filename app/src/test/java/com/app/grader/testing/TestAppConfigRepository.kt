package com.app.grader.testing

import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.types.ThemeType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TestAppConfigRepository : AppConfigRepository {
    private var storedSelectedPaletteId: Int = AppColorPalette.DEFAULT_LIGHT_ID
    private val _selectedThemePaletteIdFlow = MutableStateFlow(storedSelectedPaletteId)
    override val selectedThemePaletteIdFlow: StateFlow<Int> = _selectedThemePaletteIdFlow.asStateFlow()

    @Suppress("DEPRECATION")
    private var storedThemeType: ThemeType = ThemeType.LIGHT

    private var storedLanguageTag: String = ""
    private var storedRoundFinalCourseAverage: Boolean = false
    private var storedSoundEffectsEnabled: Boolean = true
    private var storedDefaultTypeGradeId: Int = 3 // Base 20 (0-20)
    private var storedLaunchCount: Int = 0
    private var storedFirstLaunchTime: Long = 0L
    private var storedReviewAskedCount: Int = 0
    private var storedLastReviewAskedTime: Long = 0L
    private var storedReviewCompleted: Boolean = false

    override fun getSelectedThemePaletteId(): Int = storedSelectedPaletteId
    override fun setSelectedThemePaletteId(paletteId: Int) {
        storedSelectedPaletteId = paletteId
        _selectedThemePaletteIdFlow.value = paletteId
    }

    @Deprecated("Replaced by selectedThemePaletteId in Room (theme_palette). Deprecated in version 2.2.0.")
    override fun getTypeTheme(): ThemeType = storedThemeType

    @Deprecated("Replaced by selectedThemePaletteId in Room (theme_palette). Deprecated in version 2.2.0.")
    override fun setTypeTheme(themeType: ThemeType) {
        storedThemeType = themeType
    }

    override fun getLanguageTag(): String = storedLanguageTag
    override fun setLanguageTag(languageTag: String) {
        storedLanguageTag = languageTag
    }

    override fun isRoundFinalCourseAverage(): Boolean = storedRoundFinalCourseAverage
    override fun setRoundFinalCourseAverage(enabled: Boolean) {
        storedRoundFinalCourseAverage = enabled
    }

    override fun isSoundEffectsEnabled(): Boolean = storedSoundEffectsEnabled
    override fun setSoundEffectsEnabled(enabled: Boolean) {
        storedSoundEffectsEnabled = enabled
    }

    override fun getDefaultTypeGradeId(): Int = storedDefaultTypeGradeId
    override fun setDefaultTypeGradeId(id: Int) {
        storedDefaultTypeGradeId = id
    }

    override fun getLaunchCount(): Int = storedLaunchCount
    override fun setLaunchCount(count: Int) {
        storedLaunchCount = count
    }

    override fun getFirstLaunchTime(): Long = storedFirstLaunchTime

    override fun getReviewAskedCount(): Int = storedReviewAskedCount
    override fun setReviewAskedCount(count: Int) {
        storedReviewAskedCount = count
    }

    override fun getLastReviewAskedTime(): Long = storedLastReviewAskedTime
    override fun setLastReviewAskedTime(timeMills: Long) {
        storedLastReviewAskedTime = timeMills
    }

    override fun isReviewCompleted(): Boolean = storedReviewCompleted
    override fun setReviewCompleted(completed: Boolean) {
        storedReviewCompleted = completed
    }
}
