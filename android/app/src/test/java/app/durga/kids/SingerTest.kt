package app.durga.kids

import app.durga.kids.audio.K
import app.durga.kids.audio.composeSong
import app.durga.kids.audio.renderSong
import app.durga.kids.audio.renderVocals
import app.durga.kids.audio.syllabify
import app.durga.kids.data.LETTERS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

class SingerTest {
    @Test fun telugu_syllables() {
        val s = syllabify("ఎర్ర ఎర్రని ఆపిల్ పండు,")
        // e-rra / e-rra-ni / aa-pil / pan-Du
        assertEquals(listOf("ఎ", "ర్ర", "ఎ", "ర్ర", "ని", "ఆ", "పి", "ప", "డు"), s.map { it.text })
        assertTrue("ఆపిల్ ends in l", s[6].coda.single().k == K.LIQ)
        assertTrue("పం has a nasal coda", s[7].coda.single().k == K.NASAL)
        assertTrue("ఎ before ర్ర is heavy (cluster)", s[0].heavy)
        assertTrue("ఆ is long", s[5].heavy)
        assertTrue(s[1].wordEnd && s[8].wordEnd)
        for (L in LETTERS) for (line in L.rhyme) {
            val n = syllabify(line).size
            assertTrue("${L.L}: '$line' has $n syllables", n in 4..20)
        }
    }

