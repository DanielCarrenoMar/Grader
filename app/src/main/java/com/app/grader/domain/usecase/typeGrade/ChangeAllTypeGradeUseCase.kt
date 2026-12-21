package com.app.grader.domain.usecase.typeGrade

import com.app.grader.domain.model.Resource
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class ChangeAllTypeGradeUseCase @Inject constructor(
    private val repository: LocalStorageRepository
) {
    operator fun invoke(
        isDirectPercentage: Boolean,
    ): Flow<Resource<Unit>> = flow {
        try {
            emit(Resource.Loading())
            repository.updateTypeGradeConfigurationForAll(isDirectPercentage)
            emit(Resource.Success(Unit))
        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Unknown Error"))
        }
    }
}
