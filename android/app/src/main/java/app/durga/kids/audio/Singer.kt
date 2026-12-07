package app.durga.kids.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

/*
 * A small singing-voice synthesizer for Telugu lyrics.
 *
 * 1. syllabify() splits Telugu text into sung syllables (aksharas) and marks each one
 *    laghu (light) or guru (heavy) the way Telugu prosody does.
 * 2. renderVocals() sings those syllables on the song's notes with a formant synthesizer:
 *    a glottal-pulse voice through vowel resonances, plus noise for consonants, with
 *    portamento, vibrato and a child-like vocal tract. Fully offline, nothing recorded.
 */

enum class K { STOP, VSTOP, AFF, VAFF, NASAL, FRIC, LIQ, TAP, GLIDE, H }

/** A consonant: [hz] = burst / frication centre, [f] = formant locus (F1, F2, F3). */
class Ph(val k: K, val asp: Boolean = false, val hz: Double = 0.0, val f: DoubleArray = doubleArrayOf(300.0, 1500.0, 2500.0), val ch: Char = ' ')

/** A vowel: formant targets, optional glide target (diphthong), long or short. */
class Vow(val a: DoubleArray, val b: DoubleArray? = null, val long: Boolean = false)

/** One sung syllable. */
class Syl(val text: String, val onset: List<Ph>, val vowel: Vow) {
    val coda = ArrayList<Ph>()
    var heavy = vowel.long || vowel.b != null
    var wordEnd = false
}

private val VA = doubleArrayOf(780.0, 1300.0, 2700.0)
private val VAA = doubleArrayOf(900.0, 1350.0, 2800.0)
private val VI = doubleArrayOf(390.0, 2350.0, 3000.0)
private val VII = doubleArrayOf(330.0, 2600.0, 3200.0)
private val VU = doubleArrayOf(410.0, 980.0, 2650.0)
private val VUU = doubleArrayOf(360.0, 860.0, 2600.0)
private val VE = doubleArrayOf(520.0, 2100.0, 2850.0)
private val VEE = doubleArrayOf(470.0, 2300.0, 2950.0)
private val VO = doubleArrayOf(540.0, 960.0, 2700.0)
private val VOO = doubleArrayOf(480.0, 880.0, 2650.0)

private val V_A = Vow(VA)
private const val VIRAMA = '్'

/** Independent vowels and vowel signs → vowel. */
private fun vowelOf(c: Char): Vow? = when (c) {
    'అ' -> Vow(VA); 'ఆ', 'ా' -> Vow(VAA, long = true)
    'ఇ', 'ి' -> Vow(VI); 'ఈ', 'ీ' -> Vow(VII, long = true)
    'ఉ', 'ు' -> Vow(VU); 'ఊ', 'ూ' -> Vow(VUU, long = true)
    'ఋ', 'ృ' -> Vow(VU) // ఋ / ృ: sung as "ru"
    'ఎ', 'ె' -> Vow(VE); 'ఏ', 'ే' -> Vow(VEE, long = true)
    'ఐ', 'ై' -> Vow(VA, VI, true)
    'ఒ', 'ొ' -> Vow(VO); 'ఓ', 'ో' -> Vow(VOO, long = true)
    'ఔ', 'ౌ' -> Vow(VA, VU, true)
    else -> null
}
private fun isVowelSign(c: Char) = c in 'ా'..'ౌ' && c != VIRAMA
private fun isIndepVowel(c: Char) = c in 'అ'..'ఔ'

private val L_VEL = doubleArrayOf(250.0, 1900.0, 2500.0)
private val L_PAL = doubleArrayOf(250.0, 2200.0, 2900.0)
private val L_RET = doubleArrayOf(250.0, 1650.0, 2100.0)
private val L_DEN = doubleArrayOf(250.0, 1650.0, 2600.0)
private val L_LAB = doubleArrayOf(250.0, 950.0, 2300.0)

