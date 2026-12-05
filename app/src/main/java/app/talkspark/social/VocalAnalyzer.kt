package app.talkspark.social

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pure-Kotlin delivery analyser for mono PCM audio: pauses, rushing and pitch direction at phrase endings.
 * Not a clinical voice analysis — a practice mirror. Works on 16-bit samples normalised to −1..1.
 */

data class Pause(val startSec: Double, val lengthSec: Double)

enum class Ending { FALLING, FLAT, RISING }

data class Phrase(val startSec: Double, val endSec: Double, val ending: Ending, val pitchHz: Double?)

@Serializable
data class PacingRun(
    val at: Long = System.currentTimeMillis(),
    val durationSec: Double = 0.0,
    val speakingSec: Double = 0.0,
    val wpm: Int? = null,
    val pauses: Int = 0,
    val strategicPauses: Int = 0,
    val longestRunSec: Double = 0.0,
    val fallingPct: Int = 0,
    val risingPct: Int = 0,
    val complicationPauseSec: Double? = null,
    val score: Int = 0
)

data class PacingReport(
    val durationSec: Double,
    val speakingSec: Double,
    val pauses: List<Pause>,
    val phrases: List<Phrase>,
    val longestRunSec: Double,
    val wpm: Int?,
    val medianPitchHz: Double?,
    val complicationPause: Pause?,
    val expectedComplicationSec: Double?,
    val notes: List<String>,
    val score: Int
) {
    val strategicPauses get() = pauses.count { it.lengthSec >= VocalAnalyzer.STRATEGIC_PAUSE }
    private val voiced get() = phrases.filter { it.pitchHz != null }
    val fallingPct get() = if (voiced.isEmpty()) 0 else voiced.count { it.ending == Ending.FALLING } * 100 / voiced.size
    val risingPct get() = if (voiced.isEmpty()) 0 else voiced.count { it.ending == Ending.RISING } * 100 / voiced.size

    fun toRun() = PacingRun(
        durationSec = durationSec, speakingSec = speakingSec, wpm = wpm, pauses = pauses.size,
        strategicPauses = strategicPauses, longestRunSec = longestRunSec, fallingPct = fallingPct, risingPct = risingPct,
        complicationPauseSec = complicationPause?.lengthSec, score = score
    )
}

object VocalAnalyzer {
    const val FRAME_SEC = 0.03
    const val MIN_PAUSE = 0.6
    const val STRATEGIC_PAUSE = 1.5
    const val RUSH_RUN = 20.0
    private const val TALK_WPM = 140.0

    /** Convert little-endian PCM16 bytes to doubles in −1..1. */
    fun pcm16ToDoubles(bytes: ByteArray, offset: Int = 0, length: Int = bytes.size - offset): DoubleArray {
        val n = length / 2
        return DoubleArray(n) { i ->
            val lo = bytes[offset + 2 * i].toInt() and 0xff
            val hi = bytes[offset + 2 * i + 1].toInt()
            ((hi shl 8) or lo).toShort() / 32768.0
        }
    }

    private fun rms(x: DoubleArray, from: Int, to: Int): Double {
        var s = 0.0
        for (i in from until to) s += x[i] * x[i]
        return sqrt(s / (to - from).coerceAtLeast(1))
    }

    /** Autocorrelation pitch over 75–400 Hz; null when the frame isn't clearly voiced. */
    fun pitch(x: DoubleArray, from: Int, to: Int, rate: Int): Double? {
        val n = to - from
        val minLag = rate / 400
        val maxLag = (rate / 75).coerceAtMost(n - 1)
        if (maxLag <= minLag) return null
        var energy = 0.0
        for (i in from until to) energy += x[i] * x[i]
        if (energy <= 1e-9) return null
        val corr = DoubleArray(maxLag + 1)
        for (lag in minLag..maxLag) {
            var c = 0.0
            for (i in from until to - lag) c += x[i] * x[i + lag]
            corr[lag] = c / energy
        }
        // First strong peak avoids octave errors (picking 2× the period).
        val best = (minLag..maxLag).maxByOrNull { corr[it] } ?: return null
        if (corr[best] < 0.5) return null
        val first = (minLag + 1 until maxLag).firstOrNull { l ->
            corr[l] >= 0.85 * corr[best] && corr[l] >= corr[l - 1] && corr[l] >= corr[l + 1]
        } ?: best
        return rate.toDouble() / first
    }

