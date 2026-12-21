package com.app.grader.ui.sharedViewModels

import android.util.Log
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.model.Resource
import com.app.grader.domain.types.GradeValue
import com.app.grader.domain.usecase.course.DeleteCourseByIdUseCase
import com.app.grader.domain.usecase.course.GetCoursesFromSemesterUseCase
import com.app.grader.domain.usecase.grade.GetGradesFromSemesterUseCase
import com.app.grader.domain.usecase.semester.GetAverageFromSemesterUseCase
import kotlinx.coroutines.launch

open class SemesterViewModel(
    protected val getCoursesFromSemesterUseCase: GetCoursesFromSemesterUseCase,
    protected val deleteCourseByIdUseCase: DeleteCourseByIdUseCase,
    protected val getGradesFromSemesterUseCase: GetGradesFromSemesterUseCase,
    protected val getAverageFromSemesterUseCase: GetAverageFromSemesterUseCase,
    val appConfigRepository: com.app.grader.domain.repository.AppConfigRepository
): ViewModel() {
    private val _totalAverage = mutableStateOf(GradeValue())
    val totalAverage = _totalAverage

    private val _totalWeight = mutableIntStateOf(0)
    val totalWeight = _totalWeight

    private val _totalCourses = mutableIntStateOf(0)
    val totalCourses = _totalCourses

    private val _deleteCourse = mutableStateOf(CourseModel.DEFAULT)
    val deleteCourse = _deleteCourse

    private val _courses = mutableStateOf<List<CourseModel>>(emptyList())
    val courses = _courses

    private val _isLoading = mutableStateOf(true)
    val isLoading = _isLoading

    private val _isDeleting = mutableStateOf(false)
    val isDeleting = _isDeleting

    private val _grades = mutableStateOf<List<GradeModel>>(emptyList())
    val grades = _grades

    fun selectDeleteCourse(courseModel: CourseModel){
        _deleteCourse.value = courseModel
    }

    fun deleteSelectedCourse(onDeleteAction : () -> Unit = {}) {
        // Guard against duplicate delete while a delete is in flight.
        if (_isDeleting.value) return
        if (_deleteCourse.value.id == -1) return
        _isDeleting.value = true
        viewModelScope.launch {
            deleteCourseByIdUseCase(_deleteCourse.value.id).collect{ result ->
                when (result){
                    is Resource.Success -> {
                        _isDeleting.value = false
                        onDeleteAction()
                    }
                    is Resource.Loading -> {}
                    is Resource.Error -> {
                        _isDeleting.value = false
                        Log.e("SemesterViewModel", "Error deleteSelectedCourse: ${result.message}")
                    }
                }
            }
        }
    }

    fun getCoursesAndCalTotalAverageFromSemester(semesterId: Int?){
        getCoursesFromSemester(semesterId)
        calTotalAverage(semesterId)
    }

    private fun calTotalAverage(semesterId: Int?){
        viewModelScope.launch {
            getAverageFromSemesterUseCase(semesterId).collect{ result ->
                when (result){
                    is Resource.Success -> {
                        _totalAverage.value = result.data!!
                    }
                    is Resource.Loading -> {}
                    is Resource.Error -> {
                        Log.e("SemesterViewModel", "Error calTotalAverage: ${result.message}")
                    }
                }
            }
        }
    }

    protected open fun onCoursesUpdated(courses: List<CourseModel>) {}

    private fun getCoursesFromSemester(semesterId: Int?) {
        viewModelScope.launch {
            getCoursesFromSemesterUseCase(semesterId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val loadedCourses = result.data!!
                        _courses.value = loadedCourses
                        _totalCourses.intValue = loadedCourses.size
                        _totalWeight.intValue = loadedCourses.sumOf { it.uc }
                        _isLoading.value = false
                        onCoursesUpdated(loadedCourses)
                    }
                    is Resource.Loading -> { _isLoading.value = true }
                    is Resource.Error -> {
                        Log.e("SemesterViewModel", "Error getAllcourse: ${result.message}")
                    }
                }
            }
        }
    }

    fun getGradeFromSemester(semesterId: Int?) {
        viewModelScope.launch {
            getGradesFromSemesterUseCase(semesterId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        _grades.value = result.data!!
                    }
                    is Resource.Loading -> {}
                    is Resource.Error -> {
                        Log.e("SemesterViewModel", "Error getAllGrades: ${result.message}")
                    }
                }
            }
        }
    }
}