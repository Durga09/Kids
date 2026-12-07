package app.aksharathota.kids.scene

import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import app.aksharathota.kids.data.LETTERS
import app.aksharathota.kids.gl.*
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Something placed on the stage that can bob, pop, wiggle, shake or fly. */
class Item(val node: Node, val base: FloatArray, var scale: Float, val born: Float, val bob: Float, val kind: String, val data: Any?) {
    var wiggle = 0f; var shake = 0f; var pop = 0f
    var vel: FloatArray? = null; var life = 0f
}

/** What the child tapped. Delivered on the main thread. */
sealed class Tap {
    data class Character(val who: String) : Tap()
    data class Thing(val item: Item) : Tap()
}

/**
 * The 3D stage. All scene changes run on the GL thread: call [post] from the UI.
 */
class Stage : GLSurfaceView.Renderer {
    private val r = ToonRenderer()
    private val root = group(); private val world = group(); private val layer = group()
    private val clouds = ArrayList<Node>()
    val sitara = makeSitara(); val akash = makeAkash(); val pikku = makePikku()
    private val chars = mapOf("sitara" to sitara, "akash" to akash, "pikku" to pikku)
    private val items = ArrayList<Item>()
    private val cam = floatArrayOf(0f, 2.4f, 9f); private val camT = floatArrayOf(0f, 1.8f, 0f)
    private val camGoal = floatArrayOf(0f, 2.4f, 9f); private val camTGoal = floatArrayOf(0f, 1.8f, 0f)
    private var t = 0f; private var last = 0L
    private val queue = ConcurrentLinkedQueue<Stage.() -> Unit>()
    private val main = Handler(Looper.getMainLooper())

    @Volatile var beat: Float? = null
    var onTap: ((Tap) -> Unit)? = null
    var letterItem: Item? = null; private set
    var objectItem: Item? = null; private set

    init {
        root.add(world, layer)
        world.add(makeIsland())
        for (c in listOf(v(-3, 5.5, -6, 1.3), v(2.8, 6.2, -7, 1.6), v(0.5, 7.2, -9, 1.2), v(-4.5, 3.8, -9, 1))) {
            val cl = makeCloud(c[3]); cl.pos.set3(c[0], c[1], c[2]); world.add(cl); clouds.add(cl)
        }
        for ((id, rig) in chars) {
            rig.root.add(makeBlobShadow(0.55f)); rig.root.tag = id
            rig.root.pick = if (id == "pikku") Pick(0.8f, v(0, 0.8, 0.2)) else Pick(0.9f, v(0, 1.2, 0))
            world.add(rig.root)
        }
    }

    fun post(block: Stage.() -> Unit) { queue.add(block) }

    fun tapAt(x: Float, y: Float) = post {
        val hit = r.pickAt(root, x, y) ?: return@post
        val tap = (hit.tag as? String)?.let { Tap.Character(it) } ?: (hit.tag as? Item)?.let { Tap.Thing(it) } ?: return@post
        main.post { onTap?.invoke(tap) }
    }

