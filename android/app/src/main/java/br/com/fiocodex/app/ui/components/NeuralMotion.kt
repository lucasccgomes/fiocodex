package br.com.fiocodex.app.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import br.com.fiocodex.app.ui.theme.FioTheme
import kotlinx.coroutines.launch
import kotlin.math.*

internal fun meterFraction(value: Double?): Float? =
    value?.takeIf { it.isFinite() }?.coerceIn(0.0, 100.0)?.toFloat()?.div(100f)

@Composable
internal fun SignalMeter(value: Double?, color: Color) {
    val fraction = meterFraction(value) ?: return
    val amount = remember { Animatable(if (ValueAnimator.areAnimatorsEnabled()) 0f else fraction) }
    LaunchedEffect(fraction) {
        if (ValueAnimator.areAnimatorsEnabled()) amount.animateTo(fraction, tween(560))
        else amount.snapTo(fraction)
    }
    val track = FioTheme.palette.border
    Canvas(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(4.dp)) {
        val y = center.y
        val w = (size.width - size.height).coerceAtLeast(0f)
        val left = Offset(y, y)
        drawLine(track, left, Offset(y + w, y), size.height, StrokeCap.Round)
        val filled = amount.value * w
        if (filled > 0f) {
            val tip = Offset(y + filled, y)
            drawLine(color, left, tip, size.height, StrokeCap.Round)
            drawCircle(color.copy(alpha = .18f), 5.dp.toPx(), tip)
            drawCircle(color, 2.5.dp.toPx(), tip)
        }
    }
}

// Only the drawing layer reads the clock. All geometry and brushes are cached.
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun NeuralMascot(pending: Boolean) {
    val p = FioTheme.palette
    val animated = ValueAnimator.areAnimatorsEnabled()
    val phase = if (animated) {
        rememberInfiniteTransition(label = "Rede").animateFloat(
            0f, 1f, infiniteRepeatable(tween(12000, easing = LinearEasing)), label = "Sinais"
        )
    } else remember { mutableFloatStateOf(0f) }
    val wave = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    var reaction by remember { mutableIntStateOf(0) }
    fun react(affection: Boolean) {
        reaction = (kotlin.math.abs(reaction) + 1) * if (affection) -1 else 1
        scope.launch {
            wave.snapTo(0f)
            wave.animateTo(1f, tween(if (affection) 1250 else 780, easing=LinearOutSlowInEasing))
        }
    }
    val ice = if (p.isDark) Color(0xff52e4e7) else Color(0xff008798)
    val violet = p.syncra
    val blue = p.primary
    val ink = if (p.isDark) .64f else .46f
    Box(Modifier.fillMaxWidth().height(100.dp).drawWithCache {
        val c = Offset(size.width * .5f, size.height * .5f)
        val radius = min(39.dp.toPx(), size.width * .19f).coerceAtLeast(1f)
        val reach = (c.x - radius).coerceAtLeast(0f)
        val aura = Brush.radialGradient(listOf(blue.copy(alpha = .21f), Color.Transparent),
            c, radius * 1.7f)
        val coords = listOf(0f to 0f, .17f to -.43f, .23f to .37f, .42f to -.15f,
            .54f to -.70f, .55f to .60f, .72f to .11f, .84f to -.43f, .92f to .54f, .99f to -.09f)
        val sides = listOf(-1, 1).map { side ->
            coords.map { (x,y) -> c + Offset(side * (radius + reach*x), c.y*y*side) }
        }
        val links = listOf(0 to 1, 0 to 2, 1 to 3, 2 to 3, 1 to 4, 3 to 4, 2 to 5,
            3 to 5, 3 to 6, 4 to 7, 5 to 6, 6 to 7, 6 to 8, 7 to 9, 8 to 9)
        val heart = Path().apply {
            val d = 6.dp.toPx()
            moveTo(0f, d)
            cubicTo(-2*d, -.4f*d, -.7f*d, -1.6f*d, 0f, -.5f*d)
            cubicTo(.7f*d, -1.6f*d, 2*d, -.4f*d, 0f, d)
        }
        val ring = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round)
        val bounds = c - Offset(radius,radius)
        val diameter = Size(radius*2,radius*2)
        val thin = .85.dp.toPx()
        onDrawBehind {
            drawCircle(aura, radius*1.7f, c)
            val t = phase.value
            val burst = wave.value
            sides.forEachIndexed { side, points ->
                val accent = if (side == 0) ice else violet
                links.forEachIndexed { i, (a,b) ->
                    val start = points[a]
                    val end = points[b]
                    drawLine(accent.copy(alpha = ink * .54f), start, end, thin)
                    if (i % 3 == side) {
                        val x = (t * (if (pending) 5 else 3) + i * .37f) % 1f
                        val pos = if (side == 0) lerp(end,start,x) else lerp(start,end,x)
                        drawCircle(accent.copy(alpha = .16f), 4.dp.toPx(), pos)
                        drawCircle(accent, 1.55.dp.toPx(), pos)
                    }
                }
                points.forEachIndexed { i, point ->
                    val bright = (.5 + .5*cos(2*PI*(t*3-i*.13))).toFloat()
                    val dot = if (i%3==0) 2.35.dp.toPx() else 1.5.dp.toPx()
                    drawCircle(accent.copy(alpha = .08f + bright*.10f), dot*2.3f, point)
                    drawCircle(accent.copy(alpha = ink + bright*.3f), dot, point)
                }
                drawArc(accent, 360*t + 180*side, 74f, false, bounds, diameter, style=ring)
                drawArc(blue, -360*t + 180*side + 88f, 22f, false, bounds, diameter, style=ring)
            }
            drawCircle(blue.copy(alpha=.3f), radius, c, style=Stroke(thin))
            if (burst < 1f && reaction < 0) {
                for (side in listOf(-1, 1)) {
                    translate(
                        c.x + side * (radius + 18.dp.toPx()*burst),
                        c.y - (if (side < 0) 32 else 42).dp.toPx()*burst
                    ) {
                        drawPath(heart, Color(0xfff04b80), alpha = 1f - burst*burst)
                    }
                }
            }
            if (burst < 1f) drawCircle(ice.copy(alpha=(1f-burst)*.8f),
                radius+reach*burst, c, style=ring)
        }
    }, contentAlignment=Alignment.Center) {
        Box(Modifier.size(72.dp).graphicsLayer {
            val pulse = sin(PI * wave.value).toFloat()
            scaleX = 1f + .09f*pulse
            scaleY = scaleX
            rotationZ = -5f*pulse
        }.then(if (animated) Modifier.combinedClickable(
            interactionSource=remember { MutableInteractionSource() }, indication=null,
            role=Role.Button, onClickLabel="Brincar com a mascote",
            onLongClickLabel="Fazer carinho", onLongClick={ react(true) }, onClick={ react(false) }
        ) else Modifier), contentAlignment=Alignment.Center) {
            AnimatedPersonalIcon(pending, reaction)
        }
    }
}
