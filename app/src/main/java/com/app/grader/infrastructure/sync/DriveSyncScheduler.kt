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
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DriveSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val networkConstraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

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
    }

    /**
     * Programa una sincronización con debounce (5s) tras cambios locales.
     * Agrupa ediciones rápidas y espera conectividad de red si el dispositivo está offline.
     */
    fun scheduleDebouncedSync() {
        val request = OneTimeWorkRequestBuilder<DriveSyncWorker>()
            .setConstraints(networkConstraints)
            .setInitialDelay(DEBOUNCE_DELAY_SECONDS, TimeUnit.SECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            DriveSyncWorker.UNIQUE_DEBOUNCED_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancelPeriodicSync() {
        WorkManager.getInstance(context).cancelUniqueWork(DriveSyncWorker.UNIQUE_PERIODIC_WORK_NAME)
    }

    fun cancelAll() {
        val manager = WorkManager.getInstance(context)
        manager.cancelUniqueWork(DriveSyncWorker.UNIQUE_PERIODIC_WORK_NAME)
        manager.cancelUniqueWork(DriveSyncWorker.UNIQUE_IMMEDIATE_WORK_NAME)
        manager.cancelUniqueWork(DriveSyncWorker.UNIQUE_DEBOUNCED_WORK_NAME)
    }

    private fun hasInternetConnection(): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    companion object {
        private const val DEBOUNCE_DELAY_SECONDS = 5L
    }
}
