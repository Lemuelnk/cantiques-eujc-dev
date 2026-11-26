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
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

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

class OtaUpdateManager(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun checkForUpdate(): OtaCheckResult {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return OtaCheckResult.Disabled
        val manifestUrl = BuildConfig.OTA_MANIFEST_URL.trim()
        if (manifestUrl.isEmpty()) return OtaCheckResult.NotConfigured

        return withContext(Dispatchers.IO) {
            runCatching {
                val url = URL(manifestUrl)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    setRequestProperty("Cache-Control", "no-cache")
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        return@withContext OtaCheckResult.Error("HTTP $code")
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val manifest = json.decodeFromString<OtaReleaseManifest>(body)
                    if (manifest.versionCode > BuildConfig.VERSION_CODE && manifest.apkUrl.isNotBlank()) {
                        OtaCheckResult.UpdateAvailable(manifest)
                    } else {
                        OtaCheckResult.UpToDate
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrElse { err ->
                OtaCheckResult.Error(err.message ?: "Erreur réseau")
            }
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
            runCatching {
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                updatesDir.listFiles()?.forEach { it.delete() }
                val apkFile = File(updatesDir, "cantiques-eujc-${manifest.versionCode}.apk")

                val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 60_000
                    instanceFollowRedirects = true
                }

                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        return@withContext OtaInstallOutcome.Error("Téléchargement échoué (HTTP $code)")
                    }
                    val totalBytes = conn.contentLengthLong
                    val digest = MessageDigest.getInstance("SHA-256")
                    var downloaded = 0L
                    val buffer = ByteArray(16 * 1024)

                    if (totalBytes <= 0L) {
                        onProgress(-1f)
                    }

                    conn.inputStream.use { input ->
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
                        return@withContext OtaInstallOutcome.Error("Fichier APK téléchargé vide ou incomplet.")
                    }

                    val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
                    val expectedSha = manifest.sha256.trim().lowercase()
                    if (expectedSha.isNotEmpty() && actualSha != expectedSha) {
                        apkFile.delete()
                        return@withContext OtaInstallOutcome.Error(
                            "Vérification SHA-256 invalide. Téléchargement rejeté par sécurité.",
                        )
                    }
                } finally {
                    conn.disconnect()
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
            }.getOrElse { err ->
                OtaInstallOutcome.Error(err.message ?: "Erreur pendant le téléchargement")
            }
        }
    }
}
