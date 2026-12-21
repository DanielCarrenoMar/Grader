package com.app.grader.ui.pages.themePalette

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.model.ColorTokenKey
import com.app.grader.domain.model.PalettePreset
import com.app.grader.domain.repository.AppConfigRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ThemePaletteViewModel @Inject constructor(
    private val appConfigRepository: AppConfigRepository,
) : ViewModel() {

    private val _selectedPaletteId = mutableStateOf(appConfigRepository.getSelectedPaletteId())
    val selectedPaletteId: State<String> = _selectedPaletteId

    private val _customPalette = mutableStateOf(appConfigRepository.getCustomColorPalette())
    val customPalette: State<AppColorPalette> = _customPalette

    val activePalette: AppColorPalette
        get() = if (_selectedPaletteId.value == PalettePreset.CUSTOM_ID) {
            _customPalette.value
        } else {
            PalettePreset.fromId(_selectedPaletteId.value)?.palette ?: AppColorPalette.default()
        }

    fun selectPreset(preset: PalettePreset) {
        _selectedPaletteId.value = preset.id
        appConfigRepository.setSelectedPaletteId(preset.id)
    }

    fun selectCustomPalette() {
        _selectedPaletteId.value = PalettePreset.CUSTOM_ID
        appConfigRepository.setSelectedPaletteId(PalettePreset.CUSTOM_ID)
    }

    fun copyActiveToCustom() {
        val base = activePalette
        _customPalette.value = base
        appConfigRepository.setCustomColorPalette(base)
        _selectedPaletteId.value = PalettePreset.CUSTOM_ID
        appConfigRepository.setSelectedPaletteId(PalettePreset.CUSTOM_ID)
    }

    fun updateCustomToken(key: ColorTokenKey, argb: Long) {
        val base = if (_selectedPaletteId.value == PalettePreset.CUSTOM_ID) {
            _customPalette.value
        } else {
            activePalette
        }
        val updated = base.withToken(key, argb)
        _customPalette.value = updated
        appConfigRepository.setCustomColorPalette(updated)
        if (_selectedPaletteId.value != PalettePreset.CUSTOM_ID) {
            _selectedPaletteId.value = PalettePreset.CUSTOM_ID
            appConfigRepository.setSelectedPaletteId(PalettePreset.CUSTOM_ID)
        }
    }

    fun resetCustomToDefault() {
        val defaultPalette = AppColorPalette.default()
        _customPalette.value = defaultPalette
        appConfigRepository.setCustomColorPalette(defaultPalette)
        if (_selectedPaletteId.value == PalettePreset.CUSTOM_ID) {
            appConfigRepository.setSelectedPaletteId(PalettePreset.CUSTOM_ID)
        }
    }
}
