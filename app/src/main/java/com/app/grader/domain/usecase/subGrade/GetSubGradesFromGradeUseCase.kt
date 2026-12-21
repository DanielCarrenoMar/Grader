package com.app.grader.domain.usecase.subGrade

import com.app.grader.domain.model.Resource
import com.app.grader.domain.model.SubGradeModel
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class GetSubGradesFromGradeUseCase @Inject constructor(
    private val repository: LocalStorageRepository
) {
    operator fun invoke(gradeId: Int): Flow<Resource<List<SubGradeModel>>> = flow {
        try {
            emit(Resource.Loading())
            emit(
                Resource.Success(
                    data = repository.getSubGradesFromGrade(gradeId)
                )
            )
        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {
            emit(
                Resource.Error(e.message ?: "Unknown Error")
            )
        }
    }
}