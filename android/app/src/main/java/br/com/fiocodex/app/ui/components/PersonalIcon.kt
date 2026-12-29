package br.com.fiocodex.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Icon
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fiocodex.app.MainActivity
import br.com.fiocodex.app.ui.theme.FioTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

object PersonalIcon {
    private const val FILE_NAME = "personal_icon.png"
    private const val SHORTCUT_ID = "fiocodex_personal_shortcut"
    private const val MAX_SIZE_PX = 512
    private const val AMBER_RING_HEX = 0xFFF59E0B.toInt()
    private const val AMBER_BADGE_HEX = 0xFFD97706.toInt()

    internal val revision = MutableStateFlow(0)

    @Volatile
    private var lastSyncedState: Pair<Boolean, Int>? = null

    internal fun iconFile(context: Context): File = File(context.applicationContext.filesDir, FILE_NAME)

    internal val approvedAt = MutableStateFlow(0L)

    private fun sheet(c: Context) = File(c.filesDir, "poses.png")

    internal fun poses(c: Context): List<Bitmap>? {
        val f = sheet(c)
        if (!f.isFile) return null
        val atlas = runCatching { BitmapFactory.decodeFile(f.path) }.getOrNull() ?: return null
        if (atlas.width < 576 || atlas.height < 576) {
            atlas.recycle()
            return null
        }
        return try {
            List(9) { Bitmap.createBitmap(atlas, it % 3 * 192, it / 3 * 192, 192, 192) }
        } finally {
            atlas.recycle()
        }
    }