    // ---------------- GL callbacks ----------------
    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) { r.init(); last = System.nanoTime() }
    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) { r.resize(width, height) }
    override fun onDrawFrame(gl: GL10?) {
        while (true) { val job = queue.poll() ?: break; job() }
        val now = System.nanoTime(); val dt = min(0.05f, (now - last) / 1e9f); last = now
        update(dt); r.render(root)
    }

    // ---------------- layouts ----------------
    private fun place(layout: Map<String, FloatArray?>) {
        for ((id, rig) in chars) {
            val p = layout[id]; rig.root.visible = p != null; if (p == null) continue
            rig.goal = p
            if (!rig.placed) { rig.root.pos.set3(p[0], p[1], p[2]); rig.root.rot[1] = p[3]; rig.root.setScale(p[4]); rig.placed = true }
        }
    }
    private fun camera(pos: FloatArray, target: FloatArray) { pos.copyInto(camGoal); target.copyInto(camTGoal) }
    private fun clearLayer() { layer.clear(); items.clear(); letterItem = null; objectItem = null }
    private fun addItem(node: Node, pos: FloatArray, scale: Float = 1f, bob: Float = 0.08f, kind: String = "item", data: Any? = null): Item {
        node.pos.set3(pos[0], pos[1], pos[2]); node.setScale(0.001f)
        val it = Item(node, pos.copyOf(), scale, t, bob, kind, data); node.tag = it
        layer.add(node); items.add(it); return it
    }
    private val lessonCam = v(0, 2.6, 11.6) to v(0, -0.95, 0)
    private val lessonChars = mapOf("sitara" to v(-1.35, 0, 1.6, 0.45, 0.78), "akash" to v(1.35, 0, 1.6, -0.45, 0.78), "pikku" to v(0.55, 0, 2.6, -0.2, 0.6))
    private val sideChars = mapOf("sitara" to v(-1.5, 0, 1.4, 0.4, 0.7), "akash" to v(1.5, 0, 1.4, -0.4, 0.7), "pikku" to v(0, 0, 2.4, 0, 0.55))

    fun showHome() {
        clearLayer()
        place(mapOf("sitara" to v(-1.35, 0, 1.2, 0.35, 1), "akash" to v(1.35, 0, 1.2, -0.35, 1), "pikku" to v(0, 0, 2.2, 0, 0.9)))
        camera(v(0, 3.2, 8.8), v(0, 2.1, 0))
        listOf('A', 'B', 'C').forEachIndexed { i, L ->
            addItem(makeLetter(L, listOf("#ff5d5d", "#ffb700", "#2ec4b6")[i]), v((i - 1) * 1.3f, 4.1f + if (i == 1) 0.3f else 0f, -0.5), 0.95f, 0.15f, "letter", L)
        }
    }

    fun showLesson(i: Int) {
        clearLayer(); val d = LETTERS[i]
        place(lessonChars); camera(lessonCam.first, lessonCam.second)
        letterItem = addItem(makeLetter(d.L, d.color, 0.14f), v(-0.5, 3.55, 0.3), 1.6f, 0.1f, "letter", d.L)
        objectItem = addItem(makeObject(d.L), v(1.1, 2.75, 0.9), 0.95f, 0.08f, "object", d.L)
    }

    /** Three tappable choices (letters or objects), with an optional header letter above. */
    fun showChoices(nodes: List<Triple<Node, Float, Any?>>, header: Pair<Node, Float>? = null) {
        clearLayer()
        place(mapOf("sitara" to v(-1.25, 0, 1.0, 0.4, 0.75), "akash" to v(1.25, 0, 1.0, -0.4, 0.75), "pikku" to v(0, 0, 2.0, 0, 0.6)))
        camera(v(0, 3.2, 9.6), v(0, 2.0, 0))
        val y = if (header != null) 2.35f else 3.4f
        header?.let { addItem(it.first, v(0, 3.95, 0), it.second, 0.06f, "header") }
        val n = nodes.size
        nodes.forEachIndexed { k, (node, scale, data) -> addItem(node, v((k - (n - 1) / 2f) * 1.4f, y, 0.6), scale, 0.1f, "choice", data) }
    }

    fun showSingle(node: Node, scale: Float = 1.3f) {
        clearLayer(); place(sideChars); camera(lessonCam.first, lessonCam.second)
        objectItem = addItem(node, v(0, 2.5, 0.4), scale, 0.1f, "object")
    }

    fun showCharsOnly() { clearLayer(); place(sideChars); camera(lessonCam.first, lessonCam.second) }

    // ---------------- reactions ----------------
    fun cheer() { chars.values.forEachIndexed { i, c -> main.postDelayed({ post { c.jump(1f); if (c !== pikku) c.wave() } }, i * 120L) } }
    fun jump(who: String, wave: Boolean) { chars[who]?.let { it.jump(1f); if (wave) it.wave() } }
    fun pop(it: Item?) { it?.pop = 1f }
    fun wiggle(it: Item?) { it?.wiggle = 1f }
    fun shake(it: Item?) { it?.shake = 1f }
    fun starBurst(pos: FloatArray = v(0, 3, 0.8)) {
        val colors = listOf("#ffcf3f", "#ff9f2e", "#ff4f9a", "#2ec4b6")
        for (k in 0 until 7) {
            val it = addItem(makeStar(colors[k % 4]), pos, 0.22f, 0f, "burst")
            val a = (k / 7f) * 2 * PI.toFloat(); it.vel = v(cos(a) * 2.6f, 2.5f + sin(a) * 1.8f, 1.2); it.life = 1.2f
        }
    }
    fun burstAt(who: String) { chars[who]?.let { starBurst(v(it.root.pos[0], 1.6, it.root.pos[2])) } }

    // ---------------- per-frame ----------------
    private fun lerp(a: Float, b: Float, k: Float) = a + (b - a) * k

    private fun update(dt: Float) {
        t += dt
        val k = 1 - 0.02f.pow(dt)
        for (i in 0..2) { cam[i] = lerp(cam[i], camGoal[i], k); camT[i] = lerp(camT[i], camTGoal[i], k) }
        cam.copyInto(r.camera.pos); camT.copyInto(r.camera.target); r.fitFov()
        clouds.forEachIndexed { i, c -> c.pos[0] += dt * 0.12f * (if (i % 2 == 1) 1 else -1); if (c.pos[0] > 7) c.pos[0] = -7f; if (c.pos[0] < -7) c.pos[0] = 7f }
        val b = beat
        for (c in chars.values) {
            c.goal?.let { g ->
                c.root.pos[0] = lerp(c.root.pos[0], g[0], k); c.root.pos[2] = lerp(c.root.pos[2], g[2], k)
                c.root.rot[1] = lerp(c.root.rot[1], g[3], k); c.root.setScale(lerp(c.root.scl[0], g[4], k))
            }
            c.update(dt, b)
        }
        for (it in items.toList()) {
            val n = it.node; val age = t - it.born
            if (it.kind == "burst") {
                it.life -= dt; val vel = it.vel!!; vel[1] -= 6 * dt
                for (i in 0..2) n.pos[i] += vel[i] * dt
                n.rot[2] += dt * 6; n.setScale(max(0.001f, it.scale * min(1f, it.life * 2)))
                if (it.life <= 0) { layer.remove(n); items.remove(it) }
                continue
            }
            var s = it.scale * (1 - (1 - min(1f, age * 2.2f)).pow(3))
            if (it.pop > 0) { it.pop -= dt * 2; s *= 1 + sin((1 - it.pop) * PI.toFloat()) * 0.25f }
            if (b != null && it.kind == "letter") s *= 1 + abs(sin(b * PI.toFloat())) * 0.06f
            n.setScale(max(0.001f, s))
            n.pos[1] = it.base[1] + sin(t * 1.8f + it.base[0]) * it.bob
            n.pos[0] = it.base[0]
            n.rot[1] = sin(t * 0.9f + it.base[0]) * 0.35f
            if (it.wiggle > 0) { it.wiggle -= dt * 1.5f; n.rot[2] = sin(it.wiggle * 25) * 0.3f * it.wiggle; n.rot[1] += (1 - it.wiggle) * PI.toFloat() * 2 } else n.rot[2] = 0f
            if (it.shake > 0) { it.shake -= dt * 2.5f; n.pos[0] = it.base[0] + sin(it.shake * 40) * 0.12f * it.shake }
            n.walk { c ->
                when (c.name) {
                    "spin" -> c.rot[2] = t * 0.6f
                    "flame" -> { c.scl[0] = 1 + sin(t * 13) * 0.08f; c.scl[1] = 1 + sin(t * 9) * 0.12f }
                    "yo" -> c.pos[1] = -0.25f - abs(sin(t * 2)) * 0.2f
                }
            }
        }
    }
}
