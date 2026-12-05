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
import kotlin.random.Random

// =============================================================================== language shifts

enum class ShiftCategory(val label: String, val why: String) {
    HEDGE("Hedging", "Hedges (“I think”, “maybe”) signal uncertainty and reduce perceived credibility."),
    MINIMIZER("Minimising", "Words like “just” and “a quick” shrink your point before you make it."),
    APOLOGY("Over-apologising", "Unneeded apologies frame you as an interruption. Thank people instead."),
    PERMISSION("Seeking permission", "Asking “does that make sense?” invites doubt. Invite questions confidently."),
    FILLER("Filler", "Fillers dilute your message. A short pause sounds more composed."),
    PASSIVE("Passive / no owner", "Passive voice hides who acted. Name the owner — it signals accountability."),
    JARGON("Jargon", "Jargon sounds like hiding. Plain English sounds like command of the subject."),
    INTENSIFIER("Hype words", "“Very”, “extremely”, “game-changing” are weaker than a number."),
    WEAK_CLOSE("Weak close", "End with the ask or the decision — not with “any questions?”.")
}

data class LanguageShift(val pattern: String, val category: ShiftCategory, val suggestion: String, val weak: String, val strong: String)

data class Finding(val start: Int, val end: Int, val matched: String, val shift: LanguageShift)

data class ScriptMetrics(
    val words: Int,
    val sentences: Int,
    val avgSentenceLength: Double,
    val longSentences: Int,
    val findings: List<Finding>,
    val gravitas: Int,
    val plainEnglish: Int,
    val blufFirst: Boolean,
    val speakingSeconds: Int
) {
    fun count(c: ShiftCategory) = findings.count { it.shift.category == c }
}

/** Offline analyser for gravitas, plain English and BLUF — deterministic and explainable. */
object ExecLanguage {

    private fun s(p: String, c: ShiftCategory, sug: String, weak: String, strong: String) = LanguageShift(p, c, sug, weak, strong)