    fun importLocal(context: Context) {
        val dir = context.getExternalFilesDir(null) ?: return
        val grid = File(dir, "poses.png")
        if (grid.isFile && grid.length() in 1..8388608L) {
            val atlas = ImageDecoder.decodeBitmap(ImageDecoder.createSource(grid)) { decoder, info, _ ->
                require(info.size.width == info.size.height && info.size.width in 96..4096)
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSize(576, 576)
            }
            val tmp = File(context.filesDir, "poses.tmp")
            tmp.outputStream().use { check(atlas.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            val base = File(context.filesDir, "base.tmp")
            base.outputStream().use {
                check(Bitmap.createBitmap(atlas, 0, 0, 192, 192).compress(Bitmap.CompressFormat.PNG, 100, it))
            }
            check(base.renameTo(iconFile(context)))
            check(tmp.renameTo(sheet(context)))
            File(context.filesDir, "eyes.txt").delete()
            grid.delete()
            revision.value++
            return
        }
        val source = File(dir, "mascot.png")
        if (iconFile(context).exists() || !source.isFile || source.length() !in 1..8388608L) return
        if (saveFromUri(context, Uri.fromFile(source)).isSuccess) {
            val anchors = File(dir, "eyes.txt")
            if (anchors.isFile && anchors.length() in 1..100) {
                anchors.copyTo(File(context.filesDir, "eyes.txt"), overwrite = true)
                anchors.delete()
            }
            source.delete()
            revision.value++
        }
    }

    internal fun loadBitmap(context: Context): Bitmap? {
        val file = iconFile(context)
        if (!file.isFile || file.length() <= 0L) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    internal fun saveFromUri(context: Context, uri: Uri): Result<Bitmap> = runCatching {
        val appContext = context.applicationContext
        val source = ImageDecoder.createSource(appContext.contentResolver, uri)
        val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val srcW = info.size.width.coerceAtLeast(1)
            val srcH = info.size.height.coerceAtLeast(1)
            val minSide = maxOf(srcW, srcH)
            if (minSide > MAX_SIZE_PX) {
                val scale = MAX_SIZE_PX.toFloat() / minSide.toFloat()
                decoder.setTargetSize(
                    (srcW * scale).toInt().coerceAtLeast(1),
                    (srcH * scale).toInt().coerceAtLeast(1)
                )
            }
        }

        val square = cropSquareMax512(decoded)
        if (square !== decoded) {
            decoded.recycle()
        }

        val target = iconFile(appContext)
        val temp = File(appContext.filesDir, "$FILE_NAME.tmp")
        FileOutputStream(temp).use { out ->
            check(square.compress(Bitmap.CompressFormat.PNG, 95, out)) {
                "Não foi possível salvar a imagem."
            }
            out.flush()
        }
        File(appContext.filesDir, "eyes.txt").delete()
        check(temp.renameTo(target)) { "Não foi possível gravar a imagem local." }

        sheet(appContext).delete()
        revision.value += 1
        square
    }

    internal fun remove(context: Context): Boolean {
        val deleted = runCatching {
            val file = iconFile(context)
            !file.exists() || file.delete()
        }.getOrDefault(false)
        if (deleted) {
            sheet(context).delete()
            File(context.filesDir, "eyes.txt").delete()
            val manager = context.getSystemService(ShortcutManager::class.java)
            if (manager?.pinnedShortcuts?.any { it.id == SHORTCUT_ID } == true) {
                manager.updateShortcuts(listOf(ShortcutInfo.Builder(context, SHORTCUT_ID)
                    .setShortLabel("FioCodex").setLongLabel("FioCodex")
                    .setIcon(Icon.createWithResource(context, br.com.fiocodex.app.R.drawable.ic_launcher)).build()))
            }
            revision.value += 1
            lastSyncedState = null
        }
        return deleted
    }

    internal fun pinShortcut(context: Context, pending: Boolean = false): Result<Unit> = runCatching {
        val appContext = context.applicationContext
        val base = loadBitmap(appContext)
            ?: throw IllegalStateException("Escolha uma foto antes de fixar o atalho.")
        val manager = appContext.getSystemService(ShortcutManager::class.java)
            ?: throw IllegalStateException("Gerenciador de atalhos indisponível.")
        if (!manager.isRequestPinShortcutSupported) {
            throw IllegalStateException("Este launcher não suporta atalhos fixados.")
        }

        val shortcut = buildShortcutInfo(appContext, base, pending)
        val accepted = manager.requestPinShortcut(shortcut, null)
        if (!accepted) {
            throw IllegalStateException("O sistema não aceitou fixar o atalho.")
        }
    }

    fun update(context: Context, pending: Boolean) {
        lastSyncedState = pending to revision.value
        runCatching { MascotWidget.refresh(context, pending) }
        runCatching {
            val appContext = context.applicationContext
            val base = loadBitmap(appContext) ?: return
            val manager = appContext.getSystemService(ShortcutManager::class.java) ?: return
            val hasShortcut = manager.pinnedShortcuts.any { it.id == SHORTCUT_ID } ||
                manager.dynamicShortcuts.any { it.id == SHORTCUT_ID }
            if (!hasShortcut) return

            val updated = buildShortcutInfo(appContext, base, pending)
            manager.updateShortcuts(listOf(updated))
        }
    }

    internal fun syncIfChanged(context: Context, pending: Boolean, rev: Int) {
        val next = pending to rev
        if (lastSyncedState == next) return
        update(context, pending)
    }

    private fun buildShortcutInfo(
        context: Context,
        sourceBitmap: Bitmap,
        pending: Boolean
    ): ShortcutInfo {
        val rendered = renderShortcutBitmap(sourceBitmap, pending)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return ShortcutInfo.Builder(context, SHORTCUT_ID)
            .setShortLabel(if (pending) "FioCodex •" else "FioCodex")
            .setLongLabel(if (pending) "FioCodex (pendências)" else "FioCodex")
            .setIcon(Icon.createWithBitmap(rendered))
            .setIntent(launchIntent)
            .build()
    }

    private fun cropSquareMax512(source: Bitmap): Bitmap {
        val side = min(source.width, source.height).coerceAtLeast(1)
        val offsetX = (source.width - side) / 2
        val offsetY = (source.height - side) / 2
        val cropped = Bitmap.createBitmap(source, offsetX, offsetY, side, side)
        if (side <= MAX_SIZE_PX) return cropped
        val scaled = Bitmap.createScaledBitmap(cropped, MAX_SIZE_PX, MAX_SIZE_PX, true)
        if (scaled !== cropped) {
            cropped.recycle()
        }
        return scaled
    }

    internal fun renderShortcutBitmap(source: Bitmap, pending: Boolean): Bitmap {
        val size = 256
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val radius = size / 2f
        val ringWidth = if (pending) 16f else 0f
        val inset = if (pending) ringWidth / 2f + 2f else 0f

        val circleBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val circleCanvas = Canvas(circleBitmap)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        circleCanvas.drawCircle(radius, radius, radius - inset, maskPaint)
        maskPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        val dst = Rect(
            inset.toInt(),
            inset.toInt(),
            (size - inset).toInt(),
            (size - inset).toInt()
        )
        circleCanvas.drawBitmap(source, null, dst, maskPaint)
        canvas.drawBitmap(circleBitmap, 0f, 0f, null)
        circleBitmap.recycle()

        if (pending) {
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = ringWidth
                color = AMBER_RING_HEX
            }
            canvas.drawOval(
                RectF(
                    ringWidth / 2f + 2f,
                    ringWidth / 2f + 2f,
                    size - ringWidth / 2f - 2f,
                    size - ringWidth / 2f - 2f
                ),
                ringPaint
            )

            val badgeRadius = 34f
            val cx = size - badgeRadius - 10f
            val cy = badgeRadius + 10f
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = AndroidColor.WHITE
            }
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = AMBER_BADGE_HEX
            }
            canvas.drawCircle(cx, cy, badgeRadius + 6f, borderPaint)
            canvas.drawCircle(cx, cy, badgeRadius, badgePaint)
        }

