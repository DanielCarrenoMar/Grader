package com.app.grader.domain.usecase.course

import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.Resource
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class UpdateCourseUseCase @Inject constructor(
    private val repository: LocalStorageRepository
) {
    operator fun invoke(courseModel: CourseModel): Flow<Resource<Unit>> = flow {
        try {
            emit(Resource.Loading())
            if (repository.updateCourse(courseModel)){
                emit(
                    Resource.Success(data = Unit)
                )
            } else {
                emit(
                    Resource.Error("Update course Error")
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