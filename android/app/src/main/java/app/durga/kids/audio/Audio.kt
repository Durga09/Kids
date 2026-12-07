package app.durga.kids.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/*
 * Original synthesized music + sound effects. Nothing is recorded or sampled.
 * Each letter gets an original song in its own Telugu-film style (teenmaar, mass beat, melody, folk,
 * festival, classical, retro disco) and raga, arranged for a synthesized film band: nadaswaram, flute,
 * veena, synth, whistle, brass, strings, bass, dappu, tabla, mridangam, claps and manjira.
 * Songs are rendered to PCM off the main thread, then played with AudioTrack.
 */

private const val TAU = 2 * PI
fun mtof(m: Double) = 440.0 * 2.0.pow((m - 69) / 12)

/** Offline mixing buffer. */
class Mix(val sr: Int, seconds: Double) {
    val buf = FloatArray((sr * seconds).toInt() + 1)
    private val noise = FloatArray(sr) { Random.nextFloat() * 2 - 1 }

    private inline fun each(t0: Double, dur: Double, f: (i: Int, t: Double) -> Double) {
        val s0 = (t0 * sr).toInt(); val n = (dur * sr).toInt()
        for (k in 0 until n) { val i = s0 + k; if (i < 0 || i >= buf.size) continue; buf[i] += f(k, k.toDouble() / sr).toFloat() }
    }
    private fun adsr(t: Double, a: Double, dur: Double, rel: Double) =
        if (t < a) t / a else if (t < dur) 1.0 else max(0.0, 1 - (t - dur) / rel)

    fun flute(t0: Double, f: Double, dur: Double, vol: Double = 0.18) {
        var ph = 0.0; var ph2 = 0.0
        each(t0, dur + 0.12) { _, t ->
            val vib = 1 + 0.012 * min(1.0, t / 0.3) * sin(TAU * 5.5 * t)
            ph += TAU * f * vib / sr; ph2 += TAU * 2 * f * vib / sr
            val tri = (2 / PI) * kotlin.math.asin(sin(ph2))
            (sin(ph) + 0.18 * tri) * vol * adsr(t, 0.05, dur * 0.95, 0.1)
        }
    }

    private val ksCache = HashMap<Int, FloatArray>()
    fun pluck(t0: Double, f: Double, dur: Double, vol: Double = 0.35) {
        val key = f.roundToInt()
        val wave = ksCache.getOrPut(key) {
            val len = (sr * 1.6).toInt(); val out = FloatArray(len); val n = max(2, (sr / f).roundToInt())
            val ring = FloatArray(n) { Random.nextFloat() * 2 - 1 }; var p = 0
            for (i in 0 until len) { val nx = (p + 1) % n; out[i] = ring[p]; ring[p] = 0.4985f * (ring[p] + ring[nx]); p = nx }
            out
        }
        val end = min(1.5, dur + 0.6)
        each(t0, end) { k, t -> if (k < wave.size) wave[k] * vol * exp(-t * 4.6 / end) else 0.0 }
    }

    fun marimba(t0: Double, f: Double, dur: Double, vol: Double = 0.22) {
        for ((mul, v, dec) in listOf(Triple(1.0, 1.0, 0.9), Triple(4.0, 0.25, 0.15), Triple(10.0, 0.06, 0.05))) {
            val d = min(dur + 0.3, dec + 0.2)
            each(t0, d + 0.05) { _, t -> sin(TAU * f * mul * t) * vol * v * min(1.0, t / 0.005) * exp(-t * 6.9 / d) }
        }
    }

    fun dhum(t0: Double, vol: Double = 0.5) {
        var ph = 0.0
        each(t0, 0.38) { _, t -> val f = 150 * (58.0 / 150).pow(min(1.0, t / 0.18)); ph += TAU * f / sr; sin(ph) * vol * exp(-t * 20) }
    }

    fun ta(t0: Double, vol: Double = 0.25, freq: Double = 2600.0) {
        val bp = Biquad.bandpass(freq, 2.5, sr); var j = Random.nextInt(sr)
        each(t0, 0.09) { _, t -> j = (j + 1) % noise.size; bp.run(noise[j].toDouble()) * vol * 2.2 * exp(-t * 90) + sin(TAU * 420 * t) * vol * 0.5 * exp(-t * 100) }
    }

    fun manjira(t0: Double, vol: Double = 0.05) {
        for (f in listOf(2793.0, 4186.0, 5274.0)) each(t0, 0.6) { _, t -> sin(TAU * f * t) * vol * exp(-t * 11) }
    }

    fun drone(t0: Double, root: Int, dur: Double) {
        for ((m, v) in listOf(root - 12 to 0.05, root - 5 to 0.035, root to 0.025)) {
            val f = mtof(m.toDouble()); var ph = 0.0; val lp = Biquad.lowpass(900.0, 0.7, sr)
            each(t0, dur) { _, t ->
                ph = (ph + f / sr) % 1.0
                val env = min(1.0, t / 0.6) * min(1.0, max(0.0, (dur - t) / 0.6))
                lp.run(ph * 2 - 1) * v * env
            }
        }
    }

