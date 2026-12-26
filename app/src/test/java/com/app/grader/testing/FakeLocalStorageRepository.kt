package com.app.grader.testing

import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.CourseStatisticsModel
import com.app.grader.domain.model.GradeDetailModel
import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.model.SemesterModel
import com.app.grader.domain.model.SemesterStatisticsModel
import com.app.grader.domain.model.SubGradeModel
import com.app.grader.domain.model.TypeGradeModel
import com.app.grader.domain.repository.LocalStorageRepository
import com.app.grader.domain.types.GradeValue
import com.app.grader.domain.types.Percentage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeLocalStorageRepository : LocalStorageRepository {
    private var nextSemesterId = 1
    private var nextCourseId = 1
    private var nextGradeId = 1
    private var nextSubGradeId = 1
    private var nextTypeGradeId = 10
    private var nextPaletteId = 10

    val semesters = mutableListOf<SemesterModel>()
    val courses = mutableListOf<CourseModel>()
    val grades = mutableListOf<GradeModel>()
    val subGrades = mutableListOf<SubGradeModel>()
    val typeGrades = mutableListOf<TypeGradeModel>(
        TypeGradeModel(id = 1, title = "Base 7 (0-7)", max = 7, minToPass = 4.0, isFromSystem = true, isDirectPercentage = false),
        TypeGradeModel(id = 2, title = "Base 10 (0-10)", max = 10, minToPass = 4.0, isFromSystem = true, isDirectPercentage = false),
        TypeGradeModel(id = 3, title = "Base 20 (0-20)", max = 20, minToPass = 9.5, isFromSystem = true, isDirectPercentage = false),
        TypeGradeModel(id = 4, title = "Base 100 (0-100)", max = 100, minToPass = 50.0, isFromSystem = true, isDirectPercentage = false),
    )

    private val palettesFlow = MutableStateFlow(
        listOf(
            AppColorPalette.defaultLight(),
            AppColorPalette.defaultDark(),
        )
    )

    var failNextSaveGradeMessage: String? = null
    var failNextUpdateGradeMessage: String? = null
    var failNextSaveSemesterMessage: String? = null
    var failNextTransferSemesterMessage: String? = null
    var failNextDeleteAllSemestersMessage: String? = null
    var failNextDeleteTypeGradeMessage: String? = null

    val saveGradeCalls = mutableListOf<GradeModel>()
    val updateGradeCalls = mutableListOf<GradeModel>()
    val saveSubGradeCalls = mutableListOf<SubGradeModel>()
    val updateSubGradeCalls = mutableListOf<SubGradeModel>()
    val transferCalls = mutableListOf<Pair<Int?, Int?>>()
    val deleteAllSemestersCalls = mutableListOf<Unit>()
    val deleteAllCoursesCalls = mutableListOf<Unit>()
    val deleteAllGradesCalls = mutableListOf<Unit>()
    val deleteAllSubGradesCalls = mutableListOf<Unit>()

    // --- Semesters ---

    override suspend fun saveSemester(semesterModel: SemesterModel): Long {
        failNextSaveSemesterMessage?.let {
            failNextSaveSemesterMessage = null
            throw RuntimeException(it)
        }
        val id = nextSemesterId++
        semesters.add(semesterModel.copy(id = id))
        return id.toLong()
    }

    override suspend fun deleteAllSemesters(): Int {
        failNextDeleteAllSemestersMessage?.let {
            failNextDeleteAllSemestersMessage = null
            throw RuntimeException(it)
        }
        deleteAllSemestersCalls.add(Unit)
        val count = semesters.size
        semesters.clear()
        return count
    }

    override suspend fun deleteSemesterById(semesterId: Int): Boolean {
        courses.removeAll { it.semesterId == semesterId }
        return semesters.removeAll { it.id == semesterId }
    }

    override suspend fun getAllSemesters(): List<SemesterModel> = semesters.map { s ->
        s.copy(
            size = getSizeOfSemesters(s.id),
            weight = getWeightOfSemester(s.id),
            average = getAverageFromSemester(s.id),
        )
    }

    override suspend fun getSemesterById(semesterId: Int): SemesterModel? =
        semesters.firstOrNull { it.id == semesterId }

    override suspend fun getAverageFromSemester(semesterId: Int?): GradeValue {
        val semesterCourses = courses.filter { it.semesterId == semesterId }
        val totalUc = semesterCourses.sumOf { it.uc }
        if (semesterCourses.isEmpty() || totalUc == 0) return GradeValue(null, 9.5, 20)
        val weightedSum = semesterCourses.sumOf { course ->
            (course.average.getValue() ?: 0.0) * course.uc
        }
        return GradeValue(weightedSum / totalUc, 9.5, 20)
    }

    override suspend fun getSizeOfSemesters(semesterId: Int?): Int =
        courses.count { it.semesterId == semesterId }

    override suspend fun getWeightOfSemester(semesterId: Int?): Int =
        courses.filter { it.semesterId == semesterId }.sumOf { it.uc }

    override suspend fun updateSemester(semesterModel: SemesterModel): Boolean {
        val idx = semesters.indexOfFirst { it.id == semesterModel.id }
        if (idx == -1) return false
        semesters[idx] = semesterModel
        return true
    }

    override suspend fun transferSemesterToSemester(semesterIdSender: Int?, semesterIdReceiver: Int?): Int {
        failNextTransferSemesterMessage?.let {
            failNextTransferSemesterMessage = null
            throw RuntimeException(it)
        }
        transferCalls.add(semesterIdSender to semesterIdReceiver)
        var count = 0
        for (i in courses.indices) {
            if (courses[i].semesterId == semesterIdSender) {
                courses[i] = courses[i].copy(semesterId = semesterIdReceiver)
                count++
            }
        }
        return count
    }

    override suspend fun getTotalSemestersStatistics(averageCourseRounded: Boolean): SemesterStatisticsModel {
        val allCourses = courses.toList()
        return SemesterStatisticsModel(
            totalAverage = if (allCourses.isEmpty()) GradeValue(null, 9.5, 20) else GradeValue(15.0, 9.5, 20),
            totalCourses = allCourses.size,
            totalWeight = allCourses.sumOf { it.uc },
        )
    }

    // --- Courses ---

    override suspend fun getAverageFromCourse(courseId: Int): GradeValue {
        val course = courses.firstOrNull { it.id == courseId } ?: return GradeValue()
        val typeGrade = typeGrades.firstOrNull { it.id == course.typeGradeId } ?: course.typeGradeModel
        val courseGrades = grades.filter { it.courseId == courseId }
        val evaluatedPct = courseGrades.sumOf { if (it.gradeValue.isNotBlank()) it.weight.getPercentage() else 0.0 }
        if (evaluatedPct <= 0.0) return GradeValue(null, typeGrade.minToPass, typeGrade.max)
        val accumulatedPct = courseGrades.sumOf { grade ->
            val pct = grade.getGradePercentage() ?: 0.0
            (grade.weight.getPercentage() / 100.0) * pct
        }
        val avgPct = accumulatedPct * 100.0 / evaluatedPct
        return GradeValue.createFromGradePercentage(avgPct, typeGrade.minToPass, typeGrade.max)
    }

    override suspend fun getTotalPercentageFromCourse(courseId: Int): Percentage {
        val total = grades.filter { it.courseId == courseId }.sumOf { it.weight.getPercentage() }
        return Percentage(total)
    }

    override suspend fun getCourseStatistics(courseId: Int): CourseStatisticsModel {
        val course = courses.firstOrNull { it.id == courseId }
        val typeGrade = course?.let { c -> typeGrades.firstOrNull { it.id == c.typeGradeId } ?: c.typeGradeModel }
            ?: TypeGradeModel(id = 3, title = "Base 20", max = 20, minToPass = 9.5, isFromSystem = true, isDirectPercentage = false)
        val courseGrades = grades.filter { it.courseId == courseId }
        val totalPct = courseGrades.sumOf { it.weight.getPercentage() }
        val evaluatedPct = courseGrades.sumOf { if (it.gradeValue.isNotBlank()) it.weight.getPercentage() else 0.0 }
        val accumulatedPct = courseGrades.sumOf { grade ->
            val pct = grade.getGradePercentage() ?: 0.0
            (grade.weight.getPercentage() / 100.0) * pct
        }
        val max = if (typeGrade.isDirectPercentage) 100.0 else typeGrade.max.toDouble()
        return CourseStatisticsModel(
            totalPercentage = Percentage(totalPct),
            accumulatePoints = accumulatedPct * max / 100.0,
            pendingPoints = (100.0 - evaluatedPct) * max / 100.0,
        )
    }

    override suspend fun saveCourse(courseModel: CourseModel): Long {
        val id = if (courseModel.id > 0) courseModel.id else nextCourseId++
        val typeGrade = typeGrades.firstOrNull { it.id == courseModel.typeGradeId } ?: courseModel.typeGradeModel
        courses.add(courseModel.copy(id = id, typeGradeModel = typeGrade))
        return id.toLong()
    }

    override suspend fun deleteAllCourses(): Int {
        deleteAllCoursesCalls.add(Unit)
        val count = courses.size
        courses.clear()
        return count
    }

    override suspend fun deleteAllCoursesFromSemester(semesterId: Int?): Int {
        val toRemove = courses.filter { it.semesterId == semesterId }.map { it.id }.toSet()
        grades.removeAll { it.courseId in toRemove }
        return if (courses.removeAll { it.id in toRemove }) toRemove.size else 0
    }

    override suspend fun deleteCourseById(courseId: Int): Boolean {
        grades.removeAll { it.courseId == courseId }
        return courses.removeAll { it.id == courseId }
    }

    override suspend fun getAllCourses(): List<CourseModel> = courses.toList()

    override suspend fun getCoursesFromSemester(semesterId: Int?): List<CourseModel> =
        courses.filter { it.semesterId == semesterId }

    override suspend fun getCourseById(courseId: Int): CourseModel? =
        courses.firstOrNull { it.id == courseId }

    override suspend fun updateCourse(courseModel: CourseModel): Boolean {
        val idx = courses.indexOfFirst { it.id == courseModel.id }
        if (idx == -1) return false
        val typeGrade = typeGrades.firstOrNull { it.id == courseModel.typeGradeId } ?: courseModel.typeGradeModel
        courses[idx] = courseModel.copy(typeGradeModel = typeGrade)
        return true
    }

    override suspend fun updateTypeGradeForAllCourses(typeGradeId: Int): Int {
        val typeGrade = typeGrades.firstOrNull { it.id == typeGradeId } ?: return 0
        for (i in courses.indices) {
            courses[i] = courses[i].copy(typeGradeId = typeGradeId, typeGradeModel = typeGrade)
        }
        return courses.size
    }

    override suspend fun reassignCoursesTypeGrade(oldTypeGradeId: Int, newTypeGradeId: Int): Int {
        val typeGrade = typeGrades.firstOrNull { it.id == newTypeGradeId } ?: return 0
        var count = 0
        for (i in courses.indices) {
            if (courses[i].typeGradeId == oldTypeGradeId) {
                courses[i] = courses[i].copy(typeGradeId = newTypeGradeId, typeGradeModel = typeGrade)
                count++
            }
        }
        return count
    }

    // --- TypeGrades ---

    override suspend fun getAllTypeGrades(): List<TypeGradeModel> = typeGrades.toList()

    override suspend fun getTypeGradeById(typeGradeId: Int): TypeGradeModel? =
        typeGrades.firstOrNull { it.id == typeGradeId }

    override suspend fun getTypeGradeFromCourse(courseId: Int): TypeGradeModel? {
        val course = courses.firstOrNull { it.id == courseId } ?: return null
        return typeGrades.firstOrNull { it.id == course.typeGradeId } ?: course.typeGradeModel
    }

    override suspend fun saveTypeGrade(typeGradeModel: TypeGradeModel): Long {
        val id = if (typeGradeModel.id > 0) typeGradeModel.id else nextTypeGradeId++
        typeGrades.add(typeGradeModel.copy(id = id))
        return id.toLong()
    }

    override suspend fun updateTypeGrade(typeGradeModel: TypeGradeModel): Boolean {
        val idx = typeGrades.indexOfFirst { it.id == typeGradeModel.id }
        if (idx == -1) return false
        typeGrades[idx] = typeGradeModel
        return true
    }

    override suspend fun updateTypeGradeConfigurationForAll(isDirectPercentage: Boolean): Int {
        for (i in typeGrades.indices) {
            typeGrades[i] = typeGrades[i].copy(isDirectPercentage = isDirectPercentage)
        }
        return typeGrades.size
    }

    override suspend fun updateTypeGradeMinToPass(typeGradeId: Int, minToPass: Double?): Boolean {
        val idx = typeGrades.indexOfFirst { it.id == typeGradeId }
        if (idx == -1) return false
        typeGrades[idx] = typeGrades[idx].copy(minToPass = minToPass)
        return true
    }

    override suspend fun deleteTypeGradeById(typeGradeId: Int): Boolean {
        failNextDeleteTypeGradeMessage?.let {
            failNextDeleteTypeGradeMessage = null
            throw RuntimeException(it)
        }
        return typeGrades.removeAll { it.id == typeGradeId }
    }

    override suspend fun deleteTypeGradeAndReassign(typeGradeId: Int, fallbackTypeGradeId: Int): Boolean {
        reassignCoursesTypeGrade(typeGradeId, fallbackTypeGradeId)
        return deleteTypeGradeById(typeGradeId)
    }

    // --- Grades ---

    override suspend fun getGradesFromCourse(courseId: Int): List<GradeModel> =
        grades.filter { it.courseId == courseId }

    override suspend fun getGradesFromSemester(semesterId: Int?): List<GradeModel> {
        val courseIds = courses.filter { it.semesterId == semesterId }.map { it.id }.toSet()
        return grades.filter { it.courseId in courseIds }
    }

    override suspend fun getGradesFromSemesterLessThan(semesterId: Int?): List<GradeModel> =
        grades.toList()

    override suspend fun saveGrade(gradeModel: GradeModel): Long {
        failNextSaveGradeMessage?.let {
            failNextSaveGradeMessage = null
            throw IllegalArgumentException(it)
        }
        val id = if (gradeModel.id > 0) gradeModel.id else nextGradeId++
        val saved = GradeModel(
            courseId = gradeModel.courseId,
            title = gradeModel.title,
            description = gradeModel.description,
            gradeValueRaw = gradeModel.gradeValue.getValue(),
            typeGradeModel = gradeModel.typeGradeModel,
            weight = gradeModel.weight,
            id = id,
            createdAt = gradeModel.createdAt,
            externalSource = gradeModel.externalSource,
        )
        grades.add(saved)
        saveGradeCalls.add(saved)
        return id.toLong()
    }

    override suspend fun saveGradeWithSubGrades(gradeDetailModel: GradeDetailModel): Long {
        val id = saveGrade(gradeDetailModel)
        val gradeId = id.toInt()
        if (gradeId != -1) {
            gradeDetailModel.subgrades.forEach { subGrade ->
                saveSubGrade(subGrade.copy(gradeId = gradeId))
            }
        }
        return id
    }

    override suspend fun deleteAllGrades(): Int {
        deleteAllGradesCalls.add(Unit)
        val count = grades.size
        grades.clear()
        return count
    }

    override suspend fun deleteAllGradesFromCourse(courseId: Int): Int {
        val removedIds = grades.filter { it.courseId == courseId }.map { it.id }.toSet()
        subGrades.removeAll { it.gradeId in removedIds }
        return if (grades.removeAll { it.courseId == courseId }) removedIds.size else 0
    }

    override suspend fun deleteGradeById(gradeId: Int): Boolean {
        subGrades.removeAll { it.gradeId == gradeId }
        return grades.removeAll { it.id == gradeId }
    }

    override suspend fun getAllGrades(): List<GradeModel> = grades.toList()

    override suspend fun getGradeById(gradeId: Int): GradeModel? =
        grades.firstOrNull { it.id == gradeId }

    override suspend fun updateGrade(gradeModel: GradeModel): Boolean {
        failNextUpdateGradeMessage?.let {
            failNextUpdateGradeMessage = null
            throw IllegalArgumentException(it)
        }
        updateGradeCalls.add(gradeModel)
        val idx = grades.indexOfFirst { it.id == gradeModel.id }
        if (idx == -1) return false
        grades[idx] = gradeModel
        return true
    }

    override suspend fun updateGradeWithSubGrades(gradeDetailModel: GradeDetailModel): Boolean {
        val updated = updateGrade(gradeDetailModel)
        if (!updated) return false
        deleteAllSubGradesFromGrade(gradeDetailModel.id)
        gradeDetailModel.subgrades.forEach { subGrade ->
            saveSubGrade(subGrade.copy(gradeId = gradeDetailModel.id))
        }
        return true
    }

    override suspend fun updateGrades(grades: List<GradeModel>): Int {
        var count = 0
        grades.forEach { if (updateGrade(it)) count++ }
        return count
    }

    // --- SubGrades ---

    override suspend fun getSubGradesFromGrade(gradeId: Int): List<SubGradeModel> =
        subGrades.filter { it.gradeId == gradeId }

    override suspend fun saveSubGrade(subGradeModel: SubGradeModel): Long {
        val id = if (subGradeModel.id > 0) subGradeModel.id else nextSubGradeId++
        val saved = subGradeModel.copy(id = id)
        subGrades.add(saved)
        saveSubGradeCalls.add(saved)
        return id.toLong()
    }

    override suspend fun deleteAllSubGrades(): Int {
        deleteAllSubGradesCalls.add(Unit)
        val count = subGrades.size
        subGrades.clear()
        return count
    }

    override suspend fun deleteAllSubGradesFromGrade(gradeId: Int): Int {
        val count = subGrades.count { it.gradeId == gradeId }
        subGrades.removeAll { it.gradeId == gradeId }
        return count
    }

    override suspend fun deleteSubGradeById(subGradeId: Int): Boolean =
        subGrades.removeAll { it.id == subGradeId }

    override suspend fun getSubGradeById(subGradeId: Int): SubGradeModel? =
        subGrades.firstOrNull { it.id == subGradeId }

    override suspend fun updateSubGrade(subGradeModel: SubGradeModel): Boolean {
        updateSubGradeCalls.add(subGradeModel)
        val idx = subGrades.indexOfFirst { it.id == subGradeModel.id }
        if (idx == -1) return false
        subGrades[idx] = subGradeModel
        return true
    }

    // --- Theme Palettes ---

    override suspend fun getAllThemePalettes(): List<AppColorPalette> = palettesFlow.value

    override fun observeAllThemePalettes(): Flow<List<AppColorPalette>> = palettesFlow

    override suspend fun getThemePaletteById(paletteId: Int): AppColorPalette? =
        palettesFlow.value.firstOrNull { it.id == paletteId }

    override fun observeThemePaletteById(paletteId: Int): Flow<AppColorPalette?> =
        palettesFlow.map { list -> list.firstOrNull { it.id == paletteId } }

    override suspend fun saveThemePalette(palette: AppColorPalette): Long {
        val id = nextPaletteId++
        palettesFlow.value = palettesFlow.value + palette.copy(id = id)
        return id.toLong()
    }

    override suspend fun updateThemePalette(palette: AppColorPalette): Boolean {
        val current = palettesFlow.value
        val idx = current.indexOfFirst { it.id == palette.id }
        if (idx == -1) return false
        palettesFlow.value = current.toMutableList().apply { set(idx, palette) }
        return true
    }

    override suspend fun deleteThemePaletteById(paletteId: Int): Boolean {
        val current = palettesFlow.value
        val updated = current.filterNot { it.id == paletteId }
        if (updated.size == current.size) return false
        palettesFlow.value = updated
        return true
    }
}
