package app.aksharathota.kids.gl

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// ---------- small math helpers (column-major 4x4, same layout as OpenGL) ----------

fun v(vararg n: Number) = FloatArray(n.size) { n[it].toFloat() }

object V3 {
    fun sub(a: FloatArray, b: FloatArray) = floatArrayOf(a[0] - b[0], a[1] - b[1], a[2] - b[2])
    fun add(a: FloatArray, b: FloatArray) = floatArrayOf(a[0] + b[0], a[1] + b[1], a[2] + b[2])
    fun scale(a: FloatArray, s: Float) = floatArrayOf(a[0] * s, a[1] * s, a[2] * s)
    fun dot(a: FloatArray, b: FloatArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
    fun cross(a: FloatArray, b: FloatArray) = floatArrayOf(a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
    fun len(a: FloatArray) = sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2])
    fun norm(a: FloatArray): FloatArray { val l = len(a).let { if (it == 0f) 1f else it }; return floatArrayOf(a[0] / l, a[1] / l, a[2] / l) }
}

object M4 {
    fun ident() = FloatArray(16).also { it[0] = 1f; it[5] = 1f; it[10] = 1f; it[15] = 1f }

    fun mul(a: FloatArray, b: FloatArray, out: FloatArray) {
        android.opengl.Matrix.multiplyMM(out, 0, a, 0, b, 0)
    }

    fun compose(p: FloatArray, r: FloatArray, s: FloatArray, out: FloatArray): FloatArray {
        val a = cos(r[0]); val b = sin(r[0]); val c = cos(r[1]); val d = sin(r[1]); val e = cos(r[2]); val f = sin(r[2])
        val ae = a * e; val af = a * f; val be = b * e; val bf = b * f
        out[0] = c * e * s[0]; out[1] = (af + be * d) * s[0]; out[2] = (bf - ae * d) * s[0]; out[3] = 0f
        out[4] = -c * f * s[1]; out[5] = (ae - bf * d) * s[1]; out[6] = (be + af * d) * s[1]; out[7] = 0f
        out[8] = d * s[2]; out[9] = -b * c * s[2]; out[10] = a * c * s[2]; out[11] = 0f
        out[12] = p[0]; out[13] = p[1]; out[14] = p[2]; out[15] = 1f
        return out
    }

    class LookAt(val m: FloatArray, val x: FloatArray, val y: FloatArray, val z: FloatArray)

    fun lookAt(eye: FloatArray, t: FloatArray): LookAt {
        val z = V3.norm(V3.sub(eye, t)); val x = V3.norm(V3.cross(floatArrayOf(0f, 1f, 0f), z)); val y = V3.cross(z, x)
        val m = FloatArray(16)
        m[0] = x[0]; m[1] = y[0]; m[2] = z[0]
        m[4] = x[1]; m[5] = y[1]; m[6] = z[1]
        m[8] = x[2]; m[9] = y[2]; m[10] = z[2]
        m[12] = -V3.dot(x, eye); m[13] = -V3.dot(y, eye); m[14] = -V3.dot(z, eye); m[15] = 1f
        return LookAt(m, x, y, z)
    }

    /** Inverse-transpose of the upper 3x3, column-major. */
    fun normalMat(m: FloatArray, out: FloatArray = FloatArray(9)): FloatArray {
        val a = m[0]; val b = m[1]; val c = m[2]; val d = m[4]; val e = m[5]; val f = m[6]; val g = m[8]; val h = m[9]; val i = m[10]
        val A = e * i - f * h; val B = -(d * i - f * g); val C = d * h - e * g
        var det = a * A + b * B + c * C; if (abs(det) < 1e-9f) det = 1e-6f
        val k = 1f / det
        out[0] = A * k; out[1] = B * k; out[2] = C * k
        out[3] = -(b * i - c * h) * k; out[4] = (a * i - c * g) * k; out[5] = -(a * h - b * g) * k
        out[6] = (b * f - c * e) * k; out[7] = -(a * f - c * d) * k; out[8] = (a * e - b * d) * k
        return out
    }

    fun transformPoint(m: FloatArray, p: FloatArray) = floatArrayOf(
        m[0] * p[0] + m[4] * p[1] + m[8] * p[2] + m[12],
        m[1] * p[0] + m[5] * p[1] + m[9] * p[2] + m[13],
        m[2] * p[0] + m[6] * p[1] + m[10] * p[2] + m[14],
    )
}

