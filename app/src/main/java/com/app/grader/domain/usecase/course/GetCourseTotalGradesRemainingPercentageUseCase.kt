package com.app.grader.domain.usecase.course

import com.app.grader.domain.model.Resource
import com.app.grader.domain.repository.LocalStorageRepository
import com.app.grader.domain.types.Percentage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class GetCourseTotalGradesRemainingPercentageUseCase @Inject constructor(
    private val repository: LocalStorageRepository
) {
    operator fun invoke(courseId: Int): Flow<Resource<Percentage>> = flow {
        try {
            emit(Resource.Loading())
            val totalPercentage = repository.getTotalPercentageFromCourse(courseId)
            val remaining = Percentage(100.0 - totalPercentage.getPercentage())
            emit(Resource.Success(data = remaining))
        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Unknown Error"))
        }
    }
}
