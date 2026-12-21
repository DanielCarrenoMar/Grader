package com.app.grader.domain.usecase.subGrade

import com.app.grader.domain.model.Resource
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class DeleteSubGradeByIdUseCase  @Inject constructor(
    private val repository: LocalStorageRepository
) {
    operator fun invoke(subGradeId: Int): Flow<Resource<Unit>> = flow {
        try {
            emit(Resource.Loading())
            if (repository.deleteSubGradeById(subGradeId)){
                emit(
                    Resource.Success(Unit)
                )
            }else{
                emit(
                    Resource.Error("Delete subGrade id: $subGradeId Error")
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