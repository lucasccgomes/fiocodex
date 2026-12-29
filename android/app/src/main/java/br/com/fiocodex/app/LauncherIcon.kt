package br.com.fiocodex.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import br.com.fiocodex.app.data.AppStateResponse
import br.com.fiocodex.app.data.WorkItem
import kotlinx.coroutines.*

enum class Expression { Happy, Attention, Sleep, Surprise, Celebrate }

internal fun expressionFor(state: AppStateResponse, approved: Boolean): Expression = when {
    approved -> Expression.Celebrate
    state.server.paused -> Expression.Sleep
    state.items.any { it.status == "uncertain" || (it.canDecide && it.isSensitiveAction) } -> Expression.Surprise
    state.items.any { it.canDecide } -> Expression.Attention
    else -> Expression.Happy
}

object LauncherIcon {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var normal = Expression.Happy
    private var preview: Expression? = null
    private var celebrationUntil = 0L
    private var applied: Expression? = null
    private var demo: Job? = null

    @Synchronized fun sync(c: Context, state: AppStateResponse) {
        if (!BuildConfig.PERSONAL_ICONS) return
        normal = expressionFor(state, false)
        render(c)
    }

    @Synchronized fun background(c: Context, pending: Boolean) {
        if (!BuildConfig.PERSONAL_ICONS) return
        if (normal != Expression.Sleep && !(pending && normal == Expression.Surprise)) {
            normal = if (pending) Expression.Attention else Expression.Happy
        }
        render(c)
    }

    @Synchronized fun approved(c: Context) {
        if (!BuildConfig.PERSONAL_ICONS) return
        celebrationUntil = SystemClock.elapsedRealtime() + 60000
        render(c)
        scope.launch { delay(60100); synchronized(this@LauncherIcon) { render(c) } }
    }

    @Synchronized fun demonstrate(c: Context) {
        if (!BuildConfig.PERSONAL_ICONS || demo?.isActive == true) return
        demo = scope.launch {
            try {
                val clear = AppStateResponse()
                val waiting = clear.copy(items = listOf(WorkItem("preview", status = "pending")))
                val samples = listOf(clear, waiting, waiting.copy(server = clear.server.copy(paused = true)),
                    clear.copy(items = listOf(WorkItem("preview", status = "pending", action = "deploy"))),
                    clear.copy(items = listOf(WorkItem("preview", status = "approved"))))
                for (sample in samples) {
                    synchronized(this@LauncherIcon) {
                        preview = expressionFor(sample, sample.items.firstOrNull()?.status == "approved")
                        render(c)
                    }
                    delay(12000)
                }
            } finally {
                synchronized(this@LauncherIcon) { preview = null; render(c) }
            }
        }
    }

    private fun render(c: Context) {
        if (Build.VERSION.SDK_INT < 33) return
        val target = preview ?: if (SystemClock.elapsedRealtime() < celebrationUntil)
            Expression.Celebrate else normal
        if (target == applied) return
        val pm = c.packageManager
        val changes = Expression.entries.map { pose ->
            val component = ComponentName(c.packageName, c.packageName + ".Launcher" + pose.name)
            PackageManager.ComponentEnabledSetting(component,
                if (pose == target) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP)
        }
        try {
            pm.setComponentEnabledSettings(changes)
            applied = target
        } catch (_: IllegalArgumentException) {
            // A failed atomic switch leaves the previous launcher entry intact.
        } catch (_: SecurityException) {
            // Some managed launchers disallow changing component state.
        }
    }
}
