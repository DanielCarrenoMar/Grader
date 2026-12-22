package com.app.grader.infrastructure.sync

import android.content.Context
import android.content.Intent
import com.app.grader.domain.repository.DriveAuthProvider
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Autenticación con Google Drive usando Google Identity Services (`AuthorizationClient`)
 * con el scope mínimo `drive.file`. No requiere `google-services.json` ni `client_secret`:
 * Google valida usando el package name y el SHA-1 registrados en Google Cloud Console.
 */
@Singleton
class GoogleDriveAuthProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val syncMetadataStore: SyncMetadataStore,
) : DriveAuthProvider {

    private val authorizationClient: AuthorizationClient by lazy {
        Identity.getAuthorizationClient(context)
    }

    @Volatile
    private var cachedAccessToken: String? = null

    override val isConfigured: Boolean = true

    fun buildAuthorizationRequest(): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
            .build()

    /**
     * Inicia la solicitud de autorización contra Google Identity Services.
     * - Si el usuario ya otorgó permiso, devuelve el `accessToken` listo.
     * - Si requiere consentimiento interactivo, `hasResolution()` será `true`
     *   y la UI deberá lanzar `pendingIntent.intentSender`.
     */
    suspend fun requestAuthorization(): AuthorizationResult {
        val result = authorizationClient.authorize(buildAuthorizationRequest()).await()
        if (!result.hasResolution()) {
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                cachedAccessToken = token
                syncMetadataStore.setDriveConnected(true)
            }
        }
        return result
    }

    fun handleAuthorizationActivityResult(data: Intent?): Result<String> {
        return try {
            val authResult = authorizationClient.getAuthorizationResultFromIntent(data)
            val token = authResult.accessToken
            if (token.isNullOrBlank()) {
                Result.failure(IllegalStateException("Google Drive authorization returned no access token"))
            } else {
                cachedAccessToken = token
                syncMetadataStore.setDriveConnected(true)
                syncMetadataStore.setLastSyncError(null)
                Result.success(token)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAccessToken(): String? {
        if (!syncMetadataStore.isDriveConnected()) return null
        return try {
            val result = authorizationClient.authorize(buildAuthorizationRequest()).await()
            if (result.hasResolution()) {
                null
            } else {
                result.accessToken?.also { cachedAccessToken = it }
            }
        } catch (_: Exception) {
            cachedAccessToken
        }
    }

    override suspend fun getAccountEmail(): String? = syncMetadataStore.getDriveAccountEmail()

    override suspend fun signOut() {
        cachedAccessToken = null
        syncMetadataStore.setDriveConnected(false)
        syncMetadataStore.setDriveAccountEmail(null)
    }

    companion object {
        const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
    }
}
