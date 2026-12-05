package app.talkspark.social

import app.talkspark.learn.Challenge
import app.talkspark.learn.ChatMessage
import kotlinx.serialization.Serializable
import java.util.UUID

enum class Track(val label: String, val emoji: String, val blurb: String, val goal: String) {
    CONVERSATION("Conversation Fundamentals", "💬", "Start, sustain and deepen any conversation", "Feel less awkward talking to people"),
    CHARISMA("Charisma", "✨", "Warmth, presence and first impressions", "Make a stronger first impression"),
    FRIENDS("Making Friends", "🤝", "Turn acquaintances into real friends", "Make new friends and keep them"),
    WORKPLACE("Workplace Communication", "💼", "Feedback, requests and psychological safety", "Communicate better at work"),
    DATING("Dating", "❤️", "Connection, curiosity and chemistry", "Feel confident dating"),
    DATING_WOMEN("Dating for Women", "🌷", "Signals, pacing and choosing well", "Date with confidence and clarity (women)"),
    TEXTING("Texting & DMs", "📱", "Tone, timing and keeping chats alive", "Text and DM with better tone"),
    EXECUTIVE("Executive Presence", "🎩", "BLUF, PREP, trade-offs, pivots and gravitas", "Communicate with executive presence")
}

/** Illustration settings for one story scene (drawn procedurally, no image assets). */
enum class SceneKind { CAFE, OFFICE, PARTY, PHONE, PARK, DINNER, STREET, HOME, MEETING, TRAIN }
enum class Expr { HAPPY, NEUTRAL, NERVOUS, SURPRISED, THINKING }

@Serializable
data class StoryScene(
    val text: String,
    val scene: SceneKind = SceneKind.CAFE,
    val left: Expr = Expr.NEUTRAL,
    val right: Expr = Expr.NEUTRAL,
    val bubble: String = ""
)

@Serializable
data class StoryLesson(
    val id: String,
    val track: Track,
    val title: String,
    val study: String,       // citation
    val finding: String,     // what the study found
    val scenes: List<StoryScene>,
    val takeaway: String,    // why it works / the principle
    val practice: String,    // something to practice today
    val check: Challenge? = null
)

// ---------------------------------------------------------------------------- guided scenarios

@Serializable
data class ScenarioChoice(val text: String, val feedback: String, val quality: Int) // 0 poor, 1 ok, 2 great

@Serializable
data class ScenarioNode(val context: String, val line: String, val choices: List<ScenarioChoice>, val scene: SceneKind = SceneKind.CAFE)

@Serializable
data class GuidedScenario(
    val id: String,
    val track: Track,
    val title: String,
    val setup: String,
    val nodes: List<ScenarioNode>,
    val generated: Boolean = false
) {
    val maxScore: Int get() = nodes.size * 2
}

// ---------------------------------------------------------------------------- speaking drills

enum class DrillCheck(val label: String, val tip: String) {
    ASK_QUESTION("Asks a question", "End by handing the conversation back with a question."),
    GIVES_REASON("Gives a reason", "Add a short “because…” — reasons make requests land."),
    SPECIFIC("Specific detail", "Add one concrete detail (a name, place, moment or number)."),
    NO_FILLERS("Few filler words", "Swap “um / like / you know” for a short pause."),
    THANKS("Expresses thanks", "Say thank you explicitly."),
    POSITIVE("Warm, positive tone", "Use at least one warm word (great, love, enjoyed, glad)."),
    INVITE("Clear invitation", "Make the ask concrete: what, when — “Would you like to…?”"),
    CONCISE("Concise", "Keep it tight — aim for the target length."),
    BLUF_FIRST("Bottom line first", "Open with your answer, recommendation or status in the first sentence."),
    PREP_SHAPE("Point–Reason–Example–Point", "State your point, give a reason (“because”), an example, then restate the point."),
    TRADE_OFF("Names the trade-off", "Say what you gain AND what you give up (“at the cost of…”)."),
    BRIDGE("Acknowledge & bridge", "Acknowledge the question, then bridge: “What matters most here is…”."),
    NO_HEDGES("No hedging", "Drop “I think / maybe / just / sort of” — state it."),
    CLEAR_ASK("Clear ask", "End with exactly what you need, from whom, by when.")
}

/** Built-in content only (not persisted), so it isn't @Serializable. */
data class SpeakingDrill(
    val id: String,
    val track: Track,
    val title: String,
    val prompt: String,
    val example: String,
    val targetWords: IntRange,
    val checks: List<DrillCheck>
)

@Serializable
data class DrillFeedback(
    val passed: List<DrillCheck> = emptyList(),
    val missed: List<DrillCheck> = emptyList(),
    val fillers: Int = 0,
    val words: Int = 0,
    val score: Int = 0,
    val aiNotes: String = ""
)

@Serializable
data class DrillResult(val drillId: String, val transcript: String, val feedback: DrillFeedback, val at: Long = System.currentTimeMillis())

// ---------------------------------------------------------------------------- state

@Serializable
data class PracticeChallenge(
    val id: String = UUID.randomUUID().toString(),
    val lessonId: String,
    val track: Track,
    val text: String,
    val acceptedAt: Long = System.currentTimeMillis(),
    val doneAt: Long? = null,
    val mood: Int? = null,        // 0 😬, 1 🙂, 2 🤩
    val note: String = ""
)

@Serializable
data class CoachChat(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New chat",
    val messages: List<ChatMessage> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class SocialState(
    val onboarded: Boolean = false,
    val goals: List<Track> = emptyList(),
    val completed: Map<String, Long> = emptyMap(),
    val checkCorrect: List<String> = emptyList(),
    val challenges: List<PracticeChallenge> = emptyList(),
    val scenarioBest: Map<String, Int> = emptyMap(),
    val generatedScenarios: List<GuidedScenario> = emptyList(),
    val drills: List<DrillResult> = emptyList(),
    val chats: List<CoachChat> = emptyList(),
    val translations: Map<String, StoryLesson> = emptyMap(),
    val scripts: List<ScriptEdit> = emptyList()
) {
    val activeChallenges: List<PracticeChallenge> get() = challenges.filter { it.doneAt == null }
}