/** Telugu consonant letters → phone. */
private fun consOf(c: Char): Ph? = when (c) {
    'క' -> Ph(K.STOP, false, 2100.0, L_VEL, c); 'ఖ' -> Ph(K.STOP, true, 2100.0, L_VEL, c)
    'గ' -> Ph(K.VSTOP, false, 2000.0, L_VEL, c); 'ఘ' -> Ph(K.VSTOP, true, 2000.0, L_VEL, c)
    'ఙ' -> Ph(K.NASAL, f = doubleArrayOf(260.0, 2000.0, 2500.0), ch = c)
    'చ' -> Ph(K.AFF, false, 3900.0, L_PAL, c); 'ఛ' -> Ph(K.AFF, true, 3900.0, L_PAL, c)
    'జ' -> Ph(K.VAFF, false, 3600.0, L_PAL, c); 'ఝ' -> Ph(K.VAFF, true, 3600.0, L_PAL, c)
    'ఞ' -> Ph(K.NASAL, f = doubleArrayOf(260.0, 2100.0, 2700.0), ch = c)
    'ట' -> Ph(K.STOP, false, 2700.0, L_RET, c); 'ఠ' -> Ph(K.STOP, true, 2700.0, L_RET, c)
    'డ' -> Ph(K.VSTOP, false, 2600.0, L_RET, c); 'ఢ' -> Ph(K.VSTOP, true, 2600.0, L_RET, c)
    'ణ' -> Ph(K.NASAL, f = doubleArrayOf(260.0, 1700.0, 2100.0), ch = c)
    'త' -> Ph(K.STOP, false, 4200.0, L_DEN, c); 'థ' -> Ph(K.STOP, true, 4200.0, L_DEN, c)
    'ద' -> Ph(K.VSTOP, false, 3600.0, L_DEN, c); 'ధ' -> Ph(K.VSTOP, true, 3600.0, L_DEN, c)
    'న' -> Ph(K.NASAL, f = doubleArrayOf(260.0, 1550.0, 2600.0), ch = c)
    'ప' -> Ph(K.STOP, false, 900.0, L_LAB, c); 'ఫ' -> Ph(K.FRIC, false, 1800.0, L_LAB, c)
    'బ' -> Ph(K.VSTOP, false, 900.0, L_LAB, c); 'భ' -> Ph(K.VSTOP, true, 900.0, L_LAB, c)
    'మ' -> Ph(K.NASAL, f = doubleArrayOf(260.0, 1000.0, 2400.0), ch = c)
    'య' -> Ph(K.GLIDE, f = doubleArrayOf(290.0, 2350.0, 3000.0), ch = c)
    'ర', 'ఱ' -> Ph(K.TAP, f = doubleArrayOf(420.0, 1400.0, 1800.0), ch = c)
    'ల' -> Ph(K.LIQ, f = doubleArrayOf(360.0, 1250.0, 2700.0), ch = c)
    'ళ', 'ఴ' -> Ph(K.LIQ, f = doubleArrayOf(360.0, 1400.0, 2100.0), ch = c)
    'వ' -> Ph(K.GLIDE, f = doubleArrayOf(320.0, 1050.0, 2300.0), ch = c)
    'శ' -> Ph(K.FRIC, false, 3300.0, L_PAL, c); 'ష' -> Ph(K.FRIC, false, 2900.0, L_RET, c)
    'స' -> Ph(K.FRIC, false, 6200.0, L_DEN, c)
    'హ' -> Ph(K.H, ch = c)
    else -> null
}

private val NASAL_N = Ph(K.NASAL, f = doubleArrayOf(260.0, 1550.0, 2600.0), ch = 'న')
private val NASAL_M = Ph(K.NASAL, f = doubleArrayOf(260.0, 1000.0, 2400.0), ch = 'మ')