    // ---- film-band instruments ----

    /** Nadaswaram / shehnai-like double reed: nasal saw through two formants, with a gamaka slide into each note. */
    fun nadaswaram(t0: Double, f: Double, dur: Double, vol: Double = 0.16, from: Double = f * 0.94) {
        val bp1 = Biquad.bandpass(1150.0, 1.4, sr); val bp2 = Biquad.bandpass(2700.0, 2.5, sr); var ph = 0.0
        each(t0, dur + 0.08) { _, t ->
            val g = if (t < 0.07) from + (f - from) * (t / 0.07) else f
            val vib = 1 + 0.013 * min(1.0, t / 0.25) * sin(TAU * 6.0 * t)
            ph = (ph + g * vib / sr) % 1.0; val s = ph * 2 - 1
            (bp1.run(s) * 1.7 + bp2.run(s) * 0.9 + s * 0.05) * vol * adsr(t, 0.03, dur, 0.07)
        }
    }

    /** Bright two-oscillator synth lead. */
    fun synth(t0: Double, f: Double, dur: Double, vol: Double = 0.085) {
        val lp = Biquad.lowpass(2800.0, 0.9, sr); var a = 0.0; var b = 0.0
        each(t0, dur + 0.1) { _, t ->
            val vib = 1 + 0.006 * min(1.0, t / 0.3) * sin(TAU * 5.5 * t)
            a = (a + f * 1.006 * vib / sr) % 1.0; b = (b + f * 0.994 * vib / sr) % 1.0
            lp.run((a * 2 - 1) + (b * 2 - 1) + (if (a < 0.5) 0.4 else -0.4)) * vol * adsr(t, 0.01, dur, 0.08)
        }
    }

    /** Whistle hook: pure tone with breath, a little scoop and vibrato. */
    fun whistle(t0: Double, f: Double, dur: Double, vol: Double = 0.13) {
        var ph = 0.0; var j = Random.nextInt(sr)
        each(t0, dur + 0.06) { _, t ->
            val g = if (t < 0.05) 0.9 + 0.1 * t / 0.05 else 1.0
            val vib = 1 + 0.018 * min(1.0, t / 0.15) * sin(TAU * 6.5 * t)
            ph += TAU * f * g * vib / sr; j = (j + 1) % noise.size
            (sin(ph) + noise[j] * 0.025) * vol * adsr(t, 0.02, dur, 0.05)
        }
    }

    /** Film-band brass section: three detuned saws. */
    fun brass(t0: Double, f: Double, dur: Double, vol: Double = 0.06) {
        val lp = Biquad.lowpass(1700.0, 0.8, sr); val ph = DoubleArray(3)
        each(t0, dur + 0.1) { _, t ->
            var s = 0.0
            for (k in 0 until 3) { ph[k] = (ph[k] + f * (1 + (k - 1) * 0.005) / sr) % 1.0; s += ph[k] * 2 - 1 }
            lp.run(s) * vol * adsr(t, 0.025, dur, 0.09) * (0.8 + 0.2 * min(1.0, t / 0.2))
        }
    }

    /** Soft string pad for a whole chord. */
    fun pad(t0: Double, freqs: List<Double>, dur: Double, vol: Double = 0.025) {
        for (f in freqs) {
            val lp = Biquad.lowpass(1300.0, 0.7, sr); var a = 0.0; var b = 0.0
            each(t0, dur + 0.4) { _, t ->
                a = (a + f * 1.004 / sr) % 1.0; b = (b + f * 0.996 / sr) % 1.0
                lp.run(a + b - 1) * vol * adsr(t, 0.3, dur, 0.4)
            }
        }
    }

    fun bass(t0: Double, f: Double, dur: Double, vol: Double = 0.24) {
        val lp = Biquad.lowpass(500.0, 0.8, sr); var ph = 0.0
        each(t0, dur + 0.06) { _, t ->
            ph = (ph + f / sr) % 1.0
            (sin(TAU * ph) + lp.run(ph * 2 - 1) * 0.35) * vol * adsr(t, 0.006, dur, 0.05) * exp(-t * 1.2)
        }
    }

    fun kick(t0: Double, vol: Double = 0.5) {
        var ph = 0.0
        each(t0, 0.35) { _, t -> ph += TAU * (48 + 110 * exp(-t * 30)) / sr; sin(ph) * vol * exp(-t * 9) }
    }

    fun clap(t0: Double, vol: Double = 0.2) {
        val bp = Biquad.bandpass(1400.0, 1.1, sr); var j = Random.nextInt(sr)
        each(t0, 0.25) { _, t ->
            j = (j + 1) % noise.size
            var env = 0.0; for (o in doubleArrayOf(0.0, 0.011, 0.022)) if (t >= o) env += exp(-(t - o) * 170)
            if (t >= 0.03) env += 0.7 * exp(-(t - 0.03) * 22)
            bp.run(noise[j].toDouble()) * vol * 2.5 * env
        }
    }

