package app.talkspark.social

import app.talkspark.ai.AiRouter
import app.talkspark.ai.Turn
import app.talkspark.data.AppJson
import app.talkspark.data.AppSettings
import app.talkspark.learn.CourseGenerator
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.io.IOException

/** Content languages: prompt name, display label, BCP-47 tag (TTS + speech recognition). */
object Languages {
    data class Lang(val name: String, val label: String, val tag: String)

    val all = listOf(
        Lang("English", "English", "en-US"),
        Lang("Simplified Chinese", "中文", "zh-CN"),
        Lang("Malay", "Bahasa Melayu", "ms-MY"),
        Lang("Tamil", "தமிழ்", "ta-IN"),
        Lang("Indonesian", "Bahasa Indonesia", "id-ID"),
        Lang("Japanese", "日本語", "ja-JP"),
        Lang("Korean", "한국어", "ko-KR"),
        Lang("Vietnamese", "Tiếng Việt", "vi-VN"),
        Lang("Thai", "ไทย", "th-TH"),
        Lang("Hindi", "हिन्दी", "hi-IN"),
        Lang("Spanish", "Español", "es-ES"),
        Lang("French", "Français", "fr-FR"),
        Lang("German", "Deutsch", "de-DE"),
        Lang("Portuguese", "Português", "pt-BR")
    )

    fun byName(name: String): Lang = all.firstOrNull { it.name == name } ?: all.first()
    fun isEnglish(name: String) = byName(name).name == "English"

    /** One line appended to AI prompts when a non-English language is chosen. */
    fun instruction(name: String): String =
        if (isEnglish(name)) "" else "Write ALL user-facing text in ${byName(name).name} (keep JSON keys, ids and enum values in English)."
}

/** Pure logic: coach recommendations and offline drill scoring. */
object SocialEngine {

    // ------------------------------------------------------------------ personalised coach

    data class Plan(
        val lesson: StoryLesson?,
        val scenario: GuidedScenario?,
        val drill: SpeakingDrill?,
        val reason: String
    )

    /**
     * Next lessons: for each goal track (in the order chosen), the first unfinished lesson; tracks
     * are interleaved so a varied path emerges. After goals are covered, other tracks follow.
     */
    fun recommendations(state: SocialState, limit: Int = 5): List<StoryLesson> {
        val goalTracks = state.goals.ifEmpty { listOf(Track.CONVERSATION) }
        val ordered = goalTracks + Track.entries.filter { it !in goalTracks }
        val queues = ordered.map { t -> Curriculum.byTrack(t).filter { it.id !in state.completed }.toMutableList() }
        val out = mutableListOf<StoryLesson>()
        // Round-robin across goal tracks first.
        val goalQueues = queues.take(goalTracks.size)
        while (out.size < limit && goalQueues.any { it.isNotEmpty() }) {
            goalQueues.forEach { q -> if (q.isNotEmpty() && out.size < limit) out += q.removeAt(0) }
        }
        queues.drop(goalTracks.size).forEach { q -> while (q.isNotEmpty() && out.size < limit) out += q.removeAt(0) }
        return out
    }

    fun todaysPlan(state: SocialState): Plan {
        val lesson = recommendations(state, 1).firstOrNull()
        val goals = state.goals.ifEmpty { listOf(Track.CONVERSATION) }
        val allScenarios = Curriculum.scenarios + state.generatedScenarios
        val scenario = allScenarios.filter { it.track in goals }.minByOrNull { state.scenarioBest[it.id] ?: -1 }
            ?: allScenarios.firstOrNull()
        val practisedDrills = state.drills.map { it.drillId }.toSet()
        val drill = Curriculum.drills.filter { it.track in goals }.sortedBy { if (it.id in practisedDrills) 1 else 0 }.firstOrNull()
        val reason = when {
            state.goals.isEmpty() -> "Set your goals for a personalised plan"
            lesson == null -> "You've finished every lesson — keep your skills sharp with practice"
            else -> "Because you want to: ${lesson.track.goal.lowercase()}"
        }
        return Plan(lesson, scenario, drill, reason)
    }