    private fun median(v: List<Double>): Double? = if (v.isEmpty()) null else v.sorted().let { s ->
        if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
    }

    /**
     * @param words script word count (for words-per-minute), if known
     * @param complicationWord index of the word that ends the Complication sentence, to check for a pause after it
     */
    fun analyze(samples: DoubleArray, rate: Int, words: Int? = null, complicationWord: Int? = null): PacingReport {
        val frame = (rate * FRAME_SEC).toInt().coerceAtLeast(1)
        val nFrames = samples.size / frame
        val duration = samples.size.toDouble() / rate
        if (nFrames < 3) return PacingReport(duration, 0.0, emptyList(), emptyList(), 0.0, null, null, null, null,
            listOf("Recording too short to analyse."), 0)

        val energy = DoubleArray(nFrames) { rms(samples, it * frame, (it + 1) * frame) }
        val sorted = energy.sorted()
        val floor = sorted[(nFrames * 0.1).toInt()]
        val loud = sorted[(nFrames * 0.9).toInt().coerceAtMost(nFrames - 1)]
        // Noise floor ×3, but never above 30% of loud speech (handles recordings that are almost all speech).
        val threshold = maxOf(minOf(floor * 3, loud * 0.3), 0.01)
        val voiced = BooleanArray(nFrames) { energy[it] > threshold }
        // Bridge tiny gaps (< 150 ms) — consonants and breaths inside words.
        val bridge = (0.15 / FRAME_SEC).toInt()
        var i = 0
        while (i < nFrames) {
            if (!voiced[i]) {
                var j = i
                while (j < nFrames && !voiced[j]) j++
                if (i > 0 && j < nFrames && j - i <= bridge) for (k in i until j) voiced[k] = true
                i = j
            } else i++
        }

        // Segments of speech.
        val segments = mutableListOf<IntRange>()
        i = 0
        while (i < nFrames) {
            if (voiced[i]) {
                var j = i
                while (j < nFrames && voiced[j]) j++
                segments += i until j
                i = j
            } else i++
        }
        if (segments.isEmpty()) return PacingReport(duration, 0.0, emptyList(), emptyList(), 0.0, null, null, null, null,
            listOf("No speech detected — check the microphone and speak closer to the phone."), 0)

        val pauses = segments.zipWithNext().map { (a, b) ->
            Pause((a.last + 1) * FRAME_SEC, (b.first - a.last - 1) * FRAME_SEC)
        }.filter { it.lengthSec >= MIN_PAUSE }

        // Phrases = speech between real pauses.
        val phraseRanges = mutableListOf<IntRange>()
        var start = segments.first().first
        var last = segments.first().last
        for (seg in segments.drop(1)) {
            if ((seg.first - last - 1) * FRAME_SEC >= MIN_PAUSE) {
                phraseRanges += start..last; start = seg.first
            }
            last = seg.last
        }
        phraseRanges += start..last

        // Pitch on a 2× decimated copy (≈8 kHz) — plenty for 75–400 Hz and ~4× cheaper.
        val dec = if (rate >= 16000) 2 else 1
        val ds = if (dec == 1) samples else DoubleArray(samples.size / 2) { (samples[2 * it] + samples[2 * it + 1]) / 2 }
        val dRate = rate / dec
        val pitchFrame = (dRate * 0.04).toInt()
        val pitchCache = HashMap<Int, Double?>()
        fun pitchAt(f: Int): Double? {
            if (pitchCache.containsKey(f)) return pitchCache[f]
            val from = f * frame / dec
            val to = (from + pitchFrame).coerceAtMost(ds.size)
            val p = if (to - from < pitchFrame / 2) null else pitch(ds, from, to, dRate)
            pitchCache[f] = p
            return p
        }
        val allPitches = mutableListOf<Double>()
        val tailFrames = (0.3 / FRAME_SEC).toInt()
        val phrases = phraseRanges.map { r ->
            val p = (r.first..r.last step 2).mapNotNull { f -> if (voiced[f]) pitchAt(f) else null }
            allPitches += p
            val tailStart = (r.last - tailFrames).coerceAtLeast(r.first + (r.last - r.first) / 2)
            val tail = (tailStart..r.last).mapNotNull { f -> pitchAt(f) }
            val body = (r.first until tailStart).mapNotNull { f -> pitchAt(f) }
            val mb = median(body)
            val mt = median(tail)
            val ending = when {
                mb == null || mt == null -> Ending.FLAT
                mt <= mb * 0.95 -> Ending.FALLING
                mt >= mb * 1.05 -> Ending.RISING
                else -> Ending.FLAT
            }
            Phrase(r.first * FRAME_SEC, (r.last + 1) * FRAME_SEC, ending, median(p))
        }

        val speaking = phraseRanges.sumOf { it.last - it.first + 1 } * FRAME_SEC
        val longest = phraseRanges.maxOf { it.last - it.first + 1 } * FRAME_SEC
        val wpm = words?.takeIf { it > 0 && duration > 5 }?.let { (it / (duration / 60.0)).roundToInt() }

        // Where should the Complication pause be? Map the word index onto speaking time.
        val expected = if (complicationWord != null && words != null && words > 0) {
            val frac = complicationWord.toDouble() / words
            phrases.first().startSec + frac * (phrases.last().endSec - phrases.first().startSec)
        } else null
        val compPause = expected?.let { e -> pauses.filter { abs(it.startSec - e) <= 5.0 }.maxByOrNull { it.lengthSec } }

        val report = PacingReport(duration, speaking, pauses, phrases, longest, wpm, median(allPitches), compPause, expected, emptyList(), 0)
        return report.copy(notes = notes(report), score = score(report))
    }

