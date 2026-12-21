package com.app.grader.domain.usecase.typeGrade

import com.app.grader.domain.model.Resource
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class UpdateTypeGradeUseCase @Inject constructor(
    private val repository: LocalStorageRepository
) {
    operator fun invoke(
        typeGradeId: Int,
        title: String,
        max: Int,
        minToPass: Double?,
    ): Flow<Resource<Boolean>> = flow {
        try {
            emit(Resource.Loading())
            val existing = repository.getTypeGradeById(typeGradeId)
                ?: throw IllegalArgumentException("No se encontró la escala seleccionada.")
            require(!existing.isFromSystem) { "No se pueden editar las escalas del sistema." }
            val trimmedTitle = title.trim()
            require(trimmedTitle.isNotEmpty()) { "El nombre de la escala es obligatorio." }
            require(max > 0) { "La nota máxima debe ser mayor que 0." }
            if (minToPass != null) {
                require(minToPass in 0.0..max.toDouble()) {
                    "El mínimo para aprobar debe estar entre 0 y $max."
                }
            }
            val updated = repository.updateTypeGrade(
                existing.copy(
                    title = trimmedTitle,
                    max = max,
                    minToPass = minToPass,
                )
            )
            emit(Resource.Success(updated))
        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Error al actualizar la escala"))
        }
    }
}
