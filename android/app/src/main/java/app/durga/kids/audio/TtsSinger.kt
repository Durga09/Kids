package app.durga.kids.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Clear sung words: the phone's own Telugu text-to-speech voice says each word of the rhyme,
 * then the app "auto-tunes" it onto the melody with TD-PSOLA:
 *   - each word is split into its syllables (vowel nuclei in the loudness curve),
 *   - consonants keep their natural speed so they stay clear,
 *   - vowels are stretched to the note length and re-pitched to the note, keeping the
 *     voice's own formants (so it still sounds like words, not chipmunks).
 * The words are cached on disk, so a song is synthesized once and then works offline.
 */

/** Words of a letter's rhyme, in order, each with its syllable count (these line up with Song.syls). */
fun songWords(index: Int): List<Pair<String, Int>> =
    app.durga.kids.data.LETTERS[((index % 26) + 26) % 26].rhyme.flatMap { line ->
        line.split(' ', ' ').map { w -> w.filter { it in 'ఀ'..'౿' } }.filter { it.isNotEmpty() }.map { it to syllabify(it).size }
    }.filter { it.second > 0 }

/** Uses a separate TextToSpeech instance to render Telugu words to WAV files in the cache. */
class SpeechBank(context: Context) {
    private val dir = File(context.cacheDir, "sing-tts-v1").apply { mkdirs() }
    private val init = CountDownLatch(1)
    @Volatile private var ok = false
    private val done = ConcurrentHashMap<String, CountDownLatch>()
    private val failed = ConcurrentHashMap.newKeySet<String>()
    private var n = 0
    private lateinit var tts: TextToSpeech

    init {
        tts = TextToSpeech(context.applicationContext) { st ->
            ok = st == TextToSpeech.SUCCESS && runCatching { setup() }.getOrDefault(false)
            init.countDown()
        }
    }

    private fun setup(): Boolean {
        val te = Locale("te", "IN")
        if (tts.isLanguageAvailable(te) < TextToSpeech.LANG_AVAILABLE) return false
        tts.language = te
        // prefer an installed, offline Telugu voice
        tts.voices?.filter { it.locale.language == "te" && !it.isNetworkConnectionRequired && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features }
            ?.maxByOrNull { it.quality }?.let { tts.voice = it }
        tts.setSpeechRate(0.8f); tts.setPitch(1.05f)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { done[id]?.countDown() }
            @Deprecated("Deprecated in Java") override fun onError(id: String?) { id?.let { failed.add(it) }; done[id]?.countDown() }
            override fun onError(id: String?, code: Int) { id?.let { failed.add(it) }; done[id]?.countDown() }
        })
        return true
    }

    fun available(): Boolean { init.await(8, TimeUnit.SECONDS); return ok }

    private fun fileFor(w: String) = File(dir, "w_" + Integer.toHexString(w.hashCode()) + "_" + w.length + ".wav")

    /** WAV files for [words] in order (synthesizing the missing ones), or null if Telugu TTS is unavailable. */
    @Synchronized fun files(words: List<String>, timeoutMs: Long = 30000): List<File>? {
        if (!available()) return null
        val waits = ArrayList<Triple<String, File, File>>() // id, tmp, final
        for (w in words.distinct()) {
            val f = fileFor(w); if (f.exists() && f.length() > 2000) continue
            val id = "sing${n++}"; val tmp = File(f.path + ".tmp"); done[id] = CountDownLatch(1)
            if (tts.synthesizeToFile(w, Bundle(), tmp, id) != TextToSpeech.SUCCESS) return null
            waits += Triple(id, tmp, f)
        }
        val deadline = System.currentTimeMillis() + timeoutMs
        for ((id, tmp, f) in waits) {
            val left = deadline - System.currentTimeMillis()
            if (left <= 0 || done[id]?.await(left, TimeUnit.MILLISECONDS) != true || id in failed) return null
            done.remove(id); if (!tmp.renameTo(f)) return null
        }
        return words.map { fileFor(it) }.takeIf { l -> l.all { it.exists() } }
    }
}

// ---------------- WAV + resampling ----------------

