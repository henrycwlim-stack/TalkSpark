package app.talkspark.social

import app.talkspark.ai.AiRouter
import app.talkspark.ai.Turn
import app.talkspark.data.AppJson
import app.talkspark.data.AppSettings
import app.talkspark.learn.CourseGenerator
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import java.io.IOException
import java.util.UUID

/**
 * Decision-driven executive storytelling: SCR (Situation–Complication–Resolution), ABT (And–But–Therefore)
 * and the Data–Tension–Insight arc. Everything here is deterministic except the AI helpers at the bottom.
 */

enum class StakeType(val label: String, val emoji: String) {
    FINANCIAL("Financial", "💰"), REGULATORY("Regulatory", "⚖️"), REPUTATIONAL("Reputational", "🏷️"), OPERATIONAL("Operational", "⚙️")
}

data class StakesReport(
    val types: Set<StakeType>,
    val quantified: Boolean,
    val urgency: Boolean,
    val contrast: Boolean
) {
    /** Lands with executives: a quantified business impact, a time element and a contrast. */
    val lands: Boolean get() = quantified && urgency && contrast && types.any { it != StakeType.OPERATIONAL }
}

data class StoryReport(
    val words: Int,
    val seconds: Int,
    val journeySentences: List<String>,
    val opening: String,                 // first ~20 seconds of speech
    val openingHasTension: Boolean,      // a complication in the first 20 s
    val openingHasResolution: Boolean,   // a resolution/ask in the first 20 s
    val hasComplication: Boolean,
    val hasResolution: Boolean,
    val arcInOrder: Boolean,             // complication appears before the resolution
    val complicationWordIndex: Int?,
    val abt: Boolean,
    val stakes: StakesReport,
    val visualAnchor: Boolean,
    val score: Int
) {
    val verdict: String
        get() = when {
            journeySentences.size >= 3 && !openingHasTension -> "This reads like a chronology of the work. Lead with the tension and the decision."
            !openingHasTension -> "The first 20 seconds don't contain the complication. Executives may stop listening before the point."
            !hasResolution -> "There's tension but no clear resolution or ask. Say what should happen, by when."
            !stakes.quantified -> "The stakes aren't quantified. Put a number on the cost of inaction."
            !stakes.contrast -> "Add contrast: where we are vs. where we must be, or the cost of waiting."
            else -> "Decision-ready: tension up front, quantified stakes and a clear resolution."
        }
}

object StoryAnalyzer {

    private const val WPM = 140

    private val JOURNEY = Regex(
        "\\b(first(ly)?,? we|to start,? we|we (started|began|kicked off|spent|conducted|reviewed|analy[sz]ed|looked at|gathered|interviewed|met with|ran|mapped|walked through|went through|collected|performed)|" +
            "then we|after that|afterwards|next,? we|subsequently|over the (past|last) (few )?(weeks|months|quarter|year)|back in|" +
            "in (january|february|march|april|may|june|july|august|september|october|november|december)\\b|" +
            "(our|the) team (looked|analy[sz]ed|reviewed|spent|worked|started|conducted)|the (process|approach|methodology) (was|involved|included)|as part of (the|our) (review|analysis|work))",
        RegexOption.IGNORE_CASE
    )
    private val COMPLICATION = Regex(
        "\\b(however|but|yet|the problem|the risk|the issue|the challenge|threat|gap|blind spot|exposed|exposure|at risk|falling behind|" +
            "outpaced|outpacing|delay(s|ed)?|unless|pressure|bottleneck|breach|shortfall|declin(e|ing)|eroding|lagging|vulnerab)",
        RegexOption.IGNORE_CASE
    )
    private val RESOLUTION = Regex(
        "\\b(therefore|so we|we will|we'll|i recommend|we recommend|we propose|i propose|the fix|the answer|to close|closes|close the|" +
            "we are (moving|centrali[sz]ing|transitioning|shifting)|transition(ing)? to|centrali[sz]ing|i'm asking|we're asking|we need (you|to)|" +
            "approve|approval|decision|by (q[1-4]|the end of|end of|next)|within (\\w+ )?(weeks|months|quarters))",
        RegexOption.IGNORE_CASE
    )
    private val ABT_AND = Regex("\\band\\b", RegexOption.IGNORE_CASE)
    private val ABT_BUT = Regex("\\b(but|however|yet)\\b", RegexOption.IGNORE_CASE)
    private val ABT_THEREFORE = Regex("\\b(therefore|so|which is why|that's why|that is why|thus|hence)\\b", RegexOption.IGNORE_CASE)

