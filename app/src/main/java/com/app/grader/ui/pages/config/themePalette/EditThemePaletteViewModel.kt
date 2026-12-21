package com.app.grader.ui.pages.config.themePalette

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.model.ColorTokenKey
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.repository.LocalStorageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EditThemePaletteViewModel @Inject constructor(
    private val localStorageRepository: LocalStorageRepository,
    private val appConfigRepository: AppConfigRepository,
) : ViewModel() {

    private val _draftPalette = mutableStateOf(AppColorPalette.defaultLight().copy(id = 0, title = "", isFromSystem = false))
    val draftPalette: State<AppColorPalette> = _draftPalette

    private val _titleError = mutableStateOf(false)
    val titleError: State<Boolean> = _titleError

    private val _isSaving = mutableStateOf(false)
    val isSaving: State<Boolean> = _isSaving

    private val _isDeleting = mutableStateOf(false)
    val isDeleting: State<Boolean> = _isDeleting

    private var loadedPaletteId: Int? = null

    fun loadPalette(paletteId: Int) {
        if (loadedPaletteId == paletteId) return
        loadedPaletteId = paletteId
        if (paletteId == -1) {
            val base = AppColorPalette.defaultLight().copy(id = 0, title = "", isFromSystem = false)
            _draftPalette.value = base
            return
        }
        viewModelScope.launch {
            val existing = localStorageRepository.getThemePaletteById(paletteId)
            if (existing != null) {
                _draftPalette.value = existing
            }
        }
    }

    fun setTitle(value: String) {
        _draftPalette.value = _draftPalette.value.copy(title = value)
        _titleError.value = false
    }

    fun setIsDark(isDark: Boolean) {
        _draftPalette.value = _draftPalette.value.copy(isDark = isDark)
    }

    fun updateToken(key: ColorTokenKey, argb: Long) {
        _draftPalette.value = _draftPalette.value.withToken(key, argb)
    }

    fun saveOrUpdate(
        paletteId: Int,
        onSuccess: () -> Unit,
        onEmptyTitle: () -> Unit,
    ) {
        if (_isSaving.value) return
        val trimmedTitle = _draftPalette.value.title.trim()
        if (trimmedTitle.isEmpty()) {
            _titleError.value = true
            onEmptyTitle()
            return
        }
        _isSaving.value = true
        val toSave = _draftPalette.value.copy(
            id = if (paletteId == -1) 0 else paletteId,
            title = trimmedTitle,
            isFromSystem = false,
        )
        viewModelScope.launch {
            if (paletteId == -1) {
                val newId = localStorageRepository.saveThemePalette(toSave)
                if (newId > 0L) {
                    appConfigRepository.setSelectedThemePaletteId(newId.toInt())
                }
            } else {
                localStorageRepository.updateThemePalette(toSave)
            }
            _isSaving.value = false
            onSuccess()
        }
    }

    fun deletePalette(onSuccess: () -> Unit) {
        val current = _draftPalette.value
        if (_isDeleting.value || current.isFromSystem || current.id <= 0) return
        _isDeleting.value = true
        viewModelScope.launch {
            val fallbackId = if (current.isDark) {
                AppColorPalette.DEFAULT_DARK_ID
            } else {
                AppColorPalette.DEFAULT_LIGHT_ID
            }
            val deleted = localStorageRepository.deleteThemePaletteById(current.id)
            if (deleted && appConfigRepository.getSelectedThemePaletteId() == current.id) {
                appConfigRepository.setSelectedThemePaletteId(fallbackId)
            }
            _isDeleting.value = false
            onSuccess()
        }
    }
}
