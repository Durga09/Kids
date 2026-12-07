package app.aksharathota.kids.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Original app icons, drawn from simple path data (24×24). */
object Ic {
    private class P(val d: String, val stroke: Float = 0f)

    private fun icon(name: String, vararg paths: P): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        for (p in paths) {
            if (p.stroke > 0f) b.addPath(addPathNodes(p.d), stroke = SolidColor(Color.Black), strokeLineWidth = p.stroke, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            else b.addPath(addPathNodes(p.d), fill = SolidColor(Color.Black))
        }
        return b.build()
    }

    val Play = icon("play", P("M8 5.5v13l11-6.5z"))
    val Pause = icon("pause", P("M7 5h3a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1h-3a1 1 0 0 1-1-1v-12a1 1 0 0 1 1-1z M14 5h3a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1h-3a1 1 0 0 1-1-1v-12a1 1 0 0 1 1-1z"))
    val Replay = icon("replay", P("M12 5V2L7 6l5 4V7a5 5 0 1 1-5 5H5a7 7 0 1 0 7-7z"))
    val Speaker = icon("speaker", P("M4 9h4l5-4v14l-5-4H4z"), P("M16 8.5a5 5 0 0 1 0 7M18.5 6a8.5 8.5 0 0 1 0 12", 2f))
    val Sing = icon("sing", P("M5 8a4 4 0 1 0 8 0a4 4 0 1 0-8 0z"), P("M3 20c0-4 3-6 6-6s6 2 6 6z"), P("M17 4.5q2.5 2.5 0 5M19.5 2.5q4.5 4.5 0 9", 1.8f))
    val Back = icon("back", P("M15 4l-8 8 8 8", 3.2f))
    val Next = icon("next", P("M9 4l8 8-8 8", 3.2f))
    val Home = icon("home", P("M3 11.5L12 4l9 7.5V20a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z"))
    val Close = icon("close", P("M6 6l12 12M18 6L6 18", 3.2f))
    val Grid = icon("grid", P("M5 3h4a2 2 0 0 1 2 2v4a2 2 0 0 1-2 2h-4a2 2 0 0 1-2-2v-4a2 2 0 0 1 2-2z M15 3h4a2 2 0 0 1 2 2v4a2 2 0 0 1-2 2h-4a2 2 0 0 1-2-2v-4a2 2 0 0 1 2-2z M5 13h4a2 2 0 0 1 2 2v4a2 2 0 0 1-2 2h-4a2 2 0 0 1-2-2v-4a2 2 0 0 1 2-2z M15 13h4a2 2 0 0 1 2 2v4a2 2 0 0 1-2 2h-4a2 2 0 0 1-2-2v-4a2 2 0 0 1 2-2z"))
    val Gear = icon("gear", P("M18.4 13a7.5 7.5 0 0 0 0-2l2.1-1.6-2-3.4-2.5 1a7 7 0 0 0-1.7-1L14 3.3h-4l-.4 2.7a7 7 0 0 0-1.7 1l-2.5-1-2 3.4L5.6 11a7.5 7.5 0 0 0 0 2l-2.1 1.6 2 3.4 2.5-1a7 7 0 0 0 1.7 1l.4 2.7h4l.4-2.7a7 7 0 0 0 1.7-1l2.5 1 2-3.4zM12 15.5a3.5 3.5 0 1 1 0-7 3.5 3.5 0 0 1 0 7z"))
    val Hand = icon("hand", P("M10 2.5a1.5 1.5 0 0 1 3 0V10h.5V4a1.5 1.5 0 0 1 3 0v6h.5V5.5a1.5 1.5 0 0 1 3 0V15a7 7 0 0 1-7 7h-1a6 6 0 0 1-5-2.7L3.6 14a1.6 1.6 0 0 1 2.5-2L8.5 14V4z"))
    val Mic = icon("mic", P("M12 2.5a3.5 3.5 0 0 1 3.5 3.5v5a3.5 3.5 0 0 1-7 0v-5a3.5 3.5 0 0 1 3.5-3.5z"), P("M5 11a7 7 0 0 0 14 0M12 18v3.5M8.5 21.5h7", 2.2f))
    val Ear = icon("ear", P("M7 9a5.5 5.5 0 0 1 11 0c0 3-2.5 4-3.2 6-.6 1.8-1.4 4.5-4 4.5A3 3 0 0 1 8 17", 2.4f), P("M10.5 9.5a2 2 0 1 1 3.5 1.3", 2.2f))
    val Puzzle = icon("puzzle", P("M10 3a2 2 0 0 1 2 2v1h4a1 1 0 0 1 1 1v4h1a2 2 0 1 1 0 4h-1v4a1 1 0 0 1-1 1h-4v-1a2 2 0 1 0-4 0v1H4a1 1 0 0 1-1-1v-4h1a2 2 0 1 0 0-4H3V7a1 1 0 0 1 1-1h4V5a2 2 0 0 1 2-2z"))
    val Pencil = icon("pencil", P("M15.5 3.5l5 5L9 20H4v-5z"))
    val Star = icon("star", P("M12 2.3l2.9 6 6.6.8-4.9 4.6 1.3 6.5L12 17l-5.9 3.2 1.3-6.5L2.5 9.1l6.6-.8z"))
}