    private fun score(r: PacingReport): Int {
        var s = 0
        s += when {
            r.wpm == null -> 15
            r.wpm in 125..165 -> 25
            r.wpm in 110..185 -> 15
            else -> 5
        }
        s += when {
            r.expectedComplicationSec == null -> if (r.strategicPauses > 0) 25 else 10
            r.complicationPause != null && r.complicationPause.lengthSec >= STRATEGIC_PAUSE -> 25
            r.complicationPause != null -> 15
            else -> 0
        }
        s += (r.fallingPct * 30 / 60).coerceAtMost(30)
        s += when {
            r.longestRunSec <= 12 -> 20
            r.longestRunSec <= RUSH_RUN -> 12
            else -> 0
        }
        return s.coerceIn(0, 100)
    }

    private fun notes(r: PacingReport): List<String> = buildList {
        r.wpm?.let {
            when {
                it > 170 -> add("Pace ${it} wpm — you're rushing. Aim for 130–160; slow down most at the numbers.")
                it < 115 -> add("Pace ${it} wpm — a little slow. Keep energy up between key points.")
                else -> add("Pace ${it} wpm — in the executive sweet spot (130–160).")
            }
        }
        when {
            r.expectedComplicationSec == null && r.strategicPauses == 0 ->
                add("No pause of 1.5 s or more. After you state the tension, stop for about 2 seconds — let it land.")
            r.expectedComplicationSec == null -> add("${r.strategicPauses} strategic pause(s) of 1.5 s+. Check the main one comes right after the Complication.")
            r.complicationPause == null -> add("No pause near the end of your Complication (~${r.expectedComplicationSec.roundToInt()} s). Hold ~2 seconds of silence there.")
            r.complicationPause.lengthSec >= STRATEGIC_PAUSE -> add("✓ ${"%.1f".format(r.complicationPause.lengthSec)} s pause after the Complication — that's what creates weight.")
            else -> add("Pause after the Complication was ${"%.1f".format(r.complicationPause.lengthSec)} s. Stretch it to ~2 s.")
        }
        if (r.longestRunSec > RUSH_RUN) add("Longest stretch without a pause: ${r.longestRunSec.roundToInt()} s. Break it up — pause at each full stop.")
        val voiced = r.phrases.count { it.pitchHz != null }
        if (voiced >= 2) {
            when {
                r.risingPct >= 40 -> add("${r.risingPct}% of phrases end with a rising pitch — that can sound like a question. Drop your pitch at key takeaways.")
                r.fallingPct >= 60 -> add("✓ ${r.fallingPct}% of phrases end on a downward pitch — sounds decisive.")
                else -> add("Only ${r.fallingPct}% of phrases end with a pitch drop. Land each key point down, like a full stop.")
            }
        }
    }
}
