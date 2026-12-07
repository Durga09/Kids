package app.aksharathota.kids.gl

import android.opengl.GLES20
import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.atan
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.tan

fun hexColor(c: String): FloatArray {
    val n = c.removePrefix("#").toLong(16)
    return floatArrayOf(((n shr 16) and 255) / 255f, ((n shr 8) and 255) / 255f, (n and 255) / 255f)
}

class Pick(val radius: Float, val center: FloatArray = FloatArray(3))

/** Scene-graph node. Only touched on the GL thread. */
class Node(var geo: Geo? = null, color: String = "#ffffff") {
    var color = hexColor(color); var color2 = FloatArray(3)
    val pos = FloatArray(3); val rot = FloatArray(3); val scl = floatArrayOf(1f, 1f, 1f)
    var alpha = 1f; var emissive = 0f; var pattern = 0f; var patFreq = 9f; var spec = 1f
    var visible = true; var name = ""
    val children = ArrayList<Node>(); var parent: Node? = null
    val world = M4.ident(); val local = M4.ident()
    var pick: Pick? = null
    var tag: Any? = null

    fun add(vararg nodes: Node?): Node { for (n in nodes) if (n != null) { n.parent = this; children.add(n) }; return this }
    fun remove(n: Node) { children.remove(n); n.parent = null }
    fun clear() { children.forEach { it.parent = null }; children.clear() }
    fun walk(fn: (Node) -> Unit) { fn(this); for (c in children.toList()) c.walk(fn) }
    fun setScale(s: Float) { scl[0] = s; scl[1] = s; scl[2] = s }
}

fun FloatArray.set3(a: Float, b: Float, c: Float) { this[0] = a; this[1] = b; this[2] = c }

fun mesh(
    geo: Geo?, color: String = "#ffffff", pos: FloatArray? = null, rot: FloatArray? = null, scl: FloatArray? = null, s: Number? = null,
    alpha: Number = 1, emissive: Number = 0, pattern: Int = 0, color2: String? = null, patFreq: Number = 9, spec: Number = 1, name: String = "",
): Node {
    val n = Node(geo, color)
    pos?.copyInto(n.pos); rot?.copyInto(n.rot); scl?.copyInto(n.scl); s?.let { n.setScale(it.toFloat()) }
    n.alpha = alpha.toFloat(); n.emissive = emissive.toFloat(); n.pattern = pattern.toFloat(); n.patFreq = patFreq.toFloat(); n.spec = spec.toFloat()
    color2?.let { n.color2 = hexColor(it) }; n.name = name
    return n
}

fun group(pos: FloatArray? = null, rot: FloatArray? = null, scl: FloatArray? = null, s: Number? = null, name: String = "") =
    mesh(null, pos = pos, rot = rot, scl = scl, s = s, name = name)

private const val VS = """
attribute vec3 aPos; attribute vec3 aNrm;
uniform mat4 uModel; uniform mat4 uVP; uniform mat3 uNM;
varying vec3 vN; varying vec3 vW; varying vec3 vL;
void main(){ vec4 w = uModel * vec4(aPos,1.0); vW = w.xyz; vL = aPos; vN = normalize(uNM * aNrm); gl_Position = uVP * w; }"""

private const val FS = """
precision mediump float;
varying vec3 vN; varying vec3 vW; varying vec3 vL;
uniform vec3 uColor; uniform vec3 uColor2; uniform float uAlpha; uniform float uEmis; uniform float uPat; uniform float uFreq; uniform float uSpec;
uniform vec3 uEye; uniform vec3 uLight;
void main(){
  vec3 n = normalize(vN);
  vec3 base = uColor;
  if (uPat > 0.5 && uPat < 1.5) { if (sin(vL.x * uFreq) > 0.25) base = uColor2; }
  else if (uPat > 1.5 && uPat < 2.5) { if (sin(atan(vL.z, vL.x) * uFreq) > 0.2) base = uColor2; }
  else if (uPat > 2.5) { if (sin(vL.y * uFreq) > 0.3) base = uColor2; }
  vec3 l = normalize(uLight);
  float d = dot(n, l);
  float band = d > 0.5 ? 1.0 : (d > 0.0 ? 0.82 : 0.66);
  vec3 v = normalize(uEye - vW);
  float rim = pow(1.0 - max(dot(n, v), 0.0), 3.0);
  float hemi = 0.5 + 0.5 * n.y;
  vec3 col = base * (band * 0.86 + 0.14 * hemi);
  col += rim * 0.22 * vec3(1.0, 0.97, 0.9);
  float s = pow(max(dot(n, normalize(l + v)), 0.0), 50.0);
  col += step(0.55, s) * 0.22 * uSpec;
  col = mix(col, base * 1.12 + 0.05, uEmis);
  gl_FragColor = vec4(col, uAlpha);
}"""

