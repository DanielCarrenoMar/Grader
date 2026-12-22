package com.app.grader.infrastructure.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.app.grader.domain.repository.DriveSyncRepository
import com.app.grader.domain.repository.DriveSyncResult
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

class DriveSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface DriveSyncEntryPoint {
        fun driveSyncRepository(): DriveSyncRepository
    }

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            DriveSyncEntryPoint::class.java,
        )
        val repository = entryPoint.driveSyncRepository()
        val status = repository.getStatus()
        if (!status.isAuthConfigured || !status.isSyncEnabled) {
            return Result.success()
        }
        val appVersion = runCatching {
            applicationContext.packageManager
                .getPackageInfo(applicationContext.packageName, 0)
                .versionName
                .orEmpty()
        }.getOrDefault("")

        return when (repository.syncNow(appVersion)) {
            is DriveSyncResult.Success -> Result.success()
            is DriveSyncResult.NotConfigured,
            is DriveSyncResult.NotSignedIn -> Result.success()
            is DriveSyncResult.Error -> if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val UNIQUE_PERIODIC_WORK_NAME = "grader_drive_periodic_sync"
        const val UNIQUE_IMMEDIATE_WORK_NAME = "grader_drive_immediate_sync"
        const val UNIQUE_DEBOUNCED_WORK_NAME = "grader_drive_debounced_sync"
        private const val MAX_RETRIES = 3
    }
}