    val SHIFTS: List<LanguageShift> = listOf(
        // Hedging
        s("i think", ShiftCategory.HEDGE, "State it: “I recommend…” / “The data shows…”", "I think we should delay the launch.", "I recommend we delay the launch by two weeks."),
        s("i feel like", ShiftCategory.HEDGE, "Say what you conclude, not what you feel", "I feel like the vendor is a risk.", "The vendor is our biggest delivery risk."),
        s("i guess", ShiftCategory.HEDGE, "Commit to the point", "I guess we could try option B.", "Option B is the better choice."),
        s("maybe", ShiftCategory.HEDGE, "Remove, or give a probability", "Maybe we'll hit the target.", "We have a 70% chance of hitting the target."),
        s("perhaps", ShiftCategory.HEDGE, "Remove, or quantify the uncertainty", "Perhaps we should review it.", "Let's review it on Friday."),
        s("sort of", ShiftCategory.HEDGE, "Be precise", "It's sort of behind schedule.", "It's two weeks behind schedule."),
        s("kind of", ShiftCategory.HEDGE, "Be precise", "The numbers are kind of low.", "Revenue is 8% below plan."),
        s("i'm not sure but", ShiftCategory.HEDGE, "Lead with what you do know", "I'm not sure but I think costs went up.", "Costs rose 6%; I'll confirm the drivers by Monday."),
        s("might be worth", ShiftCategory.HEDGE, "Make the recommendation", "It might be worth looking at automation.", "We should automate the reconciliation step."),
        s("hopefully", ShiftCategory.HEDGE, "Commit to an outcome and date", "Hopefully it'll be done soon.", "It will be done by 15 March."),
        s("probably", ShiftCategory.HEDGE, "Give your confidence level instead", "It's probably fine.", "I'm confident it's fine — testing passed."),
        // Minimisers
        s("just", ShiftCategory.MINIMIZER, "Delete “just”", "I just wanted to flag a risk.", "I want to flag a risk."),
        s("a quick question", ShiftCategory.MINIMIZER, "Ask it directly", "A quick question on the budget…", "On the budget: can we move 10% to Q3?"),
        s("a small thing", ShiftCategory.MINIMIZER, "Let them judge its size", "A small thing, but the date slipped.", "The go-live date has moved to 2 April."),
        s("a little bit", ShiftCategory.MINIMIZER, "Quantify", "We're a little bit over budget.", "We're 4% over budget."),
        // Apology
        s("sorry to bother", ShiftCategory.APOLOGY, "Thank instead, then state the point", "Sorry to bother you, but…", "Thanks for the time — here's what I need."),
        s("sorry", ShiftCategory.APOLOGY, "Apologise only for real mistakes", "Sorry, can I add something?", "I'd like to add one point."),
        s("apologies for", ShiftCategory.APOLOGY, "Thank them for their patience instead", "Apologies for the long email.", "Thanks for reading — the key points are below."),
        // Permission
        s("does that make sense", ShiftCategory.PERMISSION, "Ask “What questions do you have?”", "Does that make sense?", "What questions do you have?"),
        s("if that's okay", ShiftCategory.PERMISSION, "State the plan", "I'll present first, if that's okay.", "I'll present first, then we'll discuss."),
        s("if you don't mind", ShiftCategory.PERMISSION, "Make the request plainly", "If you don't mind, could you review it?", "Please review it by Thursday."),
        s("can i just", ShiftCategory.PERMISSION, "Just say it", "Can I just add a point?", "One more point:"),
        // Filler
        s("basically", ShiftCategory.FILLER, "Delete", "Basically, we need more time.", "We need two more weeks."),
        s("actually", ShiftCategory.FILLER, "Delete unless you're correcting something", "We actually finished early.", "We finished early."),
        s("literally", ShiftCategory.FILLER, "Delete", "It literally took forever.", "It took six weeks."),
        s("you know", ShiftCategory.FILLER, "Pause instead", "It's, you know, a big change.", "It's a big change."),
        s("to be honest", ShiftCategory.FILLER, "Delete — implies you weren't before", "To be honest, it's late.", "It's late."),
        s("in order to", ShiftCategory.FILLER, "Use “to”", "In order to meet the date…", "To meet the date…"),
        s("um", ShiftCategory.FILLER, "Pause instead", "Um, the plan is…", "The plan is…"),
        s("uh", ShiftCategory.FILLER, "Pause instead", "Uh, next slide.", "Next slide."),
        // Passive
        s("mistakes were made", ShiftCategory.PASSIVE, "Own it: “We made a mistake in…”", "Mistakes were made in testing.", "We missed two defects in testing; here's the fix."),
        s("it was decided", ShiftCategory.PASSIVE, "Name who decided", "It was decided to pause the project.", "The steering committee paused the project."),
        s("it has been noted", ShiftCategory.PASSIVE, "Say who noticed what", "It has been noted that costs rose.", "Finance found costs rose 6%."),
        // Jargon
        s("leverage", ShiftCategory.JARGON, "Use “use”", "We'll leverage the existing platform.", "We'll use the existing platform."),
        s("synergies", ShiftCategory.JARGON, "Say the actual benefit", "This unlocks synergies.", "Combining the teams saves 1.2M a year."),
        s("circle back", ShiftCategory.JARGON, "“Follow up”", "Let's circle back next week.", "I'll follow up next Tuesday."),
        s("touch base", ShiftCategory.JARGON, "“Talk” / “meet”", "Let's touch base tomorrow.", "Let's talk tomorrow at 10."),
        s("move the needle", ShiftCategory.JARGON, "Say the measurable change", "This will move the needle.", "This lifts conversion by 2 points."),
        s("bandwidth", ShiftCategory.JARGON, "“Time” or “capacity”", "We don't have bandwidth.", "The team is at full capacity until May."),
        s("low-hanging fruit", ShiftCategory.JARGON, "“Quick wins”, named", "Let's grab the low-hanging fruit.", "Let's start with the three quick wins."),
        s("deep dive", ShiftCategory.JARGON, "“Detailed review”", "We'll do a deep dive.", "We'll do a detailed review on Friday."),
        s("going forward", ShiftCategory.JARGON, "Delete or say “from now on”", "Going forward, we'll report weekly.", "From now on, we'll report weekly."),
        s("utilise", ShiftCategory.JARGON, "“Use”", "We'll utilise the budget.", "We'll use the budget."),
        s("utilize", ShiftCategory.JARGON, "“Use”", "We'll utilize the budget.", "We'll use the budget."),
        s("holistic", ShiftCategory.JARGON, "Say what's included", "A holistic approach.", "An approach covering people, process and systems."),
        s("best-in-class", ShiftCategory.JARGON, "Show the comparison", "A best-in-class solution.", "The fastest option we tested — 40% quicker."),
        s("paradigm", ShiftCategory.JARGON, "Say what changes", "A paradigm shift in operations.", "Operations move from monthly to daily checks."),
        // Intensifiers
        s("very", ShiftCategory.INTENSIFIER, "Use a number or a stronger word", "A very big risk.", "Our largest risk: 2M exposure."),
        s("really", ShiftCategory.INTENSIFIER, "Delete or quantify", "It's really important.", "It's our top priority this quarter."),
        s("extremely", ShiftCategory.INTENSIFIER, "Quantify", "Extremely successful pilot.", "The pilot cut processing time by 35%."),
        s("game-changing", ShiftCategory.INTENSIFIER, "Show the effect", "A game-changing tool.", "A tool that halves review time."),
        s("revolutionary", ShiftCategory.INTENSIFIER, "Show the effect", "A revolutionary approach.", "An approach that removes three manual steps."),
        // Weak close
        s("any questions", ShiftCategory.WEAK_CLOSE, "Close with the ask, then invite questions", "So… any questions?", "I'm asking for approval today. What questions do you have?"),
        s("that's all i have", ShiftCategory.WEAK_CLOSE, "Restate the bottom line", "That's all I have.", "To recap: approve option A and we launch on 1 May."),
        s("i'll stop there", ShiftCategory.WEAK_CLOSE, "End on the ask", "I'll stop there.", "The decision we need today is…"),
        s("hope this helps", ShiftCategory.WEAK_CLOSE, "End with the next step", "Hope this helps!", "Next step: I'll send the plan by Friday.")
    )

