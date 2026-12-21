package com.app.grader.domain.usecase.course

import com.app.grader.domain.model.Resource
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class UpdateTypeGradeForAllCoursesUseCase @Inject constructor(
    private val repository: LocalStorageRepository
) {
    operator fun invoke(typeGradeId: Int): Flow<Resource<Unit>> = flow {
        try {
            emit(Resource.Loading())
            repository.updateTypeGradeForAllCourses(typeGradeId)
            emit(Resource.Success(data = Unit))
        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Unknown Error"))
        }
    }
}
