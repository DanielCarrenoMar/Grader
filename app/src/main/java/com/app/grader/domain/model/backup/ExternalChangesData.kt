package com.app.grader.domain.model.backup

import kotlinx.serialization.Serializable

/**
 * Contrato del archivo `Grader/data/external_changes.json` en Google Drive.
 * Pre-creado por Grader para mantener compatibilidad con el scope `drive.file`:
 * aplicaciones externas pueden agregar operaciones al arreglo [operations],
 * y Grader las valida, aplica y mueve a [processedOperations] en la siguiente sincronización.
 */
@Serializable
data class ExternalChangesFile(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val description: String = DEFAULT_DESCRIPTION,
    val operations: List<ExternalChangeOperation> = emptyList(),
    val processedOperations: List<ProcessedExternalOperation> = emptyList(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val MAX_PROCESSED_HISTORY = 200
        const val DEFAULT_DESCRIPTION =
            "Append operations to 'operations' to add, update, or delete semesters, courses, grades, or sub-grades. Grader processes them on next sync."
    }
}

@Serializable
enum class ExternalOperationAction {
    ADD_SEMESTER,
    UPDATE_SEMESTER,
    DELETE_SEMESTER,
    ADD_COURSE,
    UPDATE_COURSE,
    DELETE_COURSE,
    ADD_GRADE,
    UPDATE_GRADE,
    DELETE_GRADE,
    ADD_SUB_GRADE,
    UPDATE_SUB_GRADE,
    DELETE_SUB_GRADE,
}

@Serializable
data class ExternalChangeOperation(
    val opId: String,
    val timestampEpochMillis: Long = 0L,
    val sourceApp: String = "external",
    val action: ExternalOperationAction,
    // Identificación flexible de la entidad objetivo
    val syncId: String? = null,
    val localId: Int? = null,
    // Campos de semestre
    val semesterSyncId: String? = null,
    val semesterTitle: String? = null,
    // Campos de materia
    val courseSyncId: String? = null,
    val courseTitle: String? = null,
    val uc: Int? = null,
    val typeGradeId: Int? = null,
    val typeGradeSyncId: String? = null,
    // Campos de calificación / sub-calificación
    val gradeSyncId: String? = null,
    val gradeTitle: String? = null,
    val title: String? = null,
    val description: String? = null,
    val gradePercentage: Double? = null,
    val gradeValue: Double? = null,
    val weightingPercentage: Double? = null,
)

@Serializable
enum class ExternalOperationStatus {
    APPLIED,
    REJECTED,
}

@Serializable
data class ProcessedExternalOperation(
    val opId: String,
    val action: ExternalOperationAction,
    val sourceApp: String = "external",
    val status: ExternalOperationStatus,
    val entitySyncId: String? = null,
    val processedAtEpochMillis: Long,
    val error: String? = null,
)