    fun hat(t0: Double, vol: Double = 0.05, open: Boolean = false) {
        val hp = Biquad.highpass(7000.0, 0.8, sr); var j = Random.nextInt(sr)
        each(t0, if (open) 0.35 else 0.06) { _, t -> j = (j + 1) % noise.size; hp.run(noise[j].toDouble()) * vol * exp(-t * if (open) 9 else 50) }
    }

    fun crash(t0: Double, vol: Double = 0.1) {
        val hp = Biquad.highpass(4500.0, 0.7, sr); var j = Random.nextInt(sr)
        each(t0, 1.6) { _, t -> j = (j + 1) % noise.size; hp.run(noise[j].toDouble()) * vol * exp(-t * 2.6) }
    }

    /** Dappu frame drum: low "dang" (open) or high slap. */
    fun dappu(t0: Double, vol: Double = 0.45, slap: Boolean = false) {
        val bp = Biquad.bandpass(if (slap) 1900.0 else 900.0, 0.9, sr); var j = Random.nextInt(sr); var ph = 0.0
        each(t0, 0.3) { _, t ->
            j = (j + 1) % noise.size
            ph += TAU * (70 + 50 * exp(-t * 25)) / sr
            val body = if (slap) 0.0 else sin(ph) * exp(-t * 16)
            (body + bp.run(noise[j].toDouble()) * 1.8 * exp(-t * if (slap) 45 else 28)) * vol
        }
    }

    /** Tabla treble stroke ("na"): ringing partials with a click. */
    fun tablaNa(t0: Double, vol: Double = 0.14, f: Double = 560.0) {
        var j = Random.nextInt(sr)
        each(t0, 0.4) { _, t ->
            j = (j + 1) % noise.size
            var s = 0.0
            doubleArrayOf(1.0, 2.0, 3.0, 4.1).forEachIndexed { k, m -> s += sin(TAU * f * m * t) * doubleArrayOf(1.0, 0.5, 0.35, 0.2)[k] * exp(-t * (9 + 4 * k)) }
            (s + noise[j] * exp(-t * 300)) * vol
        }
    }

    /** Tabla bass stroke ("ge") with the rising pitch bend. */
    fun tablaGe(t0: Double, vol: Double = 0.32) {
        var ph = 0.0
        each(t0, 0.5) { _, t -> ph += TAU * 75 * (1 + 0.35 * min(1.0, t / 0.15)) / sr; sin(ph) * vol * exp(-t * 7) }
    }

    /** Soft-limit and convert to 16-bit PCM. */
    fun toPcm(): ShortArray {
        var peak = 0.0001f; for (x in buf) peak = max(peak, abs(x))
        val g = 1.15f / max(1f, peak)
        return ShortArray(buf.size) { (tanh(buf[it] * g) * 0.92f * 32767).toInt().toShort() }
    }
}

class Biquad(private val b0: Double, private val b1: Double, private val b2: Double, private val a1: Double, private val a2: Double) {
    private var x1 = 0.0; private var x2 = 0.0; private var y1 = 0.0; private var y2 = 0.0
    fun run(x: Double): Double { val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2; x2 = x1; x1 = x; y2 = y1; y1 = y; return y }
    companion object {
        fun bandpass(f: Double, q: Double, sr: Int): Biquad {
            val w = TAU * f / sr; val al = sin(w) / (2 * q); val a0 = 1 + al
            return Biquad(al / a0, 0.0, -al / a0, -2 * kotlin.math.cos(w) / a0, (1 - al) / a0)
        }
        fun highpass(f: Double, q: Double, sr: Int): Biquad {
            val w = TAU * f / sr; val al = sin(w) / (2 * q); val c = kotlin.math.cos(w); val a0 = 1 + al
            return Biquad((1 + c) / 2 / a0, -(1 + c) / a0, (1 + c) / 2 / a0, -2 * c / a0, (1 - al) / a0)
        }
        fun lowpass(f: Double, q: Double, sr: Int): Biquad {
            val w = TAU * f / sr; val al = sin(w) / (2 * q); val c = kotlin.math.cos(w); val a0 = 1 + al
            return Biquad((1 - c) / 2 / a0, (1 - c) / a0, (1 - c) / 2 / a0, -2 * c / a0, (1 - al) / a0)
        }
    }
}

// ---------------- composition ----------------
// Every letter gets an original song arranged in a different Telugu-film style and raga.
// Nothing is copied from any real film song: melodies are generated from a per-letter seed.

private val MOHANAM = intArrayOf(0, 2, 4, 7, 9)
private val MAJOR = intArrayOf(0, 2, 4, 5, 7, 9, 11)
private val DORIAN = intArrayOf(0, 2, 3, 5, 7, 9, 10)

