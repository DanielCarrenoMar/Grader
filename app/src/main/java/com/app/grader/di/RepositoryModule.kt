package com.app.grader.di

import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.repository.BackupRepository
import com.app.grader.domain.repository.DistributionPlatformRepository
import com.app.grader.domain.repository.DriveAuthProvider
import com.app.grader.domain.repository.DriveSyncRepository
import com.app.grader.domain.repository.LocalStorageRepository
import com.app.grader.infrastructure.appConfig.SharedPreferencesAppConfigRepository
import com.app.grader.infrastructure.backup.BackupRepositoryImpl
import com.app.grader.infrastructure.database.repository.LocalStorageRepositoryImpl
import com.app.grader.infrastructure.playStore.PlayStoreDistributionRepositoryImp
import com.app.grader.infrastructure.sync.DefaultSyncChangeRecorder
import com.app.grader.infrastructure.sync.DriveSyncRepositoryImpl
import com.app.grader.infrastructure.sync.GoogleDriveAuthProvider
import com.app.grader.infrastructure.sync.SyncChangeRecorder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Singleton
    @Binds
    abstract fun bindLocalStorageRepository(
        localStorageRepositoryImpl: LocalStorageRepositoryImpl
    ): LocalStorageRepository

    @Singleton
    @Binds
    abstract fun bindDistributionPlatformRepository(
        playStoreDistributionRepositoryImp: PlayStoreDistributionRepositoryImp
    ): DistributionPlatformRepository

    @Singleton
    @Binds
    abstract fun bindAppConfigRepository(
        sharedPreferencesAppConfigRepository: SharedPreferencesAppConfigRepository
    ): AppConfigRepository

    @Singleton
    @Binds
    abstract fun bindBackupRepository(
        backupRepositoryImpl: BackupRepositoryImpl
    ): BackupRepository

    @Singleton
    @Binds
    abstract fun bindDriveAuthProvider(
        googleDriveAuthProvider: GoogleDriveAuthProvider
    ): DriveAuthProvider

    @Singleton
    @Binds
    abstract fun bindDriveSyncRepository(
        driveSyncRepositoryImpl: DriveSyncRepositoryImpl
    ): DriveSyncRepository

    @Singleton
    @Binds
    abstract fun bindSyncChangeRecorder(
        defaultSyncChangeRecorder: DefaultSyncChangeRecorder
    ): SyncChangeRecorder
}