/** Reads a 16-bit PCM WAV into mono floats. */
fun readWav(bytes: ByteArray): Pair<FloatArray, Int>? {
    if (bytes.size < 44 || String(bytes, 0, 4, Charsets.US_ASCII) != "RIFF") return null
    val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    var p = 12; var ch = 1; var sr = 0; var bits = 16
    while (p + 8 <= bytes.size) {
        val id = String(bytes, p, 4, Charsets.US_ASCII); var len = bb.getInt(p + 4); val body = p + 8
        if (len < 0 || len > bytes.size - body) len = bytes.size - body
        if (id == "fmt ") { ch = max(1, bb.getShort(body + 2).toInt()); sr = bb.getInt(body + 4); bits = bb.getShort(body + 14).toInt() }
        else if (id == "data") {
            if (bits != 16 || sr <= 0) return null
            val n = len / 2 / ch
            return FloatArray(n) { i -> var s = 0f; for (c in 0 until ch) s += bb.getShort(body + (i * ch + c) * 2) / 32768f; s / ch } to sr
        }
        p = body + len + (len and 1)
    }
    return null
}

fun resample(x: FloatArray, from: Int, to: Int): FloatArray {
    if (from == to) return x
    val n = (x.size.toLong() * to / from).toInt(); val step = from.toDouble() / to
    return FloatArray(n) { i -> val t = i * step; val k = t.toInt(); val f = (t - k).toFloat(); if (k + 1 < x.size) x[k] * (1 - f) + x[k + 1] * f else x[min(k, x.size - 1)] }
}

// ---------------- analysis ----------------

private class Mark(val pos: Int, val per: Int, val voiced: Boolean)
private class Seg(val a: Int, val b: Int, val va: Int, val vb: Int)

/** One analysed word: trimmed samples, pitch marks and syllable segments. */
private class Word(val x: FloatArray, val marks: List<Mark>, val segs: List<Seg>, val gain: Double)