// ---------- geometry ----------

class Geo(val pos: FloatArray, val nrm: FloatArray, val idx: IntArray) {
    // GL handles, filled lazily on the GL thread
    var vbo = 0; var nbo = 0; var ibo = 0; var glGen = -1
}

private val cache = HashMap<String, Geo>()
private fun cached(key: String, build: () -> Geo): Geo = synchronized(cache) { cache.getOrPut(key, build) }

private class GeoBuilder {
    val pos = ArrayList<Float>(); val nrm = ArrayList<Float>(); val idx = ArrayList<Int>()
    fun p(x: Float, y: Float, z: Float) { pos.add(x); pos.add(y); pos.add(z) }
    fun n(x: Float, y: Float, z: Float) { nrm.add(x); nrm.add(y); nrm.add(z) }
    val count get() = pos.size / 3
    fun build() = Geo(pos.toFloatArray(), nrm.toFloatArray(), idx.toIntArray())
}

/** Revolve an (r, y) profile — given as flat pairs, bottom to top — around the Y axis. */
fun lathe(ry: FloatArray, seg: Int = 24): Geo = cached("lathe$seg:" + ry.joinToString(",")) {
    val g = GeoBuilder(); val n = ry.size / 2
    fun r(i: Int) = ry[i.coerceIn(0, n - 1) * 2]
    fun y(i: Int) = ry[i.coerceIn(0, n - 1) * 2 + 1]
    fun same(i: Int, j: Int) = j in 0 until n && abs(r(i) - r(j)) < 1e-6f && abs(y(i) - y(j)) < 1e-6f
    for (i in 0 until n) {
        val (tr, ty) = when {
            same(i, i + 1) -> Pair(r(i) - r(i - 1), y(i) - y(i - 1))
            same(i, i - 1) -> Pair(r(i + 1) - r(i), y(i + 1) - y(i))
            else -> Pair(r(i + 1) - r(i - 1), y(i + 1) - y(i - 1))
        }
        var nr = ty; var ny = -tr; val l = hypot(nr, ny).let { if (it == 0f) 1f else it }; nr /= l; ny /= l
        for (s in 0..seg) {
            val a = (s.toFloat() / seg) * 2f * PI.toFloat(); val c = cos(a); val si = sin(a)
            g.p(r(i) * c, y(i), r(i) * si); g.n(nr * c, ny, nr * si)
        }
    }
    for (i in 0 until n - 1) {
        if (same(i, i + 1)) continue
        for (s in 0 until seg) {
            val a = i * (seg + 1) + s; val b = a + seg + 1
            g.idx.addAll(listOf(a, b, a + 1, b, b + 1, a + 1))
        }
    }
    g.build()
}

fun lathe(vararg ry: Number, seg: Int = 24) = lathe(FloatArray(ry.size) { ry[it].toFloat() }, seg)

fun sphere(seg: Int = 20): Geo {
    val rings = max(6, seg / 2); val p = FloatArray((rings + 1) * 2)
    for (i in 0..rings) { val t = (i.toFloat() / rings) * PI.toFloat(); p[i * 2] = sin(t); p[i * 2 + 1] = -cos(t) }
    return lathe(p, seg)
}

fun cylinder(rt: Number = 1, rb: Number = 1, h: Number = 1, seg: Int = 20): Geo {
    val t = rt.toFloat(); val b = rb.toFloat(); val hh = h.toFloat() / 2
    return lathe(floatArrayOf(0f, -hh, b, -hh, b, -hh, t, hh, t, hh, 0f, hh), seg)
}

fun capsule(r: Number = 0.5, len: Number = 1, seg: Int = 16): Geo {
    val rr = r.toFloat(); val l = len.toFloat(); val k = 6; val p = ArrayList<Float>()
    for (i in 0..k) { val t = (i.toFloat() / k) * PI.toFloat() / 2; p.add(sin(t) * rr); p.add(-l / 2 - cos(t) * rr) }
    for (i in 0..k) { val t = PI.toFloat() / 2 + (i.toFloat() / k) * PI.toFloat() / 2; p.add(sin(t) * rr); p.add(l / 2 - cos(t) * rr) }
    return lathe(p.toFloatArray(), seg)
}

fun cone(r: Number, h: Number, seg: Int = 12) = lathe(floatArrayOf(r.toFloat(), 0f, 0f, h.toFloat()), seg)

