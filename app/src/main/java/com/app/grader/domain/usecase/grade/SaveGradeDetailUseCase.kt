package com.app.grader.domain.usecase.grade

import com.app.grader.domain.model.GradeDetailModel
import com.app.grader.domain.model.Resource
import com.app.grader.domain.policy.GradeRules
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class SaveGradeDetailUseCase @Inject constructor(
    private val repository: LocalStorageRepository,
    private val gradeRules: GradeRules,
) {
    operator fun invoke(gradeDetailModel: GradeDetailModel): Flow<Resource<Unit>> = flow {
        try {
            emit(Resource.Loading())
            val currentSum = repository.getTotalPercentageFromCourse(gradeDetailModel.courseId).getPercentage()
            gradeRules.validateSumNotExceed100(currentSum, gradeDetailModel.weight.getPercentage())
            val gradeId = repository.saveGradeWithSubGrades(gradeDetailModel)
            if (gradeId.toInt() == -1) {
                emit(Resource.Error("Error al guardar calificación"))
                return@flow
            }
            emit(Resource.Success(Unit))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Unknown Error"))
        }
    }
}
