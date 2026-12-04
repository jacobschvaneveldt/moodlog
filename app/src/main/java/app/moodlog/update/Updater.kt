package app.moodlog.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import app.moodlog.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(val versionCode: Int, val notes: String, val apkUrl: String)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo, val progress: Float) : UpdateState
    data class ReadyToInstall(val info: UpdateInfo, val file: File) : UpdateState
    data class Error(val message: String) : UpdateState
}

/**
 * Checks the repo's "latest" GitHub release (published by CI) for a build newer than this one,
 * downloads the APK and hands it to the system installer.
 */
class Updater(private val context: Context) {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state

    /** True once the user has dismissed the prompt this session, so launch checks don't nag. */
    val dismissed = MutableStateFlow(false)

    val currentVersion: Int get() = BuildConfig.VERSION_CODE
    val currentVersionName: String get() = BuildConfig.VERSION_NAME

    suspend fun check(): UpdateState {
        _state.value = UpdateState.Checking
        val result = runCatching { withContext(Dispatchers.IO) { fetchLatest() } }.fold(
            onSuccess = { info ->
                if (info != null && info.versionCode > currentVersion) UpdateState.Available(info) else UpdateState.UpToDate
            },
            onFailure = { UpdateState.Error(it.message ?: "Couldn't check for updates") },
        )
        _state.value = result
        return result
    }

    private fun fetchLatest(): UpdateInfo? {
        val conn = URL("https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases/tags/latest")
            .openConnection() as HttpURLConnection
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("User-Agent", "MoodLog-Android")
        conn.connectTimeout = 15_000; conn.readTimeout = 15_000
        try {
            if (conn.responseCode == 404) return null
            if (conn.responseCode != 200) error("GitHub answered ${conn.responseCode}")
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val body = json.optString("body", "")
            val versionCode = Regex("versionCode=(\\d+)").find(body)?.groupValues?.get(1)?.toInt() ?: return null
            val assets = json.getJSONArray("assets")
            val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
                .firstOrNull { it.getString("name").endsWith(".apk") } ?: return null
            val notes = body.lines().filterNot { it.startsWith("versionCode=") }.joinToString("\n").trim()
            return UpdateInfo(versionCode, notes, apk.getString("browser_download_url"))
        } finally {
            conn.disconnect()
        }
    }

    suspend fun download(info: UpdateInfo) {
        _state.value = UpdateState.Downloading(info, 0f)
        runCatching {
            withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                val out = File(dir, "MoodLog.apk")
                var url = URL(info.apkUrl)
                var conn: HttpURLConnection
                // Follow redirects manually (GitHub sends release downloads to another host).
                var hops = 0
                while (true) {
                    conn = url.openConnection() as HttpURLConnection
                    conn.instanceFollowRedirects = false
                    conn.setRequestProperty("User-Agent", "MoodLog-Android")
                    conn.connectTimeout = 15_000; conn.readTimeout = 30_000
                    val code = conn.responseCode
                    if (code in 300..399 && hops++ < 5) {
                        url = URL(conn.getHeaderField("Location")); conn.disconnect(); continue
                    }
                    if (code != 200) error("Download failed ($code)")
                    break
                }
                val total = conn.contentLengthLong.takeIf { it > 0 }
                conn.inputStream.use { input ->
                    out.outputStream().use { output ->
                        val buf = ByteArray(64 * 1024)
                        var read: Int; var done = 0L; var lastReport = 0L
                        while (input.read(buf).also { read = it } >= 0) {
                            output.write(buf, 0, read); done += read
                            if (total != null && done - lastReport > 256 * 1024) {
                                lastReport = done
                                _state.value = UpdateState.Downloading(info, done.toFloat() / total)
                            }
                        }
                    }
                }
                conn.disconnect()
                out
            }
        }.onSuccess { _state.value = UpdateState.ReadyToInstall(info, it) }
            .onFailure { _state.value = UpdateState.Error(it.message ?: "Download failed") }
    }

    /** Android 8+ requires the user to allow this app to install other apps once. */
    fun canInstall(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun installPermissionIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))

    fun installIntent(file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun reset() { _state.value = UpdateState.Idle }
}
