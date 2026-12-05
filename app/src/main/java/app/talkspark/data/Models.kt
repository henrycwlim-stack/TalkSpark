package app.talkspark.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

val AppJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
    coerceInputValues = true
}

// ---------------------------------------------------------------------------
// Input enums
// ---------------------------------------------------------------------------

enum class SituationGroup { WORK, SOCIAL, TRANSIT, ROMANTIC, FAMILY, OTHER }

enum class Situation(val label: String, val emoji: String, val group: SituationGroup) {
    NETWORKING("Networking event", "🤝", SituationGroup.WORK),
    CONFERENCE("Conference / seminar", "🎤", SituationGroup.WORK),
    OFFICE("Office / pantry", "☕", SituationGroup.WORK),
    CLIENT_MEETING("Before a client meeting", "💼", SituationGroup.WORK),
    VIDEO_CALL("Start of a video call", "💻", SituationGroup.WORK),
    INTERVIEW("Interview", "📋", SituationGroup.WORK),
    DINNER("Team / business meal", "🍽️", SituationGroup.WORK),
    LIFT("Lift / elevator", "🛗", SituationGroup.TRANSIT),
    QUEUE("Queue / waiting room", "⏳", SituationGroup.TRANSIT),
    RIDE("Taxi / Grab ride", "🚕", SituationGroup.TRANSIT),
    FLIGHT("Flight / travel", "✈️", SituationGroup.TRANSIT),
    PARTY("Wedding / party", "🎉", SituationGroup.SOCIAL),
    GYM("Gym / class", "🏋️", SituationGroup.SOCIAL),
    NEIGHBOUR("Neighbour", "🏠", SituationGroup.SOCIAL),
    SCHOOL("School / parents", "🏫", SituationGroup.SOCIAL),
    FAMILY("Family gathering", "🏮", SituationGroup.FAMILY),
    FIRST_DATE("First date", "💬", SituationGroup.ROMANTIC),
    OTHER("Something else", "✨", SituationGroup.OTHER)
}

enum class Relationship(val label: String) {
    STRANGER("Stranger"),
    ACQUAINTANCE("Acquaintance"),
    COLLEAGUE("Colleague"),
    SENIOR("Boss / senior"),
    JUNIOR("Junior / intern"),
    CLIENT("Client / partner"),
    FRIEND_OF_FRIEND("Friend of a friend"),
    DATE("Date"),
    ELDER_RELATIVE("Elder relative / in-law"),
    RELATIVE("Relative / cousin"),
    NEIGHBOUR("Neighbour"),
    SERVICE("Driver / service staff")
}

enum class AgeGroup(val label: String) {
    UNKNOWN("Not sure"), YOUNG("Under 25"), ADULT("25–40"), MIDDLE("40–60"), SENIOR("60+")
}

enum class Gender(val label: String) {
    UNKNOWN("Not specified"), FEMALE("Female"), MALE("Male"), NON_BINARY("Non-binary")
}

enum class Religion(val label: String) {
    UNKNOWN("Not specified"),
    NONE("None"),
    BUDDHIST("Buddhist"),
    CHRISTIAN("Christian"),
    MUSLIM("Muslim"),
    HINDU("Hindu"),
    TAOIST("Taoist / Chinese folk"),
    SIKH("Sikh"),
    JEWISH("Jewish"),
    OTHER("Other")
}

enum class Personality(val label: String) {
    UNKNOWN("Not sure"), TALKATIVE("Talkative"), RESERVED("Reserved / shy")
}

enum class Formality(val label: String) {
    CASUAL("Casual"), SMART_CASUAL("Smart casual"), BUSINESS("Business"), FORMAL("Formal")
}

enum class Setting(val label: String) { INDOOR("Indoor"), OUTDOOR("Outdoor"), VIRTUAL("Virtual") }

enum class Noise(val label: String) { QUIET("Quiet"), MODERATE("Moderate"), LOUD("Loud") }