    private val compiled: List<Pair<Regex, LanguageShift>> = SHIFTS.map {
        Regex("(?<![\\w'])" + Regex.escape(it.pattern).replace("'", "['’]") + "(?![\\w'])", RegexOption.IGNORE_CASE) to it
    }
    private val passiveRegex = Regex("\\b(was|were|been|being|is|are)\\s+(\\w+ed|done|made|taken|given|seen|known|shown|found|built|chosen)\\b", RegexOption.IGNORE_CASE)
    private val passiveShift = LanguageShift("(passive)", ShiftCategory.PASSIVE, "Name who did it: “We / the team / I …”", "The report was reviewed.", "The audit team reviewed the report.")

    private val BLUF_MARKERS = Regex(
        "\\b(i recommend|we recommend|my recommendation|i propose|we propose|bottom line|in short|the answer is|i need|we need|i'm asking|we're asking|" +
            "decision|decide|approve|approval|we will|we should|we must|the headline|we are on track|we're on track|we are behind|we're behind|" +
            "the key point|the short answer|we've decided|i've decided)\\b",
        RegexOption.IGNORE_CASE
    )

    fun sentences(text: String): List<String> =
        text.split(Regex("(?<=[.!?])\\s+|\\n+")).map { it.trim() }.filter { it.isNotBlank() }

    fun findings(text: String): List<Finding> {
        val out = mutableListOf<Finding>()
        compiled.forEach { (re, shift) ->
            re.findAll(text).forEach { m -> out += Finding(m.range.first, m.range.last + 1, m.value, shift) }
        }
        passiveRegex.findAll(text).forEach { m ->
            if (out.none { it.start <= m.range.first && it.end > m.range.first }) out += Finding(m.range.first, m.range.last + 1, m.value, passiveShift)
        }
        // Drop overlaps (prefer longer, earlier matches: "sorry to bother" over "sorry").
        val sorted = out.sortedWith(compareBy<Finding> { it.start }.thenByDescending { it.end - it.start })
        val kept = mutableListOf<Finding>()
        sorted.forEach { f -> if (kept.none { f.start < it.end && it.start < f.end }) kept += f }
        return kept
    }

