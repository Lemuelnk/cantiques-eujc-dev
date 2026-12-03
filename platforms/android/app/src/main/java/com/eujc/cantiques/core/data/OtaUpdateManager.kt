package com.eujc.cantiques.core.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.eujc.cantiques.BuildConfig
import com.eujc.cantiques.core.model.OtaReleaseManifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

sealed interface OtaCheckResult {
    data object Disabled : OtaCheckResult
    data object NotConfigured : OtaCheckResult
    data object UpToDate : OtaCheckResult
    data class UpdateAvailable(val manifest: OtaReleaseManifest) : OtaCheckResult
    data class Error(val message: String) : OtaCheckResult
}

sealed interface OtaInstallOutcome {
    data class ReadyToInstall(val intent: Intent) : OtaInstallOutcome
    data class NeedsPermission(val settingsIntent: Intent) : OtaInstallOutcome
    data class Error(val message: String) : OtaInstallOutcome
}

private class RotatingDns(private val shiftOffset: Int) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        val all = Dns.SYSTEM.lookup(hostname)
        if (all.size <= 1 || shiftOffset == 0) return all
        val shift = ((shiftOffset % all.size) + all.size) % all.size
        return all.drop(shift) + all.take(shift)
    }
}

class OtaUpdateManager(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val baseClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .callTimeout(45, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private fun clientForAttempt(attempt: Int, forDownload: Boolean = false): OkHttpClient {
        val builder = baseClient.newBuilder()
        if (attempt > 0) {
            builder.dns(RotatingDns(attempt))
        }
        if (forDownload) {
            builder
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(90, TimeUnit.SECONDS)
                .callTimeout(0, TimeUnit.SECONDS)
        }
        return builder.build()
    }

    private fun candidateManifestUrls(): List<String> {
        return listOf(
            BuildConfig.OTA_MANIFEST_URL,
            BuildConfig.OTA_FALLBACK_MANIFEST_URL,
        )
            .map { it.trim() }
            .filter { url ->
                url.isNotEmpty() && (url.startsWith("https://", ignoreCase = true) || BuildConfig.DEBUG)
            }
            .distinct()
    }

    private fun formatNetworkError(err: Throwable, rawUrl: String): String {
        val host = runCatching { Uri.parse(rawUrl).host }.getOrNull().orEmpty().ifBlank { "serveur OTA" }
        return when (err) {
            is UnknownHostException -> "Serveur introuvable ($host). Vérifie ta connexion internet."
            is SocketTimeoutException -> "Délai de connexion dépassé vers $host (réseau instable ou bloqué)."
            is SSLException -> "Erreur de sécurité TLS vers $host."
            else -> err.message?.takeIf { it.isNotBlank() } ?: "Erreur réseau ($host)"
        }
    }

    suspend fun checkForUpdate(): OtaCheckResult {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return OtaCheckResult.Disabled
        val urls = candidateManifestUrls()
        if (urls.isEmpty()) return OtaCheckResult.NotConfigured

        return withContext(Dispatchers.IO) {
            var lastError: String? = null

            for (manifestUrl in urls) {
                for (attempt in 0 until 2) {
                    val result = runCatching {
                        val req = Request.Builder()
                            .url(manifestUrl)
                            .get()
                            .header("Cache-Control", "no-cache")
                            .build()
                        clientForAttempt(attempt).newCall(req).execute().use { response ->
                            if (!response.isSuccessful) {
                                error("HTTP ${response.code}")
                            }
                            val body = response.body?.string()?.trim().orEmpty()
                            if (body.isEmpty()) {
                                error("Réponse OTA vide")
                            }
                            val manifest = json.decodeFromString<OtaReleaseManifest>(body)
                            if (manifest.versionCode > BuildConfig.VERSION_CODE && manifest.apkUrl.isNotBlank()) {
                                OtaCheckResult.UpdateAvailable(manifest)
                            } else {
                                OtaCheckResult.UpToDate
                            }
                        }
                    }

                    val ok = result.getOrNull()
                    if (ok != null) {
                        return@withContext ok
                    }

                    val err = result.exceptionOrNull()
                    lastError = if (err != null) formatNetworkError(err, manifestUrl) else "Erreur réseau"
                    if (attempt == 0) {
                        delay(600)
                    }
                }
            }

            OtaCheckResult.Error(lastError ?: "Erreur réseau")
        }
    }

    suspend fun downloadAndPrepareInstall(
        manifest: OtaReleaseManifest,
        onProgress: (Float) -> Unit = {},
    ): OtaInstallOutcome {
        if (!BuildConfig.ENABLE_SELF_UPDATE) {
            return OtaInstallOutcome.Error("Mise à jour OTA désactivée dans cette version.")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return OtaInstallOutcome.NeedsPermission(permIntent)
        }

        val apkUrl = manifest.apkUrl.trim()
        if (!apkUrl.startsWith("https://", ignoreCase = true) && !BuildConfig.DEBUG) {
            return OtaInstallOutcome.Error("URL de mise à jour invalide (HTTPS requis).")
        }

        return withContext(Dispatchers.IO) {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { it.delete() }
            val apkFile = File(updatesDir, "cantiques-eujc-${manifest.versionCode}.apk")

            var lastError: String? = null
            var downloadedOk = false

            for (attempt in 0 until 2) {
                if (apkFile.exists()) apkFile.delete()
                val attemptResult = runCatching {
                    val req = Request.Builder()
                        .url(apkUrl)
                        .get()
                        .build()

                    clientForAttempt(attempt, forDownload = true).newCall(req).execute().use { response ->
                        if (!response.isSuccessful) {
                            return@runCatching OtaInstallOutcome.Error("Téléchargement échoué (HTTP ${response.code})")
                        }
                        val body = response.body
                            ?: return@runCatching OtaInstallOutcome.Error("Réponse APK vide.")

                        val totalBytes = body.contentLength()
                        val digest = MessageDigest.getInstance("SHA-256")
                        var downloaded = 0L
                        val buffer = ByteArray(16 * 1024)

                        if (totalBytes <= 0L) {
                            onProgress(-1f)
                        }

                        body.byteStream().use { input ->
                            FileOutputStream(apkFile).use { output ->
                                while (true) {
                                    val read = input.read(buffer)
                                    if (read <= 0) break
                                    output.write(buffer, 0, read)
                                    digest.update(buffer, 0, read)
                                    downloaded += read
                                    if (totalBytes > 0L) {
                                        onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                                    }
                                }
                            }
                        }

                        if (downloaded <= 0L || !apkFile.exists() || apkFile.length() <= 0L) {
                            apkFile.delete()
                            return@runCatching OtaInstallOutcome.Error("Fichier APK téléchargé vide ou incomplet.")
                        }

                        val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
                        val expectedSha = manifest.sha256.trim().lowercase()
                        if (expectedSha.isNotEmpty() && actualSha != expectedSha) {
                            apkFile.delete()
                            return@runCatching OtaInstallOutcome.Error(
                                "Vérification SHA-256 invalide. Téléchargement rejeté par sécurité.",
                            )
                        }

                        null
                    }
                }

                val outcomeError = attemptResult.getOrNull()
                if (attemptResult.isSuccess && outcomeError == null) {
                    downloadedOk = true
                    break
                }

                if (outcomeError != null) {
                    // HTTP error or SHA mismatch shouldn't blindly loop if security failed
                    if (outcomeError.message.contains("SHA-256", ignoreCase = true)) {
                        return@withContext outcomeError
                    }
                    lastError = outcomeError.message
                } else {
                    val err = attemptResult.exceptionOrNull()
                    lastError = if (err != null) formatNetworkError(err, apkUrl) else "Erreur pendant le téléchargement"
                }

                if (attempt == 0) {
                    delay(800)
                }
            }

            if (!downloadedOk) {
                apkFile.delete()
                return@withContext OtaInstallOutcome.Error(lastError ?: "Erreur pendant le téléchargement")
            }

            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            OtaInstallOutcome.ReadyToInstall(installIntent)
        }
    }
}
