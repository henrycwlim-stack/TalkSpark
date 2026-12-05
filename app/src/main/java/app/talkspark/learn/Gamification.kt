package app.talkspark.learn

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters
import kotlin.math.floor
import kotlin.math.sqrt
import kotlin.random.Random

/** Pure gamification rules — no Android, fully unit-testable. */
object Gamification {

    // ----------------------------------------------------------------- XP
    const val XP_LESSON_READ = 5
    const val XP_CORRECT_FIRST = 15
    const val XP_CORRECT_RETRY = 5
    const val XP_COURSE_DONE = 50
    const val XP_REVIEW_DONE = 30
    const val XP_DUEL_WIN = 40
    const val XP_DUEL_PLAYED = 10

    /** Level n needs 50·(n−1)² XP in total (L2 at 50, L3 at 200, L4 at 450 …). */
    fun levelFor(xp: Int): Int = floor(sqrt(xp / 50.0)).toInt().coerceAtLeast(0) + 1
    fun xpForLevel(level: Int): Int = 50 * (level - 1) * (level - 1)

    fun today(zone: ZoneId = ZoneId.systemDefault()): LocalDate = LocalDate.now(zone)
    fun weekKey(date: LocalDate): String =
        "${date.get(IsoFields.WEEK_BASED_YEAR)}-W${date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"

    /**
     * Adds XP and updates streak, weekly league XP and daily history.
     * The streak counts days with any XP; one Streak Freeze bridges a single missed day.
     */
    fun award(state: LearnState, base: Int, applyBooster: Boolean = false, today: LocalDate = today()): Pair<LearnState, Int> {
        var s = rollWeek(state, today)
        val boosted = applyBooster && s.boosterActive
        val gained = if (boosted) base * 2 else base
        if (boosted) s = s.copy(boosterActive = false)

        val todayIso = today.toString()
        val last = s.lastActiveDay?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        var streak = s.streak
        var freezes = s.streakFreezes
        when {
            last == null -> streak = 1
            last == today -> Unit
            ChronoUnit.DAYS.between(last, today) == 1L -> streak += 1
            ChronoUnit.DAYS.between(last, today) == 2L && freezes > 0 -> { freezes -= 1; streak += 1 }
            else -> streak = 1
        }
        // Unlockable streak freezes: one for every 7 consecutive days (max 5 held).
        if (streak > s.streak && streak % 7 == 0) freezes = (freezes + 1).coerceAtMost(5)
        val daily = (s.dailyXp + (todayIso to ((s.dailyXp[todayIso] ?: 0) + gained)))
            .entries.sortedByDescending { it.key }.take(60).associate { it.key to it.value }
        s = s.copy(
            xp = s.xp + gained,
            weeklyXp = s.weeklyXp + gained,
            streak = streak,
            bestStreak = maxOf(s.bestStreak, streak),
            streakFreezes = freezes,
            lastActiveDay = todayIso,
            dailyXp = daily
        )
        return s to gained
    }

    /** Has the streak already been broken (for display), given today's date? */
    fun displayStreak(state: LearnState, today: LocalDate = today()): Int {
        val last = state.lastActiveDay?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return 0
        val gap = ChronoUnit.DAYS.between(last, today)
        return when {
            gap <= 1 -> state.streak
            gap == 2L && state.streakFreezes > 0 -> state.streak
            else -> 0
        }
    }

    // ----------------------------------------------------------------- Loot

    fun rollLoot(rnd: Random = Random.Default): LootDrop {
        val total = Rarity.entries.sumOf { it.weight }
        var r = rnd.nextInt(total)
        val rarity = Rarity.entries.first { r -= it.weight; r < 0 }
        return when (rarity) {
            Rarity.COMMON -> LootDrop(rarity, "XP Pouch", "+25 bonus XP")
            Rarity.RARE -> LootDrop(rarity, "Streak Freeze", "Protects your streak if you miss a day")
            Rarity.EPIC -> LootDrop(rarity, "Double XP Booster", "Doubles the XP of your next completed course")
            Rarity.LEGENDARY -> LootDrop(rarity, "Title: ${TITLES.random(rnd)}", "A rare title to show in your league")
        }
    }

    private val TITLES = listOf("Polymath", "Walking Encyclopedia", "Trivia Titan", "Conversation Alchemist", "Curiosity Engine", "Sage of Smalltalk")

