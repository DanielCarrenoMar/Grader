package com.app.grader.infrastructure.appConfig

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.model.PalettePreset
import com.app.grader.domain.types.TypeGrade
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.types.ThemeType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import javax.inject.Inject

object AppConfig {
    const val PREFS_NAME = "app_config"
    const val ROUND_AVERAGE_ENABLE = "roundAverageEnable"
    const val SOUND_EFFECTS_ENABLED = "soundEffectsEnabled"
    const val TYPE_THEME = "typeTheme"
    const val SELECTED_PALETTE_ID = "selectedPaletteId"
    const val CUSTOM_COLOR_PALETTE = "customColorPalette"
    const val LANGUAGE_TAG = "languageTag"
    const val TYPE_GRADE = "typeGrade"
    const val DEFAULT_TYPE_GRADE_ID = "defaultTypeGradeId"
    const val LAUNCH_COUNT = "launchCount"
    const val FIRST_LAUNCH_TIME = "firstLaunchTime"
    const val REVIEW_ASKED_COUNT = "reviewAskedCount"
    const val LAST_REVIEW_ASKED_TIME = "lastReviewAskedTime"
    const val REVIEW_COMPLETED = "reviewCompleted"
}

class SharedPreferencesAppConfigRepository @Inject constructor(
    @ApplicationContext private val context: Context
) : AppConfigRepository {
    private val json = Json { ignoreUnknownKeys = true }

    private val sharedPreferences: SharedPreferences by lazy {
        context.getSharedPreferences(AppConfig.PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _themeTypeFlow: MutableStateFlow<ThemeType> by lazy {
        MutableStateFlow(getTypeTheme())
    }
    override val themeTypeFlow: StateFlow<ThemeType>
        get() = _themeTypeFlow.asStateFlow()

    private val _colorPaletteFlow: MutableStateFlow<AppColorPalette> by lazy {
        MutableStateFlow(getActiveColorPalette())
    }
    override val colorPaletteFlow: StateFlow<AppColorPalette>
        get() = _colorPaletteFlow.asStateFlow()

    override fun isRoundFinalCourseAverage(): Boolean {
        return sharedPreferences.getBoolean(AppConfig.ROUND_AVERAGE_ENABLE, false)
    }
    override fun setRoundFinalCourseAverage(enabled: Boolean) {
        sharedPreferences.edit { putBoolean(AppConfig.ROUND_AVERAGE_ENABLE, enabled) }
    }

    override fun isSoundEffectsEnabled(): Boolean {
        return sharedPreferences.getBoolean(AppConfig.SOUND_EFFECTS_ENABLED, true)
    }

    override fun setSoundEffectsEnabled(enabled: Boolean) {
        sharedPreferences.edit { putBoolean(AppConfig.SOUND_EFFECTS_ENABLED, enabled) }
    }

    override fun getTypeTheme(): ThemeType {
        return ThemeType.valueOf(
            sharedPreferences.getString(AppConfig.TYPE_THEME, ThemeType.SYSTEM_DEFAULT.name)!!
        )
    }
    override fun setTypeTheme(themeType: ThemeType) {
        sharedPreferences.edit { putString(AppConfig.TYPE_THEME, themeType.name) }
        _themeTypeFlow.value = themeType
    }

    override fun getSelectedPaletteId(): String {
        return sharedPreferences.getString(AppConfig.SELECTED_PALETTE_ID, PalettePreset.DEFAULT.id)
            ?: PalettePreset.DEFAULT.id
    }

    override fun setSelectedPaletteId(paletteId: String) {
        sharedPreferences.edit { putString(AppConfig.SELECTED_PALETTE_ID, paletteId) }
        _colorPaletteFlow.value = getActiveColorPalette()
    }

    override fun getCustomColorPalette(): AppColorPalette {
        val raw = sharedPreferences.getString(AppConfig.CUSTOM_COLOR_PALETTE, null)
            ?: return AppColorPalette.default()
        return runCatching { json.decodeFromString<AppColorPalette>(raw) }
            .getOrDefault(AppColorPalette.default())
    }

    override fun setCustomColorPalette(palette: AppColorPalette) {
        val encoded = json.encodeToString(AppColorPalette.serializer(), palette)
        sharedPreferences.edit { putString(AppConfig.CUSTOM_COLOR_PALETTE, encoded) }
        if (getSelectedPaletteId() == PalettePreset.CUSTOM_ID) {
            _colorPaletteFlow.value = palette
        }
    }

    override fun getActiveColorPalette(): AppColorPalette {
        val selectedId = getSelectedPaletteId()
        if (selectedId == PalettePreset.CUSTOM_ID) {
            return getCustomColorPalette()
        }
        return PalettePreset.fromId(selectedId)?.palette ?: AppColorPalette.default()
    }

    override fun getLanguageTag(): String {
        return sharedPreferences.getString(AppConfig.LANGUAGE_TAG, "") ?: ""
    }

    override fun setLanguageTag(languageTag: String) {
        sharedPreferences.edit { putString(AppConfig.LANGUAGE_TAG, languageTag) }
    }

    override fun getDefaultTypeGradeId(): Int {
        return sharedPreferences.getInt(
            AppConfig.DEFAULT_TYPE_GRADE_ID,
            3 // id de base 20, de las opciones predefinidas.
        )
    }

    override fun setDefaultTypeGradeId(id: Int) {
        sharedPreferences.edit { putInt(AppConfig.DEFAULT_TYPE_GRADE_ID, id) }
    }

    @Deprecated("Use getDefaultTypeGradeId() for course defaults. Deprecated in version 2.0.2")
    fun getTypeGrade(): TypeGrade {
        return TypeGrade.valueOf(
            sharedPreferences.getString(AppConfig.TYPE_GRADE, TypeGrade.NUMERIC_20.name)!!
        )
    }

    @Deprecated("Use setDefaultTypeGradeId() for course defaults. Deprecated in version 2.0.2")
    fun setTypeGrade(typeGrade: TypeGrade) {
        sharedPreferences.edit { putString(AppConfig.TYPE_GRADE, typeGrade.name) }
    }

    override fun getLaunchCount(): Int = sharedPreferences.getInt(AppConfig.LAUNCH_COUNT, 0)
    override fun setLaunchCount(count: Int) {
        sharedPreferences.edit { putInt(AppConfig.LAUNCH_COUNT, count) }
    }

    override fun getFirstLaunchTime(): Long {
        if (!sharedPreferences.contains(AppConfig.FIRST_LAUNCH_TIME)) {
            val now = System.currentTimeMillis()
            sharedPreferences.edit { putLong(AppConfig.FIRST_LAUNCH_TIME, now) }
            return now
        }
        return sharedPreferences.getLong(AppConfig.FIRST_LAUNCH_TIME, System.currentTimeMillis())
    }

    override fun getReviewAskedCount(): Int = sharedPreferences.getInt(AppConfig.REVIEW_ASKED_COUNT, 0)
    override fun setReviewAskedCount(count: Int) {
        sharedPreferences.edit { putInt(AppConfig.REVIEW_ASKED_COUNT, count) }
    }

    override fun getLastReviewAskedTime(): Long = sharedPreferences.getLong(AppConfig.LAST_REVIEW_ASKED_TIME, 0L)
    override fun setLastReviewAskedTime(timeMills: Long) {
        sharedPreferences.edit { putLong(AppConfig.LAST_REVIEW_ASKED_TIME, timeMills) }
    }

    override fun isReviewCompleted(): Boolean = sharedPreferences.getBoolean(AppConfig.REVIEW_COMPLETED, false)
    override fun setReviewCompleted(completed: Boolean) {
        sharedPreferences.edit { putBoolean(AppConfig.REVIEW_COMPLETED, completed) }
    }
}
