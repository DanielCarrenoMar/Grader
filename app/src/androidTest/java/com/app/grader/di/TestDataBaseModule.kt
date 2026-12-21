package com.app.grader.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.app.grader.infrastructure.database.AppDatabase
import com.app.grader.infrastructure.database.seedThemePalettes
import com.app.grader.infrastructure.database.seedTypeGrade
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [DataBaseModule::class],
)
object TestDataBaseModule {

    @Singleton
    @Provides
    fun provideRoomDatabase(@ApplicationContext appContext: Context): AppDatabase {
        val seedCallback = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                seedTypeGrade(db)
                seedThemePalettes(db)
            }
        }
        return Room.inMemoryDatabaseBuilder(appContext, AppDatabase::class.java)
            .allowMainThreadQueries()
            .addCallback(seedCallback)
            .build()
    }

    @Singleton
    @Provides
    fun provideSemesterDao(db: AppDatabase) = db.getSemesterDao()

    @Singleton
    @Provides
    fun provideCourseDao(db: AppDatabase) = db.getCourseDao()

    @Singleton
    @Provides
    fun provideGradeDao(db: AppDatabase) = db.getGradeDao()

    @Singleton
    @Provides
    fun provideSubGradeDao(db: AppDatabase) = db.getSubGradeDao()

    @Singleton
    @Provides
    fun provideTypeGradeDao(db: AppDatabase) = db.getTypeGradeDao()

    @Singleton
    @Provides
    fun provideThemePaletteDao(db: AppDatabase) = db.getThemePaletteDao()
}