    private val FINANCIAL = Regex("(\\$|s\\$|usd|sgd|eur|gbp|€|£|\\b\\d+(\\.\\d+)?\\s?(m|bn|k)\\b|million|billion|\\bcost|revenue|loss|saving|fine[sd]?\\b|penalt|budget|capital|margin|profit|p&l)", RegexOption.IGNORE_CASE)
    private val REGULATORY = Regex("(regulat|\\bmas\\b|\\bfca\\b|\\bsec\\b|\\bfed\\b|compliance|breach|finding|licen[cs]e|audit|supervis|sanction|consent order|enforcement|basel)", RegexOption.IGNORE_CASE)
    private val REPUTATIONAL = Regex("(reputation|client|customer|trust|media|brand|headline|press|investor|shareholder|confidence|franchise)", RegexOption.IGNORE_CASE)
    private val OPERATIONAL = Regex("(delay|\\bweeks?\\b|\\bdays?\\b|\\bhours?\\b|outage|backlog|downtime|headcount|\\bfte|throughput|turnaround|cycle time|visibility)", RegexOption.IGNORE_CASE)
    private val URGENCY = Regex("(by (q[1-4]|\\w+ \\d{4}|the end|end of|next)|within|this (quarter|year|month)|next (quarter|year|month)|\\bq[1-4]\\b|before|deadline|every (week|month|day)|per (week|month|day|quarter|year)|already|now|today|immediately|each (week|month|quarter))", RegexOption.IGNORE_CASE)
    private val CONTRAST = Regex("(\\bvs\\.?|versus|compared (to|with)|instead of|rather than|\\bfrom\\b.{1,40}\\bto\\b|gap|cost of inaction|if we (don't|do not|do nothing|wait)|unless|otherwise|whereas|\\btarget\\b|benchmark|against (a|the|our)|must be|should be|down from|up from)", RegexOption.IGNORE_CASE)
    private val QUANT = Regex("(\\d|\\b(two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|fifteen|twenty|thirty|fifty|hundred|thousand|million|billion|half|double|triple|twice|dozen)\\b)", RegexOption.IGNORE_CASE)
    private val VISUAL = Regex("(as you can see|this (chart|graph|line|bar|curve|slide|map|diagram)|the (chart|graph|line|bar|curve|gap here)|on the (left|right)|here you see|look at)", RegexOption.IGNORE_CASE)

    fun sentences(text: String) = ExecLanguage.sentences(text)

    fun stakes(text: String): StakesReport {
        val types = buildSet {
            if (FINANCIAL.containsMatchIn(text)) add(StakeType.FINANCIAL)
            if (REGULATORY.containsMatchIn(text)) add(StakeType.REGULATORY)
            if (REPUTATIONAL.containsMatchIn(text)) add(StakeType.REPUTATIONAL)
            if (OPERATIONAL.containsMatchIn(text)) add(StakeType.OPERATIONAL)
        }
        return StakesReport(types, QUANT.containsMatchIn(text), URGENCY.containsMatchIn(text), CONTRAST.containsMatchIn(text))
    }

    /** True if a single sentence follows And → But → Therefore (in that order). */
    fun isAbt(sentence: String): Boolean {
        val a = ABT_AND.find(sentence)?.range?.first ?: return false
        val b = ABT_BUT.findAll(sentence).firstOrNull { it.range.first > a }?.range?.first ?: return false
        return ABT_THEREFORE.findAll(sentence).any { it.range.first > b }
    }

    fun hasAbt(text: String): Boolean = sentences(text).any { isAbt(it) } || isAbt(text.replace("\n", " ").take(600))

    fun complicationWordIndex(text: String): Int? {
        val m = COMPLICATION.find(text) ?: return null
        // End of the sentence holding the complication, measured in words.
        val end = text.indexOfAny(charArrayOf('.', '!', '?'), m.range.last).let { if (it < 0) text.length else it }
        return text.substring(0, end).split(Regex("\\s+")).count { it.isNotBlank() }
    }

