package br.com.fiocodex.app.update

import br.com.fiocodex.app.BuildConfig
import br.com.fiocodex.app.data.SecureSessionStore
import br.com.fiocodex.app.data.AccessCookieJar
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.pm.SigningInfo
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

object AppUpdates {
    internal val installGate = InstallGate { android.os.SystemClock.elapsedRealtime() }
    internal const val RELEASES_LATEST_URL =
        "https://github.com/lucasccgomes/fiocodex/releases/latest/download/fiocodex-update.json"
    internal const val MAX_APK_BYTES = 150L * 1024L * 1024L
    internal const val MAX_REDIRECTS = 5
    internal const val PERIODIC_WORK_NAME = "fiocodex_periodic_app_update"
    internal const val IMMEDIATE_WORK_NAME = "fiocodex_immediate_app_update"
    internal const val CHANNEL_UPDATES = "fiocodex_updates"
    internal const val NOTIF_PERMISSION_ID = 41001
    internal const val NOTIF_USER_ACTION_ID = 41002
    internal const val ACTION_INSTALL_STATUS = "br.com.fiocodex.app.update.INSTALL_STATUS"
    internal const val PREFS_NAME = "fiocodex_update_state"
    internal const val KEY_PENDING_APK_PATH = "pending_apk_path"
    internal const val KEY_PENDING_VERSION_CODE = "pending_version_code"
    internal const val KEY_ACTIVE_SESSION_ID = "active_session_id"

    private val SEMVER_TAG_REGEX = Regex("^v\\d+\\.\\d+\\.\\d+$")

    private val ALLOWED_GITHUB_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    fun schedule(context: Context, fromServer: Boolean = false) {
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<AppUpdateWorker>(1, TimeUnit.HOURS)
            .setBackoffCriteria(androidx.work.BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
            .setInitialDelay(1, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        val workManager = WorkManager.getInstance(appContext)
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicRequest
        )

        val immediateRequest = OneTimeWorkRequestBuilder<AppUpdateWorker>()
            .setBackoffCriteria(androidx.work.BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniqueWork(
            if (fromServer) "fiocodex_server_release" else IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            immediateRequest
        )
    }

    internal fun isValidReleaseTag(tag: String): Boolean = SEMVER_TAG_REGEX.matches(tag.trim())

    internal fun updateConfirmed(installed: Long?, target: Long): Boolean =
        target > 0 && installed != null && installed >= target

    internal fun newer(tag: String, installed: String): Boolean {
        if (!isValidReleaseTag(tag)) return false
        val next = tag.drop(1).split('.').map { it.toIntOrNull() ?: return false }
        val current = installed.split('.').map { it.toIntOrNull() ?: return false }
        if (current.size != 3) return false
        for (i in 0..2) if (next[i] != current[i]) return next[i] > current[i]
        return false
    }

    internal fun matchesVersionCode(published: Long, apk: Long): Boolean =
        published == -1L || (published > 0 && published == apk)

    internal fun expectedAssetName(tag: String): String = "FioCodex-${tag.trim()}.apk"

    internal fun validMetadata(size: Long, digest: String): Boolean =
        size in 1..MAX_APK_BYTES && Regex("[a-f0-9]{64}").matches(digest)

    internal fun matchesRelease(file: File, size: Long, digest: String): Boolean {
        if (!file.isFile || !validMetadata(size, digest) || file.length() != size) return false
        val sha = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(65536)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                sha.update(buffer, 0, count)
            }
        }
        return sha.digest().joinToString("") { "%02x".format(it) } == digest
    }

    internal fun isAllowedGitHubUrl(url: HttpUrl?): Boolean {
        if (url == null || !url.isHttps || url.port != 443 || url.username.isNotEmpty() || url.password.isNotEmpty()) return false
        val host = url.host.lowercase(Locale.US)
        return host in ALLOWED_GITHUB_HOSTS
    }

