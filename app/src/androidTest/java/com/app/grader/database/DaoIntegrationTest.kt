package com.app.grader.database

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.app.grader.infrastructure.database.AppDatabase
import com.app.grader.infrastructure.database.entitites.CourseEntity
import com.app.grader.infrastructure.database.entitites.GradeEntity
import com.app.grader.infrastructure.database.entitites.SemesterEntity
import com.app.grader.infrastructure.database.entitites.SubGradeEntity
import com.app.grader.infrastructure.database.seedThemePalettes
import com.app.grader.infrastructure.database.seedTypeGrade
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DaoIntegrationTest {

    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val seedCallback = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                seedTypeGrade(db)
                seedThemePalettes(db)
            }
        }
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .addCallback(seedCallback)
            .build()
        // Trigger onCreate callback
        db.openHelper.writableDatabase
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun seed_populatesSystemTypeGradesAndThemePalettes() = runBlocking {
        val typeGrades = db.getTypeGradeDao().getAllTypeGrades()
        val palettes = db.getThemePaletteDao().getAllThemePalettes()

        assertTrue(typeGrades.size >= 4)
        assertTrue(typeGrades.all { it.isFromSystem })
        assertTrue(palettes.size >= 2)
        assertTrue(palettes.any { !it.isDark && it.isFromSystem })
        assertTrue(palettes.any { it.isDark && it.isFromSystem })
    }

    @Test
    fun courseStatistics_excludesBlankNullGradesFromEvaluatedPercentage() = runBlocking {
        val courseId = db.getCourseDao().insertCourse(
            CourseEntity(semesterId = null, typeGradeId = 3, title = "Cálculo", uc = 4)
        ).toInt()

        // 80% grade with 50% weight => 40 accumulated points
        db.getGradeDao().insertGrade(
            GradeEntity(courseId = courseId, title = "P1", description = "", gradePercentage = 80.0, weightingPercentage = 50.0)
        )
        // Blank grade (null) with 50% weight => excluded from evaluatedPercentage
        db.getGradeDao().insertGrade(
            GradeEntity(courseId = courseId, title = "P2", description = "", gradePercentage = null, weightingPercentage = 50.0)
        )

        val stats = db.getCourseDao().getCourseStatistics(courseId)
        assertEquals(100.0, stats.totalPercentage, 1e-6)
        assertEquals(50.0, stats.evaluatedPercentage, 1e-6)
        assertEquals(40.0, stats.accumulatePoints, 1e-6)
    }

    @Test
    fun transferSemesterToSemester_movesCoursesBetweenActiveAndArchived() = runBlocking {
        val semesterId = db.getSemesterDao().insertSemester(SemesterEntity(title = "2026-I")).toInt()
        val courseId = db.getCourseDao().insertCourse(
            CourseEntity(semesterId = null, typeGradeId = 3, title = "Física", uc = 3)
        ).toInt()

        val movedToArchive = db.getSemesterDao().transferSemesterToSemester(null, semesterId)
        assertEquals(1, movedToArchive)
        assertEquals(0, db.getSemesterDao().getCoursesCountById(null))
        assertEquals(1, db.getSemesterDao().getCoursesCountById(semesterId))

        val movedBack = db.getSemesterDao().transferSemesterToSemester(semesterId, null)
        assertEquals(1, movedBack)
        assertEquals(1, db.getSemesterDao().getCoursesCountById(null))
        assertEquals(courseId, db.getCourseDao().getAllCoursesFromSemesterId(null).single().id)
    }

    @Test
    fun subGrades_areRetrievedAndDeletedByGradeId() = runBlocking {
        val courseId = db.getCourseDao().insertCourse(
            CourseEntity(semesterId = null, typeGradeId = 3, title = "Química", uc = 2)
        ).toInt()
        val gradeId = db.getGradeDao().insertGrade(
            GradeEntity(courseId = courseId, title = "Lab", description = "", gradePercentage = 75.0, weightingPercentage = 20.0)
        ).toInt()
        db.getSubGradeDao().insertSubGrade(SubGradeEntity(gradeId = gradeId, title = "S1", gradePercentage = 70.0))
        db.getSubGradeDao().insertSubGrade(SubGradeEntity(gradeId = gradeId, title = "S2", gradePercentage = null))

        val subs = db.getSubGradeDao().getSubGradesFromGradeId(gradeId)
        assertEquals(2, subs.size)
        assertNotNull(subs.first { it.title == "S1" }.gradePercentage)
        assertNull(subs.first { it.title == "S2" }.gradePercentage)

        db.getSubGradeDao().deleteAllSubGradesFromGradeId(gradeId)
        assertEquals(0, db.getSubGradeDao().getSubGradesFromGradeId(gradeId).size)
    }
}
