package com.app.grader.ui.componets

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.grader.R
import com.app.grader.domain.repository.DriveSyncRepository
import com.app.grader.domain.repository.DriveSyncResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val UNSYNCED_REFRESH_HOLD_MILLIS = 1_000L

@HiltViewModel
class DrivePullToRefreshViewModel @Inject constructor(
    private val driveSyncRepository: DriveSyncRepository,
) : ViewModel() {

    private val _isRefreshing = mutableStateOf(false)
    val isRefreshing: State<Boolean> = _isRefreshing

    fun refresh(
        appVersion: String,
        onReloadLocal: () -> Unit,
        onSyncError: (String) -> Unit,
    ) {
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        viewModelScope.launch {
            try {
                val status = driveSyncRepository.getStatus()
                val isDriveSynced = if (status.isAuthConfigured && status.isConnected && status.isSyncEnabled) {
                    when (val result = driveSyncRepository.syncNow(appVersion)) {
                        is DriveSyncResult.Error -> {
                            onSyncError(result.message)
                            true
                        }
                        is DriveSyncResult.Success -> true
                        is DriveSyncResult.NotConfigured,
                        is DriveSyncResult.NotSignedIn -> false
                    }
                } else {
                    false
                }
                onReloadLocal()
                if (!isDriveSynced) {
                    delay(UNSYNCED_REFRESH_HOLD_MILLIS)
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }
}

/**
 * Contenedor pull-to-refresh (deslizar hacia abajo para actualizar) que sincroniza
 * con Google Drive cuando hay sesión conectada y recarga los datos locales de la pantalla.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrivePullToRefreshBox(
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    snackbarHostState: SnackbarHostState? = null,
    viewModel: DrivePullToRefreshViewModel = hiltViewModel(),
    content: @Composable BoxScope.() -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val state = rememberPullToRefreshState()
    val appVersion = remember(context) {
        runCatching {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
                .orEmpty()
        }.getOrDefault("")
    }
    val errorTemplate = stringResource(R.string.config_drive_sync_error)

    Box(
        modifier = modifier.pullToRefresh(
            isRefreshing = viewModel.isRefreshing.value,
            state = state,
            enabled = enabled,
            onRefresh = {
                viewModel.refresh(
                    appVersion = appVersion,
                    onReloadLocal = onRefresh,
                    onSyncError = { message ->
                        snackbarHostState?.let { host ->
                            coroutineScope.launch {
                                host.showSnackbar(String.format(errorTemplate, message))
                            }
                        }
                    },
                )
            },
        ),
    ) {
        content()
        PullToRefreshDefaults.Indicator(
            modifier = Modifier.align(Alignment.TopCenter),
            isRefreshing = viewModel.isRefreshing.value,
            state = state,
        )
    }
}
