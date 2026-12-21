package com.app.grader.domain.usecase.course

import com.app.grader.domain.model.CourseStatisticsModel
import com.app.grader.domain.model.Resource
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class GetCourseStatisticsUseCase @Inject constructor(
    private val repository: LocalStorageRepository,
) {
    operator fun invoke(courseId: Int): Flow<Resource<CourseStatisticsModel>> = flow {
        try {
            emit(Resource.Loading())
            emit(Resource.Success(repository.getCourseStatistics(courseId)))
        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Unknown Error"))
        }
    }
}