private const val SKY_VS = """
attribute vec2 aPos; varying vec2 vUv;
void main(){ vUv = aPos * 0.5 + 0.5; gl_Position = vec4(aPos, 0.999, 1.0); }"""

private const val SKY_FS = """
precision mediump float; varying vec2 vUv; uniform float uAspect;
void main(){
  float y = 1.0 - vUv.y;
  vec3 c1 = vec3(0.36, 0.757, 1.0), c2 = vec3(0.624, 0.863, 1.0), c3 = vec3(0.851, 0.961, 1.0), c4 = vec3(0.749, 0.941, 0.69);
  vec3 c = y < 0.45 ? mix(c1, c2, y / 0.45) : (y < 0.7 ? mix(c2, c3, (y - 0.45) / 0.25) : mix(c3, c4, (y - 0.7) / 0.3));
  vec2 p = vec2((vUv.x - 1.0) * uAspect, vUv.y - 1.0);
  c = mix(c, vec3(1.0, 0.97, 0.77), smoothstep(0.75, 0.0, length(p)) * 0.7);
  gl_FragColor = vec4(c, 1.0);
}"""

class Camera { val pos = floatArrayOf(0f, 2f, 9f); val target = floatArrayOf(0f, 1.5f, 0f); var fov = 45f }

/** Minimal toon renderer for OpenGL ES (GLSL ES 1.00 shaders, 32-bit indices from ES 3.0). */
class ToonRenderer {
    val camera = Camera()
    var width = 1; var height = 1
    val aspect get() = width.toFloat() / max(1, height)
    private var prog = 0; private var skyProg = 0; private var gen = 0
    private val loc = HashMap<String, Int>()
    private var aPos = 0; private var aNrm = 0; private var skyPos = 0; private var skyAspect = 0; private var skyBuf = 0
    private val light = V3.norm(floatArrayOf(0.5f, 1f, 0.8f))
    private var basis: M4.LookAt? = null
    private val opaque = ArrayList<Node>(); private val trans = ArrayList<Node>()
    private val nm = FloatArray(9); private val vp = FloatArray(16); private val proj = FloatArray(16)

