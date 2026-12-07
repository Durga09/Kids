package app.aksharathota.kids.scene

import app.aksharathota.kids.gl.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private const val PIf = PI.toFloat()
private fun S() = sphere(22)

/** Animation rig shared by Sitara, Akash and Pikku. */
class Rig(
    val root: Node, val body: Node, val head: Node, val arms: List<Node>, val eyes: List<Node>,
    val ears: List<Node> = emptyList(), val trunk: Node? = null,
) {
    val elephant get() = trunk != null
    private var t = Math.random().toFloat() * 10; private var blinkAt = 1f + Math.random().toFloat() * 3
    private var jumpV = 0f; var jumpY = 0f; private set
    private var waveT = 0f; private var spinT = 0f
    var goal: FloatArray? = null; var placed = false

    fun jump(power: Float = 1f) { if (jumpY <= 0.001f) jumpV = 3.2f * power }
    fun wave() { waveT = 1.6f }
    fun spin() { spinT = 1f }

    fun update(dt: Float, beat: Float?) {
        t += dt
        if (jumpV != 0f || jumpY > 0f) { jumpY += jumpV * dt; jumpV -= 12f * dt; if (jumpY <= 0f) { jumpY = 0f; jumpV = 0f } }
        val dance = if (beat != null) abs(sin(beat * PIf)) * 0.12f else 0f
        body.pos[1] = jumpY + sin(t * 2.2f) * 0.025f + dance
        body.rot[2] = if (beat != null) sin(beat * PIf) * 0.08f else sin(t * 1.1f) * 0.02f
        if (spinT > 0) { spinT -= dt * 1.4f; body.rot[1] = (1 - max(0f, spinT)) * PIf * 2 } else body.rot[1] = 0f
        head.rot[2] = sin(t * 1.3f) * 0.06f; head.rot[0] = sin(t * 0.9f) * 0.04f
        blinkAt -= dt
        val closed = blinkAt < 0 && blinkAt > -0.12f
        if (blinkAt < -0.12f) blinkAt = 2f + Math.random().toFloat() * 3
        eyes.forEach { it.scl[1] = if (closed) 0.12f else 1f }
        if (arms.size == 2) {
            val l = arms[0]; val r = arms[1]
            when {
                waveT > 0 -> { waveT -= dt; r.rot[2] = 2.5f + sin(t * 14) * 0.35f }
                beat != null -> r.rot[2] = 0.6f + abs(sin(beat * PIf)) * 1.6f
                else -> r.rot[2] = 0.25f + sin(t * 1.7f) * 0.05f
            }
            l.rot[2] = if (beat != null) -0.6f - abs(cos(beat * PIf)) * 1.6f else if (jumpY > 0) -2.4f else -0.25f - sin(t * 1.7f) * 0.05f
            if (jumpY > 0 && waveT <= 0) r.rot[2] = 2.4f
        }
        if (trunk != null) {
            val flap = if (beat != null) sin(beat * PIf * 2) * 0.4f else sin(t * 3) * 0.15f
            ears[0].rot[1] = -0.5f - flap; ears[1].rot[1] = 0.5f + flap
            trunk.rot[0] = sin(t * 2) * 0.15f - if (jumpY > 0) 0.9f else 0f
            trunk.rot[2] = sin(t * 1.3f) * 0.12f
        }
    }
}

private class Look(val style: String, val skin: String, val hair: String, val top: String, val bottom: String, val shoe: String, val blush: String, val brow: String, val nose: String)

private fun face(head: Node, o: Look): List<Node> {
    val eyes = ArrayList<Node>()
    for (sx in listOf(-1f, 1f)) {
        val eye = group(pos = v(sx * 0.19f, 0.52, 0.47))
        eye.add(mesh(S(), "#2b1d2e", scl = v(0.105, 0.135, 0.07)))
        eye.add(mesh(S(), "#ffffff", pos = v(0.035, 0.05, 0.05), s = 0.035))
        eye.add(mesh(S(), "#ffffff", pos = v(-0.03, -0.04, 0.05), s = 0.016))
        head.add(eye); eyes.add(eye)
        head.add(mesh(S(), o.blush, pos = v(sx * 0.33f, 0.37, 0.43), scl = v(0.085, 0.055, 0.04)))
        head.add(mesh(capsule(0.02, 0.09), o.brow, pos = v(sx * 0.19f, 0.73, 0.5), rot = v(0, 0, PIf / 2 + sx * 0.25f)))
    }
    head.add(mesh(S(), o.nose, pos = v(0, 0.42, 0.55), scl = v(0.045, 0.035, 0.035)))
    head.add(mesh(torus(0.1, 0.024, PI, 16, 8), "#c2185b", pos = v(0, 0.33, 0.52), rot = v(0, 0, PIf)))
    return eyes
}