    fun analyze(text: String): StoryReport {
        val words = text.split(Regex("\\s+")).filter { w -> w.any(Char::isLetterOrDigit) }
        val openingWords = (20 * WPM / 60)
        val opening = words.take(openingWords).joinToString(" ")
        val compIdx = COMPLICATION.find(text)?.range?.first
        val resIdx = RESOLUTION.find(text)?.range?.first
        val journey = sentences(text).filter { JOURNEY.containsMatchIn(it) }
        val st = stakes(text)
        val abt = hasAbt(text)
        val visual = VISUAL.containsMatchIn(text)
        val openTension = COMPLICATION.containsMatchIn(opening)
        val openRes = RESOLUTION.containsMatchIn(opening)
        val inOrder = compIdx != null && resIdx != null && compIdx <= resIdx ||
            (compIdx != null && resIdx != null && RESOLUTION.findAll(text).any { it.range.first > compIdx })

        var score = 0
        if (openTension) score += 20
        if (openRes) score += 10
        if (compIdx != null) score += 10
        if (resIdx != null) score += 10
        if (inOrder) score += 5
        if (st.quantified) score += 15
        if (st.types.any { it != StakeType.OPERATIONAL }) score += 10
        if (st.contrast) score += 10
        if (st.urgency) score += 5
        score += 5 - (journey.size * 5).coerceAtMost(5)
        score -= (journey.size * 4).coerceAtMost(20)

        return StoryReport(
            words = words.size,
            seconds = (words.size * 60 / WPM),
            journeySentences = journey,
            opening = opening,
            openingHasTension = openTension,
            openingHasResolution = openRes,
            hasComplication = compIdx != null,
            hasResolution = resIdx != null,
            arcInOrder = inOrder,
            complicationWordIndex = complicationWordIndex(text),
            abt = abt,
            stakes = st,
            visualAnchor = visual,
            score = score.coerceIn(0, 100)
        )
    }

    /** Offline de-chronologiser: tension and resolution sentences first, journey sentences cut. */
    fun reorder(text: String): String {
        val s = sentences(text)
        val journey = s.filter { JOURNEY.containsMatchIn(it) }.toSet()
        val keep = s.filterNot { it in journey }
        val tension = keep.filter { COMPLICATION.containsMatchIn(it) }
        val resolution = keep.filter { RESOLUTION.containsMatchIn(it) && it !in tension }
        val rest = keep.filterNot { it in tension || it in resolution }
        return (tension.take(1) + resolution.take(1) + rest + tension.drop(1) + resolution.drop(1)).joinToString(" ")
    }

    // ------------------------------------------------------------------ SCR builder checks

    data class ScrCheck(val ok: Boolean, val tip: String)

    fun checkSituation(s: String): ScrCheck = when {
        s.isBlank() -> ScrCheck(false, "One sentence everyone already agrees with — the baseline.")
        sentences(s).size > 1 -> ScrCheck(false, "Keep the Situation to ONE sentence.")
        COMPLICATION.containsMatchIn(s) -> ScrCheck(false, "Save the tension for the Complication — the Situation should be uncontroversial.")
        else -> ScrCheck(true, "Agreed baseline ✓")
    }

    fun checkComplication(c: String): ScrCheck {
        val st = stakes(c)
        return when {
            c.isBlank() -> ScrCheck(false, "What changed or threatens the baseline? Start with “However…”.")
            !COMPLICATION.containsMatchIn(c) -> ScrCheck(false, "Make the tension explicit: “However…”, “the risk is…”, “has outpaced…”.")
            !st.quantified -> ScrCheck(false, "Quantify it — how big, how many weeks, how much money or exposure?")
            st.types.none { it != StakeType.OPERATIONAL } -> ScrCheck(false, "Say why the board should care: financial, regulatory or reputational impact.")
            else -> ScrCheck(true, "Urgent, quantified tension ✓")
        }
    }

    fun checkResolution(r: String): ScrCheck = when {
        r.isBlank() -> ScrCheck(false, "The decisive action required — what, and by when.")
        !RESOLUTION.containsMatchIn(r) && !Regex("^\\s*\\w+ing\\b").containsMatchIn(r) -> ScrCheck(false, "Lead with the action: “Transitioning to…”, “I recommend…”.")
        !URGENCY.containsMatchIn(r) -> ScrCheck(false, "Add a timeframe: “within two quarters”, “by Q2”.")
        else -> ScrCheck(true, "Decisive, time-bound resolution ✓")
    }

    fun composeScr(s: String, c: String, r: String): String =
        listOf(s, c, r).map { it.trim() }.filter { it.isNotBlank() }
            .joinToString(" ") { if (it.last() in ".!?") it else "$it." }

    // ------------------------------------------------------------------ "So what? / At what cost?"

    /** Offline sceptical-executive pushback. Returns null when the statement lands. */
    fun soWhat(statement: String): String? {
        val st = stakes(statement)
        return when {
            st.types.none { it != StakeType.OPERATIONAL } && !st.quantified ->
                "So what? Why would the board care — what's the financial, regulatory or reputational impact?"
            !st.quantified -> "At what cost? Put a number on it — dollars, % of revenue, weeks of delay or size of exposure."
            st.types.none { it != StakeType.OPERATIONAL } -> "So what for the business? Translate the operational effect into money, regulatory risk or client trust."
            !st.urgency -> "By when does this bite? What does waiting one more quarter cost?"
            !st.contrast -> "Compared to what? Where must we be — and what's the cost of doing nothing?"
            else -> null
        }
    }
}

