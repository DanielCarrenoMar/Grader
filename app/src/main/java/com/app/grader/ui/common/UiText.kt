package com.app.grader.ui.common

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.app.grader.R
import com.app.grader.domain.policy.GradeRules

sealed class UiText {
    data class DynamicString(val value: String) : UiText()
    data class StringResource(
        @StringRes val resId: Int,
        val args: List<Any> = emptyList(),
    ) : UiText()

    fun asString(context: Context): String = when (this) {
        is DynamicString -> value
        is StringResource -> if (args.isEmpty()) {
            context.getString(resId)
        } else {
            context.getString(resId, *args.toTypedArray())
        }
    }

    @Composable
    fun asString(): String = when (this) {
        is DynamicString -> value
        is StringResource -> if (args.isEmpty()) {
            stringResource(resId)
        } else {
            stringResource(resId, *args.toTypedArray())
        }
    }
}

private val GRADE_RANGE_REGEX = Regex("""La calificación \(([^)]+)\) debe estar entre 0 y ([^.]+)\.?""")
private val MIN_TO_PASS_RANGE_REGEX = Regex("""El mínimo para aprobar debe estar entre 0 y ([^.]+)\.?""")

fun localizeDomainError(context: Context, rawMessage: String?): String {
    if (rawMessage.isNullOrBlank()) return context.getString(R.string.error_unknown)
    if (GradeRules.isWeightingOverflow(rawMessage)) {
        return context.getString(R.string.error_weighting_overflow)
    }
    GRADE_RANGE_REGEX.matchEntire(rawMessage)?.let { match ->
        return context.getString(R.string.error_grade_range, match.groupValues[1], match.groupValues[2])
    }
    MIN_TO_PASS_RANGE_REGEX.matchEntire(rawMessage)?.let { match ->
        return context.getString(R.string.error_type_grade_min_range, match.groupValues[1])
    }
    return when (rawMessage) {
        "Error de validación" -> context.getString(R.string.error_validation)
        "La calificación debe ser un número válido." -> context.getString(R.string.error_grade_invalid_number)
        "El porcentaje debe ser un número válido." -> context.getString(R.string.error_percentage_invalid_number)
        "Selecciona una asignatura" -> context.getString(R.string.error_select_course)
        "Cargando el tipo de calificación" -> context.getString(R.string.error_loading_type_grade)
        "Save in progress" -> context.getString(R.string.error_save_in_progress)
        "Error al guardar calificación" -> context.getString(R.string.error_saving_grade)
        "Error al guardar sub-calificación" -> context.getString(R.string.error_saving_subgrade)
        "Error al eliminar sub-calificaciones" -> context.getString(R.string.error_deleting_subgrades)
        "Error al actualizar calificación" -> context.getString(R.string.error_updating_grade)
        "El peso debe ser mayor que 0" -> context.getString(R.string.error_weight_positive)
        "No hay cursos para transferir" -> context.getString(R.string.error_no_courses_to_transfer)
        "No se encontró la escala seleccionada." -> context.getString(R.string.error_scale_not_found)
        "Debe existir al menos una escala de calificación." -> context.getString(R.string.error_scale_at_least_one)
        "Error al eliminar la escala", "Error al eliminar la escala." -> context.getString(R.string.error_deleting_scale)
        "La nota máxima debe ser mayor que 0." -> context.getString(R.string.error_type_grade_max_positive)
        "Error al crear la escala", "Error al crear la escala." -> context.getString(R.string.error_creating_scale)
        "Error al actualizar la escala", "Error al actualizar la escala." -> context.getString(R.string.error_updating_scale)
        "No se pueden eliminar las escalas del sistema." -> context.getString(R.string.error_cannot_delete_system_scale)
        "El nombre de la escala es obligatorio." -> context.getString(R.string.error_type_grade_name_required)
        "La nota máxima debe ser un número entero mayor que 0." -> context.getString(R.string.error_type_grade_max_integer)
        else -> rawMessage
    }
}