private fun makeChild(o: Look): Rig {
    val root = group(); val body = group(); root.add(body)
    for (sx in listOf(-1f, 1f)) {
        val leg = group(pos = v(sx * 0.15f, 0.55, 0))
        leg.add(mesh(capsule(0.11, 0.34), o.skin, pos = v(0, -0.24, 0)))
        leg.add(mesh(S(), o.shoe, pos = v(0, -0.48, 0.06), scl = v(0.15, 0.09, 0.21)))
        body.add(leg)
    }
    if (o.style == "girl") {
        body.add(mesh(lathe(0, 0.2, 0.52, 0.2, 0.5, 0.35, 0.36, 0.8, 0.27, 1.0, 0, 1.02, seg = 28), o.bottom))
        body.add(mesh(torus(0.5, 0.045, 2 * PI, 32, 8), "#ffcf3f", pos = v(0, 0.24, 0), rot = v(PIf / 2, 0, 0)))
        body.add(mesh(torus(0.43, 0.025, 2 * PI, 32, 8), "#ffcf3f", pos = v(0, 0.42, 0), rot = v(PIf / 2, 0, 0)))
        body.add(mesh(lathe(0, 0.9, 0.3, 0.92, 0.31, 1.1, 0.22, 1.3, 0, 1.32), o.top))
    } else {
        body.add(mesh(cylinder(0.33, 0.36, 0.26, 24), o.bottom, pos = v(0, 0.66, 0)))
        body.add(mesh(lathe(0, 0.72, 0.35, 0.74, 0.36, 0.95, 0.32, 1.18, 0.2, 1.3, 0, 1.32), o.top))
        body.add(mesh(extrude(starPoly(5, 1f, 0.45f), 0.4, "badge"), "#ffcf3f", pos = v(0.13, 1.08, 0.33), s = 0.08, rot = v(-0.2, 0.3, 0)))
    }
    val arms = ArrayList<Node>()
    for (sx in listOf(-1f, 1f)) {
        val arm = group(pos = v(sx * 0.33f, 1.2, 0), rot = v(0, 0, sx * 0.25f))
        arm.add(mesh(capsule(0.09, 0.32), o.top, pos = v(0, -0.18, 0)))
        arm.add(mesh(S(), o.skin, pos = v(0, -0.45, 0), s = 0.1))
        body.add(arm); arms.add(arm)
    }
    val head = group(pos = v(0, 1.32, 0))
    head.add(mesh(capsule(0.08, 0.06), o.skin, pos = v(0, 0.04, 0)))
    head.add(mesh(S(), o.skin, pos = v(0, 0.5, 0), scl = v(0.56, 0.53, 0.53)))
    for (sx in listOf(-1f, 1f)) head.add(mesh(S(), o.skin, pos = v(sx * 0.55f, 0.48, 0), scl = v(0.08, 0.11, 0.07)))
    head.add(mesh(S(), o.hair, pos = v(0, 0.6, -0.07), scl = v(0.59, 0.56, 0.56)))
    val eyes = face(head, o)
    if (o.style == "girl") {
        for (i in -2..2) head.add(mesh(S(), o.hair, pos = v(i * 0.13f, 0.9f - abs(i) * 0.04f, 0.38f - abs(i) * 0.05f), scl = v(0.15, 0.12, 0.1)))
        for (i in 0 until 5) head.add(mesh(S(), o.hair, pos = v(0, 0.45f - i * 0.2f, -0.55f - sin(i * 0.5f) * 0.05f), s = 0.13f - i * 0.012f))
        for (i in 0 until 6) head.add(mesh(S(), "#ffffff", pos = v(sin(i * 1.1f) * 0.14f, 0.55f - i * 0.12f, -0.6), s = 0.05))
        head.add(mesh(torus(0.07, 0.03, 2 * PI, 16, 8), "#ff4f9a", pos = v(0, -0.43, -0.53), rot = v(PIf / 2, 0, 0)))
        head.add(mesh(S(), "#e0245e", pos = v(0, 0.74, 0.52), s = 0.028))
    } else {
        val tufts = listOf(v(0, 1.05, 0.1, 0, -0.2), v(0.2, 1.0, 0.05, -0.5, -0.1), v(-0.2, 1.0, 0.05, 0.5, -0.1), v(0.1, 1.0, 0.3, -0.2, -0.7), v(-0.12, 0.98, 0.32, 0.3, -0.7), v(0, 0.95, -0.3, 0, 0.5))
        for (tf in tufts) head.add(mesh(cone(0.13, 0.26), o.hair, pos = v(tf[0], tf[1] - 0.05f, tf[2]), rot = v(tf[4], 0, tf[3])))
        for (i in -2..2) head.add(mesh(S(), o.hair, pos = v(i * 0.13f, 0.88f - abs(i) * 0.05f, 0.4f - abs(i) * 0.06f), scl = v(0.13, 0.08, 0.1)))
    }
    body.add(head)
    return Rig(root, body, head, arms, eyes)
}