/** Splits a line of Telugu into sung syllables. Punctuation and spaces end words. */
fun syllabify(line: String): List<Syl> {
    val out = ArrayList<Syl>()
    val onset = ArrayList<Ph>(); val txt = StringBuilder()
    var i = 0
    fun endWord() { out.lastOrNull()?.wordEnd = true }
    while (i < line.length) {
        val c = line[i]
        val cons = consOf(c)
        when {
            cons != null -> {
                onset.add(cons); txt.append(c); i++
                if (i < line.length && line[i] == VIRAMA) {
                    txt.append(VIRAMA); i++
                    if (i < line.length && consOf(line[i]) != null) continue // conjunct: keep collecting
                    // a dead consonant at the end of a word closes the previous syllable
                    out.lastOrNull()?.let { it.coda.addAll(onset); it.heavy = true } ?: run { out.add(Syl(txt.toString(), onset.toList(), V_A)) }
                    onset.clear(); txt.clear(); continue
                }
                var v = V_A
                if (i < line.length && isVowelSign(line[i])) { v = vowelOf(line[i]) ?: V_A; if (line[i] == 'ృ') onset.add(consOf('ర')!!); txt.append(line[i]); i++ }
                if (onset.size >= 2) out.lastOrNull()?.let { if (!it.wordEnd) it.heavy = true } // a cluster makes the previous syllable heavy
                out.add(Syl(txt.toString(), onset.toList(), v)); onset.clear(); txt.clear()
            }
            isIndepVowel(c) -> { out.add(Syl(c.toString(), emptyList(), vowelOf(c) ?: V_A)); i++ }
            c == 'ం' || c == 'ఁ' -> { // anusvara: nasal coda (m at the end of a word)
                out.lastOrNull()?.let { s ->
                    val wordFinal = i + 1 >= line.length || !(line[i + 1] in 'ఀ'..'౿')
                    val next = if (i + 1 < line.length) consOf(line[i + 1]) else null
                    val labial = next?.f === L_LAB || next?.ch == 'మ'
                    s.coda.add(if (wordFinal || labial) NASAL_M else NASAL_N); s.heavy = true
                }
                i++
            }
            c == 'ః' -> { out.lastOrNull()?.let { it.coda.add(Ph(K.H)); it.heavy = true }; i++ }
            c in 'ఀ'..'౿' -> i++
            else -> { endWord(); i++ }
        }
    }
    endWord()
    return out
}

// ---------------- formant voice ----------------

private class Reso {
    var a = 1.0; var b = 0.0; var c = 0.0; var y1 = 0.0; var y2 = 0.0
    fun set(f: Double, bw: Double, sr: Int) {
        val t = 1.0 / sr; c = -exp(-2 * PI * bw * t); b = 2 * exp(-PI * bw * t) * cos(2 * PI * f * t); a = 1 - b - c
    }
    fun run(x: Double): Double { val y = a * x + b * y1 + c * y2; y2 = y1; y1 = y; return y }
}

/** Derivative of the Rosenberg glottal pulse: the "buzz" of the vocal folds. */
private fun glottal(p: Double): Double {
    val tp = 0.42; val tn = 0.16
    return when {
        p < tp -> sin(PI * p / tp) * (PI / (2 * tp))
        p < tp + tn -> -sin(PI * (p - tp) / (2 * tn)) * (PI / (2 * tn))
        else -> 0.0
    }
}

private fun consDur(p: Ph) = when (p.k) {
    K.STOP -> if (p.asp) 0.095 else 0.07; K.VSTOP -> if (p.asp) 0.085 else 0.06
    K.AFF -> 0.09; K.VAFF -> 0.075; K.NASAL -> 0.07; K.FRIC -> 0.1
    K.LIQ -> 0.055; K.TAP -> 0.035; K.GLIDE -> 0.05; K.H -> 0.06
}