    @Test fun every_song_is_sung_and_previews() {
        val dir = File("../../build/song-previews").apply { mkdirs() }
        for (i in 0 until 26) {
            val s = composeSong(i)
            assertEquals("one note per syllable", s.melody.size, s.syls.size)
            assertTrue("notes stay in 4 lines", s.melody.all { it.beat >= 8.0 && it.beat + it.dur <= 40.0 + 1e-9 })
            assertTrue("singable range", s.melody.all { it.midi in 57..78 })
        }
        for (i in listOf(0, 1, 2, 3, 4, 5, 6)) { // one song of each style
            val s = composeSong(i)
            val voice = renderVocals(s, 32000); val music = renderSong(s, 32000)
            assertTrue("vocals not silent", voice.any { abs(it.toInt()) > 4000 })
            // loudness of the singing (vowels) vs. the gaps between lines
            val spb = s.spb
            fun rms(t0: Double, t1: Double): Double {
                val a = (t0 * 32000).toInt(); val b = (t1 * 32000).toInt(); var e = 0.0
                for (k in a until b) e += voice[k].toDouble() * voice[k]
                return sqrt(e / (b - a)) / 32768
            }
            val sung = rms(8.0 * spb, 40.0 * spb); val intro = rms(0.5, 8.0 * spb - 0.3)
            println("${'A' + i} ${s.style} ${s.raga.en}: ${s.melody.size} sung notes, vocal rms ${"%.3f".format(sung)}, intro ${"%.4f".format(intro)}")
            assertTrue("no singing in the intro", intro < 0.01)
            assertTrue("singing is audible", sung > 0.05)
            // the singer really sings the tune: autocorrelation pitch in the middle of each longer note
            var ok = 0; var total = 0
            for (nt in s.melody) {
                if (nt.dur * spb < 0.3) continue
                val mid = ((nt.beat + nt.dur * 0.6) * spb * 32000).toInt(); val w = 1600
                val want = 440.0 * Math.pow(2.0, (nt.midi - 69) / 12.0)
                var best = 0; var bestC = -1.0
                for (lag in (32000 / 900)..(32000 / 180)) {
                    var c = 0.0; var e1 = 0.0; var e2 = 0.0
                    for (k in mid until mid + w) { val a = voice[k].toDouble(); val b = voice[k + lag].toDouble(); c += a * b; e1 += a * a; e2 += b * b }
                    val nc = c / sqrt(e1 * e2 + 1e-9); if (nc > bestC) { bestC = nc; best = lag }
                }
                val got = 32000.0 / best
                val cents = 1200 * Math.log(got / want) / Math.log(2.0)
                // octave errors of the estimator are fine; the pitch class must match
                val pc = ((cents % 1200) + 1200) % 1200
                total++; if (pc < 60 || pc > 1140) ok++
            }
            println("   pitch on target: $ok / $total long notes; clipped samples: ${voice.count { abs(it.toInt()) > 32000 }}")
            assertTrue("sung pitch follows the melody", ok >= total * 0.8)
            val n = minOf(voice.size, music.size)
            writeWav(File(dir, "${'A' + i}-${s.style.en.replace(' ', '-')}.wav"), ShortArray(n) { k ->
                (music[k] * 0.8 + voice[k] * 1.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
            })
        }
    }

    @Test fun words_line_up_with_notes() {
        for (i in 0 until 26) assertEquals("letter ${'A' + i}", composeSong(i).melody.size, app.durga.kids.audio.songWords(i).sumOf { it.second })
    }

    /** Auto-tunes real recorded speech (build/tts-test/A/NN.wav, made with a PC voice) onto song A. */
    @Test fun speech_is_autotuned_onto_the_melody() {
        val dir = File("../../build/tts-test/A"); if (!dir.isDirectory) return
        val s = composeSong(0); val words = app.durga.kids.audio.songWords(0)
        val audio = words.indices.map { k ->
            val (x, r) = app.durga.kids.audio.readWav(File(dir, "%02d.wav".format(k)).readBytes())!!
            app.durga.kids.audio.resample(x, r, 32000) to words[k].second
        }
        val voice = app.durga.kids.audio.singSpeech(s, audio, 32000)!!
        val music = renderSong(s, 32000)
        // pitch check, same as for the synth singer
        val spb = s.spb; var ok = 0; var total = 0
        for (nt in s.melody) {
            if (nt.dur * spb < 0.3) continue
            val mid = ((nt.beat + nt.dur * 0.6) * spb * 32000).toInt(); val w = 1600
            val want = 440.0 * Math.pow(2.0, (nt.midi - 69) / 12.0)
            var best = 0; var bestC = -1.0
            for (lag in (32000 / 900)..(32000 / 150)) {
                var c = 0.0; var e1 = 0.0; var e2 = 0.0
                for (k in mid until mid + w) { val a = voice[k].toDouble(); val b = voice[k + lag].toDouble(); c += a * b; e1 += a * a; e2 += b * b }
                val nc = c / sqrt(e1 * e2 + 1e-9); if (nc > bestC) { bestC = nc; best = lag }
            }
            val pc = ((1200 * Math.log(32000.0 / best / want) / Math.log(2.0)) % 1200 + 1200) % 1200
            total++; if (pc < 60 || pc > 1140) ok++
        }
        println("TTS singer: pitch on target $ok / $total long notes")
        val n = minOf(voice.size, music.size)
        writeWav(File("../../build/song-previews/A-PC-voice-autotuned.wav"), ShortArray(n) { k -> (music[k] * 0.7 + voice[k] * 1.0).coerceIn(-32767.0, 32767.0).toInt().toShort() })
        writeWav(File("../../build/song-previews/A-PC-voice-only.wav"), voice)
        assertTrue("auto-tuned speech follows the melody", ok >= total * 0.75)
    }

    private fun writeWav(f: File, pcm: ShortArray, sr: Int = 32000) {
        val data = pcm.size * 2
        val bb = ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray()); bb.putInt(36 + data); bb.put("WAVE".toByteArray())
        bb.put("fmt ".toByteArray()); bb.putInt(16); bb.putShort(1); bb.putShort(1); bb.putInt(sr); bb.putInt(sr * 2); bb.putShort(2); bb.putShort(16)
        bb.put("data".toByteArray()); bb.putInt(data); pcm.forEach { bb.putShort(it) }
        f.writeBytes(bb.array())
    }
}