// =============================================================================== AI helpers

@Serializable
data class TensionArc(
    val metric: String = "",
    val now: String = "",
    val mustBe: String = "",
    val costOfInaction: String = "",
    val upside: String = "",
    val example: String = ""
)

@Serializable
data class SoWhatLadder(
    val id: String = UUID.randomUUID().toString(),
    val at: Long = System.currentTimeMillis(),
    val turns: List<StoryChallenge> = emptyList(),   // challenge = coach pushback, answer = user's statement
    val landed: Boolean = false
)

@Serializable
data class StoryChallenge(val challenge: String = "", val answer: String = "")

@Serializable
data class StoryBuild(
    val id: String = UUID.randomUUID().toString(),
    val createdAt: Long = System.currentTimeMillis(),
    val audience: String = "",
    val decision: String = "",
    val original: String = "",
    val situation: String = "",
    val complication: String = "",
    val resolution: String = "",
    val abt: String = "",
    val tension: TensionArc = TensionArc(),
    val opening20s: String = "",
    val script: String = "",
    val journeyCut: List<String> = emptyList(),
    val soWhat: List<StoryChallenge> = emptyList(),
    val visualAnchor: String = "",
    val engine: String = ""
)

object StoryCoach {

    fun builderSystem(language: String) = """
You are an executive storytelling coach trained in Barbara Minto's Pyramid Principle (SCR), the And–But–Therefore
(ABT) structure and the Data–Tension–Insight arc. Senior executives buy stories that diagnose an urgent business
tension, quantify the stakes and present a clear resolution — NOT chronological accounts of how the work was done.

Turn the user's raw material into a decision-driven narrative:
- Situation: ONE sentence, the agreed baseline.
- Complication: the disruption or risk, quantified (financial, regulatory or reputational impact; time).
- Resolution: the decisive action required, with a timeframe and the ask.
- ABT: one sentence, "[fact] and [fact], but [tension], therefore [action]."
- Tension arc: one metric, where we are now vs. where we must be, cost of inaction vs. upside of action,
  and ONE human or operational example that makes the number tangible.
- opening20s: the first ~45 words to say out loud — must contain the complication and the resolution.
- script: a ~2-minute spoken version (260–320 words), plain English, short sentences, no journey narration.
- journeyCut: short phrases from the original that narrate process/chronology and were removed.
- soWhat: 3 sceptical executive challenges ("So what?", "At what cost?", "Why now?") with crisp answers.
- visualAnchor: ONE chart or diagram that would carry the story on a single slide (no bullets).
NEVER invent numbers, names or dates. Where a figure is missing, write a placeholder like [ADD: cost per week].
${Languages.instruction(language)}

Return ONLY one JSON object in a ```json block:
{"situation":"","complication":"","resolution":"","abt":"",
 "tension":{"metric":"","now":"","mustBe":"","costOfInaction":"","upside":"","example":""},
 "opening20s":"","script":"","journeyCut":[""],"soWhat":[{"challenge":"","answer":""}],"visualAnchor":""}
""".trim()

    fun builderPrompt(material: String, audience: String, decision: String) = buildString {
        if (audience.isNotBlank()) appendLine("Audience: $audience")
        if (decision.isNotBlank()) appendLine("Decision or outcome I need: $decision")
        appendLine("RAW MATERIAL (deck text, notes or draft update):")
        appendLine(material.trim())
    }

    suspend fun build(settings: AppSettings, material: String, audience: String, decision: String): StoryBuild {
        val out = AiRouter.complete(
            settings, builderSystem(settings.contentLanguage),
            listOf(Turn(Turn.USER, builderPrompt(material, audience, decision))), search = false, maxTokens = 5000
        )
        val json = CourseGenerator.extractJson(out.text) ?: throw IOException("The story builder didn't return a usable result")
        val b = AppJson.decodeFromString<StoryBuild>(json)
        if (b.complication.isBlank() && b.script.isBlank()) throw IOException("The story builder returned an empty story")
        return b.copy(
            id = UUID.randomUUID().toString(), createdAt = System.currentTimeMillis(),
            audience = audience, decision = decision, original = material,
            script = b.script.replace("\\n", "\n"), engine = "${out.provider} story builder"
        )
    }

