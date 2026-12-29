package com.floatingisland.app.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.pm.PackageInfoCompat
import com.floatingisland.app.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.security.MessageDigest

enum class UpdatePhase { Idle, Checking, UpToDate, NoReleases, Available, Downloading, Installing, Error }

/** Everything the "Acerca de la versión" dialog needs to paint the updater. */
data class UpdateUiState(
    val phase: UpdatePhase = UpdatePhase.Idle,
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    val release: RemoteRelease? = null,
    val latestVersion: String? = null,
    val progress: Int = 0,
    val message: String? = null,
    /** The user must allow "install unknown apps" for Luma before the APK can be installed. */
    val permissionNeeded: Boolean = false,
)

/** HTTP error from the GitHub API / asset download, with the status code for friendly messages. */
private class UpdateHttpException(val code: Int, val apiMessage: String) : Exception("HTTP $code $apiMessage")

/**
 * In-app updater connected to the GitHub Releases of [UpdateSource]. Flow:
 *  1. [check] reads `releases?per_page=30`; [UpdatePolicy] picks the highest-version non-draft,
 *     non-prerelease release with an APK (never trusting list order), so every new release we publish
 *     is hooked as soon as it exists.
 *  2. [downloadAndInstall] requires the "install unknown apps" permission (opens the system settings and
 *     retries on [onAppResumed]), downloads the asset to the cache, verifies size + SHA-256 digest (when
 *     GitHub publishes it) + APK validity (package name, newer versionCode AND same signing certificate
 *     as the installed app, so Android can never reject it with UPDATE_INCOMPATIBLE), then commits a
 *     PackageInstaller session. [UpdateInstallReceiver] forwards the system confirmation dialog and the
 *     final result back here.
 */
object UpdateManager {
    private const val TAG = "LumaUpdate"
    private const val DOWNLOAD_DIR = "updates"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(UpdateUiState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private val _whatsNew = MutableStateFlow<RemoteRelease?>(null)
    /** Release notes of the version that was just installed, shown once by the post-update modal. */
    val whatsNew: StateFlow<RemoteRelease?> = _whatsNew.asStateFlow()

    private var appContext: Context? = null
    private var checking = false
    private var pendingFile: File? = null
    private var whatsNewChecked = false

    private fun ctx(context: Context): Context = context.applicationContext.also { appContext = it }

    private const val WHATS_NEW_PREFS = "luma_whats_new"
    private const val KEY_LAST_SEEN_VERSION = "last_seen_version_code"

    /**
     * Called when the app UI starts: if Luma was updated since the last launch (same prefs kept by
     * Android), fetch the GitHub release notes of the installed version and publish them for the
     * "what's new" modal. A clean install only records the current version and shows nothing.
     */
    fun checkWhatsNew(context: Context) {
        if (whatsNewChecked) return
        whatsNewChecked = true
        val c = ctx(context)
        scope.launch {
            val prefs = c.getSharedPreferences(WHATS_NEW_PREFS, Context.MODE_PRIVATE)
            val lastSeen = prefs.getInt(KEY_LAST_SEEN_VERSION, 0)
            val current = BuildConfig.VERSION_CODE
            val packageInfo = runCatching { c.packageManager.getPackageInfo(c.packageName, 0) }.getOrNull()
            val show = if (lastSeen > 0) {
                UpdateTracker.shouldShowWhatsNew(lastSeen, current)
            } else {
                // Updating from a version that did not have this pref yet: distinguish an update from a
                // clean install using Android's install/update timestamps.
                packageInfo != null && UpdateTracker.looksLikeUpdate(
                    firstInstallTime = packageInfo.firstInstallTime,
                    lastUpdateTime = packageInfo.lastUpdateTime,
                )
            }
            if (!show) {
                if (lastSeen != current) prefs.edit().putInt(KEY_LAST_SEEN_VERSION, current).apply()
                return@launch
            }
            // Mark as seen before the network call so a failed fetch never spams the modal on every open.
            prefs.edit().putInt(KEY_LAST_SEEN_VERSION, current).apply()
            val release = runCatching {
                withContext(Dispatchers.IO) {
                    val json = fetchReleases()
                    UpdatePolicy.parseReleases(json).firstOrNull { it.versionName == BuildConfig.VERSION_NAME }
                }
            }.onFailure { Log.w(TAG, "what's new notes fetch failed", it) }.getOrNull()
            _whatsNew.value = release ?: RemoteRelease(
                tagName = "v${BuildConfig.VERSION_NAME}",
                versionName = BuildConfig.VERSION_NAME,
                title = "Luma ${BuildConfig.VERSION_NAME}",
                notes = "No se pudieron cargar las notas de esta versión desde GitHub. Puedes revisarlas en la página de releases.",
                htmlUrl = UpdateSource.RELEASES_PAGE,
                publishedAt = "",
                apkUrl = "",
                apkSize = 0L,
                apkSha256 = null,
            )
        }
    }

    fun dismissWhatsNew() {
        _whatsNew.value = null
    }

    /** True when Android allows Luma to install packages (Settings → Install unknown apps → Luma). */
    fun canInstallPackages(context: Context): Boolean =
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)

