package `in`.xd.batteryHealth

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tag: String,
    val name: String,
    val notes: String,
    val assetName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val htmlUrl: String
)

sealed class UpdateState {
    data object Idle : UpdateState()
    data object Checking : UpdateState()
    data class UpToDate(val currentVersion: String) : UpdateState()
    data class Available(val info: ReleaseInfo) : UpdateState()
    data class Downloading(val info: ReleaseInfo, val progress: Float) : UpdateState()
    data class Ready(val info: ReleaseInfo, val file: File) : UpdateState()
    data class Error(val message: String) : UpdateState()
}

object AppUpdater {
    private const val LATEST_API = "https://api.github.com/repos/naveenxd/BatteryHealth/releases/latest"

    fun currentVersion(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.0.0"
    }.getOrDefault("0.0.0")

    fun currentVersionCode(context: Context): Long = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
    }.getOrDefault(0L)

    /** Returns true when [remote] is strictly newer than [local] (semver x.y.z comparison). */
    fun isNewer(local: String, remote: String): Boolean {
        val a = local.removePrefix("v").removePrefix("V").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val b = remote.removePrefix("v").removePrefix("V").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val n = maxOf(a.size, b.size)
        for (i in 0 until n) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (bv != av) return bv > av
        }
        return false
    }

    suspend fun checkForUpdate(context: Context): UpdateState = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(LATEST_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "BatteryHealth/${currentVersion(context)}")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext UpdateState.Error(if (code == 404) "No releases published yet." else "GitHub returned HTTP $code.")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val json = JSONObject(body)
            val tag = json.optString("tag_name").trim()
            if (tag.isBlank()) return@withContext UpdateState.Error("Release tag missing.")
            val local = currentVersion(context)
            if (!isNewer(local, tag)) {
                return@withContext UpdateState.UpToDate(local)
            }
            val assets = json.optJSONArray("assets")
            var chosenName = ""
            var chosenUrl = ""
            var chosenSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    val url = asset.optString("browser_download_url")
                    if (!name.endsWith(".apk", ignoreCase = true) || url.isBlank()) continue
                    if (chosenUrl.isBlank() || name.contains("arm64", ignoreCase = true)) {
                        chosenName = name
                        chosenUrl = url
                        chosenSize = asset.optLong("size", 0L)
                        if (name.contains("arm64", ignoreCase = true)) break
                    }
                }
            }
            if (chosenUrl.isBlank()) {
                return@withContext UpdateState.Error("Release $tag has no APK attached yet.")
            }
            UpdateState.Available(
                ReleaseInfo(
                    tag = tag,
                    name = json.optString("name").ifBlank { tag },
                    notes = json.optString("body").trim(),
                    assetName = chosenName.replace(Regex("[^A-Za-z0-9._-]"), "_"),
                    downloadUrl = chosenUrl,
                    sizeBytes = chosenSize,
                    htmlUrl = json.optString("html_url").ifBlank { "https://github.com/naveenxd/BatteryHealth/releases" }
                )
            )
        }.getOrElse { err ->
            UpdateState.Error(err.localizedMessage ?: "Couldn't reach GitHub.")
        }
    }

    suspend fun downloadApk(
        context: Context,
        info: ReleaseInfo,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean older cached APKs first
        dir.listFiles()?.forEach { it.delete() }
        val target = File(dir, info.assetName.ifBlank { "update.apk" })
        runCatching {
            val conn = (URL(info.downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "BatteryHealth/${currentVersion(context)}")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                throw IllegalStateException("Download failed (HTTP $code).")
            }
            val total = conn.contentLengthLong.takeIf { it > 0L } ?: info.sizeBytes
            conn.inputStream.use { input ->
                FileOutputStream(target).use { output ->
                    val buf = ByteArray(16 * 1024)
                    var readTotal = 0L
                    var lastReport = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        readTotal += n
                        if (total > 0L) {
                            val now = System.currentTimeMillis()
                            if (now - lastReport >= 80L || readTotal >= total) {
                                lastReport = now
                                withContext(Dispatchers.Main) {
                                    onProgress((readTotal.toFloat() / total).coerceIn(0f, 1f))
                                }
                            }
                        }
                    }
                    output.flush()
                }
            }
            conn.disconnect()
            if (target.length() < 100_000L) {
                target.delete()
                throw IllegalStateException("Downloaded APK is incomplete.")
            }
            target
        }.onFailure {
            target.delete()
        }
    }

    /** Launches the Android package installer; opens unknown-apps setting if not yet allowed. */
    fun installApk(context: Context, file: File): Boolean {
        if (!context.packageManager.canRequestPackageInstalls()) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
