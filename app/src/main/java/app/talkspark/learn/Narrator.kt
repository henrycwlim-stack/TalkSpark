package app.talkspark.learn

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Podcast mode: turns a course into a narrated briefing using the device's text-to-speech engine
 * (works offline with downloaded voices). Segment-based so you can skip between lessons.
 */
class Narrator(context: Context) {

    data class Segment(val title: String, val text: String)
    data class State(
        val ready: Boolean = false,
        val playing: Boolean = false,
        val index: Int = 0,
        val segments: List<Segment> = emptyList(),
        val speed: Float = 1.0f,
        val error: String? = null
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val locale = Locale.getDefault().takeIf { (tts?.isLanguageAvailable(it) ?: -1) >= TextToSpeech.LANG_AVAILABLE } ?: Locale.US
                tts?.setLanguage(locale)
                _state.value = _state.value.copy(ready = true)
            } else {
                _state.value = _state.value.copy(error = "Text-to-speech isn't available on this device")
            }
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                val s = _state.value
                if (!s.playing) return
                val next = s.index + 1
                if (next < s.segments.size) {
                    _state.value = s.copy(index = next)
                    speakCurrent()
                } else {
                    _state.value = s.copy(playing = false, index = 0)
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _state.value = _state.value.copy(playing = false, error = "Playback error")
            }
        })
    }

    fun load(course: Course, speed: Float, locale: Locale? = null) = loadSegments(script(course), speed, locale)

    /** Loads any list of segments (used by story lessons too). */
    fun loadSegments(segments: List<Segment>, speed: Float, locale: Locale? = null) {
        stop()
        if (locale != null) {
            val ok = (tts?.isLanguageAvailable(locale) ?: -1) >= TextToSpeech.LANG_AVAILABLE
            if (ok) tts?.setLanguage(locale)
        }
        _state.value = _state.value.copy(segments = segments, index = 0, speed = speed, error = null)
    }

    /** Jump to a segment (e.g. when the user swipes to another page). */
    fun seek(index: Int) {
        val s = _state.value
        if (index !in s.segments.indices) return
        _state.value = s.copy(index = index)
        if (s.playing) speakCurrent()
    }

    fun play() {
        val s = _state.value
        if (!s.ready || s.segments.isEmpty()) return
        _state.value = s.copy(playing = true)
        speakCurrent()
    }

    fun pause() {
        _state.value = _state.value.copy(playing = false)
        tts?.stop()
    }

    fun stop() = pause()

    fun skip(delta: Int) {
        val s = _state.value
        if (s.segments.isEmpty()) return
        val i = (s.index + delta).coerceIn(0, s.segments.lastIndex)
        _state.value = s.copy(index = i)
        if (s.playing) speakCurrent()
    }

    fun setSpeed(speed: Float) {
        _state.value = _state.value.copy(speed = speed)
        if (_state.value.playing) speakCurrent()  // restart the current segment at the new rate
    }

    private fun speakCurrent() {
        val s = _state.value
        val seg = s.segments.getOrNull(s.index) ?: return
        tts?.setSpeechRate(s.speed)
        tts?.speak(seg.text, TextToSpeech.QUEUE_FLUSH, Bundle(), "seg-${s.index}")
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    companion object {
        /** Converts a course into a spoken briefing: intro, one segment per lesson, then the takeaways. */
        fun script(course: Course): List<Segment> = buildList {
            add(Segment("Intro", "Here's your ${course.minutes}-minute briefing on ${course.title}. ${course.tagline}"))
            course.lessons.forEachIndexed { i, l ->
                add(Segment(l.title, "Part ${i + 1}. ${l.title}. ${l.body.replace("\n", " ")}"))
            }
            val s = course.summary
            val wrap = buildString {
                if (s.keyPoints.isNotEmpty()) append("To recap. ").append(s.keyPoints.joinToString(". ")).append(". ")
                if (s.talkingPoints.isNotEmpty()) append("Something you could bring up: ").append(s.talkingPoints.first()).append(" ")
                if (s.questionsToAsk.isNotEmpty()) append("And a good question to ask: ").append(s.questionsToAsk.first()).append(" ")
                if (s.funFact.isNotBlank()) append("Fun fact: ").append(s.funFact)
            }
            if (wrap.isNotBlank()) add(Segment("Takeaways", wrap))
        }
    }
}
