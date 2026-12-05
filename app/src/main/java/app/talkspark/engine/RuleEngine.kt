package app.talkspark.engine

import app.talkspark.data.AgeGroup
import app.talkspark.data.AppSettings
import app.talkspark.data.DayPart
import app.talkspark.data.Formality
import app.talkspark.data.Goal
import app.talkspark.data.HotTopic
import app.talkspark.data.LiveContext
import app.talkspark.data.NewsItem
import app.talkspark.data.Noise
import app.talkspark.data.Personality
import app.talkspark.data.Relationship
import app.talkspark.data.Religion
import app.talkspark.data.Gender
import app.talkspark.data.Safety
import app.talkspark.data.SessionInput
import app.talkspark.data.Setting
import app.talkspark.data.Situation
import app.talkspark.data.SituationGroup
import app.talkspark.data.Suggestion
import app.talkspark.data.SuggestionResult
import app.talkspark.data.TimeAvailable
import kotlin.random.Random

/**
 * Offline small-talk engine. Scores every template in [TopicLibrary] against the situation,
 * environment, timing and recipients, fills placeholders with live context, and assembles
 * openers, follow-ups, hot topics, things to avoid, exits and delivery tips.
 */
object RuleEngine {

    // ---------------------------------------------------------------- situation inference
    private val situationKeywords: List<Pair<Situation, List<String>>> = listOf(
        Situation.LIFT to listOf("lift", "elevator"),
        Situation.RIDE to listOf("grab", "taxi", "uber", "cab", "gojek", "driver", "ride"),
        Situation.FLIGHT to listOf("flight", "plane", "airport", "lounge", "train", "travel"),
        Situation.QUEUE to listOf("queue", "line up", "waiting room", "clinic", "waiting"),
        Situation.PARTY to listOf("wedding", "party", "birthday", "dinner and dance", "d&d", "celebration", "bbq"),
        Situation.FAMILY to listOf("family", "reunion", "in-law", "in law", "grandma", "grandpa", "auntie", "uncle", "cny", "relatives"),
        Situation.FIRST_DATE to listOf("date", "tinder", "hinge", "bumble"),
        Situation.CONFERENCE to listOf("conference", "seminar", "summit", "workshop", "keynote", "forum"),
        Situation.NETWORKING to listOf("networking", "mixer", "meetup", "meet-up", "drinks event"),
        Situation.CLIENT_MEETING to listOf("client", "customer", "vendor", "pitch", "prospect", "partner meeting"),
        Situation.VIDEO_CALL to listOf("zoom", "teams call", "video call", "google meet", "webex", "call"),
        Situation.INTERVIEW to listOf("interview", "recruiter", "hiring"),
        Situation.DINNER to listOf("lunch with", "team lunch", "business dinner", "team dinner", "dinner with"),
        Situation.GYM to listOf("gym", "class", "yoga", "pilates", "spin", "run club", "crossfit"),
        Situation.SCHOOL to listOf("school", "parents", "pta", "kindergarten", "pick-up", "pickup"),
        Situation.NEIGHBOUR to listOf("neighbour", "neighbor", "condo", "hdb", "void deck"),
        Situation.OFFICE to listOf("office", "pantry", "town hall", "townhall", "desk", "coworker", "colleague")
    )

    fun effectiveSituation(input: SessionInput): Situation {
        if (input.situation != Situation.OTHER) return input.situation
        val d = " " + input.description.lowercase() + " "
        if (d.isBlank()) return Situation.OTHER
        return situationKeywords.firstOrNull { (_, words) ->
            words.any { w -> Regex("\\b${Regex.escape(w)}\\b").containsMatchIn(d) }
        }?.first ?: Situation.OTHER
    }

    // ---------------------------------------------------------------- facts
    private class Facts(val needs: Set<Need>, val vars: Map<String, String>, val interests: List<String>)

