package com.example.downloads

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.model.DownloadStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class SurahDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val downloadId = inputData.getString(KEY_DOWNLOAD_ID) ?: return@withContext Result.failure()
        val dao = AppDatabase.getInstance(applicationContext).appDao()
        val record = dao.getDownloadById(downloadId) ?: return@withContext Result.failure()

        val targetFile = File(record.localFilePath)
        val partFile = File("${record.localFilePath}.part")
        targetFile.parentFile?.mkdirs()

        // Already completed on disk
        if (targetFile.exists() && targetFile.length() > 0L) {
            dao.updateDownloadProgress(
                id = downloadId,
                status = DownloadStatus.COMPLETED.name,
                downloadedBytes = targetFile.length(),
                totalBytes = targetFile.length(),
                updatedAt = System.currentTimeMillis()
            )
            return@withContext Result.success()
        }

        val existingBytes = if (partFile.exists()) partFile.length() else 0L
        dao.updateDownloadProgress(
            id = downloadId,
            status = DownloadStatus.DOWNLOADING.name,
            downloadedBytes = existingBytes,
            totalBytes = record.totalBytes,
            updatedAt = System.currentTimeMillis()
        )

        val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        try {
            val requestBuilder = Request.Builder().url(record.audioUrl)
            if (existingBytes > 0L) {
                requestBuilder.addHeader("Range", "bytes=$existingBytes-")
            }
            val response = client.newCall(requestBuilder.build()).execute()
            if (!response.isSuccessful && response.code != 206) {
                dao.updateDownloadStatus(downloadId, DownloadStatus.FAILED.name, System.currentTimeMillis())
                return@withContext Result.retry()
            }

            val body = response.body ?: run {
                dao.updateDownloadStatus(downloadId, DownloadStatus.FAILED.name, System.currentTimeMillis())
                return@withContext Result.failure()
            }

            val isResume = response.code == 206 && existingBytes > 0L
            val contentLength = body.contentLength().coerceAtLeast(0L)
            val totalBytes = if (isResume) existingBytes + contentLength else contentLength

            var downloaded = if (isResume) existingBytes else 0L
            var lastDbUpdate = 0L

            body.byteStream().use { input ->
                FileOutputStream(partFile, isResume).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        if (isStopped) {
                            dao.updateDownloadProgress(
                                id = downloadId,
                                status = DownloadStatus.PAUSED.name,
                                downloadedBytes = downloaded,
                                totalBytes = totalBytes,
                                updatedAt = System.currentTimeMillis()
                            )
                            return@withContext Result.success()
                        }
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val now = System.currentTimeMillis()
                        if (now - lastDbUpdate > 350L) {
                            lastDbUpdate = now
                            dao.updateDownloadProgress(
                                id = downloadId,
                                status = DownloadStatus.DOWNLOADING.name,
                                downloadedBytes = downloaded,
                                totalBytes = totalBytes,
                                updatedAt = now
                            )
                        }
                    }
                    output.flush()
                }
            }

            if (partFile.exists()) {
                if (targetFile.exists()) targetFile.delete()
                partFile.renameTo(targetFile)
            }

            val finalSize = if (targetFile.exists()) targetFile.length() else downloaded
            dao.updateDownloadProgress(
                id = downloadId,
                status = DownloadStatus.COMPLETED.name,
                downloadedBytes = finalSize,
                totalBytes = finalSize,
                updatedAt = System.currentTimeMillis()
            )
            // Cache ayah text, Indonesian translation, tafsir & timings for full offline reading
            runCatching {
                val app = applicationContext as? com.example.IRattalApp
                val serverBase = record.audioUrl.substringBeforeLast('/') + "/"
                app?.contentRepository?.cacheSurahTextBestEffort(
                    surahNumber = record.surahNumber,
                    moshafId = record.moshafId,
                    serverUrl = serverBase
                )
            }
            Result.success()
        } catch (cancel: CancellationException) {
            dao.updateDownloadStatus(downloadId, DownloadStatus.PAUSED.name, System.currentTimeMillis())
            throw cancel
        } catch (_: Exception) {
            dao.updateDownloadStatus(downloadId, DownloadStatus.FAILED.name, System.currentTimeMillis())
            Result.failure()
        }
    }

    companion object {
        const val KEY_DOWNLOAD_ID = "download_id"
        fun workNameFor(downloadId: String): String = "irattal_dl_$downloadId"
    }
}
