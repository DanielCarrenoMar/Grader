package com.app.grader.domain.usecase.typeGrade

import com.app.grader.domain.model.Resource
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.repository.LocalStorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import javax.inject.Inject

class DeleteTypeGradeByIdUseCase @Inject constructor(
    private val repository: LocalStorageRepository,
    private val appConfigRepository: AppConfigRepository,
) {
    operator fun invoke(typeGradeId: Int): Flow<Resource<Boolean>> = channelFlow {
        try {
            send(Resource.Loading())
            val existing = repository.getTypeGradeById(typeGradeId)
                ?: throw IllegalArgumentException("No se encontró la escala seleccionada.")
            require(!existing.isFromSystem) { "No se pueden eliminar las escalas del sistema." }

            val allTypeGrades = repository.getAllTypeGrades()
            val fallback = allTypeGrades.firstOrNull { it.isFromSystem && it.id != typeGradeId }
                ?: allTypeGrades.firstOrNull { it.id != typeGradeId }
                ?: throw IllegalStateException("Debe existir al menos una escala de calificación.")

            repository.reassignCoursesTypeGrade(typeGradeId, fallback.id)
            if (appConfigRepository.getDefaultTypeGradeId() == typeGradeId) {
                appConfigRepository.setDefaultTypeGradeId(fallback.id)
            }
            val deleted = repository.deleteTypeGradeById(typeGradeId)
            send(Resource.Success(deleted))
        } catch (e: Exception) {
            send(Resource.Error(e.message ?: "Error al eliminar la escala"))
        }
    }
}
