package com.app.grader.domain.usecase.grade

import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.model.Resource
import com.app.grader.domain.policy.GradeRules
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class SaveGradeUseCase @Inject constructor(
    private val repository: LocalStorageRepository,
    private val gradeRules: GradeRules
) {
    operator fun invoke(gradeModel: GradeModel): Flow<Resource<Long>> = flow {
        try {
            emit(Resource.Loading())
            val currentSum = repository.getTotalPercentageFromCourse(gradeModel.courseId).getPercentage()
            gradeRules.validateSumNotExceed100(currentSum, gradeModel.weight.getPercentage())
            val data = repository.saveGrade(gradeModel)
            if (data.toInt() != -1){
                emit(
                    Resource.Success(data = data)
                )
            } else {
                emit(
                    Resource.Error("Save grade Error")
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
}