    private fun facts(input: SessionInput, ctx: LiveContext): Facts {
        val needs = mutableSetOf<Need>()
        val vars = mutableMapOf<String, String>()

        vars["dayPart"] = ctx.dayPart.label
        vars["weekday"] = ctx.weekday
        vars["city"] = ctx.city
        if (ctx.city.isNotBlank()) needs += Need.CITY
        if (input.venue.isNotBlank()) { needs += Need.VENUE; vars["venue"] = input.venue.trim() }

        ctx.weather?.let { w ->
            needs += Need.WEATHER
            vars["weather"] = w.phrase
            vars["temp"] = "${w.tempC.toInt()}°"
            if (w.isRainy) needs += Need.RAIN
            if (w.isHot) needs += Need.HOT
            if (w.isCold) needs += Need.COLD
            if (w.isNice && input.setting != Setting.VIRTUAL) needs += Need.NICE_WEATHER
            if (w.tomorrowDescription.isNotBlank() && w.tomorrowDescription != w.description.lowercase()) {
                needs += Need.TOMORROW; vars["tomorrow"] = w.tomorrowDescription
            }
        }
        ctx.season?.let { needs += Need.SEASON; vars["season"] = it }
        // A festival someone in the conversation may celebrate (stated religion / background only).
        val own = ctx.holidays.firstOrNull { h ->
            h.daysAway <= 30 && input.recipients.any { FaithCalendar.mayCelebrate(h.name, it) }
        }
        own?.let { h ->
            needs += Need.HOLIDAY_OWN
            vars["ownHoliday"] = h.name
            vars["ownHolidayWhen"] = LiveContext.whenLabel(h.daysAway)
            vars["greeting"] = FaithCalendar.greeting(h.name)
        }
        ctx.holidays.firstOrNull { it.daysAway <= 21 && it != own }?.let { h ->
            // Another faith's festival -> frame neutrally as a public holiday.
            needs += if (FaithCalendar.likelyNotTheirs(h, input.recipients)) Need.HOLIDAY_NEUTRAL else Need.HOLIDAY
            vars["holiday"] = h.name
            vars["holidayWhen"] = LiveContext.whenLabel(h.daysAway)
        }
        vars["drink"] = if (input.recipients.any { it.religion == Religion.MUSLIM }) "coffee" else "drink"

        when (ctx.dayPart) {
            DayPart.EARLY_MORNING, DayPart.MORNING -> needs += Need.MORNING
            DayPart.LUNCH -> needs += Need.LUNCH
            DayPart.EVENING -> needs += Need.EVENING
            else -> Unit
        }
        when (ctx.dayOfWeek) {
            1 -> needs += Need.MONDAY
            4, 5 -> needs += Need.WEEKEND_AHEAD
            6, 7 -> needs += Need.WEEKEND
        }
        if (ctx.month == 12 || (ctx.month == 11 && ctx.dayOfMonth >= 15)) needs += Need.YEAR_END
        if (ctx.month == 1 && ctx.dayOfMonth <= 31) needs += Need.NEW_YEAR

        val interests = input.recipients.flatMap { it.interests }.map { it.trim() }
            .filter { it.isNotBlank() }.distinctBy { it.lowercase() }
        if (interests.isNotEmpty()) { needs += Need.INTEREST; vars["interest"] = interests.first() }

        input.recipients.map { it.role.trim() }.firstOrNull { it.isNotBlank() }?.let {
            needs += Need.INDUSTRY; vars["industry"] = it
        }
        input.recipients.flatMap { it.lastTopics }.firstOrNull { it.isNotBlank() }?.let {
            needs += Need.LAST_TOPIC; vars["lastTopic"] = secondPerson(it)
        }
        if (input.recipients.size == 1 && input.recipients[0].name.isNotBlank()) {
            // Use the name exactly as entered ("Wei Ming", "Grace") — splitting breaks many naming conventions.
            needs += Need.NAME; vars["name"] = input.recipients[0].name.trim()
        }
        if (input.recipients.size > 1) needs += Need.GROUP
        return Facts(needs, vars, interests)
    }

    /** "her trip to Japan" -> "your trip to Japan", so callback lines read naturally. */
    private fun secondPerson(topic: String): String =
        topic.trim().replace(Regex("^(her|his|their|my)\\s+", RegexOption.IGNORE_CASE), "your ")

