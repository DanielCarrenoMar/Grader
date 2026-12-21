package com.app.grader.domain.usecase.typeGrade

import com.app.grader.domain.model.Resource
import com.app.grader.domain.model.TypeGradeModel
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class SaveTypeGradeUseCase @Inject constructor(
    private val repository: LocalStorageRepository
) {
    operator fun invoke(
        title: String,
        max: Int,
        minToPass: Double?,
        isDirectPercentage: Boolean = false,
    ): Flow<Resource<Long>> = flow {
        try {
            emit(Resource.Loading())
            val trimmedTitle = title.trim()
            require(trimmedTitle.isNotEmpty()) { "El nombre de la escala es obligatorio." }
            require(max > 0) { "La nota máxima debe ser mayor que 0." }
            if (minToPass != null) {
                require(minToPass in 0.0..max.toDouble()) {
                    "El mínimo para aprobar debe estar entre 0 y $max."
                }
            }
            val id = repository.saveTypeGrade(
                TypeGradeModel(
                    id = 0,
                    title = trimmedTitle,
                    max = max,
                    minToPass = minToPass,
                    isFromSystem = false,
                    isDirectPercentage = isDirectPercentage,
                )
            )
            emit(Resource.Success(id))
        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Error al crear la escala"))
        }
    }
}
