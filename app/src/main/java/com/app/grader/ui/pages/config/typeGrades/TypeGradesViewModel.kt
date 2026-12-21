package com.app.grader.ui.pages.config.typeGrades

import android.util.Log
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.grader.domain.model.Resource
import com.app.grader.domain.model.TypeGradeModel
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.usecase.typeGrade.DeleteTypeGradeByIdUseCase
import com.app.grader.domain.usecase.typeGrade.GetAllTypeGradeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TypeGradesViewModel @Inject constructor(
    private val getAllTypeGradeUseCase: GetAllTypeGradeUseCase,
    private val deleteTypeGradeByIdUseCase: DeleteTypeGradeByIdUseCase,
    private val appConfigRepository: AppConfigRepository,
) : ViewModel() {

    private val _typeGradeList = mutableStateOf<List<TypeGradeModel>>(emptyList())
    val typeGradeList = _typeGradeList

    private val _defaultTypeGradeId = mutableIntStateOf(appConfigRepository.getDefaultTypeGradeId())
    val defaultTypeGradeId = _defaultTypeGradeId

    private val _isDeleting = mutableStateOf(false)
    val isDeleting = _isDeleting

    val selectedTypeGrade: TypeGradeModel?
        get() = _typeGradeList.value.firstOrNull { it.id == _defaultTypeGradeId.intValue }
            ?: _typeGradeList.value.firstOrNull()

    init {
        loadTypeGrades()
    }

    fun loadTypeGrades() {
        _defaultTypeGradeId.intValue = appConfigRepository.getDefaultTypeGradeId()
        viewModelScope.launch {
            getAllTypeGradeUseCase().collect { result ->
                when (result) {
                    is Resource.Success -> {
                        _typeGradeList.value = result.data ?: emptyList()
                        _defaultTypeGradeId.intValue = appConfigRepository.getDefaultTypeGradeId()
                    }
                    is Resource.Loading -> {}
                    is Resource.Error -> {
                        Log.e("TypeGradesViewModel", "Error loadTypeGrades: ${result.message}")
                    }
                }
            }
        }
    }

    fun setDefaultTypeGrade(typeGradeId: Int) {
        _defaultTypeGradeId.intValue = typeGradeId
        appConfigRepository.setDefaultTypeGradeId(typeGradeId)
    }

    fun deleteTypeGrade(
        typeGrade: TypeGradeModel,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (_isDeleting.value) return
        if (typeGrade.isFromSystem) return
        _isDeleting.value = true
        viewModelScope.launch {
            deleteTypeGradeByIdUseCase(typeGrade.id).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        _isDeleting.value = false
                        loadTypeGrades()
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
