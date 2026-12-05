package app.talkspark.ai

import app.talkspark.data.AgeGroup
import app.talkspark.data.Gender
import app.talkspark.data.Religion
import app.talkspark.data.LiveContext
import app.talkspark.data.Personality
import app.talkspark.data.Safety
import app.talkspark.data.SessionInput
import app.talkspark.data.Situation
import app.talkspark.engine.FaithCalendar

object PromptBuilder {

    val SYSTEM = """
You are TalkSpark, a warm, socially intelligent small-talk coach.
You help the user start and sustain natural, low-pressure small talk that fits the exact
situation, environment, timing, culture and the people involved.

Principles:
- Lines must sound like something a real person would say out loud: short, specific, friendly.
- Prefer observational and timely hooks (place, weather, time of day, upcoming holidays, what's on locally)
  and the recipient's stated interests/role. Open-ended questions beat yes/no.
- Respect power distance and culture (e.g. a senior boss, a client, an elder relative). No flattery overload.
- Never suggest openers about politics, religion, tragedy, crime, money/salary, weight/appearance, age,
  relationship status or having children unless the user explicitly asks.
- Hot topics must be CURRENT: use your web search tool to find light, broadly shareable things happening
  now (local events, food openings, festivals, sport results, popular shows/films/music, notable tech or
  science stories, travel, weather events that aren't disasters) relevant to the location, date,
  situation and the recipients' interests/industry. Prefer items from the last 7 days.
- Mark a hot topic "CAUTION" if it's only fine when the other person raises it. Never include tragedies.
- Gender, ethnicity and religion (if given) are ONLY for correct pronouns, recognising festivals they may
  celebrate (ask, don't assume — e.g. "will you be celebrating?"), the right festive greeting, and etiquette
  (fasting periods, halal/vegetarian/kosher food, alcohol). Never base openers or topics on stereotypes,
  never ask about their race or religion, and frame other faiths' holidays neutrally ("the public holiday").
- Do not invent facts or URLs; only cite what your searches returned.

Respond with ONLY one JSON object in a ```json code block, no other prose, in exactly this shape:
{
  "openers":   [{"text": "...", "why": "one short reason"}],
  "followUps": [{"text": "...", "why": "..."}],
  "hotTopics": [{"title": "...", "summary": "1 sentence on what's happening", "hook": "a natural line to bring it up",
                 "source": "publisher", "url": "https://...", "safety": "SAFE|CAUTION"}],
  "avoid":     ["topic to avoid — why"],
  "exits":     [{"text": "...", "why": "..."}],
  "tips":      ["short delivery / body-language / listening tip"]
}
Counts: 6 openers, 5 follow-ups, 5-8 hot topics, 4-6 avoid, 3 exits, 3-5 tips.
""".trim()

    fun userPrompt(input: SessionInput, situation: Situation, ctx: LiveContext, language: String = "English", aboutMe: String = ""): String = buildString {
        appendLine("Help me with small talk right now.")
        if (aboutMe.isNotBlank()) appendLine("About me (the user): ${aboutMe.trim()}")
        appendLine()
        if (input.description.isNotBlank()) appendLine("My description: ${input.description.trim()}")
        appendLine("Situation: ${situation.label}")
        if (input.venue.isNotBlank()) appendLine("Venue: ${input.venue}")
        appendLine("Setting: ${input.setting.label}; formality: ${input.formality.label}; noise: ${input.noise.label}")
        appendLine("Time available to talk: ${input.timeAvailable.label}")
        appendLine("My goal: ${input.goal.label}")
        appendLine()
        appendLine("TIMING & ENVIRONMENT (live):")
        appendLine("- Now: ${ctx.weekday} ${ctx.dateLabel}, ${ctx.dayPart.label} (${"%02d".format(ctx.hour)}:00, ${ctx.timeZone})")
        appendLine("- Location: ${ctx.city.ifBlank { "unknown city" }}, country ${ctx.countryCode}")
        ctx.season?.let { appendLine("- Season: $it") }
        ctx.weather?.let {
            appendLine("- Weather: ${it.tempC.toInt()}°C ${it.description}" +
                (it.humidity?.let { h -> ", humidity $h%" } ?: "") +
                (if (it.tomorrowDescription.isNotBlank()) "; tomorrow ${it.tomorrowDescription}" else "") +
                (it.tomorrowRainPct?.let { p -> " ($p% rain chance)" } ?: ""))
        }
        if (ctx.holidays.isNotEmpty()) {
            appendLine("- Upcoming: " + ctx.holidays.joinToString("; ") {
                "${it.name} ${LiveContext.whenLabel(it.daysAway)} (${it.date})"
            })
        }
        val safeHeadlines = ctx.news.filter { it.safety == Safety.SAFE }.take(10)
        if (safeHeadlines.isNotEmpty()) {
            appendLine("- Headlines I already pulled (verify/expand with search, don't just repeat):")
            safeHeadlines.forEach { appendLine("  • [${it.category}${if (it.label.isNotBlank()) ": ${it.label}" else ""}] ${it.title} — ${it.source}") }
        }
        appendLine()
        if (input.recipients.isEmpty()) {
            appendLine("RECIPIENT: unknown person (treat as a friendly stranger).")
        } else {
            appendLine("RECIPIENT(S):")
            input.recipients.forEachIndexed { i, r ->
                append("${i + 1}. ${r.name.ifBlank { "(no name)" }} — ${r.relationship.label}")
                if (r.ageGroup != AgeGroup.UNKNOWN) append(", age ${r.ageGroup.label}")
                if (r.gender != Gender.UNKNOWN) append(", ${r.gender.label.lowercase()} (${r.pronoun})")
                if (r.ethnicity.isNotBlank()) append(", ethnicity: ${r.ethnicity}")
                if (r.religion != Religion.UNKNOWN) append(", religion: ${r.religion.label}")
                if (r.role.isNotBlank()) append(", role/industry: ${r.role}")
                if (r.culture.isNotBlank()) append(", cultural background/language: ${r.culture}")
                if (r.personality != Personality.UNKNOWN) append(", ${r.personality.label.lowercase()}")
                if (r.interests.isNotEmpty()) append(", interests: ${r.interests.joinToString()}")
                if (r.notes.isNotBlank()) append(", notes: ${r.notes}")
                if (r.lastTopics.isNotEmpty()) append(", last time we talked about: ${r.lastTopics.joinToString()}")
                appendLine()
            }
            if (input.recipients.size > 1) appendLine("(It's a group — include lines that include everyone.)")
            val festivals = ctx.holidays.filter { h -> h.daysAway <= 30 && input.recipients.any { FaithCalendar.mayCelebrate(h.name, it) } }
            if (festivals.isNotEmpty()) appendLine("They may celebrate soon: " + festivals.joinToString { it.name } + " (ask, don't assume).")
            if (FaithCalendar.ramadanLikely(ctx.holidays) && input.recipients.any { it.religion == Religion.MUSLIM }) {
                appendLine("Note: it's likely Ramadan — they may be fasting during the day.")
            }
        }
        appendLine()
        app.talkspark.social.Languages.instruction(language).takeIf { it.isNotBlank() }?.let { appendLine(it) }
        appendLine("Research current hot topics with your web search tool, then return the JSON.")
    }
}