    fun blufFirst(text: String): Boolean {
        val first = sentences(text).firstOrNull() ?: return false
        // A heavily hedged / apologetic opener isn't a bottom line, even if it contains "we should".
        val softeners = findings(first).count {
            it.shift.category in setOf(ShiftCategory.HEDGE, ShiftCategory.MINIMIZER, ShiftCategory.APOLOGY, ShiftCategory.PERMISSION)
        }
        if (softeners >= 2) return false
        // A short, direct opener ("Automate first.", "We're two weeks late.") is a bottom line too.
        val background = Regex("^(so|well|um|uh|as you know|back in|there (are|is)|first of all|let me|to give (some )?context|i want to start|i'd like to start|before i|thanks for|good (morning|afternoon))\\b", RegexOption.IGNORE_CASE)
        if (first.split(Regex("\\s+")).size <= 10 && softeners == 0 && !background.containsMatchIn(first)) return true
        return BLUF_MARKERS.containsMatchIn(first) ||
            Regex("^(yes|no)\\b", RegexOption.IGNORE_CASE).containsMatchIn(first) ||
            (Regex("\\d").containsMatchIn(first) && first.split(" ").size <= 30)
    }

    fun analyze(text: String): ScriptMetrics {
        val words = text.split(Regex("\\s+")).filter { it.any(Char::isLetterOrDigit) }
        val sents = sentences(text)
        val avg = if (sents.isEmpty()) 0.0 else words.size.toDouble() / sents.size
        val long = sents.count { it.split(Regex("\\s+")).size > 25 }
        val f = findings(text)
        val per100 = (words.size / 100.0).coerceAtLeast(1.0)

        val gravCount = f.sumOf {
            when (it.shift.category) {
                ShiftCategory.HEDGE, ShiftCategory.MINIMIZER, ShiftCategory.APOLOGY, ShiftCategory.PERMISSION,
                ShiftCategory.WEAK_CLOSE, ShiftCategory.FILLER -> 1.0
                ShiftCategory.INTENSIFIER -> 0.5
                ShiftCategory.PASSIVE -> 0.6
                ShiftCategory.JARGON -> 0.4
            }
        }
        val gravitas = (100 - 14 * gravCount / per100).toInt().coerceIn(0, 100)

        val jargon = f.count { it.shift.category == ShiftCategory.JARGON }
        val passive = f.count { it.shift.category == ShiftCategory.PASSIVE }
        val longWords = words.count { w -> w.count { it.isLetter() } >= 12 }
        var plain = 100.0
        if (avg > 16) plain -= (avg - 16) * 3
        plain -= 100.0 * longWords / words.size.coerceAtLeast(1) * 2
        plain -= 12 * jargon / per100
        plain -= 8 * passive / per100
        plain -= 4.0 * long

        return ScriptMetrics(
            words = words.size,
            sentences = sents.size,
            avgSentenceLength = avg,
            longSentences = long,
            findings = f,
            gravitas = gravitas,
            plainEnglish = plain.toInt().coerceIn(0, 100),
            blufFirst = blufFirst(text),
            speakingSeconds = (words.size / 140.0 * 60).toInt()
        )
    }

    /** Safe, deterministic clean-up used when no AI key is set. */
    fun quickCleanUp(text: String): String {
        var t = text
        val replacements = listOf(
            "in order to" to "to", "utilise" to "use", "utilize" to "use", "leverage" to "use", "circle back" to "follow up",
            "touch base" to "talk", "going forward, " to "", "going forward" to "from now on", "deep dive" to "detailed review",
            "low-hanging fruit" to "quick wins", "bandwidth" to "capacity", "does that make sense?" to "What questions do you have?",
            "sorry to bother you, but " to "", "i just wanted to" to "I want to", "just wanted to" to "want to",
            "basically, " to "", "basically " to "", "to be honest, " to "", "actually, " to "", "you know, " to "", "literally " to "",
            "i think we should" to "I recommend we", "i think that " to "", "i feel like " to "", "kind of " to "", "sort of " to "",
            "any questions?" to "What questions do you have?", "maybe " to "", "perhaps " to "", "very " to "", "really " to ""
        )
        replacements.forEach { (a, b) ->
            t = Regex("(?<![\\w])" + Regex.escape(a), RegexOption.IGNORE_CASE).replace(t) { m ->
                if (b.isEmpty()) "" else if (m.value.first().isUpperCase()) b.replaceFirstChar { it.uppercase() } else b
            }
        }
        // Re-capitalise sentence starts, drop back-to-back duplicate sentences, tidy spaces.
        t = Regex("(^|[.!?]\\s+)([a-z])").replace(t) { it.groupValues[1] + it.groupValues[2].uppercase() }
        t = Regex("([^.!?]+[.!?])(\\s+\\1)+").replace(t) { it.groupValues[1] }
        return t.replace(Regex("[ \\t]{2,}"), " ").trim()
    }
}

