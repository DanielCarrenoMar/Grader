package com.app.grader.infrastructure.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.app.grader.domain.repository.DriveSyncRepository
import com.app.grader.domain.repository.DriveSyncResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class DriveSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val driveSyncRepositoryProvider: Provider<DriveSyncRepository>,
) {
    private val networkConstraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobLock = Any()
    private var pendingSyncJob: Job? = null

    fun enqueueImmediateSync() {
        if (!hasInternetConnection()) return
        val request = OneTimeWorkRequestBuilder<DriveSyncWorker>()
            .setConstraints(networkConstraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            DriveSyncWorker.UNIQUE_IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request,
        )
        launchInProcessSync(
            delayMillis = 0L,
            uniqueWorkToCancelOnSuccess = DriveSyncWorker.UNIQUE_IMMEDIATE_WORK_NAME,
        )
    }

    /**
     * Programa una sincronización en segundo plano tras cambios locales.
     * Si hay internet, ejecuta un sync silencioso con debounce corto (~1.5s) en coroutine IO,
     * y mantiene WorkManager como respaldo duradero ante pérdida de red o cierre del proceso.
     */
    fun scheduleDebouncedSync() {
        val request = OneTimeWorkRequestBuilder<DriveSyncWorker>()
            .setConstraints(networkConstraints)
            .setInitialDelay(WORKMANAGER_FALLBACK_DELAY_SECONDS, TimeUnit.SECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            DriveSyncWorker.UNIQUE_DEBOUNCED_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
        if (hasInternetConnection()) {
            launchInProcessSync(
                delayMillis = IN_PROCESS_DEBOUNCE_MS,
                uniqueWorkToCancelOnSuccess = DriveSyncWorker.UNIQUE_DEBOUNCED_WORK_NAME,
            )
        }
    }

    private fun launchInProcessSync(
        delayMillis: Long,
        uniqueWorkToCancelOnSuccess: String,
    ) {
        synchronized(jobLock) {
            pendingSyncJob?.cancel()
            pendingSyncJob = syncScope.launch {
                if (delayMillis > 0L) {
                    delay(delayMillis)
                }
                if (!hasInternetConnection()) return@launch
                val repository = driveSyncRepositoryProvider.get()
                val status = repository.getStatus()
                if (!status.isAuthConfigured || !status.isConnected || !status.isSyncEnabled || !status.isAutoSyncEnabled) {
                    return@launch
                }
                val appVersion = runCatching {
                    context.packageManager
                        .getPackageInfo(context.packageName, 0)
                        .versionName
                        .orEmpty()
                }.getOrDefault("")
                val result = repository.syncNow(appVersion)
                if (result is DriveSyncResult.Success) {
                    WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkToCancelOnSuccess)
                }
            }
        }
    }

    fun cancelAll() {
        synchronized(jobLock) {
            pendingSyncJob?.cancel()
            pendingSyncJob = null
        }
        val manager = WorkManager.getInstance(context)
        manager.cancelUniqueWork(DriveSyncWorker.UNIQUE_IMMEDIATE_WORK_NAME)
        manager.cancelUniqueWork(DriveSyncWorker.UNIQUE_DEBOUNCED_WORK_NAME)
    }

    private fun hasInternetConnection(): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    companion object {
        private const val IN_PROCESS_DEBOUNCE_MS = 1_500L
        private const val WORKMANAGER_FALLBACK_DELAY_SECONDS = 15L
    }
}