fun torus(R: Number = 1, r: Number = 0.25, arc: Number = 2 * PI, seg: Int = 32, tseg: Int = 12): Geo =
    cached("torus$R,$r,$arc,$seg,$tseg") {
        val g = GeoBuilder(); val RR = R.toFloat(); val rr = r.toFloat(); val ar = arc.toFloat()
        for (i in 0..seg) {
            val u = (i.toFloat() / seg) * ar; val cu = cos(u); val su = sin(u)
            for (j in 0..tseg) {
                val w = (j.toFloat() / tseg) * 2f * PI.toFloat(); val cv = cos(w); val sv = sin(w)
                g.p((RR + rr * cv) * cu, (RR + rr * cv) * su, rr * sv); g.n(cv * cu, cv * su, sv)
            }
        }
        for (i in 0 until seg) for (j in 0 until tseg) {
            val a = i * (tseg + 1) + j; val b = a + tseg + 1; g.idx.addAll(listOf(a, b, a + 1, b, b + 1, a + 1))
        }
        g.build()
    }

fun box(w: Number = 1, h: Number = 1, d: Number = 1): Geo = cached("box$w,$h,$d") {
    val x = w.toFloat() / 2; val y = h.toFloat() / 2; val z = d.toFloat() / 2; val g = GeoBuilder()
    val faces = listOf(
        floatArrayOf(1f, 0f, 0f) to listOf(floatArrayOf(x, -y, -z), floatArrayOf(x, y, -z), floatArrayOf(x, y, z), floatArrayOf(x, -y, z)),
        floatArrayOf(-1f, 0f, 0f) to listOf(floatArrayOf(-x, -y, z), floatArrayOf(-x, y, z), floatArrayOf(-x, y, -z), floatArrayOf(-x, -y, -z)),
        floatArrayOf(0f, 1f, 0f) to listOf(floatArrayOf(-x, y, -z), floatArrayOf(-x, y, z), floatArrayOf(x, y, z), floatArrayOf(x, y, -z)),
        floatArrayOf(0f, -1f, 0f) to listOf(floatArrayOf(-x, -y, z), floatArrayOf(-x, -y, -z), floatArrayOf(x, -y, -z), floatArrayOf(x, -y, z)),
        floatArrayOf(0f, 0f, 1f) to listOf(floatArrayOf(-x, -y, z), floatArrayOf(x, -y, z), floatArrayOf(x, y, z), floatArrayOf(-x, y, z)),
        floatArrayOf(0f, 0f, -1f) to listOf(floatArrayOf(x, -y, -z), floatArrayOf(-x, -y, -z), floatArrayOf(-x, y, -z), floatArrayOf(x, y, -z)),
    )
    faces.forEachIndexed { f, (n, vs) ->
        vs.forEach { g.p(it[0], it[1], it[2]); g.n(n[0], n[1], n[2]) }
        val o = f * 4; g.idx.addAll(listOf(o, o + 1, o + 2, o, o + 2, o + 3))
    }
    g.build()
}

/** Extrude a star-shaped 2D polygon (flat x,y pairs) along Z. */
fun extrude(poly: FloatArray, depth: Number = 0.2, key: String? = null): Geo {
    val build = {
        val g = GeoBuilder(); val n = poly.size / 2; val z = depth.toFloat() / 2
        var cx = 0f; var cy = 0f; for (i in 0 until n) { cx += poly[i * 2]; cy += poly[i * 2 + 1] }; cx /= n; cy /= n
        for ((sz, nz) in listOf(z to 1f, -z to -1f)) {
            val o = g.count; g.p(cx, cy, sz); g.n(0f, 0f, nz)
            for (i in 0 until n) { g.p(poly[i * 2], poly[i * 2 + 1], sz); g.n(0f, 0f, nz) }
            for (i in 0 until n) g.idx.addAll(listOf(o, o + 1 + i, o + 1 + (i + 1) % n))
        }
        for (i in 0 until n) {
            val ax = poly[i * 2]; val ay = poly[i * 2 + 1]; val j = (i + 1) % n; val bx = poly[j * 2]; val by = poly[j * 2 + 1]
            val dx = bx - ax; val dy = by - ay; val l = hypot(dx, dy).let { if (it == 0f) 1f else it }
            val nx = dy / l; val ny = -dx / l; val o = g.count
            g.p(ax, ay, z); g.p(bx, by, z); g.p(bx, by, -z); g.p(ax, ay, -z)
            repeat(4) { g.n(nx, ny, 0f) }
            g.idx.addAll(listOf(o, o + 1, o + 2, o, o + 2, o + 3))
        }
        g.build()
    }
    return if (key != null) cached("ext$key", build) else build()
}

