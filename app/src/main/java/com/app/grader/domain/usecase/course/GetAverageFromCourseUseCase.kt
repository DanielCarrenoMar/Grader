package com.app.grader.domain.usecase.course

import com.app.grader.domain.model.Resource
import com.app.grader.domain.repository.LocalStorageRepository
import com.app.grader.domain.types.GradeValue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class GetAverageFromCourseUseCase  @Inject constructor(
    private val repository: LocalStorageRepository
) {
    operator fun invoke(courseId:Int): Flow<Resource<GradeValue?>> = flow {
        try {
            emit(Resource.Loading())
            emit(
                Resource.Success(
                    data = repository.getAverageFromCourse(courseId)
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