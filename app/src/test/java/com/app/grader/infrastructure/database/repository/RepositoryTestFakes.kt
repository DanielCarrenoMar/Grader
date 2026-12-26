package com.app.grader.infrastructure.database.repository

import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.repository.AppConfigRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import com.app.grader.domain.types.ThemeType
import com.app.grader.infrastructure.database.dao.ThemePaletteDao
import com.app.grader.infrastructure.database.entitites.ThemePaletteEntity
import com.app.grader.infrastructure.database.dao.CalculatedCourse
import com.app.grader.infrastructure.database.dao.CalculatedGrade
import com.app.grader.infrastructure.database.dao.CourseAverage
import com.app.grader.infrastructure.database.dao.CourseDao
import com.app.grader.infrastructure.database.dao.CourseStatistics
import com.app.grader.infrastructure.database.dao.GradeDao
import com.app.grader.infrastructure.database.dao.SemesterDao
import com.app.grader.infrastructure.database.dao.SemesterStatistics
import com.app.grader.infrastructure.database.dao.SemesterSummaryRow
import com.app.grader.infrastructure.database.dao.SubGradeCalculate
import com.app.grader.infrastructure.database.dao.SubGradeDao
import com.app.grader.infrastructure.database.dao.TypeGradeDao
import com.app.grader.infrastructure.database.entitites.CourseEntity
import com.app.grader.infrastructure.database.entitites.GradeEntity
import com.app.grader.infrastructure.database.entitites.SemesterEntity
import com.app.grader.infrastructure.database.entitites.SubGradeEntity
import com.app.grader.infrastructure.database.entitites.TypeGradeEntity

internal class FakeSemesterDao : SemesterDao {
    var averageBySemesterId: MutableMap<Int?, Double?> = mutableMapOf()
    val getAverageCalls: MutableList<Int?> = mutableListOf()

    override suspend fun getAllSemesters(): List<SemesterEntity> = emptyList()
    override suspend fun getAllSemestersWithSummary(): List<SemesterSummaryRow> = emptyList()
    override suspend fun insertSemester(semester: SemesterEntity): Long = 0L
    override suspend fun replaceSemesters(semesters: List<SemesterEntity>): List<Long> = semesters.map { 0L }
    override suspend fun updateSemesterById(semesterId: Int, title: String, updatedAt: Long): Int = 0
    override suspend fun getSyncIdById(semesterId: Int): String? = null
    override suspend fun getAllSyncIds(): List<String> = emptyList()
    override suspend fun deleteAllSemesters(): Int = 0
    override suspend fun deleteSemesterById(semesterId: Int): Int = 0
    override suspend fun resetIncrementalSemester() = Unit
    override suspend fun getSemesterById(semesterId: Int): SemesterEntity? = null
    override suspend fun getCoursesCountById(semesterId: Int?): Int = 0
    override suspend fun getSemesterUCSum(semesterId: Int?): Int = 0

    override suspend fun getAverageFromSemester(semesterId: Int?): Double? {
        getAverageCalls.add(semesterId)
        return averageBySemesterId[semesterId]
    }

    override suspend fun getSemestersStatistics(averageCoursesRounded: Boolean): SemesterStatistics =
        SemesterStatistics(totalCourses = 0, totalWeight = 0, totalAverage = null)

    override suspend fun transferSemesterToSemester(semesterIdSender: Int?, semesterIdReceiver: Int?, updatedAt: Long): Int = 0
}

internal class FakeCourseDao : CourseDao {
    var courseStatisticsById: MutableMap<Int, CourseStatistics> = mutableMapOf()
    var coursesById: MutableMap<Int, CalculatedCourse> = mutableMapOf()
    var coursesBySemesterId: MutableMap<Int?, List<CalculatedCourse>> = mutableMapOf()
    val getCourseStatisticsCalls: MutableList<Int> = mutableListOf()

    override suspend fun getAllCourses(): List<CalculatedCourse> = coursesById.values.toList()

    override suspend fun getAllCoursesFromSemesterId(semesterId: Int?): List<CalculatedCourse> =
        coursesBySemesterId[semesterId].orEmpty()

    override suspend fun getCourseFromId(courseId: Int): CalculatedCourse? = coursesById[courseId]

    override suspend fun getAverageFromCourse(courseId: Int): CourseAverage = CourseAverage(average = null)