enum class Raga(val te: String, val en: String, val notes: IntArray, val parent: IntArray, val prog: IntArray) {
    MOHANAM_R("మోహనం", "Mohanam", MOHANAM, MAJOR, intArrayOf(0, 9, 5, 7)),
    HAMSADHWANI("హంసధ్వని", "Hamsadhwani", intArrayOf(0, 2, 4, 7, 11), MAJOR, intArrayOf(0, 5, 7, 0)),
    SHANKARABHARANAM("శంకరాభరణం", "Shankarabharanam", MAJOR, MAJOR, intArrayOf(0, 9, 5, 7)),
    KALYANI("కల్యాణి", "Kalyani", intArrayOf(0, 2, 4, 6, 7, 9, 11), intArrayOf(0, 2, 4, 6, 7, 9, 11), intArrayOf(0, 2, 7, 0)),
    KHARAHARAPRIYA("ఖరహరప్రియ", "Kharaharapriya", DORIAN, DORIAN, intArrayOf(0, 10, 5, 7)),
    ABHOGI("ఆభోగి", "Abhogi", intArrayOf(0, 2, 3, 5, 9), DORIAN, intArrayOf(0, 5, 10, 0)),
    HINDOLAM("హిందోళం", "Hindolam", intArrayOf(0, 3, 5, 8, 10), intArrayOf(0, 2, 3, 5, 7, 8, 10), intArrayOf(0, 8, 3, 10)),
    MAYAMALAVAGOWLA("మాయామాళవగౌళ", "Mayamalavagowla", intArrayOf(0, 1, 4, 5, 7, 8, 11), intArrayOf(0, 1, 4, 5, 7, 8, 11), intArrayOf(0, 1, 0, 7)),
}

enum class Lead { FLUTE, VEENA, NADASWARAM, SYNTH, WHISTLE, BRASS }

enum class Style(val te: String, val en: String, val bpm: Int, val lead: Lead, val hook: Lead, val fast: Boolean) {
    TEENMAAR("తీన్మార్", "Teenmaar", 140, Lead.NADASWARAM, Lead.BRASS, true),
    MASS("మాస్ బీట్", "Mass beat", 128, Lead.SYNTH, Lead.BRASS, true),
    MELODY("మెలోడీ", "Melody", 92, Lead.FLUTE, Lead.WHISTLE, false),
    FOLK("జానపదం", "Folk", 112, Lead.VEENA, Lead.WHISTLE, false),
    FESTIVAL("పండుగ పాట", "Festival", 120, Lead.NADASWARAM, Lead.NADASWARAM, true),
    CLASSICAL("క్లాసికల్", "Classical", 100, Lead.VEENA, Lead.FLUTE, false),
    RETRO("రెట్రో డిస్కో", "Retro disco", 122, Lead.SYNTH, Lead.BRASS, true),
}

/** A–Z: a different film style + raga pairing for every letter. */
private val PLAN: List<Pair<Style, Raga>> = run {
    val S = Style.entries
    listOf(
        S[0] to Raga.MOHANAM_R, S[2] to Raga.KALYANI, S[1] to Raga.HAMSADHWANI, S[3] to Raga.MOHANAM_R, S[4] to Raga.SHANKARABHARANAM,   // A-E
        S[6] to Raga.KHARAHARAPRIYA, S[5] to Raga.HAMSADHWANI, S[0] to Raga.ABHOGI, S[2] to Raga.MOHANAM_R, S[1] to Raga.HINDOLAM,         // F-J
        S[3] to Raga.SHANKARABHARANAM, S[5] to Raga.KALYANI, S[4] to Raga.MOHANAM_R, S[6] to Raga.HAMSADHWANI, S[2] to Raga.ABHOGI,        // K-O
        S[0] to Raga.SHANKARABHARANAM, S[1] to Raga.MOHANAM_R, S[3] to Raga.HAMSADHWANI, S[4] to Raga.KALYANI, S[5] to Raga.MOHANAM_R,     // P-T
        S[6] to Raga.SHANKARABHARANAM, S[2] to Raga.HAMSADHWANI, S[0] to Raga.KHARAHARAPRIYA, S[1] to Raga.MAYAMALAVAGOWLA,             // U-X
        S[3] to Raga.KALYANI, S[4] to Raga.HAMSADHWANI,                                                                             // Y-Z
    )
}


data class Note(val beat: Double, val dur: Double, val midi: Int)

/** [melody] has one note per sung syllable; [syls] are those syllables, in the same order. */
class Song(val index: Int, val root: Int, val bpm: Int, val style: Style, val raga: Raga, val melody: List<Note>, val syls: List<Syl>, val chords: IntArray, val total: Double) {
    val intro = 8.0; val lineBeats = 8.0
    val spb get() = 60.0 / bpm
    /** Triad (semitones above root) on chord root [x], built from the raga's parent scale. */
    fun triad(x: Int): IntArray {
        val p = raga.parent.toSet(); fun has(s: Int) = ((s % 12) + 12) % 12 in p
        val third = if (has(x + 4)) 4 else 3; val fifth = if (has(x + 7)) 7 else 6
        val r = if (x > 7) x - 12 else x
        return intArrayOf(r, r + third, r + fifth)
    }
}

/**
 * Fits a line's syllables into 8 beats, Telugu-style: guru (heavy) syllables get twice the
 * time of laghu (light) ones, and the last syllable is held, followed by a breath.
 */
