package com.termux.ui.attach

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.termux.state.AttachKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface CopyResult {
    data class Success(val path: String, val bytes: Long) : CopyResult
    data class TooLarge(val limitBytes: Long) : CopyResult
    data class Failure(val reason: String) : CopyResult
}

object AttachmentCopier {
    const val MAX_IMAGE_BYTES = 20L * 1024L * 1024L
    const val MAX_FILE_BYTES = 10L * 1024L * 1024L
    private const val RETENTION_MS = 7L * 24L * 60L * 60L * 1000L
    private const val BUFFER_SIZE = 32 * 1024

    fun cacheRoot(homeDirPath: String): File =
        File(homeDirPath, ".cache/agent-attachments")

    fun sessionCacheDir(homeDirPath: String, sessionId: String): File =
        File(cacheRoot(homeDirPath), PathEscape.safeName(sessionId, "session"))

    fun queryDisplayNameAndSize(context: Context, uri: Uri): Pair<String, Long?> {
        var displayName: String? = null
        var size: Long? = null
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
        val fallback = uri.lastPathSegment?.substringAfterLast('/') ?: "attachment"
        return (displayName ?: fallback) to size
    }

    suspend fun copyToCache(
        context: Context,
        uri: Uri,
        homeDirPath: String,
        sessionId: String,
        kind: AttachKind,
        onProgress: (Float) -> Unit
    ): CopyResult = withContext(Dispatchers.IO) {
        val limit = if (kind == AttachKind.Image) MAX_IMAGE_BYTES else MAX_FILE_BYTES
        val (rawName, knownSize) = queryDisplayNameAndSize(context, uri)
        if (knownSize != null && knownSize > limit) {
            return@withContext CopyResult.TooLarge(limit)
        }

        val safeName = PathEscape.safeName(rawName, if (kind == AttachKind.Image) "image" else "file")
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val targetDir = sessionCacheDir(homeDirPath, sessionId).apply { mkdirs() }
        val targetFile = File(targetDir, "$stamp-$safeName")

        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext CopyResult.Failure("Unable to open stream")
            var total = 0L
            input.use { src ->
                FileOutputStream(targetFile).use { dst ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        val read = src.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > limit) {
                            targetFile.delete()
                            return@withContext CopyResult.TooLarge(limit)
                        }
                        dst.write(buffer, 0, read)
                        if (knownSize != null && knownSize > 0L) {
                            onProgress((total.toFloat() / knownSize.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            onProgress(1f)
            CopyResult.Success(targetFile.absolutePath, total)
        } catch (e: IOException) {
            targetFile.delete()
            CopyResult.Failure(e.message ?: "Copy failed")
        } catch (e: SecurityException) {
            targetFile.delete()
            CopyResult.Failure(e.message ?: "Permission denied")
        }
    }

    fun cleanupSession(homeDirPath: String, sessionId: String) {
        sessionCacheDir(homeDirPath, sessionId).deleteRecursively()
    }

    fun cleanupExpired(homeDirPath: String, nowMs: Long = System.currentTimeMillis()) {
        val root = cacheRoot(homeDirPath)
        if (!root.exists()) return
        root.walkBottomUp().forEach { entry ->
            if (entry != root && entry.isFile && (nowMs - entry.lastModified()) > RETENTION_MS) {
                entry.delete()
            } else if (entry != root && entry.isDirectory && entry.listFiles()?.isEmpty() == true) {
                entry.delete()
            }
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.1f MB", mb)
    }
}
