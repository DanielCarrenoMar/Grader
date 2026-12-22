package com.app.grader.infrastructure.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.app.grader.infrastructure.database.entitites.TypeGradeEntity

@Dao
interface TypeGradeDao {
    @Query("SELECT * FROM type_grade ORDER BY id ASC")
    suspend fun getAllTypeGrades(): List<TypeGradeEntity>

    @Query("SELECT * FROM type_grade WHERE id = :typeGradeId")
    suspend fun getTypeGradeById(typeGradeId: Int): TypeGradeEntity?

    @Query(
        """
        SELECT tg.id, tg.title, tg.max, tg.min_to_pass, tg.is_from_system, tg.is_direct_percentage, tg.active, tg.sync_id, tg.updated_at
        FROM course c
        INNER JOIN type_grade tg ON tg.id = c.type_grade_id
        WHERE c.id = :courseId
        """
    )
    suspend fun getTypeGradeFromCourseId(courseId: Int): TypeGradeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceTypeGrades(typeGrades: List<TypeGradeEntity>): List<Long>

    @Query("DELETE FROM type_grade")
    suspend fun deleteAllTypeGrades(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTypeGrade(typeGrade: TypeGradeEntity): Long

    @Query("SELECT sync_id FROM type_grade WHERE id = :typeGradeId")
    suspend fun getSyncIdById(typeGradeId: Int): String?

    @Query("SELECT sync_id FROM type_grade")
    suspend fun getAllSyncIds(): List<String>

    @Query(
        "UPDATE type_grade SET title = :title, max = :max, min_to_pass = :minToPass, " +
            "is_from_system = :isFromSystem, is_direct_percentage = :isDirectPercentage, active = :active, updated_at = :updatedAt " +
            "WHERE id = :typeGradeId"
    )
    suspend fun updateTypeGradeById(
        typeGradeId: Int,
        title: String,
        max: Int,
        minToPass: Double?,
        isFromSystem: Boolean,
        isDirectPercentage: Boolean,
        active: Boolean,
        updatedAt: Long = System.currentTimeMillis(),
    ): Int

    @Query("UPDATE type_grade SET is_direct_percentage = :isDirectPercentage, updated_at = :updatedAt")
    suspend fun updateTypeGradeConfigurationForAll(isDirectPercentage: Boolean, updatedAt: Long = System.currentTimeMillis()): Int

    @Query("UPDATE type_grade SET min_to_pass = :minToPass, updated_at = :updatedAt WHERE id = :typeGradeId")
    suspend fun updateMinToPassById(typeGradeId: Int, minToPass: Double?, updatedAt: Long = System.currentTimeMillis()): Int

    @Query("DELETE FROM type_grade WHERE id = :typeGradeId")
    suspend fun deleteTypeGradeFromId(typeGradeId: Int): Int
}