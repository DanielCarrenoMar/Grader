package com.app.grader.infrastructure.database.repository

import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.CourseStatisticsModel
import com.app.grader.domain.model.GradeDetailModel
import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.model.SemesterModel
import com.app.grader.domain.model.SemesterStatisticsModel
import com.app.grader.domain.model.SubGradeModel
import com.app.grader.domain.model.TypeGradeModel
import com.app.grader.domain.model.toCourseEntity
import com.app.grader.domain.model.toCourseModel
import com.app.grader.domain.model.toGradeEntity
import com.app.grader.domain.model.toGradeModel
import com.app.grader.domain.model.toSemesterEntity
import com.app.grader.domain.model.toSemesterModel
import com.app.grader.domain.model.toSubGradeEntity
import com.app.grader.domain.model.toSubGradeModel
import com.app.grader.domain.model.toTypeGradeEntity
import com.app.grader.domain.model.toTypeGradeModel
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.repository.LocalStorageRepository
import com.app.grader.domain.types.GradeValue
import com.app.grader.domain.types.Percentage
import com.app.grader.infrastructure.database.DirectTransactionRunner
import com.app.grader.infrastructure.database.TransactionRunner
import com.app.grader.infrastructure.database.dao.CalculatedCourse
import com.app.grader.infrastructure.database.dao.CalculatedGrade
import com.app.grader.infrastructure.database.dao.CourseDao
import com.app.grader.infrastructure.database.dao.GradeDao
import com.app.grader.infrastructure.database.dao.SemesterDao
import com.app.grader.infrastructure.database.dao.SubGradeDao
import com.app.grader.infrastructure.database.dao.ThemePaletteDao
import com.app.grader.infrastructure.database.dao.TypeGradeDao
import com.app.grader.infrastructure.database.entitites.TypeGradeEntity
import com.app.grader.infrastructure.database.entitites.toEntity
import com.app.grader.infrastructure.database.entitites.toModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.math.roundToInt