    override suspend fun getTotalPercentageFromCourse(courseId: Int): Double? = null

    override suspend fun getCourseStatistics(courseId: Int): CourseStatistics {
        getCourseStatisticsCalls.add(courseId)
        return courseStatisticsById[courseId]
            ?: error("No fake CourseStatistics configured for courseId=$courseId")
    }

    override suspend fun getAllRawCourses(): List<CourseEntity> = emptyList()
    override suspend fun getSyncIdById(courseId: Int): String? = null
    override suspend fun getSyncIdsFromSemesterId(semesterId: Int?): List<String> = emptyList()
    override suspend fun getSyncIdsByTypeGradeId(typeGradeId: Int): List<String> = emptyList()
    override suspend fun getAllSyncIds(): List<String> = emptyList()
    override suspend fun insertCourse(course: CourseEntity): Long = 0L
    override suspend fun replaceCourses(courses: List<CourseEntity>): List<Long> = courses.map { 0L }
    override suspend fun updateCourseById(courseId: Int, title: String, uc: Int, typeGradeId: Int, updatedAt: Long): Int = 0
    override suspend fun updateTypeGradeForAllCourses(typeGradeId: Int, updatedAt: Long): Int = 0
    override suspend fun reassignCoursesTypeGrade(oldTypeGradeId: Int, newTypeGradeId: Int, updatedAt: Long): Int = 0
    override suspend fun deleteAllCourses(): Int = 0
    override suspend fun deleteAllCoursesFromSemesterId(semesterId: Int?): Int = 0
    override suspend fun resetIncrementalCourse() = Unit
    override suspend fun deleteCourseFromId(courseId: Int): Int = 0
}

internal class FakeGradeDao : GradeDao {
    var sumPercentageByCourseId: MutableMap<Int, Double?> = mutableMapOf()
    var gradesById: MutableMap<Int, CalculatedGrade> = mutableMapOf()
    var nextInsertId: Long = 1L
    var updateResult: Int = 1

    val insertedGrades: MutableList<GradeEntity> = mutableListOf()
    val updatedGrades: MutableList<UpdatedGradeCall> = mutableListOf()

    data class UpdatedGradeCall(
        val gradeId: Int,
        val title: String,
        val description: String,
        val gradePercentage: Double?,
        val weightingPercentage: Double,
    )

    override suspend fun getAllGrades(): List<CalculatedGrade> = gradesById.values.toList()
    override suspend fun getAllRawGrades(): List<GradeEntity> = insertedGrades.toList()
    override suspend fun replaceGrades(grades: List<GradeEntity>): List<Long> = grades.map { 0L }
    override suspend fun getGradesFromCourseId(courseId: Int): List<CalculatedGrade> = emptyList()
    override suspend fun getGradesFromSemesterId(semesterId: Int?): List<CalculatedGrade> = emptyList()
    override suspend fun getGradesFromSemesterLessThanId(semesterId: Int?): List<CalculatedGrade> = emptyList()

    override suspend fun insertGrade(grades: GradeEntity): Long {
        insertedGrades.add(grades)
        return nextInsertId
    }

    override suspend fun getSyncIdById(gradeId: Int): String? = null
    override suspend fun getSyncIdsFromCourseId(courseId: Int): List<String> = emptyList()
    override suspend fun getSyncIdsFromSemesterId(semesterId: Int?): List<String> = emptyList()
    override suspend fun getAllSyncIds(): List<String> = emptyList()

    override suspend fun updateGradeById(
        gradeId: Int,
        title: String,
        description: String,
        gradePercentage: Double?,
        weightingPercentage: Double,
        updatedAt: Long,
    ): Int {
        updatedGrades.add(UpdatedGradeCall(gradeId, title, description, gradePercentage, weightingPercentage))
        return updateResult
    }

    override suspend fun deleteAllGradesFromCourseId(courseId: Int): Int = 0
    override suspend fun deleteAllGrades(): Int = 0
    override suspend fun deleteGradeFromId(gradeId: Int): Int = 0
    override suspend fun resetIncrementalGrade() = Unit
    override suspend fun getGradeFromId(gradeId: Int): CalculatedGrade? = gradesById[gradeId]
    override suspend fun getSumPercentageByCourseId(courseId: Int): Double? = sumPercentageByCourseId[courseId]
    override suspend fun getLastGradeFromCourseId(courseId: Int): CalculatedGrade? = null
}

