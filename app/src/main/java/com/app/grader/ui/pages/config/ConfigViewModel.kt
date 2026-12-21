package com.app.grader.ui.pages.config

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.grader.domain.model.Resource
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.usecase.course.DeleteAllCoursesUseCase
import com.app.grader.domain.usecase.grade.DeleteAllGradesUseCase
import com.app.grader.domain.usecase.semester.DeleteAllSemestersUseCase
import com.app.grader.domain.usecase.subGrade.DeleteAllSubGradesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ConfigViewModel @Inject constructor(
    private val deleteAllGradesUseCase: DeleteAllGradesUseCase,
    private val deleteAllCoursesUseCase: DeleteAllCoursesUseCase,
    private val deleteAllSubGradesUseCase: DeleteAllSubGradesUseCase,
    private val deleteAllSemestersUseCase: DeleteAllSemestersUseCase,
    private val appConfigRepository: AppConfigRepository,
) : ViewModel() {
    private val _languageTag = mutableStateOf(appConfigRepository.getLanguageTag())
    val languageTag = _languageTag
    private val _isRoundFinalCourseAverage = mutableStateOf(appConfigRepository.isRoundFinalCourseAverage())
    val isRoundFinalCourseAverage = _isRoundFinalCourseAverage
    private val _isSoundEffectsEnabled = mutableStateOf(appConfigRepository.isSoundEffectsEnabled())
    val isSoundEffectsEnabled = _isSoundEffectsEnabled

    private val _isDeletingAll = mutableStateOf(false)
    val isDeletingAll = _isDeletingAll

    fun restartApp(context: Context) {
        viewModelScope.launch {
            delay(1000L)
            val packageManager = context.packageManager
            val intent = packageManager.getLaunchIntentForPackage(context.packageName)
            val componentName = intent?.component
            val mainIntent = Intent.makeRestartActivityTask(componentName)
            context.startActivity(mainIntent)
            Runtime.getRuntime().exit(0)
        }
    }

    fun updateConfiguration() {
        _languageTag.value = appConfigRepository.getLanguageTag()
        _isRoundFinalCourseAverage.value = appConfigRepository.isRoundFinalCourseAverage()
        _isSoundEffectsEnabled.value = appConfigRepository.isSoundEffectsEnabled()
    }

    fun setLanguageTag(tag: String) {
        _languageTag.value = tag
        appConfigRepository.setLanguageTag(tag)
    }

    fun setRoundFinalCourseAverage(isRoundFinalCourseAverage: Boolean) {
        _isRoundFinalCourseAverage.value = isRoundFinalCourseAverage
        appConfigRepository.setRoundFinalCourseAverage(isRoundFinalCourseAverage)
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        _isSoundEffectsEnabled.value = enabled
        appConfigRepository.setSoundEffectsEnabled(enabled)
    }

    fun resetLaunchCount() {
        appConfigRepository.setLaunchCount(0)
    }

    fun deleteAll(onComplete: () -> Unit = {}) {
        if (_isDeletingAll.value) return
        _isDeletingAll.value = true
        viewModelScope.launch {
            var finished = true
            deleteAllSemestersUseCase().collect { result ->
                when (result) {
                    is Resource.Success -> {}
                    is Resource.Loading -> {}
                    is Resource.Error -> {
                        finished = false
                        Log.e("ConfigViewModel", "Error deleteAllSemestersUseCase: ${result.message}")
                    }
                }
            }
            deleteAllCoursesUseCase().collect { result ->
                when (result) {
                    is Resource.Success -> {}
                    is Resource.Loading -> {}
                    is Resource.Error -> {
                        finished = false
                        Log.e("ConfigViewModel", "Error deleteAllCoursesUseCase: ${result.message}")
                    }
                }
            }
            deleteAllGradesUseCase().collect { result ->
                when (result) {
                    is Resource.Success -> {}
                    is Resource.Loading -> {}
                    is Resource.Error -> {
                        finished = false
                        Log.e("ConfigViewModel", "Error deleteAllGradesUseCase: ${result.message}")
                    }
                }
            }
            deleteAllSubGradesUseCase().collect { result ->
                when (result) {
                    is Resource.Success -> {}
                    is Resource.Loading -> {}
                    is Resource.Error -> {
                        finished = false
                        Log.e("ConfigViewModel", "Error deleteAllSubGradesUseCase: ${result.message}")
                    }
                }
            }
            _isDeletingAll.value = false
            if (finished) {
                Log.i("ConfigViewModel", "All data deleted successfully")
                onComplete()
            }
        }
    }
}