/** Sings [song]'s syllables on its melody. Returns 16-bit mono PCM the same length as the backing track. */
fun renderVocals(song: Song, sr: Int = 32000): ShortArray {
    val spb = song.spb
    val mix = Mix(sr, song.total * spb + 2.5)
    val out = mix.buf
    val hop = 64; val fr = sr.toDouble() / hop
    val nF = out.size / hop + 2
    val tF1 = DoubleArray(nF) { 500.0 }; val tF2 = DoubleArray(nF) { 1500.0 }; val tF3 = DoubleArray(nF) { 2600.0 }
    val tAv = DoubleArray(nF); val tAn = DoubleArray(nF); val tAf = DoubleArray(nF); val tFz = DoubleArray(nF) { 4000.0 }
    val tF0 = DoubleArray(nF) { mtof(song.root + 7.0) }; val tVib = DoubleArray(nF); val tNas = DoubleArray(nF)

    fun span(a: Double, b: Double, f: (Int) -> Unit) {
        val i0 = max(0, (a * fr).roundToInt()); val i1 = min(nF, (b * fr).roundToInt()); for (i in i0 until i1) f(i)
    }
    fun form(i: Int, f: DoubleArray) { tF1[i] = f[0]; tF2[i] = f[1]; tF3[i] = f[2] }
    fun silence(a: Double, b: Double) = span(a, b) { tAv[it] = 0.0; tAn[it] = 0.0; tAf[it] = 0.0; tNas[it] = 0.0 }

    /** Renders consonant [p] in [t0, t0+d); [v] is the vowel it leads into; [closureOnly] for the first half of a geminate. */
    fun cons(p: Ph, t0: Double, d: Double, v: DoubleArray, closureOnly: Boolean = false) {
        val t1 = t0 + d
        span(t0, t1) { tNas[it] = 0.0; tAn[it] = 0.0; tAf[it] = 0.0 }
        when (p.k) {
            K.STOP, K.VSTOP -> {
                val voiced = p.k == K.VSTOP
                val cl = if (closureOnly) d else d * (if (p.asp) 0.55 else 0.75)
                span(t0, t0 + cl) { tAv[it] = if (voiced) 0.12 else 0.0; form(it, p.f) }
                if (!closureOnly) {
                    span(t0 + cl, t0 + cl + 0.008) { tAf[it] = if (voiced) 0.45 else 1.0; tFz[it] = p.hz; tAv[it] = if (voiced) 0.3 else 0.0; form(it, p.f) }
                    span(t0 + cl + 0.008, t1) {
                        if (p.asp) { tAn[it] = 0.45; tAv[it] = if (voiced) 0.35 else 0.0 } else { tAn[it] = 0.12; tAv[it] = if (voiced) 0.8 else 0.25 }
                        form(it, v)
                    }
                }
            }
            K.AFF, K.VAFF -> {
                val voiced = p.k == K.VAFF; val cl = d * 0.35
                span(t0, t0 + cl) { tAv[it] = if (voiced) 0.12 else 0.0; form(it, p.f) }
                if (!closureOnly) span(t0 + cl, t1) { tAf[it] = 0.55; tFz[it] = p.hz; tAv[it] = if (voiced) 0.35 else 0.0; tAn[it] = if (p.asp) 0.3 else 0.0; form(it, p.f) }
            }
            K.NASAL -> span(t0, t1) { tAv[it] = 0.6; tNas[it] = 1.0; form(it, p.f) }
            K.FRIC -> span(t0, t1) { tAv[it] = 0.0; tAf[it] = 0.5; tFz[it] = p.hz; form(it, v) }
            K.LIQ -> span(t0, t1) { tAv[it] = 0.75; form(it, p.f) }
            K.TAP -> {
                span(t0, t1) { tAv[it] = 0.75; form(it, p.f) }
                span(t0 + d * 0.35, t0 + d * 0.65) { tAv[it] = 0.28 }
            }
            K.GLIDE -> span(t0, t1) { tAv[it] = 0.8; form(it, p.f) }
            K.H -> span(t0, t1) { tAv[it] = 0.08; tAn[it] = 0.6; form(it, v) }
        }
    }

    val notes = song.melody; val syls = song.syls
    var prevStart = -1.0
    for (k in notes.indices) {
        val nt = notes[k]; val sy = syls[k]
        val t = nt.beat * spb; val d = nt.dur * spb
        val next = notes.getOrNull(k + 1)
        val legato = next != null && (next.beat - (nt.beat + nt.dur)) < 0.01
        val end = if (legato) t + d else t + d - min(0.06, d * 0.15)
        val f0 = mtof(nt.midi.toDouble())

        // onset consonants, slightly ahead of the beat so the vowel lands on it
        val wants = sy.onset.map { consDur(it) }
        val budget = min(0.16, d * 0.42)
        val scale = min(1.0, budget / max(1e-6, wants.sum()))
        val on = wants.sum() * scale
        val start = max(if (prevStart < 0) t - on * 0.5 else prevStart + 0.05, t - on * 0.5)
        var cur = start
        val v0 = sy.vowel.a
        // pitch: hold this note from its onset until the next one
        val pEnd = next?.let { it.beat * spb } ?: (t + d + 0.3)
        span(start, pEnd) { tF0[it] = f0 }
        span(start, start + 0.035) { tF0[it] = f0 * 0.972 } // little scoop up into the note
        if (d > 0.36) span(t + 0.16, end) { tVib[it] = 0.0075 }

        sy.onset.forEachIndexed { j, p ->
            val dd = wants[j] * scale
            val gem = sy.onset.getOrNull(j + 1)?.ch == p.ch && (p.k == K.STOP || p.k == K.VSTOP || p.k == K.AFF || p.k == K.VAFF)
            cons(p, cur, dd, v0, closureOnly = gem); cur += dd
        }
        // vowel (and coda)
        val codaD = if (sy.coda.isEmpty()) 0.0 else min(0.12, (end - cur) * 0.3)
        val vEnd = end - codaD
        span(cur, vEnd) { i ->
            val x = (i / fr - cur) / max(1e-6, vEnd - cur)
            tAv[i] = 1.0; tAn[i] = 0.025; tAf[i] = 0.0; tNas[i] = 0.0
            form(i, if (sy.vowel.b != null && x > 0.5) sy.vowel.b else v0)
        }
        var cc = vEnd
        for (p in sy.coda) { val dd = codaD / sy.coda.size; cons(p, cc, dd, v0, closureOnly = p.k == K.STOP || p.k == K.VSTOP); cc += dd }
        if (!legato) {
            // gentle release, then breathe
            span(end - 0.05, end) { tAv[it] = tAv[it] * 0.5 }
            silence(end, next?.let { it.beat * spb - 0.1 } ?: (end + 2.0))
        }
        prevStart = t
    }

    // ---- synthesis ----
    val r1 = Reso(); val r2 = Reso(); val r3 = Reso(); val r4 = Reso()
    val child = 1.12
    var F1 = 500.0; var F2 = 1500.0; var F3 = 2600.0
    var av = 0.0; var an = 0.0; var af = 0.0; var lf = ln(tF0[0]); var vib = 0.0; var nas = 0.0
    var ph = 0.0; var vph = 0.0; var tilt = 0.0; var ic1 = 0.0; var ic2 = 0.0
    val rnd = Random(song.root * 131 + song.bpm)
    val kF = 1 - exp(-1 / (fr * 0.016)); val kA = 1 - exp(-1 / (fr * 0.005)); val kP = 1 - exp(-1 / (fr * 0.028))
    val kV = 1 - exp(-1 / (fr * 0.12)); val kN = 1 - exp(-1 / (fr * 0.01))
    for (f in 0 until nF) {
        F1 += (tF1[f] * child - F1) * kF; F2 += (tF2[f] * child - F2) * kF; F3 += (min(3800.0, tF3[f] * child) - F3) * kF
        av += (tAv[f] - av) * kA; an += (tAn[f] - an) * kA; af += (tAf[f] - af) * 0.75
        lf += (ln(tF0[f]) - lf) * kP; vib += (tVib[f] - vib) * kV; nas += (tNas[f] - nas) * kN
        r1.set(F1, 80.0 * (1 + nas), sr); r2.set(F2, 100.0 * (1 + 1.5 * nas), sr); r3.set(F3, 160.0, sr); r4.set(4300.0, 280.0, sr)
        val g = tan(PI * min(tFz[f], sr * 0.42) / sr); val kq = 0.5
        val a1 = 1 / (1 + g * (g + kq)); val a2 = g * a1; val a3 = g * a2
        val f0 = exp(lf); val nasAtt = 1 - 0.45 * nas
        for (j in 0 until hop) {
            val i = f * hop + j; if (i >= out.size) break
            vph += 5.6 / sr
            ph += f0 * (1 + vib * sin(2 * PI * vph) + (rnd.nextDouble() - 0.5) * 0.003) / sr
            if (ph >= 1) ph -= 1
            val nz = rnd.nextDouble() * 2 - 1
            val src = glottal(ph) * av * 0.3 + nz * (an + av * 0.015) * 0.9
            tilt += (src - tilt) * 0.6
            val y = r4.run(r3.run(r2.run(r1.run(tilt)))) * nasAtt
            val v3 = nz - ic2; val v1 = a1 * ic1 + a2 * v3; val v2 = ic2 + a2 * ic1 + a3 * v3
            ic1 = 2 * v1 - ic1; ic2 = 2 * v2 - ic2
            out[i] = (y * 0.6 + v1 * af * 0.35).toFloat()
        }
    }
    return mix.toPcm()
}
