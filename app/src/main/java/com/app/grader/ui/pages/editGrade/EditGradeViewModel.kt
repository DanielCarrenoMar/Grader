package com.app.grader.ui.pages.editGrade

import android.app.Activity
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.GradeDetailModel
import com.app.grader.domain.model.GradeFieldError
import com.app.grader.domain.model.GradeDetailValidationException
import com.app.grader.domain.model.Resource
import com.app.grader.domain.model.SubGradeModel
import com.app.grader.domain.model.TypeGradeModel
import com.app.grader.domain.model.average
import com.app.grader.domain.model.actTypeGrade
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.types.GradeValue
import com.app.grader.domain.types.Percentage
import com.app.grader.domain.usecase.course.GetCourseByIdUseCase
import com.app.grader.domain.usecase.course.GetCourseTotalGradesRemainingPercentageUseCase
import com.app.grader.domain.usecase.course.GetCoursesFromSemesterUseCase
import com.app.grader.domain.usecase.course.UpdateCourseUseCase
import com.app.grader.domain.usecase.course.UpdateTypeGradeForAllCoursesUseCase
import com.app.grader.domain.usecase.grade.GetGradeByIdUseCase
import com.app.grader.domain.usecase.grade.SaveGradeDetailUseCase
import com.app.grader.domain.usecase.grade.UpdateGradeDetailUseCase
import com.app.grader.domain.usecase.review.LaunchInAppReviewIfValidUseCase
import com.app.grader.domain.usecase.subGrade.GetSubGradesFromGradeUseCase
import com.app.grader.domain.usecase.typeGrade.GetAllTypeGradeUseCase
import com.app.grader.domain.usecase.typeGrade.GetTypeGradeFromCourseIdUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.text.toDoubleOrNull

data class ScaleMismatchSuggestion(
    val enteredValue: Double,
    val currentScale: TypeGradeModel,
    val suggestedScale: TypeGradeModel,
)

data class EditGradeUiState(
    val title: String = "",
    val description: String = "",
    val gradeValue: String = "",
    val percentage: String = "",
    val defaultPercentage: Double = 100.0,
    val max: String = "20",
    val courseId: Int = -1,
    val course: CourseModel = CourseModel.DEFAULT,
    val courses: List<CourseModel> = emptyList(),
    val subGrades: List<SubGradeModel> = emptyList(),
    val subGradeTexts: List<String> = emptyList(),
    val fieldErrors: Map<String, String> = emptyMap(),
    val externalSource: String? = null,
)