    private val placeholder = Regex("\\{(\\w+)\\}")

    private fun fill(text: String, f: Facts, interestIndex: Int): String {
        val out = placeholder.replace(text) { m ->
            val key = m.groupValues[1]
            if (key == "interest" && f.interests.isNotEmpty()) f.interests[interestIndex % f.interests.size]
            else f.vars[key] ?: m.value
        }
        return out.replaceFirstChar { it.uppercase() }
    }

    private fun why(t: Template): String? = when {
        Need.LAST_TOPIC in t.needs -> "Shows you remembered — the strongest rapport builder"
        Need.INTEREST in t.needs -> "Built around their interests — people light up talking about these"
        Need.INDUSTRY in t.needs -> "Plays to their expertise"
        Need.HOLIDAY_OWN in t.needs -> "A festival they may celebrate — asked, not assumed"
        Need.HOLIDAY_NEUTRAL in t.needs -> "Inclusive — framed as a public holiday"
        Need.HOLIDAY in t.needs -> "Timely — it's on everyone's mind"
        Need.RAIN in t.needs || Need.HOT in t.needs || Need.COLD in t.needs || Need.NICE_WEATHER in t.needs ->
            "Shared, neutral and happening right now"
        Need.LUNCH in t.needs -> "Food is the easiest topic around mealtimes"
        Need.MONDAY in t.needs || Need.WEEKEND_AHEAD in t.needs -> "Fits the day of the week"
        Need.YEAR_END in t.needs || Need.NEW_YEAR in t.needs -> "Seasonal — everyone's thinking about it"
        Need.VENUE in t.needs -> "Observational — anchored in where you both are"
        Need.NAME in t.needs -> "Personal — using their name adds warmth"
        Need.CITY in t.needs -> "Easy, positive and local"
        t.sits.isNotEmpty() -> "Made for this setting"
        else -> null
    }

    // ---------------------------------------------------------------- main
    fun generate(input: SessionInput, ctx: LiveContext, settings: AppSettings, seed: Long = System.nanoTime()): SuggestionResult {
        val rnd = Random(seed)
        val situation = effectiveSituation(input)
        val rels = input.recipients.map { it.relationship }.toSet()
        val f = facts(input, ctx)
        val fasting = FaithCalendar.ramadanLikely(ctx.holidays) && input.recipients.any { it.religion == Religion.MUSLIM }
        val foodWords = Regex("\\b(eaten|eat|lunch|food|meal|snack|dish|drink)\\b", RegexOption.IGNORE_CASE)

        fun eligible(t: Template): Boolean {
            if (t.sits.isNotEmpty() && situation !in t.sits) return false
            if (t.rels.isNotEmpty() && rels.isNotEmpty() && t.rels.none { it in rels }) return false
            if (t.forms.isNotEmpty() && input.formality !in t.forms) return false
            if (!f.needs.containsAll(t.needs)) return false
            // Likely Ramadan with a Muslim recipient: skip everyday food/drink lines (festival food talk is fine).
            if (fasting && Need.HOLIDAY_OWN !in t.needs && foodWords.containsMatchIn(t.text)) return false
            // Keep driver/staff-specific lines out unless relevant.
            if (Relationship.SERVICE in t.rels && t.rels.size == 1 && Relationship.SERVICE !in rels && situation != Situation.RIDE) return false
            return true
        }

        fun score(t: Template): Double {
            var s = t.weight
            if (t.sits.isNotEmpty()) s += 3.0
            if (t.rels.isNotEmpty() && t.rels.any { it in rels }) s += 2.0
            if (input.goal in t.goals) s += 2.0
            s += t.needs.size * 1.5
            if (input.timeAvailable == TimeAvailable.SECONDS) s += if (t.short) 1.5 else -2.5
            if (input.noise == Noise.LOUD && t.short) s += 1.0
            s += rnd.nextDouble() * 2.2
            return s
        }

        var interestCursor = 0
        fun pick(kind: Kind, n: Int): List<Suggestion> =
            TopicLibrary.all.asSequence()
                .filter { it.kind == kind && eligible(it) }
                .map { it to score(it) }
                .sortedByDescending { it.second }
                .take(n)
                .map { (t, _) ->
                    Suggestion(fill(t.text, f, interestCursor++), why(t))
                }
                .toList()

        val nOpen = when (input.timeAvailable) { TimeAvailable.SECONDS -> 4; TimeAvailable.SHORT -> 6; TimeAvailable.LONG -> 7 }
        val nFollow = when (input.timeAvailable) { TimeAvailable.SECONDS -> 3; TimeAvailable.SHORT -> 5; TimeAvailable.LONG -> 7 }

        return SuggestionResult(
            situation = situation,
            openers = pick(Kind.OPENER, nOpen),
            followUps = pick(Kind.FOLLOW_UP, nFollow),
            hotTopics = hotTopics(input, ctx, settings),
            avoid = avoid(input, situation, ctx),
            exits = pick(Kind.EXIT, 3),
            tips = tips(input, situation, ctx),
            contextChips = ctx.chips(),
            engine = if (ctx.news.isNotEmpty()) "Offline engine + live headlines" else "Offline engine"
        )
    }