// =============================================================================== frameworks

data class Framework(
    val id: String,
    val name: String,
    val emoji: String,
    val whenToUse: String,
    val steps: List<Pair<String, String>>,
    val example: String,
    val watchOut: String
)

object Frameworks {
    val all = listOf(
        Framework("bluf", "Bottom Line Up Front (BLUF)", "🎯",
            "Updates, emails, exec briefings — whenever a senior person has 30 seconds.",
            listOf(
                "Bottom line" to "“We should [decision] / We are [status].”",
                "Why" to "“Because [the one reason that matters most].”",
                "Key detail" to "“The numbers: [1–3 facts].”",
                "Ask" to "“I need [what] from [whom] by [when].”"
            ),
            "Bottom line: we're two weeks late on the risk dashboard, but the board date is safe. The vendor API changed; we've already rebuilt the connector. I need sign-off on the revised test plan by Thursday.",
            "Don't bury the bad news under background. Lead with it, then the fix."),
        Framework("prep", "PREP for impromptu questions", "⚡",
            "Unexpected questions in meetings, Q&A, “what do you think?” moments.",
            listOf(
                "Point" to "“My view is…” — answer in one sentence.",
                "Reason" to "“Because…” — the single strongest reason.",
                "Example" to "“For example, last quarter…” — a fact, number or story.",
                "Point" to "“So, my recommendation is…” — restate, sharper."
            ),
            "We should automate before we hire. Because the bottleneck is manual reconciliation, not headcount. Last quarter, two analysts spent 60% of their time on it. So: automate first, then reassess hiring in June.",
            "Pause one beat before answering — it reads as thoughtful, not slow."),
        Framework("tradeoff", "Trade-off framing", "⚖️",
            "Proposals, budget asks, prioritisation — any time you recommend one option over another.",
            listOf(
                "Options" to "“We have two realistic options: A and B.”",
                "Gain vs cost" to "“A gets us [benefit] at the cost of [cost]. B gets us [benefit] but [cost].”",
                "Criterion" to "“What matters most right now is [criterion].”",
                "Recommendation" to "“So I recommend A. What we give up is [X]; we'll mitigate it by [Y].”"
            ),
            "Two options: ship on 1 May with core features, or wait to 15 May for the full set. Shipping now protects the client commitment; waiting gives us reporting. Client trust matters most this quarter, so I recommend we ship on 1 May and add reporting in a fast-follow on 20 May.",
            "Naming the downside yourself builds credibility — the audience trusts a recommendation that admits its cost."),
        Framework("pivot", "Strategic pivot (Acknowledge → Bridge → Message)", "🔀",
            "Hostile, loaded or off-topic questions; questions you can't fully answer yet.",
            listOf(
                "Acknowledge" to "“That's a fair concern.” / “I understand why you'd ask.”",
                "Answer what you can" to "“What I can tell you is…” — give the honest part first.",
                "Bridge" to "“What matters most here is…” / “The bigger picture is…”",
                "Message" to "Your key point, with evidence."
            ),
            "That's a fair challenge — last year's rollout did stall. What's different now is ownership: one accountable lead, weekly milestones, and a budget gate at each phase. We've already hit the first two milestones on time.",
            "Pivot to add context, never to dodge. If you can't answer, say when you will."),
        Framework("whatsowhat", "What? So what? Now what?", "🧭",
            "Status updates and incident briefings.",
            listOf(
                "What?" to "The fact: “Reconciliation failed overnight for 2 entities.”",
                "So what?" to "The impact: “Month-end close is at risk by one day.”",
                "Now what?" to "The action and ask: “We've rerun it; I need IT to patch the job by 3pm.”"
            ),
            "Overnight reconciliation failed for two entities. That puts month-end close at risk by a day. We've rerun it manually, and I need IT to patch the job by 3pm today.",
            "Keep each part to one or two sentences."),
        Framework("scr", "Situation–Complication–Resolution (Minto)", "🏛️",
            "Board papers, steering committees, audit and risk findings — any story that must end in a decision.",
            listOf(
                "Situation" to "ONE sentence of agreed baseline: “Our control environment met all regulatory benchmarks last year.”",
                "Complication" to "The disruption, quantified: “However, rapid AI deployment across three business lines has outpaced our legacy review cycle, creating a blind spot.”",
                "Resolution" to "The decisive action and timeframe: “Transitioning to continuous, risk-based assurance closes this gap within two quarters.”"
            ),
            "Our regional control environment met all regulatory benchmarks last year. However, rapid AI deployment across three business lines has outpaced our legacy review cycle, creating a blind spot. Transitioning to continuous, risk-based assurance closes this gap within two quarters.",
            "Don't narrate how the team found the issue. The Situation is one sentence; the energy goes into the Complication."),
        Framework("abt", "And–But–Therefore (ABT)", "➡️",
            "Opening line of any update, email subject, elevator pitch — your core message in one breath.",
            listOf(
                "And" to "Agreement: two facts the room already accepts.",
                "But" to "Tension: the problem that creates urgency.",
                "Therefore" to "Action: what we're doing or what you need to decide."
            ),
            "We have standardised 80% of our global workflows, and the remaining 20% are in scope this year, but fragmented data handoffs still delay risk visibility by three weeks; therefore, we are centralising intake onto a single platform in Q2.",
            "“And, and, and” is a list, not a story. Without the “But” there's no reason to act."),
        Framework("dti", "Data–Tension–Insight arc", "📈",
            "Turning a dashboard or analysis into something executives feel — budget asks, risk escalations.",
            listOf(
                "Data" to "ONE critical metric — not ten.",
                "Tension" to "Contrast: where we are vs. where we must be; the cost of inaction vs. the upside of action.",
                "Insight" to "Ground it in one human or operational example so the number becomes tangible."
            ),
            "Risk visibility lags by 21 days; our appetite statement says 5. Every week of lag is a week a breach can grow unseen — last quarter a mis-booked trade sat for 19 days before anyone saw it. Centralising intake gets us to 5 days by Q3.",
            "Executives remember one number and one story. Pick the metric that best shows the gap.")
    )
}

