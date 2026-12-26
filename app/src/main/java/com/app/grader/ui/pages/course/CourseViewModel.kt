package com.app.grader.ui.pages.course

import android.util.Log
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.model.Resource
import com.app.grader.domain.types.GradeValue
import com.app.grader.domain.types.Percentage
import com.app.grader.domain.usecase.course.CalculateNeededGradesUseCase
import com.app.grader.domain.usecase.course.DeleteCourseByIdUseCase
import com.app.grader.domain.usecase.course.GetAverageFromCourseUseCase
import com.app.grader.domain.usecase.course.GetCourseByIdUseCase
import com.app.grader.domain.usecase.course.GetCourseStatisticsUseCase
import com.app.grader.domain.usecase.course.NeededGradesResult
import com.app.grader.domain.usecase.grade.DeleteGradeByIdUseCase
import com.app.grader.domain.usecase.grade.GetGradeByIdUseCase
import com.app.grader.domain.usecase.grade.GetGradesFromCourseUseCase
import com.app.grader.domain.usecase.grade.UpdateGradeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CourseViewModel @Inject constructor(
    private val getGradesFromCourseUseCase: GetGradesFromCourseUseCase,
    private val getCourseByIdUseCase: GetCourseByIdUseCase,
    private val getGradeByIdUseCase: GetGradeByIdUseCase,
    private val deleteGradeByIdUseCase: DeleteGradeByIdUseCase,
    private val getAverageFromCourseUseCase: GetAverageFromCourseUseCase,
    private val getCourseStatisticsUseCase: GetCourseStatisticsUseCase,
    private val updateGradeUseCase: UpdateGradeUseCase,
    private val deleteCourseByIdUseCase: DeleteCourseByIdUseCase,
    private val calculateNeededGradesUseCase: CalculateNeededGradesUseCase,
) : ViewModel() {
    private val _grades = mutableStateOf<List<GradeModel>>(emptyList())
    val grades = _grades
    private val _accumulatePoints = mutableDoubleStateOf(0.0)
    val accumulatePoints = _accumulatePoints
    private val _pendingPoints = mutableDoubleStateOf(0.0)
    val pendingPoints = _pendingPoints
    private val _totalPercentage = mutableStateOf(Percentage(0.0))
    val totalPercentage = _totalPercentage

    private val _showGrade = mutableStateOf(GradeModel())
    val showGrade = _showGrade
    private val _course = mutableStateOf(CourseModel.DEFAULT)
    val course = _course

    private val _isEditingGrade = mutableStateOf(false)
    val isEditingGrade = _isEditingGrade

    private val _isSavingDraft = mutableStateOf(false)
    val isSavingDraft = _isSavingDraft

    private val _isLoading = mutableStateOf(true)
    val isLoading = _isLoading

    private val _isDeletingGrade = mutableStateOf(false)
    val isDeletingGrade = _isDeletingGrade

    private val _isDeletingCourse = mutableStateOf(false)
    val isDeletingCourse = _isDeletingCourse

    // Task 1: Needed grades calculator state
    private val _neededGradesResult = mutableStateOf(NeededGradesResult())
    val neededGradesResult = _neededGradesResult

    private val _isCalculationModeActive = mutableStateOf(false)
    val isCalculationModeActive = _isCalculationModeActive

    private val _showCalculationTooltip = mutableStateOf(false)
    val showCalculationTooltip = _showCalculationTooltip

    // Task 12 & 13: In-memory draft snapshot for quick editing
    private var originalGrades: List<GradeModel> = emptyList()
    private var originalAverage: GradeValue = GradeValue()
    private var originalAccumulatePoints: Double = 0.0
    private var originalPendingPoints: Double = 0.0
    private var originalTotalPercentage: Percentage = Percentage(0.0)
    private val modifiedGradeIds = mutableSetOf<Int>()

    fun enterQuickEdit(gradeId: Int) {
        if (!_isEditingGrade.value) {
            originalGrades = _grades.value.map { it.copyWithRawValue(it.gradeValue.getValue()) }
            originalAverage = GradeValue(_course.value.average)
            originalAccumulatePoints = _accumulatePoints.doubleValue
            originalPendingPoints = _pendingPoints.doubleValue
            originalTotalPercentage = _totalPercentage.value
            modifiedGradeIds.clear()
            _isEditingGrade.value = true
        }
        setShowGrade(gradeId)
    }

    fun updateDraftGrade(gradeId: Int, rawInput: String) {
        if (!_isEditingGrade.value) return
        val currentList = _grades.value
        val index = currentList.indexOfFirst { it.id == gradeId }
        if (index == -1) return

        val currentGrade = currentList[index]
        val newValue: Double? = if (rawInput.isBlank()) {
            null
        } else {
            val parsed = rawInput.toDoubleOrNull() ?: return
            if (!currentGrade.gradeValue.check(parsed)) return
            parsed
        }

        val updatedGrade = currentGrade.copyWithRawValue(newValue)
        val updatedList = currentList.toMutableList().apply { set(index, updatedGrade) }
        _grades.value = updatedList
        modifiedGradeIds.add(gradeId)

        recalculateDraftMetrics(updatedList)
        recalculateNeededGrades()
    }

    fun acceptQuickEdit() {
        if (!_isEditingGrade.value || _isSavingDraft.value) return
        val toSave = _grades.value.filter { it.id in modifiedGradeIds }
        if (toSave.isEmpty()) {
            clearDraftState()
            _isEditingGrade.value = false
            return
        }

        _isSavingDraft.value = true
        viewModelScope.launch {
            try {
                val result = updateGradeUseCase(toSave).firstOrNull { it !is Resource.Loading }
                if (result is Resource.Error) {
                    Log.e("CourseViewModel", "Error acceptQuickEdit: ${result.message}")
                }
                val currentCourseId = _course.value.id
                if (currentCourseId != -1) {
                    calPoints(currentCourseId)
                    calAverageFromCourseId(currentCourseId)
                    getGradesFromCourse(currentCourseId)
                }
            } finally {
                _isSavingDraft.value = false
                clearDraftState()
                _isEditingGrade.value = false
            }
        }
    }

    fun cancelQuickEdit() {
        if (!_isEditingGrade.value || _isSavingDraft.value) return
        _grades.value = originalGrades
        _course.value = _course.value.copy(average = originalAverage)
        _accumulatePoints.doubleValue = originalAccumulatePoints
        _pendingPoints.doubleValue = originalPendingPoints
        _totalPercentage.value = originalTotalPercentage
        clearDraftState()
        _isEditingGrade.value = false
        recalculateNeededGrades()
    }

    private fun clearDraftState() {
        modifiedGradeIds.clear()
        originalGrades = emptyList()
    }

    private fun recalculateDraftMetrics(draftGrades: List<GradeModel>) {
        val typeGrade = _course.value.typeGradeModel
        if (typeGrade.max <= 0) return

        val totalPct = draftGrades.sumOf { it.weight.getPercentage() }
        val accumulatedPct = draftGrades.sumOf { grade ->
            val pct = grade.getGradePercentage() ?: return@sumOf 0.0
            (grade.weight.getPercentage() / 100.0) * pct
        }
        val evaluatedPct = draftGrades.sumOf { grade ->
            if (grade.gradeValue.isNotBlank()) grade.weight.getPercentage() else 0.0
        }
        val avgPct = if (evaluatedPct > 0.0) (accumulatedPct * 100.0 / evaluatedPct) else null
        val displayMax = if (typeGrade.isDirectPercentage) 100.0 else typeGrade.max.toDouble()

        _totalPercentage.value = Percentage(totalPct)
        _accumulatePoints.doubleValue = accumulatedPct * displayMax / 100.0
        _pendingPoints.doubleValue = (100.0 - evaluatedPct) * displayMax / 100.0
        _course.value = _course.value.copy(
            average = GradeValue.createFromGradePercentage(
                gradePercentage = avgPct,
                minToPass = typeGrade.minToPass,
                max = typeGrade.max,
            )
        )
    }

    private fun recalculateNeededGrades() {
        val result = calculateNeededGradesUseCase(_grades.value, _course.value.typeGradeModel)
        _neededGradesResult.value = result

        val hasBlankGrades = _grades.value.any { it.gradeValue.isBlank() }
        if (_grades.value.isEmpty() || (hasBlankGrades && !result.canShowCalculator)) {
            _isCalculationModeActive.value = false
            _showCalculationTooltip.value = false
        }
    }

    fun toggleCalculationMode() {
        val newActive = !_isCalculationModeActive.value
        _isCalculationModeActive.value = newActive
        _showCalculationTooltip.value = newActive
    }

    fun dismissCalculationTooltip() {
        _showCalculationTooltip.value = false
    }

    fun deactivateCalculationMode() {
        _isCalculationModeActive.value = false
        _showCalculationTooltip.value = false
    }

    private fun GradeModel.copyWithRawValue(newValue: Double?): GradeModel = GradeModel(
        courseId = this.courseId,
        title = this.title,
        description = this.description,
        gradeValueRaw = newValue,
        typeGradeModel = this.typeGradeModel,
        weight = this.weight,
        id = this.id,
        createdAt = this.createdAt,
        externalSource = this.externalSource,
    )

    fun deleteSelf(navigateTo: () -> Unit) {
        // Separate flag for course delete so grade delete stays available.
        if (_isDeletingCourse.value) return
        if (_course.value.id == -1) return
        _isDeletingCourse.value = true
        viewModelScope.launch {
            deleteCourseByIdUseCase(_course.value.id).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        _isDeletingCourse.value = false
                        navigateTo()
                    }
                    is Resource.Loading -> {
                        // Handle loading state if needed
                    }
                    is Resource.Error -> {
                        _isDeletingCourse.value = false
                        Log.e("CourseViewModel", "Error deleteSelf: ${result.message}")
                    }
                }
            }
        }
    }

    fun setShowGrade(gradeId: Int) {
        viewModelScope.launch {
            getGradeByIdUseCase(gradeId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        if (result.data != null) _showGrade.value = result.data
                    }
                    is Resource.Loading -> {
                        // Handle loading state if needed
                    }
                    is Resource.Error -> {
                        Log.e("CourseViewModel", "Error getCourseFromIdUseCase: ${result.message}")
                    }
                }
            }
        }
    }

    fun calPoints(courseId: Int) {
        viewModelScope.launch {
            getCourseStatisticsUseCase(courseId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val stats = result.data!!
                        _totalPercentage.value = stats.totalPercentage
                        _accumulatePoints.doubleValue = stats.accumulatePoints
                        _pendingPoints.doubleValue = stats.pendingPoints
                        recalculateNeededGrades()
                    }
                    is Resource.Loading -> {}
                    is Resource.Error -> {
                        Log.e("CourseViewModel", "Error getCourseStatistics: ${result.message}")
                    }
                }
            }
        }
    }

    fun getCourseFromId(courseId: Int) {
        viewModelScope.launch {
            getCourseByIdUseCase(courseId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val loaded = result.data ?: return@collect
                        _course.value = loaded
                        recalculateNeededGrades()
                    }
                    is Resource.Loading -> {}
                    is Resource.Error -> {
                        Log.e("CourseViewModel", "Error getCourseFromIdUseCase: ${result.message}")
                    }
                }
            }
        }
    }

    fun reloadCourse(courseId: Int, onCourseNotFound: () -> Unit = {}) {
        viewModelScope.launch {
            val courseResult = getCourseByIdUseCase(courseId).firstOrNull { it !is Resource.Loading }
            if (courseResult is Resource.Success) {
                val loadedCourse = courseResult.data
                if (loadedCourse == null) {
                    onCourseNotFound()
                    return@launch
                }
                _course.value = loadedCourse
            } else if (courseResult is Resource.Error) {
                Log.e("CourseViewModel", "Error reloadCourse getCourse: ${courseResult.message}")
            }

            val gradesResult = getGradesFromCourseUseCase(courseId).firstOrNull { it !is Resource.Loading }
            if (gradesResult is Resource.Success) {
                _grades.value = gradesResult.data.orEmpty()
                _isLoading.value = false
            } else if (gradesResult is Resource.Error) {
                Log.e("CourseViewModel", "Error reloadCourse getGrades: ${gradesResult.message}")
            }

            val statsResult = getCourseStatisticsUseCase(courseId).firstOrNull { it !is Resource.Loading }
            if (statsResult is Resource.Success) {
                statsResult.data?.let { stats ->
                    _totalPercentage.value = stats.totalPercentage
                    _accumulatePoints.doubleValue = stats.accumulatePoints
                    _pendingPoints.doubleValue = stats.pendingPoints
                }
            } else if (statsResult is Resource.Error) {
                Log.e("CourseViewModel", "Error reloadCourse getStats: ${statsResult.message}")
            }

            recalculateNeededGrades()
        }
    }

    fun getGradesFromCourse(courseId: Int) {
        viewModelScope.launch {
            getGradesFromCourseUseCase(courseId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        _grades.value = result.data!!
                        _isLoading.value = false
                        recalculateNeededGrades()
                    }
                    is Resource.Loading -> { _isLoading.value = true }
                    is Resource.Error -> {
                        Log.e("CourseViewModel", "Error getGradesFromCourse: ${result.message}")
                    }
                }
            }
        }
    }

    fun calAverageFromCourseId(courseId: Int) {
        viewModelScope.launch {
            getAverageFromCourseUseCase(courseId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val average = result.data!!
                        _course.value = _course.value.copy(
                            average = average
                        )
                    }
                    is Resource.Loading -> {}
                    is Resource.Error -> {
                        Log.e("CourseViewModel", "Error getAverageFromCourseId: ${result.message}")
                    }
                }
            }
        }
    }

    fun deleteGradeFromId(gradeId: Int, onComplete: () -> Unit = {}) {
        // Separate flag for grade delete so course delete stays available.
        if (_isDeletingGrade.value) return
        _isDeletingGrade.value = true
        viewModelScope.launch {
            deleteGradeByIdUseCase(gradeId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        _isDeletingGrade.value = false
                        getGradesFromCourse(_course.value.id)
                        calPoints(_course.value.id)
                        calAverageFromCourseId(_course.value.id)
                        onComplete()
                    }
                    is Resource.Loading -> {
                        // Handle loading state if needed
                    }
                    is Resource.Error -> {
                        _isDeletingGrade.value = false
                        Log.e("CourseViewModel", "Error deleteGradeFromId: ${result.message}")
                    }
                }
            }
        }
    }

}