    internal fun createHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .callTimeout(5, TimeUnit.MINUTES)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    internal fun executeWithRestrictedRedirects(
        client: OkHttpClient,
        initialUrl: String,
        acceptHeader: String
    ): okhttp3.Response {
        var currentUrl = initialUrl.toHttpUrlOrNull()
            ?: throw IOException("URL de atualização inválida.")
        var redirects = 0

        while (true) {
            if (!isAllowedGitHubUrl(currentUrl)) {
                throw SecurityException("Redirecionamento fora dos domínios HTTPS permitidos do GitHub.")
            }

            val request = Request.Builder()
                .url(currentUrl)
                .get()
                .header("Accept", acceptHeader)
                .header("User-Agent", "FioCodex-Android-Updater")
                .build()

            val response = client.newCall(request).execute()
            val code = response.code
            if (code in setOf(301, 302, 303, 307, 308)) {
                val location = response.header("Location")
                response.close()
                if (location.isNullOrBlank() || redirects >= MAX_REDIRECTS) {
                    throw IOException("Redirecionamento inválido ou excessivo.")
                }
                currentUrl = currentUrl.resolve(location)
                    ?: throw IOException("Destino de redirecionamento inválido.")
                redirects++
                continue
            }
            return response
        }
    }

    internal fun validateDownloadedApk(context: Context, apkFile: File): Long? {
        if (!apkFile.isFile || apkFile.length() <= 0L || apkFile.length() > MAX_APK_BYTES) {
            return null
        }

        val pm = context.packageManager
        val installedInfo = getInstalledPackageInfo(pm, context.packageName) ?: return null
        val archiveInfo = getArchivePackageInfo(pm, apkFile.absolutePath) ?: return null
        if (BuildConfig.PERSONAL_ICONS && archiveInfo.activities?.none {
                it.name == context.packageName + ".LauncherHappy"
            } != false) return null

        if (archiveInfo.packageName != context.packageName || apkFile.name != expectedAssetName("v${archiveInfo.versionName}")) {
            return null
        }
        val installedVersion = installedInfo.longVersionCode
        val candidateVersion = archiveInfo.longVersionCode
        if (candidateVersion <= installedVersion) {
            return null
        }

        val installedSigners = extractSignerDigests(installedInfo.signingInfo)
        val archiveSigners = extractSignerDigests(archiveInfo.signingInfo)
        if (installedSigners.isEmpty() || installedSigners != archiveSigners) {
            return null
        }

        return candidateVersion
    }

    internal fun commitUpdateSession(context: Context, apkFile: File, versionCode: Long, origin: String): Boolean {
        if (!installGate.canSubmit()) return false
        val installer = context.packageManager.packageInstaller
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val activeId = prefs.getInt(KEY_ACTIVE_SESSION_ID, -1)
        if (activeId != -1) {
            val existing = installer.getSessionInfo(activeId)
            if (existing != null && (existing.isActive || Build.VERSION.SDK_INT < 29 || existing.isCommitted)) {
                return true
            }
            abandonSessionQuietly(installer, activeId)
            prefs.edit().remove(KEY_ACTIVE_SESSION_ID).apply()
        }

        cleanupStaleSessions(installer)

        var sessionId = -1
        var session: PackageInstaller.Session? = null
        return try {
            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL
            ).apply {
                setAppPackageName(context.packageName)
                setSize(apkFile.length())
                setOriginatingUri(Uri.parse(origin))
                if (Build.VERSION.SDK_INT >= 33) {
                    setPackageSource(PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
            }

            sessionId = installer.createSession(params)
            prefs.edit()
                .putInt(KEY_ACTIVE_SESSION_ID, sessionId)
                .putString(KEY_PENDING_APK_PATH, apkFile.absolutePath)
                .putLong(KEY_PENDING_VERSION_CODE, versionCode)
                .apply()

            val opened = installer.openSession(sessionId)
            session = opened
            FileInputStream(apkFile).use { input ->
                opened.openWrite("base.apk", 0L, apkFile.length()).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > MAX_APK_BYTES) {
                            throw IOException("APK excede limite máximo permitido.")
                        }
                        output.write(buffer, 0, read)
                    }
                    opened.fsync(output)
                }
            }

            val callbackIntent = Intent(context, AppUpdateStatusReceiver::class.java).apply {
                action = ACTION_INSTALL_STATUS
            }
            val pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            val statusIntent = PendingIntent.getBroadcast(
                context,
                sessionId,
                callbackIntent,
                pendingIntentFlags
            )

