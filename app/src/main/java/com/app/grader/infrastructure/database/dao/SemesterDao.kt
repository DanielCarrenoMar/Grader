package com.app.grader.infrastructure.database.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.app.grader.infrastructure.database.entitites.SemesterEntity

data class SemesterSummaryRow(
    @ColumnInfo(name = "id") val id: Int,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "course_count") val courseCount: Int,
    @ColumnInfo(name = "total_uc") val totalUc: Int,
    @ColumnInfo(name = "average") val average: Double?,
    @ColumnInfo(name = "external_source") val externalSource: String? = null,
)

data class SemesterStatistics(
    @ColumnInfo(name = "totalCourses") val totalCourses: Int,
    @ColumnInfo(name = "totalWeight") val totalWeight: Int,
    @ColumnInfo(name = "totalAverage") val totalAverage: Double?,
)

@Dao
interface SemesterDao {

    @Query("SELECT * FROM semester ORDER BY id DESC")
    suspend fun getAllSemesters(): List<SemesterEntity>

    @Query(
        "SELECT s.id, s.title, " +
            "COUNT(c.id) AS course_count, " +
            "COALESCE(SUM(c.uc), 0) AS total_uc, " +
            "SUM(CASE WHEN ca.course_average IS NOT NULL THEN ca.course_average * c.uc ELSE 0 END) / " +
            "NULLIF(SUM(CASE WHEN ca.course_average IS NOT NULL THEN c.uc ELSE 0 END), 0) AS average, " +
            "s.external_source " +
            "FROM semester s " +
            "LEFT JOIN course c ON c.semester_id = s.id " +
            "LEFT JOIN (" +
            "SELECT g.course_id, SUM(COALESCE(g.grade_percentage, 0) * g.weighting_percentage) / NULLIF(SUM(g.weighting_percentage), 0) AS course_average " +
            "FROM grade g GROUP BY g.course_id" +
            ") ca ON ca.course_id = c.id " +
            "GROUP BY s.id ORDER BY s.id DESC"
    )
    suspend fun getAllSemestersWithSummary(): List<SemesterSummaryRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceSemesters(semesters: List<SemesterEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSemester(semester: SemesterEntity): Long

    @Query("UPDATE semester SET title = :title, updated_at = :updatedAt WHERE id = :semesterId")
    suspend fun updateSemesterById(semesterId: Int, title: String, updatedAt: Long = System.currentTimeMillis()): Int

    @Query("SELECT sync_id FROM semester WHERE id = :semesterId")
    suspend fun getSyncIdById(semesterId: Int): String?

    @Query("SELECT sync_id FROM semester")
    suspend fun getAllSyncIds(): List<String>

    @Query("DELETE FROM semester")
    suspend fun deleteAllSemesters(): Int

    @Query("DELETE FROM semester WHERE id = :semesterId")
    suspend fun deleteSemesterById(semesterId: Int): Int

    @Query("DELETE FROM sqlite_sequence WHERE name = 'semester'")
    suspend fun resetIncrementalSemester()

    @Query("SELECT * FROM semester WHERE id = :semesterId")
    suspend fun getSemesterById(semesterId: Int): SemesterEntity?

    @Query("SELECT COUNT(*) FROM course WHERE ( (:semesterId IS NULL AND semester_id IS NULL) OR semester_id = :semesterId )")
    suspend fun getCoursesCountById(semesterId: Int?): Int

    @Query("SELECT SUM(uc) FROM course WHERE ( (:semesterId IS NULL AND semester_id IS NULL) OR semester_id = :semesterId )")
    suspend fun getSemesterUCSum(semesterId: Int?): Int

    @Query(
        "SELECT " +
                "SUM(course_average * uc) / NULLIF(SUM(uc), 0) " +
                "FROM (" +
                "SELECT c.id AS course_id, c.uc AS uc, " +
                "SUM(COALESCE(g.grade_percentage, 0) * g.weighting_percentage) / NULLIF(SUM(g.weighting_percentage), 0) AS course_average " +
                "FROM course c " +
                "INNER JOIN grade g ON c.id = g.course_id " +
                "WHERE ( (:semesterId IS NULL AND c.semester_id IS NULL) OR c.semester_id = :semesterId ) " +
                "GROUP BY c.id, c.uc" +
                ")"
    )
    suspend fun getAverageFromSemester(semesterId: Int?): Double?

    /**
     * Agrega estadísticas globales sobre todos los semestres guardados
     * (todas las asignaturas cuyo semester_id apunta a un semestre existente).
     */
    @Query(
        "SELECT " +
            "(SELECT COUNT(*) FROM course c INNER JOIN semester s ON c.semester_id = s.id) AS totalCourses, " +
            "(SELECT COALESCE(SUM(c.uc), 0) FROM course c INNER JOIN semester s ON c.semester_id = s.id) AS totalWeight, " +
            "(SELECT " +
                "(CASE WHEN :averageCoursesRounded = 1 THEN SUM(ROUND(course_average) * uc) ELSE SUM(course_average * uc) END) / NULLIF(SUM(uc), 0) " +
                "FROM (" +
                    "SELECT c.id AS course_id, c.uc AS uc, " +
                    "SUM((COALESCE(g.grade_percentage, 0) * g.weighting_percentage) / 100.0) AS course_average " +
                    "FROM course c " +
                    "INNER JOIN grade g ON c.id = g.course_id " +
                    "GROUP BY c.id, c.uc" +
                ")" +
            ") AS totalAverage"
    )
    suspend fun getSemestersStatistics(averageCoursesRounded: Boolean): SemesterStatistics

    @Query("UPDATE course SET semester_id = :semesterIdReceiver, updated_at = :updatedAt WHERE ( (:semesterIdSender IS NULL AND semester_id IS NULL) OR semester_id = :semesterIdSender )")
    suspend fun transferSemesterToSemester(
        semesterIdSender: Int?,
        semesterIdReceiver: Int?,
        updatedAt: Long = System.currentTimeMillis(),
    ): Int
}