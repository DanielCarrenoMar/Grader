package com.app.grader.domain.usecase.subGrade

import com.app.grader.domain.model.Resource
import com.app.grader.domain.model.SubGradeModel
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class SaveSubGradeUseCase @Inject constructor(
    private val repository: LocalStorageRepository
) {
    operator fun invoke(subGradeModel: SubGradeModel): Flow<Resource<Long>> = flow {
        try {
            emit(Resource.Loading())
            val data = repository.saveSubGrade(subGradeModel)
            if (data.toInt() != -1){
                emit(
                    Resource.Success(data = data)
                )
            } else {
                emit(
                    Resource.Error("Save subGrade Error")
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