// =============================================================================== impromptu bank

data class ImpromptuQuestion(val text: String, val framework: String)

object Impromptu {
    val bank = listOf(
        ImpromptuQuestion("Your CFO asks: “Should we hire two more analysts or invest in automation?”", "prep"),
        ImpromptuQuestion("“What's the biggest risk to your project right now?”", "prep"),
        ImpromptuQuestion("“Why should we prioritise your initiative over the others?”", "prep"),
        ImpromptuQuestion("“What would you do differently if you ran this team?”", "prep"),
        ImpromptuQuestion("“Give me the one-line status of your workstream.”", "bluf"),
        ImpromptuQuestion("“Where are we on the audit findings remediation?”", "bluf"),
        ImpromptuQuestion("“Can you summarise that 30-page report in a minute?”", "bluf"),
        ImpromptuQuestion("“Should we launch on time with fewer features, or delay two weeks?”", "tradeoff"),
        ImpromptuQuestion("“We can fund one of two projects this year. Which one, and why?”", "tradeoff"),
        ImpromptuQuestion("“Should we build this in-house or buy a vendor product?”", "tradeoff"),
        ImpromptuQuestion("“Isn't this just another failed initiative like last year's?”", "pivot"),
        ImpromptuQuestion("“Why is your team always the one asking for more budget?”", "pivot"),
        ImpromptuQuestion("“Can you guarantee this won't slip again?”", "pivot"),
        ImpromptuQuestion("“Who's to blame for the delay?”", "pivot"),
        ImpromptuQuestion("“What happened with yesterday's system outage?”", "whatsowhat"),
        ImpromptuQuestion("“Quick update on the client escalation, please.”", "whatsowhat")
    )

