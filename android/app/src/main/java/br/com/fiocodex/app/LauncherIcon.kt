package br.com.fiocodex.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import br.com.fiocodex.app.data.AppStateResponse
import java.util.Calendar
import kotlinx.coroutines.*

enum class Expression { Happy, Attention, Sleep, Surprise, Celebrate, Curious, Wave }

internal fun idleExpression(hour: Int) = when (hour) {
    in 6..9 -> Expression.Wave
    in 14..17 -> Expression.Curious
    in 10..21 -> Expression.Happy
    else -> Expression.Sleep
}

internal fun expressionFor(state: AppStateResponse, approved: Boolean, hour: Int = 12): Expression = when {
    approved -> Expression.Celebrate
    state.server.paused -> Expression.Sleep
    state.items.any { it.status == "uncertain" || (it.canDecide && (it.isSensitiveAction || it.subcategory.equals("Falhas", true))) } -> Expression.Surprise
    state.items.any { it.canDecide } -> Expression.Attention
    else -> idleExpression(hour)
}

object LauncherIcon {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // Happy is the clear queue sentinel. Resolve its time-dependent pose only at render.
    private var normal: Expression? = null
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

    suspend fun followClock(c: Context) {
        if (!BuildConfig.PERSONAL_ICONS || Build.VERSION.SDK_INT < 33) return
        while (currentCoroutineContext().isActive) {
            val next = Calendar.getInstance()
            next.set(Calendar.MINUTE, 0)
            next.set(Calendar.SECOND, 0)
            next.set(Calendar.MILLISECOND, 0)
            next.add(Calendar.HOUR_OF_DAY, 1)
            delay((next.timeInMillis - System.currentTimeMillis()).coerceAtLeast(1000L))
            synchronized(this) { render(c) }
        }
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
                for (sample in Expression.entries) {
                    synchronized(this@LauncherIcon) {
                        preview = sample
                        render(c)
                    }
                    delay(9000)
                }
            } finally {
                synchronized(this@LauncherIcon) { preview = null; render(c) }
            }
        }
    }

    private fun render(c: Context) {
        if (Build.VERSION.SDK_INT < 33) return
        val target = preview ?: if (SystemClock.elapsedRealtime() < celebrationUntil)
            Expression.Celebrate else when (val status = normal) {
                Expression.Happy -> idleExpression(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
                null -> if (applied == null) return else idleExpression(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
                else -> status
            }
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