    /** Offline fallback: reorder + highlight, with an SCR scaffold for the user to complete. */
    fun offline(material: String, audience: String, decision: String): StoryBuild {
        val r = StoryAnalyzer.analyze(material)
        val reordered = StoryAnalyzer.reorder(material)
        val sents = StoryAnalyzer.sentences(reordered)
        return StoryBuild(
            audience = audience, decision = decision, original = material,
            situation = "[ADD: one-sentence agreed baseline]",
            complication = sents.firstOrNull { Regex("(?i)\\b(however|but|risk|gap|delay|outpaced|exposed)").containsMatchIn(it) } ?: "[ADD: the urgent tension, quantified]",
            resolution = decision.ifBlank { "[ADD: the decisive action and timeframe]" },
            opening20s = reordered.split(Regex("\\s+")).take(45).joinToString(" "),
            script = reordered,
            journeyCut = r.journeySentences.map { it.take(90) },
            engine = "Offline restructure — add an AI key in Profile for a full SCR/ABT rebuild"
        )
    }

    fun soWhatSystem(language: String) = """
You are a sceptical C-suite executive in a steering committee. The user states a point. Respond with ONE short
pushback (max 30 words) that starts with "So what?" or "At what cost?" or "Why now?", pushing them to quantify the
financial, regulatory or reputational impact, the urgency and the contrast with where we must be.
If their latest statement already quantifies business impact, timing and contrast, reply starting with "LANDS:"
followed by one sentence on why it now works. Be direct, never rude. ${Languages.instruction(language)}
""".trim()
}

// =============================================================================== program content

data class StoryStage(val id: String, val number: Int, val title: String, val emoji: String, val goal: String, val how: String)

object StoryProgram {
    val stages = listOf(
        StoryStage("dechrono", 1, "De-chronologise a real update", "✂️",
            "Open with the Complication and Resolution within the first 20 seconds.",
            "Paste an actual upcoming management update. We flag the “journey” (how the team analysed it) and check what's in your first 20 seconds."),
        StoryStage("oneslide", 2, "One slide, no bullets", "🖼️",
            "Deliver a 2-minute persuasive pitch with a single visual anchor — your voice carries the arc.",
            "Describe your one chart, then speak for two minutes. We score the arc, stakes, contrast and how you use the visual."),
        StoryStage("stakes", 3, "Contrast & stakes calibration", "🎯",
            "Turn passive observations into executive stakes — financial, regulatory or reputational.",
            "State an observation. The coach keeps asking “So what?” and “At what cost?” until it lands."),
        StoryStage("pacing", 4, "Playback & vocal pacing", "🎙️",
            "Pause ~2 seconds after the Complication; drop your pitch at key takeaways.",
            "Record a 90-second delivery. We measure pauses, rushing and pitch at phrase endings; optionally review a video.")
    )

    data class Program(val name: String, val focus: String, val bestFor: String, val url: String)

    val programs = listOf(
        Program("The Ariel Group", "Theatre-based presence and storytelling coaching",
            "Senior leaders who want to connect emotionally and command a room with authentic, high-stakes delivery.", "https://www.arielgroup.com"),
        Program("Duarte (Resonate / executive storytelling)", "Visual storytelling and persuasive presentation structure",
            "Structuring business presentations around audience transformation rather than information transfer.", "https://www.duarte.com"),
        Program("Minto Pyramid Principle workshops", "Top-down, SCR-based reasoning and writing",
            "Analytical leaders turning dense audit, risk or financial findings into crisp top-down arguments.", "https://www.barbaraminto.com")
    )

    fun weekKey(millis: Long = System.currentTimeMillis()): String {
        val d = java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        val wf = java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR
        val yf = java.time.temporal.IsoFields.WEEK_BASED_YEAR
        return "%d-W%02d".format(d.get(yf), d.get(wf))
    }

    /** Consecutive ISO weeks done, counting back from this week (or last week if this week isn't done yet). */
    fun weekStreak(weeks: List<String>, now: Long = System.currentTimeMillis()): Int {
        val set = weeks.toSet()
        var d = java.time.Instant.ofEpochMilli(now).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        if (weekKey(now) !in set) d = d.minusWeeks(1)
        var n = 0
        while (weekKey(d.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()) in set) { n++; d = d.minusWeeks(1) }
        return n
    }

    val routine = listOf(
        "Write your core message as ONE And–But–Therefore sentence.",
        "Record yourself delivering it on your phone (Pacing lab).",
        "Cut every qualifier — “basically”, “essentially”, “I feel like”.",
        "Deliver it without notes."
    )
}