            // The user may have opened the app while we streamed the APK.
            if (!installGate.canSubmit()) throw IOException("App em uso")
            prefs.edit().putLong(KEY_SESSION_COMMITTED_AT, System.currentTimeMillis()).apply()
            scheduleInstallFollowUp(context)
            opened.commit(statusIntent.intentSender)
            opened.close()
            session = null
            true
        } catch (_: Exception) {
            runCatching { session?.abandon() }
            runCatching { session?.close() }
            if (sessionId != -1) {
                abandonSessionQuietly(installer, sessionId)
            }
            clearPendingState(context, deleteFile = false)
            false
        }
    }

    internal fun cleanupStaleSessions(installer: PackageInstaller) {
        runCatching {
            installer.mySessions.forEach { info ->
                if (!info.isActive && Build.VERSION.SDK_INT >= 29 && !info.isCommitted) {
                    abandonSessionQuietly(installer, info.sessionId)
                }
            }
        }
    }

    internal fun abandonSessionQuietly(installer: PackageInstaller, sessionId: Int) {
        if (sessionId < 0) return
        runCatching { installer.abandonSession(sessionId) }
    }

    internal fun clearPendingState(context: Context, deleteFile: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val path = prefs.getString(KEY_PENDING_APK_PATH, null)
        if (deleteFile && !path.isNullOrBlank()) {
            runCatching { File(path).delete() }
        }
        prefs.edit()
            .remove(KEY_PENDING_APK_PATH)
            .remove(KEY_PENDING_VERSION_CODE)
            .remove(KEY_ACTIVE_SESSION_ID)
            .remove(KEY_AWAITING_CONFIRMATION)
            .remove(KEY_SESSION_COMMITTED_AT)
            .apply()
    }

    internal fun savePendingForPermission(context: Context, apkFile: File, versionCode: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PENDING_APK_PATH, apkFile.absolutePath)
            .putLong(KEY_PENDING_VERSION_CODE, versionCode)
            .apply()
    }

    internal fun getPendingApkIfValid(context: Context): Pair<File, Long>? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val path = prefs.getString(KEY_PENDING_APK_PATH, null) ?: return null
        val file = File(path)
        val validVersion = validateDownloadedApk(context, file) ?: run {
            clearPendingState(context, deleteFile = true)
            return null
        }
        return file to validVersion
    }

    internal fun ensureNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_UPDATES,
            "Atualizações do FioCodex",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Avisos para confirmar ou concluir atualizações do aplicativo."
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        }
        manager.createNotificationChannel(channel)
    }

    internal fun notifyInstallPermissionNeeded(context: Context) {
        if (!canPostNotifications(context)) return
        ensureNotificationChannel(context)

        val settingsIntent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIF_PERMISSION_ID,
            settingsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Atualização do FioCodex pronta")
            .setContentText("Toque para permitir instalação de atualizações do aplicativo.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_PERMISSION_ID, notification)
        } catch (_: SecurityException) {
            // A permissão pode ser revogada enquanto montamos o aviso.
            return
        }
    }

    internal fun notifyUserActionRequired(context: Context, confirmIntent: Intent) {
        if (!canPostNotifications(context)) return
        ensureNotificationChannel(context)

        val safeIntent = Intent(confirmIntent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIF_USER_ACTION_ID,
            safeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Confirmar atualização do FioCodex")
            .setContentText("Toque para autorizar a instalação da nova versão.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_USER_ACTION_ID, notification)
        } catch (_: SecurityException) {
            // A permissão pode ser revogada enquanto montamos o aviso.
            return
        }
    }

    internal fun cancelUpdateNotifications(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        manager.cancel(NOTIF_PERMISSION_ID)
        manager.cancel(NOTIF_USER_ACTION_ID)
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    @Suppress("DEPRECATION")
    private fun getInstalledPackageInfo(pm: PackageManager, packageName: String): PackageInfo? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else {
                pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun getArchivePackageInfo(pm: PackageManager, apkPath: String): PackageInfo? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkPath,
                    PackageManager.PackageInfoFlags.of((PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_ACTIVITIES or PackageManager.MATCH_DISABLED_COMPONENTS).toLong())
                )
            } else {
                pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNING_CERTIFICATES)
            }
        }.getOrNull()
    }

    private fun extractSignerDigests(signingInfo: SigningInfo?): Set<String> {
        if (signingInfo == null) return emptySet()
        val signatures = signingInfo.apkContentsSigners ?: return emptySet()
        val md = MessageDigest.getInstance("SHA-256")
        return signatures.map { sig ->
            md.reset()
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }
}

