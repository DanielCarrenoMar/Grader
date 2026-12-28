package com.app.grader.ui.componets

import com.app.grader.domain.model.backup.BackupImportSummary
import com.app.grader.domain.repository.DriveBackupFile
import com.app.grader.domain.repository.DriveSyncRepository
import com.app.grader.domain.repository.DriveSyncResult
import com.app.grader.domain.repository.DriveSyncStatus
import com.app.grader.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DrivePullToRefreshViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private class FakeDriveSyncRepository(
        private val currentStatus: DriveSyncStatus,
        private val syncResult: DriveSyncResult = DriveSyncResult.Success(0L, false),
    ) : DriveSyncRepository {
        var syncCalls = 0
        override fun getStatus(): DriveSyncStatus = currentStatus
        override fun setSyncEnabled(enabled: Boolean) = Unit
        override fun setAutoSyncEnabled(enabled: Boolean) = Unit
        override suspend fun syncNow(appVersion: String): DriveSyncResult {
            syncCalls++
            return syncResult
        }
        override suspend fun listWeeklyBackups(): Result<List<DriveBackupFile>> = Result.success(emptyList())
        override suspend fun restoreWeeklyBackup(fileId: String): Result<BackupImportSummary> =
            Result.failure(UnsupportedOperationException())
        override suspend fun disconnect() = Unit
    }

    @Test
    fun refresh_whenDriveNotConnected_reloadsImmediatelyAndHoldsIndicator() = runTest {
        val repo = FakeDriveSyncRepository(
            currentStatus = DriveSyncStatus(
                isAuthConfigured = true,
                isConnected = false,
                accountEmail = null,
                isSyncEnabled = false,
                lastSyncEpochMillis = 0L,
                lastError = null,
            ),
        )
        val viewModel = DrivePullToRefreshViewModel(repo)
        var reloaded = false

        viewModel.refresh(
            appVersion = "1.0",
            onReloadLocal = { reloaded = true },
            onSyncError = {},
        )
        runCurrent()

        assertTrue(reloaded)
        assertEquals(0, repo.syncCalls)
        assertTrue(viewModel.isRefreshing.value)

        advanceTimeBy(999L)
        runCurrent()
        assertTrue(viewModel.isRefreshing.value)

        advanceTimeBy(1L)
        runCurrent()
        assertFalse(viewModel.isRefreshing.value)
    }

    @Test
    fun refresh_whenDriveSyncReturnsNotSignedIn_holdsIndicator() = runTest {
        val repo = FakeDriveSyncRepository(
            currentStatus = DriveSyncStatus(
                isAuthConfigured = true,
                isConnected = true,
                accountEmail = "user@example.com",
                isSyncEnabled = true,
                lastSyncEpochMillis = 0L,
                lastError = null,
            ),
            syncResult = DriveSyncResult.NotSignedIn("No session"),
        )
        val viewModel = DrivePullToRefreshViewModel(repo)
        var reloaded = false

        viewModel.refresh(
            appVersion = "1.0",
            onReloadLocal = { reloaded = true },
            onSyncError = {},
        )
        runCurrent()

        assertTrue(reloaded)
        assertEquals(1, repo.syncCalls)
        assertTrue(viewModel.isRefreshing.value)

        advanceTimeBy(1_000L)
        runCurrent()
        assertFalse(viewModel.isRefreshing.value)
    }

    @Test
    fun refresh_whenDriveConnectedAndSynced_finishesImmediately() = runTest {
        val repo = FakeDriveSyncRepository(
            currentStatus = DriveSyncStatus(
                isAuthConfigured = true,
                isConnected = true,
                accountEmail = "user@example.com",
                isSyncEnabled = true,
                lastSyncEpochMillis = 123L,
                lastError = null,
            ),
            syncResult = DriveSyncResult.Success(syncedAtEpochMillis = 456L, backupCreated = false),
        )
        val viewModel = DrivePullToRefreshViewModel(repo)
        var reloaded = false

        viewModel.refresh(
            appVersion = "1.0",
            onReloadLocal = { reloaded = true },
            onSyncError = {},
        )
        runCurrent()

        assertTrue(reloaded)
        assertEquals(1, repo.syncCalls)
        assertFalse(viewModel.isRefreshing.value)
    }

    @Test
    fun refresh_whenDriveSyncErrors_reportsErrorAndFinishesImmediately() = runTest {
        val repo = FakeDriveSyncRepository(
            currentStatus = DriveSyncStatus(
                isAuthConfigured = true,
                isConnected = true,
                accountEmail = "user@example.com",
                isSyncEnabled = true,
                lastSyncEpochMillis = 123L,
                lastError = null,
            ),
            syncResult = DriveSyncResult.Error("boom"),
        )
        val viewModel = DrivePullToRefreshViewModel(repo)
        var errorMessage: String? = null

        viewModel.refresh(
            appVersion = "1.0",
            onReloadLocal = {},
            onSyncError = { errorMessage = it },
        )
        runCurrent()

        assertEquals("boom", errorMessage)
        assertFalse(viewModel.isRefreshing.value)
    }

    @Test
    fun refresh_whenDriveConnectedButSyncDisabled_doesNotSyncAndHoldsIndicator() = runTest {
        val repo = FakeDriveSyncRepository(
            currentStatus = DriveSyncStatus(
                isAuthConfigured = true,
                isConnected = true,
                accountEmail = "user@example.com",
                isSyncEnabled = false,
                isAutoSyncEnabled = false,
                lastSyncEpochMillis = 123L,
                lastError = null,
            ),
        )
        val viewModel = DrivePullToRefreshViewModel(repo)
        var reloaded = false

        viewModel.refresh(
            appVersion = "1.0",
            onReloadLocal = { reloaded = true },
            onSyncError = {},
        )
        runCurrent()

        assertTrue(reloaded)
        assertEquals(0, repo.syncCalls)
        assertTrue(viewModel.isRefreshing.value)

        advanceTimeBy(1_000L)
        runCurrent()
        assertFalse(viewModel.isRefreshing.value)
    }

    @Test
    fun refresh_whenDriveSyncEnabledButAutoSyncDisabled_stillSyncsManually() = runTest {
        val repo = FakeDriveSyncRepository(
            currentStatus = DriveSyncStatus(
                isAuthConfigured = true,
                isConnected = true,
                accountEmail = "user@example.com",
                isSyncEnabled = true,
                isAutoSyncEnabled = false,
                lastSyncEpochMillis = 123L,
                lastError = null,
            ),
            syncResult = DriveSyncResult.Success(syncedAtEpochMillis = 456L, backupCreated = false),
        )
        val viewModel = DrivePullToRefreshViewModel(repo)
        var reloaded = false

        viewModel.refresh(
            appVersion = "1.0",
            onReloadLocal = { reloaded = true },
            onSyncError = {},
        )
        runCurrent()

        assertTrue(reloaded)
        assertEquals(1, repo.syncCalls)
        assertFalse(viewModel.isRefreshing.value)
    }
}
