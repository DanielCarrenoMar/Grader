package com.app.grader.core.navigation

import com.app.grader.domain.model.CourseModel
import kotlinx.serialization.Serializable

@Serializable
object Home

@Serializable
object AllGrades

@Serializable
object Config

@Serializable
object ThemePalette

@Serializable
data class EditThemePalette(val paletteId: Int)

@Serializable
object TypeGrades

@Serializable
data class EditTypeGrade(val typeGradeId: Int)

@Serializable
object BackupAndSync

@Serializable
object InitialConfig

@Serializable
object Record

@Serializable
data class RecordSemester(val semesterId: Int)

@Serializable
data class Course(val courseId: Int)

@Serializable
object TransferSemester

@Serializable
data class EditSemester(val semesterId: Int)
@Serializable
data class EditCourse(val semesterId: Int, val courseId: Int)

@Serializable
data class EditGrade(val semesterId: Int, val courseId: Int, val gradeId: Int)


