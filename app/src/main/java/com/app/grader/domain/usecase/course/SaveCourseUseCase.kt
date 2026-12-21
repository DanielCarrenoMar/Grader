package com.app.grader.domain.usecase.course

import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.Resource
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class SaveCourseUseCase @Inject constructor(
    private val repository: LocalStorageRepository,
    private val appConfigRepository: AppConfigRepository
) {
    operator fun invoke(courseModel: CourseModel): Flow<Resource<Long>> = flow {
        try {
            emit(Resource.Loading())
            val data = repository.saveCourse(
                courseModel.copy(
                    typeGradeId = resolveTypeGradeId(courseModel.typeGradeId)
                )
            )
            if (data.toInt() != -1){
                emit(
                    Resource.Success(data = data)
                )
            } else {
                emit(
                    Resource.Error("Save course Error")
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

    private fun resolveTypeGradeId(typeGradeId: Int): Int {
        if (typeGradeId > 0) return typeGradeId
        return appConfigRepository.getDefaultTypeGradeId()
    }
}