    fun applyLoot(state: LearnState, drop: LootDrop): LearnState {
        val s = state.copy(loot = (listOf(drop) + state.loot).take(50))
        return when {
            drop.name == "XP Pouch" -> s.copy(xp = s.xp + 25, weeklyXp = s.weeklyXp + 25)
            drop.name == "Streak Freeze" -> s.copy(streakFreezes = (s.streakFreezes + 1).coerceAtMost(5))
            drop.name == "Double XP Booster" -> s.copy(xpBoosters = s.xpBoosters + 1)
            drop.name.startsWith("Title: ") -> {
                val t = drop.name.removePrefix("Title: ")
                s.copy(titles = (s.titles + t).distinct(), activeTitle = s.activeTitle.ifBlank { t })
            }
            else -> s
        }
    }

    fun activateBooster(state: LearnState): LearnState =
        if (state.xpBoosters > 0 && !state.boosterActive) state.copy(xpBoosters = state.xpBoosters - 1, boosterActive = true) else state

    // ----------------------------------------------------------------- League (simulated rivals)

    data class LeagueRow(val name: String, val xp: Int, val isMe: Boolean, val title: String = "")

    private val FIRST = listOf("Aiden", "Mei", "Ravi", "Nur", "Sofia", "Kenji", "Amara", "Lucas", "Priya", "Jun", "Hana", "Omar",
        "Zoe", "Arjun", "Lin", "Farah", "Noah", "Siti", "Ethan", "Yuki", "Chloe", "Dev", "Ivy", "Marcus")
    private val TAGS = listOf("Curious", "Nerd", "Reads", "Sips", "Learns", "Quizzes", "Wonders", "Asks")

    /** On a new ISO week: promote (top 3) / demote (bottom 3) based on last week, then reset weekly XP. */
    fun rollWeek(state: LearnState, today: LocalDate = today()): LearnState {
        val key = weekKey(today)
        if (state.weekKey == key) return state
        if (state.weekKey.isBlank()) return state.copy(weekKey = key, weeklyXp = 0)
        val lastWeekEnd = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusDays(1)
        val board = leaderboard(state, lastWeekEnd, endOfWeek = true)
        val rank = board.indexOfFirst { it.isMe } + 1
        val tiers = LeagueTier.entries
        val (tier, msg) = when {
            rank in 1..3 && state.tier.ordinal < tiers.lastIndex -> tiers[state.tier.ordinal + 1] to "Promoted to ${tiers[state.tier.ordinal + 1].label} (finished #$rank)"
            rank >= board.size - 2 && state.tier.ordinal > 0 -> tiers[state.tier.ordinal - 1] to "Moved down to ${tiers[state.tier.ordinal - 1].label} (finished #$rank)"
            else -> state.tier to "Stayed in ${state.tier.label} (finished #$rank)"
        }
        return state.copy(weekKey = key, weeklyXp = 0, tier = tier, lastWeekResult = msg)
    }

    /**
     * Nine deterministic rivals per (week, tier). Each has a pace (XP/day) scaled by tier,
     * and their XP grows through the week so the board feels alive.
     */
    fun leaderboard(state: LearnState, now: LocalDate = today(), endOfWeek: Boolean = false, hour: Int = ZonedDateTime.now().hour): List<LeagueRow> {
        val key = weekKey(now)
        val rnd = Random((key + state.tier.name).hashCode())
        val monday = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val elapsedDays = if (endOfWeek) 7.0 else (ChronoUnit.DAYS.between(monday, now) + hour / 24.0).coerceIn(0.1, 7.0)
        val tierScale = 1.0 + state.tier.ordinal * 0.45
        val used = mutableSetOf<String>()
        val rivals = (0 until 9).map {
            var name: String
            do { name = FIRST[rnd.nextInt(FIRST.size)] + TAGS[rnd.nextInt(TAGS.size)] + (rnd.nextInt(90) + 10) } while (!used.add(name))
            val pace = (15 + rnd.nextInt(70)) * tierScale
            val wobble = 0.85 + rnd.nextDouble() * 0.3
            LeagueRow(name, (pace * elapsedDays * wobble).toInt(), false)
        }
        val me = LeagueRow("You", state.weeklyXp, true, state.activeTitle)
        return (rivals + me).sortedByDescending { it.xp }
    }

    // ----------------------------------------------------------------- Duels

    data class DuelQuestion(val prompt: String, val options: List<String>, val answerIndex: Int, val explanation: String, val topic: String)