fun starPoly(points: Int = 5, outer: Float = 1f, inner: Float = 0.45f): FloatArray {
    val p = FloatArray(points * 4)
    for (i in 0 until points * 2) {
        val a = PI.toFloat() / 2 + (i.toFloat() / (points * 2)) * 2f * PI.toFloat(); val r = if (i % 2 == 1) inner else outer
        p[i * 2] = cos(a) * r; p[i * 2 + 1] = sin(a) * r
    }
    return p
}

/** Merge geometries, each with an optional transform. */
fun merge(parts: List<Pair<Geo, FloatArray?>>): Geo {
    val g = GeoBuilder(); val nm = FloatArray(9)
    for ((geo, m) in parts) {
        val o = g.count
        if (m != null) M4.normalMat(m, nm)
        var i = 0
        while (i < geo.pos.size) {
            val p = floatArrayOf(geo.pos[i], geo.pos[i + 1], geo.pos[i + 2]); val n = floatArrayOf(geo.nrm[i], geo.nrm[i + 1], geo.nrm[i + 2])
            if (m != null) {
                val tp = M4.transformPoint(m, p); g.p(tp[0], tp[1], tp[2])
                val tn = V3.norm(floatArrayOf(nm[0] * n[0] + nm[3] * n[1] + nm[6] * n[2], nm[1] * n[0] + nm[4] * n[1] + nm[7] * n[2], nm[2] * n[0] + nm[5] * n[1] + nm[8] * n[2]))
                g.n(tn[0], tn[1], tn[2])
            } else { g.p(p[0], p[1], p[2]); g.n(n[0], n[1], n[2]) }
            i += 3
        }
        for (k in geo.idx) g.idx.add(k + o)
    }
    return g.build()
}

/** Round tube through 3D points with ball joints at corners and ends. */
fun tube(input: List<FloatArray>, r: Float = 0.1f, seg: Int = 12, key: String? = null): Geo {
    val build = {
        val points = input.filterIndexed { i, p -> i == 0 || V3.len(V3.sub(p, input[i - 1])) > 1e-4f }
        val g = GeoBuilder(); val n = points.size
        var prevN: FloatArray? = null
        for (i in 0 until n) {
            val a = points[max(0, i - 1)]; val b = points[min(n - 1, i + 1)]
            val t = V3.norm(V3.sub(b, a))
            var nn = if (prevN != null) V3.norm(V3.sub(prevN, V3.scale(t, V3.dot(prevN, t))))
            else V3.norm(V3.cross(t, if (abs(t[2]) < 0.9f) floatArrayOf(0f, 0f, 1f) else floatArrayOf(1f, 0f, 0f)))
            if (nn[0].isNaN() || V3.len(nn) < 0.5f) nn = V3.norm(V3.cross(t, floatArrayOf(0f, 0f, 1f)))
            prevN = nn; val bn = V3.cross(t, nn)
            for (s in 0..seg) {
                val ang = (s.toFloat() / seg) * 2f * PI.toFloat(); val c = cos(ang); val si = sin(ang)
                val d = floatArrayOf(nn[0] * c + bn[0] * si, nn[1] * c + bn[1] * si, nn[2] * c + bn[2] * si)
                g.p(points[i][0] + d[0] * r, points[i][1] + d[1] * r, points[i][2] + d[2] * r); g.n(d[0], d[1], d[2])
            }
        }
        for (i in 0 until n - 1) for (s in 0 until seg) {
            val a = i * (seg + 1) + s; val b = a + seg + 1; g.idx.addAll(listOf(a, b, a + 1, b, b + 1, a + 1))
        }
        val parts = arrayListOf<Pair<Geo, FloatArray?>>(g.build() to null); val sp = sphere(14)
        for (i in 0 until n) {
            var joint = i == 0 || i == n - 1
            if (!joint) {
                val d1 = V3.norm(V3.sub(points[i], points[i - 1])); val d2 = V3.norm(V3.sub(points[i + 1], points[i]))
                joint = V3.dot(d1, d2) < 0.94f
            }
            if (joint) parts.add(sp to M4.compose(points[i], FloatArray(3), floatArrayOf(r, r, r), FloatArray(16)))
        }
        merge(parts)
    }
    return if (key != null) cached("tube$key", build) else build()
}
