package com.eujc.cantiques.core.audio

import android.app.Application
import android.content.ComponentName
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.eujc.cantiques.core.model.AudioTrack
import com.eujc.cantiques.core.text.canonicalLanguageLabel
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AudioTrackContext(
    val hymnId: String,
    val hymnTitle: String,
    val hymnNumber: String?,
    val categoryId: String,
    val routeKey: String,
    val versionId: String,
    val languageCode: String?,
    val languageLabel: String?,
)

data class AudioPlayerUiState(
    val currentTrack: AudioTrack? = null,
    val context: AudioTrackContext? = null,
    val playlist: List<AudioTrack> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null,
    val downloadedTrackIds: Set<String> = emptySet(),
    val downloadingProgress: Map<String, Float> = emptyMap(),
    val storageStats: AudioStorageStats = AudioStorageStats(),
)

class AudioPlaybackController(
    private val app: Application,
    private val scope: CoroutineScope,
) {
    private val _uiState = MutableStateFlow(AudioPlayerUiState())
    val uiState: StateFlow<AudioPlayerUiState> = _uiState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var knownTracks: MutableMap<String, AudioTrack> = mutableMapOf()
    private var pendingAction: ((MediaController) -> Unit)? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncFromController()
            if (isPlaying) startProgressLoop() else stopProgressLoop()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromController()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncFromController()
        }

        override fun onPlayerError(error: PlaybackException) {
            _uiState.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = error.localizedMessage ?: "Lecture impossible",
                )
            }
            stopProgressLoop()
        }
    }

    init {
        refreshStorageStats()
    }

    private fun ensureController(onReady: ((MediaController) -> Unit)? = null) {
        val existing = controller
        if (existing != null) {
            onReady?.invoke(existing)
            return
        }
        if (onReady != null) {
            pendingAction = onReady
        }
        if (controllerFuture != null) return

        val sessionToken = SessionToken(app, ComponentName(app, CantiquesAudioService::class.java))
        val future = MediaController.Builder(app, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { mc ->
                        controller = mc
                        mc.addListener(playerListener)
                        syncFromController()
                        if (mc.isPlaying) startProgressLoop()
                        pendingAction?.let { action ->
                            pendingAction = null
                            action(mc)
                        }
                    }
                    .onFailure {
                        controllerFuture = null
                    }
            },
            ContextCompat.getMainExecutor(app),
        )
    }

    fun attachIfServiceRunning() {
        if (controller == null && controllerFuture == null) {
            // Do not force-create service cold if nothing has been played;
            // only initialize when user interacts or after first playback.
        }
    }

    fun syncDownloadedStateForTracks(tracks: List<AudioTrack>) {
        if (tracks.isEmpty()) return
        tracks.forEach { trk ->
            if (trk.id.isNotBlank()) knownTracks[trk.id] = trk
        }
        scope.launch {
            val downloaded = AudioCacheManager.listDownloadedTrackIds(
                app,
                knownTracks.keys,
            )
            _uiState.update { it.copy(downloadedTrackIds = downloaded) }
        }
    }

    fun playTrack(
        track: AudioTrack,
        queue: List<AudioTrack>,
        trackContext: AudioTrackContext,
    ) {
        val playableQueue = queue.filter { it.url.isNotBlank() && it.sourceType != "youtube_ref" }
        if (playableQueue.isEmpty()) return
        playableQueue.forEach { trk ->
            if (trk.id.isNotBlank()) knownTracks[trk.id] = trk
        }

        val targetIndex = playableQueue.indexOfFirst { it.id == track.id && it.url == track.url }
            .takeIf { it >= 0 } ?: 0

        val selected = playableQueue[targetIndex]
        _uiState.update {
            it.copy(
                currentTrack = selected,
                context = trackContext,
                playlist = playableQueue,
                positionMs = 0L,
                durationMs = (selected.durationSec?.toLong() ?: 0L) * 1_000L,
                errorMessage = null,
                isBuffering = true,
            )
        }

        ensureController { mc ->
            val mediaItems = playableQueue.map { item -> buildMediaItem(item, trackContext) }
            mc.setMediaItems(mediaItems, targetIndex, 0L)
            mc.playbackParameters = PlaybackParameters(_uiState.value.playbackSpeed)
            mc.prepare()
            mc.play()
        }
    }

    fun togglePlayPause() {
        ensureController { mc ->
            if (mc.isPlaying) {
                mc.pause()
            } else {
                if (mc.playbackState == Player.STATE_ENDED && mc.mediaItemCount > 0) {
                    mc.seekTo(0L)
                }
                mc.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        _uiState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun skipToNext() {
        controller?.let { mc ->
            if (mc.hasNextMediaItem()) {
                mc.seekToNextMediaItem()
                mc.play()
            }
        }
    }

    fun skipToPrevious() {
        controller?.let { mc ->
            if (mc.currentPosition > 3_000L || !mc.hasPreviousMediaItem()) {
                mc.seekTo(0L)
            } else {
                mc.seekToPreviousMediaItem()
                mc.play()
            }
        }
    }

    fun cyclePlaybackSpeed() {
        val next = when {
            _uiState.value.playbackSpeed < 0.95f -> 1.0f
            _uiState.value.playbackSpeed < 1.15f -> 1.25f
            else -> 0.85f
        }
        _uiState.update { it.copy(playbackSpeed = next) }
        controller?.playbackParameters = PlaybackParameters(next)
    }

    fun stopPlayback() {
        stopProgressLoop()
        controller?.let { mc ->
            mc.stop()
            mc.clearMediaItems()
        }
        _uiState.update {
            it.copy(
                currentTrack = null,
                context = null,
                playlist = emptyList(),
                isPlaying = false,
                isBuffering = false,
                positionMs = 0L,
                durationMs = 0L,
                errorMessage = null,
            )
        }
    }

    fun downloadTrackOffline(track: AudioTrack, onDone: (Boolean) -> Unit = {}) {
        val keyId = track.id.ifBlank { track.url }
        if (_uiState.value.downloadingProgress.containsKey(keyId)) return
        knownTracks[keyId] = track
        scope.launch {
            _uiState.update {
                it.copy(downloadingProgress = it.downloadingProgress + (keyId to 0f))
            }
            val result = AudioCacheManager.downloadTrackOffline(app, track) { progress ->
                _uiState.update {
                    it.copy(downloadingProgress = it.downloadingProgress + (keyId to progress))
                }
            }
            _uiState.update { state ->
                val nextProgress = state.downloadingProgress - keyId
                val nextDownloaded = if (result.isSuccess) {
                    state.downloadedTrackIds + keyId
                } else {
                    state.downloadedTrackIds
                }
                state.copy(
                    downloadingProgress = nextProgress,
                    downloadedTrackIds = nextDownloaded,
                )
            }
            refreshStorageStats()
            onDone(result.isSuccess)
        }
    }

    fun removeOfflineTrack(trackId: String, onDone: () -> Unit = {}) {
        scope.launch {
            AudioCacheManager.removeOfflineTrack(app, trackId)
            _uiState.update {
                it.copy(downloadedTrackIds = it.downloadedTrackIds - trackId)
            }
            refreshStorageStats()
            onDone()
        }
    }

    fun refreshStorageStats() {
        scope.launch {
            val stats = AudioCacheManager.getStorageStats(app)
            _uiState.update { it.copy(storageStats = stats) }
        }
    }

    fun clearStreamCache(onDone: () -> Unit = {}) {
        scope.launch {
            AudioCacheManager.clearStreamCache(app)
            refreshStorageStats()
            onDone()
        }
    }

    fun clearAllAudioStorage(onDone: () -> Unit = {}) {
        scope.launch {
            AudioCacheManager.clearAllAudioStorage(app)
            _uiState.update { it.copy(downloadedTrackIds = emptySet()) }
            refreshStorageStats()
            onDone()
        }
    }

    private fun buildMediaItem(track: AudioTrack, ctx: AudioTrackContext): MediaItem {
        val uri = AudioCacheManager.resolvePlayableUri(app, track)
        val langLabel = canonicalLanguageLabel(
            track.languageCode ?: ctx.languageCode,
            ctx.languageLabel,
        )
        val title = track.title?.takeIf { it.isNotBlank() } ?: ctx.hymnTitle
        val artist = buildString {
            append(ctx.hymnTitle)
            if (langLabel.isNotBlank()) append(" · $langLabel")
        }
        val extras = Bundle().apply {
            putString(EXTRA_TRACK_ID, track.id)
            putString(EXTRA_HYMN_ID, ctx.hymnId)
            putString(EXTRA_HYMN_TITLE, ctx.hymnTitle)
            putString(EXTRA_HYMN_NUMBER, ctx.hymnNumber.orEmpty())
            putString(EXTRA_CATEGORY_ID, ctx.categoryId)
            putString(EXTRA_ROUTE_KEY, ctx.routeKey)
            putString(EXTRA_VERSION_ID, ctx.versionId)
            putString(EXTRA_LANG_CODE, ctx.languageCode.orEmpty())
            putString(EXTRA_LANG_LABEL, ctx.languageLabel.orEmpty())
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle("Cantiques EUJC")
            .setExtras(extras)
            .build()

        return MediaItem.Builder()
            .setMediaId(track.id.ifBlank { track.url })
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun syncFromController() {
        val mc = controller ?: return
        val item = mc.currentMediaItem
        val extras = item?.mediaMetadata?.extras
        val trackId = extras?.getString(EXTRA_TRACK_ID) ?: item?.mediaId
        val matchedTrack = trackId?.let { id ->
            _uiState.value.playlist.firstOrNull { it.id == id } ?: knownTracks[id]
        } ?: _uiState.value.currentTrack

        val restoredCtx = if (extras != null && !extras.getString(EXTRA_HYMN_ID).isNullOrBlank()) {
            AudioTrackContext(
                hymnId = extras.getString(EXTRA_HYMN_ID).orEmpty(),
                hymnTitle = extras.getString(EXTRA_HYMN_TITLE).orEmpty(),
                hymnNumber = extras.getString(EXTRA_HYMN_NUMBER)?.ifBlank { null },
                categoryId = extras.getString(EXTRA_CATEGORY_ID).orEmpty(),
                routeKey = extras.getString(EXTRA_ROUTE_KEY).orEmpty(),
                versionId = extras.getString(EXTRA_VERSION_ID).orEmpty(),
                languageCode = extras.getString(EXTRA_LANG_CODE)?.ifBlank { null },
                languageLabel = extras.getString(EXTRA_LANG_LABEL)?.ifBlank { null },
            )
        } else {
            _uiState.value.context
        }

        val duration = mc.duration.takeIf { it > 0L }
            ?: matchedTrack?.durationSec?.toLong()?.times(1_000L)
            ?: 0L

        _uiState.update { state ->
            state.copy(
                currentTrack = if (item != null) matchedTrack else null,
                context = if (item != null) restoredCtx else null,
                isPlaying = mc.isPlaying,
                isBuffering = mc.playbackState == Player.STATE_BUFFERING,
                positionMs = mc.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
            )
        }
    }

    private fun startProgressLoop() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (true) {
                val mc = controller
                if (mc != null) {
                    val dur = mc.duration.takeIf { it > 0L } ?: _uiState.value.durationMs
                    _uiState.update {
                        it.copy(
                            positionMs = mc.currentPosition.coerceAtLeast(0L),
                            durationMs = dur,
                            isPlaying = mc.isPlaying,
                            isBuffering = mc.playbackState == Player.STATE_BUFFERING,
                        )
                    }
                }
                delay(350L)
            }
        }
    }

    private fun stopProgressLoop() {
        progressJob?.cancel()
        progressJob = null
    }

    fun release() {
        stopProgressLoop()
        controller?.removeListener(playerListener)
        controllerFuture?.let { future ->
            MediaController.releaseFuture(future)
        }
        controller = null
        controllerFuture = null
    }

    companion object {
        private const val EXTRA_TRACK_ID = "eujc.track_id"
        private const val EXTRA_HYMN_ID = "eujc.hymn_id"
        private const val EXTRA_HYMN_TITLE = "eujc.hymn_title"
        private const val EXTRA_HYMN_NUMBER = "eujc.hymn_number"
        private const val EXTRA_CATEGORY_ID = "eujc.category_id"
        private const val EXTRA_ROUTE_KEY = "eujc.route_key"
        private const val EXTRA_VERSION_ID = "eujc.version_id"
        private const val EXTRA_LANG_CODE = "eujc.lang_code"
        private const val EXTRA_LANG_LABEL = "eujc.lang_label"
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1_000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}

fun formatStorageSize(bytes: Long): String {
    if (bytes <= 0L) return "0 Mo"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb < 0.1) {
        "${(bytes / 1024L).coerceAtLeast(1L)} Ko"
    } else {
        "%.1f Mo".format(mb)
    }
}