    fun random(framework: String? = null, rnd: Random = Random.Default): ImpromptuQuestion =
        bank.filter { framework == null || it.framework == framework }.ifEmpty { bank }.random(rnd)

    fun checksFor(framework: String): List<DrillCheck> = when (framework) {
        "bluf" -> listOf(DrillCheck.BLUF_FIRST, DrillCheck.SPECIFIC, DrillCheck.NO_HEDGES, DrillCheck.CONCISE)
        "tradeoff" -> listOf(DrillCheck.BLUF_FIRST, DrillCheck.TRADE_OFF, DrillCheck.GIVES_REASON, DrillCheck.NO_HEDGES)
        "pivot" -> listOf(DrillCheck.BRIDGE, DrillCheck.SPECIFIC, DrillCheck.NO_HEDGES)
        "whatsowhat" -> listOf(DrillCheck.BLUF_FIRST, DrillCheck.SPECIFIC, DrillCheck.CLEAR_ASK, DrillCheck.CONCISE)
        else -> listOf(DrillCheck.PREP_SHAPE, DrillCheck.BLUF_FIRST, DrillCheck.NO_HEDGES, DrillCheck.NO_FILLERS)
    }

    fun asDrill(q: ImpromptuQuestion): SpeakingDrill = SpeakingDrill(
        id = "imp-" + q.text.hashCode(),
        track = Track.EXECUTIVE,
        title = "Impromptu · " + (Frameworks.all.firstOrNull { it.id == q.framework }?.name ?: "PREP"),
        prompt = q.text,
        example = Frameworks.all.firstOrNull { it.id == q.framework }?.example.orEmpty(),
        targetWords = 35..140,
        checks = checksFor(q.framework)
    )
}

// =============================================================================== AI script studio

enum class ScriptContext(val label: String, val brief: String) {
    BOARD("Board / ExCo update", "senior decision-makers with little time; lead with the decision, risk and ask"),
    STATUS("Status update", "use What? So what? Now what?; crisp facts and next steps"),
    PITCH("Proposal / pitch", "frame the trade-offs honestly and end with a clear ask"),
    TOWNHALL("Town hall / all-hands", "broad audience; clear, human, confident and motivating without hype"),
    QA("Q&A preparation", "short answers using PREP; prepare for hostile questions with acknowledge–bridge–message"),
    SPEECH("Speech / keynote", "one memorable message, a short story or example, and a strong close")
}

enum class ScriptLength(val label: String, val instruction: String) {
    KEEP("Same length", "Keep roughly the same length."),
    SHORTER("~30% shorter", "Cut it by about 30% without losing any decision, fact or number."),
    ONE_MINUTE("1-minute version", "Make it a 1-minute spoken version (about 130–150 words).")
}

@Serializable
data class ScriptChange(val before: String = "", val after: String = "", val why: String = "")

@Serializable
data class ToughQuestion(val question: String = "", val answer: String = "")

@Serializable
data class ScriptEdit(
    val id: String = UUID.randomUUID().toString(),
    val createdAt: Long = System.currentTimeMillis(),
    val context: ScriptContext = ScriptContext.BOARD,
    val audience: String = "",
    val original: String = "",
    val headline: String = "",
    val script: String = "",
    val changes: List<ScriptChange> = emptyList(),
    val questions: List<ToughQuestion> = emptyList(),
    val delivery: List<String> = emptyList(),
    val engine: String = ""
)

@Serializable
private data class AiScript(
    val headline: String = "",
    val script: String = "",
    val changes: List<ScriptChange> = emptyList(),
    val questions: List<ToughQuestion> = emptyList(),
    val delivery: List<String> = emptyList()
)

object ScriptStudio {

