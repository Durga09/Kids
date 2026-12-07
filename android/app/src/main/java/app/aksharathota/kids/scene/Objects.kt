package app.aksharathota.kids.scene

import app.aksharathota.kids.data.STROKES
import app.aksharathota.kids.gl.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private const val PIf = PI.toFloat()
private fun S() = sphere(22)
private fun leaf(pos: FloatArray, rot: FloatArray, c: String = "#43b649", s: Float = 1f) = mesh(S(), c, pos = pos, rot = rot, scl = v(0.22f * s, 0.05f * s, 0.11f * s))
private fun stem(pos: FloatArray, h: Number = 0.18, rot: FloatArray = v(0, 0, 0.2)) = mesh(cylinder(0.035, 0.045, h, 10), "#7a4a26", pos = pos, rot = rot)

/** Chunky 3D tube letter, built from the same strokes used for finger tracing. */
fun makeLetter(L: Char, color: String, radius: Float = 0.13f): Node {
    val g = group(name = "letter-$L")
    STROKES.getValue(L).forEachIndexed { i, st ->
        val pts = st.map { floatArrayOf(it[0] - 0.5f, it[1] - 0.5f, 0f) }
        g.add(mesh(tube(pts, radius, 14, "$L-$i-$radius"), color))
    }
    g.pick = Pick(0.75f)
    return g
}

fun makeStar(color: String = "#ffcf3f") = group().add(mesh(extrude(starPoly(5, 1f, 0.48f), 0.35, "star"), color))

private fun semi(r: Float): FloatArray {
    val p = arrayListOf(r, 0f)
    for (i in 0..16) { val a = PIf + (i / 16f) * PIf; p.add(cos(a) * r); p.add(-sin(a) * r) }
    return p.toFloatArray()
}