// A release event can arrive during a periodic check. Wait for its installer
// state before checking again, without consuming a network retry.
internal object UpdateQueue {
    private val mutex = Mutex()
    suspend fun <T> run(check: suspend () -> T): T = mutex.withLock { check() }
}

class AppUpdateWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = UpdateQueue.run { checkUpdate() }

    // Success here is for the submission only. PackageInstaller reports the final result.
    private fun submitted() = Result.success(androidx.work.workDataOf("installation" to "submitted"))

    private suspend fun checkUpdate(): Result = withContext(Dispatchers.IO) {
        val context = applicationContext
        val prefs = context.getSharedPreferences(AppUpdates.PREFS_NAME, Context.MODE_PRIVATE)
        val active = prefs.getInt(AppUpdates.KEY_ACTIVE_SESSION_ID, -1)
        val target = prefs.getLong(AppUpdates.KEY_PENDING_VERSION_CODE, -1)
        val installer = context.packageManager.packageInstaller
        var superseding = false
        if (AppUpdates.updateConfirmed(BuildConfig.VERSION_CODE.toLong(), target)) {
            // A replacement through another channel made the old session obsolete.
            if (active >= 0) AppUpdates.abandonSessionQuietly(context.packageManager.packageInstaller, active)
            AppUpdates.cancelInstallFollowUp(context)
            AppUpdates.cancelAllUpdateNotifications(context)
            AppUpdates.clearPendingState(context, deleteFile = true)
        } else if (active >= 0) {
            val info = installer.getSessionInfo(active)
            if (info != null) {
                if (Build.VERSION.SDK_INT < 29 || !info.isCommitted || info.appPackageName != context.packageName ||
                    info.installerPackageName != context.packageName) return@withContext Result.success()
                superseding = true
            }
        }

        // Even a cached file must still be the current release of this paired server.
        val client = AppUpdates.createHttpClient()
        try {
            val paired = SecureSessionStore(context).loadSession()
            val source = paired?.let {
                HybridSource(it.serverUrl.trimEnd('/'), it.token,
                    client.newBuilder().cookieJar(AccessCookieJar()).build())
            }
            val releaseJson = fetchLatestReleaseJson(client, source) ?: return@withContext Result.retry()
            val tagName = releaseJson.optString("tag_name", "").trim()
            if (!AppUpdates.newer(tagName, BuildConfig.VERSION_NAME) || releaseJson.optBoolean("prerelease") || releaseJson.optBoolean("draft")) {
                return@withContext Result.success()
            }

            val expectedAsset = AppUpdates.expectedAssetName(tagName)
            val declaredSize = releaseJson.optLong("size", -1L)
            val digest = releaseJson.optString("sha256", "")
            if (!AppUpdates.validMetadata(declaredSize, digest)) return@withContext Result.failure()
            val publishedCode = releaseJson.optLong("version_code", -1L)
            if (AppUpdates.isVersionDeclinedOrBlocked(context, publishedCode)) return@withContext Result.success()
            fun mayReplace() = maySupersede(
                target, publishedCode, prefs.getLong(KEY_SESSION_COMMITTED_AT, 0L),
                System.currentTimeMillis(), prefs.getBoolean(KEY_AWAITING_CONFIRMATION, false)
            )
            if (superseding && !mayReplace()) return@withContext Result.success()
            val downloadUrl = source?.address("/v1/updates/$tagName.apk")?.toString()
                ?: "https://github.com/lucasccgomes/fiocodex/releases/download/$tagName/$expectedAsset"

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val tempFile = File(updatesDir, "$expectedAsset.part")
            val targetFile = File(updatesDir, expectedAsset)

            if (tempFile.exists()) {
                tempFile.delete()
            }

            if (!targetFile.exists() || !AppUpdates.matchesRelease(targetFile, declaredSize, digest)) {
                if (targetFile.exists()) targetFile.delete()
                val downloaded = downloadApk(client, downloadUrl, tempFile, source, tagName)
                if (!downloaded || tempFile.length() != declaredSize) {
                    tempFile.delete()
                    return@withContext Result.retry()
                }
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.delete()
                    return@withContext Result.retry()
                }
            }

            if (!AppUpdates.matchesRelease(targetFile, declaredSize, digest)) {
                targetFile.delete()
                return@withContext Result.failure()
            }
            val validatedVersion = AppUpdates.validateDownloadedApk(context, targetFile)
            if (validatedVersion == null || !AppUpdates.matchesVersionCode(publishedCode, validatedVersion)) {
                targetFile.delete()
                if (!superseding) AppUpdates.clearPendingState(context, deleteFile = false)
                return@withContext Result.success()
            }

            if (AppUpdates.isVersionDeclinedOrBlocked(context, validatedVersion)) return@withContext Result.success()
            if (!context.packageManager.canRequestPackageInstalls()) {
                if (!superseding) AppUpdates.savePendingForPermission(context, targetFile, validatedVersion)
                AppUpdates.notifyInstallPermissionNeeded(context)
                return@withContext Result.success()
            }

            if (superseding) {
                // Never resubmit an uncertain version. Only retire our own older session
                // after checking the new manifest, digest, package, signer and version.
                if (!AppUpdates.installGate.canSubmit()) return@withContext Result.retry()
                if (!mayReplace() || prefs.getInt(AppUpdates.KEY_ACTIVE_SESSION_ID, -1) != active ||
                    AppUpdates.isVersionDeclinedOrBlocked(context, target)) return@withContext Result.success()
                if (runCatching { installer.abandonSession(active) }.isFailure) return@withContext Result.retry()
                AppUpdates.cancelInstallFollowUp(context)
                AppUpdates.clearPendingState(context, deleteFile = false)
            }
            AppUpdates.cancelAllUpdateNotifications(context)
            val committed = AppUpdates.commitUpdateSession(context, targetFile, validatedVersion, downloadUrl)
            if (committed) submitted() else Result.retry()
        } catch (_: SecurityException) {
            Result.failure()
        } catch (_: IOException) {
            Result.retry()
        } catch (_: Exception) {
            Result.failure()
        }
    }

    private fun fetchLatestReleaseJson(client: OkHttpClient, paired: HybridSource?): JSONObject? {
        (paired?.open("/v1/updates/latest") ?: AppUpdates.executeWithRestrictedRedirects(
            client = client,
            initialUrl = AppUpdates.RELEASES_LATEST_URL,
            acceptHeader = "application/octet-stream"
        )).use { response ->
            if (response.code == 404) return JSONObject()
            if (!response.isSuccessful) return null
            val source = response.body?.source() ?: return null
            if (source.request(4097L)) throw SecurityException("Metadados acima do limite.")
            val body = source.readUtf8()
            if (body.isBlank()) return null
            return runCatching { JSONObject(body) }.getOrNull()
        }
    }

    private fun downloadApk(client: OkHttpClient, url: String, destFile: File, paired: HybridSource?, tag: String): Boolean {
        (paired?.open("/v1/updates/$tag.apk") ?: AppUpdates.executeWithRestrictedRedirects(
            client = client,
            initialUrl = url,
            acceptHeader = "application/octet-stream"
        )).use { response ->
            if (!response.isSuccessful) return false
            val contentLength = response.body?.contentLength() ?: -1L
            if (contentLength > AppUpdates.MAX_APK_BYTES) return false

            val inputStream = response.body?.byteStream() ?: return false
            FileOutputStream(destFile).use { output ->
                val buffer = ByteArray(64 * 1024)
                var totalBytes = 0L
                while (true) {
                    val read = inputStream.read(buffer)
                    if (read == -1) break
                    totalBytes += read
                    if (totalBytes > AppUpdates.MAX_APK_BYTES) {
                        return false
                    }
                    output.write(buffer, 0, read)
                }
                output.flush()
            }
            return destFile.length() > 0L
        }
    }
}

class ReplacementReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        AppUpdates.schedule(context)
        runCatching { br.com.fiocodex.app.alerts.ApprovalService.startIfEligible(context) }
    }
}

class AppUpdateStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != AppUpdates.ACTION_INSTALL_STATUS) return

        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE
        )
        val sessionId = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        val installer = context.packageManager.packageInstaller

        val prefs = context.getSharedPreferences(AppUpdates.PREFS_NAME, Context.MODE_PRIVATE)
        if (sessionId < 0 || sessionId != prefs.getInt(AppUpdates.KEY_ACTIVE_SESSION_ID, -1)) return
        if (status != PackageInstaller.STATUS_PENDING_USER_ACTION) {
            AppUpdates.cancelInstallFollowUp(context)
            AppUpdates.cancelAllUpdateNotifications(context)
        }
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                prefs.edit().putBoolean(KEY_AWAITING_CONFIRMATION, true).apply()
                val confirmIntent = extractConfirmIntent(intent)
                if (confirmIntent != null) {
                    AppUpdates.notifyUserActionRequired(context, confirmIntent)
                } else {
                    AppUpdates.abandonSessionQuietly(installer, sessionId)
                    AppUpdates.clearPendingState(context, deleteFile = false)
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                AppUpdates.cancelUpdateNotifications(context)
                AppUpdates.clearPendingState(context, deleteFile = true)
            }

            else -> {
                if (status == PackageInstaller.STATUS_FAILURE_BLOCKED ||
                    status == PackageInstaller.STATUS_FAILURE_ABORTED) {
                    AppUpdates.markVersionDeclinedOrBlocked(context,
                        prefs.getLong(AppUpdates.KEY_PENDING_VERSION_CODE, -1L))
                }
                AppUpdates.abandonSessionQuietly(installer, sessionId)
                AppUpdates.clearPendingState(context, deleteFile = false)
                if (status != PackageInstaller.STATUS_FAILURE_ABORTED) {
                    AppUpdates.notifyVerificationPending(context, failed = true)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun extractConfirmIntent(intent: Intent): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_INTENT)
        }
    }
}

class AppUpdateFollowUpWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val context = applicationContext
        val prefs = context.getSharedPreferences(AppUpdates.PREFS_NAME, Context.MODE_PRIVATE)
        val targetVersion = prefs.getLong(AppUpdates.KEY_PENDING_VERSION_CODE, -1L)
        val sessionId = prefs.getInt(AppUpdates.KEY_ACTIVE_SESSION_ID, -1)

        if (targetVersion <= 0L || sessionId < 0 || inputData.getInt("session", -1) != sessionId) {
            return@withContext Result.success()
        }

        val installedVersion = AppUpdates.getInstalledVersionCode(context)
        if (AppUpdates.updateConfirmed(installedVersion, targetVersion)) {
            AppUpdates.cancelAllUpdateNotifications(context)
            AppUpdates.clearPendingState(context, deleteFile = true)
            return@withContext Result.success()
        }

        val installer = context.packageManager.packageInstaller
        val sessionInfo = if (sessionId >= 0) {
            runCatching { installer.getSessionInfo(sessionId) }.getOrNull()
        } else {
            null
        }

        if (sessionInfo == null) {
            AppUpdates.clearPendingState(context, deleteFile = false)
            NotificationManagerCompat.from(context).cancel(NOTIF_FOLLOW_UP_ID)
            return@withContext Result.success()
        }

        val committedAt = prefs.getLong(KEY_SESSION_COMMITTED_AT, 0L)
        val elapsedMs = if (committedAt > 0L) {
            (System.currentTimeMillis() - committedAt).coerceAtLeast(0L)
        } else {
            FOLLOW_UP_DELAY_MS
        }

        if (elapsedMs < FOLLOW_UP_DELAY_MS) {
            val remainingMs = FOLLOW_UP_DELAY_MS - elapsedMs
            AppUpdates.scheduleInstallFollowUp(context, delayMs = remainingMs)
            return@withContext Result.success()
        }

        AppUpdates.notifyVerificationPending(context)
        AppUpdates.schedule(context, fromServer = true)
        Result.success()
    }
}

