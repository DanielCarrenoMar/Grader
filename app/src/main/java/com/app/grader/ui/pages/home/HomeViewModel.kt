package com.app.grader.ui.pages.home

import androidx.compose.runtime.mutableStateOf
import com.app.grader.core.audio.SoundEffectManager
import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.types.CourseCardType
import com.app.grader.domain.types.cardTypeFromCourse
import com.app.grader.domain.usecase.course.DeleteCourseByIdUseCase
import com.app.grader.domain.usecase.course.GetCoursesFromSemesterUseCase
import com.app.grader.domain.usecase.grade.GetGradesFromSemesterUseCase
import com.app.grader.domain.usecase.semester.GetAverageFromSemesterUseCase
import com.app.grader.ui.sharedViewModels.SemesterViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    getCoursesFromSemesterUseCase: GetCoursesFromSemesterUseCase,
    deleteCourseByIdUseCase: DeleteCourseByIdUseCase,
    getGradesFromSemesterUseCase: GetGradesFromSemesterUseCase,
    getAverageFromSemesterUseCase: GetAverageFromSemesterUseCase,
    appConfigRepository: AppConfigRepository,
    private val soundEffectManager: SoundEffectManager,
) : SemesterViewModel(
    getCoursesFromSemesterUseCase,
    deleteCourseByIdUseCase,
    getGradesFromSemesterUseCase,
    getAverageFromSemesterUseCase,
    appConfigRepository
) {
    private var hasLoadedInitialCourseStates = false
    private val lastKnownCourseStates = mutableMapOf<Int, CourseCardType>()
    private var transitionCounter = 0L

    private val _changedCourseStateTokens = mutableStateOf<Map<Int, Long>>(emptyMap())
    val changedCourseStateTokens = _changedCourseStateTokens

    override fun onCoursesUpdated(courses: List<CourseModel>) {
        val currentStates = courses.associate { it.id to cardTypeFromCourse(it) }
        if (!hasLoadedInitialCourseStates) {
            lastKnownCourseStates.clear()
            lastKnownCourseStates.putAll(currentStates)
            hasLoadedInitialCourseStates = true
            return
        }

        val updatedTokens = _changedCourseStateTokens.value.toMutableMap()
        var approvedTransitionDetected = false
        var finishedTransitionDetected = false

        currentStates.forEach { (courseId, newState) ->
            val previousState = lastKnownCourseStates[courseId]
            if (previousState != null && previousState != newState) {
                transitionCounter += 1L
                updatedTokens[courseId] = transitionCounter
                when (newState) {
                    CourseCardType.Finish -> finishedTransitionDetected = true
                    CourseCardType.Pass -> approvedTransitionDetected = true
                    else -> {}
                }
            }
        }

        val activeIds = currentStates.keys
        lastKnownCourseStates.keys.retainAll(activeIds)
        lastKnownCourseStates.putAll(currentStates)
        updatedTokens.keys.retainAll(activeIds)

        _changedCourseStateTokens.value = updatedTokens

        if (finishedTransitionDetected) {
            soundEffectManager.playCourseFinished()
        } else if (approvedTransitionDetected) {
            soundEffectManager.playCourseApproved()
        }
    }

    fun consumeCourseTransition(courseId: Int, token: Long) {
        val current = _changedCourseStateTokens.value
        if (current[courseId] == token) {
            _changedCourseStateTokens.value = current - courseId
        }
    }
}