class LocalStorageRepositoryImpl @Inject constructor(
    private val semesterDao: SemesterDao,
    private val courseDao: CourseDao,
    private val gradeDao: GradeDao,
    private val subGradeDao: SubGradeDao,
    private val typeGradeDao: TypeGradeDao,
    private val themePaletteDao: ThemePaletteDao,
    private val appConfigRepository: AppConfigRepository,
    private val transactionRunner: TransactionRunner = DirectTransactionRunner,
) : LocalStorageRepository {

    override suspend fun saveCourse(courseModel: CourseModel): Long = withContext(Dispatchers.IO) {
        courseDao.insertCourse(courseModel.toCourseEntity())
    }

    override suspend fun updateCourse(courseModel: CourseModel): Boolean = withContext(Dispatchers.IO) {
        courseDao.updateCourseById(
            courseModel.id,
            courseModel.title,
            courseModel.uc,
            courseModel.typeGradeId
        ) == 1
    }

    override suspend fun updateTypeGradeForAllCourses(typeGradeId: Int): Int = withContext(Dispatchers.IO) {
        courseDao.updateTypeGradeForAllCourses(typeGradeId)
    }

    override suspend fun reassignCoursesTypeGrade(oldTypeGradeId: Int, newTypeGradeId: Int): Int = withContext(Dispatchers.IO) {
        courseDao.reassignCoursesTypeGrade(oldTypeGradeId, newTypeGradeId)
    }

    override suspend fun getAllTypeGrades(): List<TypeGradeModel> = withContext(Dispatchers.IO) {
        typeGradeDao.getAllTypeGrades().map { it.toTypeGradeModel() }
    }

    override suspend fun getTypeGradeById(typeGradeId: Int): TypeGradeModel? = withContext(Dispatchers.IO) {
        typeGradeDao.getTypeGradeById(typeGradeId)?.toTypeGradeModel()
    }

    override suspend fun getTypeGradeFromCourse(courseId: Int): TypeGradeModel? = withContext(Dispatchers.IO) {
        typeGradeDao.getTypeGradeFromCourseId(courseId)?.toTypeGradeModel()
    }

    override suspend fun saveTypeGrade(typeGradeModel: TypeGradeModel): Long = withContext(Dispatchers.IO) {
        typeGradeDao.insertTypeGrade(typeGradeModel.toTypeGradeEntity())
    }

    override suspend fun updateTypeGrade(typeGradeModel: TypeGradeModel): Boolean = withContext(Dispatchers.IO) {
        typeGradeDao.updateTypeGradeById(
            typeGradeId = typeGradeModel.id,
            title = typeGradeModel.title,
            max = typeGradeModel.max,
            minToPass = typeGradeModel.minToPass,
            isFromSystem = typeGradeModel.isFromSystem,
            isDirectPercentage = typeGradeModel.isDirectPercentage,
            active = true,
        ) == 1
    }

    override suspend fun updateTypeGradeConfigurationForAll(isDirectPercentage: Boolean): Int = withContext(Dispatchers.IO) {
        typeGradeDao.updateTypeGradeConfigurationForAll(isDirectPercentage)
    }

    override suspend fun updateTypeGradeMinToPass(typeGradeId: Int, minToPass: Double?): Boolean = withContext(Dispatchers.IO) {
        typeGradeDao.updateMinToPassById(typeGradeId, minToPass) == 1
    }

    override suspend fun deleteTypeGradeById(typeGradeId: Int): Boolean = withContext(Dispatchers.IO) {
        typeGradeDao.deleteTypeGradeFromId(typeGradeId) == 1
    }

    override suspend fun deleteTypeGradeAndReassign(typeGradeId: Int, fallbackTypeGradeId: Int): Boolean =
        withContext(Dispatchers.IO) {
            transactionRunner.runInTransaction {
                courseDao.reassignCoursesTypeGrade(typeGradeId, fallbackTypeGradeId)
                typeGradeDao.deleteTypeGradeFromId(typeGradeId) == 1
            }
        }

    override suspend fun getAllCourses(): List<CourseModel> = withContext(Dispatchers.IO) {
        val rows = courseDao.getAllCourses()
        if (rows.isEmpty()) return@withContext emptyList()
        val typeGradesById = getTypeGradesByIdMap()
        rows.map { row ->
            row.toCourseModel(resolveTypeGrade(row.typeGradeId, typeGradesById))
        }
    }

    override suspend fun getCoursesFromSemester(semesterId: Int?): List<CourseModel> = withContext(Dispatchers.IO) {
        val rows = courseDao.getAllCoursesFromSemesterId(semesterId)
        if (rows.isEmpty()) return@withContext emptyList()
        val typeGradesById = getTypeGradesByIdMap()
        rows.map { row ->
            row.toCourseModel(resolveTypeGrade(row.typeGradeId, typeGradesById))
        }
    }

    override suspend fun getCourseById(courseId: Int): CourseModel? = withContext(Dispatchers.IO) {
        val courseEntity = courseDao.getCourseFromId(courseId) ?: return@withContext null
        courseEntity.toCourseModel(getTypeGradeModel(courseEntity.typeGradeId))
    }

    private suspend fun getTypeGradesByIdMap(): Map<Int, TypeGradeModel> {
        return typeGradeDao.getAllTypeGrades().associate { it.id to it.toTypeGradeModel() }
    }

    private suspend fun resolveTypeGrade(
        typeGradeId: Int,
        typeGradesById: Map<Int, TypeGradeModel>,
    ): TypeGradeModel {
        return typeGradesById[typeGradeId] ?: getTypeGradeModel(typeGradeId)
    }

    private suspend fun getTypeGradeModel(typeGradeId: Int): TypeGradeModel {
        return typeGradeDao.getTypeGradeById(typeGradeId)?.toTypeGradeModel()
            ?: throw IllegalStateException("Type grade not found")
    }

    private suspend fun getDefaultTypeGrade(): TypeGradeEntity {
        val gradeTypeId = appConfigRepository.getDefaultTypeGradeId()
        return typeGradeDao.getTypeGradeById(gradeTypeId)
            ?: throw IllegalStateException("Default type grade not found")
    }

    override suspend fun deleteAllCourses(): Int = withContext(Dispatchers.IO) {
        transactionRunner.runInTransaction {
            courseDao.resetIncrementalCourse()
            courseDao.deleteAllCourses()
        }
    }

    override suspend fun deleteAllCoursesFromSemester(semesterId: Int?): Int = withContext(Dispatchers.IO) {
        courseDao.deleteAllCoursesFromSemesterId(semesterId)
    }

    override suspend fun deleteCourseById(courseId: Int): Boolean = withContext(Dispatchers.IO) {
        courseDao.deleteCourseFromId(courseId) == 1
    }

    override suspend fun saveSemester(semesterModel: SemesterModel): Long = withContext(Dispatchers.IO) {
        semesterDao.insertSemester(semesterModel.toSemesterEntity())
    }

    override suspend fun deleteAllSemesters(): Int = withContext(Dispatchers.IO) {
        transactionRunner.runInTransaction {
            semesterDao.resetIncrementalSemester()
            semesterDao.deleteAllSemesters()
        }
    }

    override suspend fun deleteSemesterById(semesterId: Int): Boolean = withContext(Dispatchers.IO) {
        semesterDao.deleteSemesterById(semesterId) == 1
    }

    override suspend fun getAllSemesters(): List<SemesterModel> = withContext(Dispatchers.IO) {
        val gradeType = getDefaultTypeGrade()
        if (!appConfigRepository.isRoundFinalCourseAverage()) {
            semesterDao.getAllSemestersWithSummary().map { row ->
                SemesterModel(
                    id = row.id,
                    title = row.title,
                    average = GradeValue.createFromGradePercentage(
                        row.average,
                        gradeType.minToPass,
                        gradeType.max
                    ),
                    size = row.courseCount,
                    weight = row.totalUc,
                )
            }
        } else {
            val semesters = semesterDao.getAllSemesters()
            if (semesters.isEmpty()) return@withContext emptyList()
            val coursesBySemester = courseDao.getAllCourses().groupBy { it.semesterId }
            semesters.map { semesterEntity ->
                val semesterCourses = coursesBySemester[semesterEntity.id].orEmpty()
                semesterEntity.toSemesterModel(
                    average = calculateRoundedSemesterAverage(semesterCourses, gradeType),
                    size = semesterCourses.size,
                    weight = semesterCourses.sumOf { it.uc },
                )
            }
        }
    }

    override suspend fun getSemesterById(semesterId: Int): SemesterModel? = withContext(Dispatchers.IO) {
        val semesterEntity = semesterDao.getSemesterById(semesterId) ?: return@withContext null
        semesterEntity.toSemesterModel(
            average = getAverageFromSemester(semesterId),
            size = getSizeOfSemesters(semesterId),
            weight = getWeightOfSemester(semesterId)
        )
    }

    private fun calculateRoundedSemesterAverage(
        coursesFromSemester: List<CalculatedCourse>,
        gradeType: TypeGradeEntity,
    ): GradeValue {
        val nullGrade = GradeValue(null, gradeType.minToPass, gradeType.max)
        if (coursesFromSemester.isEmpty()) return nullGrade

        var totalUC = 0
        var weightedRoundedSum = 0.0

        coursesFromSemester.forEach { course ->
            val convertedCourseAverage = GradeValue.createFromGradePercentage(
                course.average,
                gradeType.minToPass,
                gradeType.max
            ).getValue() ?: return@forEach

            val roundedCourseAverage = convertedCourseAverage.roundToInt().toDouble()
            totalUC += course.uc
            weightedRoundedSum += roundedCourseAverage * course.uc
        }

        if (totalUC == 0) return nullGrade
        return GradeValue(weightedRoundedSum / totalUC, gradeType.minToPass, gradeType.max)
    }

    override suspend fun getAverageFromSemester(semesterId: Int?): GradeValue = withContext(Dispatchers.IO) {
        val gradeType = getDefaultTypeGrade()
        if (appConfigRepository.isRoundFinalCourseAverage()) {
            val coursesFromSemester = courseDao.getAllCoursesFromSemesterId(semesterId)
            calculateRoundedSemesterAverage(coursesFromSemester, gradeType)
        } else {
            val averagePercentage = semesterDao.getAverageFromSemester(semesterId)
            GradeValue.createFromGradePercentage(averagePercentage, gradeType.minToPass, gradeType.max)
        }
    }

    override suspend fun getSizeOfSemesters(semesterId: Int?): Int = withContext(Dispatchers.IO) {
        semesterDao.getCoursesCountById(semesterId)
    }

    override suspend fun getWeightOfSemester(semesterId: Int?): Int = withContext(Dispatchers.IO) {
        semesterDao.getSemesterUCSum(semesterId)
    }

    override suspend fun getTotalSemestersStatistics(averageCourseRounded: Boolean): SemesterStatisticsModel =
        withContext(Dispatchers.IO) {
            val gradeType = getDefaultTypeGrade()
            val semestersStatistics = semesterDao.getSemestersStatistics(averageCourseRounded)
            SemesterStatisticsModel(
                totalAverage = GradeValue.createFromGradePercentage(
                    semestersStatistics.totalAverage,
                    gradeType.minToPass,
                    gradeType.max
                ),
                totalCourses = semestersStatistics.totalCourses,
                totalWeight = semestersStatistics.totalWeight
            )
        }

    override suspend fun updateSemester(semesterModel: SemesterModel): Boolean = withContext(Dispatchers.IO) {
        semesterDao.updateSemesterById(semesterModel.id, semesterModel.title) == 1
    }

    override suspend fun transferSemesterToSemester(semesterIdSender: Int?, semesterIdReceiver: Int?): Int =
        withContext(Dispatchers.IO) {
            semesterDao.transferSemesterToSemester(semesterIdSender, semesterIdReceiver)
        }

    override suspend fun getAverageFromCourse(courseId: Int): GradeValue = withContext(Dispatchers.IO) {
        val averagePercentage = courseDao.getAverageFromCourse(courseId)
        val typeGrade = typeGradeDao.getTypeGradeFromCourseId(courseId)?.toTypeGradeModel()
            ?: throw IllegalStateException("Type grade not found")
        GradeValue.createFromGradePercentage(averagePercentage.average, typeGrade.minToPass, typeGrade.max)
    }

    override suspend fun getTotalPercentageFromCourse(courseId: Int): Percentage = withContext(Dispatchers.IO) {
        val totalPercentage =
            courseDao.getTotalPercentageFromCourse(courseId) ?: return@withContext Percentage()
        Percentage(totalPercentage)
    }

    override suspend fun getCourseStatistics(courseId: Int): CourseStatisticsModel = withContext(Dispatchers.IO) {
        val stats = courseDao.getCourseStatistics(courseId)
        val typeGrade = typeGradeDao.getTypeGradeFromCourseId(courseId)?.toTypeGradeModel()
            ?: throw IllegalStateException("Type grade not found")
        val max = if (typeGrade.isDirectPercentage) 100.0 else typeGrade.max.toDouble()
        CourseStatisticsModel(
            totalPercentage = Percentage(stats.totalPercentage),
            accumulatePoints = stats.accumulatePoints * max / 100.0,
            pendingPoints = (100 - stats.evaluatedPercentage) * max / 100.0,
        )
    }

    override suspend fun getGradesFromCourse(courseId: Int): List<GradeModel> = withContext(Dispatchers.IO) {
        val typeGrade = typeGradeDao.getTypeGradeFromCourseId(courseId)?.toTypeGradeModel()
            ?: throw IllegalStateException("Type grade not found")
        gradeDao.getGradesFromCourseId(courseId).map { it.toGradeModel(typeGrade) }
    }

    private suspend fun mapGradesWithTypeGrades(grades: List<CalculatedGrade>): List<GradeModel> {
        if (grades.isEmpty()) return emptyList()
        val typeGradesById = getTypeGradesByIdMap()
        val courseTypeGradeCache = HashMap<Int, TypeGradeModel>()
        return grades.map { grade ->
            val typeGrade = grade.typeGradeId?.let { typeGradesById[it] }
                ?: courseTypeGradeCache.getOrPut(grade.courseId) {
                    typeGradeDao.getTypeGradeFromCourseId(grade.courseId)?.toTypeGradeModel()
                        ?: throw IllegalStateException("Type grade not found")
                }
            grade.toGradeModel(typeGrade)
        }
    }

    override suspend fun getGradesFromSemester(semesterId: Int?): List<GradeModel> = withContext(Dispatchers.IO) {
        mapGradesWithTypeGrades(gradeDao.getGradesFromSemesterId(semesterId))
    }

    override suspend fun getGradesFromSemesterLessThan(semesterId: Int?): List<GradeModel> =
        withContext(Dispatchers.IO) {
            mapGradesWithTypeGrades(gradeDao.getGradesFromSemesterLessThanId(semesterId))
        }

    override suspend fun saveGrade(gradeModel: GradeModel): Long = withContext(Dispatchers.IO) {
        gradeDao.insertGrade(gradeModel.toGradeEntity())
    }

    override suspend fun saveGradeWithSubGrades(gradeDetailModel: GradeDetailModel): Long =
        withContext(Dispatchers.IO) {
            transactionRunner.runInTransaction {
                val gradeId = gradeDao.insertGrade(gradeDetailModel.toGradeEntity())
                if (gradeId != -1L && gradeDetailModel.subgrades.isNotEmpty()) {
                    val subGradeEntities = gradeDetailModel.subgrades.map { subGrade ->
                        subGrade.copy(gradeId = gradeId.toInt()).toSubGradeEntity()
                    }
                    subGradeDao.insertSubGrades(subGradeEntities)
                }
                gradeId
            }
        }

    override suspend fun deleteAllGradesFromCourse(courseId: Int): Int = withContext(Dispatchers.IO) {
        gradeDao.deleteAllGradesFromCourseId(courseId)
    }

    override suspend fun deleteAllGrades(): Int = withContext(Dispatchers.IO) {
        transactionRunner.runInTransaction {
            gradeDao.resetIncrementalGrade()
            gradeDao.deleteAllGrades()
        }
    }

    override suspend fun deleteGradeById(gradeId: Int): Boolean = withContext(Dispatchers.IO) {
        gradeDao.deleteGradeFromId(gradeId) == 1
    }

    override suspend fun getAllGrades(): List<GradeModel> = withContext(Dispatchers.IO) {
        mapGradesWithTypeGrades(gradeDao.getAllGrades())
    }

    override suspend fun getGradeById(gradeId: Int): GradeModel? = withContext(Dispatchers.IO) {
        val grade = gradeDao.getGradeFromId(gradeId) ?: return@withContext null
        val typeGrade = typeGradeDao.getTypeGradeFromCourseId(grade.courseId)?.toTypeGradeModel()
            ?: throw IllegalStateException("Type grade not found")
        grade.toGradeModel(typeGrade)
    }

    override suspend fun updateGrade(gradeModel: GradeModel): Boolean = withContext(Dispatchers.IO) {
        gradeDao.updateGradeById(
            gradeModel.id,
            gradeModel.title,
            gradeModel.description,
            gradeModel.gradeValue.getGradePercentage(),
            gradeModel.weight.getPercentage()
        ) == 1
    }

    override suspend fun updateGradeWithSubGrades(gradeDetailModel: GradeDetailModel): Boolean =
        withContext(Dispatchers.IO) {
            transactionRunner.runInTransaction {
                val updated = gradeDao.updateGradeById(
                    gradeDetailModel.id,
                    gradeDetailModel.title,
                    gradeDetailModel.description,
                    gradeDetailModel.gradeValue.getGradePercentage(),
                    gradeDetailModel.weight.getPercentage()
                ) == 1
                if (updated) {
                    subGradeDao.deleteAllSubGradesFromGradeId(gradeDetailModel.id)
                    if (gradeDetailModel.subgrades.isNotEmpty()) {
                        val subGradeEntities = gradeDetailModel.subgrades.map { subGrade ->
                            subGrade.copy(gradeId = gradeDetailModel.id).toSubGradeEntity()
                        }
                        subGradeDao.insertSubGrades(subGradeEntities)
                    }
                }
                updated
            }
        }

    override suspend fun updateGrades(grades: List<GradeModel>): Int = withContext(Dispatchers.IO) {
        if (grades.isEmpty()) return@withContext 0
        transactionRunner.runInTransaction {
            var updatedCount = 0
            grades.forEach { gradeModel ->
                val result = gradeDao.updateGradeById(
                    gradeModel.id,
                    gradeModel.title,
                    gradeModel.description,
                    gradeModel.gradeValue.getGradePercentage(),
                    gradeModel.weight.getPercentage()
                )
                if (result == 1) updatedCount++
            }
            updatedCount
        }
    }

    override suspend fun getSubGradesFromGrade(gradeId: Int): List<SubGradeModel> = withContext(Dispatchers.IO) {
        val grade = gradeDao.getGradeFromId(gradeId) ?: return@withContext emptyList()
        val typeGrade = typeGradeDao.getTypeGradeFromCourseId(grade.courseId)?.toTypeGradeModel()
            ?: throw IllegalStateException("Type grade not found")
        subGradeDao.getSubGradesFromGradeId(gradeId).map { it.toSubGradeModel(typeGrade) }
    }

    override suspend fun saveSubGrade(subGradeModel: SubGradeModel): Long = withContext(Dispatchers.IO) {
        subGradeDao.insertSubGrade(subGradeModel.toSubGradeEntity())
    }

    override suspend fun deleteAllSubGrades(): Int = withContext(Dispatchers.IO) {
        transactionRunner.runInTransaction {
            subGradeDao.resetIncrementalSubGrade()
            subGradeDao.deleteAllSubGrades()
        }
    }

    override suspend fun deleteAllSubGradesFromGrade(gradeId: Int): Int = withContext(Dispatchers.IO) {
        subGradeDao.deleteAllSubGradesFromGradeId(gradeId)
    }

    override suspend fun deleteSubGradeById(subGradeId: Int): Boolean = withContext(Dispatchers.IO) {
        subGradeDao.deleteSubGradeFromId(subGradeId) == 1
    }

    override suspend fun getSubGradeById(subGradeId: Int): SubGradeModel? = withContext(Dispatchers.IO) {
        val subGrade = subGradeDao.getSubGradeFromId(subGradeId) ?: return@withContext null
        val grade = gradeDao.getGradeFromId(subGrade.gradeId) ?: return@withContext null
        val typeGrade = typeGradeDao.getTypeGradeFromCourseId(grade.courseId)?.toTypeGradeModel()
            ?: throw IllegalStateException("Type grade not found")
        subGrade.toSubGradeModel(typeGrade)
    }

    override suspend fun updateSubGrade(subGradeModel: SubGradeModel): Boolean = withContext(Dispatchers.IO) {
        subGradeDao.updateSubGradeById(
            subGradeModel.id,
            subGradeModel.title,
            subGradeModel.gradeValue.getGradePercentage(),
        ) == 1
    }

    override suspend fun getAllThemePalettes(): List<AppColorPalette> = withContext(Dispatchers.IO) {
        themePaletteDao.getAllThemePalettes().map { it.toModel() }
    }

    override fun observeAllThemePalettes(): Flow<List<AppColorPalette>> {
        return themePaletteDao.observeAllThemePalettes().map { list -> list.map { it.toModel() } }
    }

    override suspend fun getThemePaletteById(paletteId: Int): AppColorPalette? = withContext(Dispatchers.IO) {
        themePaletteDao.getThemePaletteById(paletteId)?.toModel()
    }

    override fun observeThemePaletteById(paletteId: Int): Flow<AppColorPalette?> {
        return themePaletteDao.observeThemePaletteById(paletteId).map { it?.toModel() }
    }

    override suspend fun saveThemePalette(palette: AppColorPalette): Long = withContext(Dispatchers.IO) {
        themePaletteDao.insertThemePalette(palette.toEntity())
    }

    override suspend fun updateThemePalette(palette: AppColorPalette): Boolean = withContext(Dispatchers.IO) {
        themePaletteDao.updateThemePalette(palette.toEntity()) == 1
    }

    override suspend fun deleteThemePaletteById(paletteId: Int): Boolean = withContext(Dispatchers.IO) {
        themePaletteDao.deleteThemePaletteById(paletteId) == 1
    }
}
