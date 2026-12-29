package br.com.fiocodex.app.ui.components

import android.animation.ValueAnimator
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.widget.RemoteViews
import br.com.fiocodex.app.MainActivity
import br.com.fiocodex.app.R
import java.io.File

class MascotWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        refresh(context)
    }

    companion object {
        // 80x80 ARGB_8888 = 25.6 KB per frame; 26 frames ~= 665 KB, safely below Android's 1 MB Binder IPC limit.
        private const val WIDGET_FRAME_PX = 80

        private fun component(c: Context) = ComponentName(c, MascotWidget::class.java)

        fun pin(c: Context): Boolean {
            val manager = AppWidgetManager.getInstance(c)
            return manager.isRequestPinAppWidgetSupported &&
                manager.requestPinAppWidget(component(c), null, null)
        }

        fun refresh(c: Context, pending: Boolean? = null) {
            val prefs = c.getSharedPreferences("mascot", Context.MODE_PRIVATE)
            if (pending != null) prefs.edit().putBoolean("pending", pending).apply()
            val manager = AppWidgetManager.getInstance(c)
            val ids = manager.getAppWidgetIds(component(c))
            if (ids.isEmpty()) return
            val marked = prefs.getBoolean("pending", false)
            val view = RemoteViews(c.packageName, R.layout.mascot)
            view.setContentDescription(
                R.id.mascot,
                if (marked) "FioCodex — há pendências aguardando decisão" else "FioCodex — abrir aplicativo"
            )
            val launch = Intent(c, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            view.setOnClickPendingIntent(R.id.mascot, PendingIntent.getActivity(c, 852, launch,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            val photo = PersonalIcon.loadBitmap(c)
            if (photo != null) {
                val animatorsEnabled = ValueAnimator.areAnimatorsEnabled()
                val frames = PersonalIcon.poses(c)
                val images = if (frames != null) {
                    frames.map { poseBitmap ->
                        val rendered = PersonalIcon.renderShortcutBitmap(poseBitmap, marked)
                        val scaled = Bitmap.createScaledBitmap(rendered, WIDGET_FRAME_PX, WIDGET_FRAME_PX, true)
                        if (scaled !== rendered) rendered.recycle()
                        scaled
                    }
                } else {
                    val normalFull = PersonalIcon.renderShortcutBitmap(photo, marked)
                    val winkFull = wink(c, normalFull, marked)
                    val normalScaled = Bitmap.createScaledBitmap(normalFull, WIDGET_FRAME_PX, WIDGET_FRAME_PX, true)
                    val winkScaled = if (winkFull === normalFull) {
                        normalScaled
                    } else {
                        val scaled = Bitmap.createScaledBitmap(winkFull, WIDGET_FRAME_PX, WIDGET_FRAME_PX, true)
                        if (scaled !== winkFull) winkFull.recycle()
                        scaled
                    }
                    if (normalScaled !== normalFull) normalFull.recycle()
                    listOf(normalScaled, winkScaled)
                }
                val order = if (marked)
                    intArrayOf(4,4,4,6,6,4,4,4,0,0,0,0,1,0,0,2,2,2,7,7,0,0,8,8,8,8)
                else
                    intArrayOf(8,8,8,0,0,0,7,7,3,3,3,0,1,0,0,5,5,5,5,5,5,1,2,2,2,0)
                val idsByStep = intArrayOf(R.id.open_eye_0,
                    R.id.open_eye_1,
                    R.id.open_eye_2,
                    R.id.open_eye_3,
                    R.id.open_eye_4,
                    R.id.open_eye_5,
                    R.id.open_eye_6,
                    R.id.open_eye_7,
                    R.id.open_eye_8,
                    R.id.open_eye_9,
                    R.id.open_eye_10,
                    R.id.open_eye_11,
                    R.id.wink_12,
                    R.id.open_eye_13,
                    R.id.open_eye_14,
                    R.id.open_eye_15,
                    R.id.open_eye_16,
                    R.id.open_eye_17,
                    R.id.open_eye_18,
                    R.id.open_eye_19,
                    R.id.open_eye_20,
                    R.id.open_eye_21,
                    R.id.open_eye_22,
                    R.id.open_eye_23,
                    R.id.open_eye_24,
                    R.id.open_eye_25)
                idsByStep.forEachIndexed { index, id ->
                    val frame = when {
                        !animatorsEnabled -> 0
                        frames != null -> order[index].coerceIn(0, images.lastIndex)
                        index == 12 -> 1.coerceAtMost(images.lastIndex)
                        else -> 0
                    }
                    view.setImageViewBitmap(id, images[frame])
                }
            }
            manager.updateAppWidget(ids, view)
        }

        private fun wink(c: Context, photo: Bitmap, pending: Boolean): Bitmap {
            val anchors = runCatching {
                File(c.filesDir, "eyes.txt").readText().trim().split(" ").map { it.toFloat() }
            }.getOrNull() ?: return photo
            if (anchors.size != 4 || anchors.any { it !in 0f..1f }) return photo
            val frame = photo.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(frame)
            val margin = if (pending) 10f else 0f
            val x = margin + anchors[0] * (photo.width - 2 * margin)
            val y = margin + anchors[1] * (photo.height - 2 * margin)
            canvas.rotate(Math.toDegrees(kotlin.math.atan2(anchors[3]-anchors[1], anchors[2]-anchors[0]).toDouble()).toFloat(), x, y)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xff09142e.toInt() }
            canvas.drawOval(x-9f, y-8f, x+9f, y+8f, paint)
            paint.color = 0xff507abc.toInt()
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.8f
            canvas.drawArc(x-7f,y-2f,x+7f,y+6f,185f,170f,false,paint)
            return frame
        }
    }
}
