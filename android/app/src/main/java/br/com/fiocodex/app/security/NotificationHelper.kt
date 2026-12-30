package br.com.fiocodex.app.security

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import br.com.fiocodex.app.R

object NotificationHelper {
    const val CHANNEL_EDITORIAL = "fiocodex_editorial"
    const val CHANNEL_PROJECTS = "fiocodex_projects"
    const val CHANNEL_SYSTEM = "fiocodex_system"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(
                CHANNEL_EDITORIAL,
                "Revisões Editoriais",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Avisos discretos de aprovações pendentes sem conteúdo privado."
                lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            },
            NotificationChannel(
                CHANNEL_PROJECTS,
                "Autorizações de desenvolvimento",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alertas de plano, edição, commit, push, PR e deploy."
                lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            },
            NotificationChannel(
                CHANNEL_SYSTEM,
                "Servidor e Resiliência",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alertas de status do servidor, pausa e resultados incertos."
                lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            }
        )
        channels.forEach { manager.createNotificationChannel(it) }
    }

    /**
     * Privacy-safe notification: never includes private item body, token, or pairing code.
     */
    fun notifyPendingUpdates(context: Context, pendingCount: Int, categoryHint: String) {
        if (pendingCount <= 0) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannels(context)
        val channel = when {
            categoryHint.equals("LinkedIn", ignoreCase = true) -> CHANNEL_EDITORIAL
            categoryHint.equals("Projetos", ignoreCase = true) -> CHANNEL_PROJECTS
            else -> CHANNEL_SYSTEM
        }
        val text = if (pendingCount == 1) {
            "Há 1 pendência aguardando sua revisão no FioCodex."
        } else {
            "Há $pendingCount pendências aguardando sua revisão no FioCodex."
        }
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("FioCodex")
            .setContentText(text)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(channel.hashCode(), notification)
        }
    }
}