private fun analyse(raw: FloatArray, sylls: Int, sr: Int): Word {
    // ---- trim silence ----
    val fr = sr / 100 // 10 ms frames
    fun rmsAt(x: FloatArray, f: Int): Double { var e = 0.0; val a = f * fr; val b = min(x.size, a + fr); for (i in a until b) e += x[i] * x[i]; return sqrt(e / max(1, b - a)) }
    val nf0 = max(1, raw.size / fr)
    val env0 = DoubleArray(nf0) { rmsAt(raw, it) }; val pk0 = env0.max()
    val first = env0.indexOfFirst { it > pk0 * 0.04 }.coerceAtLeast(0); val last = env0.indexOfLast { it > pk0 * 0.04 }.coerceAtLeast(first)
    val x = raw.copyOfRange(max(0, (first - 2) * fr), min(raw.size, (last + 3) * fr))

    // ---- pitch track at 8 kHz ----
    val dec = max(1, sr / 8000); val y = FloatArray(x.size / dec) { i -> var s = 0f; for (k in 0 until dec) s += x[i * dec + k]; s / dec }
    val ysr = sr / dec; val hop = ysr / 200; val win = ysr * 3 / 100
    val nf = max(1, (y.size - win) / hop + 1)
    val f0 = DoubleArray(nf); val vo = BooleanArray(nf); val en = DoubleArray(nf)
    val lagLo = ysr / 450; val lagHi = ysr / 75
    for (f in 0 until nf) {
        val a = f * hop; var e0 = 0.0
        for (i in a until min(y.size, a + win)) e0 += y[i] * y[i]
        en[f] = e0
        val cor = DoubleArray(lagHi + 1); var best = 0.0
        for (lag in lagLo..lagHi) {
            var c = 0.0; var e1 = 0.0; var e2 = 0.0
            for (i in a until a + win) { if (i + lag >= y.size) break; val p = y[i].toDouble(); val q = y[i + lag].toDouble(); c += p * q; e1 += p * p; e2 += q * q }
            cor[lag] = c / sqrt(e1 * e2 + 1e-12); if (cor[lag] > best) best = cor[lag]
        }
        // smallest lag close to the best avoids octave-down errors
        val lag = (lagLo..lagHi).firstOrNull { cor[it] >= best * 0.9 && (it == lagHi || cor[it] >= cor[it + 1]) } ?: lagLo
        f0[f] = ysr.toDouble() / lag; vo[f] = best > 0.5
    }
    val emax = en.max().coerceAtLeast(1e-12)
    for (f in 0 until nf) if (en[f] < emax * 0.003) vo[f] = false
    // median-smooth f0
    val f0s = DoubleArray(nf) { f -> doubleArrayOf(f0[max(0, f - 1)], f0[f], f0[min(nf - 1, f + 1)]).sorted()[1] }
    val hopS = hop * dec
    fun frameOf(s: Int) = (s / hopS).coerceIn(0, nf - 1)

    // ---- pitch marks ----
    val marks = ArrayList<Mark>()
    var t = 0; var prevV = false
    fun argmax(a: Int, b: Int): Int { var bi = a.coerceIn(0, x.size - 1); for (i in max(0, a)..min(x.size - 1, b)) if (x[i] > x[bi]) bi = i; return bi }
    while (t < x.size) {
        val f = frameOf(t)
        if (vo[f]) {
            val p = (sr / f0s[f]).roundToInt().coerceIn(sr / 450, sr / 75)
            var c = if (!prevV) argmax(t, t + p) else argmax(t - p / 5, t + p / 5)
            if (marks.isNotEmpty() && c - marks.last().pos < p / 2) c = marks.last().pos + p
            marks += Mark(c, p, true); t = c + p; prevV = true
        } else { val p = sr / 250; marks += Mark(t, p, false); t += p; prevV = false }
    }

    // ---- syllables: loudness peaks = vowel nuclei ----
    val nE = max(1, x.size / fr)
    val env = DoubleArray(nE) { f -> rmsAt(x, f) * (if (vo[frameOf(f * fr + fr / 2)]) 1.0 else 0.35) }
    val sm = DoubleArray(nE) { f -> (env[max(0, f - 1)] + 2 * env[f] + env[min(nE - 1, f + 1)]) / 4 }
    val peaks = ArrayList<Int>(); val minD = max(3, nE / (sylls * 2 + 1))
    val taken = BooleanArray(nE)
    repeat(sylls) {
        var bi = -1; for (f in 0 until nE) if (!taken[f] && (bi < 0 || sm[f] > sm[bi])) bi = f
        if (bi >= 0 && sm[bi] > 0) { peaks += bi; for (k in max(0, bi - minD)..min(nE - 1, bi + minD)) taken[k] = true }
    }
    peaks.sort()
    val cuts = ArrayList<Int>() // syllable boundaries in frames
    if (peaks.size == sylls) for (k in 0 until sylls - 1) { var m = peaks[k]; for (f in peaks[k]..peaks[k + 1]) if (sm[f] < sm[m]) m = f; cuts += m }
    else for (k in 1 until sylls) cuts += nE * k / sylls // fallback: equal parts
    val bounds = listOf(0) + cuts.map { it * fr } + listOf(x.size)
    val segs = (0 until sylls).map { k ->
        val a = bounds[k]; val b = max(a + fr, bounds[k + 1])
        val pk = if (peaks.size == sylls) peaks[k] else (a / fr + b / fr) / 2
        val thr = sm[pk.coerceIn(0, nE - 1)] * 0.45
        var va = pk; while (va > a / fr && sm[va - 1] > thr) va--
        var vb = pk; while (vb < min(nE - 1, b / fr - 1) && sm[vb + 1] > thr) vb++
        Seg(a, b, max(a, va * fr), min(b, (vb + 1) * fr))
    }
    var ve = 0.0; var vn = 0
    for (f in 0 until nE) if (vo[frameOf(f * fr)]) { ve += env[f] * env[f]; vn++ }
    val rms = if (vn > 0) sqrt(ve / vn) else 0.1
    return Word(x, marks, segs, 0.12 / max(rms, 1e-4))
}

// ---------------- re-synthesis ----------------

/**
 * Sings [song] using the spoken [words] (samples at [sr] + syllable count, in rhyme order).
 * Returns null if the words don't line up with the song's syllables.
 */
