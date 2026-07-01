package com.example.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.UUID

class FileDownloader(
    private val context: Context,
    private val repository: BrowserRepository
) {
    private val okHttpClient = OkHttpClient.Builder().build()
    private val scope = CoroutineScope(Dispatchers.IO)

    companion object {
        private const val TAG = "FileDownloader"
        const val FALLBACK_VIDEO_URL = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
        const val FALLBACK_AUDIO_URL = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3"
    }

    private fun isDirectMediaLink(url: String): Boolean {
        val path = url.substringBefore("?").lowercase()
        return path.endsWith(".mp4") || path.endsWith(".mp3") || 
               path.endsWith(".m4a") || path.endsWith(".webm") || 
               path.endsWith(".mkv") || path.endsWith(".aac") ||
               path.endsWith(".ogg") || path.endsWith(".wav")
    }

    fun startDownload(
        title: String,
        url: String,
        format: String,
        isVideo: Boolean
    ): String {
        val taskId = UUID.randomUUID().toString()
        val finalUrl = if (url.isNotEmpty()) {
            url
        } else {
            if (isVideo) FALLBACK_VIDEO_URL else FALLBACK_AUDIO_URL
        }

        val extension = if (isVideo) {
            "mp4"
        } else {
            if (format.contains("M4A", ignoreCase = true)) "m4a" else "mp3"
        }
        val cleanTitle = title.replace("[\\\\/:*?\"<>|]".toRegex(), "_")
        val fileName = "$cleanTitle.$extension"

        val initialTask = DownloadTask(
            id = taskId,
            title = title,
            url = finalUrl,
            format = format,
            isVideo = isVideo,
            totalBytes = 0L,
            downloadedBytes = 0L,
            status = "PENDING",
            filePath = "",
            speed = "0 KB/s",
            timestamp = System.currentTimeMillis()
        )

        scope.launch {
            repository.insertOrUpdateDownload(initialTask)
            runDownload(taskId, fileName, finalUrl, isVideo)
        }

        return taskId
    }

    private suspend fun runDownload(
        taskId: String,
        fileName: String,
        url: String,
        isVideo: Boolean
    ) {
        val task = repository.getTaskById(taskId) ?: return
        repository.insertOrUpdateDownload(task.copy(status = "DOWNLOADING"))

        var resolverUri: Uri? = null
        var destFilePath = ""

        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                .header("Accept", "*/*")
                .header("Connection", "keep-alive")
                .build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw Exception("Failed to download: $response")
                }

                val body = response.body ?: throw Exception("Response body is empty")
                val contentLength = body.contentLength()

                // Save task with content length
                repository.insertOrUpdateDownload(
                    repository.getTaskById(taskId)?.copy(totalBytes = contentLength) ?: return
                )

                // Get resolver output stream
                val resolver = context.contentResolver
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, if (isVideo) "video/mp4" else "audio/mpeg")
                        put(
                            MediaStore.MediaColumns.RELATIVE_PATH,
                            if (isVideo) Environment.DIRECTORY_DCIM + "/LiteBrowser" else Environment.DIRECTORY_DOWNLOADS + "/LiteBrowser"
                        )
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                    val contentUri = if (isVideo) {
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    } else {
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                    }
                    resolverUri = resolver.insert(contentUri, contentValues)
                    destFilePath = resolverUri?.toString() ?: ""
                } else {
                    val dir = File(
                        Environment.getExternalStoragePublicDirectory(
                            if (isVideo) Environment.DIRECTORY_DCIM else Environment.DIRECTORY_DOWNLOADS
                        ),
                        "LiteBrowser"
                    )
                    if (!dir.exists()) {
                        dir.mkdirs()
                    }
                    val file = File(dir, fileName)
                    destFilePath = file.absolutePath
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DATA, file.absolutePath)
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, if (isVideo) "video/mp4" else "audio/mpeg")
                    }
                    val contentUri = if (isVideo) {
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    } else {
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                    }
                    resolverUri = resolver.insert(contentUri, contentValues)
                }

                val activeUri = resolverUri ?: throw Exception("Failed to insert MediaStore record")

                resolver.openOutputStream(activeUri)?.use { outputStream ->
                    body.byteStream().use { inputStream ->
                        val buffer = ByteArray(8192)
                        var bytesRead: Int
                        var downloadedBytes = 0L
                        var lastUpdateTime = System.currentTimeMillis()
                        var bytesInInterval = 0L

                        while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                            outputStream.write(buffer, 0, bytesRead)
                            downloadedBytes += bytesRead
                            bytesInInterval += bytesRead

                            val currentTime = System.currentTimeMillis()
                            val elapsed = currentTime - lastUpdateTime

                            if (elapsed >= 1000) {
                                val speedKbps = (bytesInInterval.toDouble() / 1024.0) / (elapsed.toDouble() / 1000.0)
                                val speedString = if (speedKbps >= 1024.0) {
                                    String.format("%.2f MB/s", speedKbps / 1024.0)
                                } else {
                                    String.format("%.1f KB/s", speedKbps)
                                }

                                val currentTask = repository.getTaskById(taskId)
                                if (currentTask != null) {
                                    repository.insertOrUpdateDownload(
                                        currentTask.copy(
                                            downloadedBytes = downloadedBytes,
                                            speed = speedString,
                                            filePath = destFilePath
                                        )
                                    )
                                }

                                bytesInInterval = 0L
                                lastUpdateTime = currentTime
                            }
                        }

                        // Completed
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val contentValues = ContentValues().apply {
                                put(MediaStore.MediaColumns.IS_PENDING, 0)
                            }
                            resolver.update(activeUri, contentValues, null, null)
                        }

                        // Force media scan so it shows up in phone's gallery/memory immediately!
                        try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                val path = destFilePath
                                if (path.startsWith("content://")) {
                                    context.contentResolver.notifyChange(activeUri, null)
                                } else {
                                    android.media.MediaScannerConnection.scanFile(
                                        context,
                                        arrayOf(path),
                                        arrayOf(if (isVideo) "video/mp4" else "audio/mpeg"),
                                        null
                                    )
                                }
                            } else {
                                android.media.MediaScannerConnection.scanFile(
                                    context,
                                    arrayOf(destFilePath),
                                    arrayOf(if (isVideo) "video/mp4" else "audio/mpeg"),
                                    null
                                )
                            }
                        } catch (scanEx: Exception) {
                            Log.e(TAG, "Media scan failed: ${scanEx.message}", scanEx)
                        }

                        val finalTask = repository.getTaskById(taskId)
                        if (finalTask != null) {
                            repository.insertOrUpdateDownload(
                                finalTask.copy(
                                    downloadedBytes = downloadedBytes,
                                    totalBytes = if (contentLength <= 0) downloadedBytes else contentLength,
                                    status = "COMPLETED",
                                    speed = "Finished",
                                    filePath = destFilePath
                                )
                            )
                        }
                    }
                } ?: throw Exception("Failed to open MediaStore output stream")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Download failed: ${e.message}", e)
            try {
                if (resolverUri != null) {
                    context.contentResolver.delete(resolverUri, null, null)
                }
            } catch (ignored: Exception) {}

            val failedTask = repository.getTaskById(taskId)
            if (failedTask != null) {
                repository.insertOrUpdateDownload(
                    failedTask.copy(
                        status = "FAILED",
                        speed = "Error",
                        filePath = ""
                    )
                )
            }
        }
    }
}
