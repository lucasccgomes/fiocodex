package br.com.fiocodex.app.ui.components

import br.com.fiocodex.app.BuildConfig
import br.com.fiocodex.app.LauncherIcon
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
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
    private const val MAX_SIZE_PX = 512
    internal val revision = MutableStateFlow(0)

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
            revision.value += 1
        }
        return deleted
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

}

@Composable
fun PersonalIconSettings() {
    val context = LocalContext.current
    val palette = FioTheme.palette
    if (BuildConfig.PERSONAL_ICONS) {
        FioCard {
            Text("Ícone do aplicativo", color = palette.text, fontWeight = FontWeight.Bold)
            Text("O ícone acompanha o horário e a fila. Na tela inicial do app, toque para brincar ou segure para fazer carinho. O teste dura 63 segundos e restaura o ícone atual.", color = palette.textSec)
            FioButton(text = "Testar sete expressões", onClick = {
                LauncherIcon.demonstrate(context.applicationContext)
            }, modifier = Modifier.fillMaxWidth())
        }
        return
    }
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
                    text = "Mascote no aplicativo",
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
        }

        if (previewBitmap != null) {
            FioButton(
                text = "Remover foto local",
                onClick = {
                    scope.launch {
                        isBusy = true
                        withContext(Dispatchers.IO) {
                            PersonalIcon.remove(context)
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
fun AnimatedPersonalIcon(pending: Boolean, reaction: Int = 0) {
    val context = LocalContext.current
    val palette = FioTheme.palette
    val rev by PersonalIcon.revision.collectAsState()
    val frames = remember(rev) {
        if (BuildConfig.PERSONAL_ICONS) List(9) { i ->
            val id = context.resources.getIdentifier("pose_$i", "drawable", context.packageName)
            BitmapFactory.decodeResource(context.resources, id)
        } else PersonalIcon.poses(context)
    }
    val bitmap = remember(rev) { frames?.firstOrNull() ?: PersonalIcon.loadBitmap(context) }
    if (bitmap == null) {
        Image(
            painter = androidx.compose.ui.res.painterResource(br.com.fiocodex.app.R.drawable.ic_launcher),
            contentDescription = "FioCodex",
            modifier = Modifier.size(64.dp).clip(CircleShape)
        )
        return
    }


    val approved by PersonalIcon.approvedAt.collectAsState()
    var pose by remember(rev) { mutableStateOf(0) }
    val breathing = remember { Animatable(0f) }
    LaunchedEffect(pending) {
        if (!android.animation.ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
        breathing.animateTo(1f, androidx.compose.animation.core.infiniteRepeatable(
            tween(if (pending) 1260 else 1850, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse))
    }
    var handled by remember { mutableStateOf(0) }
    LaunchedEffect(frames, pending, approved, reaction) {
        if (frames == null || !android.animation.ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
        suspend fun play(vararg sequence: Pair<Int, Int>) {
            for ((index, ms) in sequence) {
                pose = index
                kotlinx.coroutines.delay(ms.toLong())
            }
        }
        val fresh = reaction != handled
        handled = reaction
        when {
            fresh && reaction < 0 -> play(1 to 160, 7 to 400, 3 to 680, 1 to 130)
            fresh && reaction > 0 && reaction % 2 == 0 -> play(2 to 360, 8 to 680)
            fresh && reaction > 0 -> play(6 to 330, 7 to 360, 3 to 520)
            approved > 0 && android.os.SystemClock.elapsedRealtime() - approved < 8000 ->
                play(3 to 640, 7 to 350, 8 to 680, 3 to 420)
            else -> play(8 to 720)
        }
        while (true) {
            val night = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) !in 6..21
            when {
                pending -> play(4 to 2300, 1 to 125, 4 to 1150, 2 to 920)
                night -> play(5 to 5100, 1 to 170, 2 to 1100)
                else -> play(0 to 2350, 1 to 130, 0 to 1400, 2 to 1250)
            }
            play(0 to 1950, 1 to 135, 0 to 1600, 7 to 340, 0 to 950)
        }
    }
    val eyes = remember(rev) {
        if (frames != null) return@remember null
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

    LaunchedEffect(pending, pose) {
        if (!android.animation.ValueAnimator.areAnimatorsEnabled()) {
            offsetY.snapTo(0f)
            rotation.snapTo(0f)
            glowAlpha.snapTo(0f)
            return@LaunchedEffect
        }
        offsetY.snapTo(0f)
        rotation.snapTo(0f)
        glowAlpha.snapTo(0f)
        if (pose !in listOf(3, 6, 8)) return@LaunchedEffect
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
                val breath = breathing.value
                translationY = offsetY.value - 1.6.dp.toPx() * breath
                scaleY = 1f + .026f * breath
                scaleX = 1f + .012f * breath
                rotationZ = rotation.value + 2.4f * breath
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