    fun init() {
        gen++
        prog = program(VS, FS); skyProg = program(SKY_VS, SKY_FS)
        listOf("uModel", "uVP", "uNM", "uColor", "uColor2", "uAlpha", "uEmis", "uPat", "uFreq", "uSpec", "uEye", "uLight").forEach { loc[it] = GLES20.glGetUniformLocation(prog, it) }
        aPos = GLES20.glGetAttribLocation(prog, "aPos"); aNrm = GLES20.glGetAttribLocation(prog, "aNrm")
        skyPos = GLES20.glGetAttribLocation(skyProg, "aPos"); skyAspect = GLES20.glGetUniformLocation(skyProg, "uAspect")
        val ids = IntArray(1); GLES20.glGenBuffers(1, ids, 0); skyBuf = ids[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, skyBuf)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, 24, fb(floatArrayOf(-1f, -1f, 3f, -1f, -1f, 3f)), GLES20.GL_STATIC_DRAW)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST); GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glClearColor(0.56f, 0.84f, 1f, 1f)
    }

    fun resize(w: Int, h: Int) { width = w; height = h; GLES20.glViewport(0, 0, w, h) }

    private fun fb(a: FloatArray) = ByteBuffer.allocateDirect(a.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(a); position(0) }

    private fun program(vs: String, fs: String): Int {
        fun sh(type: Int, src: String): Int {
            val s = GLES20.glCreateShader(type); GLES20.glShaderSource(s, src); GLES20.glCompileShader(s)
            val ok = IntArray(1); GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
            check(ok[0] != 0) { "Shader error: " + GLES20.glGetShaderInfoLog(s) }
            return s
        }
        val p = GLES20.glCreateProgram()
        GLES20.glAttachShader(p, sh(GLES20.GL_VERTEX_SHADER, vs)); GLES20.glAttachShader(p, sh(GLES20.GL_FRAGMENT_SHADER, fs))
        GLES20.glLinkProgram(p); return p
    }

    private fun upload(g: Geo) {
        if (g.glGen == gen) return
        val ids = IntArray(3); GLES20.glGenBuffers(3, ids, 0); g.vbo = ids[0]; g.nbo = ids[1]; g.ibo = ids[2]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, g.vbo); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, g.pos.size * 4, fb(g.pos), GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, g.nbo); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, g.nrm.size * 4, fb(g.nrm), GLES20.GL_STATIC_DRAW)
        val ib = ByteBuffer.allocateDirect(g.idx.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer().apply { put(g.idx); position(0) }
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, g.ibo); GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, g.idx.size * 4, ib, GLES20.GL_STATIC_DRAW)
        g.glGen = gen
    }

    private fun updateView() {
        val la = M4.lookAt(camera.pos, camera.target); basis = la
        android.opengl.Matrix.perspectiveM(proj, 0, camera.fov, aspect, 0.1f, 100f)
        M4.mul(proj, la.m, vp)
    }

    fun render(root: Node) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        // sky
        GLES20.glUseProgram(skyProg); GLES20.glDisable(GLES20.GL_DEPTH_TEST); GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glUniform1f(skyAspect, aspect)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, skyBuf); GLES20.glEnableVertexAttribArray(skyPos)
        GLES20.glVertexAttribPointer(skyPos, 2, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 3); GLES20.glDisableVertexAttribArray(skyPos)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)

        updateView(); opaque.clear(); trans.clear()
        fun visit(n: Node, parentM: FloatArray?) {
            if (!n.visible) return
            M4.compose(n.pos, n.rot, n.scl, n.local)
            if (parentM != null) M4.mul(parentM, n.local, n.world) else n.local.copyInto(n.world)
            if (n.geo != null) (if (n.alpha < 1f) trans else opaque).add(n)
            for (c in n.children) visit(c, n.world)
        }
        visit(root, null)
        GLES20.glUseProgram(prog)
        GLES20.glUniformMatrix4fv(loc["uVP"]!!, 1, false, vp, 0)
        GLES20.glUniform3fv(loc["uEye"]!!, 1, camera.pos, 0); GLES20.glUniform3fv(loc["uLight"]!!, 1, light, 0)
        GLES20.glEnableVertexAttribArray(aPos); GLES20.glEnableVertexAttribArray(aNrm)
        GLES20.glDisable(GLES20.GL_BLEND); GLES20.glDepthMask(true); opaque.forEach(::draw)
        GLES20.glEnable(GLES20.GL_BLEND); GLES20.glDepthMask(false); trans.forEach(::draw); GLES20.glDepthMask(true)
    }

    private fun draw(n: Node) {
        val g = n.geo ?: return; upload(g)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, g.vbo); GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, g.nbo); GLES20.glVertexAttribPointer(aNrm, 3, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, g.ibo)
        GLES20.glUniformMatrix4fv(loc["uModel"]!!, 1, false, n.world, 0)
        GLES20.glUniformMatrix3fv(loc["uNM"]!!, 1, false, M4.normalMat(n.world, nm), 0)
        GLES20.glUniform3fv(loc["uColor"]!!, 1, n.color, 0); GLES20.glUniform3fv(loc["uColor2"]!!, 1, n.color2, 0)
        GLES20.glUniform1f(loc["uAlpha"]!!, n.alpha); GLES20.glUniform1f(loc["uEmis"]!!, n.emissive)
        GLES20.glUniform1f(loc["uPat"]!!, n.pattern); GLES20.glUniform1f(loc["uFreq"]!!, n.patFreq); GLES20.glUniform1f(loc["uSpec"]!!, n.spec)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, g.idx.size, GLES30.GL_UNSIGNED_INT, 0)
    }

    /** Tap picking against nodes with a [Pick] sphere. x/y in surface pixels. */
    fun pickAt(root: Node, x: Float, y: Float): Node? {
        val b = basis ?: return null
        val nx = (x / width) * 2 - 1; val ny = -((y / height) * 2 - 1)
        val th = tan(Math.toRadians(camera.fov / 2.0)).toFloat()
        val dir = V3.norm(V3.add(V3.add(V3.scale(b.x, nx * th * aspect), V3.scale(b.y, ny * th)), V3.scale(b.z, -1f)))
        val o = camera.pos; var best: Node? = null; var bestT = Float.MAX_VALUE
        root.walk { n ->
            val pk = n.pick ?: return@walk
            var p: Node? = n; while (p != null) { if (!p.visible) return@walk; p = p.parent }
            val c = M4.transformPoint(n.world, pk.center)
            val s = hypot(hypot(n.world[0], n.world[1]), n.world[2]); val rad = pk.radius * s
            val oc = V3.sub(c, o); val t = V3.dot(oc, dir); val d2 = V3.dot(oc, oc) - t * t
            if (t > 0 && d2 < rad * rad && t < bestT) { bestT = t; best = n }
        }
        return best
    }

    /** Vertical FOV that keeps a fixed horizontal width on tall phones. */
    fun fitFov() { camera.fov = max(58f, Math.toDegrees(2.0 * atan(0.29 / aspect)).toFloat()) }
}