private fun fitRhythm(syls: List<Syl>, fast: Boolean): List<Pair<Double, Double>> {
    if (syls.isEmpty()) return emptyList()
    val body = syls.dropLast(1)
    val options = if (fast) listOf(0.5 to 1.0, 0.5 to 0.75, 0.5 to 0.5, 0.25 to 0.5, 0.25 to 0.25)
                  else listOf(1.0 to 1.5, 0.5 to 1.0, 0.5 to 0.75, 0.5 to 0.5, 0.25 to 0.5, 0.25 to 0.25)
    val (lt, hv) = options.firstOrNull { (l, h) -> body.sumOf { if (it.heavy) h else l } <= 6.0 } ?: (0.25 to 0.25)
    var t = 0.0; val out = ArrayList<Pair<Double, Double>>()
    for (s in body) { val d = if (s.heavy) hv else lt; out.add(t to d); t += d }
    out.add(t to max(1.0, 7.5 - t))
    return out
}

/** Deterministic per-letter composition: the tune is set to the letter's Telugu rhyme. */
fun composeSong(index: Int): Song {
    val i26 = ((index % 26) + 26) % 26
    val r = Random(i26 * 7919 + 13)
    val (style, raga) = PLAN[i26]
    val root = intArrayOf(57, 59, 60, 58, 61)[i26 % 5] // mid range: clearest words for the singer
    val bpm = style.bpm + (i26 % 3) * 3 - 3 - (if (style.fast) 8 else 0) // a touch slower so words are clear
    val sc = raga.notes; val n = sc.size
    fun deg(s: Int) = root + sc[((s % n) + n) % n] + 12 * Math.floorDiv(s, n)
    fun near(semi: Int): Int = (0..n).minBy { abs((if (it == n) 12 else sc[it]) - semi) }
    val steps = intArrayOf(-2, -1, -1, 0, 1, 1, 2)
    fun walk(seed: Int, len: Int, start: Int, lo: Int, hi: Int): IntArray {
        val rr = Random(seed); var s = start.coerceIn(lo, hi)
        return IntArray(len) { i -> if (i > 0) s = (s + steps[rr.nextInt(steps.size)]).coerceIn(lo, hi); s }
    }
    val lyr = app.durga.kids.data.LETTERS[i26].rhyme.map { syllabify(it) }
    val seedA = r.nextInt(); val seedB = r.nextInt()
    val startA = near(4) + r.nextInt(2)
    val melody = ArrayList<Note>(); val syls = ArrayList<Syl>()
    lyr.forEachIndexed { li, line ->
        val m = line.size; if (m == 0) return@forEachIndexed
        val isB = li == 2
        val pitch = if (isB) walk(seedB, m, near(7) + 1, near(4), n) else walk(seedA, m, startA, 0, n - 1)
        // cadences: 1st line rests on the 5th, 2nd on the 3rd, 3rd up high, last line home on the tonic
        val target = when (li) { 0 -> near(7); 1 -> near(4); 2 -> near(9).coerceAtMost(n); else -> if (pitch[max(0, m - 2)] > n / 2) n else 0 }
        pitch[m - 1] = target
        if (m >= 2 && abs(pitch[m - 2] - target) > 2) pitch[m - 2] = target + if (pitch[m - 2] > target) 1 else -1
        val rh = fitRhythm(line, style.fast)
        for (k in 0 until m) {
            melody.add(Note(8.0 + li * 8.0 + rh[k].first, rh[k].second, deg(pitch[k].coerceIn(0, n))))
            syls.add(line[k])
        }
    }
    val p = raga.prog
    val chords = intArrayOf(p[0], p[1], p[2], p[3], p[0], p[1], p[2], 0)
    return Song(i26, root, bpm, style, raga, melody, syls, chords, 8.0 + 32.0 + 4.0)
}

private fun Mix.lead(kind: Lead, t: Double, f: Double, d: Double, prev: Double, g: Double = 1.0) = when (kind) {
    Lead.FLUTE -> flute(t, f, d, 0.2 * g)
    Lead.VEENA -> pluck(t, f, d, 0.4 * g)
    Lead.NADASWARAM -> nadaswaram(t, f, d, 0.16 * g, if (prev > 0) prev else f * 0.94)
    Lead.SYNTH -> synth(t, f, d, 0.085 * g)
    Lead.WHISTLE -> whistle(t, f * 2, d, 0.13 * g)
    Lead.BRASS -> brass(t, f, d, 0.075 * g)
}

