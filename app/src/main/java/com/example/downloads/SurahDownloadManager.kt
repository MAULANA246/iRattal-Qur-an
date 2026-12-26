package com.example.downloads

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.local.AppDao
import com.example.data.local.DownloadedSurahEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.DownloadedSurah
import com.example.data.model.Moshaf
import com.example.data.model.Reciter
import com.example.data.model.Surah
import com.example.data.model.buildDownloadId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class SurahDownloadManager(
    private val context: Context,
    private val dao: AppDao
) {
    private val workManager: WorkManager by lazy { WorkManager.getInstance(context) }

    val downloadsFlow: Flow<List<DownloadedSurah>> = dao.observeDownloads().map { list ->
        list.map { e ->
            DownloadedSurah(
                id = e.id,
                surahNumber = e.surahNumber,
                surahName = e.surahName,
                surahArabic = e.surahArabic,
                reciterId = e.reciterId,
                reciterName = e.reciterName,
                moshafId = e.moshafId,
                moshafName = e.moshafName,
                audioUrl = e.audioUrl,
                localFilePath = e.localFilePath,
                totalBytes = e.totalBytes,
                downloadedBytes = e.downloadedBytes,
                status = runCatching { DownloadStatus.valueOf(e.status) }.getOrDefault(DownloadStatus.QUEUED),
                updatedAtMillis = e.updatedAtMillis
            )
        }
    }

    private fun fileFor(reciterId: Int, moshafId: Int, surahNumber: Int): File {
        val dir = File(context.filesDir, "downloads/${reciterId}_$moshafId")
        val padded = surahNumber.toString().padStart(3, '0')
        return File(dir, "$padded.mp3")
    }

    suspend fun getLocalFileIfComplete(reciterId: Int, moshafId: Int, surahNumber: Int): File? =
        withContext(Dispatchers.IO) {
            val entity = dao.getCompletedDownload(reciterId, moshafId, surahNumber) ?: return@withContext null
            val f = File(entity.localFilePath)
            if (f.exists() && f.length() > 0L) f else null
        }

    suspend fun enqueueSurah(surah: Surah, reciter: Reciter, moshaf: Moshaf) = withContext(Dispatchers.IO) {
        val id = buildDownloadId(reciter.id, moshaf.id, surah.number)
        val existing = dao.getDownloadById(id)
        val file = fileFor(reciter.id, moshaf.id, surah.number)
        if (existing != null && existing.status == DownloadStatus.COMPLETED.name && file.exists()) {
            return@withContext
        }

        val partFile = File("${file.absolutePath}.part")
        val alreadyDownloaded = if (partFile.exists()) partFile.length() else 0L

        dao.upsertDownload(
            DownloadedSurahEntity(
                id = id,
                surahNumber = surah.number,
                surahName = surah.nameLatin,
                surahArabic = surah.nameArabic,
                reciterId = reciter.id,
                reciterName = reciter.name,
                moshafId = moshaf.id,
                moshafName = moshaf.name,
                audioUrl = moshaf.buildAudioUrl(surah.number),
                localFilePath = file.absolutePath,
                totalBytes = existing?.totalBytes ?: 0L,
                downloadedBytes = alreadyDownloaded,
                status = DownloadStatus.QUEUED.name,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        scheduleWorker(id)
    }

    suspend fun enqueueAllForReciter(surahs: List<Surah>, reciter: Reciter, moshaf: Moshaf): Int =
        withContext(Dispatchers.IO) {
            val available = surahs.filter {
                moshaf.availableSurahs.isEmpty() || moshaf.availableSurahs.contains(it.number)
            }
            var count = 0
            for (s in available) {
                val id = buildDownloadId(reciter.id, moshaf.id, s.number)
                val existing = dao.getDownloadById(id)
                val file = fileFor(reciter.id, moshaf.id, s.number)
                if (existing?.status == DownloadStatus.COMPLETED.name && file.exists()) continue
                enqueueSurah(s, reciter, moshaf)
                count++
            }
            count
        }

    suspend fun pauseDownload(downloadId: String) = withContext(Dispatchers.IO) {
        workManager.cancelUniqueWork(SurahDownloadWorker.workNameFor(downloadId))
        dao.updateDownloadStatus(downloadId, DownloadStatus.PAUSED.name, System.currentTimeMillis())
    }

    suspend fun resumeDownload(downloadId: String) = withContext(Dispatchers.IO) {
        dao.updateDownloadStatus(downloadId, DownloadStatus.QUEUED.name, System.currentTimeMillis())
        scheduleWorker(downloadId)
    }

    suspend fun deleteDownload(downloadId: String) = withContext(Dispatchers.IO) {
        workManager.cancelUniqueWork(SurahDownloadWorker.workNameFor(downloadId))
        val existing = dao.getDownloadById(downloadId)
        if (existing != null) {
            File(existing.localFilePath).delete()
            File("${existing.localFilePath}.part").delete()
        }
        dao.deleteDownload(downloadId)
    }

    suspend fun deleteAllDownloads() = withContext(Dispatchers.IO) {
        val root = File(context.filesDir, "downloads")
        if (root.exists()) {
            root.deleteRecursively()
        }
        workManager.cancelAllWork()
        dao.clearDownloads()
    }

    private fun scheduleWorker(downloadId: String) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SurahDownloadWorker>()
            .setConstraints(constraints)
            .setInputData(workDataOf(SurahDownloadWorker.KEY_DOWNLOAD_ID to downloadId))
            .build()
        workManager.enqueueUniqueWork(
            SurahDownloadWorker.workNameFor(downloadId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb)
    }
}
