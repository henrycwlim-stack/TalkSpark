package app.talkspark.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.talkspark.ai.AiRouter
import app.talkspark.ai.Turn
import app.talkspark.data.AppSettings
import app.talkspark.data.Recipient
import app.talkspark.data.Repository
import app.talkspark.learn.ChatMessage
import app.talkspark.learn.Course
import app.talkspark.learn.CourseGenerator
import app.talkspark.learn.Depth
import app.talkspark.learn.DiscoverDeck
import app.talkspark.learn.Gamification
import app.talkspark.learn.InfographicRenderer
import app.talkspark.learn.LearnRepository
import app.talkspark.learn.LearnState
import app.talkspark.learn.LootDrop
import app.talkspark.learn.Narrator
import app.talkspark.learn.TopicCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.random.Random

sealed interface LearnScreen {
    data object Home : LearnScreen
    data object Discover : LearnScreen
    data class Player(val courseId: String) : LearnScreen
    data class Summary(val courseId: String) : LearnScreen
    data class Podcast(val courseId: String) : LearnScreen
    data class Ask(val courseId: String) : LearnScreen
    data object Duel : LearnScreen
    data object League : LearnScreen
}

data class Reward(val xp: Int, val loot: LootDrop?, val streak: Int, val levelUp: Int?, val title: String)

enum class DuelMode { BOT, PASS_AND_PLAY }
enum class DuelPhase { PLAYER1, HANDOFF, PLAYER2, RESULT }

data class DuelAnswer(val choice: Int, val correct: Boolean, val seconds: Double)

data class DuelUi(
    val mode: DuelMode,
    val questions: List<Gamification.DuelQuestion>,
    val phase: DuelPhase = DuelPhase.PLAYER1,
    val index: Int = 0,
    val startedAt: Long = System.currentTimeMillis(),
    val p1: List<DuelAnswer> = emptyList(),
    val p2: List<DuelAnswer> = emptyList(),
    val opponent: String = "Rival",
    val reveal: Int? = null        // index of the option just chosen, while showing feedback
) {
    fun score(list: List<DuelAnswer>) = list.sumOf { Gamification.duelPoints(it.correct, it.seconds) }
}

data class LearnUi(
    val screen: LearnScreen = LearnScreen.Home,
    val generating: Boolean = false,
    val progress: String = "",
    val deck: List<TopicCard> = emptyList(),
    val deckLoading: Boolean = false,
    val reward: Reward? = null,
    val duel: DuelUi? = null,
    val asking: Boolean = false,
    val message: String? = null,
    val savedImage: Uri? = null
)

class LearnViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = LearnRepository.get(app)
    private val prefs = Repository(app)
    private var narratorInstance: Narrator? = null
    /** Created on first use so text-to-speech only starts when Podcast mode is opened. */
    val narrator: Narrator
        get() = narratorInstance ?: Narrator(getApplication<Application>()).also { narratorInstance = it }

    val courses: StateFlow<List<Course>> = repo.courses
    val state: StateFlow<LearnState> = repo.state
    private val settings: StateFlow<AppSettings> = prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    private val people: StateFlow<List<Recipient>> = prefs.people.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _ui = MutableStateFlow(LearnUi())
    val ui: StateFlow<LearnUi> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            repo.load()
            repo.updateState { Gamification.rollWeek(it) }
        }
    }

    val aiAvailable: Boolean get() = AiRouter.available(settings.value)

    // ------------------------------------------------------------------ navigation
    fun go(screen: LearnScreen) {
        if (screen !is LearnScreen.Podcast) narratorInstance?.pause()
        _ui.update { it.copy(screen = screen, savedImage = if (screen is LearnScreen.Summary) it.savedImage else null) }
    }
    fun back() = go(when (val s = _ui.value.screen) {
        is LearnScreen.Podcast -> LearnScreen.Summary(s.courseId)
        is LearnScreen.Ask -> LearnScreen.Summary(s.courseId)
        else -> LearnScreen.Home
    })
    fun consumeMessage() = _ui.update { it.copy(message = null) }
    fun dismissReward() = _ui.update { it.copy(reward = null) }

    fun setDepth(d: Depth) = viewModelScope.launch { repo.updateState { it.copy(preferredDepth = d) } }

    // ------------------------------------------------------------------ course generation
    fun generateCourse(topic: String, depth: Depth = state.value.preferredDepth, context: String = "") {
        val t = topic.trim()
        if (t.isBlank() || _ui.value.generating) return
        viewModelScope.launch {
            _ui.update { it.copy(generating = true, progress = "Starting…", screen = LearnScreen.Home) }
            try {
                val course = CourseGenerator.generate(t, depth, settings.value, context) { msg ->
                    _ui.update { it.copy(progress = msg) }
                }
                repo.upsertCourse(course)
                _ui.update { it.copy(generating = false, screen = LearnScreen.Player(course.id)) }
            } catch (e: Exception) {
                _ui.update { it.copy(generating = false, message = "Couldn't build that course: ${e.message?.take(140)}") }
            }
        }
    }

    fun deleteCourse(id: String) = viewModelScope.launch { repo.deleteCourse(id) }

    // ------------------------------------------------------------------ lesson progress & XP
    fun lessonRead(courseId: String, index: Int) = viewModelScope.launch {
        val c = course(courseId) ?: return@launch
        if (index < c.progress || c.isComplete) return@launch
        award(Gamification.XP_LESSON_READ)
    }

    fun challengeAnswered(courseId: String, index: Int, correct: Boolean, firstTry: Boolean) = viewModelScope.launch {
        val c = course(courseId) ?: return@launch
        if (!correct) return@launch
        val fresh = index >= c.progress && !c.isComplete
        repo.upsertCourse(c.copy(
            progress = maxOf(c.progress, index + 1),
            correctFirstTry = c.correctFirstTry + if (fresh && firstTry) 1 else 0
        ))
        if (fresh) award(if (firstTry) Gamification.XP_CORRECT_FIRST else Gamification.XP_CORRECT_RETRY)
    }

    fun lessonDoneWithoutChallenge(courseId: String, index: Int) = viewModelScope.launch {
        val c = course(courseId) ?: return@launch
        repo.upsertCourse(c.copy(progress = maxOf(c.progress, index + 1)))
    }

    fun completeCourse(courseId: String) = viewModelScope.launch {
        val c = course(courseId) ?: return@launch
        if (c.isComplete) { go(LearnScreen.Summary(courseId)); return@launch }
        val now = System.currentTimeMillis()
        val levelBefore = state.value.level
        val base = if (c.isReview) Gamification.XP_REVIEW_DONE else (Gamification.XP_COURSE_DONE * c.depth.xpMultiplier).toInt()
        var gained = award(base, applyBooster = !c.isReview)

        // Loot: 60% chance per course, guaranteed on every 7-day streak milestone.
        val st = state.value
        val loot = if (Random.nextDouble() < 0.6 || (st.streak > 0 && st.streak % 7 == 0)) Gamification.rollLoot() else null
        if (loot != null) {
            repo.updateState { Gamification.applyLoot(it, loot) }
            if (loot.name == "XP Pouch") gained += 25
        }
        if (c.isReview) {
            repo.updateCourses { list ->
                list.filterNot { it.id == c.id }.map { if (it.id in c.reviewOf) it.copy(reviewedAt = now) else it }
            }
        } else {
            repo.upsertCourse(c.copy(completedAt = now, progress = c.lessons.size))
        }
        val after = state.value
        _ui.update {
            it.copy(
                reward = Reward(gained, loot, after.streak, after.level.takeIf { l -> l > levelBefore }, c.title),
                screen = if (c.isReview) LearnScreen.Home else LearnScreen.Summary(courseId)
            )
        }
    }

    private suspend fun award(base: Int, applyBooster: Boolean = false): Int {
        var gained = 0
        repo.updateState { s -> Gamification.award(s, base, applyBooster).also { gained = it.second }.first }
        return gained
    }

    private fun course(id: String) = courses.value.firstOrNull { it.id == id }

    // ------------------------------------------------------------------ review rounds
    fun startReview() = viewModelScope.launch {
        val review = Gamification.buildReview(courses.value)
        if (review == null) {
            _ui.update { it.copy(message = "Finish a course first — review rounds recap your completed topics") }
            return@launch
        }
        repo.upsertCourse(review)
        go(LearnScreen.Player(review.id))
    }

    // ------------------------------------------------------------------ discover deck
    fun loadDeck() {
        if (_ui.value.deckLoading) return
        viewModelScope.launch {
            _ui.update { it.copy(deckLoading = true) }
            val cc = settings.value.countryCode.ifBlank { Locale.getDefault().country }
            val trending = withContext(Dispatchers.IO) { runCatching { DiscoverDeck.trending(cc) }.getOrDefault(emptyList()) }
            val deck = DiscoverDeck.build(DiscoverDeck.personal(people.value), trending, state.value)
            _ui.update { it.copy(deck = deck, deckLoading = false) }
        }
    }

    fun swipe(card: TopicCard, liked: Boolean) = viewModelScope.launch {
        _ui.update { it.copy(deck = it.deck.drop(1)) }
        repo.updateState { s ->
            if (liked) s.copy(liked = (listOf(card) + s.liked.filterNot { it.topic == card.topic }).take(50))
            else s.copy(dismissed = (s.dismissed + card.topic).takeLast(400))
        }
    }

    fun unlike(card: TopicCard) = viewModelScope.launch {
        repo.updateState { s -> s.copy(liked = s.liked.filterNot { it.topic == card.topic }) }
    }

    fun learnLiked(card: TopicCard) {
        unlike(card)
        generateCourse(card.topic, context = card.reason.ifBlank { card.hook })
    }

    // ------------------------------------------------------------------ boosters / titles
    fun activateBooster() = viewModelScope.launch {
        val before = state.value
        val after = repo.updateState { Gamification.activateBooster(it) }
        _ui.update { it.copy(message = if (after.boosterActive && !before.boosterActive) "Double XP active for your next course" else "No boosters to use") }
    }

    fun setTitle(t: String) = viewModelScope.launch { repo.updateState { it.copy(activeTitle = t) } }

    // ------------------------------------------------------------------ duels
    fun startDuel(mode: DuelMode) {
        val qs = Gamification.duelQuestions(courses.value, 5)
        if (qs.size < 3) {
            _ui.update { it.copy(message = "Complete a course or two first — duel questions come from topics you've learned") }
            return
        }
        val name = Gamification.leaderboard(state.value).firstOrNull { !it.isMe }?.name ?: "Rival"
        _ui.update {
            it.copy(screen = LearnScreen.Duel, duel = DuelUi(mode, qs, opponent = if (mode == DuelMode.BOT) name else "Friend"))
        }
    }

    fun duelAnswer(choice: Int) {
        val d = _ui.value.duel ?: return
        if (d.reveal != null) return
        val q = d.questions[d.index]
        val ans = DuelAnswer(choice, choice == q.answerIndex, (System.currentTimeMillis() - d.startedAt) / 1000.0)
        val next = when (d.phase) {
            DuelPhase.PLAYER1 -> d.copy(p1 = d.p1 + ans, reveal = choice)
            DuelPhase.PLAYER2 -> d.copy(p2 = d.p2 + ans, reveal = choice)
            else -> d
        }
        _ui.update { it.copy(duel = next) }
    }

    /** Called by the UI after showing answer feedback. */
    fun duelAdvance() {
        val d = _ui.value.duel ?: return
        val last = d.index >= d.questions.lastIndex
        val next = when {
            !last -> d.copy(index = d.index + 1, reveal = null, startedAt = System.currentTimeMillis())
            d.phase == DuelPhase.PLAYER1 && d.mode == DuelMode.BOT -> {
                val bot = Gamification.botAnswers(d.questions.size, state.value.tier).mapIndexed { i, b ->
                    DuelAnswer(if (b.correct) d.questions[i].answerIndex else -1, b.correct, b.seconds)
                }
                d.copy(p2 = bot, phase = DuelPhase.RESULT, reveal = null).also { finishDuel(it) }
            }
            d.phase == DuelPhase.PLAYER1 -> d.copy(phase = DuelPhase.HANDOFF, reveal = null)
            else -> d.copy(phase = DuelPhase.RESULT, reveal = null).also { finishDuel(it) }
        }
        _ui.update { it.copy(duel = next) }
    }

    fun duelStartPlayer2() = _ui.update { u ->
        u.copy(duel = u.duel?.copy(phase = DuelPhase.PLAYER2, index = 0, startedAt = System.currentTimeMillis(), reveal = null))
    }

    private fun finishDuel(d: DuelUi) = viewModelScope.launch {
        val mine = d.score(d.p1)
        val theirs = d.score(d.p2)
        award(if (mine > theirs) Gamification.XP_DUEL_WIN else Gamification.XP_DUEL_PLAYED)
        repo.updateState { s -> s.copy(duels = (listOf(app.talkspark.learn.DuelRecord(d.opponent, mine, theirs)) + s.duels).take(30)) }
    }

    fun endDuel() = _ui.update { it.copy(duel = null, screen = LearnScreen.Home) }

    // ------------------------------------------------------------------ ask (follow-up chat)
    fun ask(courseId: String, question: String) {
        val q = question.trim()
        val c = course(courseId) ?: return
        if (q.isBlank() || _ui.value.asking) return
        if (!aiAvailable) {
            _ui.update { it.copy(message = "Add a Claude or Gemini key in Settings to ask follow-up questions") }
            return
        }
        viewModelScope.launch {
            val withQ = c.copy(chat = c.chat + ChatMessage(Turn.USER, q))
            repo.upsertCourse(withQ)
            _ui.update { it.copy(asking = true) }
            try {
                val turns = withQ.chat.takeLast(12).map { Turn(it.role, it.text) }
                val out = AiRouter.complete(settings.value, CourseGenerator.askSystem(c, settings.value.contentLanguage), turns, search = true, maxSearches = 2, maxTokens = 1200)
                val answer = out.text.ifBlank { "I couldn't find an answer to that one." }
                course(courseId)?.let { latest -> repo.upsertCourse(latest.copy(chat = latest.chat + ChatMessage(Turn.ASSISTANT, answer))) }
            } catch (e: Exception) {
                _ui.update { it.copy(message = "Ask failed: ${e.message?.take(120)}") }
            } finally {
                _ui.update { it.copy(asking = false) }
            }
        }
    }

    // ------------------------------------------------------------------ podcast & infographic
    fun openPodcast(courseId: String) {
        val c = course(courseId) ?: return
        narrator.load(c, state.value.podcastSpeed, java.util.Locale.forLanguageTag(app.talkspark.social.Languages.byName(settings.value.contentLanguage).tag))
        go(LearnScreen.Podcast(courseId))
    }

    fun setPodcastSpeed(speed: Float) = viewModelScope.launch {
        narrator.setSpeed(speed)
        repo.updateState { it.copy(podcastSpeed = speed) }
    }

    fun saveInfographic(courseId: String) = viewModelScope.launch {
        val c = course(courseId) ?: return@launch
        val uri = withContext(Dispatchers.IO) {
            InfographicRenderer.save(getApplication<Application>(), InfographicRenderer.render(c), c.title)
        }
        _ui.update {
            it.copy(savedImage = uri, message = if (uri != null) "Saved to Pictures/TalkSpark" else "Couldn't save the image")
        }
    }

    override fun onCleared() {
        narratorInstance?.release()
        super.onCleared()
    }
}
