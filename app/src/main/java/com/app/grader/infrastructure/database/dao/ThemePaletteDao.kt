package com.app.grader.infrastructure.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.app.grader.infrastructure.database.entitites.ThemePaletteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ThemePaletteDao {
    @Query("SELECT * FROM theme_palette ORDER BY is_from_system DESC, id ASC")
    suspend fun getAllThemePalettes(): List<ThemePaletteEntity>

    @Query("SELECT * FROM theme_palette ORDER BY is_from_system DESC, id ASC")
    fun observeAllThemePalettes(): Flow<List<ThemePaletteEntity>>

    @Query("SELECT * FROM theme_palette WHERE id = :id")
    suspend fun getThemePaletteById(id: Int): ThemePaletteEntity?

    @Query("SELECT * FROM theme_palette WHERE id = :id")
    fun observeThemePaletteById(id: Int): Flow<ThemePaletteEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceThemePalettes(entities: List<ThemePaletteEntity>): List<Long>

    @Query("DELETE FROM theme_palette")
    suspend fun deleteAllThemePalettes(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertThemePalette(entity: ThemePaletteEntity): Long

    @Update
    suspend fun updateThemePalette(entity: ThemePaletteEntity): Int

    @Query("SELECT sync_id FROM theme_palette WHERE id = :id")
    suspend fun getSyncIdById(id: Int): String?

    @Query("DELETE FROM theme_palette WHERE id = :id")
    suspend fun deleteThemePaletteById(id: Int): Int
}