fun renderSong(song: Song, sr: Int = 32000): ShortArray {
    val spb = song.spb; val st = song.style
    val mix = Mix(sr, song.total * spb + 2.5)
    val bars = (song.total / 4).roundToInt()
    val introBars = (song.intro / 4).toInt(); val outroBar = bars - 1
    val soft = st == Style.MELODY || st == Style.CLASSICAL
    fun hz(semi: Int, oct: Int = 0) = mtof((song.root + semi + 12 * oct).toDouble())
    fun chordRoot(bar: Int) = when { bar < introBars -> song.chords[bar % 2]; bar >= outroBar -> 0; else -> song.chords[(bar - introBars) % song.chords.size] }

    if (st == Style.CLASSICAL || st == Style.FESTIVAL || st == Style.FOLK) mix.drone(0.0, song.root, song.total * spb)

    for (bar in 0 until bars) {
        val t0 = bar * 4 * spb; val tri = song.triad(chordRoot(bar)); val cr = tri[0]
        fun at(step: Int) = t0 + step * spb / 4
        fun on(p: String, hit: (Double) -> Unit) { for (i in p.indices) if (p[i] == 'x') hit(at(i)) }
        val outro = bar == outroBar
        val drums = !(soft && bar == 0) && !outro
        val chord = tri.map { hz(it) }

        // ---- harmony ----
        when (st) {
            Style.MELODY, Style.FESTIVAL, Style.FOLK -> mix.pad(t0, chord, 4 * spb, 0.024)
            Style.CLASSICAL -> mix.pad(t0, chord, 4 * spb, 0.014)
            else -> mix.pad(t0, chord, 4 * spb, 0.012)
        }
        if (outro) {
            mix.pad(t0, chord + hz(12), 3.5 * spb, 0.03)
            chord.forEach { mix.brass(t0, it, 2.5 * spb, if (soft) 0.025 else 0.05) }
            mix.bass(t0, hz(cr, -2), 3 * spb, 0.28)
            if (soft) mix.manjira(t0, 0.08) else { mix.crash(t0, 0.12); mix.kick(t0, 0.55); mix.dhum(t0, 0.5) }
            tri.map { it + 12 } .plus(tri.map { it + 24 }).forEachIndexed { i, s -> mix.marimba(t0 + 0.06 * i, hz(s), 0.3, 0.1) }
            continue
        }

        // ---- rhythm section ----
        if (drums) when (st) {
            Style.TEENMAAR -> {
                on("x..x....x..x....") { mix.dappu(it, 0.45) }
                on("....x.x.x...x.xx") { mix.dappu(it, 0.3, slap = true) }
                on("....x.......x...") { mix.clap(it, 0.18) }
                on("x...x...x...x...") { mix.manjira(it, 0.05) }
                on("x..x....x..x....") { mix.bass(it, hz(cr, -2), spb * 0.7) }
            }
            Style.MASS -> {
                on("x...x...x...x...") { mix.kick(it, 0.5) }
                on("....x.......x...") { mix.clap(it, 0.2) }
                on("..x...x...x...x.") { mix.hat(it, 0.06) }
                on("...x...x...x...x") { mix.dappu(it, 0.18, slap = true) }
                on("x..x..x.x..x..x.") { mix.bass(it, hz(cr, -2), spb * 0.6) }
                on("x.....x.........") { t -> chord.forEach { mix.brass(t, it, spb * 0.4, 0.035) } }
            }
            Style.MELODY -> {
                on("x.........x.....") { mix.tablaGe(it, 0.28) }
                on("....x.x.....x.x.") { mix.tablaNa(it, 0.1) }
                on("x.x.x.x.x.x.x.x.") { mix.hat(it, 0.022) }
                on("x.......x.......") { mix.bass(it, hz(cr, -2), spb * 1.8, 0.2) }
                val arp = intArrayOf(0, 1, 2, 1, 0, 1, 2, 1)
                for (i in 0 until 8) mix.marimba(at(i * 2), hz(tri[arp[i]] + 12), 0.25, 0.06)
            }
            Style.FOLK -> {
                on("x.....x.x.....x.") { mix.tablaGe(it, 0.3) }
                on("...xx......xx...") { mix.ta(it, 0.14, 1800.0) }
                on("....x.......x...") { mix.clap(it, 0.14) }
                on("x.x.x.x.x.x.x.x.") { mix.hat(it, 0.025) }
                on("x.......x.......") { mix.manjira(it, 0.05) }
                on("x.....x.x.......") { mix.bass(it, hz(cr, -2), spb * 1.2, 0.2) }
            }
            Style.FESTIVAL -> {
                on("x..x..x.x..x..x.") { mix.dhum(it, 0.5) }
                on("....x.....x.x...") { mix.ta(it, 0.2, 3000.0) }
                on("x.x.x.x.x.x.x.x.") { mix.manjira(it, 0.035) }
                on("x.......x.......") { mix.bass(it, hz(cr, -2), spb * 1.8, 0.2) }
                if (bar % 2 == 0) chord.forEach { mix.brass(t0, it, spb * 0.8, 0.03) }
            }
            Style.CLASSICAL -> {
                on("x.........x.....") { mix.dhum(it, 0.42) }
                on("....x.x.....x...") { mix.ta(it, 0.15) }
                on("x.......x.......") { mix.manjira(it, 0.05) }
            }
            Style.RETRO -> {
                on("x...x...x...x...") { mix.kick(it, 0.48) }
                on("....x.......x...") { mix.clap(it, 0.18) }
                on("..x...x...x...x.") { mix.hat(it, 0.05, open = true) }
                for (i in 0 until 8) mix.bass(at(i * 2), hz(cr, if (i % 2 == 0) -2 else -1), spb * 0.4, 0.22)
                on("x.....x...x.....") { t -> chord.forEach { mix.brass(t, it + 0.0, spb * 0.3, 0.035) } }
            }
        }

        // ---- fill into the verse, crash on the downbeat ----
        if (bar == introBars - 1) {
            if (soft) { mix.tablaNa(at(12), 0.12); mix.tablaNa(at(14), 0.14) }
            else for (i in 8 until 16) {
                val v = 0.1 + 0.2 * (i - 8) / 8
                if (st == Style.TEENMAAR) mix.dappu(at(i), v + 0.1, slap = true) else mix.ta(at(i), v, 2400.0)
            }
        }
        if (bar == introBars) { if (soft) mix.manjira(t0, 0.08) else mix.crash(t0, 0.1) }
    }

    // ---- intro hook: line 1 of the tune on the hook instrument ----
    var prev = 0.0
    for (nt in song.melody) {
        if (nt.beat >= song.intro + 8) break
        val f = mtof(nt.midi.toDouble()); val t = (nt.beat - song.intro) * spb
        mix.lead(st.hook, t, if (st.hook == Lead.BRASS) f / 2 else f, nt.dur * spb, prev); prev = f
    }
    // ---- verse: the lead sings the tune ----
    prev = 0.0
    for (nt in song.melody) {
        val t = nt.beat * spb; val f = mtof(nt.midi.toDouble()); val d = nt.dur * spb
        mix.lead(st.lead, t, f, d, prev, 0.4); prev = f // softly doubles the singer
        if (st == Style.RETRO) mix.marimba(t, f * 2, 0.25, 0.05)
        if (st == Style.TEENMAAR && nt.dur >= 2) mix.brass(t, f / 2, d * 0.8, 0.04)
        if (st.lead == Lead.VEENA && nt.dur >= 2) mix.marimba(t, f * 2, 0.3, 0.05)
    }
    // ---- ending: the lead lands on the root ----
    val end = (song.total - 4) * spb
    mix.lead(st.lead, end, hz(12), 2.5 * spb, prev)
    return mix.toPcm()
}