enum class TimeAvailable(val label: String) {
    SECONDS("< 1 min"), SHORT("2–5 min"), LONG("10+ min")
}

enum class Goal(val label: String) {
    RAPPORT("Build rapport"),
    BUSINESS("Network / business"),
    BREAK_ICE("Fill the silence"),
    IMPRESS("Good first impression"),
    WARM_UP("Warm up a meeting"),
    RECONNECT("Reconnect")
}

enum class DayPart(val label: String) {
    EARLY_MORNING("early morning"),
    MORNING("morning"),
    LUNCH("lunchtime"),
    AFTERNOON("afternoon"),
    EVENING("evening"),
    NIGHT("late night")
}

enum class Safety { SAFE, CAUTION, AVOID }

// ---------------------------------------------------------------------------
// Input models
// ---------------------------------------------------------------------------

@Serializable
data class Recipient(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val relationship: Relationship = Relationship.STRANGER,
    val ageGroup: AgeGroup = AgeGroup.UNKNOWN,
    val gender: Gender = Gender.UNKNOWN,
    val ethnicity: String = "",
    val religion: Religion = Religion.UNKNOWN,
    val role: String = "",
    val interests: List<String> = emptyList(),
    val culture: String = "",
    val personality: Personality = Personality.UNKNOWN,
    val notes: String = "",
    val lastTopics: List<String> = emptyList(),
    val saved: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val displayName: String get() = name.ifBlank { relationship.label }

    /** True when any background detail (gender, ethnicity, religion, culture) was given. */
    val hasBackground: Boolean
        get() = gender != Gender.UNKNOWN || ethnicity.isNotBlank() || religion != Religion.UNKNOWN || culture.isNotBlank()

    val pronoun: String
        get() = when (gender) { Gender.FEMALE -> "she/her"; Gender.MALE -> "he/him"; Gender.NON_BINARY -> "they/them"; else -> "" }
}

@Serializable
data class GeoPoint(
    val lat: Double,
    val lon: Double,
    val name: String = "",
    val countryCode: String = ""
)

@Serializable
data class SessionInput(
    val description: String = "",
    val situation: Situation = Situation.OTHER,
    val venue: String = "",
    val city: String = "",
    val geo: GeoPoint? = null,
    val setting: Setting = Setting.INDOOR,
    val formality: Formality = Formality.SMART_CASUAL,
    val noise: Noise = Noise.MODERATE,
    val timeAvailable: TimeAvailable = TimeAvailable.SHORT,
    val goal: Goal = Goal.RAPPORT,
    val recipients: List<Recipient> = emptyList()
)

// ---------------------------------------------------------------------------
// Live context
// ---------------------------------------------------------------------------

@Serializable
data class WeatherInfo(
    val tempC: Double,
    val code: Int,
    val description: String,
    val humidity: Int? = null,
    val windKmh: Double? = null,
    val tomorrowDescription: String = "",
    val tomorrowMaxC: Double? = null,
    val tomorrowRainPct: Int? = null
) {
    val isRainy: Boolean get() = code in 51..67 || code in 80..82 || code in 95..99
    val isStormy: Boolean get() = code in 95..99
    val isSnowy: Boolean get() = code in 71..77 || code in 85..86
    val isHot: Boolean get() = tempC >= 31.0
    val isCold: Boolean get() = tempC <= 10.0
    val isNice: Boolean get() = !isRainy && !isSnowy && code <= 2 && tempC in 16.0..29.5

    /** Short noun phrase usable mid-sentence, e.g. "the rain". */
    val phrase: String
        get() = when {
            isStormy -> "the thunderstorm"
            isRainy -> "the rain"
            isSnowy -> "the snow"
            isHot -> "this heat"
            isCold -> "this cold"
            code == 45 || code == 48 -> "the fog"
            code == 3 -> "the grey skies"
            else -> "the weather"
        }
}

@Serializable
data class Holiday(val name: String, val date: String, val daysAway: Int, val isPublic: Boolean = true)