    // ---------------------------------------------------------------- hot topics
    fun hotTopics(input: SessionInput, ctx: LiveContext, settings: AppSettings, max: Int = 8): List<HotTopic> {
        val out = mutableListOf<HotTopic>()

        val people = input.recipients
        val festival = ctx.holidays.firstOrNull { h -> h.daysAway <= 30 && people.any { FaithCalendar.mayCelebrate(h.name, it) } }
        (festival ?: ctx.holidays.firstOrNull())?.let { h ->
            val theirs = h == festival
            val neutral = !theirs && FaithCalendar.likelyNotTheirs(h, people)
            out += HotTopic(
                title = "${h.name} is ${LiveContext.whenLabel(h.daysAway)}",
                summary = when {
                    theirs -> "A festival they may celebrate (${h.date}). Ask rather than assume — and a “${FaithCalendar.greeting(h.name)}” goes a long way."
                    h.isPublic -> "Public holiday on ${h.date} — plans, travel and time off are easy topics."
                    else -> "Widely observed on ${h.date} — light, seasonal and inclusive."
                },
                hook = when {
                    theirs -> "${h.name} is coming up — will you be celebrating with family?"
                    neutral -> "Any plans for the ${h.name} public holiday?"
                    else -> "Are you doing anything for ${h.name}?"
                },
                category = "CALENDAR"
            )
        }
        ctx.weather?.let { w ->
            if (w.isRainy || w.isHot || w.isCold || w.isNice || w.isSnowy) {
                val place = ctx.city.ifBlank { "here" }
                out += HotTopic(
                    title = "Weather in $place: ${w.tempC.toInt()}° and ${w.description.lowercase()}",
                    summary = buildString {
                        append("Right now")
                        w.humidity?.let { append(", humidity $it%") }
                        if (w.tomorrowDescription.isNotBlank()) append(". Tomorrow: ${w.tomorrowDescription}")
                        w.tomorrowRainPct?.let { append(" ($it% chance of rain)") }
                        append(".")
                    },
                    hook = when {
                        w.isRainy -> "Did you manage to dodge the rain today?"
                        w.isHot -> "How are you coping with this heat?"
                        w.isCold -> "Are you a fan of this cold weather?"
                        else -> "Perfect weather today — got anything planned outside?"
                    },
                    source = "Open-Meteo",
                    category = "WEATHER"
                )
            }
        }

        val interests = input.recipients.flatMap { it.interests }.map { it.lowercase() }
        val allowed = ctx.news.filter { it.safety == Safety.SAFE || (settings.showCaution && it.safety == Safety.CAUTION) }
        val now = System.currentTimeMillis()
        val ranked = allowed.map { n ->
            var s = when (n.category) {
                "INTEREST" -> 3.0; "CITY" -> 2.6; "VENUE" -> 2.4; "INDUSTRY" -> 2.2; "TOP" -> 1.8
                "ENTERTAINMENT", "SPORTS" -> 1.7; else -> 1.4
            }
            if (interests.any { n.title.lowercase().contains(it) }) s += 1.0
            n.publishedAt?.let { p ->
                val ageH = (now - p) / 3_600_000.0
                s += when { ageH < 24 -> 1.5; ageH < 72 -> 0.7; else -> 0.0 }
            }
            if (n.safety == Safety.CAUTION) s -= 1.0
            n to s
        }.sortedByDescending { it.second }.map { it.first }

        val perCategory = mutableMapOf<String, Int>()
        for (n in ranked) {
            if (out.size >= max) break
            val c = perCategory.getOrDefault(n.category, 0)
            if (c >= 3) continue
            perCategory[n.category] = c + 1
            out += newsToTopic(n)
        }
        return out
    }

