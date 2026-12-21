package com.app.grader.ui.pages.config.themePalette

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.repository.LocalStorageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ThemePaletteViewModel @Inject constructor(
    private val localStorageRepository: LocalStorageRepository,
    private val appConfigRepository: AppConfigRepository,
) : ViewModel() {

    private val _palettes = mutableStateOf<List<AppColorPalette>>(emptyList())
    val palettes: State<List<AppColorPalette>> = _palettes

    private val _selectedPaletteId = mutableIntStateOf(appConfigRepository.getSelectedThemePaletteId())
    val selectedPaletteId: State<Int> = _selectedPaletteId

    private val _isDeleting = mutableStateOf(false)
    val isDeleting: State<Boolean> = _isDeleting

    val activePalette: AppColorPalette
        get() = _palettes.value.firstOrNull { it.id == _selectedPaletteId.intValue }
            ?: AppColorPalette.defaultLight()

    init {
        viewModelScope.launch {
            localStorageRepository.observeAllThemePalettes().collect { list ->
                _palettes.value = list
                _selectedPaletteId.intValue = appConfigRepository.getSelectedThemePaletteId()
            }
        }
    }

    fun selectPalette(paletteId: Int) {
        _selectedPaletteId.intValue = paletteId
        appConfigRepository.setSelectedThemePaletteId(paletteId)
    }

    fun deletePalette(
        palette: AppColorPalette,
        onComplete: () -> Unit = {},
    ) {
        if (_isDeleting.value || palette.isFromSystem) return
        _isDeleting.value = true
        viewModelScope.launch {
            val fallbackId = if (palette.isDark) {
                AppColorPalette.DEFAULT_DARK_ID
            } else {
                AppColorPalette.DEFAULT_LIGHT_ID
            }
            val deleted = localStorageRepository.deleteThemePaletteById(palette.id)
            if (deleted && _selectedPaletteId.intValue == palette.id) {
                selectPalette(fallbackId)
            }
            _isDeleting.value = false
            onComplete()
        }
    }
}
