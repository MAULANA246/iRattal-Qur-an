package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.R
import com.example.data.local.SurahCatalog
import com.example.data.model.Moshaf
import com.example.data.model.Reciter
import com.example.data.model.RepeatMode
import com.example.data.model.SleepTimerState
import com.example.data.model.Surah
import com.example.widget.IRattalPlayerWidget
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerUiState(
    val isConnected: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentSurah: Surah? = null,
    val currentReciter: Reciter? = null,
    val currentMoshaf: Moshaf? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val sleepTimer: SleepTimerState = SleepTimerState(),
    val isOfflinePlayback: Boolean = false,
    val hasError: Boolean = false,
    val errorMessage: String? = null
)

class AudioPlayerManager(
    private val context: Context,
    private val onTrackChanged: (Surah, Reciter, Moshaf, Long, Long) -> Unit,
    private val onPositionSaved: (Int, Int, Int, Long, Long, Boolean) -> Unit,
    private val onListeningSecondsTick: (Long) -> Unit = {}
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null

    private var activeReciter: Reciter? = null
    private var activeMoshaf: Moshaf? = null
    private var playlistSurahs: List<Surah> = emptyList()
    private var pendingEndOfSurahStop: Boolean = false
    private var lastSaveTick: Long = 0L
    private var lastStatTickMs: Long = 0L

    private data class PendingPlayRequest(
        val surah: Surah,
        val reciter: Reciter,
        val moshaf: Moshaf,
        val allSurahs: List<Surah>,
        val startPositionMs: Long,
        val localFilePathsBySurah: Map<Int, String>
    )
    private var pendingPlayRequest: PendingPlayRequest? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val artworkUri: Uri by lazy {
        Uri.parse("android.resource://${context.packageName}/${R.drawable.img_player_art}")
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            updateWidgetState()
            if (isPlaying) {
                lastStatTickMs = System.currentTimeMillis()
                startProgressPolling()
            } else {
                stopProgressPolling()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _state.update { it.copy(isBuffering = buffering) }
            if (playbackState == Player.STATE_READY) {
                syncDurationAndPosition()
                _state.update { it.copy(hasError = false, errorMessage = null) }
            }
            if (playbackState == Player.STATE_ENDED) {
                persistPositionNow(isCompleted = true)
                if (pendingEndOfSurahStop) {
                    pendingEndOfSurahStop = false
                    cancelSleepTimer()
                    controller?.pause()
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                persistPositionNow(isCompleted = true)
                if (pendingEndOfSurahStop) {
                    pendingEndOfSurahStop = false
                    cancelSleepTimer()
                    controller?.pause()
                }
            } else if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK) {
                persistPositionNow(isCompleted = false)
            }
            val surahNumber = mediaItem?.mediaId?.toIntOrNull() ?: return
            val surah = SurahCatalog.byNumber[surahNumber] ?: return
            val reciter = activeReciter
            val moshaf = activeMoshaf
            _state.update {
                it.copy(
                    currentSurah = surah,
                    positionMs = 0L,
                    durationMs = controller?.duration?.coerceAtLeast(0L) ?: 0L,
                    hasError = false,
                    errorMessage = null
                )
            }
            if (reciter != null && moshaf != null) {
                onTrackChanged(surah, reciter, moshaf, 0L, 0L)
            }
            updateWidgetState()
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    hasError = true,
                    errorMessage = error.localizedMessage
                )
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(
            context,
            ComponentName(context, IRattalMediaService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val mediaController = future.get()
                controller = mediaController
                mediaController.addListener(playerListener)
                val mediaItem = mediaController.currentMediaItem
                val restoredSurah = mediaItem?.mediaId?.toIntOrNull()?.let { SurahCatalog.byNumber[it] }
                _state.update {
                    it.copy(
                        isConnected = true,
                        isPlaying = mediaController.isPlaying,
                        isBuffering = mediaController.playbackState == Player.STATE_BUFFERING,
                        shuffleEnabled = mediaController.shuffleModeEnabled,
                        repeatMode = fromMedia3RepeatMode(mediaController.repeatMode),
                        playbackSpeed = mediaController.playbackParameters.speed,
                        currentSurah = restoredSurah ?: it.currentSurah,
                        positionMs = if (mediaController.mediaItemCount > 0) mediaController.currentPosition.coerceAtLeast(0L) else it.positionMs,
                        durationMs = if (mediaController.mediaItemCount > 0) mediaController.duration.coerceAtLeast(0L) else it.durationMs
                    )
                }
                if (mediaController.isPlaying) {
                    lastStatTickMs = System.currentTimeMillis()
                    startProgressPolling()
                }
                updateWidgetState()
                pendingPlayRequest?.let { req ->
                    pendingPlayRequest = null
                    playSurah(
                        surah = req.surah,
                        reciter = req.reciter,
                        moshaf = req.moshaf,
                        allSurahs = req.allSurahs,
                        startPositionMs = req.startPositionMs,
                        localFilePathsBySurah = req.localFilePathsBySurah
                    )
                }
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun playSurah(
        surah: Surah,
        reciter: Reciter,
        moshaf: Moshaf,
        allSurahs: List<Surah>,
        startPositionMs: Long = 0L,
        localFilePathsBySurah: Map<Int, String> = emptyMap()
    ) {
        val mediaController = controller ?: run {
            activeReciter = reciter
            activeMoshaf = moshaf
            playlistSurahs = allSurahs
            pendingPlayRequest = PendingPlayRequest(
                surah = surah,
                reciter = reciter,
                moshaf = moshaf,
                allSurahs = allSurahs,
                startPositionMs = startPositionMs,
                localFilePathsBySurah = localFilePathsBySurah
            )
            _state.update {
                it.copy(
                    currentSurah = surah,
                    currentReciter = reciter,
                    currentMoshaf = moshaf,
                    isOfflinePlayback = localFilePathsBySurah.containsKey(surah.number),
                    hasError = false,
                    errorMessage = null,
                    isBuffering = true
                )
            }
            connect()
            return
        }

        val playableSurahs = allSurahs
            .filter { moshaf.availableSurahs.isEmpty() || moshaf.availableSurahs.contains(it.number) }
            .ifEmpty { listOf(surah) }

        val targetIndex = playableSurahs.indexOfFirst { it.number == surah.number }.coerceAtLeast(0)
        val sameQueue = activeReciter?.id == reciter.id &&
            activeMoshaf?.id == moshaf.id &&
            mediaController.mediaItemCount == playableSurahs.size

        // Flush exact unfinished progress of the track we are leaving before overwriting activeReciter/activeMoshaf
        val leavingSurah = _state.value.currentSurah
        val leavingReciter = activeReciter
        val leavingMoshaf = activeMoshaf
        if (leavingSurah != null && leavingReciter != null && leavingMoshaf != null) {
            val isDifferentTrack = leavingSurah.number != surah.number ||
                leavingReciter.id != reciter.id ||
                leavingMoshaf.id != moshaf.id
            if (isDifferentTrack) {
                val leavingPos = mediaController.currentPosition.coerceAtLeast(0L)
                val leavingDur = mediaController.duration.coerceAtLeast(0L)
                if (leavingPos > 1_000L) {
                    val completed = leavingDur > 15_000L && leavingPos >= leavingDur - 8_000L
                    onPositionSaved(
                        leavingSurah.number,
                        leavingReciter.id,
                        leavingMoshaf.id,
                        leavingPos,
                        leavingDur,
                        completed
                    )
                }
            }
        }

        activeReciter = reciter
        activeMoshaf = moshaf
        playlistSurahs = playableSurahs

        val isLocalCurrent = localFilePathsBySurah.containsKey(surah.number)
        _state.update {
            it.copy(
                currentSurah = surah,
                currentReciter = reciter,
                currentMoshaf = moshaf,
                isOfflinePlayback = isLocalCurrent,
                hasError = false,
                errorMessage = null,
                isBuffering = !isLocalCurrent
            )
        }

        if (sameQueue && mediaController.currentMediaItemIndex == targetIndex && startPositionMs == 0L) {
            if (!mediaController.isPlaying) {
                mediaController.prepare()
                mediaController.play()
            }
            return
        }

        if (sameQueue) {
            mediaController.seekTo(targetIndex, startPositionMs)
            mediaController.prepare()
            mediaController.play()
        } else {
            val items = playableSurahs.map { s ->
                val localPath = localFilePathsBySurah[s.number]
                val uri = if (localPath != null && java.io.File(localPath).exists()) {
                    Uri.fromFile(java.io.File(localPath))
                } else {
                    Uri.parse(moshaf.buildAudioUrl(s.number))
                }
                val extras = Bundle().apply {
                    putInt("surah_number", s.number)
                    putInt("reciter_id", reciter.id)
                    putInt("moshaf_id", moshaf.id)
                }
                val metadata = MediaMetadata.Builder()
                    .setTitle(s.nameLatin)
                    .setArtist(reciter.name)
                    .setAlbumTitle(moshaf.name)
                    .setArtworkUri(artworkUri)
                    .setExtras(extras)
                    .build()

                MediaItem.Builder()
                    .setMediaId(s.number.toString())
                    .setUri(uri)
                    .setMediaMetadata(metadata)
                    .build()
            }
            mediaController.setMediaItems(items, targetIndex, startPositionMs)
            mediaController.setPlaybackSpeed(_state.value.playbackSpeed)
            mediaController.repeatMode = toMedia3RepeatMode(_state.value.repeatMode)
            mediaController.shuffleModeEnabled = _state.value.shuffleEnabled
            mediaController.prepare()
            mediaController.play()
        }

        onTrackChanged(surah, reciter, moshaf, startPositionMs, mediaController.duration.coerceAtLeast(0L))
    }

    fun hasLoadedQueue(): Boolean = (controller?.mediaItemCount ?: 0) > 0

    fun togglePlayPause(): Boolean {
        val c = controller ?: return false
        if (c.mediaItemCount == 0) {
            return false
        }
        if (c.isPlaying) {
            c.pause()
            persistPositionNow()
        } else {
            if (c.playbackState == Player.STATE_ENDED) {
                c.seekTo(0L)
            }
            c.prepare()
            c.play()
        }
        updateWidgetState()
        return true
    }

    fun seekTo(positionMs: Long) {
        val c = controller ?: return
        val clamped = positionMs.coerceIn(0L, c.duration.coerceAtLeast(0L))
        c.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
        persistPositionNow()
    }

    fun seekToNext() {
        val c = controller ?: return
        if (c.hasNextMediaItem()) {
            c.seekToNextMediaItem()
        } else if (c.mediaItemCount > 0) {
            c.seekTo(0, 0L)
        }
    }

    fun seekToPrevious() {
        val c = controller ?: return
        if (c.currentPosition > 5_000L) {
            c.seekTo(0L)
        } else if (c.hasPreviousMediaItem()) {
            c.seekToPreviousMediaItem()
        } else if (c.mediaItemCount > 0) {
            c.seekTo(c.mediaItemCount - 1, 0L)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        controller?.setPlaybackSpeed(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun setShuffleEnabled(enabled: Boolean) {
        controller?.shuffleModeEnabled = enabled
        _state.update { it.copy(shuffleEnabled = enabled) }
    }

    fun setRepeatMode(mode: RepeatMode) {
        controller?.repeatMode = toMedia3RepeatMode(mode)
        _state.update { it.copy(repeatMode = mode) }
    }

    fun cycleRepeatMode(): RepeatMode {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.OFF
        }
        setRepeatMode(next)
        return next
    }

    fun startSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        pendingEndOfSurahStop = false
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimer = SleepTimerState()) }
            return
        }
        val totalMs = minutes * 60_000L
        _state.update {
            it.copy(
                sleepTimer = SleepTimerState(
                    active = true,
                    remainingMillis = totalMs,
                    endOfSurah = false,
                    selectedMinutes = minutes
                )
            )
        }
        sleepTimerJob = scope.launch {
            var remaining = totalMs
            while (remaining > 0L) {
                delay(1_000L)
                remaining = (remaining - 1_000L).coerceAtLeast(0L)
                _state.update {
                    it.copy(sleepTimer = it.sleepTimer.copy(remainingMillis = remaining))
                }
            }
            controller?.pause()
            persistPositionNow()
            _state.update { it.copy(sleepTimer = SleepTimerState()) }
        }
    }

    fun startSleepTimerEndOfSurah() {
        sleepTimerJob?.cancel()
        pendingEndOfSurahStop = true
        _state.update {
            it.copy(
                sleepTimer = SleepTimerState(
                    active = true,
                    remainingMillis = 0L,
                    endOfSurah = true,
                    selectedMinutes = -1
                )
            )
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        pendingEndOfSurahStop = false
        _state.update { it.copy(sleepTimer = SleepTimerState()) }
    }

    fun seedInitialMetadata(surah: Surah, reciter: Reciter?, moshaf: Moshaf?, posMs: Long, durMs: Long) {
        if (_state.value.currentSurah == null) {
            activeReciter = reciter
            activeMoshaf = moshaf
            _state.update {
                it.copy(
                    currentSurah = surah,
                    currentReciter = reciter,
                    currentMoshaf = moshaf,
                    positionMs = posMs,
                    durationMs = durMs
                )
            }
        }
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                syncDurationAndPosition()
                val now = System.currentTimeMillis()
                if (now - lastSaveTick > 5_000L) {
                    lastSaveTick = now
                    persistPositionNow()
                }
                if (lastStatTickMs > 0L && now - lastStatTickMs >= 5_000L && _state.value.isPlaying) {
                    val deltaSec = ((now - lastStatTickMs) / 1000L).coerceIn(1L, 15L)
                    lastStatTickMs = now
                    onListeningSecondsTick(deltaSec)
                }
                delay(250L)
            }
        }
    }

    private fun updateWidgetState() {
        val s = _state.value
        val title = s.currentSurah?.let { "${it.number}. ${it.nameLatin}" }
            ?: context.getString(R.string.app_name)
        val subtitle = s.currentReciter?.name ?: context.getString(R.string.home_subtitle)
        IRattalPlayerWidget.saveAndUpdate(context, title, subtitle, s.isPlaying)
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        syncDurationAndPosition()
    }

    private fun syncDurationAndPosition() {
        val c = controller ?: return
        val pos = c.currentPosition.coerceAtLeast(0L)
        val dur = c.duration.coerceAtLeast(0L)
        _state.update { it.copy(positionMs = pos, durationMs = dur) }
    }

    private fun persistPositionNow(isCompleted: Boolean = false) {
        val c = controller ?: return
        val surah = _state.value.currentSurah ?: return
        val reciter = activeReciter ?: return
        val moshaf = activeMoshaf ?: return
        onPositionSaved(
            surah.number,
            reciter.id,
            moshaf.id,
            c.currentPosition.coerceAtLeast(0L),
            c.duration.coerceAtLeast(0L),
            isCompleted
        )
    }

    private fun toMedia3RepeatMode(mode: RepeatMode): Int = when (mode) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
    }

    private fun fromMedia3RepeatMode(mode: Int): RepeatMode = when (mode) {
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        else -> RepeatMode.OFF
    }

    fun release() {
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