fun singSpeech(song: Song, words: List<Pair<FloatArray, Int>>, sr: Int = 32000): ShortArray? {
    if (words.sumOf { it.second } != song.melody.size) return null
    val spb = song.spb
    val mix = Mix(sr, song.total * spb + 2.5); val out = mix.buf
    val an = words.map { (x, n) -> analyse(x, n, sr) }
    val flat = an.flatMap { w -> w.segs.map { w to it } }
    val notes = song.melody
    val onsetMax = (0.12 * sr).toInt(); val codaMax = (0.10 * sr).toInt()
    val lead = IntArray(notes.size) { k -> val s = flat[k].second; min(s.va - s.a, onsetMax) }
    for (k in notes.indices) {
        val (w, s) = flat[k]; val nt = notes[k]; val next = notes.getOrNull(k + 1)
        val ns = (nt.beat * spb * sr).toInt()
        val os = ns - lead[k]
        val legato = next != null && next.beat - (nt.beat + nt.dur) < 0.01
        val oe = if (legato) (next!!.beat * spb * sr).toInt() - lead[k + 1] else ((nt.beat + nt.dur) * spb * sr).toInt() - sr / 25
        val total = max(sr / 20, oe - os)
        val A = (s.va - s.a).toDouble(); val V = max(1, s.vb - s.va).toDouble(); val C = (s.b - s.vb).toDouble()
        var A2 = min(A, onsetMax.toDouble()); var C2 = min(C, codaMax.toDouble()); var V2 = total - A2 - C2
        if (V2 < 0.05 * sr) { val sc = total / (A + V + C); A2 = A * sc; V2 = V * sc; C2 = C * sc }
        fun map(t: Double) = when {
            t < A2 -> s.a + t * (A / max(1.0, A2))
            t < A2 + V2 -> s.va + (t - A2) * (V / max(1.0, V2))
            else -> s.vb + (t - A2 - V2) * (C / max(1.0, C2))
        }
        val fNote = mtof(nt.midi.toDouble())
        val fPrev = if (k > 0 && notes[k - 1].beat + notes[k - 1].dur > nt.beat - 0.01) mtof(notes[k - 1].midi.toDouble()) else fNote * 0.97
        val long = nt.dur * spb > 0.4
        fun pitch(t: Double): Double {
            val sinceBeat = (t - lead[k]) / sr
            var f = if (sinceBeat < 0) fPrev else if (sinceBeat < 0.05) fPrev + (fNote - fPrev) * (sinceBeat / 0.05) else fNote
            if (long && sinceBeat > 0.18) f *= 1 + 0.006 * min(1.0, (sinceBeat - 0.18) / 0.2) * sin(2 * PI * 5.5 * sinceBeat)
            return f
        }
        // fade out the last few ms of a phrase
        val fadeFrom = if (legato) Double.MAX_VALUE else total - 0.05 * sr
        var t = 0.0; var mi = 0
        val marks = w.marks
        while (t < total) {
            val ti = map(t)
            while (mi + 1 < marks.size && abs(marks[mi + 1].pos - ti) <= abs(marks[mi].pos - ti)) mi++
            while (mi > 0 && abs(marks[mi - 1].pos - ti) < abs(marks[mi].pos - ti)) mi--
            val m = marks[mi]
            val pIn = m.per; val pOut = if (m.voiced) sr / pitch(t) else pIn.toDouble()
            val g = (if (m.voiced) min(1.6, pOut / pIn) else 1.0) * w.gain * (if (t > fadeFrom) max(0.0, 1 - (t - fadeFrom) / (0.05 * sr)) else 1.0)
            val c = os + t.roundToInt()
            for (j in -pIn until pIn) {
                val si = m.pos + j; val oi = c + j
                if (si < 0 || si >= w.x.size || oi < 0 || oi >= out.size) continue
                out[oi] += (w.x[si] * 0.5 * (1 + cos(PI * j / pIn)) * g).toFloat()
            }
            t += max(8.0, pOut)
        }
    }
    return mix.toPcm()
}
