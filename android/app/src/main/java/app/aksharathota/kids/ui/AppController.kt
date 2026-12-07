package app.aksharathota.kids.ui

import android.content.Context
import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.aksharathota.kids.audio.Sfx
import app.aksharathota.kids.audio.SongPlayer
import app.aksharathota.kids.audio.Voice
import app.aksharathota.kids.audio.VoiceDetector
import app.aksharathota.kids.data.*
import app.aksharathota.kids.scene.Item
import app.aksharathota.kids.scene.Stage
import app.aksharathota.kids.scene.Tap
import app.aksharathota.kids.scene.makeLetter
import app.aksharathota.kids.scene.makeObject
import kotlin.math.floor

enum class Screen { GATE, HOME, MAP, LESSON, ACTIVITY }
enum class Mic { IDLE, LISTENING, FALLBACK }
private data class Choice(val ok: Boolean, val i: Int)

/** App flow: screens, lesson, activities, rewards. All methods run on the main thread. */
class AppController(context: Context, val stage: Stage) {
    val progress = Progress(context)
    val voice = Voice(context)
    val player = SongPlayer()
    val sfx = Sfx(context).also { it.prepare() }
    private val detector = VoiceDetector()
    private val h = Handler(Looper.getMainLooper())
    var glView: GLSurfaceView? = null

    var screen by mutableStateOf(Screen.GATE); private set
    var cur by mutableIntStateOf(progress.last.coerceIn(0, 25)); private set
    var act by mutableStateOf<Act?>(null); private set
    var playing by mutableStateOf(false); private set
    var line by mutableIntStateOf(-1); private set
    var singAlong by mutableStateOf(true)
    var stars by mutableIntStateOf(0); private set // version counter: bumps whenever progress changes
    var teluguChoices by mutableStateOf(listOf<Int>()); private set
    var picked by mutableStateOf<Pair<Int, Boolean>?>(null); private set
    var mic by mutableStateOf(Mic.IDLE); private set
    var micLevel by mutableFloatStateOf(0f); private set
    var traceKey by mutableIntStateOf(0); private set
    var confettiKey by mutableIntStateOf(0); private set
    var praise by mutableStateOf<Bi?>(null); private set
    var praiseKey by mutableIntStateOf(0); private set
    var flyStarKey by mutableIntStateOf(0); private set
    var showParents by mutableStateOf(false)

    val letter get() = LETTERS[cur]
    private var busy = false
    private val greetings = HashMap<String, Int>()

    init {
        stage.onTap = ::onTap
        applySettings()
        stars = 0
    }

    fun applySettings() {
        player.volume = if (progress.music) 1f else 0f
        sfx.volume = if (progress.sfx) 1f else 0f
        voice.enabled = progress.voice; voice.lang = progress.lang
    }

    private fun show(s: Screen) {
        screen = s
        glView?.renderMode = if (s == Screen.MAP) GLSurfaceView.RENDERMODE_WHEN_DIRTY else GLSurfaceView.RENDERMODE_CONTINUOUSLY
    }

    private fun stopEverything() {
        player.stop(); voice.stop(); stage.beat = null; playing = false; line = -1
        detector.cancel(); mic = Mic.IDLE; act = null; picked = null; busy = false
    }

    // ---------- navigation ----------
    fun start() {
        sfx.play("sparkle"); goHome()
        h.postDelayed({ stage.post { sitara.wave() }; voice.both(Bi("Welcome to Akshara Thota!", "అక్షర తోటకు స్వాగతం!")) }, 500)
    }
    fun goHome() { stopEverything(); show(Screen.HOME); stage.post { showHome() } }
    fun goMap() { stopEverything(); show(Screen.MAP) }

    fun openLesson(i: Int, quiet: Boolean = false) {
        stopEverything()
        cur = (i + 26) % 26; progress.last = cur
        show(Screen.LESSON); val idx = cur
        stage.post { showLesson(idx) }
        player.load(cur)
        if (!quiet) h.postDelayed({ sayLetterWord() }, 350)
    }
    fun next() { sfx.play("pop"); openLesson(cur + 1) }
    fun prev() { sfx.play("pop"); openLesson(cur - 1) }

    fun sayLetterWord() {
        val d = letter
        voice.say("${d.L}. ${d.L} for ${d.word}", rate = 0.8f, letter = true)
        voice.say(d.te, telugu = true, flush = false)
    }
    fun sayWordButton() { sfx.play("pop"); stage.post { pop(letterItem); wiggle(objectItem) }; sayLetterWord() }

    // ---------- song ----------
    fun togglePlay() {
        voice.stop()
        if (playing) { player.pause(); playing = false; stage.beat = null } else { player.play(); playing = true; line = -1 }
    }
    fun replay() { voice.stop(); player.replay(); playing = true; line = -1 }

    /** Called every frame while the lesson is visible: karaoke + dancing. */
    fun tick() {
        if (screen != Screen.LESSON || !playing) return
        val s = player.song ?: return
        if (player.ended) { onSongEnd(); return }
        val b = player.beat(); stage.beat = b.toFloat()
        val l = floor((b - s.intro) / s.lineBeats).toInt()
        if (l != line) {
            line = l
            if (singAlong && l in 0..3) voice.say(letter.rhyme[l], telugu = true, rate = 1f, pitch = 1.45f)
        }
    }
    private fun onSongEnd() {
        playing = false; stage.beat = null; line = -1
        progress.songDone(letter.L); stars++
        sfx.play("sparkle"); stage.post { cheer() }
    }