    fun trackProgress(state: SocialState, track: Track): Pair<Int, Int> {
        val ls = Curriculum.byTrack(track)
        return ls.count { it.id in state.completed } to ls.size
    }

    // ------------------------------------------------------------------ drill scoring (offline)

    private val FILLERS = listOf("um", "uh", "erm", "er", "like", "you know", "basically", "actually", "literally", "sort of", "kind of", "i mean")
    private val POSITIVE = listOf("great", "love", "glad", "enjoy", "enjoyed", "excited", "amazing", "fun", "happy", "thanks", "thank", "appreciate",
        "wonderful", "awesome", "nice", "lovely", "best", "really")
    private val INVITE = listOf("would you", "want to", "wanna", "shall we", "let's", "lets", "join me", "how about", "are you free", "do you want")
    private val QUESTION_START = listOf("what", "how", "why", "where", "when", "who", "which", "would", "do", "did", "have", "are", "is", "can", "could", "will")

    fun score(drill: SpeakingDrill, transcript: String): DrillFeedback {
        val text = transcript.trim()
        val lower = " " + text.lowercase().replace(Regex("[^a-z0-9'?\\s]"), " ") + " "
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        val fillers = FILLERS.sumOf { f -> Regex("\\b${Regex.escape(f)}\\b").findAll(lower).count() }
            .let { n -> if ("like" in FILLERS) n - Regex("\\bi like\\b|\\bwould like\\b|\\blike to\\b").findAll(lower).count() else n }
            .coerceAtLeast(0)

        val story by lazy { StoryAnalyzer.analyze(text) }
        fun passes(c: DrillCheck): Boolean = when (c) {
            DrillCheck.ASK_QUESTION -> "?" in text || sentencesOf(lower).any { s -> QUESTION_START.any { s.trimStart().startsWith("$it ") } }
            DrillCheck.GIVES_REASON -> Regex("\\b(because|so that|since|as i|so i)\\b").containsMatchIn(lower)
            DrillCheck.SPECIFIC -> words.size >= 8 && (Regex("\\b\\d+").containsMatchIn(text) ||
                Regex("(?<=\\s)[A-Z][a-z]+").containsMatchIn(" " + text.drop(1)) ||
                Regex("\\b(monday|tuesday|wednesday|thursday|friday|saturday|sunday|weekend|morning|tonight|tomorrow|yesterday|last week)\\b").containsMatchIn(lower) ||
                words.count { it.length >= 7 } >= 2)
            DrillCheck.NO_FILLERS -> fillers <= (words.size / 25).coerceAtLeast(1)
            DrillCheck.THANKS -> Regex("\\b(thank|thanks|appreciate|grateful)\\b").containsMatchIn(lower)
            DrillCheck.POSITIVE -> POSITIVE.any { Regex("\\b$it\\b").containsMatchIn(lower) }
            DrillCheck.INVITE -> INVITE.any { it in lower }
            DrillCheck.CONCISE -> words.size in drill.targetWords || (words.size < drill.targetWords.first && words.size >= drill.targetWords.first / 2)
            DrillCheck.BLUF_FIRST -> ExecLanguage.blufFirst(text)
            DrillCheck.PREP_SHAPE -> prepShape(text)
            DrillCheck.TRADE_OFF -> Regex("\\b(trade-?off|in exchange|at the cost of|the cost is|costs us|we give up|we'd give up|downside|versus|vs\\.?|on the other hand|the risk is|but it means|whereas)\\b").containsMatchIn(lower)
            DrillCheck.BRIDGE -> Regex("\\b(fair (question|point|concern|challenge)|good question|great question|i understand|i hear|valid (point|concern)|you're right|that's right|understandably)\\b").containsMatchIn(lower) &&
                Regex("\\b(what matters|the key (point|thing|difference)|what i can tell you|the bigger picture|what's different|here's what|what we're doing|let me focus|the real question|what i'd focus on)\\b").containsMatchIn(lower)
            DrillCheck.NO_HEDGES -> ExecLanguage.findings(text).count { it.shift.category == ShiftCategory.HEDGE || it.shift.category == ShiftCategory.MINIMIZER } <= words.size / 60
            DrillCheck.CLEAR_ASK -> Regex("\\b(i need|we need|i'm asking|we're asking|please (approve|confirm|review|decide)|approve|approval|sign[- ]off|decision|by (monday|tuesday|wednesday|thursday|friday|tomorrow|end of|next|\\d))").containsMatchIn(lower)
            DrillCheck.STORY_ARC -> story.openingHasTension && (story.openingHasResolution || story.hasResolution)
            DrillCheck.STAKES -> story.stakes.quantified && story.stakes.types.any { it != StakeType.OPERATIONAL }
            DrillCheck.CONTRAST -> story.stakes.contrast
            DrillCheck.VISUAL_ANCHOR -> story.visualAnchor
            DrillCheck.ABT_SHAPE -> story.abt
            DrillCheck.NO_JOURNEY -> story.journeySentences.isEmpty()
        }

        val passed = drill.checks.filter { passes(it) }
        val missed = drill.checks - passed.toSet()
        val lengthOk = words.size >= drill.targetWords.first / 2
        val base = if (drill.checks.isEmpty()) 100 else (100.0 * passed.size / drill.checks.size).toInt()
        val score = if (!lengthOk) (base * 0.5).toInt() else base
        return DrillFeedback(passed, missed, fillers, words.size, score.coerceIn(0, 100))
    }

