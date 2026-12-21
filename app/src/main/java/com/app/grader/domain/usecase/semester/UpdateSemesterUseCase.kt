package com.app.grader.domain.usecase.semester

import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.Resource
import com.app.grader.domain.model.SemesterModel
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class UpdateSemesterUseCase @Inject constructor(
    private val repository: LocalStorageRepository
) {
    operator fun invoke(semesterModel: SemesterModel): Flow<Resource<Unit>> = flow {
        try {
            emit(Resource.Loading())
            if (repository.updateSemester(semesterModel)){
                emit(
                    Resource.Success(data = Unit)
                )
            } else {
                emit(
                    Resource.Error("Update semester Error")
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