package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.AlQuranCloudApi
import com.example.data.remote.EQuranApi
import com.example.data.remote.Mp3QuranApi
import com.example.data.repository.LibraryRepository
import com.example.data.repository.QuranContentRepository
import com.example.data.repository.QuranRepository
import com.example.downloads.SurahDownloadManager
import com.example.player.AudioPlayerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class IRattalApp : Application(), ImageLoaderFactory {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun newImageLoader(): ImageLoader {
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
                    .header("Accept", "image/webp,image/apng,image/*,*/*;q=0.8")
                    .build()
                chain.proceed(req)
            }
            .build()
        return ImageLoader.Builder(this)
            .okHttpClient(okHttp)
            .respectCacheHeaders(false)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("reciter_image_cache"))
                    .maxSizeBytes(64L * 1024 * 1024)
                    .build()
            }
            .crossfade(true)
            .build()
    }

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val preferences: UserPreferencesDataStore by lazy { UserPreferencesDataStore(this) }
    val api: Mp3QuranApi by lazy { Mp3QuranApi.create() }
    val equranApi: EQuranApi by lazy { EQuranApi.create() }
    val englishQuranApi: AlQuranCloudApi by lazy { AlQuranCloudApi.create() }
    val contentRepository: QuranContentRepository by lazy {
        QuranContentRepository(
            equranApi = equranApi,
            englishApi = englishQuranApi,
            mp3QuranApi = api,
            dao = database.appDao()
        )
    }
    val downloadManager: SurahDownloadManager by lazy {
        SurahDownloadManager(context = this, dao = database.appDao())
    }
    val repository: QuranRepository by lazy {
        QuranRepository(api = api, dao = database.appDao(), prefs = preferences)
    }
    val libraryRepository: LibraryRepository by lazy {
        LibraryRepository(dao = database.appDao())
    }

    val playerManager: AudioPlayerManager by lazy {
        AudioPlayerManager(
            context = this,
            onTrackChanged = { surah, reciter, moshaf, posMs, durMs ->
                appScope.launch {
                    repository.recordPlayback(surah, reciter, moshaf, posMs, durMs)
                }
            },
            onPositionSaved = { surahNumber, reciterId, moshafId, posMs, durMs, isCompleted ->
                appScope.launch {
                    repository.saveLastPosition(surahNumber, reciterId, moshafId, posMs, durMs, isCompleted)
                }
            },
            onListeningSecondsTick = { seconds ->
                appScope.launch {
                    libraryRepository.addListeningSeconds(seconds)
                }
            }
        )
    }
}
