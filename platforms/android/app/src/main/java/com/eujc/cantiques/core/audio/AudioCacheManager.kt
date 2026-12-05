package com.eujc.cantiques.core.audio

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.eujc.cantiques.BuildConfig
import com.eujc.cantiques.core.data.CantiquesHttpClient
import com.eujc.cantiques.core.model.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URL
import java.security.MessageDigest

data class AudioStorageStats(
    val offlineCount: Int = 0,
    val offlineBytes: Long = 0L,
    val streamCacheBytes: Long = 0L,
)

@OptIn(UnstableApi::class)
object AudioCacheManager {
    private const val STREAM_CACHE_DIR = "media3_audio_cache"
    private const val OFFLINE_AUDIO_DIR = "offline_audio"
    private const val MAX_STREAM_CACHE_BYTES = 150L * 1024L * 1024L // 150 MB
    private const val MAX_AUDIO_DOWNLOAD_BYTES = 50L * 1024L * 1024L // 50 MB

    private val lock = Any()

    @Volatile
    private var simpleCache: SimpleCache? = null

    fun getSimpleCache(context: Context): SimpleCache {
        simpleCache?.let { return it }
        return synchronized(lock) {
            simpleCache ?: run {
                val appContext = context.applicationContext
                val cacheDir = File(appContext.cacheDir, STREAM_CACHE_DIR).apply { mkdirs() }
                val evictor = LeastRecentlyUsedCacheEvictor(MAX_STREAM_CACHE_BYTES)
                val dbProvider = StandaloneDatabaseProvider(appContext)
                SimpleCache(cacheDir, evictor, dbProvider).also { simpleCache = it }
            }
        }
    }