@HiltViewModel
class EditGradeViewModel @Inject constructor(
    private val getGradeByIdUseCase: GetGradeByIdUseCase,
    private val saveGradeDetailUseCase: SaveGradeDetailUseCase,
    private val updateGradeDetailUseCase: UpdateGradeDetailUseCase,
    private val getCoursesFromSemesterUseCase: GetCoursesFromSemesterUseCase,
    private val getCourseByIdUseCase: GetCourseByIdUseCase,
    private val getCourseTotalGradesRemainingPercentageUseCase: GetCourseTotalGradesRemainingPercentageUseCase,
    private val getSubGradesFromGradeUseCase: GetSubGradesFromGradeUseCase,
    private val launchInAppReviewIfValidUseCase: LaunchInAppReviewIfValidUseCase,
    private val getTypeGradeFromCourseIdUseCase: GetTypeGradeFromCourseIdUseCase,
    private val getAllTypeGradeUseCase: GetAllTypeGradeUseCase,
    private val updateCourseUseCase: UpdateCourseUseCase,
    private val updateTypeGradeForAllCoursesUseCase: UpdateTypeGradeForAllCoursesUseCase,
    private val appConfigRepository: AppConfigRepository,
): ViewModel() {
    private val _uiState = MutableStateFlow(EditGradeUiState())
    val uiState: StateFlow<EditGradeUiState> = _uiState.asStateFlow()

    private val _defaultTypeGrade = MutableStateFlow<TypeGradeModel?>(null)
    val defaultTypeGrade: StateFlow<TypeGradeModel?> = _defaultTypeGrade.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _scaleMismatchSuggestion = MutableStateFlow<ScaleMismatchSuggestion?>(null)
    val scaleMismatchSuggestion: StateFlow<ScaleMismatchSuggestion?> = _scaleMismatchSuggestion.asStateFlow()

    private var lastSubGradeActionTimeMs = 0L

    private val _subGrades = mutableListOf<SubGradeModel>()
    private var percentageJob: Job? = null
    private var typeGradeJob: Job? = null
    private var loadedTypeGradeCourseId: Int? = null
    private var editingGradeId: Int = -1

    init {
        loadTypeGradeFromCourse(_uiState.value.courseId)
    }

    val defaultPercentage: Percentage get() = Percentage(_uiState.value.defaultPercentage)

    private fun actMax() {
        val typeGrade = _defaultTypeGrade.value
        val state = _uiState.value
        val newMax = if (typeGrade?.isDirectPercentage == true) {
            val current = state.percentage.trim().replace(',', '.').toDoubleOrNull()
                ?: state.defaultPercentage
            Percentage(current).toString()
        } else {
            (typeGrade?.max ?: 20).toString()
        }
        if (state.max != newMax) {
            _uiState.update { it.copy(max = newMax) }
        }
    }

    private fun loadTypeGradeFromCourse(courseId: Int) {
        typeGradeJob?.cancel()
        loadedTypeGradeCourseId = null
        _defaultTypeGrade.value = null
        actMax()
        if (courseId == -1) return
        typeGradeJob = viewModelScope.launch {
            getTypeGradeFromCourseIdUseCase(courseId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        if (_uiState.value.courseId != courseId || result.data == null) return@collect
                        _defaultTypeGrade.value = result.data
                        loadedTypeGradeCourseId = courseId
                        if (result.data.isDirectPercentage) {
                            _subGrades.clear()
                        } else {
                            _subGrades.replaceAll { it.actTypeGrade(result.data) }
                        }
                        _uiState.update { state ->
                            state.copy(
                                subGrades = _subGrades.toList(),
                                subGradeTexts = _subGrades.map { it.gradeValue.toString() },
                            )
                        }
                        actMax()
                    }
                    is Resource.Loading -> { }
                    is Resource.Error -> {
                        Log.e("EditGradeViewModel", "Error getTypeGradeFromCourseIdUseCase: ${result.message}")
                    }
                }
            }
        }
    }

    fun setGrade(grade: String) {
        _uiState.update { it.copy(gradeValue = grade, fieldErrors = it.fieldErrors - "grade") }
    }
    fun setPercentage(percentage: String) {
        _uiState.update { it.copy(percentage = percentage, fieldErrors = it.fieldErrors - "percentage") }
        actMax()
    }
    fun setCourseId(courseId: Int, gradeId: Int = editingGradeId) {
        if (_uiState.value.courseId == courseId) return
        _uiState.update { it.copy(courseId = courseId, fieldErrors = emptyMap()) }
        actDefaultPercentage(courseId, gradeId)
        loadTypeGradeFromCourse(courseId)
    }
    fun setTitle(title: String) {
        _uiState.update { it.copy(title = title) }
    }
    fun setDescription(description: String) {
        _uiState.update { it.copy(description = description) }
    }
    fun setCourse(course: CourseModel) {
        _uiState.update { it.copy(course = course) }
    }

    fun actDefaultPercentage(courseId: Int = _uiState.value.courseId, gradeId: Int = editingGradeId) {
        if (courseId == -1) return

        percentageJob?.cancel()
        percentageJob = viewModelScope.launch {
            getCourseTotalGradesRemainingPercentageUseCase(courseId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val remaining = result.data?.getPercentage() ?: 100.0
                        var trueRemaining = remaining
                        if (gradeId != -1) {
                            try {
                                val gradeResult = getGradeByIdUseCase(gradeId).first { it !is Resource.Loading }
                                val grade = (gradeResult as? Resource.Success)?.data
                                if (grade != null && grade.courseId == courseId) {
                                    trueRemaining = (remaining + grade.weight.getPercentage()).coerceIn(0.0, 100.0)
                                }
                            } catch (e: Exception) {
                                Log.e("EditGradeViewModel", "Error getGradeById for defaultPercentage: ${e.message}")
                            }
                        }
                        _uiState.update {
                            it.copy(
                                defaultPercentage = trueRemaining,
                                percentage = if (gradeId == -1) "" else it.percentage
                            )
                        }
                        actMax()
                    }
                    is Resource.Loading -> { }
                    is Resource.Error -> {
                        Log.e("EditGradeViewModel", "Error getCourseTotalGradesPercentageUseCase: ${result.message}")
                    }
                }
            }
        }
    }

    // --- SubGrades ---

    fun calGradeFromSubGrades() {
        if (_subGrades.isEmpty()) return
        val avg = _subGrades.average()
        _uiState.update { it.copy(gradeValue = avg?.let { g -> GradeValue.formatText(g) } ?: "") }
    }

    fun setSubGrade(index: Int, subGrade: String) {
        val state = _uiState.value
        if (index !in _subGrades.indices || index !in state.subGrades.indices || index !in state.subGradeTexts.indices) return

        val typeGrade = _defaultTypeGrade.value
        val current = _subGrades[index]
        val value = subGrade.trim().replace(',', '.').toDoubleOrNull()
        val result = if (subGrade.isNotBlank() && value == null) {
            Result.failure(IllegalArgumentException("La calificación debe ser un número válido."))
        } else if (typeGrade == null) {
            Result.failure(IllegalArgumentException("Cargando el tipo de calificación"))
        } else {
            SubGradeModel.create(
                gradeId = current.gradeId,
                title = current.title,
                gradeValue = value,
                minToPass = typeGrade.minToPass,
                max = typeGrade.max,
                id = current.id,
                externalSource = current.externalSource,
            )
        }
        val updatedModels = _subGrades.toMutableList()
        val updatedTexts = state.subGradeTexts.toMutableList()
        updatedTexts[index] = subGrade
        val updatedErrors = state.fieldErrors.toMutableMap()
        if (result.isSuccess) {
            updatedModels[index] = result.getOrThrow()
            _subGrades[index] = updatedModels[index]
            updatedErrors.remove("subgrade:$index")
        } else {
            updatedErrors["subgrade:$index"] = result.exceptionOrNull()?.message ?: "Error de validación"
        }
        _uiState.update {
            it.copy(
                subGrades = updatedModels,
                subGradeTexts = updatedTexts,
                fieldErrors = updatedErrors,
            )
        }
        if (result.isSuccess) calGradeFromSubGrades()
    }

    fun addSubGrade() {
        // Debounce rapid taps so double tap creates a single row.
        val now = System.currentTimeMillis()
        if (now - lastSubGradeActionTimeMs < 400) return
        lastSubGradeActionTimeMs = now
        val typeGrade = _defaultTypeGrade.value ?: return
        if (typeGrade.isDirectPercentage) return
        val currentGrade = _uiState.value.gradeValue.replace(',', '.').toDoubleOrNull()
        val model = SubGradeModel.create(
            gradeId = -1,
            title = "SubGrade ${_subGrades.size}",
            gradeValue = if (_subGrades.isEmpty()) currentGrade else null,
            minToPass = typeGrade.minToPass,
            max = typeGrade.max,
        ).getOrElse { return }
        _subGrades.add(model)
        _uiState.update { it.copy(subGrades = it.subGrades + model, subGradeTexts = it.subGradeTexts + model.gradeValue.toString()) }
        calGradeFromSubGrades()
    }

    fun removeSubGrade(index: Int) {
        // Debounce rapid taps to avoid double removal.
        val now = System.currentTimeMillis()
        if (now - lastSubGradeActionTimeMs < 400) return
        lastSubGradeActionTimeMs = now
        if (index !in _subGrades.indices || index !in _uiState.value.subGrades.indices) return

        _subGrades.removeAt(index)
        val updated = _uiState.value.subGrades.toMutableList()
        val updatedTexts = _uiState.value.subGradeTexts.toMutableList()
        if (index in updated.indices) updated.removeAt(index)
        if (index in updatedTexts.indices) updatedTexts.removeAt(index)
        _uiState.update {
            it.copy(
                subGrades = updated,
                subGradeTexts = updatedTexts,
                fieldErrors = it.fieldErrors.filterKeys { key -> key != "subgrade:$index" }
            )
        }
        calGradeFromSubGrades()
    }

    fun loadSubGradesFromGrade(gradeId: Int) {
        if (gradeId == -1) return
        viewModelScope.launch {
            getSubGradesFromGradeUseCase(gradeId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val subGrades: List<SubGradeModel> = result.data!!
                        if (_defaultTypeGrade.value?.isDirectPercentage == true) return@collect
                        _subGrades.addAll(subGrades.map { it.actTypeGrade(_defaultTypeGrade.value!!) })
                        _uiState.update {
                            it.copy(
                                subGrades = _subGrades.toList(),
                                subGradeTexts = _subGrades.map { subGrade -> subGrade.gradeValue.toString() },
                            )
                        }
                    }
                    is Resource.Loading -> { }
                    is Resource.Error -> {
                        Log.e("EditGradeViewModel", "Error getSubGradesFromGradeUserCase: ${result.message}")
                    }
                }
            }
        }
    }

    fun loadGradeFromId(gradeId: Int) {
        if (gradeId == -1) return
        editingGradeId = gradeId
        viewModelScope.launch {
            getGradeByIdUseCase(gradeId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val grade = result.data ?: return@collect
                        _uiState.update {
                            it.copy(
                                title = grade.title,
                                description = grade.description,
                                gradeValue = grade.gradeValue.toString(),
                                percentage = grade.weight.toString(),
                                externalSource = grade.externalSource,
                            )
                        }
                        actMax()
                        val targetCourseId = _uiState.value.courseId.takeIf { it != -1 } ?: grade.courseId
                        actDefaultPercentage(targetCourseId, gradeId)
                    }
                    is Resource.Loading -> { }
                    is Resource.Error -> {
                        Log.e("EditGradeViewModel", "Error getGradeFromIdUseCase: ${result.message}")
                    }
                }
            }
        }
    }

    fun dismissScaleMismatchSuggestion() {
        _scaleMismatchSuggestion.value = null
    }

    fun applySuggestedScale(updateAllAndDefault: Boolean, onApplied: () -> Unit) {
        val suggestion = _scaleMismatchSuggestion.value ?: return
        _scaleMismatchSuggestion.value = null
        val courseId = _uiState.value.courseId
        if (courseId == -1) return
        val newScale = suggestion.suggestedScale
        viewModelScope.launch {
            val currentCourse = _uiState.value.course.takeIf { it.id == courseId }
                ?: (getCourseByIdUseCase(courseId).first { it !is Resource.Loading } as? Resource.Success)?.data
                ?: return@launch

            val updatedCourse = currentCourse.copy(
                typeGradeId = newScale.id,
                typeGradeModel = newScale,
            )
            if (updateAllAndDefault) {
                val updateAllResult = updateTypeGradeForAllCoursesUseCase(newScale.id).first { it !is Resource.Loading }
                if (updateAllResult is Resource.Error) {
                    Log.e("EditGradeViewModel", "Error updating all courses typeGrade: ${updateAllResult.message}")
                    return@launch
                }
                appConfigRepository.setDefaultTypeGradeId(newScale.id)
            } else {
                val updateResult = updateCourseUseCase(updatedCourse).first { it !is Resource.Loading }
                if (updateResult is Resource.Error) {
                    Log.e("EditGradeViewModel", "Error updating course typeGrade: ${updateResult.message}")
                    return@launch
                }
            }
            _defaultTypeGrade.value = newScale
            loadedTypeGradeCourseId = courseId
            val stateTexts = _uiState.value.subGradeTexts
            _subGrades.forEachIndexed { index, subGrade ->
                val text = stateTexts.getOrNull(index).orEmpty().trim().replace(',', '.')
                val parsed = text.toDoubleOrNull()
                _subGrades[index] = SubGradeModel.create(
                    gradeId = subGrade.gradeId,
                    title = subGrade.title,
                    gradeValue = parsed,
                    minToPass = newScale.minToPass,
                    max = newScale.max,
                    id = subGrade.id,
                    externalSource = subGrade.externalSource,
                ).getOrElse { subGrade.actTypeGrade(newScale) }
            }
            _uiState.update { state ->
                state.copy(
                    course = updatedCourse,
                    subGrades = _subGrades.toList(),
                    fieldErrors = state.fieldErrors.filterKeys { it != "grade" && !it.startsWith("subgrade:") },
                )
            }
            actMax()
            onApplied()
        }
    }

    suspend fun submitGrade(gradeId: Int, activity: Activity?): String? {
        // Guard against duplicate submit while a save is in flight.
        if (_isSubmitting.value) return "Save in progress"
        val state = _uiState.value
        if (state.courseId == -1) return "Selecciona una asignatura"
        val typeGrade = _defaultTypeGrade.value
        if (typeGrade == null || loadedTypeGradeCourseId != state.courseId) return "Cargando el tipo de calificación"
        var result: Result<GradeDetailModel>

        val gradeText = state.gradeValue.trim()
        val gradeValue = gradeText.replace(',', '.').toDoubleOrNull()

        if (!typeGrade.isDirectPercentage) {
            val enteredValues = buildList {
                if (gradeValue != null) add(gradeValue)
                state.subGradeTexts.forEach { text ->
                    text.trim().replace(',', '.').toDoubleOrNull()?.let { add(it) }
                }
            }
            val maxEntered = enteredValues.maxOrNull()
            if (maxEntered != null && maxEntered > typeGrade.max.toDouble()) {
                val allScalesResult = getAllTypeGradeUseCase().first { it !is Resource.Loading }
                val allScales = (allScalesResult as? Resource.Success)?.data.orEmpty()
                val suggested = allScales
                    .filter { it.id != typeGrade.id && it.max.toDouble() >= maxEntered }
                    .minByOrNull { it.max }
                if (suggested != null) {
                    _scaleMismatchSuggestion.value = ScaleMismatchSuggestion(
                        enteredValue = maxEntered,
                        currentScale = typeGrade,
                        suggestedScale = suggested,
                    )
                    return null
                }
            }
        }

        val inputErrors = mutableMapOf<String, String>()
        val percentageText = state.percentage.trim()
        val percentageValue = if (percentageText.isBlank()) state.defaultPercentage else percentageText.replace(',', '.').toDoubleOrNull()
        if (percentageValue == null) {
            inputErrors["percentage"] = "El porcentaje debe ser un número válido."
        }
        val subgradeErrors = mutableMapOf<String, String>()
        val subgradeModels = if (typeGrade.isDirectPercentage) emptyList() else _subGrades.mapIndexedNotNull { index, subgrade ->
            val text = state.subGradeTexts.getOrNull(index).orEmpty()
            if (text.isBlank()) return@mapIndexedNotNull null
            val value = text.trim().replace(',', '.').toDoubleOrNull()
            val result = if (value == null) {
                Result.failure(IllegalArgumentException("La calificación debe ser un número válido."))
            } else {
                SubGradeModel.create(
                    gradeId = gradeId,
                    title = subgrade.title,
                    gradeValue = value,
                    minToPass = typeGrade.minToPass,
                    max = typeGrade.max,
                    id = subgrade.id,
                    externalSource = subgrade.externalSource,
                )
            }
            result.getOrElse {
                subgradeErrors["subgrade:$index"] = it.message ?: "Error de validación"
                return@mapIndexedNotNull null
            }
        }
        if (inputErrors.isNotEmpty() || subgradeErrors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = it.fieldErrors + inputErrors + subgradeErrors) }
            return (inputErrors + subgradeErrors).values.first()
        }
        val percentage = Percentage(percentageValue!!)

        result = GradeDetailModel.createResult(
            courseId = state.courseId,
            title = state.title,
            description = state.description,
            gradeValue = gradeValue,
            percentage = percentage,
            typeGrade = typeGrade,
            id = gradeId,
            subgrades = subgradeModels,
            externalSource = state.externalSource,
        )

        if (result.isFailure) {
            val exception = result.exceptionOrNull()
            val errors = (exception as? GradeDetailValidationException)?.errors.orEmpty().toMutableList()
            val message = exception?.message ?: "Error de validación"
            if (errors.isEmpty()) {
                val weightingError = com.app.grader.domain.policy.GradeRules.isWeightingOverflow(exception?.message)
                if (weightingError) {
                    errors += GradeFieldError("percentage", message)
                } else if (message.contains("calificación", ignoreCase = true) || message.contains("grade", ignoreCase = true)) {
                    errors += GradeFieldError("grade", message)
                }
            }
            _uiState.update { it.copy(fieldErrors = it.fieldErrors + errors.associate { error -> error.field to error.message }) }
            return message
        }

        val gradeDetail = result.getOrNull()!!

        _isSubmitting.value = true
        try {
            val saveResult = if (gradeId == -1) {
                saveGradeDetailUseCase(gradeDetail).first { it !is Resource.Loading }
            } else {
                updateGradeDetailUseCase(gradeDetail).first { it !is Resource.Loading }
            }
            val saveError = (saveResult as? Resource.Error)?.message
            if (saveError != null) {
                // Error path only: release the button so the user can retry.
                _isSubmitting.value = false
                val weightingError = com.app.grader.domain.policy.GradeRules.isWeightingOverflow(saveError)
                if (weightingError) {
                    _uiState.update { it.copy(fieldErrors = it.fieldErrors + ("percentage" to saveError)) }
                }
                return saveError
            }

            if (activity != null) {
                viewModelScope.launch {
                    launchInAppReviewIfValidUseCase(activity).collect {}
                }
            }
            // Success path: keep isSubmitting true (sticky) so the button stays
            // disabled. Navigation always leaves this page on success.
            return null
        } catch (e: Exception) {
            // Error path only: release the button so the user can retry.
            _isSubmitting.value = false
            throw e
        }
    }

    // --- Course loading ---

    private fun getCourseFromId(courseId: Int) {
        if (courseId == -1) return
        viewModelScope.launch {
            getCourseByIdUseCase(courseId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        _uiState.update { it.copy(course = result.data!!) }
                    }
                    is Resource.Loading -> { }
                    is Resource.Error -> {
                        Log.e("EditGradeViewModel", "Error getCourseFromIdUseCase: ${result.message}")
                    }
                }
            }
        }
    }

    fun loadCourseOptionsFromSemester(semesterId: Int, courseId: Int = _uiState.value.courseId, gradeId: Int = editingGradeId) {
        val semesterIdOrNull = if (semesterId != -1) semesterId else null
        viewModelScope.launch {
            getCoursesFromSemesterUseCase(semesterIdOrNull).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val courses = result.data.orEmpty()

                        if (courses.isNotEmpty()) {
                            if (courseId == -1) {
                                val firstCourse = courses[0]
                                _uiState.update {
                                    it.copy(
                                        courses = courses,
                                        course = firstCourse,
                                        courseId = firstCourse.id
                                    )
                                }
                                actDefaultPercentage(firstCourse.id, gradeId)
                                loadTypeGradeFromCourse(firstCourse.id)
                            } else {
                                _uiState.update { it.copy(courses = courses) }
                                getCourseFromId(courseId)
                            }
                        } else {
                            _uiState.update { it.copy(courses = courses) }
                        }
                    }
                    is Resource.Loading -> { }
                    is Resource.Error -> {
                        Log.e("EditGradeViewModel", "Error getCoursesFromSemesterUseCase: ${result.message}")
                    }
                }
            }
        }
    }
}