    /** Up to [n] multiple-choice questions drawn from completed courses (MATCH/ORDER are converted). */
    fun duelQuestions(courses: List<Course>, n: Int = 5, rnd: Random = Random.Default): List<DuelQuestion> {
        val pool = courses.filter { it.isComplete && !it.isReview }.flatMap { c ->
            c.lessons.mapNotNull { it.challenge }.filter { it.isValid() }.mapNotNull { toMultipleChoice(it, c.title, rnd) }
        }
        return pool.shuffled(rnd).distinctBy { it.prompt }.take(n)
    }

    fun toMultipleChoice(ch: Challenge, topic: String, rnd: Random = Random.Default): DuelQuestion? = when (ch.type) {
        ChallengeType.QUIZ, ChallengeType.FILL_BLANK, ChallengeType.FIX_MISTAKE ->
            DuelQuestion(ch.prompt, ch.options, ch.answerIndex, ch.explanation, topic)
        ChallengeType.MATCH -> {
            val p = ch.pairs.random(rnd)
            val wrong = ch.pairs.filter { it != p }.map { it.right }.shuffled(rnd).take(3)
            val opts = (wrong + p.right).shuffled(rnd)
            DuelQuestion("Which goes with “${p.left}”?", opts, opts.indexOf(p.right), ch.explanation, topic)
        }
        ChallengeType.ORDER -> {
            if (ch.items.size < 3) null else {
                val first = ch.items.first()
                val opts = ch.items.shuffled(rnd).take(4).let { if (first in it) it else it.dropLast(1) + first }.shuffled(rnd)
                DuelQuestion("${ch.prompt.ifBlank { "Put in order" }} — which comes FIRST?", opts, opts.indexOf(first), ch.explanation, topic)
            }
        }
    }

    /** Points for one answer: 100 if correct plus up to 50 for speed (answer within 15 s). */
    fun duelPoints(correct: Boolean, seconds: Double): Int =
        if (!correct) 0 else 100 + (50 * (1 - (seconds / 15.0).coerceIn(0.0, 1.0))).toInt()

    data class BotAnswer(val correct: Boolean, val seconds: Double)

    /** Rival bot: accuracy rises with your league tier (55% … 85%). */
    fun botAnswers(n: Int, tier: LeagueTier, rnd: Random = Random.Default): List<BotAnswer> {
        val acc = 0.55 + tier.ordinal * 0.075
        return List(n) { BotAnswer(rnd.nextDouble() < acc, 3.0 + rnd.nextDouble() * 8.0) }
    }

    // ----------------------------------------------------------------- Review rounds

    /**
     * Builds a refresher "course" from older completed topics (least recently reviewed first):
     * one recap lesson per topic using its key points, each ending with one of its original challenges.
     */
    fun buildReview(courses: List<Course>, maxTopics: Int = 4, rnd: Random = Random.Default): Course? {
        val pool = courses.filter { it.isComplete && !it.isReview }
            .sortedBy { it.reviewedAt ?: it.completedAt ?: 0L }
            .take(maxTopics)
        if (pool.isEmpty()) return null
        val lessons = pool.map { c ->
            val body = buildString {
                append("Quick recap of ${c.title}:\n\n")
                c.summary.keyPoints.take(4).forEach { append("• ").append(it).append('\n') }
                if (c.summary.talkingPoints.isNotEmpty()) append("\nBring it up: ").append(c.summary.talkingPoints.first())
            }.trim()
            val ch = c.lessons.mapNotNull { it.challenge }.filter { it.isValid() }.randomOrNull(rnd)
            Lesson("${c.emoji} ${c.title}", body, ch)
        }
        return Course(
            topic = "Review round",
            title = "Review round: ${pool.size} topic${if (pool.size > 1) "s" else ""}",
            emoji = "🔁",
            tagline = pool.joinToString(" · ") { it.title },
            depth = pool.first().depth,
            lessons = lessons,
            summary = CourseSummary(
                keyPoints = pool.mapNotNull { it.summary.keyPoints.firstOrNull() },
                talkingPoints = pool.mapNotNull { it.summary.talkingPoints.firstOrNull() },
                questionsToAsk = pool.mapNotNull { it.summary.questionsToAsk.firstOrNull() },
                funFact = pool.firstOrNull { it.summary.funFact.isNotBlank() }?.summary?.funFact.orEmpty()
            ),
            engine = "Review",
            isReview = true,
            reviewOf = pool.map { it.id }
        )
    }
}
