package app.aksharathota.kids.audio

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import app.aksharathota.kids.data.Bi
import java.util.Locale
import kotlin.math.max
import kotlin.math.sqrt

/** English + Telugu text-to-speech using the phone's own TTS engine (works offline once voices are installed). */
class Voice(context: Context) {
    private var ready = false
    private var tts: TextToSpeech? = null
    private val en = Locale("en", "IN"); private val te = Locale("te", "IN")
    var enabled = true
    var lang = "both" // both | en | te
    var hasTelugu = false; private set
    private var n = 0

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                hasTelugu = (tts?.isLanguageAvailable(te) ?: TextToSpeech.LANG_NOT_SUPPORTED) >= TextToSpeech.LANG_AVAILABLE
                if ((tts?.isLanguageAvailable(en) ?: -1) < TextToSpeech.LANG_AVAILABLE) tts?.language = Locale.US
            }
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) {}
            @Deprecated("Deprecated in Java") override fun onError(id: String?) {}
        })
    }

    /** Speak one phrase. letter = true means it is a letter name and is spoken even in Telugu-only mode. */
    fun say(text: String, telugu: Boolean = false, flush: Boolean = true, rate: Float = 0.9f, pitch: Float = 1.3f, letter: Boolean = false) {
        val t = tts ?: return
        if (!ready || !enabled || text.isBlank()) return
        if (telugu && (lang == "en" || !hasTelugu)) return // no Telugu voice: stay silent rather than mispronounce
        if (!telugu && lang == "te" && !letter) return
        t.language = if (telugu) te else en
        t.setSpeechRate(rate); t.setPitch(pitch)
        t.speak(text, if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, Bundle(), "u${n++}")
    }

    fun both(b: Bi) { say(b.en); say(b.te, telugu = true, flush = false) }
    fun stop() { tts?.stop() }
    fun shutdown() { tts?.shutdown() }
}

/**
 * Listen & repeat: detects that the child spoke by measuring microphone loudness.
 * Nothing is recorded, stored or sent. Requires RECORD_AUDIO permission.
 */
class VoiceDetector {
    @Volatile private var running = false
    private val main = Handler(Looper.getMainLooper())

    @android.annotation.SuppressLint("MissingPermission")
    fun listen(onLevel: (Float) -> Unit, onResult: (Boolean) -> Unit) {
        if (running) return
        val sr = 16000
        val size = max(AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT), 2048)
        val rec = try { AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size) } catch (e: Exception) { null }
        if (rec == null || rec.state != AudioRecord.STATE_INITIALIZED) { main.post { onResult(false) }; return }
        running = true
        Thread {
            val buf = ShortArray(1024); var noise = 0.0; var n = 0; var voiced = 0; val t0 = System.currentTimeMillis(); var ok = false
            rec.startRecording()
            while (running) {
                val got = rec.read(buf, 0, buf.size); if (got <= 0) continue
                var s = 0.0; for (i in 0 until got) { val x = buf[i] / 32768.0; s += x * x }
                val rms = sqrt(s / got); val el = System.currentTimeMillis() - t0
                if (el < 400) { noise += rms; n++ } else {
                    val floor = if (n > 0) noise / n else 0.01
                    if (rms > max(0.03, floor * 3)) voiced += 64
                    main.post { onLevel(rms.toFloat()) }
                }
                if (voiced > 450) { ok = true; break }
                if (el > 6000) break
            }
            runCatching { rec.stop() }; rec.release(); running = false
            main.post { onResult(ok) }
        }.start()
    }

    fun cancel() { running = false }
}