private val builders: Map<Char, () -> Node> = mapOf(
    'A' to {
        group().add(
            mesh(lathe(0, -0.52, 0.22, -0.56, 0.48, -0.4, 0.6, -0.05, 0.56, 0.28, 0.38, 0.47, 0.14, 0.42, 0, 0.34, seg = 28), "#ff3b3b"),
            stem(v(0.02, 0.45, 0)), leaf(v(0.2, 0.52, 0), v(0, 0.3, 0.5)),
            mesh(S(), "#ffffff", pos = v(-0.25, 0.18, 0.45), scl = v(0.08, 0.12, 0.05), alpha = 0.55),
        )
    },
    'B' to {
        group().add(
            mesh(S(), "#ffcf3f", s = 0.6, pattern = 2, color2 = "#ff4f5e", patFreq = 3),
            mesh(S(), "#2e9bff", pos = v(0, 0.585, 0), scl = v(0.15, 0.04, 0.15)),
        )
    },
    'C' to {
        val g = group().add(mesh(S(), "#8a5a2b", scl = v(0.55, 0.62, 0.55)))
        for ((x, z) in listOf(-0.12f to 0.05f, 0.12f to 0.05f, 0f to -0.13f)) g.add(mesh(S(), "#3e2512", pos = v(x, 0.59, z), scl = v(0.07, 0.04, 0.07)))
        val half = group(pos = v(0.62, -0.32, 0.25), rot = v(0.5, 0, -0.3))
        half.add(mesh(lathe(0, -0.2, 0.22, -0.18, 0.3, 0, 0.3, 0, 0.24, 0.0, 0, -0.12, seg = 20), "#8a5a2b"))
        half.add(mesh(cylinder(0.26, 0.26, 0.02, 20), "#ffffff"))
        g.add(half)
    },
    'D' to {
        group(rot = v(0.5, 0, 0.15)).add(
            mesh(cylinder(0.62, 0.62, 0.16, 32), "#fff1d6"),
            mesh(torus(0.62, 0.07, 2 * PI, 36, 10), "#c0392b", rot = v(PIf / 2, 0, 0), pos = v(0, 0.06, 0)),
            mesh(torus(0.62, 0.05, 2 * PI, 36, 10), "#ffcf3f", rot = v(PIf / 2, 0, 0), pos = v(0, -0.06, 0)),
            mesh(capsule(0.035, 0.8), "#8a5a2b", pos = v(0.3, 0.35, 0.2), rot = v(0.3, 0, -0.9)),
        )
    },
    'E' to {
        val g = group().add(mesh(lathe(0, -0.55, 0.3, -0.5, 0.45, -0.25, 0.45, 0.05, 0.36, 0.38, 0.18, 0.58, 0, 0.62, seg = 28), "#fff4e0"))
        for (i in 0 until 7) { val a = i * 2.1f; val y = -0.3f + (i % 4) * 0.2f; g.add(mesh(S(), "#e6c9a0", pos = v(cos(a) * 0.42f, y, sin(a) * 0.42f), s = 0.03)) }
        g
    },
    'F' to {
        group(rot = v(0, -0.3, 0)).add(
            mesh(S(), "#ff8a2a", scl = v(0.62, 0.42, 0.25)),
            mesh(S(), "#ffffff", pos = v(-0.15, 0, 0), scl = v(0.08, 0.4, 0.26)),
            mesh(extrude(v(0, 0, 0.45, 0.35, 0.38, 0, 0.45, -0.35), 0.06, "fishtail"), "#ff5a3c", pos = v(0.52, 0, 0)),
            mesh(extrude(v(0, 0, 0.3, 0.05, 0.2, 0.25), 0.05, "fin"), "#ff5a3c", pos = v(-0.05, 0.3, 0)),
            mesh(S(), "#ffffff", pos = v(-0.38, 0.1, 0.18), s = 0.09),
            mesh(S(), "#1d1d2b", pos = v(-0.41, 0.1, 0.24), s = 0.05),
            mesh(torus(0.05, 0.015, PI, 10, 6), "#c2185b", pos = v(-0.55, -0.08, 0.15), rot = v(0, -0.8, PIf)),
        )
    },
    'G' to {
        val g = group()
        listOf(3 to 0.3f, 4 to 0.1f, 3 to -0.1f, 2 to -0.3f, 1 to -0.48f).forEachIndexed { ri, (n, y) ->
            for (i in 0 until n) { val x = (i - (n - 1) / 2f) * 0.24f; g.add(mesh(S(), if (ri % 2 == 1) "#7d4bd6" else "#9a66f0", pos = v(x, y, (i % 2) * 0.12f - 0.05f), s = 0.15)) }
        }
        g.add(stem(v(0, 0.5, 0), 0.22, v(0, 0, 0)), leaf(v(0.22, 0.52, 0), v(0, 0, 0.3), "#3fa34d", 1.3f))
    },
    'H' to {
        val g = group(rot = v(0, -0.45, 0)).add(
            mesh(box(1, 0.7, 0.8), "#fff1d6", pos = v(0, -0.2, 0)),
            mesh(lathe(0.85, 0, 0, 0.55, seg = 4), "#e8433f", pos = v(0, 0.15, 0), rot = v(0, PIf / 4, 0)),
            mesh(box(0.24, 0.42, 0.04), "#8a5a2b", pos = v(0, -0.34, 0.41)),
            mesh(S(), "#ffcf3f", pos = v(0.07, -0.34, 0.44), s = 0.025),
            mesh(box(0.12, 0.3, 0.12), "#a0522d", pos = v(0.28, 0.45, -0.1)),
        )
        for (x in listOf(-0.32f, 0.32f)) g.add(mesh(box(0.2, 0.2, 0.04), "#7cc8ff", pos = v(x, -0.1, 0.41)))
        g
    },
    'I' to {
        group(pos = v(0, -0.1, 0)).add(
            mesh(lathe(0, -0.65, 0.3, 0.05, 0.3, 0.05, 0, 0.05), "#e2a25a", pattern = 3, color2 = "#c98540", patFreq = 30),
            mesh(S(), "#ff9ecb", pos = v(0, 0.2, 0), scl = v(0.34, 0.27, 0.34)),
            mesh(S(), "#8be0c2", pos = v(0, 0.48, 0), scl = v(0.28, 0.23, 0.28)),
            mesh(S(), "#e8233f", pos = v(0, 0.75, 0), s = 0.08),
            mesh(cylinder(0.01, 0.01, 0.15, 6), "#3e7b27", pos = v(0.04, 0.85, 0), rot = v(0, 0, -0.4)),
        )
    },
    'J' to {
        fun flower(x: Float, y: Float, s: Float, rz: Float): Node {
            val f = group(pos = v(x, y, 0), s = s, rot = v(0.3, 0, rz))
            for (i in 0 until 5) { val a = (i / 5f) * 2 * PIf; f.add(mesh(S(), "#ffffff", pos = v(cos(a) * 0.22f, sin(a) * 0.22f, 0), rot = v(0, 0, a), scl = v(0.24, 0.12, 0.05))) }
            return f.add(mesh(S(), "#ffd84d", scl = v(0.09, 0.09, 0.07), pos = v(0, 0, 0.04)))
        }
        group().add(
            flower(0f, 0.15f, 1.2f, 0f), flower(-0.45f, -0.3f, 0.7f, 0.5f),
            mesh(S(), "#ffffff", pos = v(0.4, -0.35, 0), scl = v(0.08, 0.15, 0.08)),
            mesh(tube(listOf(v(0, -0.1, -0.05), v(0.1, -0.6, -0.05), v(0.4, -0.5, -0.05)), 0.03f, 8, "jstem"), "#3fa34d"),
        )
    },
    'K' to {
        val g = group(rot = v(0, 0, 0.15)).add(
            mesh(extrude(v(0, 0.7, 0.45, 0.1, 0, -0.55, -0.45, 0.1), 0.05, "kite"), "#ff7a45"),
            mesh(extrude(v(0, 0.7, 0.45, 0.1, 0, 0.1), 0.06, "kite2"), "#ffcf3f"),
            mesh(extrude(v(0, -0.55, -0.45, 0.1, 0, 0.1), 0.06, "kite3"), "#2ec4b6"),
        )
        val tail = (0..10).map { i -> v(sin(i * 0.9f) * 0.12f, -0.55f - i * 0.07f, 0) }
        g.add(mesh(tube(tail, 0.015f, 6, "kitetail"), "#555555"))
        listOf(2, 5, 8).forEachIndexed { k, i -> g.add(mesh(S(), listOf("#ff4f9a", "#8e6cf0", "#3fb950")[k], pos = tail[i], scl = v(0.07, 0.04, 0.04))) }
        g
    },
    'L' to {
        group(pos = v(0, -0.2, 0)).add(
            mesh(lathe(0, -0.15, 0.3, -0.13, 0.5, 0.05, 0.55, 0.12, 0.5, 0.12, 0.3, 0.0, 0, 0.0, seg = 28), "#c8642e", pattern = 2, color2 = "#a84f22", patFreq = 12),
            mesh(lathe(0, 0, 0.11, 0.08, 0.1, 0.2, 0.05, 0.36, 0, 0.48, seg = 16), "#ffb21a", pos = v(0.3, 0.06, 0), emissive = 0.9, name = "flame"),
            mesh(lathe(0, 0.02, 0.06, 0.08, 0.04, 0.18, 0, 0.28, seg = 12), "#fff3b0", pos = v(0.3, 0.06, 0.02), emissive = 1),
            mesh(S(), "#ffd34d", pos = v(0.3, 0.3, 0), s = 0.32, alpha = 0.22, emissive = 1),
        )
    },
    'M' to {
        group(rot = v(0, 0, 0.35)).add(
            mesh(S(), "#ffb300", scl = v(0.45, 0.62, 0.42)),
            mesh(S(), "#ff7a1a", pos = v(0.08, -0.2, 0.06), scl = v(0.38, 0.4, 0.37)),
            stem(v(0, 0.62, 0)), leaf(v(-0.25, 0.68, 0), v(0, 0, -0.4), "#3fa34d", 1.5f),
        )
    },
    'N' to {
        val g = group(pos = v(0, -0.2, 0)).add(
            mesh(torus(0.48, 0.2, 2 * PI, 32, 12), "#a06a35", rot = v(PIf / 2, 0, 0), scl = v(1, 1, 0.8), pattern = 2, color2 = "#7d4f22", patFreq = 40),
            mesh(S(), "#8a5a2b", pos = v(0, -0.1, 0), scl = v(0.5, 0.12, 0.5)),
        )
        for ((x, z) in listOf(-0.15f to 0.05f, 0.15f to 0.08f, 0f to -0.13f)) g.add(mesh(lathe(0, -0.15, 0.12, -0.1, 0.13, 0.03, 0.07, 0.15, 0, 0.18, seg = 16), "#8fd8ff", pos = v(x, 0.07, z), rot = v(0.2, 0, x)))
        g
    },
    'O' to {
        val g = group().add(mesh(S(), "#ff8c1a", s = 0.58))
        for (i in 0 until 10) { val a = i * 2.4f; val y = sin(i * 1.7f) * 0.35f; val r = sqrt(0.58f * 0.58f - y * y); g.add(mesh(S(), "#f07a0a", pos = v(cos(a) * r, y, sin(a) * r), s = 0.02)) }
        g.add(stem(v(0, 0.6, 0), 0.12), leaf(v(0.2, 0.64, 0), v(0, 0, 0.3), "#3fa34d", 1.2f))
    },
    'P' to {
        val g = group(pos = v(0, -0.1, 0)).add(
            mesh(lathe(0, -0.5, 0.25, -0.5, 0.5, -0.25, 0.58, 0, 0.5, 0.25, 0.25, 0.4, 0.22, 0.48, 0.3, 0.55, 0.26, 0.58, 0.18, 0.5, 0, 0.45, seg = 28), "#c8642e"),
            mesh(torus(0.575, 0.025, 2 * PI, 36, 8), "#ffffff", rot = v(PIf / 2, 0, 0), pos = v(0, 0.03, 0)),
            mesh(torus(0.555, 0.02, 2 * PI, 36, 8), "#ffcf3f", rot = v(PIf / 2, 0, 0), pos = v(0, -0.12, 0)),
        )
        for (i in 0 until 8) { val a = (i / 8f) * 2 * PIf; g.add(mesh(S(), "#ffffff", pos = v(cos(a) * 0.57f, 0.15, sin(a) * 0.57f), s = 0.035)) }
        g
    },
    'Q' to {
        val g = group(rot = v(0.25, 0, 0)).add(mesh(cylinder(0.5, 0.48, 0.25, 32), "#ffc928", pos = v(0, -0.25, 0)))
        val gems = listOf("#e8233f", "#2e9bff", "#3fb950", "#e8233f", "#8e6cf0")
        for (i in 0 until 5) {
            val a = (i / 5f) * 2 * PIf + PIf / 2
            g.add(mesh(cone(0.13, 0.42), "#ffc928", pos = v(cos(a) * 0.43f, -0.13, sin(a) * 0.43f)))
            g.add(mesh(S(), gems[i], pos = v(cos(a) * 0.43f, 0.32, sin(a) * 0.43f), s = 0.07))
        }
        g.add(mesh(S(), "#e8233f", pos = v(0, -0.25, 0.5), scl = v(0.09, 0.09, 0.04)), mesh(torus(0.49, 0.03, 2 * PI, 36, 8), "#fff2a8", rot = v(PIf / 2, 0, 0), pos = v(0, -0.37, 0)))
    },
    'R' to {
        val g = group(pos = v(0, -0.35, 0))
        listOf("#ff4f5e", "#ff9f2e", "#ffd23f", "#4cc46a", "#2e9bff", "#5a4bd6", "#a65be8").forEachIndexed { i, c -> g.add(mesh(torus(0.78 - i * 0.075, 0.04, PI, 32, 8), c)) }
        for (x in listOf(-0.72f, 0.72f)) for (p in listOf(v(0, 0, 0.2), v(0.15, 0.04, 0.16), v(-0.15, 0.03, 0.15), v(0.05, 0.13, 0.15))) g.add(mesh(S(), "#ffffff", pos = v(x + p[0], p[1], 0), s = p[2]))
        g
    },
    'S' to {
        val rays = group(name = "spin")
        for (i in 0 until 12) { val a = (i / 12f) * 2 * PIf; rays.add(mesh(cone(0.1, 0.22, 8), if (i % 2 == 1) "#ff9f2e" else "#ffcf3f", pos = v(cos(a) * 0.5f, sin(a) * 0.5f, 0), rot = v(0, 0, a - PIf / 2), emissive = 0.5)) }
        val g = group().add(rays, mesh(S(), "#ffd23f", scl = v(0.46, 0.46, 0.38), emissive = 0.6))
        for (sx in listOf(-1f, 1f)) { g.add(mesh(S(), "#5a3a1a", pos = v(sx * 0.15f, 0.08, 0.36), scl = v(0.04, 0.06, 0.03))); g.add(mesh(S(), "#ff8a65", pos = v(sx * 0.26f, -0.06, 0.32), scl = v(0.06, 0.04, 0.02))) }
        g.add(mesh(torus(0.12, 0.022, PI, 12, 6), "#c2185b", pos = v(0, -0.05, 0.37), rot = v(0, 0, PIf)))
    },
    'T' to {
        val g = group(pos = v(0, -0.15, 0)).add(mesh(cylinder(0.11, 0.16, 0.7, 14), "#8a5a2b", pos = v(0, -0.3, 0)))
        for (p in listOf(v(0, 0.35, 0, 0.42), v(-0.3, 0.2, 0.05, 0.3), v(0.3, 0.22, 0, 0.32), v(0, 0.65, 0, 0.3), v(0.15, 0.25, 0.3, 0.25))) g.add(mesh(S(), "#3fb950", pos = v(p[0], p[1], p[2]), s = p[3]))
        for (p in listOf(v(-0.2, 0.4, 0.35), v(0.25, 0.5, 0.25), v(0.05, 0.15, 0.48), v(-0.4, 0.15, 0.2))) g.add(mesh(S(), "#ff4f5e", pos = p, s = 0.06))
        g
    },
    'U' to {
        group(rot = v(0, 0, 0.12)).add(
            mesh(lathe(0.7, 0, 0.6, 0.18, 0.4, 0.33, 0.15, 0.4, 0, 0.42), "#5a7dff", pos = v(0, 0.15, 0), pattern = 2, color2 = "#ffcf3f", patFreq = 4),
            mesh(S(), "#ff4f5e", pos = v(0, 0.6, 0), s = 0.05),
            mesh(cylinder(0.025, 0.025, 0.85, 8), "#555a6e", pos = v(0, -0.2, 0)),
            mesh(torus(0.1, 0.035, PI, 12, 8), "#ff4f5e", pos = v(-0.1, -0.62, 0), rot = v(0, 0, PIf)),
        )
    },
    'V' to {
        val g = group(rot = v(0, 0, -0.5), s = 0.95).add(
            mesh(S(), "#b06a2a", pos = v(0, -0.55, 0), scl = v(0.38, 0.36, 0.34)),
            mesh(cylinder(0.12, 0.14, 1.2, 14), "#8a4f1e", pos = v(0, 0.15, 0)),
            mesh(S(), "#b06a2a", pos = v(0, 0.45, -0.18), s = 0.2),
            mesh(lathe(0.1, 0, 0.07, 0.2, 0.03, 0.3, 0, 0.32, seg = 12), "#ffc928", pos = v(0, 0.75, 0), rot = v(-0.4, 0, 0)),
            mesh(torus(0.39, 0.02, 2 * PI, 32, 6), "#ffc928", pos = v(0, -0.55, 0), rot = v(PIf / 2, 0, 0)),
        )
        for (i in 0 until 6) g.add(mesh(box(0.08, 0.02, 0.06), "#ffe08a", pos = v(0, -0.2f + i * 0.13f, 0.13)))
        for (x in listOf(-0.04f, 0f, 0.04f)) g.add(mesh(cylinder(0.005, 0.005, 1.25, 4), "#fff4cc", pos = v(x, 0.05, 0.17)))
        g
    },
    'W' to {
        val slice = group(pos = v(0.35, -0.15, 0.35), rot = v(0, -0.4, 0)).add(
            mesh(extrude(semi(0.47f), 0.14, "wm-red"), "#ff4757"),
            mesh(extrude(semi(0.52f), 0.12, "wm-rind"), "#2f9e44"),
            mesh(extrude(semi(0.49f), 0.13, "wm-white"), "#eaffd6"),
        )
        for (p in listOf(v(-0.2, 0.12), v(0, 0.22), v(0.2, 0.12), v(-0.1, 0.32), v(0.1, 0.32))) slice.add(mesh(S(), "#1d1d2b", pos = v(p[0], p[1], 0.075), scl = v(0.025, 0.04, 0.01)))
        group().add(mesh(S(), "#2f9e44", pos = v(-0.2, -0.05, -0.15), scl = v(0.55, 0.45, 0.45), pattern = 2, color2 = "#1f6f2d", patFreq = 7), slice)
    },
    'X' to {
        val g = group(rot = v(0.55, 0, 0))
        for (z in listOf(-0.18f, 0.18f)) g.add(mesh(box(1.3, 0.06, 0.06), "#8a5a2b", pos = v(0, -0.05, z), rot = v(0, if (z > 0) 0.12 else -0.12, 0)))
        listOf("#ff4f5e", "#ff9f2e", "#ffd23f", "#4cc46a", "#2e9bff", "#8e6cf0").forEachIndexed { i, c ->
            val len = 0.62f - i * 0.055f
            g.add(mesh(box(0.15, 0.06, len), c, pos = v(-0.5f + i * 0.2f, 0.02, 0)))
            g.add(mesh(S(), "#dddddd", pos = v(-0.5f + i * 0.2f, 0.06, len / 2 - 0.06f), s = 0.02))
        }
        for ((x, rz) in listOf(0.2f to 0.5f, 0.45f to 0.2f)) g.add(group(pos = v(x, 0.35, 0.25), rot = v(0.4, rz, 0)).add(mesh(cylinder(0.02, 0.02, 0.6, 8), "#d9a066"), mesh(S(), "#ff4f9a", pos = v(0, 0.32, 0), s = 0.07)))
        g
    },
    'Y' to {
        val y = group(pos = v(0, -0.25, 0), name = "yo")
        for (z in listOf(-0.12f, 0.12f)) {
            y.add(mesh(cylinder(0.4, 0.4, 0.14, 32), "#ff5a5f", pos = v(0, 0, z), rot = v(PIf / 2, 0, 0)))
            y.add(mesh(torus(0.4, 0.05, 2 * PI, 32, 8), "#ffcf3f", pos = v(0, 0, z * 1.6f)))
            y.add(mesh(S(), "#ffffff", pos = v(0, 0, z * 1.7f), scl = v(0.12, 0.12, 0.03)))
        }
        y.add(mesh(cylinder(0.07, 0.07, 0.16, 12), "#555555", rot = v(PIf / 2, 0, 0)))
        group().add(y, mesh(cylinder(0.01, 0.01, 0.7, 6), "#444444", pos = v(0, 0.32, 0)), mesh(torus(0.06, 0.015, 2 * PI, 12, 6), "#444444", pos = v(0, 0.72, 0)))
    },
    'Z' to {
        val W = "#f7f7f7"; val K = "#24243a"
        val g = group(rot = v(0, -0.6, 0), s = 0.85, pos = v(0, -0.15, 0))
        g.add(mesh(capsule(0.32, 0.55), W, rot = v(0, 0, PIf / 2), pattern = 1, color2 = K, patFreq = 3, scl = v(1, 1, 0.9)))
        for ((x, z) in listOf(-0.35f to 0.15f, 0.35f to 0.15f, -0.35f to -0.15f, 0.35f to -0.15f)) {
            g.add(mesh(cylinder(0.08, 0.07, 0.6, 10), W, pos = v(x, -0.45, z), pattern = 3, color2 = K, patFreq = 40))
            g.add(mesh(cylinder(0.08, 0.08, 0.06, 10), K, pos = v(x, -0.76, z)))
        }
        g.add(mesh(cylinder(0.14, 0.2, 0.55, 12), W, pos = v(-0.55, 0.38, 0), rot = v(0, 0, 0.6), pattern = 3, color2 = K, patFreq = 35))
        val head = group(pos = v(-0.78, 0.68, 0), rot = v(0, 0, 0.3))
        head.add(mesh(capsule(0.17, 0.25), W, rot = v(0, 0, 1.2), pattern = 1, color2 = K, patFreq = 30))
        head.add(mesh(S(), "#4a4a5a", pos = v(-0.27, -0.12, 0), scl = v(0.14, 0.13, 0.14)))
        for (z in listOf(-0.12f, 0.12f)) { head.add(mesh(S(), K, pos = v(-0.02, 0.06, z * 1.2f), scl = v(0.05, 0.06, 0.03))); head.add(mesh(cone(0.06, 0.2, 10), W, pos = v(0.12, 0.18, z), rot = v(z, 0, -0.4))) }
        g.add(head)
        for (i in 0 until 6) g.add(mesh(box(0.06, 0.1, 0.05), K, pos = v(-0.35f - i * 0.08f, 0.45f + i * 0.08f, 0), rot = v(0, 0, 0.6)))
        g.add(mesh(tube(listOf(v(0.6, 0.1, 0), v(0.75, -0.05, 0), v(0.8, -0.3, 0)), 0.03f, 6, "ztail"), K), mesh(S(), K, pos = v(0.8, -0.36, 0), scl = v(0.06, 0.1, 0.06)))
    },
)

