package com.app.grader.infrastructure.appConfig

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import androidx.core.content.edit
import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.types.ThemeType
import com.app.grader.domain.types.TypeGrade
import com.app.grader.infrastructure.sync.DriveSyncScheduler
import com.app.grader.infrastructure.sync.SyncMetadataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

object AppConfig {
    const val PREFS_NAME = "app_config"
    const val ROUND_AVERAGE_ENABLE = "roundAverageEnable"
    const val SOUND_EFFECTS_ENABLED = "soundEffectsEnabled"
    const val SELECTED_THEME_PALETTE_ID = "selectedThemePaletteId"

    /**
     * Deprecado desde la versión 2.2.0: se reemplazó por [SELECTED_THEME_PALETTE_ID],
     * ya que el modo claro/oscuro ahora pertenece a cada paleta en Room (`theme_palette.is_dark`).
     * Se conserva solo para migrar usuarios que ya tenían una preferencia guardada.
     */
    @Deprecated("Replaced by SELECTED_THEME_PALETTE_ID (Room theme_palette). Deprecated in version 2.2.0.")
    const val TYPE_THEME = "typeTheme"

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
    @ApplicationContext private val context: Context,
    private val syncMetadataStore: SyncMetadataStore?,
    private val driveSyncScheduler: DriveSyncScheduler?,
) : AppConfigRepository {

    constructor(context: Context) : this(context, null, null)

    private fun markPreferencesChanged() {
        syncMetadataStore?.setPreferencesUpdatedAt(System.currentTimeMillis())
        if (syncMetadataStore?.isDriveConnected() == true &&
            syncMetadataStore.isDriveSyncEnabled() &&
            syncMetadataStore.isDriveAutoSyncEnabled()
        ) {
            driveSyncScheduler?.scheduleDebouncedSync()
        }
    }

    private val sharedPreferences: SharedPreferences by lazy {
        context.getSharedPreferences(AppConfig.PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _selectedThemePaletteIdFlow: MutableStateFlow<Int> by lazy {
        MutableStateFlow(getSelectedThemePaletteId())
    }
    override val selectedThemePaletteIdFlow: StateFlow<Int>
        get() = _selectedThemePaletteIdFlow.asStateFlow()

    override fun isRoundFinalCourseAverage(): Boolean {
        return sharedPreferences.getBoolean(AppConfig.ROUND_AVERAGE_ENABLE, false)
    }

    override fun setRoundFinalCourseAverage(enabled: Boolean) {
        val changed = !sharedPreferences.contains(AppConfig.ROUND_AVERAGE_ENABLE) ||
            sharedPreferences.getBoolean(AppConfig.ROUND_AVERAGE_ENABLE, false) != enabled
        sharedPreferences.edit { putBoolean(AppConfig.ROUND_AVERAGE_ENABLE, enabled) }
        if (changed) markPreferencesChanged()
    }

    override fun isSoundEffectsEnabled(): Boolean {
        return sharedPreferences.getBoolean(AppConfig.SOUND_EFFECTS_ENABLED, true)
    }

    override fun setSoundEffectsEnabled(enabled: Boolean) {
        val changed = !sharedPreferences.contains(AppConfig.SOUND_EFFECTS_ENABLED) ||
            sharedPreferences.getBoolean(AppConfig.SOUND_EFFECTS_ENABLED, true) != enabled
        sharedPreferences.edit { putBoolean(AppConfig.SOUND_EFFECTS_ENABLED, enabled) }
        if (changed) markPreferencesChanged()
    }

    override fun getSelectedThemePaletteId(): Int {
        if (sharedPreferences.contains(AppConfig.SELECTED_THEME_PALETTE_ID)) {
            return sharedPreferences.getInt(
                AppConfig.SELECTED_THEME_PALETTE_ID,
                defaultSystemPaletteId(),
            )
        }
        val migratedId = migrateLegacyThemeTypeToPaletteId()
        sharedPreferences.edit { putInt(AppConfig.SELECTED_THEME_PALETTE_ID, migratedId) }
        return migratedId
    }

    override fun setSelectedThemePaletteId(paletteId: Int) {
        val changed = !sharedPreferences.contains(AppConfig.SELECTED_THEME_PALETTE_ID) ||
            sharedPreferences.getInt(AppConfig.SELECTED_THEME_PALETTE_ID, defaultSystemPaletteId()) != paletteId
        sharedPreferences.edit { putInt(AppConfig.SELECTED_THEME_PALETTE_ID, paletteId) }
        _selectedThemePaletteIdFlow.value = paletteId
        if (changed) markPreferencesChanged()
    }

    private fun defaultSystemPaletteId(): Int {
        val isNightMode = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        return if (isNightMode) AppColorPalette.DEFAULT_DARK_ID else AppColorPalette.DEFAULT_LIGHT_ID
    }

    @Suppress("DEPRECATION")
    private fun migrateLegacyThemeTypeToPaletteId(): Int {
        val legacyRaw = sharedPreferences.getString(AppConfig.TYPE_THEME, null)
            ?: return defaultSystemPaletteId()
        val legacyType = runCatching { ThemeType.valueOf(legacyRaw) }.getOrNull()
        return when (legacyType) {
            ThemeType.LIGHT -> AppColorPalette.DEFAULT_LIGHT_ID
            ThemeType.DARK -> AppColorPalette.DEFAULT_DARK_ID
            ThemeType.SYSTEM_DEFAULT, null -> defaultSystemPaletteId()
        }
    }

    /**
     * Deprecado desde la versión 2.2.0: el tema claro/oscuro dejó de almacenarse como
     * una preferencia independiente en SharedPreferences (`typeTheme`) porque se eliminó
     * el selector de tema y cada paleta en Room (`theme_palette`) define su propio atributo
     * `isDark`. Se mantiene únicamente para compatibilidad y migración de usuarios existentes.
     */
    @Suppress("DEPRECATION")
    @Deprecated("Use getSelectedThemePaletteId() instead. Deprecated in version 2.2.0.")
    override fun getTypeTheme(): ThemeType {
        val raw = sharedPreferences.getString(AppConfig.TYPE_THEME, null)
            ?: return if (defaultSystemPaletteId() == AppColorPalette.DEFAULT_DARK_ID) {
                ThemeType.DARK
            } else {
                ThemeType.LIGHT
            }
        return runCatching { ThemeType.valueOf(raw) }.getOrDefault(ThemeType.LIGHT)
    }

    /**
     * Deprecado desde la versión 2.2.0: el tema claro/oscuro dejó de almacenarse como
     * una preferencia independiente en SharedPreferences (`typeTheme`) porque se eliminó
     * el selector de tema y cada paleta en Room (`theme_palette`) define su propio atributo
     * `isDark`. Se mantiene únicamente para compatibilidad y migración de usuarios existentes.
     */
    @Suppress("DEPRECATION")
    @Deprecated("Use setSelectedThemePaletteId() instead. Deprecated in version 2.2.0.")
    override fun setTypeTheme(themeType: ThemeType) {
        sharedPreferences.edit { putString(AppConfig.TYPE_THEME, themeType.name) }
    }

    override fun getLanguageTag(): String {
        return sharedPreferences.getString(AppConfig.LANGUAGE_TAG, "") ?: ""
    }

    override fun setLanguageTag(languageTag: String) {
        val changed = (sharedPreferences.getString(AppConfig.LANGUAGE_TAG, "") ?: "") != languageTag
        sharedPreferences.edit { putString(AppConfig.LANGUAGE_TAG, languageTag) }
        if (changed) markPreferencesChanged()
    }

    override fun getDefaultTypeGradeId(): Int {
        return sharedPreferences.getInt(
            AppConfig.DEFAULT_TYPE_GRADE_ID,
            3 // id de base 20, de las opciones predefinidas.
        )
    }

    override fun setDefaultTypeGradeId(id: Int) {
        val changed = !sharedPreferences.contains(AppConfig.DEFAULT_TYPE_GRADE_ID) ||
            sharedPreferences.getInt(AppConfig.DEFAULT_TYPE_GRADE_ID, 3) != id
        sharedPreferences.edit { putInt(AppConfig.DEFAULT_TYPE_GRADE_ID, id) }
        if (changed) markPreferencesChanged()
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

    override fun applyBackupPreferences(
        selectedThemePaletteId: Int,
        languageTag: String,
        roundFinalCourseAverage: Boolean,
        soundEffectsEnabled: Boolean,
        defaultTypeGradeId: Int,
    ) {
        sharedPreferences.edit {
            putInt(AppConfig.SELECTED_THEME_PALETTE_ID, selectedThemePaletteId)
            putString(AppConfig.LANGUAGE_TAG, languageTag)
            putBoolean(AppConfig.ROUND_AVERAGE_ENABLE, roundFinalCourseAverage)
            putBoolean(AppConfig.SOUND_EFFECTS_ENABLED, soundEffectsEnabled)
            putInt(AppConfig.DEFAULT_TYPE_GRADE_ID, defaultTypeGradeId)
        }
        _selectedThemePaletteIdFlow.value = selectedThemePaletteId
    }
}