// ---------------- song player ----------------

class SongPlayer(context: android.content.Context) {
    private val bank = SpeechBank(context)
    /** True once the phone's Telugu voice is singing (false = built-in synth singer). */
    @Volatile var ttsVocals = false; private set
    private class Stems(val music: ShortArray, val voice: ShortArray)
    private val exec = Executors.newSingleThreadExecutor()
    private val rendered = object : LinkedHashMap<Int, Stems>(8, 0.75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<Int, Stems>?) = size > 3
    }
    private val sr = 32000
    private var track: AudioTrack? = null   // band
    private var vocal: AudioTrack? = null   // singer
    private var frames = 0
    @Volatile private var loadedIndex = -1
    private var wantPlay = false
    var song: Song? = null; private set
    var volume = 1f; set(v) { field = v; applyVolume() }
    /** Sing-along: the synthesized singer on or off (the band keeps playing the tune). */
    var vocals = true; set(v) { if (field != v) { field = v; applyVolume() } }
    val playing get() = track?.playState == AudioTrack.PLAYSTATE_PLAYING && !ended

    private fun applyVolume() {
        track?.setVolume(volume * if (vocals) 0.8f else 1f)
        vocal?.setVolume(if (vocals) volume else 0f)
    }

    private fun makeTrack(pcm: ShortArray) = AudioTrack.Builder()
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
        .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
        .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.size * 2).build()
        .also { it.write(pcm, 0, pcm.size) }

    fun load(index: Int, onReady: () -> Unit = {}) {
        stop(); wantPlay = false; release()
        val s = composeSong(index); song = s; loadedIndex = index
        exec.execute {
            if (loadedIndex != index) return@execute // the child already moved on
            val st = synchronized(rendered) { rendered[index] }
                ?: Stems(renderSong(s, sr), singWithTts(s) ?: renderVocals(s, sr)).also { synchronized(rendered) { rendered[index] = it } }
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                if (loadedIndex != index) return@post
                val n = min(st.music.size, st.voice.size)
                track = makeTrack(if (st.music.size == n) st.music else st.music.copyOf(n))
                vocal = makeTrack(if (st.voice.size == n) st.voice else st.voice.copyOf(n))
                frames = n; applyVolume()
                onReady()
                if (wantPlay) play()
            }
            // get the next letter's words ready in the background
            if (loadedIndex == index) runCatching { bank.files(songWords(index + 1).map { it.first }) }
        }
    }

    /** The phone's Telugu voice, auto-tuned onto the melody; null if there is no Telugu voice. */
    private fun singWithTts(s: Song): ShortArray? = runCatching {
        val words = songWords(s.index)
        val files = bank.files(words.map { it.first }) ?: return@runCatching null
        val audio = files.map { f -> val (x, r) = readWav(f.readBytes()) ?: return@runCatching null; resample(x, r, sr) }
        singSpeech(s, audio.zip(words.map { it.second }), sr)
    }.getOrNull().also { ttsVocals = it != null }

    /** Current position in beats. */
    fun beat(): Double { val s = song ?: return 0.0; val t = track ?: return 0.0; return t.playbackHeadPosition.toDouble() / sr / s.spb }
    val ended get() = track?.let { it.playbackHeadPosition >= frames - 1 } ?: false

    private fun both(f: (AudioTrack) -> Unit) { track?.let(f); vocal?.let(f) }
    fun play() {
        if (track == null) { wantPlay = true; return }
        if (ended) both { it.stop(); it.reloadStaticData() }
        both { it.play() }
    }
    fun pause() { wantPlay = false; both { if (it.playState == AudioTrack.PLAYSTATE_PLAYING) it.pause() } }
    fun replay() { if (track == null) { wantPlay = true; return }; both { it.stop(); it.reloadStaticData() }; both { it.play() } }
    fun stop() { wantPlay = false; both { runCatching { it.stop() } } }
    private fun release() { both { it.release() }; track = null; vocal = null }
}

