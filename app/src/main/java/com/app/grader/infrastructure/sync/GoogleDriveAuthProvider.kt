package com.app.grader.infrastructure.sync

import android.accounts.Account
import android.accounts.AccountManager
import android.content.Context
import android.content.Intent
import com.app.grader.domain.repository.DriveAuthProvider
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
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

    @Volatile
    private var pendingAccountEmail: String? = null

    override val isConfigured: Boolean = true

    fun buildAccountPickerIntent(): Intent =
        AccountManager.newChooseAccountIntent(
            null,
            null,
            arrayOf(GOOGLE_ACCOUNT_TYPE),
            null,
            null,
            null,
            null,
        )

    fun buildAuthorizationRequest(
        accountEmail: String? = syncMetadataStore.getDriveAccountEmail(),
    ): AuthorizationRequest {
        val builder = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
        if (!accountEmail.isNullOrBlank()) {
            builder.setAccount(Account(accountEmail, GOOGLE_ACCOUNT_TYPE))
        }
        return builder.build()
    }

    /**
     * Inicia la solicitud de autorización contra Google Identity Services.
     * - Si el usuario ya otorgó permiso, devuelve el `accessToken` listo.
     * - Si requiere consentimiento interactivo, `hasResolution()` será `true`
     *   y la UI deberá lanzar `pendingIntent.intentSender`.
     */
    suspend fun requestAuthorization(accountEmail: String? = null): AuthorizationResult {
        val targetEmail = accountEmail?.trim()?.takeIf { it.isNotBlank() }
        pendingAccountEmail = targetEmail
        val result = authorizationClient.authorize(buildAuthorizationRequest(targetEmail)).await()
        if (!result.hasResolution()) {
            val token = result.accessToken
            val resolvedEmail = targetEmail ?: result.toGoogleSignInAccount()?.email
            if (!token.isNullOrBlank()) {
                cachedAccessToken = token
                syncMetadataStore.setDriveConnected(true)
                if (!resolvedEmail.isNullOrBlank()) {
                    syncMetadataStore.setDriveAccountEmail(resolvedEmail)
                }
                syncMetadataStore.setLastSyncError(null)
                pendingAccountEmail = null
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
                val resolvedEmail = pendingAccountEmail ?: authResult.toGoogleSignInAccount()?.email
                cachedAccessToken = token
                syncMetadataStore.setDriveConnected(true)
                if (!resolvedEmail.isNullOrBlank()) {
                    syncMetadataStore.setDriveAccountEmail(resolvedEmail)
                }
                syncMetadataStore.setLastSyncError(null)
                pendingAccountEmail = null
                Result.success(token)
            }
        } catch (e: Exception) {
            pendingAccountEmail = null
            Result.failure(e)
        }
    }

    override suspend fun getAccessToken(): String? {
        if (!syncMetadataStore.isDriveConnected()) return null
        return try {
            val result = authorizationClient.authorize(
                buildAuthorizationRequest(syncMetadataStore.getDriveAccountEmail())
            ).await()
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
        withContext(Dispatchers.IO) {
            val savedEmail = syncMetadataStore.getDriveAccountEmail()
            val tokenToRevoke = cachedAccessToken ?: runCatching {
                authorizationClient.authorize(buildAuthorizationRequest(savedEmail))
                    .await()
                    .takeIf { !it.hasResolution() }
                    ?.accessToken
            }.getOrNull()

            if (!tokenToRevoke.isNullOrBlank()) {
                runCatching {
                    val body = "token=${URLEncoder.encode(tokenToRevoke, "UTF-8")}".toByteArray(Charsets.UTF_8)
                    val connection = (URL(REVOKE_ENDPOINT).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = REVOKE_TIMEOUT_MS
                        readTimeout = REVOKE_TIMEOUT_MS
                        doOutput = true
                        setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                    }
                    try {
                        connection.outputStream.use { it.write(body) }
                        connection.responseCode
                    } finally {
                        connection.disconnect()
                    }
                }
                runCatching {
                    GoogleAuthUtil.clearToken(context, tokenToRevoke)
                }
            }

            cachedAccessToken = null
            pendingAccountEmail = null
            syncMetadataStore.setDriveConnected(false)
            syncMetadataStore.setDriveAccountEmail(null)
        }
    }

    companion object {
        const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
        const val GOOGLE_ACCOUNT_TYPE = "com.google"
        private const val REVOKE_ENDPOINT = "https://oauth2.googleapis.com/revoke"
        private const val REVOKE_TIMEOUT_MS = 5_000
    }
}
