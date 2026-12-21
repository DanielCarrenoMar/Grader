package com.app.grader.ui.pages.allGrades

import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.model.Resource
import com.app.grader.domain.usecase.course.GetCoursesFromSemesterUseCase
import com.app.grader.domain.usecase.grade.DeleteGradeByIdUseCase
import com.app.grader.domain.usecase.grade.GetGradeByIdUseCase
import com.app.grader.domain.usecase.grade.GetGradesFromSemesterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AllGradesViewModel @Inject constructor(
    private val getCoursesFromSemesterUseCase: GetCoursesFromSemesterUseCase,
    private val getGradesFromSemesterUseCase: GetGradesFromSemesterUseCase,
    private val deleteGradeByIdUseCase: DeleteGradeByIdUseCase,
    private val getGradeByIdUseCase: GetGradeByIdUseCase,
) : ViewModel() {
    private val _isLoading = mutableStateOf(true)
    val isLoading: State<Boolean> = _isLoading
    private val _grades = mutableStateOf<List<List<GradeModel>>>(emptyList())
    val grades: State<List<List<GradeModel>>> = _grades
    private val _courses = mutableStateOf<List<CourseModel>>(emptyList())
    val courses: State<List<CourseModel>> = _courses
    private val _showGrade = mutableStateOf(GradeModel())
    val showGrade: State<GradeModel> = _showGrade

    private val _isDeleting = mutableStateOf(false)
    val isDeleting: State<Boolean> = _isDeleting

    fun deleteGradeFromId(gradeId: Int, onComplete: () -> Unit = {}) {
        // Guard against duplicate delete while a delete is in flight.
        if (_isDeleting.value) return
        _isDeleting.value = true
        viewModelScope.launch {
            deleteGradeByIdUseCase(gradeId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        _isDeleting.value = false
                        getAllGradesWithCourses()
                        onComplete()
                    }
                    is Resource.Loading -> Unit
                    is Resource.Error -> {
                        _isDeleting.value = false
                        Log.e("AllGradesViewModel", "Error deleteGradeFromId: ${result.message}")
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
                    is Resource.Loading -> Unit
                    is Resource.Error -> {
                        Log.e("AllGradesViewModel", "Error getGradeByIdUseCase: ${result.message}")
                    }
                }
            }
        }
    }

    fun getAllGradesWithCourses() {
        _isLoading.value = true
        viewModelScope.launch {
            getCoursesFromSemesterUseCase(null).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val courses = result.data.orEmpty()
                        _courses.value = courses
                        if (courses.isEmpty()) {
                            _grades.value = emptyList()
                            _isLoading.value = false
                            return@collect
                        }

                        getGradesFromSemesterUseCase(null).collect { gradesResult ->
                            when (gradesResult) {
                                is Resource.Success -> {
                                    val gradesByCourseId = gradesResult.data.orEmpty().groupBy { it.courseId }
                                    _grades.value = courses.map { course ->
                                        gradesByCourseId[course.id].orEmpty()
                                    }
                                    _isLoading.value = false
                                }
                                is Resource.Loading -> Unit
                                is Resource.Error -> {
                                    Log.e(
                                        "AllGradesViewModel",
                                        "Error getGradesFromSemester: ${gradesResult.message}"
                                    )
                                    _grades.value = List(courses.size) { emptyList() }
                                    _isLoading.value = false
                                }
                            }
                        }
                    }
                    is Resource.Loading -> Unit
                    is Resource.Error -> {
                        Log.e("AllGradesViewModel", "Error getCoursesFromSemester: ${result.message}")
                        _isLoading.value = false
                    }
                }
            }
        }
    }
}