    /** Opens the system screen where the user allows Luma to install unknown apps. */
    fun openInstallPermissionSettings(context: Context) {
        val c = ctx(context)
        runCatching {
            c.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure { Log.w(TAG, "cannot open unknown-sources settings", it) }
    }

    /** Opens the GitHub release page (or the releases list) in the browser. */
    fun openReleasePage(context: Context, url: String?) {
        val c = ctx(context)
        val target = url?.takeIf { it.startsWith("https://") } ?: UpdateSource.RELEASES_PAGE
        runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { Log.w(TAG, "cannot open $target", it) }
    }

    // ------------------------------------------------------------------------------------------------ check

    /** Asks GitHub for the published releases and compares the newest one with the installed version. */
    fun check(context: Context) {
        val c = ctx(context)
        if (checking) return
        checking = true
        _state.value = _state.value.copy(phase = UpdatePhase.Checking, message = null, permissionNeeded = false)
        scope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { fetchReleases() } }
            checking = false
            result.onSuccess { json ->
                Log.i(TAG, "GitHub releases fetched (${json.length} chars)")
                when (val check = UpdatePolicy.check(json, BuildConfig.VERSION_NAME)) {
                    is UpdateCheck.UpdateAvailable -> {
                        Log.i(TAG, "update available: ${check.release.versionLabel} (${check.release.apkUrl})")
                        _state.value = _state.value.copy(
                            phase = UpdatePhase.Available,
                            release = check.release,
                            latestVersion = check.release.versionName,
                            message = null,
                        )
                    }
                    is UpdateCheck.UpToDate -> {
                        Log.i(TAG, "up to date: latest ${check.latestVersion}")
                        _state.value = _state.value.copy(
                            phase = UpdatePhase.UpToDate,
                            release = null,
                            latestVersion = check.latestVersion,
                            message = null,
                        )
                    }
                    is UpdateCheck.NoReleases -> {
                        _state.value = _state.value.copy(
                            phase = UpdatePhase.NoReleases,
                            release = null,
                            latestVersion = null,
                            message = "Todavía no hay ninguna release publicada en GitHub.",
                        )
                    }
                }
            }.onFailure { error ->
                Log.w(TAG, "update check failed", error)
                _state.value = _state.value.copy(phase = UpdatePhase.Error, message = friendlyError(error))
            }
        }
    }

    private fun fetchReleases(): String {
        val conn = (URL(UpdateSource.RELEASES_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "Luma-Android/${BuildConfig.VERSION_NAME}")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val apiMessage = runCatching { JSONObject(body).optString("message") }.getOrNull().orEmpty()
                throw UpdateHttpException(code, apiMessage)
            }
            return body
        } finally {
            conn.disconnect()
        }
    }

    // --------------------------------------------------------------------------------- download + install

    /** Downloads the available release and starts the Android installer (asking for permission first). */
    fun downloadAndInstall(context: Context) {
        val c = ctx(context)
        val current = _state.value
        val release = current.release ?: return
        if (current.phase == UpdatePhase.Downloading || current.phase == UpdatePhase.Installing) return
        if (!canInstallPackages(c)) {
            // Android requires the user to allow "install unknown apps" for Luma; the dialog shows a
            // button for it and onAppResumed() retries automatically once the permission is granted.
            _state.value = current.copy(
                phase = UpdatePhase.Available,
                permissionNeeded = true,
                message = "Activa «Permitir desde esta fuente» para que Luma pueda instalar la actualización y vuelve aquí.",
            )
            return
        }
        _state.value = current.copy(phase = UpdatePhase.Downloading, progress = 0, permissionNeeded = false, message = null)
        scope.launch {
            val fileResult = runCatching {
                withContext(Dispatchers.IO) {
                    downloadApk(c, release) { percent ->
                        _state.value = _state.value.copy(progress = percent.coerceIn(0, 100))
                    }
                }
            }
            val file = fileResult.getOrElse { error ->
                Log.w(TAG, "download failed", error)
                _state.value = _state.value.copy(phase = UpdatePhase.Error, message = friendlyError(error))
                return@launch
            }
            val verifyResult = runCatching { verifyApk(c, file, release) }
            verifyResult.onFailure { error ->
                Log.w(TAG, "APK verification failed", error)
                runCatching { file.delete() }
                _state.value = _state.value.copy(phase = UpdatePhase.Error, message = error.message ?: "El APK descargado no es válido.")
                return@launch
            }
            pendingFile = file
            _state.value = _state.value.copy(phase = UpdatePhase.Installing, message = "Abriendo el instalador de Android…")
            runCatching { withContext(Dispatchers.IO) { commitInstallSession(c, file) } }
                .onFailure { error ->
                    Log.w(TAG, "install session failed", error)
                    _state.value = _state.value.copy(
                        phase = UpdatePhase.Error,
                        message = "No se pudo iniciar la instalación: ${error.message ?: "error desconocido"}",
                    )
                }
        }
    }

    /**
     * Called when the activity/dialog resumes: if we were waiting for the "install unknown apps"
     * permission and it is now granted, the download + install continues automatically.
     */
    fun onAppResumed(context: Context) {
        val c = ctx(context)
        val current = _state.value
        if (current.permissionNeeded && current.release != null && canInstallPackages(c)) {
            _state.value = current.copy(permissionNeeded = false, message = null)
            downloadAndInstall(c)
        }
    }

    private fun downloadApk(ctx: Context, release: RemoteRelease, onProgress: (Int) -> Unit): File {
        val dir = File(ctx.cacheDir, DOWNLOAD_DIR).apply { mkdirs() }
        val fileName = "luma-${release.versionName}.apk"
        val target = File(dir, fileName)
        val part = File(dir, "$fileName.part")
        // A single cached release at a time: drop downloads of older attempts.
        dir.listFiles()?.forEach { f -> if (f.name != fileName && f.name != part.name) runCatching { f.delete() } }
        runCatching { part.delete() }
        val conn = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/octet-stream")
            setRequestProperty("User-Agent", "Luma-Android/${BuildConfig.VERSION_NAME}")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                val apiMessage = runCatching {
                    conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull().orEmpty()
                throw UpdateHttpException(code, apiMessage)
            }
            val declared = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSize
            var read = 0L
            var lastPercent = -1
            conn.inputStream.use { input ->
                part.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        read += n
                        if (declared > 0L) {
                            val percent = ((read * 100L) / declared).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                    }
                    out.flush()
                }
            }
            if (declared > 0L && read != declared) {
                throw IllegalStateException("La descarga está incompleta ($read de $declared bytes). Inténtalo de nuevo.")
            }
            release.apkSha256?.let { expected ->
                val actual = sha256(part)
                if (!actual.equals(expected, ignoreCase = true)) {
                    throw IllegalStateException("El APK descargado no coincide con la huella SHA-256 publicada. Descarga cancelada.")
                }
            }
            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
            onProgress(100)
            Log.i(TAG, "downloaded ${target.name} (${target.length()} bytes)")
            return target
        } catch (t: Throwable) {
            runCatching { part.delete() }
            throw t
        } finally {
            conn.disconnect()
        }
    }

    /** Ensures the downloaded APK can really replace the installed app before handing it to Android. */
    private fun verifyApk(ctx: Context, file: File, release: RemoteRelease) {
        val pm = ctx.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val archive = pm.getPackageArchiveInfo(file.absolutePath, flags)
            ?: throw IllegalStateException("El archivo descargado no es un APK válido.")
        if (archive.packageName != ctx.packageName) {
            throw IllegalStateException("El APK descargado no corresponde a Luma (${archive.packageName}).")
        }
        val newCode = PackageInfoCompat.getLongVersionCode(archive)
        if (newCode <= BuildConfig.VERSION_CODE.toLong()) {
            throw IllegalStateException("La release publicada (${release.versionLabel}) no es más nueva que la instalada (código $newCode).")
        }
        val installed = runCatching { pm.getPackageInfo(ctx.packageName, flags) }.getOrNull()
        val installedDigest = installed?.let(::signingDigest)
        val archiveDigest = signingDigest(archive)
        if (installedDigest == null || archiveDigest == null || !installedDigest.contentEquals(archiveDigest)) {
            throw IllegalStateException(
                "La actualización no está firmada con la misma clave que la app instalada. " +
                    "Si tienes una versión de depuración, desinstálala e instala la release de GitHub; " +
                    "después las actualizaciones funcionarán solas."
            )
        }
    }

    private fun signingDigest(info: PackageInfo): ByteArray? {
        val bytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signing = info.signingInfo ?: return null
            val signature = if (signing.hasMultipleSigners()) {
                signing.apkContentsSigners?.firstOrNull()
            } else {
                signing.signingCertificateHistory?.lastOrNull()
            }
            signature?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.firstOrNull()?.toByteArray()
        }
        return bytes?.let { MessageDigest.getInstance("SHA-256").digest(it) }
    }

    private fun commitInstallSession(ctx: Context, file: File) {
        val installer = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setSize(file.length())
        }
        val sessionId = installer.createSession(params)
        try {
            installer.openSession(sessionId).use { session ->
                file.inputStream().use { input ->
                    session.openWrite("base.apk", 0, file.length()).use { out ->
                        input.copyTo(out)
                        session.fsync(out)
                    }
                }
                val callback = Intent(ctx, UpdateInstallReceiver::class.java).setAction(UpdateReceiverActions.STATUS)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val pending = PendingIntent.getBroadcast(ctx, sessionId, callback, flags)
                session.commit(pending.intentSender)
            }
        } catch (t: Throwable) {
            runCatching { installer.abandonSession(sessionId) }
            throw t
        }
    }

    // --------------------------------------------------------------------------------- receiver callbacks

    internal fun onInstallPendingUserAction() {
        Log.i(TAG, "installer waiting for user confirmation")
        _state.value = _state.value.copy(
            phase = UpdatePhase.Installing,
            message = "Confirma la actualización en el diálogo de Android. La app se reiniciará con la nueva versión.",
        )
    }

    internal fun onInstallSuccess() {
        Log.i(TAG, "update installed successfully")
        pendingFile?.let { runCatching { it.delete() } }
        pendingFile = null
        _state.value = _state.value.copy(
            phase = UpdatePhase.Installing,
            message = "Actualización instalada. Luma se reiniciará con la nueva versión.",
        )
    }

    internal fun onInstallFailed(rawMessage: String) {
        Log.w(TAG, "install failed: $rawMessage")
        val friendly = when {
            rawMessage.contains("INSTALL_FAILED_UPDATE_INCOMPATIBLE", ignoreCase = true) ->
                "Android ha rechazado la instalación porque la firma no coincide con la app instalada. " +
                    "Desinstala la versión actual (por ejemplo, una build de depuración) e instala la release de GitHub."
            rawMessage.contains("INSTALL_FAILED_VERSION_DOWNGRADE", ignoreCase = true) ->
                "Ya tienes instalada una versión igual o más nueva que la publicada."
            rawMessage.contains("INSTALL_FAILED_INSUFFICIENT_STORAGE", ignoreCase = true) ->
                "No hay espacio suficiente para instalar la actualización."
            rawMessage.contains("INSTALL_FAILED_USER_RESTRICTED", ignoreCase = true) ->
                "La instalación está restringida en este dispositivo (revisa «Instalar apps desconocidas»)."
            rawMessage.isBlank() -> "No se pudo instalar la actualización."
            else -> "No se pudo instalar la actualización: $rawMessage"
        }
        _state.value = _state.value.copy(phase = UpdatePhase.Error, message = friendly)
    }

    // ------------------------------------------------------------------------------------------------- helpers

    private fun friendlyError(error: Throwable): String = when (error) {
        is UpdateHttpException -> when {
            error.code == 403 && error.apiMessage.contains("rate limit", ignoreCase = true) ->
                "GitHub ha limitado temporalmente las comprobaciones. Inténtalo de nuevo dentro de un rato."
            error.code == 404 -> "No se ha encontrado el repositorio de releases en GitHub."
            error.code == 403 -> "GitHub ha rechazado la petición (HTTP 403). Inténtalo de nuevo más tarde."
            error.code in 500..599 -> "GitHub no está disponible ahora mismo (HTTP ${error.code}). Inténtalo de nuevo más tarde."
            error.apiMessage.isNotBlank() -> "GitHub respondió con un error (HTTP ${error.code}: ${error.apiMessage})."
            else -> "GitHub respondió con un error (HTTP ${error.code})."
        }
        is UnknownHostException, is SocketTimeoutException ->
            "Sin conexión o sin respuesta de GitHub. Comprueba tu internet e inténtalo de nuevo."
        else -> if (error.message.isNullOrBlank()) "No se pudo completar la operación." else error.message!!
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

/** Actions of the explicit PendingIntent used by the PackageInstaller session. */
object UpdateReceiverActions {
    const val STATUS = "com.floatingisland.app.update.INSTALL_STATUS"
}

/**
 * Result receiver of the PackageInstaller session started by [UpdateManager]: shows the Android
 * confirmation dialog when the system asks for it (STATUS_PENDING_USER_ACTION) and reports the final
 * outcome back to the updater state.
 */
class UpdateInstallReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != UpdateReceiverActions.STATUS) return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                // PackageInstaller fills the system confirmation dialog Intent under Intent.EXTRA_INTENT
                // ("android.intent.extra.INTENT") when it needs the user to accept the installation.
                val confirm: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirm != null) {
                    confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(confirm) }
                        .onSuccess { UpdateManager.onInstallPendingUserAction() }
                        .onFailure { UpdateManager.onInstallFailed("No se pudo abrir el instalador de Android: ${it.message}") }
                } else {
                    UpdateManager.onInstallFailed("El instalador de Android no devolvió la pantalla de confirmación.")
                }
            }
            PackageInstaller.STATUS_SUCCESS -> UpdateManager.onInstallSuccess()
            else -> {
                val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
                UpdateManager.onInstallFailed(message.ifBlank { "código $status" })
            }
        }
    }
}
