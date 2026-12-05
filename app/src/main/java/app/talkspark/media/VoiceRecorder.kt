package app.talkspark.media

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.abs

/** 16 kHz mono PCM recorder for the Pacing lab, with WAV export and playback. Audio stays on the device. */
class VoiceRecorder(context: Context) {

    companion object { const val RATE = 16000 }

    data class RecState(val recording: Boolean = false, val seconds: Double = 0.0, val level: Float = 0f, val playing: Boolean = false)

    private val dir = File(context.cacheDir, "pacing").apply { mkdirs() }
    val wavFile: File get() = File(dir, "last.wav")

    private val _state = MutableStateFlow(RecState())
    val state: StateFlow<RecState> = _state.asStateFlow()

    @Volatile private var running = false
    private var thread: Thread? = null
    private var buffer = ByteArrayOutputStream()
    private var player: MediaPlayer? = null

    /** Starts recording. Caller must hold RECORD_AUDIO. Returns false if the mic can't be opened. */
    @SuppressLint("MissingPermission")
    fun start(maxSec: Int, onLimit: () -> Unit): Boolean {
        if (running) return true
        stopPlayback()
        val min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (min <= 0) return false
        val rec = try {
            AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, min * 4)
        } catch (e: Exception) { return false }
        if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); return false }
        try { rec.startRecording() } catch (e: Exception) { rec.release(); return false }
        buffer = ByteArrayOutputStream()
        running = true
        _state.value = RecState(recording = true)
        val maxBytes = maxSec * RATE * 2
        thread = Thread {
            val chunk = ByteArray(min)
            var total = 0
            var limitHit = false
            while (running) {
                val n = rec.read(chunk, 0, chunk.size)
                if (n <= 0) continue
                buffer.write(chunk, 0, n)
                total += n
                var peak = 0
                for (i in 0 until n / 2) {
                    val v = abs(((chunk[2 * i + 1].toInt() shl 8) or (chunk[2 * i].toInt() and 0xff)).toShort().toInt())
                    if (v > peak) peak = v
                }
                _state.value = RecState(true, total / (2.0 * RATE), peak / 32768f)
                if (total >= maxBytes) { running = false; limitHit = true }
            }
            try { rec.stop() } catch (_: Exception) { }
            rec.release()
            if (limitHit) onLimit()
        }.apply { name = "pacing-recorder"; start() }
        return true
    }

    /** Stops recording (blocking briefly) and returns the PCM16 bytes, also saved as a WAV for playback. */
    fun stop(): ByteArray? {
        val t = thread ?: return null
        running = false
        if (Thread.currentThread() != t) t.join(2000)
        thread = null
        val pcm = buffer.toByteArray()
        _state.value = RecState(false, pcm.size / (2.0 * RATE))
        if (pcm.isEmpty()) return null
        writeWav(pcm)
        return pcm
    }

    private fun writeWav(pcm: ByteArray) {
        RandomAccessFile(wavFile, "rw").use { f ->
            f.setLength(0)
            fun le32(v: Int) = byteArrayOf(v.toByte(), (v shr 8).toByte(), (v shr 16).toByte(), (v shr 24).toByte())
            fun le16(v: Int) = byteArrayOf(v.toByte(), (v shr 8).toByte())
            f.write("RIFF".toByteArray()); f.write(le32(36 + pcm.size)); f.write("WAVE".toByteArray())
            f.write("fmt ".toByteArray()); f.write(le32(16)); f.write(le16(1)); f.write(le16(1))
            f.write(le32(RATE)); f.write(le32(RATE * 2)); f.write(le16(2)); f.write(le16(16))
            f.write("data".toByteArray()); f.write(le32(pcm.size)); f.write(pcm)
        }
    }

    fun play() {
        if (!wavFile.exists() || running) return
        stopPlayback()
        try {
            player = MediaPlayer().apply {
                setDataSource(wavFile.absolutePath)
                setOnCompletionListener { stopPlayback() }
                prepare(); start()
            }
            _state.value = _state.value.copy(playing = true)
        } catch (e: Exception) { stopPlayback() }
    }

    fun stopPlayback() {
        player?.let { p -> try { p.stop() } catch (_: Exception) { }; p.release() }
        player = null
        if (_state.value.playing) _state.value = _state.value.copy(playing = false)
    }

    fun release() { running = false; thread = null; stopPlayback() }
}