    fun system(language: String) = """
You are an executive communications coach and editor. Rewrite the user's script so it sounds natural when spoken,
uses plain English, carries gravitas and lands with impact.

Editing rules:
- Bottom Line Up Front: the first one or two sentences state the decision, recommendation, status or ask.
- Plain English: short sentences (mostly under 20 words), common words, active voice with a named owner.
- Gravitas: remove hedges (I think, maybe, just, sort of), apologies, permission-seeking (does that make sense?),
  fillers and hype words. Replace adjectives with numbers where the user supplied numbers.
- Where options exist, frame the trade-off honestly: what we gain, what it costs, why this choice.
- End with a clear ask or next step (what, who, by when) — never "any questions?".
- Sound like a confident human, not a press release. Contractions are fine. No buzzwords.
- NEVER invent facts, numbers, names or dates. If a fact would strengthen a point but is missing, insert a
  placeholder like [ADD: % change vs plan].
- Keep the speaker's meaning, commitments and any caveats that genuinely matter (e.g. legal, risk, regulatory).
${Languages.instruction(language)}

Return ONLY one JSON object in a ```json block:
{"headline":"the one-sentence bottom line",
 "script":"the full rewritten script, paragraphs separated by \n\n",
 "changes":[{"before":"short original phrase","after":"new phrase","why":"one-line reason"}],
 "questions":[{"question":"likely tough question from this audience","answer":"a PREP-shaped answer in 2–4 sentences"}],
 "delivery":["short delivery tip, e.g. where to pause or which number to stress"]}
Give 4–8 changes, 3 questions and 3 delivery tips.
""".trim()

    fun userPrompt(script: String, context: ScriptContext, audience: String, length: ScriptLength): String = buildString {
        appendLine("Context: ${context.label} — ${context.brief}.")
        if (audience.isNotBlank()) appendLine("Audience: $audience")
        appendLine("Length: ${length.instruction}")
        appendLine()
        appendLine("SCRIPT:")
        appendLine(script.trim())
    }

    suspend fun edit(settings: AppSettings, script: String, context: ScriptContext, audience: String, length: ScriptLength): ScriptEdit {
        val out = AiRouter.complete(
            settings, system(settings.contentLanguage),
            listOf(Turn(Turn.USER, userPrompt(script, context, audience, length))),
            search = false, maxTokens = 5000
        )
        val json = CourseGenerator.extractJson(out.text) ?: throw IOException("The editor didn't return a usable result")
        val r = AppJson.decodeFromString<AiScript>(json)
        if (r.script.isBlank()) throw IOException("The editor returned an empty script")
        return ScriptEdit(
            context = context, audience = audience, original = script,
            headline = r.headline, script = r.script.replace("\\n", "\n"),
            changes = r.changes.filter { it.after.isNotBlank() || it.before.isNotBlank() },
            questions = r.questions.filter { it.question.isNotBlank() },
            delivery = r.delivery.filter { it.isNotBlank() },
            engine = "${out.provider} executive editor"
        )
    }

    /** Offline fallback: safe clean-up plus coaching notes from the analyser. */
    fun offline(script: String, context: ScriptContext, audience: String): ScriptEdit {
        val cleaned = ExecLanguage.quickCleanUp(script)
        val m = ExecLanguage.analyze(script)
        val changes = m.findings.distinctBy { it.shift.pattern }.take(8).map {
            ScriptChange(it.matched, it.shift.suggestion, it.shift.category.why)
        }
        val tips = buildList {
            if (!m.blufFirst) add("Move your recommendation or ask into the first sentence (BLUF).")
            if (m.avgSentenceLength > 18) add("Average sentence is ${m.avgSentenceLength.toInt()} words — split long sentences so they're easy to say in one breath.")
            if (m.count(ShiftCategory.WEAK_CLOSE) > 0 || !Regex("\\b(need|ask|approve|decision|by (monday|tuesday|wednesday|thursday|friday|\\d))", RegexOption.IGNORE_CASE).containsMatchIn(script.takeLast(300)))
                add("End with a clear ask: what you need, from whom, by when.")
            add("Pause after your bottom line — silence signals confidence.")
        }
        return ScriptEdit(
            context = context, audience = audience, original = script,
            headline = ExecLanguage.sentences(cleaned).firstOrNull().orEmpty(),
            script = cleaned, changes = changes, delivery = tips,
            engine = "Offline clean-up — add an AI key in Profile for a full executive rewrite"
        )
    }
}