    fun newsToTopic(n: NewsItem): HotTopic {
        val h = n.title.trimEnd('.', ' ')
        val hook = when (n.category) {
            "INTEREST" -> "Since you're into ${n.label} — did you see the story about “$h”?"
            "INDUSTRY" -> "Saw something about “$h” — does that touch your world at all?"
            "CITY", "VENUE" -> "Have you heard about “$h”? Might be worth checking out."
            "SPORTS" -> "Did you catch “$h”? Do you follow it at all?"
            "ENTERTAINMENT" -> "Have you been following “$h”? It's everywhere at the moment."
            "TECHNOLOGY", "SCIENCE" -> "Did you see “$h”? Curious what you make of it."
            "BUSINESS" -> "Interesting news about “$h” — any view from where you sit?"
            else -> "Did you see the news about “$h”?"
        }
        val catLabel = when (n.category) {
            "TOP" -> "Top story"; "INTEREST" -> "Their interest: ${n.label}"; "INDUSTRY" -> "Their field: ${n.label}"
            "CITY" -> "Around ${n.label}"; "VENUE" -> "About the venue"
            else -> n.category.lowercase().replaceFirstChar { it.uppercase() }
        }
        val age = n.publishedAt?.let { p ->
            val hrs = ((System.currentTimeMillis() - p) / 3_600_000L).coerceAtLeast(0)
            if (hrs < 24) "${hrs}h ago" else "${hrs / 24}d ago"
        }
        return HotTopic(
            title = h,
            summary = listOfNotNull(catLabel, age).joinToString(" · "),
            hook = hook,
            source = n.source,
            url = n.url,
            safety = n.safety,
            category = n.category
        )
    }

    // ---------------------------------------------------------------- avoid
    fun avoid(input: SessionInput, situation: Situation, ctx: LiveContext): List<String> {
        val out = mutableListOf<String>()
        val rels = input.recipients.map { it.relationship }.toSet()
        out += "Politics, religion and money (salary, property prices, investments) — high risk, low reward"
        if (situation.group == SituationGroup.WORK || rels.any { it in setOf(Relationship.SENIOR, Relationship.CLIENT) }) {
            out += "Gossip or complaints about colleagues, the company or restructuring — it travels"
        }
        if (Relationship.CLIENT in rels) out += "Pricing, contract terms or competitor talk before the meeting proper"
        if (Relationship.SENIOR in rels) out += "Over-familiar jokes or pitching ideas in a 30-second lift ride — save it for a proper slot"
        if (situation == Situation.FIRST_DATE || Relationship.DATE in rels) {
            out += "Exes, heavy future plans and interview-style rapid-fire questions"
        }
        if (situation == Situation.FAMILY || Relationship.ELDER_RELATIVE in rels) {
            out += "Comparing cousins' jobs, marriages or kids — and anything that sounds like judging traditions"
        }
        val faiths = input.recipients.map { it.religion }.toSet()
        if (Religion.MUSLIM in faiths) {
            out += "Pork- or alcohol-centred suggestions — offer coffee or a meal rather than \"a drink\""
            if (FaithCalendar.ramadanLikely(ctx.holidays)) {
                out += "Daytime food-and-drink chat or lunch invites — it's likely Ramadan and they may be fasting"
            }
        }
        if (Religion.HINDU in faiths) out += "Beef-centred food chat — many Hindus avoid beef and some are vegetarian"
        if (Religion.BUDDHIST in faiths) out += "Assuming food preferences — some Buddhists are vegetarian, at least on certain days"
        if (Religion.JEWISH in faiths) out += "Assuming they'll eat anything — some keep kosher"
        if (faiths.any { it != Religion.UNKNOWN && it != Religion.NONE }) {
            out += "Debating or quizzing them about their faith — festival well-wishes are warm, beliefs aren't small talk"
        }
        if (input.recipients.any { it.gender != Gender.UNKNOWN }) {
            out += "Gendered assumptions (who cooks, who follows sport, who has kids) — go by their stated interests"
        }
        if (input.recipients.any { it.culture.isNotBlank() || it.ethnicity.isNotBlank() }) {
            out += "Assumptions about someone's background (\"where are you really from?\") — ask open questions instead"
        }
        if (input.recipients.any { it.ageGroup == AgeGroup.SENIOR || it.ageGroup == AgeGroup.MIDDLE }) {
            out += "Age jokes or \"are you retiring soon?\""
        }
        out += "Appearance, weight, health, and \"when are you getting married / having kids?\""
        val heavy = ctx.news.filter { it.safety == Safety.AVOID }.take(2)
        if (heavy.isNotEmpty()) {
            out += "Heavy news today — don't open with it: " + heavy.joinToString("; ") { "“${it.title.take(70)}”" }
        }
        return out.distinct()
    }

