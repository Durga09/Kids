package app.aksharathota.kids.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import app.aksharathota.kids.data.STROKES
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private class Checkpoint(val x: Float, val y: Float) { var hit = false }

/** Finger tracing over the same stroke paths used to build the 3D letters. */
@Composable
fun TraceCanvas(L: Char, color: Color, resetKey: Int, onTone: (Int) -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val strokes = STROKES.getValue(L)
    val state = remember(L, resetKey) { TraceState() }
    var redraw by remember { mutableIntStateOf(0) }
    val hint by rememberInfiniteTransition(label = "hint").animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "hintT")

    Canvas(
        modifier.fillMaxSize().pointerInput(L, resetKey) {
            awaitEachGesture {
                val down = awaitFirstDown()
                if (state.done) return@awaitEachGesture
                state.touched = true
                val line = ArrayList<Offset>(); state.painted.add(line)
                fun move(p: Offset) {
                    line.add(p)
                    var newHit = false
                    for (c in state.checkpoints) if (!c.hit && hypot(c.x - p.x, c.y - p.y) < state.size * 0.09f) { c.hit = true; newHit = true }
                    if (newHit && System.currentTimeMillis() - state.lastNote > 90) { state.lastNote = System.currentTimeMillis(); onTone(72 + (state.progress() * 12).roundToInt()) }
                    if (!state.done && state.progress() >= 0.85f) { state.done = true; state.checkpoints.forEach { it.hit = true }; onDone() }
                    redraw++
                }
                move(down.position); down.consume()
                while (true) {
                    val ev = awaitPointerEvent(); val ch = ev.changes.firstOrNull() ?: break
                    if (!ch.pressed) break
                    move(ch.position); ch.consume()
                }
            }
        }
    ) {
        state.layout(this.size, strokes)
        @Suppress("UNUSED_EXPRESSION") redraw
        val sz = state.size
        fun pathOf(st: List<FloatArray>) = Path().apply { st.forEachIndexed { i, p -> val o = state.map(p); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
        val round = { w: Float, fx: PathEffect? -> Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = fx) }
        strokes.forEach { drawPath(pathOf(it), Color.White.copy(alpha = 0.92f), style = round(sz * 0.17f, null)) }
        strokes.forEach { drawPath(pathOf(it), Color(0x2E7878A0), style = round(sz * 0.13f, null)) }
        strokes.forEach { drawPath(pathOf(it), Color(0x8C5A5A8C), style = round(sz * 0.012f, PathEffect.dashPathEffect(floatArrayOf(sz * 0.02f, sz * 0.035f)))) }
        for (line in state.painted) if (line.size > 0) {
            val p = Path().apply { moveTo(line[0].x, line[0].y); for (o in line) lineTo(o.x, o.y) }
            drawPath(p, color, style = round(sz * 0.12f, null))
        }
        strokes.forEachIndexed { i, st ->
            val o = state.map(st[0])
            drawCircle(Color(0xFFFF4F9A), sz * 0.045f, o)
            drawNumber(i + 1, o, sz * 0.05f)
        }
        if (!state.touched) {
            val st = strokes[0]; val segs = st.size - 1; val f = hint * segs; val i = min(segs - 1, f.toInt()); val u = f - i
            val a = state.map(st[i]); val b = state.map(st[i + 1])
            drawCircle(Color(0xF2FFCF3F), sz * 0.04f, Offset(a.x + (b.x - a.x) * u, a.y + (b.y - a.y) * u))
        }
        val barY = state.oy + sz + 12f
        drawRoundRect(Color.White.copy(alpha = 0.7f), Offset(state.ox, barY), Size(sz, 16f), CornerRadius(8f))
        drawRoundRect(Color(0xFF3FB950), Offset(state.ox, barY), Size(max(16f, sz * min(1f, state.progress() / 0.85f)), 16f), CornerRadius(8f))
    }
}

private fun DrawScope.drawNumber(n: Int, at: Offset, px: Float) {
    val paint = android.graphics.Paint().apply { color = android.graphics.Color.WHITE; textSize = px; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true }
    drawContext.canvas.nativeCanvas.drawText(n.toString(), at.x, at.y + px * 0.36f, paint)
}

private class TraceState {
    val painted = ArrayList<ArrayList<Offset>>()
    var checkpoints = listOf<Checkpoint>()
    var size = 1f; var ox = 0f; var oy = 0f; var touched = false; var done = false; var lastNote = 0L
    private var laidOut: Size? = null

    fun map(p: FloatArray) = Offset(ox + (0.1f + p[0] * 0.8f) * size, oy + (0.9f - p[1] * 0.8f) * size)
    fun progress() = if (checkpoints.isEmpty()) 0f else checkpoints.count { it.hit }.toFloat() / checkpoints.size

    fun layout(s: Size, strokes: List<List<FloatArray>>) {
        if (laidOut == s) return
        laidOut = s; size = min(s.width * 0.8f, s.height * 0.8f); ox = (s.width - size) / 2; oy = (s.height - size) / 2 - 10f
        val cps = ArrayList<Checkpoint>()
        for (st in strokes) for (i in 0 until st.size - 1) {
            val a = map(st[i]); val b = map(st[i + 1]); val len = hypot(b.x - a.x, b.y - a.y)
            val n = max(1, (len / (size * 0.06f)).roundToInt())
            for (k in 0..n) cps.add(Checkpoint(a.x + (b.x - a.x) * k / n, a.y + (b.y - a.y) * k / n))
        }
        checkpoints = cps; painted.clear()
    }
}
