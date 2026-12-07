package app.aksharathota.kids.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aksharathota.kids.data.Bi
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object FxTarget { var starCenter by mutableStateOf(Offset.Zero) }

val Confetti = listOf(Color(0xFFFF4F9A), Color(0xFFFFCF3F), Color(0xFF2EC4B6), Color(0xFF8E6CF0), Color(0xFFFF7A45), Color(0xFF3FB950), Color(0xFF5A7DFF))

private class Bit(var x: Float, var y: Float, var vx: Float, var vy: Float, val r: Float, val c: Color, var a: Float, val va: Float, val star: Boolean)

@Composable
fun ConfettiLayer(key: Int) {
    if (key == 0) return
    var frame by remember { mutableLongStateOf(0L) }
    val bits = remember(key) { ArrayList<Bit>() }
    val started = remember(key) { booleanArrayOf(false) }
    var endAt by remember(key) { mutableLongStateOf(0L) }
    val d = LocalDensity.current.density
    LaunchedEffect(key) {
        endAt = System.currentTimeMillis() + 2400
        while (System.currentTimeMillis() < endAt) withFrameNanos { frame = it }
        bits.clear(); frame = 0
    }
    Canvas(Modifier.fillMaxSize()) {
        @Suppress("UNUSED_EXPRESSION") frame
        if (!started[0] && size.width > 0) {
            started[0] = true
            repeat(140) {
                bits.add(Bit(size.width / 2 + (Random.nextFloat() - 0.5f) * size.width * 0.3f, size.height * 0.45f, (Random.nextFloat() - 0.5f) * 22 * d / 2, (-Random.nextFloat() * 22 - 8) * d / 2,
                    (5 + Random.nextFloat() * 7) * d, Confetti.random(), Random.nextFloat() * 6, (Random.nextFloat() - 0.5f) * 0.4f, Random.nextFloat() < 0.3f))
            }
        }
        val left = endAt - System.currentTimeMillis(); val alpha = (left / 500f).coerceIn(0f, 1f)
        for (p in bits) {
            p.vy += 0.7f * d / 2; p.vx *= 0.99f; p.x += p.vx; p.y += p.vy; p.a += p.va
            translate(p.x, p.y) {
                rotate(Math.toDegrees(p.a.toDouble()).toFloat(), Offset.Zero) {
                    if (p.star) drawPath(starPath(p.r), p.c.copy(alpha = alpha))
                    else drawRect(p.c.copy(alpha = alpha), Offset(-p.r / 2, -p.r / 3), Size(p.r, p.r * 0.66f))
                }
            }
        }
    }
}

fun starPath(r: Float, cx: Float = 0f, cy: Float = 0f) = Path().apply {
    for (i in 0 until 10) {
        val rr = if (i % 2 == 1) r * 0.45f else r; val an = -Math.PI / 2 + i / 10.0 * Math.PI * 2
        val x = cx + (cos(an) * rr).toFloat(); val y = cy + (sin(an) * rr).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

@Composable
fun PraiseLayer(p: Bi?, key: Int) {
    if (p == null || key == 0) return
    val s = remember(key) { Animatable(0f) }; val a = remember(key) { Animatable(1f) }
    LaunchedEffect(key) {
        s.animateTo(1.1f, tween(300)); s.animateTo(1f, tween(150))
        kotlinx.coroutines.delay(1300); a.animateTo(0f, tween(400))
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.graphicsLayer { scaleX = s.value; scaleY = s.value; alpha = a.value; translationY = -120f - (1 - a.value) * 80f }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(p.en, style = TextStyle(fontSize = 52.sp, fontWeight = FontWeight.Black, color = Color.White, shadow = Shadow(Color(0xFFFF4F9A), Offset(0f, 8f), 0f)))
            Text(p.te, style = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color(0xFFFFCF3F), shadow = Shadow(Color(0xFFB36B00), Offset(0f, 5f), 0f)))
        }
    }
}

/** A big star pops in the middle, then flies to the star counter. */
@Composable
fun FlyStarLayer(key: Int) {
    if (key == 0) return
    val t = remember(key) { Animatable(0f) }; val pop = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { pop.animateTo(1f, tween(500, easing = FastOutSlowInEasing)); kotlinx.coroutines.delay(300); t.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    if (t.value >= 1f) return
    Box(Modifier.fillMaxSize().onGloballyPositioned { }, contentAlignment = Alignment.Center) {
        val target = FxTarget.starCenter
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height / 2)
            val p = Offset(c.x + (target.x - c.x) * t.value, c.y + (target.y - c.y) * t.value)
            val r = 70.dp.toPx() * pop.value * (1 - 0.8f * t.value)
            rotate(-180f * (1 - pop.value), p) {
                drawPath(starPath(r, p.x, p.y), Color(0xFFE59A00))
                drawPath(starPath(r * 0.86f, p.x, p.y), Color(0xFFFFCF3F))
            }
        }
    }
}

@Composable
fun StarIcon(modifier: Modifier = Modifier.size(28.dp), on: Boolean = true) =
    Icon(Ic.Star, null, modifier, tint = if (on) Color(0xFFFFCF3F) else Color.White.copy(alpha = 0.55f))
