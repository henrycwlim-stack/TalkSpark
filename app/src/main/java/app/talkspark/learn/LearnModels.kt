package app.talkspark.learn

import kotlinx.serialization.Serializable
import java.util.UUID

enum class Depth(val label: String, val emoji: String, val xpMultiplier: Double, val brief: String) {
    NOVICE("Novice", "🌱", 1.0, "no prior knowledge; plain words, everyday analogies, define every term"),
    CURIOUS("Curious", "☕", 1.1, "casual learner; vivid examples and surprising facts, light on jargon"),
    INTERMEDIATE("Intermediate", "📘", 1.2, "some familiarity; introduce key terms, how and why it works"),
    ADVANCED("Advanced", "🎓", 1.35, "solid fundamentals; nuance, trade-offs, debates and edge cases"),
    EXPERT("Expert", "🧠", 1.5, "practitioner level; precise terminology, current research, open controversies")
}

enum class ChallengeType(val label: String) {
    QUIZ("Quick quiz"),
    FILL_BLANK("Fill the blank"),
    MATCH("Match pairs"),
    ORDER("Put in order"),
    FIX_MISTAKE("Fix the mistake")
}

@Serializable
data class MatchPair(val left: String, val right: String)

/**
 * One active-recall mini-game. Fields used per type:
 *  QUIZ / FILL_BLANK / FIX_MISTAKE → prompt, options, answerIndex
 *  MATCH → prompt, pairs        ORDER → prompt, items (in the correct order)
 */
@Serializable
data class Challenge(
    val type: ChallengeType = ChallengeType.QUIZ,
    val prompt: String = "",
    val options: List<String> = emptyList(),
    val answerIndex: Int = 0,
    val pairs: List<MatchPair> = emptyList(),
    val items: List<String> = emptyList(),
    val explanation: String = ""
) {
    val isMultipleChoice: Boolean
        get() = type == ChallengeType.QUIZ || type == ChallengeType.FILL_BLANK || type == ChallengeType.FIX_MISTAKE

    /** Is this challenge well-formed enough to show? */
    fun isValid(): Boolean = when (type) {
        ChallengeType.QUIZ, ChallengeType.FILL_BLANK, ChallengeType.FIX_MISTAKE ->
            prompt.isNotBlank() && options.size >= 2 && answerIndex in options.indices
        ChallengeType.MATCH -> pairs.size >= 3 && pairs.all { it.left.isNotBlank() && it.right.isNotBlank() } &&
            pairs.map { it.right }.distinct().size == pairs.size
        ChallengeType.ORDER -> items.size >= 3 && items.distinct().size == items.size
    }
}

@Serializable
data class Lesson(
    val title: String,
    val body: String,
    val challenge: Challenge? = null
)

@Serializable
data class CourseSummary(
    val keyPoints: List<String> = emptyList(),
    val talkingPoints: List<String> = emptyList(),
    val questionsToAsk: List<String> = emptyList(),
    val funFact: String = ""
)

@Serializable
data class Source(val title: String, val url: String)

@Serializable
data class ChatMessage(val role: String, val text: String, val at: Long = System.currentTimeMillis())

@Serializable
data class Course(
    val id: String = UUID.randomUUID().toString(),
    val topic: String,
    val title: String,
    val emoji: String = "📚",
    val tagline: String = "",
    val depth: Depth = Depth.CURIOUS,
    val lessons: List<Lesson> = emptyList(),
    val summary: CourseSummary = CourseSummary(),
    val sources: List<Source> = emptyList(),
    val engine: String = "",
    val isReview: Boolean = false,
    val reviewOf: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val progress: Int = 0,               // lessons completed
    val correctFirstTry: Int = 0,
    val completedAt: Long? = null,
    val reviewedAt: Long? = null,
    val chat: List<ChatMessage> = emptyList()
) {
    val isComplete: Boolean get() = completedAt != null
    val minutes: Int get() = lessons.sumOf { it.body.split(Regex("\\s+")).size }.let { (it / 200.0).toInt() + lessons.size / 2 }.coerceAtLeast(1)
}

// ---------------------------------------------------------------------------- Discover

@Serializable
data class TopicCard(
    val topic: String,
    val hook: String,
    val emoji: String = "✨",
    val category: String = "General",
    val reason: String = ""          // e.g. "Because Grace is into F1", "Trending now"
)

// ---------------------------------------------------------------------------- Gamification

enum class Rarity(val label: String, val weight: Int) {
    COMMON("Common", 60), RARE("Rare", 28), EPIC("Epic", 10), LEGENDARY("Legendary", 2)
}

@Serializable
data class LootDrop(val rarity: Rarity, val name: String, val description: String, val at: Long = System.currentTimeMillis())

enum class LeagueTier(val label: String, val emoji: String) {
    BRONZE("Bronze", "🥉"), SILVER("Silver", "🥈"), GOLD("Gold", "🥇"), SAPPHIRE("Sapphire", "💎"), DIAMOND("Diamond", "👑")
}

@Serializable
data class DuelRecord(val opponent: String, val myScore: Int, val theirScore: Int, val at: Long = System.currentTimeMillis())

@Serializable
data class LearnState(
    val xp: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val lastActiveDay: String? = null,     // ISO date
    val streakFreezes: Int = 1,
    val xpBoosters: Int = 0,
    val boosterActive: Boolean = false,
    val titles: List<String> = emptyList(),
    val activeTitle: String = "",
    val loot: List<LootDrop> = emptyList(),
    val weekKey: String = "",
    val weeklyXp: Int = 0,
    val tier: LeagueTier = LeagueTier.BRONZE,
    val lastWeekResult: String = "",
    val duels: List<DuelRecord> = emptyList(),
    val liked: List<TopicCard> = emptyList(),
    val dismissed: List<String> = emptyList(),
    val preferredDepth: Depth = Depth.CURIOUS,
    val podcastSpeed: Float = 1.0f,
    val dailyXp: Map<String, Int> = emptyMap()
) {
    val level: Int get() = Gamification.levelFor(xp)
}