        return output
    }
}

@Composable
fun PersonalIconSettings(pending: Boolean) {
    val context = LocalContext.current
    val palette = FioTheme.palette
    val scope = rememberCoroutineScope()
    val rev by PersonalIcon.revision.collectAsState()

    var previewBitmap by remember(rev) { mutableStateOf(PersonalIcon.loadBitmap(context)) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            statusMessage = null
            isError = false
            val result = withContext(Dispatchers.IO) {
                PersonalIcon.saveFromUri(context, uri)
            }
            result.onSuccess { bmp ->
                previewBitmap = bmp
                withContext(Dispatchers.IO) {
                    PersonalIcon.update(context, pending = pending)
                }
                statusMessage = "Foto salva localmente com privacidade."
                isError = false
            }.onFailure { err ->
                statusMessage = err.message ?: "Não foi possível carregar a imagem."
                isError = true
            }
            isBusy = false
        }
    }

    FioCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                color = palette.subtle,
                border = BorderStroke(1.dp, palette.borderStrong)
            ) {
                val bmp = previewBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Foto do ícone pessoal",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "FC",
                            color = palette.textSec,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Ícone pessoal e mascote",
                    color = palette.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Armazenado apenas neste aparelho. Exibe selo âmbar quando houver pendência.",
                    color = palette.textSec,
                    fontSize = 11.5.sp
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FioButton(
                text = if (previewBitmap == null) "Escolher foto" else "Trocar foto",
                onClick = { picker.launch("image/*") },
                style = FioButtonStyle.PRIMARY,
                enabled = !isBusy,
                modifier = Modifier.weight(1f)
            )
            FioButton(
                text = "Fixar atalho",
                onClick = {
                    val result = PersonalIcon.pinShortcut(context, pending = pending)
                    result.onSuccess {
                        statusMessage = "Solicitação de atalho enviada ao launcher."
                        isError = false
                    }.onFailure { err ->
                        statusMessage = err.message ?: "Não foi possível fixar o atalho."
                        isError = true
                    }
                },
                style = FioButtonStyle.SECONDARY,
                enabled = previewBitmap != null && !isBusy,
                modifier = Modifier.weight(1f)
            )
        }

        if (previewBitmap != null) {
            FioButton(text = "Adicionar ícone animado", onClick = {
                isError = !runCatching { MascotWidget.pin(context) }.getOrDefault(false)
                statusMessage = if (isError) "Adicione o widget FioCodex pela tela inicial." else "Confirme na tela inicial."
            }, style = FioButtonStyle.PRIMARY, modifier = Modifier.fillMaxWidth())
            FioButton(
                text = "Remover foto local",
                onClick = {
                    scope.launch {
                        isBusy = true
                        withContext(Dispatchers.IO) {
                            PersonalIcon.remove(context)
                            MascotWidget.refresh(context)
                        }
                        previewBitmap = null
                        statusMessage = "Foto local removida."
                        isError = false
                        isBusy = false
                    }
                },
                style = FioButtonStyle.GHOST_DANGER,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            )
        }

        statusMessage?.let { msg ->
            Text(
                text = msg,
                color = if (isError) palette.err else palette.ok,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun AnimatedPersonalIcon(pending: Boolean) {
    val context = LocalContext.current
    val palette = FioTheme.palette
    val rev by PersonalIcon.revision.collectAsState()
    val bitmap = remember(rev) { PersonalIcon.loadBitmap(context) } ?: return

    val frames = remember(rev) { PersonalIcon.poses(context) }
    val approved by PersonalIcon.approvedAt.collectAsState()
    var pose by remember(rev) { mutableStateOf(0) }
    LaunchedEffect(frames, pending, approved) {
        if (frames == null || !android.animation.ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
        suspend fun play(vararg sequence: Pair<Int, Int>) {
            for ((index, ms) in sequence) {
                pose = index
                kotlinx.coroutines.delay(ms.toLong())
            }
        }
        if (approved > 0 && android.os.SystemClock.elapsedRealtime() - approved < 8000) {
            play(3 to 640, 7 to 350, 8 to 680, 3 to 420)
        } else play(8 to 720)
        while (true) {
            if (pending) play(4 to 810, 6 to 550, 4 to 750)
            else play(5 to 1800, 1 to 180, 2 to 900)
            play(0 to 1350, 1 to 165, 0 to 830, 7 to 330, 2 to 1050, 8 to 730, 0 to 960)
        }
    }
    val eyes = remember(rev) {
        runCatching { File(context.filesDir, "eyes.txt").readText().trim().split(" ").map { it.toFloat() } }
            .getOrNull()?.takeIf { it.size == 4 && it.all { v -> v in 0f..1f } }
    }
    val blink = remember { Animatable(0f) }
    LaunchedEffect(eyes, pending) {
        if (eyes != null && android.animation.ValueAnimator.areAnimatorsEnabled()) {
            kotlinx.coroutines.delay(470)
            while (true) {
                blink.animateTo(1f, tween(95))
                kotlinx.coroutines.delay(65)
                blink.animateTo(0f, tween(125))
                kotlinx.coroutines.delay(4800)
            }
        } else {
            blink.snapTo(0f)
        }
    }
    val offsetY = remember { Animatable(0f) }
    val rotation = remember { Animatable(0f) }
    val glowAlpha = remember { Animatable(0f) }
    val amberRing = Color(0xFFF59E0B)
    val amberBadge = Color(0xFFD97706)

    LaunchedEffect(pending, rev) {
        withContext(Dispatchers.IO) {
            PersonalIcon.syncIfChanged(context, pending, rev)
        }
    }

    LaunchedEffect(pending, pose) {
        if (!android.animation.ValueAnimator.areAnimatorsEnabled()) {
            offsetY.snapTo(0f)
            rotation.snapTo(0f)
            glowAlpha.snapTo(0f)
            return@LaunchedEffect
        }
        if (pose == 5 || pose == 1) return@LaunchedEffect
        glowAlpha.snapTo(if (pose == 3 || pose == 6) .55f else .12f)
        launch {
            offsetY.animateTo(-10f, tween(170, easing = FastOutSlowInEasing))
            offsetY.animateTo(0f, tween(210, easing = FastOutSlowInEasing))
        }
        launch {
            rotation.animateTo(-7f, tween(130, easing = FastOutSlowInEasing))
            rotation.animateTo(6f, tween(150, easing = FastOutSlowInEasing))
            rotation.animateTo(0f, tween(130, easing = FastOutSlowInEasing))
        }
        launch {
            glowAlpha.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
        }
    }

    Box(
        modifier = Modifier
            .size(64.dp)
            .graphicsLayer {
                translationY = offsetY.value
                rotationZ = rotation.value
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .border(
                    width = if (pending) 3.dp else 1.5.dp,
                    color = if (pending) amberRing else palette.borderStrong,
                    shape = CircleShape
                )
        ) {
            Image(
                bitmap = (frames?.get(pose) ?: bitmap).asImageBitmap(),
                contentDescription = if (pending) "Mascote com pendência" else "Mascote pessoal",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (eyes != null) androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val close = blink.value
                if (close > 0f) {
                    val center = Offset(eyes[0] * size.width, eyes[1] * size.height)
                    val angle = Math.toDegrees(kotlin.math.atan2(eyes[3]-eyes[1], eyes[2]-eyes[0]).toDouble()).toFloat()
                    val w = size.width * .066f
                    val h = size.height * .059f * close
                    rotate(angle, center) {
                        drawOval(Color(0xff09142e), center - Offset(w/2,h/2), Size(w,h))
                        if (close > .65f) drawArc(Color(0xff4774ac), 185f, 170f, false,
                            center - Offset(w*.40f,h*.08f), Size(w*.80f,h*.42f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(size.width*.005f))
                    }
                }
            }
            if (glowAlpha.value > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = glowAlpha.value * 0.55f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
        }

        if (pending) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(palette.surface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(amberBadge)
            )
        }
    }
}