internal fun maySupersede(current: Long, offered: Long, started: Long, now: Long, awaitingUser: Boolean): Boolean =
    current > 0 && offered > current && !awaitingUser &&
        started > 0 && now >= started && now - started >= FOLLOW_UP_DELAY_MS

internal const val FOLLOW_UP_WORK_NAME = "fiocodex_app_update_follow_up"
internal const val FOLLOW_UP_DELAY_MS = 15L * 60L * 1000L
internal const val NOTIF_FOLLOW_UP_ID = 41003
internal const val KEY_AWAITING_CONFIRMATION = "awaiting_system_confirmation"
internal const val KEY_SESSION_COMMITTED_AT = "session_committed_at_ms"
internal const val KEY_BLOCKED_VERSION_CODE = "blocked_version_code"

internal fun AppUpdates.scheduleInstallFollowUp(
    context: Context,
    delayMs: Long = FOLLOW_UP_DELAY_MS
) {
    val request = OneTimeWorkRequestBuilder<AppUpdateFollowUpWorker>()
        .setInputData(androidx.work.workDataOf("session" to context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_ACTIVE_SESSION_ID, -1)))
        .setInitialDelay(delayMs.coerceAtLeast(1_000L), TimeUnit.MILLISECONDS)
        .build()

    WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
        FOLLOW_UP_WORK_NAME,
        ExistingWorkPolicy.REPLACE,
        request
    )
}

internal fun AppUpdates.cancelInstallFollowUp(context: Context) {
    WorkManager.getInstance(context.applicationContext)
        .cancelUniqueWork(FOLLOW_UP_WORK_NAME)
}

internal fun AppUpdates.markVersionDeclinedOrBlocked(context: Context, versionCode: Long) {
    if (versionCode <= 0L) return
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putLong(KEY_BLOCKED_VERSION_CODE, versionCode)
        .apply()
}

internal fun AppUpdates.isVersionDeclinedOrBlocked(context: Context, versionCode: Long): Boolean {
    if (versionCode <= 0L) return false
    val blocked = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getLong(KEY_BLOCKED_VERSION_CODE, -1L)
    return blocked == versionCode
}

internal fun AppUpdates.cancelAllUpdateNotifications(context: Context) {
    cancelUpdateNotifications(context)
    NotificationManagerCompat.from(context).cancel(NOTIF_FOLLOW_UP_ID)
}

@Suppress("DEPRECATION")
internal fun AppUpdates.getInstalledVersionCode(context: Context): Long? {
    val pm = context.packageManager
    val info = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0L))
        } else {
            pm.getPackageInfo(context.packageName, 0)
        }
    }.getOrNull()
    return info?.longVersionCode
}

internal fun AppUpdates.notifyVerificationPending(context: Context, failed: Boolean = false) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return
    }
    ensureNotificationChannel(context)

    val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    val contentIntent = launchIntent?.let {
        PendingIntent.getActivity(
            context,
            NOTIF_FOLLOW_UP_ID,
            it,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
        .setSmallIcon(android.R.drawable.stat_notify_sync)
        .setContentTitle(if (failed) "Atualização não instalada" else "Atualização ainda não confirmada")
        .setContentText(if (failed) "Confira o aviso do Android." else "O Android ainda não concluiu a atualização. Verifique o Play Protect.")
        .setStyle(
            NotificationCompat.BigTextStyle().bigText(
                if (failed) "O Android não instalou a atualização. Verifique os avisos do sistema e mantenha o Play Protect ativo."
                else "O Android ainda não confirmou a instalação da atualização após 15 minutos. " +
                    "Verifique o Play Protect ou eventuais avisos do sistema."
            )
        )
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        .setAutoCancel(true)
        .apply { if (contentIntent != null) setContentIntent(contentIntent) }
        .build()

    runCatching {
        NotificationManagerCompat.from(context).notify(NOTIF_FOLLOW_UP_ID, notification)
    }
}