fun makeObject(L: Char): Node {
    val wrap = group(name = "obj-$L"); wrap.add(builders.getValue(L)()); wrap.pick = Pick(0.75f); return wrap
}

// ---------- scenery ----------

fun makeIsland(): Node {
    val g = group()
    g.add(mesh(sphere(40), "#7ed36a", pos = v(0, -6, -2), scl = v(9, 6, 7), spec = 0))
    g.add(mesh(sphere(30), "#5fbf5a", pos = v(-5, -3.2, -7), scl = v(5, 4, 3), spec = 0))
    g.add(mesh(sphere(30), "#68c75e", pos = v(5.5, -3.5, -8), scl = v(6, 4.4, 3), spec = 0))
    g.add(mesh(cylinder(1, 1, 0.02, 32), "#ffe6a8", pos = v(0, 0.005, 0.8), scl = v(1.6, 1, 1.0), spec = 0))
    val fc = listOf("#ff4f9a", "#ffcf3f", "#ffffff", "#8e6cf0", "#ff7a45")
    for (i in 0 until 14) {
        val a = i * 2.39f; val r = 2.2f + (i % 4) * 0.55f
        val f = group(pos = v(cos(a) * r, 0, sin(a) * r * 0.6f - 0.5f))
        f.add(mesh(cylinder(0.015, 0.015, 0.25, 6), "#3e8e3a", pos = v(0, 0.12, 0)))
        for (k in 0 until 5) { val b = (k / 5f) * 2 * PIf; f.add(mesh(sphere(10), fc[i % fc.size], pos = v(cos(b) * 0.07f, 0.27, sin(b) * 0.07f), s = 0.06)) }
        f.add(mesh(sphere(10), "#ffd23f", pos = v(0, 0.28, 0), s = 0.045))
        g.add(f)
    }
    for (p in listOf(v(-3.3, -3, 1.2), v(3.6, -3.4, 1.4), v(-1.8, -5, 1), v(2, -5.5, 1.1))) {
        val t = group(pos = v(p[0], 0, p[1]), s = p[2])
        t.add(mesh(cylinder(0.12, 0.18, 1.2, 10), "#8a5a2b", pos = v(0, 0.6, 0)))
        t.add(mesh(sphere(18), "#43b649", pos = v(0, 1.5, 0), scl = v(0.75, 0.7, 0.75)))
        t.add(mesh(sphere(18), "#4fc456", pos = v(0.3, 1.9, 0.1), s = 0.45))
        g.add(t)
    }
    return g
}

fun makeCloud(s: Float = 1f): Node {
    val g = group(s = s)
    for (p in listOf(v(0, 0, 0.5), v(0.5, -0.1, 0.38), v(-0.5, -0.1, 0.38), v(0.2, 0.25, 0.35), v(-0.25, 0.2, 0.3))) g.add(mesh(sphere(16), "#ffffff", pos = v(p[0], p[1], 0), scl = v(p[2], p[2] * 0.85f, p[2] * 0.8f)))
    return g
}

fun makeBlobShadow(r: Float = 0.5f) = mesh(cylinder(1, 1, 0.01, 24), "#1d3b1a", scl = v(r, 1, r * 0.8f), alpha = 0.18, pos = v(0, 0.01, 0), spec = 0)

@Suppress("unused") private fun unusedAbs() = abs(0f)