    fun createDataSourceFactory(context: Context): DataSource.Factory {
        val appContext = context.applicationContext
        val httpFactory = OkHttpDataSource.Factory(CantiquesHttpClient.media3Client)
            .setUserAgent("CantiquesEUJC-Android/${BuildConfig.VERSION_NAME}")
        val upstreamFactory = DefaultDataSource.Factory(appContext, httpFactory)
        return CacheDataSource.Factory()
            .setCache(getSimpleCache(appContext))
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    private fun offlineDir(context: Context): File =
        File(context.applicationContext.filesDir, OFFLINE_AUDIO_DIR).apply { mkdirs() }

    private fun safeKeyForTrack(trackId: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(trackId.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    fun offlineFileFor(context: Context, trackId: String): File =
        File(offlineDir(context), "${safeKeyForTrack(trackId)}.audio")

    fun isTrackDownloaded(context: Context, trackId: String): Boolean {
        if (trackId.isBlank()) return false
        val file = offlineFileFor(context, trackId)
        return file.exists() && file.length() > 0L
    }

    fun resolvePlayableUri(context: Context, track: AudioTrack): Uri {
        val offline = if (track.id.isNotBlank()) offlineFileFor(context, track.id) else null
        return if (offline != null && offline.exists() && offline.length() > 0L) {
            Uri.fromFile(offline)
        } else {
            Uri.parse(track.url.trim())
        }
    }

    fun listDownloadedTrackIds(context: Context, candidates: Collection<String>): Set<String> {
        if (candidates.isEmpty()) return emptySet()
        return candidates.filter { isTrackDownloaded(context, it) }.toSet()
    }

    suspend fun downloadTrackOffline(
        context: Context,
        track: AudioTrack,
        onProgress: (Float) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val urlStr = track.url.trim()
            if (urlStr.isEmpty()) {
                error("URL audio manquante")
            }
            val parsedUrl = URL(urlStr)
            val protocol = parsedUrl.protocol.lowercase()
            if (protocol != "https" && !(BuildConfig.DEBUG && protocol == "http")) {
                error("URL audio invalide (HTTPS requis)")
            }
            val keyId = track.id.ifBlank { urlStr }
            val targetFile = offlineFileFor(context, keyId)
            val partFile = File(targetFile.parentFile, "${targetFile.name}.part")

            var lastError: Throwable? = null
            for (attempt in 0 until 2) {
                if (partFile.exists()) partFile.delete()
                try {
                    val req = Request.Builder()
                        .url(urlStr)
                        .get()
                        .build()

                    val client = CantiquesHttpClient.clientForAttempt(
                        attempt = attempt,
                        connectTimeoutSec = 15L,
                        readTimeoutSec = 60L,
                        callTimeoutSec = 0L,
                    )

                    client.newCall(req).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IllegalStateException("HTTP ${response.code}")
                        }
                        val body = response.body
                            ?: throw IllegalStateException("Réponse audio vide")
                        val contentType = (body.contentType()?.toString() ?: response.header("Content-Type") ?: "")
                            .lowercase()
                        if (contentType.startsWith("text/html") || contentType.startsWith("application/json")) {
                            throw IllegalStateException("Réponse serveur invalide ($contentType)")
                        }
                        val totalBytes = body.contentLength()
                        if (totalBytes > MAX_AUDIO_DOWNLOAD_BYTES) {
                            throw IllegalStateException("Fichier audio trop volumineux (> 50 Mo)")
                        }

                        var downloaded = 0L
                        val buffer = ByteArray(16 * 1024)
                        if (totalBytes <= 0L) {
                            onProgress(-1f)
                        }

                        body.byteStream().use { input ->
                            FileOutputStream(partFile).use { output ->
                                while (true) {
                                    val read = input.read(buffer)
                                    if (read <= 0) break
                                    downloaded += read
                                    if (downloaded > MAX_AUDIO_DOWNLOAD_BYTES) {
                                        throw IllegalStateException("Fichier audio trop volumineux (> 50 Mo)")
                                    }
                                    output.write(buffer, 0, read)
                                    if (totalBytes > 0L) {
                                        onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                                    }
                                }
                            }
                        }

                        if (downloaded <= 0L || !partFile.exists() || partFile.length() <= 0L) {
                            partFile.delete()
                            throw IOException("Fichier audio vide ou incomplet")
                        }

                        if (targetFile.exists()) targetFile.delete()
                        if (!partFile.renameTo(targetFile)) {
                            partFile.copyTo(targetFile, overwrite = true)
                            partFile.delete()
                        }
                        onProgress(1f)
                        return@runCatching targetFile
                    }
                } catch (err: Throwable) {
                    if (partFile.exists()) {
                        runCatching { partFile.delete() }
                    }
                    lastError = err
                    if (err is IllegalStateException || attempt == 1) {
                        throw err
                    }
                    delay(600)
                }
            }

            throw lastError ?: IOException("Téléchargement audio échoué")
        }
    }

    suspend fun removeOfflineTrack(context: Context, trackId: String): Boolean = withContext(Dispatchers.IO) {
        if (trackId.isBlank()) return@withContext false
        val target = offlineFileFor(context, trackId)
        val part = File(target.parentFile, "${target.name}.part")
        part.delete()
        !target.exists() || target.delete()
    }

    suspend fun getStorageStats(context: Context): AudioStorageStats = withContext(Dispatchers.IO) {
        val offlineFiles = offlineDir(context)
            .listFiles()
            ?.filter { it.isFile && it.name.endsWith(".audio") && it.length() > 0L }
            .orEmpty()
        val offlineBytes = offlineFiles.sumOf { it.length() }

        val cacheDir = File(context.applicationContext.cacheDir, STREAM_CACHE_DIR)
        val streamCacheBytes = if (cacheDir.exists()) {
            cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } else {
            0L
        }

        AudioStorageStats(
            offlineCount = offlineFiles.size,
            offlineBytes = offlineBytes,
            streamCacheBytes = streamCacheBytes,
        )
    }

    suspend fun clearStreamCache(context: Context) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val cache = getSimpleCache(context)
            val keys = cache.keys.toList()
            for (key in keys) {
                runCatching { cache.removeResource(key) }
            }
        }
    }

    suspend fun clearAllAudioStorage(context: Context) = withContext(Dispatchers.IO) {
        offlineDir(context).listFiles()?.forEach { file ->
            runCatching { file.deleteRecursively() }
        }
        clearStreamCache(context)
    }
}
