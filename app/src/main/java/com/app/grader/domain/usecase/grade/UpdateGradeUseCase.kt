package com.app.grader.domain.usecase.grade

import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.model.Resource
import com.app.grader.domain.policy.GradeRules
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class UpdateGradeUseCase @Inject constructor(
    private val repository: LocalStorageRepository,
    private val gradeRules: GradeRules
) {
    operator fun invoke(gradeModel: GradeModel): Flow<Resource<Unit>> = flow {
        try {
            emit(Resource.Loading())
            val currentSumWithoutThis = repository.getGradesFromCourse(gradeModel.courseId)
                .filter { it.id != gradeModel.id }
                .sumOf { it.weight.getPercentage() }
            gradeRules.validateSumNotExceed100(currentSumWithoutThis, gradeModel.weight.getPercentage())
            if (repository.updateGrade(gradeModel)){
                emit(
                    Resource.Success(data = Unit)
                )
            } else {
                emit(
                    Resource.Error("Update grade Error")
                )
            }
        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {
            emit(
                Resource.Error(e.message ?: "Unknown Error")
            )
        }
    }

    operator fun invoke(grades: List<GradeModel>): Flow<Resource<Unit>> = flow {
        try {
            emit(Resource.Loading())
            if (grades.isNotEmpty()) {
                repository.updateGrades(grades)
            }
            emit(Resource.Success(data = Unit))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Unknown Error"))
        }
    }
}