    // ---------------------------------------------------------------- tips
    fun tips(input: SessionInput, situation: Situation, ctx: LiveContext): List<String> {
        val out = mutableListOf<String>()
        out += "Ask a follow-up before switching topics — people who ask more follow-up questions are consistently rated as more likeable."
        when (input.timeAvailable) {
            TimeAvailable.SECONDS -> out += "You've got seconds: one warm, easy question and a friendly exit is a win."
            TimeAvailable.LONG -> out += "With time to spare, go one layer deeper than feels natural — people enjoy deeper conversations more than they expect."
            else -> out += "Use the 'statement + question' pattern: share a small observation, then ask about theirs."
        }
        if (input.noise == Noise.LOUD) out += "It's loud: keep questions short, step slightly closer, and save long stories for later."
        if (input.setting == Setting.VIRTUAL) out += "On video, look at the camera when you ask, and leave a beat for audio lag before jumping in."
        if (input.recipients.any { it.personality == Personality.RESERVED }) {
            out += "They're reserved: share a little about yourself first, then ask easy, specific questions — avoid putting them on the spot."
        }
        if (input.recipients.any { it.personality == Personality.TALKATIVE }) {
            out += "They're talkative: let them lead, nod, and use short follow-ups like 'and then what?'"
        }
        if (input.recipients.any { it.relationship == Relationship.SENIOR } || input.formality == Formality.FORMAL) {
            out += "Mirror their formality and pace; let them set how casual it gets."
        }
        if (input.recipients.size > 1) out += "In a group, bring in the quietest person by name with an easy question."
        if (input.goal == Goal.BUSINESS) out += "Remember one specific detail they share — it's your hook for a follow-up message later."
        if (ctx.dayPart == DayPart.NIGHT) out += "It's late — keep it light and brief; energy is low for everyone."
        val muslim = input.recipients.any { it.religion == Religion.MUSLIM }
        if (muslim && FaithCalendar.ramadanLikely(ctx.holidays)) {
            out += "It's likely Ramadan: “Ramadan Kareem” or “Selamat berpuasa” is a warm touch, and suggest meeting after iftar rather than over lunch."
        }
        ctx.holidays.firstOrNull { h -> h.daysAway <= 30 && input.recipients.any { FaithCalendar.mayCelebrate(h.name, it) } }?.let { h ->
            out += "Wish them “${FaithCalendar.greeting(h.name)}” as you part — a small gesture that lands well."
        }
        if (input.recipients.any { it.hasBackground }) {
            out += "Use background details for greetings and etiquette, not to guess interests — let them tell you who they are."
        }
        input.recipients.firstOrNull { it.notes.isNotBlank() }?.let {
            out += "Your note on ${it.displayName}: ${it.notes.take(120)}"
        }
        return out.take(7)
    }
}