internal class FakeSubGradeDao : SubGradeDao {
    override suspend fun getSubGradesFromGradeId(gradeId: Int): List<SubGradeCalculate> = emptyList()
    override suspend fun getAllSubGrades(): List<SubGradeEntity> = emptyList()
    override suspend fun replaceSubGrades(subGrades: List<SubGradeEntity>): List<Long> = subGrades.map { 0L }
    override suspend fun insertSubGrade(subGrade: SubGradeEntity): Long = 0L
    override suspend fun insertSubGrades(subGrades: List<SubGradeEntity>): List<Long> = subGrades.map { 0L }
    override suspend fun getRawSubGradesFromGradeId(gradeId: Int): List<SubGradeEntity> = emptyList()
    override suspend fun getSyncIdById(subGradeId: Int): String? = null
    override suspend fun getSyncIdsFromGradeId(gradeId: Int): List<String> = emptyList()
    override suspend fun getSyncIdsFromCourseId(courseId: Int): List<String> = emptyList()
    override suspend fun getSyncIdsFromSemesterId(semesterId: Int?): List<String> = emptyList()
    override suspend fun getAllSyncIds(): List<String> = emptyList()
    override suspend fun updateSubGradeById(subGradeId: Int, title: String, gradePercentage: Double?, updatedAt: Long): Int = 0
    override suspend fun deleteAllSubGradesFromGradeId(gradeId: Int): Int = 0
    override suspend fun deleteAllSubGrades(): Int = 0
    override suspend fun deleteSubGradeFromId(subGradeId: Int): Int = 0
    override suspend fun resetIncrementalSubGrade() = Unit
    override suspend fun getSubGradeFromId(subGradeId: Int): SubGradeCalculate? = null
}

internal class FakeTypeGradeDao : TypeGradeDao {
    var typeGradesById: MutableMap<Int, TypeGradeEntity?> = mutableMapOf()
    var typeGradesByCourseId: MutableMap<Int, TypeGradeEntity?> = mutableMapOf()

    override suspend fun getAllTypeGrades(): List<TypeGradeEntity> = typeGradesById.values.filterNotNull()
    override suspend fun getTypeGradeById(typeGradeId: Int): TypeGradeEntity? = typeGradesById[typeGradeId]
    override suspend fun getTypeGradeFromCourseId(courseId: Int): TypeGradeEntity? = typeGradesByCourseId[courseId]
    override suspend fun insertTypeGrade(typeGrade: TypeGradeEntity): Long = 0L
    override suspend fun replaceTypeGrades(typeGrades: List<TypeGradeEntity>): List<Long> = typeGrades.map { 0L }
    override suspend fun deleteAllTypeGrades(): Int = 0
    override suspend fun getSyncIdById(typeGradeId: Int): String? = null
    override suspend fun getAllSyncIds(): List<String> = emptyList()
    override suspend fun updateTypeGradeById(
        typeGradeId: Int,
        title: String,
        max: Int,
        minToPass: Double?,
        isFromSystem: Boolean,
        isDirectPercentage: Boolean,
        active: Boolean,
        updatedAt: Long,
    ): Int = 0

    override suspend fun updateTypeGradeConfigurationForAll(isDirectPercentage: Boolean, updatedAt: Long): Int = 0
    override suspend fun updateMinToPassById(typeGradeId: Int, minToPass: Double?, updatedAt: Long): Int = 0
    override suspend fun deleteTypeGradeFromId(typeGradeId: Int): Int = 0
}

internal class FakeThemePaletteDao : ThemePaletteDao {
    private val palettes = mutableListOf<ThemePaletteEntity>()

