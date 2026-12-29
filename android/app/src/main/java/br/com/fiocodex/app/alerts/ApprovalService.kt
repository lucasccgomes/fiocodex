package br.com.fiocodex.app.alerts

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import br.com.fiocodex.app.MainActivity
import br.com.fiocodex.app.BuildConfig
import br.com.fiocodex.app.update.AppUpdates
import br.com.fiocodex.app.R
import br.com.fiocodex.app.data.AccessCookieJar
import br.com.fiocodex.app.data.SecureSessionStore
import br.com.fiocodex.app.data.StoredSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class ApprovalService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val checkAgain = AtomicBoolean(false)
    private val isCheckingAlerts = AtomicBoolean(false)
    private val reconnectAttempt = AtomicInteger(0)

    @Volatile
    private var activeWebSocket: WebSocket? = null

    @Volatile
    private var reconnectJob: Job? = null

    @Volatile
    private var accessLoginNotified = false

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cookieJar(AccessCookieJar())
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .pingInterval(30, TimeUnit.SECONDS)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        serviceScope.launch { br.com.fiocodex.app.LauncherIcon.followClock(applicationContext) }
        ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_PAUSE) {
            setPausedByUser(this, true)
            disconnectSocket()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        if (isPausedByUser(this) || !hasNotificationPermission(this)) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val session = loadValidSession() ?: run {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        startAsForeground()
        if (activeWebSocket != null && reconnectJob == null) return START_STICKY
        connectSocket(session.first, session.second)
        return START_STICKY
    }

    override fun onDestroy() {
        disconnectSocket()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startAsForeground() {
        val notification = buildServiceNotification()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIF_SERVICE_ID, notification, fgsType)
    }

    private fun loadValidSession(): Pair<HttpUrl, String>? {
        val stored: StoredSession = SecureSessionStore(applicationContext).loadSession() ?: return null
        val origin = validateOrigin(stored.serverUrl.trimEnd('/')) ?: return null
        val token = validateToken(stored.token) ?: return null
        return origin to token
    }

    private fun connectSocket(origin: HttpUrl, token: String) {
        reconnectJob?.cancel()
        reconnectJob = null
        activeWebSocket?.close(1000, "reconnect")
        activeWebSocket = null

        val wsUrl = origin.newBuilder().encodedPath("/v1/events").build()
        val request = Request.Builder()
            .url(wsUrl)
            .header("Authorization", "Bearer $token")
            .header("X-Fio-Alerts", "1")
            .build()

        activeWebSocket = httpClient.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    if (webSocket !== activeWebSocket) return
                    reconnectAttempt.set(0)
                    accessLoginNotified = false
                    NotificationManagerCompat.from(applicationContext).cancel(NOTIF_ACCESS_LOGIN_ID)
                    triggerAlertsCheck(origin, token)
                    // A release may have appeared while this socket was disconnected.
                    AppUpdates.schedule(applicationContext)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    if (webSocket !== activeWebSocket) return
                    val event = runCatching { JSONObject(text) }.getOrNull()
                    if (event?.optString("type") == "update") {
                        if (AppUpdates.newer(event.optString("version"), BuildConfig.VERSION_NAME)) {
                            AppUpdates.schedule(applicationContext, fromServer = true)
                        }
                        return
                    }
                    triggerAlertsCheck(origin, token)
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    if (webSocket !== activeWebSocket) return
                    webSocket.close(1000, null)
                    scheduleReconnect()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    if (webSocket !== activeWebSocket) return
                    val code = response?.code
                    val contentType = response?.header("Content-Type").orEmpty()
                    response?.close()

                    when {
                        code == 401 -> {
                            disconnectSocket()
                            ServiceCompat.stopForeground(
                                this@ApprovalService,
                                ServiceCompat.STOP_FOREGROUND_REMOVE
                            )
                            stopSelf()
                        }

                        isAccessAuthRequired(code, contentType) -> {
                            notifyAccessLoginRequired()
                            scheduleReconnect(minDelayMs = ACCESS_RETRY_DELAY_MS)
                        }

                        else -> scheduleReconnect()
                    }
                }
            }
        )
    }

    private fun triggerAlertsCheck(origin: HttpUrl, token: String) {
        if (!isCheckingAlerts.compareAndSet(false, true)) { checkAgain.set(true); return }
        serviceScope.launch {
            try {
                fetchAndProcessAlerts(origin, token)
            } finally {
                isCheckingAlerts.set(false)
                if (checkAgain.getAndSet(false)) triggerAlertsCheck(origin, token)
            }
        }
    }

    private fun fetchAndProcessAlerts(origin: HttpUrl, token: String) {
        val alertsUrl = origin.newBuilder()
            .encodedPath("/v1/alerts")
            .query(null)
            .fragment(null)
            .build()

        if (!alertsUrl.isHttps || alertsUrl.host != origin.host || alertsUrl.port != REQUIRED_PORT) {
            return
        }

        val request = Request.Builder()
            .url(alertsUrl)
            .get()
            .header("Authorization", "Bearer $token")
            .header("X-Fio-Alerts", "1")
            .header("Accept", "application/json")
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val code = response.code
                val contentType = response.header("Content-Type").orEmpty()

                if (code == 401) {
                    disconnectSocket()
                    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return
                }

                if (response.isRedirect || isAccessAuthRequired(code, contentType)) {
                    notifyAccessLoginRequired()
                    return
                }

                if (!response.isSuccessful) return

                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return

                val pendingSet = parsePendingIds(body) ?: return
                accessLoginNotified = false
                NotificationManagerCompat.from(applicationContext).cancel(NOTIF_ACCESS_LOGIN_ID)

                val previousSet = loadSeenPending(applicationContext)
                val change = pendingChange(previousSet, pendingSet)
                br.com.fiocodex.app.LauncherIcon.background(applicationContext, pendingSet.isNotEmpty())
                saveSeenPending(applicationContext, pendingSet)

                when (change) {
                    PendingChange.EMPTY -> NotificationManagerCompat.from(this).cancel(NOTIF_ALERT_ID)
                    PendingChange.NEW -> notifyNewPendingApprovals(pendingSet.size)
                    PendingChange.FEWER -> {
                        val manager = getSystemService(NotificationManager::class.java)
                        if (manager.activeNotifications.any { it.id == NOTIF_ALERT_ID }) {
                            notifyNewPendingApprovals(pendingSet.size, silent = true)
                        }
                    }
                    PendingChange.UNCHANGED -> Unit
                }
            }
        } catch (_: IOException) {
            scheduleReconnect()
            // Falha transitória de rede; o WebSocket cuidará da reconexão com backoff.
        } catch (_: Exception) {
            // Ignora erro de parse sem expor dados em logs.
        }
    }

    private fun parsePendingIds(rawJson: String): Set<String>? {
        return runCatching {
            val obj = JSONObject(rawJson)
            val arr = obj.optJSONArray("pending") ?: return null
            val result = LinkedHashSet<String>(arr.length())
            for (i in 0 until arr.length()) {
                val value = arr.optString(i, "").trim()
                if (value.isNotEmpty() && value.contains(':')) {
                    result.add(value)
                }
            }
            result
        }.getOrNull()
    }

    private fun scheduleReconnect(minDelayMs: Long? = null) {
        if (isPausedByUser(this)) return
        if (reconnectJob?.isActive == true) return

        val attempt = reconnectAttempt.getAndIncrement().coerceAtMost(6)
        val exponentialMs = (INITIAL_BACKOFF_MS shl attempt).coerceAtMost(MAX_BACKOFF_MS)
        val delayMs = minDelayMs?.coerceAtLeast(exponentialMs) ?: exponentialMs

        reconnectJob = serviceScope.launch {
            delay(delayMs)
            if (!isActive || isPausedByUser(applicationContext)) return@launch
            val session = loadValidSession()
            if (session == null) {
                ServiceCompat.stopForeground(
                    this@ApprovalService,
                    ServiceCompat.STOP_FOREGROUND_REMOVE
                )
                stopSelf()
                return@launch
            }
            connectSocket(session.first, session.second)
        }
    }

    private fun disconnectSocket() {
        reconnectJob?.cancel()
        reconnectJob = null
        activeWebSocket?.close(1000, "service_stopped")
        activeWebSocket = null
    }

    private fun isAccessAuthRequired(code: Int?, contentType: String): Boolean {
        if (code == null) return false
        if (code in 300..399 || code == 403) return true
        return contentType.contains("text/html", ignoreCase = true)
    }

    private fun buildServiceNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            NOTIF_SERVICE_ID,
            Intent(this, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = PendingIntent.getService(
            this,
            NOTIF_PAUSE_ACTION_CODE,
            Intent(this, ApprovalService::class.java).apply { action = ACTION_PAUSE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("FioCodex")
            .setContentText("Avisos de aprovação ativos em segundo plano.")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openIntent)
            .addAction(0, "Pausar", pauseIntent)
            .build()
    }

    private fun notifyNewPendingApprovals(newCount: Int, silent: Boolean = false) {
        if (!hasNotificationPermission(this)) return
        ensureChannels(this)

        val openIntent = PendingIntent.getActivity(
            this,
            NOTIF_ALERT_ID,
            Intent(this, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val publicVersion = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("FioCodex")
            .setContentText("Nova pendência disponível.")
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val privateText = if (newCount == 1) {
            "Há 1 aprovação pendente aguardando revisão."
        } else {
            "Há $newCount aprovações pendentes aguardando revisão."
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("FioCodex")
            .setContentText(privateText)
            .setSilent(silent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()

        try {
            NotificationManagerCompat.from(this).notify(NOTIF_ALERT_ID, notification)
        } catch (_: SecurityException) {
            // A permissão pode ser revogada enquanto montamos o aviso.
            return
        }
    }

    private fun notifyAccessLoginRequired() {
        if (accessLoginNotified || !hasNotificationPermission(this)) return
        accessLoginNotified = true
        ensureChannels(this)

        val openIntent = PendingIntent.getActivity(
            this,
            NOTIF_ACCESS_LOGIN_ID,
            Intent(this, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val publicVersion = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("FioCodex")
            .setContentText("Autenticação necessária.")
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("FioCodex")
            .setContentText("Sessão de acesso expirada. Abra o app para renovar.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()

        try {
            NotificationManagerCompat.from(this).notify(NOTIF_ACCESS_LOGIN_ID, notification)
        } catch (_: SecurityException) {
            // A permissão pode ser revogada enquanto montamos o aviso.
            return
        }
    }

    companion object {
        private const val REQUIRED_PORT = 443
        private const val INITIAL_BACKOFF_MS = 2_000L
        private const val MAX_BACKOFF_MS = 60_000L
        private const val ACCESS_RETRY_DELAY_MS = 60_000L

        private const val PREFS_NAME = "fiocodex_approval_alerts_prefs"
        private const val KEY_PAUSED_BY_USER = "paused_by_user"
        private const val KEY_SEEN_PENDING = "seen_pending_ids"

        private const val CHANNEL_SERVICE = "fiocodex_alerts_service"
        private const val CHANNEL_ALERTS = "fiocodex_approval_alerts"

        private const val NOTIF_SERVICE_ID = 42001
        private const val NOTIF_ALERT_ID = 42002
        private const val NOTIF_ACCESS_LOGIN_ID = 42003
        private const val NOTIF_PAUSE_ACTION_CODE = 42004

        const val ACTION_START = "br.com.fiocodex.app.alerts.ACTION_START"
        const val ACTION_PAUSE = "br.com.fiocodex.app.alerts.ACTION_PAUSE"

        /**
         * Chamar somente com o app visível (ex.: MainActivity.onStart/onResume ou após parear).
         */
        fun startIfEligible(context: Context, resumeIfPaused: Boolean = false) {
            val appContext = context.applicationContext
            if (resumeIfPaused) {
                setPausedByUser(appContext, false)
            }
            if (isPausedByUser(appContext)) return
            if (!hasNotificationPermission(appContext)) return

            val session = SecureSessionStore(appContext).loadSession() ?: return
            if (validateOrigin(session.serverUrl.trimEnd('/')) == null || validateToken(session.token) == null) {
                return
            }

            ensureChannels(appContext)
            val intent = Intent(appContext, ApprovalService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(appContext, intent)
        }

        fun stop(context: Context, markPaused: Boolean = false) {
            val appContext = context.applicationContext
            if (markPaused) {
                setPausedByUser(appContext, true)
            }
            appContext.stopService(Intent(appContext, ApprovalService::class.java))
        }

        fun isPausedByUser(context: Context): Boolean {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_PAUSED_BY_USER, false)
        }

        private fun setPausedByUser(context: Context, paused: Boolean) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_PAUSED_BY_USER, paused)
                .apply()
        }

        private fun loadSeenPending(context: Context): Set<String> {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getStringSet(KEY_SEEN_PENDING, emptySet())
                ?.toSet()
                ?: emptySet()
        }

        private fun saveSeenPending(context: Context, pending: Set<String>) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putStringSet(KEY_SEEN_PENDING, pending.toSet())
                .apply()
        }

        private fun hasNotificationPermission(context: Context): Boolean {
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                return false
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }

        private fun ensureChannels(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val serviceChannel = NotificationChannel(
                CHANNEL_SERVICE,
                "Serviço de alertas",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mantém a escuta de avisos de aprovação em segundo plano."
                setShowBadge(false)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }

            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS,
                "Aprovações pendentes",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisos discretos de novas aprovações pendentes."
                enableVibration(true)
                setSound(soundUri, audioAttrs)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            }

            manager.createNotificationChannel(serviceChannel)
            manager.createNotificationChannel(alertsChannel)
        }

        private fun validateOrigin(rawUrl: String): HttpUrl? {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty() || !trimmed.startsWith("https://", ignoreCase = true)) {
                return null
            }
            val afterScheme = trimmed.substring("https://".length)
            if (afterScheme.isEmpty() ||
                afterScheme.contains('/') ||
                afterScheme.contains('?') ||
                afterScheme.contains('#') ||
                afterScheme.contains('@')
            ) {
                return null
            }
            val parsed = trimmed.toHttpUrlOrNull() ?: return null
            if (!parsed.isHttps ||
                parsed.host.isBlank() ||
                parsed.port != REQUIRED_PORT ||
                parsed.encodedPath != "/" ||
                parsed.encodedQuery != null ||
                parsed.encodedFragment != null ||
                parsed.encodedUsername.isNotEmpty() ||
                parsed.encodedPassword.isNotEmpty()
            ) {
                return null
            }
            return parsed
        }

        private fun validateToken(rawToken: String): String? {
            val trimmed = rawToken.trim()
            if (trimmed.isEmpty() || trimmed.any { it.code < 0x21 || it.code == 0x7F }) {
                return null
            }
            return trimmed
        }
    }
}
