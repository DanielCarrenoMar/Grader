package com.app.grader.domain.usecase.subGrade

import com.app.grader.domain.model.Resource
import com.app.grader.domain.model.SubGradeModel
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class UpdateSubGradeUseCase @Inject constructor(
    private val repository: LocalStorageRepository
) {
    operator fun invoke(subGradeModel: SubGradeModel): Flow<Resource<Unit>> = flow {
        try {
            emit(Resource.Loading())
            if (repository.updateSubGrade(subGradeModel)){
                emit(
                    Resource.Success(data = Unit)
                )
            } else {
                emit(
                    Resource.Error("Update subGrade Error")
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