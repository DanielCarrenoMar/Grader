package com.app.grader.infrastructure.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class DriveFileMetadata(
    val id: String,
    val name: String,
    val mimeType: String = "",
    val modifiedTime: String? = null,
    val size: String? = null,
    val md5Checksum: String? = null,
    val headRevisionId: String? = null,
)

@Serializable
private data class DriveFileListResponse(
    val files: List<DriveFileMetadata> = emptyList(),
)

/**
 * Cliente REST ligero para Google Drive API v3 (sin dependencias pesadas).
 * Gestiona carpetas `Grader/data` y `Grader/backup` con scope `drive.file`.
 */
@Singleton
class GoogleDriveRestClient @Inject constructor() {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun findOrCreateFolder(
        accessToken: String,
        name: String,
        parentId: String? = null,
    ): String = withContext(Dispatchers.IO) {
        val existing = findFileByName(accessToken, name, parentId, isFolder = true)
        if (existing != null) return@withContext existing.id

        val parentPart = if (parentId != null) """, "parents": ["$parentId"]""" else ""
        val body = """{"name": "$name", "mimeType": "$FOLDER_MIME_TYPE"$parentPart}"""
        val response = executeRequest(
            urlString = "$DRIVE_API_BASE/files?fields=id,name,mimeType",
            method = "POST",
            accessToken = accessToken,
            contentType = "application/json; charset=UTF-8",
            bodyBytes = body.toByteArray(Charsets.UTF_8),
        )
        json.decodeFromString(DriveFileMetadata.serializer(), response).id
    }

    suspend fun findFileByName(
        accessToken: String,
        name: String,
        parentId: String? = null,
        isFolder: Boolean = false,
    ): DriveFileMetadata? = withContext(Dispatchers.IO) {
        val escapedName = name.replace("'", "\\'")
        val mimeFilter = if (isFolder) " and mimeType = '$FOLDER_MIME_TYPE'" else " and mimeType != '$FOLDER_MIME_TYPE'"
        val parentFilter = if (parentId != null) " and '$parentId' in parents" else ""
        val query = "name = '$escapedName' and trashed = false$mimeFilter$parentFilter"
        val encodedQuery = URLEncoder.encode(query, Charsets.UTF_8.name())
        val response = executeRequest(
            urlString = "$DRIVE_API_BASE/files?q=$encodedQuery&orderBy=createdTime%20asc&fields=$LIST_FIELDS&pageSize=10",
            method = "GET",
            accessToken = accessToken,
        )
        json.decodeFromString(DriveFileListResponse.serializer(), response).files.firstOrNull()
    }

    suspend fun getFileMetadata(
        accessToken: String,
        fileId: String,
    ): DriveFileMetadata = withContext(Dispatchers.IO) {
        val response = executeRequest(
            urlString = "$DRIVE_API_BASE/files/$fileId?fields=$FILE_FIELDS",
            method = "GET",
            accessToken = accessToken,
        )
        json.decodeFromString(DriveFileMetadata.serializer(), response)
    }

    suspend fun listFilesInFolder(
        accessToken: String,
        folderId: String,
    ): List<DriveFileMetadata> = withContext(Dispatchers.IO) {
        val query = "'$folderId' in parents and trashed = false and mimeType != '$FOLDER_MIME_TYPE'"
        val encodedQuery = URLEncoder.encode(query, Charsets.UTF_8.name())
        val response = executeRequest(
            urlString = "$DRIVE_API_BASE/files?q=$encodedQuery&orderBy=modifiedTime%20desc&fields=$LIST_FIELDS&pageSize=100",
            method = "GET",
            accessToken = accessToken,
        )
        json.decodeFromString(DriveFileListResponse.serializer(), response).files
    }

    suspend fun downloadFileContent(
        accessToken: String,
        fileId: String,
    ): String = withContext(Dispatchers.IO) {
        executeRequest(
            urlString = "$DRIVE_API_BASE/files/$fileId?alt=media",
            method = "GET",
            accessToken = accessToken,
        )
    }

    suspend fun uploadJsonFile(
        accessToken: String,
        fileName: String,
        folderId: String,
        jsonContent: String,
        existingFileId: String? = null,
    ): DriveFileMetadata = withContext(Dispatchers.IO) {
        if (existingFileId != null) {
            val response = executeRequest(
                urlString = "$DRIVE_UPLOAD_BASE/files/$existingFileId?uploadType=media&fields=$FILE_FIELDS",
                method = "PATCH",
                accessToken = accessToken,
                contentType = "application/json; charset=UTF-8",
                bodyBytes = jsonContent.toByteArray(Charsets.UTF_8),
            )
            return@withContext json.decodeFromString(DriveFileMetadata.serializer(), response)
        }

        val boundary = "grader_boundary_${System.currentTimeMillis()}"
        val metadataJson = """{"name": "$fileName", "mimeType": "application/json", "parents": ["$folderId"]}"""
        val multipartBody = buildString {
            append("--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadataJson)
            append("\r\n--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(jsonContent)
            append("\r\n--$boundary--\r\n")
        }
        val response = executeRequest(
            urlString = "$DRIVE_UPLOAD_BASE/files?uploadType=multipart&fields=$FILE_FIELDS",
            method = "POST",
            accessToken = accessToken,
            contentType = "multipart/related; boundary=$boundary",
            bodyBytes = multipartBody.toByteArray(Charsets.UTF_8),
        )
        json.decodeFromString(DriveFileMetadata.serializer(), response)
    }

    suspend fun deleteFile(
        accessToken: String,
        fileId: String,
    ) = withContext(Dispatchers.IO) {
        executeRequest(
            urlString = "$DRIVE_API_BASE/files/$fileId",
            method = "DELETE",
            accessToken = accessToken,
        )
    }

    private fun executeRequest(
        urlString: String,
        method: String,
        accessToken: String,
        contentType: String? = null,
        bodyBytes: ByteArray? = null,
    ): String {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $accessToken")
            if (contentType != null) {
                setRequestProperty("Content-Type", contentType)
            }
            if (bodyBytes != null) {
                doOutput = true
            }
        }
        try {
            if (bodyBytes != null) {
                connection.outputStream.use { it.write(bodyBytes) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IOException("Google Drive API error ($code): $responseText")
            }
            return responseText
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val DRIVE_API_BASE = "https://www.googleapis.com/drive/v3"
        private const val DRIVE_UPLOAD_BASE = "https://www.googleapis.com/upload/drive/v3"
        private const val FOLDER_MIME_TYPE = "application/vnd.google-apps.folder"
        private const val FILE_FIELDS = "id,name,mimeType,modifiedTime,size,md5Checksum,headRevisionId"
        private const val LIST_FIELDS = "files($FILE_FIELDS)"
        private const val TIMEOUT_MS = 15_000
    }
}
