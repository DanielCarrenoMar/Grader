package com.app.grader.ui.pages.config.typeGrades

import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.grader.domain.model.Resource
import com.app.grader.domain.model.TypeGradeModel
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.types.GradeValue
import com.app.grader.domain.usecase.typeGrade.DeleteTypeGradeByIdUseCase
import com.app.grader.domain.usecase.typeGrade.GetAllTypeGradeUseCase
import com.app.grader.domain.usecase.typeGrade.SaveTypeGradeUseCase
import com.app.grader.domain.usecase.typeGrade.UpdateTypeGradeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EditTypeGradeViewModel @Inject constructor(
    private val getAllTypeGradeUseCase: GetAllTypeGradeUseCase,
    private val saveTypeGradeUseCase: SaveTypeGradeUseCase,
    private val updateTypeGradeUseCase: UpdateTypeGradeUseCase,
    private val deleteTypeGradeByIdUseCase: DeleteTypeGradeByIdUseCase,
    private val appConfigRepository: AppConfigRepository,
) : ViewModel() {

    private val _title = mutableStateOf("")
    val title = _title

    private val _maxText = mutableStateOf("")
    val maxText = _maxText

    private val _minToPassText = mutableStateOf("")
    val minToPassText = _minToPassText

    private val _titleError = mutableStateOf(false)
    val titleError = _titleError

    private val _maxError = mutableStateOf(false)
    val maxError = _maxError

    private val _minToPassError = mutableStateOf(false)
    val minToPassError = _minToPassError

    private val _isSaving = mutableStateOf(false)
    val isSaving = _isSaving

    private val _isDeleting = mutableStateOf(false)
    val isDeleting = _isDeleting

    private val _isFromSystem = mutableStateOf(false)
    val isFromSystem = _isFromSystem

    private var loadedTypeGradeId: Int? = null
    private var editingTypeGrade: TypeGradeModel? = null
    private var defaultDirectPercentage: Boolean = false

    fun loadTypeGrade(typeGradeId: Int) {
        if (loadedTypeGradeId == typeGradeId) return
        loadedTypeGradeId = typeGradeId
        viewModelScope.launch {
            val result = getAllTypeGradeUseCase().first { it !is Resource.Loading }
            when (result) {
                is Resource.Success -> {
                    val list = result.data.orEmpty()
                    val defaultId = appConfigRepository.getDefaultTypeGradeId()
                    defaultDirectPercentage = list.firstOrNull { it.id == defaultId }?.isDirectPercentage ?: false
                    if (typeGradeId != -1) {
                        val target = list.firstOrNull { it.id == typeGradeId }
                        if (target != null) {
                            editingTypeGrade = target
                            _isFromSystem.value = target.isFromSystem
                            _title.value = target.title
                            _maxText.value = target.max.toString()
                            _minToPassText.value = target.minToPass?.let(GradeValue::formatText) ?: ""
                        }
                    }
                }
                is Resource.Error -> {
                    Log.e("EditTypeGradeViewModel", "Error loadTypeGrade: ${result.message}")
                }
                is Resource.Loading -> {}
            }
        }
    }

    fun setTitle(value: String) {
        _title.value = value
        _titleError.value = false
    }

    fun setMaxText(value: String) {
        if (value.all { it.isDigit() }) {
            _maxText.value = value
            _maxError.value = false
        }
    }

    fun setMinToPassText(value: String) {
        _minToPassText.value = value
        _minToPassError.value = false
    }

    fun saveOrUpdate(
        typeGradeId: Int,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (_isSaving.value) return
        val trimmedTitle = _title.value.trim()
        if (trimmedTitle.isEmpty()) {
            _titleError.value = true
            onError("El nombre de la escala es obligatorio.")
            return
        }
        val max = _maxText.value.trim().toIntOrNull()
        if (max == null || max <= 0) {
            _maxError.value = true
            onError("La nota máxima debe ser un número entero mayor que 0.")
            return
        }
        val normalizedMin = _minToPassText.value.trim().replace(',', '.')
        val minToPass = if (normalizedMin.isEmpty()) {
            null
        } else {
            val parsed = normalizedMin.toDoubleOrNull()
            if (parsed == null || parsed < 0.0 || parsed > max.toDouble()) {
                _minToPassError.value = true
                onError("El mínimo para aprobar debe estar entre 0 y $max.")
                return
            }
            parsed
        }

        _isSaving.value = true
        viewModelScope.launch {
            if (typeGradeId == -1) {
                saveTypeGradeUseCase(
                    title = trimmedTitle,
                    max = max,
                    minToPass = minToPass,
                    isDirectPercentage = editingTypeGrade?.isDirectPercentage ?: defaultDirectPercentage,
                ).collect { result ->
                    when (result) {
                        is Resource.Success -> onSuccess()
                        is Resource.Error -> {
                            _isSaving.value = false
                            onError(result.message ?: "Error al crear la escala.")
                        }
                        is Resource.Loading -> {}
                    }
                }
            } else {
                updateTypeGradeUseCase(
                    typeGradeId = typeGradeId,
                    title = trimmedTitle,
                    max = max,
                    minToPass = minToPass,
                ).collect { result ->
                    when (result) {
                        is Resource.Success -> onSuccess()
                        is Resource.Error -> {
                            _isSaving.value = false
                            onError(result.message ?: "Error al actualizar la escala.")
                        }
                        is Resource.Loading -> {}
                    }
                }
            }
        }
    }

    fun deleteTypeGrade(
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val target = editingTypeGrade ?: return
        if (_isDeleting.value || target.isFromSystem) return
        _isDeleting.value = true
        viewModelScope.launch {
            deleteTypeGradeByIdUseCase(target.id).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        _isDeleting.value = false
                        onSuccess()
                    }
                    is Resource.Error -> {
                        _isDeleting.value = false
                        onError(result.message ?: "Error al eliminar la escala.")
                    }
                    is Resource.Loading -> {}
                }
            }
        }
    }
}