// ---------------- sound effects ----------------

/** Short effects are synthesized once into small WAV files, then played with SoundPool for low latency. */
class Sfx(private val context: Context) {
    private val sr = 22050
    private val pool = SoundPool.Builder().setMaxStreams(8)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val ids = java.util.concurrent.ConcurrentHashMap<String, Int>()
    var volume = 1f

    fun prepare() = Executors.newSingleThreadExecutor().execute {
        val dir = File(context.cacheDir, "sfx-v1").apply { mkdirs() }
        fun make(name: String, secs: Double, draw: Mix.() -> Unit) {
            val f = File(dir, "$name.wav")
            if (!f.exists()) writeWav(f, Mix(sr, secs).apply(draw).toPcm())
            ids[name] = pool.load(f.path, 1)
        }
        make("pop", 0.2) { var ph = 0.0; for (k in 0 until (0.12 * sr).toInt()) { val t = k.toDouble() / sr; ph += TAU * 400 * 3.0.pow(t / 0.08) / sr; buf[k] += (sin(ph) * 0.3 * exp(-t * 30)).toFloat() } }
        make("correct", 0.8) { listOf(72, 76, 79, 84).forEachIndexed { i, m -> marimba(i * 0.09, mtof(m.toDouble()), 0.4, 0.3) } }
        make("wrong", 0.45) { var ph = 0.0; for (k in 0 until (0.38 * sr).toInt()) { val t = k.toDouble() / sr; ph += TAU * 330 * (180.0 / 330).pow(t / 0.3) / sr; buf[k] += ((2 / PI) * kotlin.math.asin(sin(ph)) * 0.25 * exp(-t * 9)).toFloat() } }
        make("sparkle", 0.7) { listOf(0, 4, 7, 12, 16, 19).forEachIndexed { i, s -> marimba(i * 0.05, mtof(84.0 + s), 0.2, 0.12) } }
        make("cheer", 1.9) {
            listOf(67, 72, 76, 79, 84, 88).forEachIndexed { i, m -> marimba(i * 0.07, mtof(m.toDouble()), 0.5, 0.25) }
            for (i in 0 until 8) ta(0.45 + i * 0.12 + Random.nextDouble() * 0.03, 0.25, 1800 + Random.nextDouble() * 800)
            dhum(0.45, 0.5); dhum(0.93, 0.5)
        }
        make("giggle", 0.6) { for (i in 0 until 5) { var ph = 0.0; val s0 = (i * 0.09 * sr).toInt(); for (k in 0 until (0.08 * sr).toInt()) { val t = k.toDouble() / sr; ph += TAU * (900 - i * 60) * ((600.0 - i * 50) / (900 - i * 60)).pow(t / 0.07) / sr; buf[s0 + k] += (sin(ph) * 0.15 * min(1.0, t / 0.01) * exp(-t * 40)).toFloat() } } }
        make("trumpet", 0.6) {
            val lp = Biquad.lowpass(1400.0, 0.7, sr); var ph = 0.0
            for (k in 0 until (0.5 * sr).toInt()) { val t = k.toDouble() / sr; val f = if (t < 0.15) 220 + 110 * t / 0.15 else 330 - 30 * min(1.0, (t - 0.15) / 0.25); ph = (ph + f / sr) % 1.0; buf[k] += (lp.run(ph * 2 - 1) * 0.2 * min(1.0, t / 0.05) * exp(-t * 6)).toFloat() }
        }
        for (m in 60..96) make("tap$m", 0.45) { marimba(0.0, mtof(m.toDouble()), 0.3, 0.3) }
    }

    fun play(name: String, rate: Float = 1f) { ids[name]?.let { pool.play(it, volume, volume, 1, 0, rate) } }
    fun tap(midi: Int = 72) = play("tap${midi.coerceIn(60, 96)}")
    fun letterNote(i: Int) = tap(60 + MOHANAM[i % 5] + 12 * ((i % 10) / 5) + 12)

    private fun writeWav(f: File, pcm: ShortArray) {
        val data = pcm.size * 2
        val bb = ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray()); bb.putInt(36 + data); bb.put("WAVE".toByteArray())
        bb.put("fmt ".toByteArray()); bb.putInt(16); bb.putShort(1); bb.putShort(1); bb.putInt(sr); bb.putInt(sr * 2); bb.putShort(2); bb.putShort(16)
        bb.put("data".toByteArray()); bb.putInt(data); pcm.forEach { bb.putShort(it) }
        FileOutputStream(f).use { it.write(bb.array()) }
    }
}