fun makeSitara() = makeChild(Look("girl", "#c98a5e", "#2a1a14", "#9b6bff", "#ff4f9a", "#ffcf3f", "#ff8fa3", "#2a1a14", "#b97850"))
fun makeAkash() = makeChild(Look("boy", "#b87a50", "#3a2416", "#1fb5a5", "#2b4c9b", "#ff5a3c", "#ff8f8f", "#3a2416", "#a66a44"))

fun makePikku(): Rig {
    val root = group(); val body = group(); root.add(body)
    val C = "#8fc7ff"; val D = "#6fa9ea"; val P = "#ffb3c7"
    body.add(mesh(S(), C, pos = v(0, 0.62, -0.05), scl = v(0.55, 0.5, 0.6)))
    body.add(mesh(S(), "#d8ecff", pos = v(0, 0.55, 0.3), scl = v(0.38, 0.33, 0.28)))
    for ((x, z) in listOf(-0.3f to 0.25f, 0.3f to 0.25f, -0.3f to -0.3f, 0.3f to -0.3f)) {
        val leg = group(pos = v(x, 0.35, z))
        leg.add(mesh(cylinder(0.15, 0.17, 0.4, 16), C, pos = v(0, -0.15, 0)))
        leg.add(mesh(cylinder(0.175, 0.175, 0.06, 16), "#eef6ff", pos = v(0, -0.33, 0)))
        body.add(leg)
    }
    body.add(mesh(capsule(0.04, 0.12), D, pos = v(0, 0.6, -0.68), rot = v(-0.8, 0, 0)))
    body.add(mesh(torus(0.3, 0.05, 2 * PI, 24, 8), "#ff5d73", pos = v(0, 0.92, 0.25), rot = v(PIf / 2 - 0.35f, 0, 0)))
    body.add(mesh(S(), "#ffcf3f", pos = v(0, 0.75, 0.52), s = 0.09))
    val head = group(pos = v(0, 1.15, 0.3))
    head.add(mesh(S(), C, scl = v(0.47, 0.44, 0.44)))
    val ears = ArrayList<Node>()
    for (sx in listOf(-1f, 1f)) {
        val ear = group(pos = v(sx * 0.42f, 0.05, -0.05), rot = v(0, sx * 0.5f, 0))
        ear.add(mesh(S(), C, pos = v(sx * 0.22f, 0, 0), scl = v(0.32, 0.36, 0.07)))
        ear.add(mesh(S(), P, pos = v(sx * 0.22f, 0, 0.04), scl = v(0.22, 0.26, 0.05)))
        head.add(ear); ears.add(ear)
    }
    val eyes = ArrayList<Node>()
    for (sx in listOf(-1f, 1f)) {
        val eye = group(pos = v(sx * 0.17f, 0.08, 0.38))
        eye.add(mesh(S(), "#22223b", scl = v(0.075, 0.095, 0.05)))
        eye.add(mesh(S(), "#ffffff", pos = v(0.025, 0.035, 0.035), s = 0.025))
        head.add(eye); eyes.add(eye)
        head.add(mesh(S(), P, pos = v(sx * 0.27f, -0.08, 0.33), scl = v(0.07, 0.045, 0.03)))
    }
    val trunk = group(pos = v(0, -0.08, 0.38))
    val pts = (0..12).map { i -> val t = i / 12f; v(0, -t * 0.42f + max(0f, t - 0.7f) * 0.9f, 0.08f + t * 0.3f - max(0f, t - 0.75f) * 0.5f) }
    trunk.add(mesh(tube(pts, 0.085f, 12, "pikku-trunk"), C))
    head.add(trunk)
    head.add(mesh(torus(0.06, 0.018, PI, 12, 6), "#c2185b", pos = v(0.14, -0.19, 0.36), rot = v(0, 0.4, PIf)))
    body.add(head)
    return Rig(root, body, head, emptyList(), eyes, ears, trunk)
}