    override suspend fun getAllThemePalettes(): List<ThemePaletteEntity> = palettes.toList()
    override fun observeAllThemePalettes(): Flow<List<ThemePaletteEntity>> = flowOf(palettes.toList())
    override suspend fun getThemePaletteById(id: Int): ThemePaletteEntity? = palettes.firstOrNull { it.id == id }
    override fun observeThemePaletteById(id: Int): Flow<ThemePaletteEntity?> = flowOf(palettes.firstOrNull { it.id == id })
    override suspend fun insertThemePalette(entity: ThemePaletteEntity): Long {
        val nextId = (palettes.maxOfOrNull { it.id } ?: 0) + 1
        palettes.add(entity.copy(id = nextId))
        return nextId.toLong()
    }
    override suspend fun replaceThemePalettes(entities: List<ThemePaletteEntity>): List<Long> {
        palettes.addAll(entities)
        return entities.map { it.id.toLong() }
    }
    override suspend fun deleteAllThemePalettes(): Int {
        val count = palettes.size
        palettes.clear()
        return count
    }
    override suspend fun updateThemePalette(entity: ThemePaletteEntity): Int {
        val index = palettes.indexOfFirst { it.id == entity.id }
        if (index == -1) return 0
        palettes[index] = entity
        return 1
    }
    override suspend fun getSyncIdById(id: Int): String? = palettes.firstOrNull { it.id == id }?.syncId
    override suspend fun deleteThemePaletteById(id: Int): Int {
        return if (palettes.removeAll { it.id == id }) 1 else 0
    }
}

internal class FakeAppConfigRepository : AppConfigRepository {
    private var storedSelectedPaletteId: Int = AppColorPalette.DEFAULT_LIGHT_ID
    private val _selectedThemePaletteIdFlow = MutableStateFlow(storedSelectedPaletteId)
    override val selectedThemePaletteIdFlow: StateFlow<Int> = _selectedThemePaletteIdFlow.asStateFlow()

    @Suppress("DEPRECATION")
    private var storedThemeType: ThemeType = ThemeType.LIGHT

    private var storedLanguageTag: String = ""
    private var storedRoundFinalCourseAverage: Boolean = false
    private var storedSoundEffectsEnabled: Boolean = true
    private var storedDefaultTypeGradeId: Int = 1
    var defaultTypeGradeIdCalls: Int = 0
    private var storedLaunchCount: Int = 0
    private var storedFirstLaunchTime: Long = 0L
    private var storedReviewAskedCount: Int = 0
    private var storedLastReviewAskedTime: Long = 0L
    private var storedReviewCompleted: Boolean = false

    override fun getSelectedThemePaletteId(): Int = storedSelectedPaletteId
    override fun setSelectedThemePaletteId(paletteId: Int) {
        storedSelectedPaletteId = paletteId
        _selectedThemePaletteIdFlow.value = paletteId
    }

    @Deprecated("Replaced by selectedThemePaletteId in Room (theme_palette). Deprecated in version 2.2.0.")
    override fun getTypeTheme(): ThemeType = storedThemeType

    @Deprecated("Replaced by selectedThemePaletteId in Room (theme_palette). Deprecated in version 2.2.0.")
    override fun setTypeTheme(themeType: ThemeType) {
        storedThemeType = themeType
    }

    override fun getLanguageTag(): String = storedLanguageTag
    override fun setLanguageTag(languageTag: String) {
        storedLanguageTag = languageTag
    }

    override fun isRoundFinalCourseAverage(): Boolean = storedRoundFinalCourseAverage
    override fun setRoundFinalCourseAverage(enabled: Boolean) {
        storedRoundFinalCourseAverage = enabled
    }

    override fun isSoundEffectsEnabled(): Boolean = storedSoundEffectsEnabled
    override fun setSoundEffectsEnabled(enabled: Boolean) {
        storedSoundEffectsEnabled = enabled
    }

    override fun getDefaultTypeGradeId(): Int {
        defaultTypeGradeIdCalls++
        return storedDefaultTypeGradeId
    }

    override fun setDefaultTypeGradeId(id: Int) {
        storedDefaultTypeGradeId = id
    }

    override fun getLaunchCount(): Int = storedLaunchCount
    override fun setLaunchCount(count: Int) {
        storedLaunchCount = count
    }

    override fun getFirstLaunchTime(): Long = storedFirstLaunchTime

    override fun getReviewAskedCount(): Int = storedReviewAskedCount
    override fun setReviewAskedCount(count: Int) {
        storedReviewAskedCount = count
    }

    override fun getLastReviewAskedTime(): Long = storedLastReviewAskedTime
    override fun setLastReviewAskedTime(timeMills: Long) {
        storedLastReviewAskedTime = timeMills
    }

    override fun isReviewCompleted(): Boolean = storedReviewCompleted
    override fun setReviewCompleted(completed: Boolean) {
        storedReviewCompleted = completed
    }
}