    private fun sentencesOf(s: String) = s.split(Regex("[.!?\\n]")).filter { it.isNotBlank() }

    /** Point → Reason → Example → Point: a reason marker, an example/evidence marker, and a restated close. */
    fun prepShape(text: String): Boolean {
        val lower = text.lowercase()
        val reason = Regex("\\b(because|since|the reason|that's why|due to)\\b").containsMatchIn(lower)
        val example = Regex("\\b(for example|for instance|e\\.g\\.|such as|last (week|month|quarter|year)|when we|in \\d{4}|\\d+ ?%|\\d)").containsMatchIn(lower)
        val sents = ExecLanguage.sentences(text)
        if (sents.size < 3) return false
        val stop = setOf("the", "a", "an", "and", "to", "of", "we", "is", "it", "that", "this", "in", "for", "on", "be", "i", "should", "will", "our")
        fun content(s: String) = s.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length > 2 && it !in stop }.toSet()
        val overlap = content(sents.first()).intersect(content(sents.last())).size
        val restated = overlap >= 2 || Regex("^(so|that's why|which is why|in short|bottom line|to sum up|therefore)\\b").containsMatchIn(sents.last().lowercase())
        return reason && example && restated
    }

    // ------------------------------------------------------------------ AI-powered features

    fun coachSystem(language: String, goals: List<Track>, recentLessons: List<String>, aboutMe: String = ""): String = buildString {
        appendLine("You are Spark Coach, a warm, practical social-skills and emotional-intelligence coach inside the TalkSpark app.")
        appendLine("Give specific, kind, evidence-informed advice for real social situations: what to say, how to say it, and why.")
        appendLine("Keep answers under 180 words unless asked for more. Offer 1–3 example lines the user could actually say.")
        appendLine("Cite well-established research briefly when relevant (e.g. 'research on follow-up questions'); never invent studies.")
        appendLine("Values: honesty, consent and respect. Never coach manipulation, deception, pressure, 'negging' or ignoring boundaries.")
        appendLine("If the user describes severe anxiety, depression, abuse or a crisis, respond with care and suggest talking to a professional or a trusted person.")
        if (goals.isNotEmpty()) appendLine("User's goals: " + goals.joinToString { it.goal })
        if (aboutMe.isNotBlank()) appendLine("About the user (their own words): ${aboutMe.trim()}")
        if (recentLessons.isNotEmpty()) appendLine("Lessons they've completed recently: " + recentLessons.joinToString())
        Languages.instruction(language).takeIf { it.isNotBlank() }?.let { appendLine(it.replace(" (keep JSON keys, ids and enum values in English)", "")) }
    }

    suspend fun aiDrillFeedback(settings: AppSettings, drill: SpeakingDrill, transcript: String): String {
        val system = "You are a supportive speaking coach. Give feedback on a short spoken practice answer. " +
            "Reply in plain text: two short strengths, one improvement, then an improved version in quotes. Under 110 words. " +
            Languages.instruction(settings.contentLanguage)
        val user = "Drill: ${drill.title}\nTask: ${drill.prompt}\nTheir answer (speech-to-text): \"$transcript\""
        return AiRouter.complete(settings, system, listOf(Turn(Turn.USER, user)), search = false, maxTokens = 600).text
    }

    /** Translates a built-in lesson's text fields into the chosen language (structure preserved). */
    suspend fun translate(settings: AppSettings, lesson: StoryLesson): StoryLesson {
        val system = "You translate app lesson content. Return ONLY the same JSON object with every human-readable string value " +
            "translated into ${Languages.byName(settings.contentLanguage).name}. Keep keys, ids, enum values (scene, left, right, track, type), " +
            "numbers and the study citation's author names/years unchanged. Natural, friendly tone."
        val out = AiRouter.complete(settings, system, listOf(Turn(Turn.USER, AppJson.encodeToString(lesson))), search = false, maxTokens = 6000)
        val json = CourseGenerator.extractJson(out.text) ?: throw IOException("Translation failed")
        val t = AppJson.decodeFromString<StoryLesson>(json)
        // Guard against structural drift.
        return t.copy(id = lesson.id, track = lesson.track, scenes = t.scenes.ifEmpty { lesson.scenes }, check = t.check ?: lesson.check)
    }

    /** Builds a new guided scenario for any situation the user describes. */
    suspend fun generateScenario(settings: AppSettings, situation: String, track: Track): GuidedScenario {
        val system = """
Create a short guided social-skills practice scenario as JSON. 3 nodes. Each node: "context" (one sentence of narration),
"line" (what the other person says or does), "scene" (one of CAFE, OFFICE, PARTY, PHONE, PARK, DINNER, STREET, HOME, MEETING, TRAIN)
and exactly 3 "choices", each with "text", "quality" (2 = great, 1 = okay, 0 = poor; include one of each, in random order)
and "feedback" (one or two sentences explaining why, grounded in good social-skills practice). Respectful and realistic; no manipulation.
${Languages.instruction(settings.contentLanguage)}
Return ONLY: {"title":"","setup":"","nodes":[{"context":"","line":"","scene":"CAFE","choices":[{"text":"","quality":2,"feedback":""}]}]}
""".trim()
        val out = AiRouter.complete(settings, system, listOf(Turn(Turn.USER, "Situation: $situation\nSkill area: ${track.label}")), search = false, maxTokens = 3000)
        val json = CourseGenerator.extractJson(out.text) ?: throw IOException("Couldn't create a scenario")
        val g = AppJson.decodeFromString<GuidedScenario>(
            // id/track aren't produced by the model — inject them before decoding.
            json.trim().removePrefix("{").let { "{\"id\":\"gen-${System.currentTimeMillis()}\",\"track\":\"${track.name}\",$it" }
        )
        val nodes = g.nodes.filter { it.choices.size >= 2 }.map { n -> n.copy(choices = n.choices.map { it.copy(quality = it.quality.coerceIn(0, 2)) }) }
        if (nodes.isEmpty()) throw IOException("Scenario came back empty")
        return g.copy(nodes = nodes, generated = true)
    }
}