@Serializable
data class NewsItem(
    val title: String,
    val source: String = "",
    val url: String = "",
    val publishedAt: Long? = null,
    val category: String = "TOP",
    val label: String = "",
    val safety: Safety = Safety.SAFE
)

@Serializable
data class LiveContext(
    val dateLabel: String,
    val dayPart: DayPart,
    val weekday: String,
    val isWeekend: Boolean,
    val dayOfWeek: Int,      // 1 = Monday … 7 = Sunday
    val month: Int,
    val dayOfMonth: Int,
    val hour: Int,
    val timeZone: String,
    val countryCode: String,
    val city: String = "",
    val season: String? = null,
    val geo: GeoPoint? = null,
    val weather: WeatherInfo? = null,
    val holidays: List<Holiday> = emptyList(),
    val news: List<NewsItem> = emptyList(),
    val warnings: List<String> = emptyList()
) {
    fun chips(): List<String> = buildList {
        add("$weekday · $dateLabel · ${dayPart.label.replaceFirstChar { it.uppercase() }}")
        weather?.let {
            val place = city.ifBlank { geo?.name.orEmpty() }
            add("${if (place.isNotBlank()) "$place " else ""}${it.tempC.toInt()}° ${it.description}")
        }
        holidays.firstOrNull()?.let { add("${it.name} ${whenLabel(it.daysAway)}") }
        season?.let { add(it.replaceFirstChar { c -> c.uppercase() }) }
        val safe = news.count { it.safety != Safety.AVOID }
        if (news.isNotEmpty()) add("${news.size} headlines scanned · $safe small-talk safe")
    }

    companion object {
        fun whenLabel(days: Int): String = when {
            days <= 0 -> "today"
            days == 1 -> "tomorrow"
            days < 7 -> "in $days days"
            days < 14 -> "next week"
            else -> "in ${days / 7} weeks"
        }
    }
}

// ---------------------------------------------------------------------------
// Output models
// ---------------------------------------------------------------------------

@Serializable
data class Suggestion(val text: String, val why: String? = null)

@Serializable
data class HotTopic(
    val title: String,
    val summary: String = "",
    val hook: String = "",
    val source: String = "",
    val url: String = "",
    val safety: Safety = Safety.SAFE,
    val category: String = ""
)

@Serializable
data class SuggestionResult(
    val situation: Situation = Situation.OTHER,
    val openers: List<Suggestion> = emptyList(),
    val followUps: List<Suggestion> = emptyList(),
    val hotTopics: List<HotTopic> = emptyList(),
    val avoid: List<String> = emptyList(),
    val exits: List<Suggestion> = emptyList(),
    val tips: List<String> = emptyList(),
    val fromLearning: List<Suggestion> = emptyList(),
    val contextChips: List<String> = emptyList(),
    val engine: String = "Offline engine",
    val notice: String? = null,
    val generatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class HistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val input: SessionInput,
    val result: SuggestionResult
)

enum class AiProvider(val label: String) { CLAUDE("Claude"), GEMINI("Gemini") }

@Serializable
data class AppSettings(
    val provider: AiProvider = AiProvider.CLAUDE,
    val apiKey: String = "",
    val model: String = "claude-sonnet-5-5",
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-3.8-flash",
    val useAi: Boolean = true,
    val maxWebSearches: Int = 4,
    val liveNews: Boolean = true,
    val showCaution: Boolean = false,
    val defaultCity: String = "",
    val countryCode: String = "",
    val contentLanguage: String = "English"
) {
    fun keyFor(p: AiProvider): String = when (p) { AiProvider.CLAUDE -> apiKey; AiProvider.GEMINI -> geminiApiKey }

    /** Providers with a key, chosen one first — the other is used as a fallback if the first fails. */
    fun aiOrder(): List<AiProvider> =
        if (!useAi) emptyList()
        else (listOf(provider) + AiProvider.entries.filter { it != provider }).filter { keyFor(it).isNotBlank() }
}
