package app.durga.kids.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import app.durga.kids.R
import java.util.concurrent.Executors
import kotlin.math.floor

/** Recorded songs (res/raw), A to Z: a little girl sings the letter's four rhyme lines twice. */
val RECORDINGS = intArrayOf(
    R.raw.song_a, R.raw.song_b, R.raw.song_c, R.raw.song_d, R.raw.song_e, R.raw.song_f, R.raw.song_g,
    R.raw.song_h, R.raw.song_i, R.raw.song_j, R.raw.song_k, R.raw.song_l, R.raw.song_m, R.raw.song_n,
    R.raw.song_o, R.raw.song_p, R.raw.song_q, R.raw.song_r, R.raw.song_s, R.raw.song_t, R.raw.song_u,
    R.raw.song_v, R.raw.song_w, R.raw.song_x, R.raw.song_y, R.raw.song_z,
)

/** Tempo the recordings were made at; the characters dance to it. */
private const val RECORDED_BPM = 110.0

/** When (in seconds) the 1st and 2nd singing of the rhyme start in a recording. Adjust here if a highlight is early or late. */
class Verses(val first: Double, val second: Double) {
    private val lineSecs get() = (second - first) / 4

    /** Rhyme line (0..3) being sung at [sec], or -1 in the intro and the ending. */
    fun lineAt(sec: Double): Int = when {
        sec < first -> -1
        sec < second -> floor((sec - first) / lineSecs).toInt().coerceIn(0, 3)
        else -> floor((sec - second) / lineSecs).toInt().let { if (it > 3) -1 else it }
    }
}

private val DEFAULT_VERSES = Verses(3.0, 18.0)
private val VERSES = mapOf('D' to Verses(3.0, 19.0), 'E' to Verses(3.0, 19.0), 'G' to Verses(3.0, 17.0),
    'H' to Verses(3.0, 19.0), 'L' to Verses(3.0, 19.0), 'V' to Verses(3.0, 19.0))
fun versesOf(index: Int) = VERSES['A' + index] ?: DEFAULT_VERSES

/**
 * Plays a letter's song. With [vocals] on it is the recorded, sung version; with [vocals] off it is the
 * synthesized band playing the letter's own tune, so children can sing by themselves.
 * All methods run on the main thread.
 */
class SongPlayer(private val context: Context) {
    private val exec = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val sr = 32000

    private var sung: MediaPlayer? = null
    private var sungEnded = false
    private var band: AudioTrack? = null
    private var bandFrames = 0
    private var wantBand = false // play the band as soon as it has been rendered
    private var bandLoading = -1

    private var index = -1
    private var song: Song? = null

    var volume = 1f; set(v) { field = v; applyVolume() }
    /** Switching stops the song; call [play] or [replay] to start the other version. */
    var vocals = true; set(v) { if (field != v) { stop(); field = v; if (!v) loadBand() } }

    private fun applyVolume() { sung?.setVolume(volume, volume); band?.setVolume(volume) }

    fun load(i: Int) {
        release()
        index = i; song = composeSong(i)
        sung = MediaPlayer.create(context, RECORDINGS[i], attrs, AudioManager.AUDIO_SESSION_ID_GENERATE)
            ?.apply { setOnCompletionListener { sungEnded = true } }
        applyVolume()
        if (!vocals) loadBand()
    }

    private fun loadBand() {
        val i = index; val s = song ?: return
        if (band != null || bandLoading == i) return
        bandLoading = i
        exec.execute {
            if (bandLoading != i) return@execute // the child already moved on
            val pcm = renderSong(s, sr)
            main.post {
                if (bandLoading != i) return@post
                bandLoading = -1
                band = AudioTrack.Builder().setAudioAttributes(attrs)
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.size * 2).build()
                    .also { it.write(pcm, 0, pcm.size) }
                bandFrames = pcm.size; applyVolume()
                if (wantBand) { wantBand = false; band?.play() }
            }
        }
    }

    private val seconds: Double get() =
        if (vocals) (sung?.currentPosition ?: 0) / 1000.0 else (band?.playbackHeadPosition ?: 0).toDouble() / sr

    /** Current position in beats. */
    fun beat(): Double = if (vocals) seconds * RECORDED_BPM / 60 else song?.let { seconds / it.spb } ?: 0.0

    /** Rhyme line at the current position, or -1. */
    fun line(): Int {
        if (vocals) return versesOf(index).lineAt(seconds)
        val s = song ?: return -1
        return floor((beat() - s.intro) / s.lineBeats).toInt().let { if (it in 0..3) it else -1 }
    }

    val ended: Boolean get() = if (vocals) sungEnded else band?.let { it.playbackHeadPosition >= bandFrames - 1 } ?: false

    fun play() {
        if (ended) { replay(); return }
        if (vocals) sung?.start()
        else { val b = band; if (b == null) { wantBand = true; loadBand() } else b.play() }
    }
    fun pause() {
        wantBand = false
        sung?.let { if (it.isPlaying) it.pause() }
        band?.let { if (it.playState == AudioTrack.PLAYSTATE_PLAYING) it.pause() }
    }
    fun replay() {
        if (vocals) { sungEnded = false; sung?.let { it.seekTo(0); it.start() } }
        else { val b = band; if (b == null) { wantBand = true; loadBand() } else { b.stop(); b.reloadStaticData(); b.play() } }
    }
    /** Stops and goes back to the start. */
    fun stop() {
        pause(); sungEnded = false
        sung?.seekTo(0)
        band?.let { it.stop(); it.reloadStaticData() }
    }
    fun release() {
        wantBand = false; bandLoading = -1; sungEnded = false
        sung?.release(); sung = null
        band?.release(); band = null
    }
}
