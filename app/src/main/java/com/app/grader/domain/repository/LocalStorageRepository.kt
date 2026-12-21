package com.app.grader.domain.repository

import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.model.CourseModel
import kotlinx.coroutines.flow.Flow
import com.app.grader.domain.model.CourseStatisticsModel
import com.app.grader.domain.model.GradeDetailModel
import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.model.SemesterModel
import com.app.grader.domain.model.SemesterStatisticsModel
import com.app.grader.domain.model.SubGradeModel
import com.app.grader.domain.model.TypeGradeModel
import com.app.grader.domain.types.GradeValue
import com.app.grader.domain.types.Percentage

interface LocalStorageRepository {
    suspend fun saveSemester(semesterModel: SemesterModel): Long
    suspend fun deleteAllSemesters(): Int
    suspend fun deleteSemesterById(semesterId: Int): Boolean
    suspend fun getAllSemesters(): List<SemesterModel>
    suspend fun getSemesterById(semesterId: Int): SemesterModel?
    suspend fun getAverageFromSemester(semesterId: Int?): GradeValue
    suspend fun getSizeOfSemesters(semesterId: Int?): Int
    suspend fun getWeightOfSemester(semesterId: Int?): Int
    suspend fun updateSemester(semesterModel: SemesterModel): Boolean
    suspend fun transferSemesterToSemester(semesterIdSender: Int?, semesterIdReceiver: Int?): Int

    suspend fun getTotalSemestersStatistics(averageCourseRounded: Boolean): SemesterStatisticsModel

    suspend fun getAverageFromCourse(courseId:Int) : GradeValue
    suspend fun getTotalPercentageFromCourse(courseId:Int) : Percentage
    suspend fun getCourseStatistics(courseId: Int): CourseStatisticsModel
    suspend fun saveCourse(courseModel: CourseModel): Long
    suspend fun deleteAllCourses() : Int
    suspend fun deleteAllCoursesFromSemester(semesterId: Int?): Int
    suspend fun deleteCourseById(courseId: Int): Boolean
    suspend fun getAllCourses(): List<CourseModel>
    suspend fun getCoursesFromSemester(semesterId: Int?): List<CourseModel>
    suspend fun getCourseById(courseId: Int):CourseModel?
    /**
     * Actualiza la informacion de una asignatura guiandose por el id
     */
    suspend fun updateCourse(courseModel: CourseModel): Boolean

    suspend fun updateTypeGradeForAllCourses(typeGradeId: Int): Int
    suspend fun reassignCoursesTypeGrade(oldTypeGradeId: Int, newTypeGradeId: Int): Int

    suspend fun getAllTypeGrades(): List<TypeGradeModel>
    suspend fun getTypeGradeById(typeGradeId: Int): TypeGradeModel?
    suspend fun getTypeGradeFromCourse(courseId: Int): TypeGradeModel?
    suspend fun saveTypeGrade(typeGradeModel: TypeGradeModel): Long
    suspend fun updateTypeGrade(typeGradeModel: TypeGradeModel): Boolean
    suspend fun updateTypeGradeConfigurationForAll(isDirectPercentage: Boolean): Int
    suspend fun updateTypeGradeMinToPass(typeGradeId: Int, minToPass: Double?): Boolean
    suspend fun deleteTypeGradeById(typeGradeId: Int): Boolean
    suspend fun deleteTypeGradeAndReassign(typeGradeId: Int, fallbackTypeGradeId: Int): Boolean

    /**
     * Si existe devuelve un CoruseModel sino devuelve null
     */
    suspend fun getGradesFromCourse(courseId: Int): List<GradeModel>
    suspend fun getGradesFromSemester(semesterId: Int?): List<GradeModel>
    suspend fun getGradesFromSemesterLessThan(semesterId: Int?): List<GradeModel>
    suspend fun saveGrade(gradeModel: GradeModel): Long
    suspend fun saveGradeWithSubGrades(gradeDetailModel: GradeDetailModel): Long
    suspend fun deleteAllGrades(): Int
    suspend fun deleteAllGradesFromCourse(courseId: Int): Int
    suspend fun deleteGradeById(gradeId: Int): Boolean
    suspend fun getAllGrades(): List<GradeModel>
    suspend fun getGradeById(gradeId: Int): GradeModel?
    suspend fun updateGrade(gradeModel: GradeModel): Boolean
    suspend fun updateGradeWithSubGrades(gradeDetailModel: GradeDetailModel): Boolean
    suspend fun updateGrades(grades: List<GradeModel>): Int

    suspend fun getSubGradesFromGrade(gradeId: Int): List<SubGradeModel>
    suspend fun saveSubGrade(subGradeModel: SubGradeModel): Long
    suspend fun deleteAllSubGrades(): Int
    suspend fun deleteAllSubGradesFromGrade(gradeId: Int): Int
    suspend fun deleteSubGradeById(subGradeId: Int): Boolean
    suspend fun getSubGradeById(subGradeId: Int): SubGradeModel?
    suspend fun updateSubGrade(subGradeModel: SubGradeModel): Boolean

    suspend fun getAllThemePalettes(): List<AppColorPalette>
    fun observeAllThemePalettes(): Flow<List<AppColorPalette>>
    suspend fun getThemePaletteById(paletteId: Int): AppColorPalette?
    fun observeThemePaletteById(paletteId: Int): Flow<AppColorPalette?>
    suspend fun saveThemePalette(palette: AppColorPalette): Long
    suspend fun updateThemePalette(palette: AppColorPalette): Boolean
    suspend fun deleteThemePaletteById(paletteId: Int): Boolean
}