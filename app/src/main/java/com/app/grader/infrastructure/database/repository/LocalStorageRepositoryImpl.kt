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
import com.app.grader.domain.model.backup.SyncEntityType
import com.app.grader.domain.model.backup.SyncOperation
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
import com.app.grader.infrastructure.sync.NoOpSyncChangeRecorder
import com.app.grader.infrastructure.sync.SyncChangeRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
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
    private val syncChangeRecorder: SyncChangeRecorder = NoOpSyncChangeRecorder,
) : LocalStorageRepository {

    override suspend fun saveCourse(courseModel: CourseModel): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val syncId = UUID.randomUUID().toString()
        val id = courseDao.insertCourse(courseModel.toCourseEntity().copy(syncId = syncId, updatedAt = now))
        if (id != -1L) {
            syncChangeRecorder.record(SyncEntityType.COURSE, syncId, SyncOperation.CREATE, now, courseModel.title)
            syncChangeRecorder.notifyLocalDataChanged()
        }
        id
    }

    override suspend fun updateCourse(courseModel: CourseModel): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updated = courseDao.updateCourseById(
            courseModel.id,
            courseModel.title,
            courseModel.uc,
            courseModel.typeGradeId,
            now,
        ) == 1
        if (updated) {
            courseDao.getSyncIdById(courseModel.id)?.let { syncId ->
                syncChangeRecorder.record(SyncEntityType.COURSE, syncId, SyncOperation.UPDATE, now, courseModel.title)
            }
            syncChangeRecorder.notifyLocalDataChanged()
        }
        updated
    }

    override suspend fun updateTypeGradeForAllCourses(typeGradeId: Int): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val count = transactionRunner.runInTransaction {
            val updated = courseDao.updateTypeGradeForAllCourses(typeGradeId, now)
            if (updated > 0) {
                courseDao.getAllSyncIds().forEach { syncId ->
                    syncChangeRecorder.record(SyncEntityType.COURSE, syncId, SyncOperation.UPDATE, now)
                }
            }
            updated
        }
        if (count > 0) syncChangeRecorder.notifyLocalDataChanged()
        count
    }

    override suspend fun reassignCoursesTypeGrade(oldTypeGradeId: Int, newTypeGradeId: Int): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val count = transactionRunner.runInTransaction {
            val affectedSyncIds = courseDao.getSyncIdsByTypeGradeId(oldTypeGradeId)
            val updated = courseDao.reassignCoursesTypeGrade(oldTypeGradeId, newTypeGradeId, now)
            if (updated > 0) {
                affectedSyncIds.forEach { syncId ->
                    syncChangeRecorder.record(SyncEntityType.COURSE, syncId, SyncOperation.UPDATE, now)
                }
            }
            updated
        }
        if (count > 0) syncChangeRecorder.notifyLocalDataChanged()
        count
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
        val now = System.currentTimeMillis()
        val syncId = UUID.randomUUID().toString()
        val id = typeGradeDao.insertTypeGrade(typeGradeModel.toTypeGradeEntity().copy(syncId = syncId, updatedAt = now))
        if (id != -1L) {
            syncChangeRecorder.record(SyncEntityType.TYPE_GRADE, syncId, SyncOperation.CREATE, now, typeGradeModel.title)
            syncChangeRecorder.notifyLocalDataChanged()
        }
        id
    }

    override suspend fun updateTypeGrade(typeGradeModel: TypeGradeModel): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updated = typeGradeDao.updateTypeGradeById(
            typeGradeId = typeGradeModel.id,
            title = typeGradeModel.title,
            max = typeGradeModel.max,
            minToPass = typeGradeModel.minToPass,
            isFromSystem = typeGradeModel.isFromSystem,
            isDirectPercentage = typeGradeModel.isDirectPercentage,
            active = true,
            updatedAt = now,
        ) == 1
        if (updated) {
            typeGradeDao.getSyncIdById(typeGradeModel.id)?.let { syncId ->
                syncChangeRecorder.record(SyncEntityType.TYPE_GRADE, syncId, SyncOperation.UPDATE, now, typeGradeModel.title)
            }
            syncChangeRecorder.notifyLocalDataChanged()
        }
        updated
    }

    override suspend fun updateTypeGradeConfigurationForAll(isDirectPercentage: Boolean): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val count = transactionRunner.runInTransaction {
            val updated = typeGradeDao.updateTypeGradeConfigurationForAll(isDirectPercentage, now)
            if (updated > 0) {
                typeGradeDao.getAllSyncIds().forEach { syncId ->
                    syncChangeRecorder.record(SyncEntityType.TYPE_GRADE, syncId, SyncOperation.UPDATE, now)
                }
            }
            updated
        }
        if (count > 0) syncChangeRecorder.notifyLocalDataChanged()
        count
    }

    override suspend fun updateTypeGradeMinToPass(typeGradeId: Int, minToPass: Double?): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updated = typeGradeDao.updateMinToPassById(typeGradeId, minToPass, now) == 1
        if (updated) {
            typeGradeDao.getSyncIdById(typeGradeId)?.let { syncId ->
                syncChangeRecorder.record(SyncEntityType.TYPE_GRADE, syncId, SyncOperation.UPDATE, now)
            }
            syncChangeRecorder.notifyLocalDataChanged()
        }
        updated
    }

    override suspend fun deleteTypeGradeById(typeGradeId: Int): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val deleted = transactionRunner.runInTransaction {
            val syncId = typeGradeDao.getSyncIdById(typeGradeId)
            val ok = typeGradeDao.deleteTypeGradeFromId(typeGradeId) == 1
            if (ok && syncId != null) {
                syncChangeRecorder.record(SyncEntityType.TYPE_GRADE, syncId, SyncOperation.DELETE, now)
            }
            ok
        }
        if (deleted) syncChangeRecorder.notifyLocalDataChanged()
        deleted
    }

    override suspend fun deleteTypeGradeAndReassign(typeGradeId: Int, fallbackTypeGradeId: Int): Boolean =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val deleted = transactionRunner.runInTransaction {
                val reassignedCourseSyncIds = courseDao.getSyncIdsByTypeGradeId(typeGradeId)
                val typeGradeSyncId = typeGradeDao.getSyncIdById(typeGradeId)
                courseDao.reassignCoursesTypeGrade(typeGradeId, fallbackTypeGradeId, now)
                val ok = typeGradeDao.deleteTypeGradeFromId(typeGradeId) == 1
                if (ok) {
                    reassignedCourseSyncIds.forEach { courseSyncId ->
                        syncChangeRecorder.record(SyncEntityType.COURSE, courseSyncId, SyncOperation.UPDATE, now)
                    }
                    if (typeGradeSyncId != null) {
                        syncChangeRecorder.record(SyncEntityType.TYPE_GRADE, typeGradeSyncId, SyncOperation.DELETE, now)
                    }
                }
                ok
            }
            if (deleted) syncChangeRecorder.notifyLocalDataChanged()
            deleted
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
        val now = System.currentTimeMillis()
        val count = transactionRunner.runInTransaction {
            val subGradeSyncIds = subGradeDao.getAllSyncIds()
            val gradeSyncIds = gradeDao.getAllSyncIds()
            val courseSyncIds = courseDao.getAllSyncIds()
            courseDao.resetIncrementalCourse()
            val deleted = courseDao.deleteAllCourses()
            if (deleted > 0) {
                subGradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.SUB_GRADE, it, SyncOperation.DELETE, now) }
                gradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.GRADE, it, SyncOperation.DELETE, now) }
                courseSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.COURSE, it, SyncOperation.DELETE, now) }
            }
            deleted
        }
        if (count > 0) syncChangeRecorder.notifyLocalDataChanged()
        count
    }

    override suspend fun deleteAllCoursesFromSemester(semesterId: Int?): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val count = transactionRunner.runInTransaction {
            val subGradeSyncIds = subGradeDao.getSyncIdsFromSemesterId(semesterId)
            val gradeSyncIds = gradeDao.getSyncIdsFromSemesterId(semesterId)
            val courseSyncIds = courseDao.getSyncIdsFromSemesterId(semesterId)
            val deleted = courseDao.deleteAllCoursesFromSemesterId(semesterId)
            if (deleted > 0) {
                subGradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.SUB_GRADE, it, SyncOperation.DELETE, now) }
                gradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.GRADE, it, SyncOperation.DELETE, now) }
                courseSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.COURSE, it, SyncOperation.DELETE, now) }
            }
            deleted
        }
        if (count > 0) syncChangeRecorder.notifyLocalDataChanged()
        count
    }

    override suspend fun deleteCourseById(courseId: Int): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val deleted = transactionRunner.runInTransaction {
            val subGradeSyncIds = subGradeDao.getSyncIdsFromCourseId(courseId)
            val gradeSyncIds = gradeDao.getSyncIdsFromCourseId(courseId)
            val courseSyncId = courseDao.getSyncIdById(courseId)
            val ok = courseDao.deleteCourseFromId(courseId) == 1
            if (ok) {
                subGradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.SUB_GRADE, it, SyncOperation.DELETE, now) }
                gradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.GRADE, it, SyncOperation.DELETE, now) }
                if (courseSyncId != null) {
                    syncChangeRecorder.record(SyncEntityType.COURSE, courseSyncId, SyncOperation.DELETE, now)
                }
            }
            ok
        }
        if (deleted) syncChangeRecorder.notifyLocalDataChanged()
        deleted
    }

    override suspend fun saveSemester(semesterModel: SemesterModel): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val syncId = UUID.randomUUID().toString()
        val id = semesterDao.insertSemester(semesterModel.toSemesterEntity().copy(syncId = syncId, updatedAt = now))
        if (id != -1L) {
            syncChangeRecorder.record(SyncEntityType.SEMESTER, syncId, SyncOperation.CREATE, now, semesterModel.title)
            syncChangeRecorder.notifyLocalDataChanged()
        }
        id
    }

    override suspend fun deleteAllSemesters(): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val count = transactionRunner.runInTransaction {
            val subGradeSyncIds = subGradeDao.getAllSyncIds()
            val gradeSyncIds = gradeDao.getAllSyncIds()
            val courseSyncIds = courseDao.getAllSyncIds()
            val semesterSyncIds = semesterDao.getAllSyncIds()
            semesterDao.resetIncrementalSemester()
            val deleted = semesterDao.deleteAllSemesters()
            if (deleted > 0) {
                subGradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.SUB_GRADE, it, SyncOperation.DELETE, now) }
                gradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.GRADE, it, SyncOperation.DELETE, now) }
                courseSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.COURSE, it, SyncOperation.DELETE, now) }
                semesterSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.SEMESTER, it, SyncOperation.DELETE, now) }
            }
            deleted
        }
        if (count > 0) syncChangeRecorder.notifyLocalDataChanged()
        count
    }

    override suspend fun deleteSemesterById(semesterId: Int): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val deleted = transactionRunner.runInTransaction {
            val subGradeSyncIds = subGradeDao.getSyncIdsFromSemesterId(semesterId)
            val gradeSyncIds = gradeDao.getSyncIdsFromSemesterId(semesterId)
            val courseSyncIds = courseDao.getSyncIdsFromSemesterId(semesterId)
            val semesterSyncId = semesterDao.getSyncIdById(semesterId)
            val ok = semesterDao.deleteSemesterById(semesterId) == 1
            if (ok) {
                subGradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.SUB_GRADE, it, SyncOperation.DELETE, now) }
                gradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.GRADE, it, SyncOperation.DELETE, now) }
                courseSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.COURSE, it, SyncOperation.DELETE, now) }
                if (semesterSyncId != null) {
                    syncChangeRecorder.record(SyncEntityType.SEMESTER, semesterSyncId, SyncOperation.DELETE, now)
                }
            }
            ok
        }
        if (deleted) syncChangeRecorder.notifyLocalDataChanged()
        deleted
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
                    externalSource = row.externalSource,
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
        val now = System.currentTimeMillis()
        val updated = semesterDao.updateSemesterById(semesterModel.id, semesterModel.title, now) == 1
        if (updated) {
            semesterDao.getSyncIdById(semesterModel.id)?.let { syncId ->
                syncChangeRecorder.record(SyncEntityType.SEMESTER, syncId, SyncOperation.UPDATE, now, semesterModel.title)
            }
            syncChangeRecorder.notifyLocalDataChanged()
        }
        updated
    }

    override suspend fun transferSemesterToSemester(semesterIdSender: Int?, semesterIdReceiver: Int?): Int =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val count = transactionRunner.runInTransaction {
                val courseSyncIds = courseDao.getSyncIdsFromSemesterId(semesterIdSender)
                val moved = semesterDao.transferSemesterToSemester(semesterIdSender, semesterIdReceiver, now)
                if (moved > 0) {
                    courseSyncIds.forEach { syncId ->
                        syncChangeRecorder.record(SyncEntityType.COURSE, syncId, SyncOperation.UPDATE, now)
                    }
                }
                moved
            }
            if (count > 0) syncChangeRecorder.notifyLocalDataChanged()
            count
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
        val now = System.currentTimeMillis()
        val syncId = UUID.randomUUID().toString()
        val id = gradeDao.insertGrade(gradeModel.toGradeEntity().copy(syncId = syncId, updatedAt = now))
        if (id != -1L) {
            syncChangeRecorder.record(SyncEntityType.GRADE, syncId, SyncOperation.CREATE, now, gradeModel.title)
            syncChangeRecorder.notifyLocalDataChanged()
        }
        id
    }

    override suspend fun saveGradeWithSubGrades(gradeDetailModel: GradeDetailModel): Long =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val gradeSyncId = UUID.randomUUID().toString()
            val gradeId = transactionRunner.runInTransaction {
                val id = gradeDao.insertGrade(gradeDetailModel.toGradeEntity().copy(syncId = gradeSyncId, updatedAt = now))
                if (id != -1L) {
                    syncChangeRecorder.record(SyncEntityType.GRADE, gradeSyncId, SyncOperation.CREATE, now, gradeDetailModel.title)
                    if (gradeDetailModel.subgrades.isNotEmpty()) {
                        val subGradeEntities = gradeDetailModel.subgrades.map { subGrade ->
                            subGrade.copy(gradeId = id.toInt()).toSubGradeEntity()
                                .copy(syncId = UUID.randomUUID().toString(), updatedAt = now)
                        }
                        subGradeDao.insertSubGrades(subGradeEntities)
                        subGradeEntities.forEach { sg ->
                            syncChangeRecorder.record(SyncEntityType.SUB_GRADE, sg.syncId, SyncOperation.CREATE, now, sg.title)
                        }
                    }
                }
                id
            }
            if (gradeId != -1L) syncChangeRecorder.notifyLocalDataChanged()
            gradeId
        }

    override suspend fun deleteAllGradesFromCourse(courseId: Int): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val count = transactionRunner.runInTransaction {
            val subGradeSyncIds = subGradeDao.getSyncIdsFromCourseId(courseId)
            val gradeSyncIds = gradeDao.getSyncIdsFromCourseId(courseId)
            val deleted = gradeDao.deleteAllGradesFromCourseId(courseId)
            if (deleted > 0) {
                subGradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.SUB_GRADE, it, SyncOperation.DELETE, now) }
                gradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.GRADE, it, SyncOperation.DELETE, now) }
            }
            deleted
        }
        if (count > 0) syncChangeRecorder.notifyLocalDataChanged()
        count
    }

    override suspend fun deleteAllGrades(): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val count = transactionRunner.runInTransaction {
            val subGradeSyncIds = subGradeDao.getAllSyncIds()
            val gradeSyncIds = gradeDao.getAllSyncIds()
            gradeDao.resetIncrementalGrade()
            val deleted = gradeDao.deleteAllGrades()
            if (deleted > 0) {
                subGradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.SUB_GRADE, it, SyncOperation.DELETE, now) }
                gradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.GRADE, it, SyncOperation.DELETE, now) }
            }
            deleted
        }
        if (count > 0) syncChangeRecorder.notifyLocalDataChanged()
        count
    }

    override suspend fun deleteGradeById(gradeId: Int): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val deleted = transactionRunner.runInTransaction {
            val subGradeSyncIds = subGradeDao.getSyncIdsFromGradeId(gradeId)
            val gradeSyncId = gradeDao.getSyncIdById(gradeId)
            val ok = gradeDao.deleteGradeFromId(gradeId) == 1
            if (ok) {
                subGradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.SUB_GRADE, it, SyncOperation.DELETE, now) }
                if (gradeSyncId != null) {
                    syncChangeRecorder.record(SyncEntityType.GRADE, gradeSyncId, SyncOperation.DELETE, now)
                }
            }
            ok
        }
        if (deleted) syncChangeRecorder.notifyLocalDataChanged()
        deleted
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
        val now = System.currentTimeMillis()
        val updated = gradeDao.updateGradeById(
            gradeModel.id,
            gradeModel.title,
            gradeModel.description,
            gradeModel.gradeValue.getGradePercentage(),
            gradeModel.weight.getPercentage(),
            now,
        ) == 1
        if (updated) {
            gradeDao.getSyncIdById(gradeModel.id)?.let { syncId ->
                syncChangeRecorder.record(SyncEntityType.GRADE, syncId, SyncOperation.UPDATE, now, gradeModel.title)
            }
            syncChangeRecorder.notifyLocalDataChanged()
        }
        updated
    }

    override suspend fun updateGradeWithSubGrades(gradeDetailModel: GradeDetailModel): Boolean =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val updated = transactionRunner.runInTransaction {
                val ok = gradeDao.updateGradeById(
                    gradeDetailModel.id,
                    gradeDetailModel.title,
                    gradeDetailModel.description,
                    gradeDetailModel.gradeValue.getGradePercentage(),
                    gradeDetailModel.weight.getPercentage(),
                    now,
                ) == 1
                if (ok) {
                    gradeDao.getSyncIdById(gradeDetailModel.id)?.let { syncId ->
                        syncChangeRecorder.record(SyncEntityType.GRADE, syncId, SyncOperation.UPDATE, now, gradeDetailModel.title)
                    }
                    // Reconciliar sub-calificaciones preservando sus syncId existentes
                    val existingSubGrades = subGradeDao.getRawSubGradesFromGradeId(gradeDetailModel.id)
                    val existingById = existingSubGrades.associateBy { it.id }
                    val keptIds = mutableSetOf<Int>()

                    val toInsert = gradeDetailModel.subgrades.mapNotNull { subGrade ->
                        val existing = existingById[subGrade.id]
                        if (existing != null && subGrade.id > 0) {
                            keptIds.add(existing.id)
                            val newPct = subGrade.gradeValue.getGradePercentage()
                            if (existing.title != subGrade.title || existing.gradePercentage != newPct) {
                                subGradeDao.updateSubGradeById(existing.id, subGrade.title, newPct, now)
                                syncChangeRecorder.record(SyncEntityType.SUB_GRADE, existing.syncId, SyncOperation.UPDATE, now, subGrade.title)
                            }
                            null
                        } else {
                            subGrade.copy(gradeId = gradeDetailModel.id, id = 0).toSubGradeEntity()
                                .copy(syncId = UUID.randomUUID().toString(), updatedAt = now)
                        }
                    }

                    existingSubGrades.filter { it.id !in keptIds }.forEach { removed ->
                        subGradeDao.deleteSubGradeFromId(removed.id)
                        syncChangeRecorder.record(SyncEntityType.SUB_GRADE, removed.syncId, SyncOperation.DELETE, now, removed.title)
                    }

                    if (toInsert.isNotEmpty()) {
                        subGradeDao.insertSubGrades(toInsert)
                        toInsert.forEach { sg ->
                            syncChangeRecorder.record(SyncEntityType.SUB_GRADE, sg.syncId, SyncOperation.CREATE, now, sg.title)
                        }
                    }
                }
                ok
            }
            if (updated) syncChangeRecorder.notifyLocalDataChanged()
            updated
        }

    override suspend fun updateGrades(grades: List<GradeModel>): Int = withContext(Dispatchers.IO) {
        if (grades.isEmpty()) return@withContext 0
        val now = System.currentTimeMillis()
        val count = transactionRunner.runInTransaction {
            var updatedCount = 0
            grades.forEach { gradeModel ->
                val result = gradeDao.updateGradeById(
                    gradeModel.id,
                    gradeModel.title,
                    gradeModel.description,
                    gradeModel.gradeValue.getGradePercentage(),
                    gradeModel.weight.getPercentage(),
                    now,
                )
                if (result == 1) {
                    updatedCount++
                    gradeDao.getSyncIdById(gradeModel.id)?.let { syncId ->
                        syncChangeRecorder.record(SyncEntityType.GRADE, syncId, SyncOperation.UPDATE, now, gradeModel.title)
                    }
                }
            }
            updatedCount
        }
        if (count > 0) syncChangeRecorder.notifyLocalDataChanged()
        count
    }

    override suspend fun getSubGradesFromGrade(gradeId: Int): List<SubGradeModel> = withContext(Dispatchers.IO) {
        val grade = gradeDao.getGradeFromId(gradeId) ?: return@withContext emptyList()
        val typeGrade = typeGradeDao.getTypeGradeFromCourseId(grade.courseId)?.toTypeGradeModel()
            ?: throw IllegalStateException("Type grade not found")
        subGradeDao.getSubGradesFromGradeId(gradeId).map { it.toSubGradeModel(typeGrade) }
    }

    override suspend fun saveSubGrade(subGradeModel: SubGradeModel): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val syncId = UUID.randomUUID().toString()
        val id = subGradeDao.insertSubGrade(subGradeModel.toSubGradeEntity().copy(syncId = syncId, updatedAt = now))
        if (id != -1L) {
            syncChangeRecorder.record(SyncEntityType.SUB_GRADE, syncId, SyncOperation.CREATE, now, subGradeModel.title)
            syncChangeRecorder.notifyLocalDataChanged()
        }
        id
    }

    override suspend fun deleteAllSubGrades(): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val count = transactionRunner.runInTransaction {
            val subGradeSyncIds = subGradeDao.getAllSyncIds()
            subGradeDao.resetIncrementalSubGrade()
            val deleted = subGradeDao.deleteAllSubGrades()
            if (deleted > 0) {
                subGradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.SUB_GRADE, it, SyncOperation.DELETE, now) }
            }
            deleted
        }
        if (count > 0) syncChangeRecorder.notifyLocalDataChanged()
        count
    }

    override suspend fun deleteAllSubGradesFromGrade(gradeId: Int): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val count = transactionRunner.runInTransaction {
            val subGradeSyncIds = subGradeDao.getSyncIdsFromGradeId(gradeId)
            val deleted = subGradeDao.deleteAllSubGradesFromGradeId(gradeId)
            if (deleted > 0) {
                subGradeSyncIds.forEach { syncChangeRecorder.record(SyncEntityType.SUB_GRADE, it, SyncOperation.DELETE, now) }
            }
            deleted
        }
        if (count > 0) syncChangeRecorder.notifyLocalDataChanged()
        count
    }

    override suspend fun deleteSubGradeById(subGradeId: Int): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val deleted = transactionRunner.runInTransaction {
            val syncId = subGradeDao.getSyncIdById(subGradeId)
            val ok = subGradeDao.deleteSubGradeFromId(subGradeId) == 1
            if (ok && syncId != null) {
                syncChangeRecorder.record(SyncEntityType.SUB_GRADE, syncId, SyncOperation.DELETE, now)
            }
            ok
        }
        if (deleted) syncChangeRecorder.notifyLocalDataChanged()
        deleted
    }

    override suspend fun getSubGradeById(subGradeId: Int): SubGradeModel? = withContext(Dispatchers.IO) {
        val subGrade = subGradeDao.getSubGradeFromId(subGradeId) ?: return@withContext null
        val grade = gradeDao.getGradeFromId(subGrade.gradeId) ?: return@withContext null
        val typeGrade = typeGradeDao.getTypeGradeFromCourseId(grade.courseId)?.toTypeGradeModel()
            ?: throw IllegalStateException("Type grade not found")
        subGrade.toSubGradeModel(typeGrade)
    }

    override suspend fun updateSubGrade(subGradeModel: SubGradeModel): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updated = subGradeDao.updateSubGradeById(
            subGradeModel.id,
            subGradeModel.title,
            subGradeModel.gradeValue.getGradePercentage(),
            now,
        ) == 1
        if (updated) {
            subGradeDao.getSyncIdById(subGradeModel.id)?.let { syncId ->
                syncChangeRecorder.record(SyncEntityType.SUB_GRADE, syncId, SyncOperation.UPDATE, now, subGradeModel.title)
            }
            syncChangeRecorder.notifyLocalDataChanged()
        }
        updated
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
        val now = System.currentTimeMillis()
        val syncId = UUID.randomUUID().toString()
        val id = themePaletteDao.insertThemePalette(palette.toEntity().copy(syncId = syncId, updatedAt = now))
        if (id != -1L) {
            syncChangeRecorder.record(SyncEntityType.THEME_PALETTE, syncId, SyncOperation.CREATE, now, palette.title)
            syncChangeRecorder.notifyLocalDataChanged()
        }
        id
    }

    override suspend fun updateThemePalette(palette: AppColorPalette): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existingSyncId = themePaletteDao.getSyncIdById(palette.id) ?: UUID.randomUUID().toString()
        val updated = themePaletteDao.updateThemePalette(palette.toEntity().copy(syncId = existingSyncId, updatedAt = now)) == 1
        if (updated) {
            syncChangeRecorder.record(SyncEntityType.THEME_PALETTE, existingSyncId, SyncOperation.UPDATE, now, palette.title)
            syncChangeRecorder.notifyLocalDataChanged()
        }
        updated
    }

    override suspend fun deleteThemePaletteById(paletteId: Int): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val deleted = transactionRunner.runInTransaction {
            val syncId = themePaletteDao.getSyncIdById(paletteId)
            val ok = themePaletteDao.deleteThemePaletteById(paletteId) == 1
            if (ok && syncId != null) {
                syncChangeRecorder.record(SyncEntityType.THEME_PALETTE, syncId, SyncOperation.DELETE, now)
            }
            ok
        }
        if (deleted) syncChangeRecorder.notifyLocalDataChanged()
        deleted
    }
}