    // ---------- taps in the 3D scene ----------
    private fun onTap(tap: Tap) {
        when (tap) {
            is Tap.Character -> {
                val who = tap.who
                stage.post { jump(who, who != "pikku"); if (who == "pikku") burstAt(who) }
                if (who == "pikku") { sfx.play("trumpet"); h.postDelayed({ sfx.play("giggle") }, 350) } else sfx.play("pop")
                val c = CHARACTERS.getValue(who); val n = greetings.merge(who, 1, Int::plus)!!
                if (n % 2 == 1) voice.both(c.hello) else voice.say(c.hello.te, telugu = true)
            }
            is Tap.Thing -> onThing(tap.item)
        }
    }

    private fun onThing(it: Item) {
        val a = act
        when {
            it.kind == "letter" -> {
                stage.post { pop(it); if (screen == Screen.LESSON) cheer() }
                val L = it.data as Char; sfx.letterNote(LETTERS.indexOfFirst { d -> d.L == L })
                voice.say(L.toString(), rate = 0.8f, letter = true)
            }
            it.kind == "object" && a == null -> {
                val d = letter
                stage.post { wiggle(it); starBurst(app.aksharathota.kids.gl.v(1.1, 2.8, 1.2)) }
                sfx.play("sparkle"); voice.say(d.word, letter = true); voice.say(d.te, telugu = true, flush = false)
            }
            it.kind == "object" && a == Act.TELUGU -> { stage.post { wiggle(it) }; voice.say(letter.word, letter = true) }
            it.kind == "choice" -> {
                val c = it.data as Choice
                if (a == Act.MATCH) voice.say(LETTERS[c.i].word, letter = true)
                judge(c.ok, it)
            }
        }
    }

    // ---------- activities ----------
    private fun others(n: Int): List<Int> = (0 until 26).filter { it != cur }.shuffled().take(n)

    fun startActivity(a: Act) {
        sfx.play("pop"); stopEverything()
        act = a; show(Screen.ACTIVITY)
        val d = letter; val idx = cur
        h.postDelayed({ voice.both(a.prompt(d)) }, 300)
        when (a) {
            Act.TOUCH -> {
                val opts = (listOf(idx) + others(2)).shuffled()
                stage.post { showChoices(opts.map { i -> Triple(makeLetter(LETTERS[i].L, LETTERS[i].color), 0.95f, Choice(i == idx, i)) }) }
            }
            Act.MATCH -> {
                val opts = (listOf(idx) + others(2)).shuffled()
                stage.post { showChoices(opts.map { i -> Triple(makeObject(LETTERS[i].L), 0.9f, Choice(i == idx, i)) }, makeLetter(d.L, d.color) to 0.8f) }
            }
            Act.TELUGU -> {
                teluguChoices = (listOf(idx) + others(2)).shuffled()
                stage.post { showSingle(makeObject(d.L)) }
            }
            Act.LISTEN -> stage.post { showLesson(idx) }
            Act.TRACE -> { traceKey++; stage.post { showCharsOnly() } }
        }
    }
    fun closeActivity() { sfx.play("pop"); openLesson(cur, quiet = true) }
    fun restartTrace() { if (!busy) traceKey++ }
    fun repeatPrompt() { act?.let { voice.both(it.prompt(letter)) } }

    fun pickTelugu(i: Int) {
        if (busy) return
        voice.say(LETTERS[i].te, telugu = true)
        picked = i to (i == cur)
        if (!judge(i == cur, null)) h.postDelayed({ if (picked?.first == i) picked = null }, 700)
    }

    fun listen() {
        if (mic == Mic.LISTENING) return
        sfx.play("pop"); voice.stop(); mic = Mic.LISTENING
        detector.listen(onLevel = { micLevel = it }, onResult = { ok ->
            if (mic != Mic.LISTENING) return@listen
            mic = Mic.IDLE; micLevel = 0f
            if (ok) judge(true, null) else voice.both(Bi("I could not hear you. Try again!", "వినిపించలేదు. మళ్ళీ చెప్పు!"))
        })
    }
    fun micDenied() { mic = Mic.FALLBACK; voice.both(Bi("Say it out loud, then tap the button!", "గట్టిగా చెప్పి, బటన్ నొక్కండి!")) }
    fun saidIt() = judge(true, null)
    fun traced() = judge(true, null)

    /** Returns true when the answer is right. */
    fun judge(ok: Boolean, item: Item?): Boolean {
        val a = act ?: return false
        if (busy) return false
        if (!ok) { sfx.play("wrong"); stage.post { shake(item); jump("pikku", false) }; voice.both(TRY_AGAIN); return false }
        busy = true
        val L = letter.L
        stage.post { pop(item) }
        celebrate()
        val isNew = progress.award(L, a)
        if (isNew) h.postDelayed({ flyStarKey++ }, 200)
        h.postDelayed({ stars++ }, 1700)
        h.postDelayed({
            if (act == a) {
                val allDone = progress.count(L) == 5
                openLesson(cur, quiet = true)
                if (allDone && isNew) bigFinish()
            }
        }, 3000)
        return true
    }

    private fun celebrate() {
        val p = PRAISE.random()
        sfx.play("cheer"); confettiKey++; praise = p; praiseKey++
        stage.post { cheer(); starBurst() }
        h.postDelayed({ voice.both(p) }, 350)
    }
    private fun bigFinish() {
        val d = letter
        h.postDelayed({ confettiKey++; sfx.play("cheer"); stage.post { cheer() }; voice.both(Bi("You finished letter ${d.L}! Five stars!", "${d.L} అక్షరం పూర్తయింది! ఐదు నక్షత్రాలు!")) }, 500)
    }

    fun resetProgress() { progress.reset(); stars++ }
    fun onPause() { if (playing) togglePlay(); voice.stop(); detector.cancel() }
}
