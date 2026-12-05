package app.talkspark.learn

import app.talkspark.ai.AiRouter
import app.talkspark.ai.Turn
import app.talkspark.data.AppJson
import app.talkspark.data.AppSettings
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import java.io.IOException

@Serializable
private data class AiCourse(
    val title: String = "",
    val emoji: String = "📚",
    val tagline: String = "",
    val lessons: List<Lesson> = emptyList(),
    val summary: CourseSummary = CourseSummary(),
    val sources: List<Source> = emptyList()
)

/** Generates a micro-course: AI (with live web research) when a key is set, otherwise a Wikipedia-based course. */
object CourseGenerator {

    val SYSTEM = """
You are a brilliant micro-course author. You research a topic and turn it into a 5-minute course that
gives the learner breadth: the essentials, the surprising bits, and things worth bringing up in conversation.

Rules:
- Use your web search tool to check facts and include anything current (recent developments, news, numbers).
- 4 or 5 lessons. Each lesson body is 110–170 words (about one minute of reading), plain text, short paragraphs.
  Start with the big picture, then mechanics/history, then the surprising or current angle.
- Every lesson ends with ONE active-recall challenge testing that lesson. Use at least 4 different types
  across the course from: QUIZ, FILL_BLANK, MATCH, ORDER, FIX_MISTAKE.
  * QUIZ: "prompt" question, 3–4 "options", "answerIndex" (0-based).
  * FILL_BLANK: "prompt" is a sentence containing "____"; "options" are 3–4 candidate words; "answerIndex".
  * FIX_MISTAKE: "prompt" is a statement with exactly one wrong detail, phrased "Fix the mistake: …";
    "options" are candidate corrections (the right one included); "answerIndex".
  * MATCH: "prompt" instruction and 3–4 "pairs" of {"left","right"} (right sides all different).
  * ORDER: "prompt" instruction and 3–5 "items" listed in the CORRECT order.
  * Always include a one- or two-sentence "explanation".
- Summary: 4 keyPoints; 3 talkingPoints = natural one-liners the learner could drop into small talk
  ("Did you know…", "I just read that…"); 3 questionsToAsk = open questions to ask someone about this topic;
  1 funFact.
- Keep everything accurate, neutral and friendly. No markdown inside strings.

Respond with ONLY one JSON object in a ```json code block:
{"title":"","emoji":"one emoji","tagline":"one line","lessons":[{"title":"","body":"","challenge":{"type":"QUIZ","prompt":"","options":[],"answerIndex":0,"pairs":[],"items":[],"explanation":""}}],
 "summary":{"keyPoints":[],"talkingPoints":[],"questionsToAsk":[],"funFact":""},"sources":[{"title":"","url":""}]}
""".trim()

    fun userPrompt(topic: String, depth: Depth, context: String, language: String = "English"): String = buildString {
        appendLine("Topic: $topic")
        appendLine("Depth: ${depth.label} — ${depth.brief}.")
        if (context.isNotBlank()) appendLine("Context: $context")
        app.talkspark.social.Languages.instruction(language).takeIf { it.isNotBlank() }?.let { appendLine(it) }
        appendLine("Research it, then return the JSON course.")
    }

    suspend fun generate(
        topic: String,
        depth: Depth,
        settings: AppSettings,
        context: String = "",
        progress: (String) -> Unit = {}
    ): Course {
        if (AiRouter.available(settings)) {
            try {
                progress("Researching “$topic”…")
                val out = AiRouter.complete(
                    settings, SYSTEM, listOf(Turn(Turn.USER, userPrompt(topic, depth, context, settings.contentLanguage))),
                    search = true, maxSearches = 3, maxTokens = 7000
                )
                progress("Building lessons and mini-games…")
                return parse(out.text, topic, depth, out.sources, "${out.provider} + web research")
                    ?: throw IOException("AI returned an unreadable course")
            } catch (e: Exception) {
                progress("AI unavailable — building from Wikipedia…")
                return WikiCourseBuilder.build(topic, depth).copy(engine = "Wikipedia (AI failed: ${e.message?.take(80)})")
            }
        }
        progress("Building from Wikipedia…")
        return WikiCourseBuilder.build(topic, depth)
    }

    fun parse(text: String, topic: String, depth: Depth, searched: List<Pair<String, String>>, engine: String): Course? {
        val json = extractJson(text) ?: return null
        val c = runCatching { AppJson.decodeFromString<AiCourse>(json) }.getOrNull() ?: return null
        val lessons = c.lessons.filter { it.title.isNotBlank() && it.body.isNotBlank() }
            .map { l -> l.copy(challenge = l.challenge?.let { sanitize(it) }) }
        if (lessons.isEmpty()) return null
        val sources = c.sources.filter { it.url.startsWith("http") }
            .ifEmpty { searched.take(6).map { Source(it.second, it.first) } }
        return Course(
            topic = topic,
            title = c.title.ifBlank { topic },
            emoji = c.emoji.ifBlank { "📚" }.take(4),
            tagline = c.tagline,
            depth = depth,
            lessons = lessons,
            summary = c.summary,
            sources = sources,
            engine = engine
        )
    }

    /** Repairs common model slips; returns null if the challenge can't be made valid. */
    fun sanitize(ch: Challenge): Challenge? {
        var c = ch
        if (c.isMultipleChoice) {
            val opts = c.options.map { it.trim() }.filter { it.isNotBlank() }
            c = c.copy(options = opts, answerIndex = c.answerIndex.coerceIn(0, (opts.size - 1).coerceAtLeast(0)))
            if (c.type == ChallengeType.FILL_BLANK && "____" !in c.prompt) {
                c = c.copy(prompt = c.prompt.replace(Regex("_{2,}"), "____"))
            }
        }
        if (!c.isValid()) {
            // A broken MATCH/ORDER with options can still work as a quiz.
            val asQuiz = c.copy(type = ChallengeType.QUIZ)
            return if (asQuiz.isValid()) asQuiz else null
        }
        return c
    }

    fun extractJson(text: String): String? {
        val fenced = Regex("```(?:json)?\\s*(\\{[\\s\\S]*\\})\\s*```").find(text)?.groupValues?.get(1)
        if (fenced != null) return fenced
        val s = text.indexOf('{')
        val e = text.lastIndexOf('}')
        return if (s >= 0 && e > s) text.substring(s, e + 1) else null
    }

    // ------------------------------------------------------------------ Ask (follow-up chat)

    fun askSystem(course: Course, language: String = "English"): String = buildString {
        appendLine("You are a friendly, sharp tutor answering follow-up questions about a micro-course the learner just took.")
        appendLine("Answer in under 140 words, plain text, at ${course.depth.label} depth (${course.depth.brief}).")
        appendLine("If useful, end with one natural line they could use in small talk. Use web search for anything current.")
        appendLine("Be accurate; say so if something is uncertain or debated.")
        appendLine()
        appendLine("COURSE: ${course.title} — ${course.tagline}")
        course.lessons.forEachIndexed { i, l -> appendLine("Lesson ${i + 1}: ${l.title}\n${l.body}") }
        if (course.summary.keyPoints.isNotEmpty()) appendLine("Key points: " + course.summary.keyPoints.joinToString(" | "))
        app.talkspark.social.Languages.instruction(language).takeIf { it.isNotBlank() }?.let { appendLine(it) }
    }
}
