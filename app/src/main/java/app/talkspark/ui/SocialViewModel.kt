package app.talkspark.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.talkspark.ai.AiRouter
import app.talkspark.ai.Turn
import app.talkspark.data.AppSettings
import app.talkspark.data.Repository
import app.talkspark.learn.ChatMessage
import app.talkspark.learn.Gamification
import app.talkspark.learn.LearnRepository
import app.talkspark.learn.LearnState
import app.talkspark.learn.Narrator
import app.talkspark.social.CoachChat
import app.talkspark.social.Curriculum
import app.talkspark.social.DrillResult
import app.talkspark.social.GuidedScenario
import app.talkspark.social.Languages
import app.talkspark.social.PracticeChallenge
import app.talkspark.social.SocialEngine
import app.talkspark.social.SocialRepository
import app.talkspark.social.SocialState
import app.talkspark.social.StoryLesson
import app.talkspark.social.Track
import app.talkspark.social.ImpromptuQuestion
import app.talkspark.social.Impromptu
import app.talkspark.social.ScriptContext
import app.talkspark.social.ScriptEdit
import app.talkspark.social.ScriptLength
import app.talkspark.social.ScriptStudio
import app.talkspark.social.SpeakingDrill
import app.talkspark.social.PacingReport
import app.talkspark.social.SoWhatLadder
import app.talkspark.social.StoryAnalyzer
import app.talkspark.social.StoryBuild
import app.talkspark.social.StoryChallenge
import app.talkspark.social.StoryCoach
import app.talkspark.social.StoryProgram
import app.talkspark.social.VocalAnalyzer
import app.talkspark.media.VoiceRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

sealed interface GrowScreen {
    data object Home : GrowScreen
    data object Goals : GrowScreen
    data class TrackList(val track: Track) : GrowScreen
    data class Story(val lessonId: String) : GrowScreen
    data object Scenarios : GrowScreen
    data class Scenario(val id: String) : GrowScreen
    data object Drills : GrowScreen
    data class Drill(val id: String) : GrowScreen
    data object Coach : GrowScreen
    data class CoachThread(val id: String) : GrowScreen
    data object Exec : GrowScreen
    data object ExecLanguage : GrowScreen
    data object ExecStudio : GrowScreen
    data object ExecImpromptu : GrowScreen
    data object StoryHub : GrowScreen
    data object StoryBuilder : GrowScreen
    data object StoryDechrono : GrowScreen
    data object StoryOneSlide : GrowScreen
    data object StorySoWhat : GrowScreen
    data object StoryPacing : GrowScreen
    data object StoryRoutine : GrowScreen
}

data class GrowReward(val xp: Int, val title: String, val detail: String, val streak: Int, val levelUp: Int?)

data class ScenarioRun(
    val scenarioId: String,
    val node: Int = 0,
    val picks: List<Int> = emptyList(),
    val revealed: Int? = null,
    val finished: Boolean = false
)

data class GrowUi(
    val screen: GrowScreen = GrowScreen.Home,
    val busy: Boolean = false,
    val busyText: String = "",
    val reward: GrowReward? = null,
    val run: ScenarioRun? = null,
    val lastDrill: DrillResult? = null,
    val drillAiLoading: Boolean = false,
    val coachSending: Boolean = false,
    val message: String? = null,
    val script: ScriptEdit? = null,
    val impromptu: ImpromptuQuestion? = null,
    val story: StoryBuild? = null,
    val ladder: List<StoryChallenge> = emptyList(),
    val ladderLanded: Boolean = false,
    val ladderThinking: Boolean = false,
    val pacing: PacingReport? = null,
    val pacingScript: String = "",
    val analysing: Boolean = false
)

class SocialViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = SocialRepository.get(app)
    private val learn = LearnRepository.get(app)
    private val prefs = Repository(app)

    val state: StateFlow<SocialState> = repo.state
    val learnState: StateFlow<LearnState> = learn.state
    val settings: StateFlow<AppSettings> = prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _ui = MutableStateFlow(GrowUi())
    val ui: StateFlow<GrowUi> = _ui.asStateFlow()

    private var narratorInstance: Narrator? = null
    val narrator: Narrator get() = narratorInstance ?: Narrator(getApplication<Application>()).also { narratorInstance = it }

    init {
        viewModelScope.launch {
            repo.load()
            learn.load()
            if (!repo.state.value.onboarded) _ui.update { it.copy(screen = GrowScreen.Goals) }
        }
    }

    val aiAvailable: Boolean get() = AiRouter.available(settings.value)
    val language: String get() = settings.value.contentLanguage
    val locale: Locale get() = Locale.forLanguageTag(Languages.byName(language).tag)

    // ------------------------------------------------------------------ navigation
    fun go(s: GrowScreen) {
        narratorInstance?.pause()
        if (s != GrowScreen.StoryPacing) recorderInstance?.stopPlayback()
        _ui.update { it.copy(screen = s, lastDrill = if (s is GrowScreen.Drill || s == GrowScreen.StoryOneSlide) it.lastDrill else null) }
    }
    fun back() = go(when (val s = _ui.value.screen) {
        is GrowScreen.Story -> Curriculum.byId(s.lessonId)?.let { GrowScreen.TrackList(it.track) } ?: GrowScreen.Home
        is GrowScreen.Scenario -> GrowScreen.Scenarios
        is GrowScreen.Drill -> when {
            s.id.startsWith("dr-st-") -> GrowScreen.StoryHub
            Curriculum.drill(s.id)?.track == Track.EXECUTIVE -> GrowScreen.Exec
            else -> GrowScreen.Drills
        }
        GrowScreen.StoryHub -> GrowScreen.Exec
        GrowScreen.StoryBuilder, GrowScreen.StoryDechrono, GrowScreen.StoryOneSlide, GrowScreen.StorySoWhat,
        GrowScreen.StoryPacing, GrowScreen.StoryRoutine -> GrowScreen.StoryHub
        is GrowScreen.CoachThread -> GrowScreen.Coach
        GrowScreen.ExecLanguage, GrowScreen.ExecStudio, GrowScreen.ExecImpromptu -> GrowScreen.Exec
        else -> GrowScreen.Home
    })
    fun consumeMessage() = _ui.update { it.copy(message = null) }
    fun dismissReward() = _ui.update { it.copy(reward = null) }

    // ------------------------------------------------------------------ goals / coach plan
    fun setGoals(goals: List<Track>) = viewModelScope.launch {
        repo.update { it.copy(goals = goals, onboarded = true) }
        go(GrowScreen.Home)
    }

    // ------------------------------------------------------------------ lessons
    /** The lesson in the current content language (cached translation) or the English original. */
    fun lesson(id: String): StoryLesson? {
        val base = Curriculum.byId(id) ?: return null
        if (Languages.isEnglish(language)) return base
        return state.value.translations["$id|$language"] ?: base
    }

    fun openLesson(id: String) {
        val base = Curriculum.byId(id) ?: return
        val key = "$id|$language"
        if (Languages.isEnglish(language) || !aiAvailable || state.value.translations.containsKey(key)) {
            go(GrowScreen.Story(id)); return
        }
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, busyText = "Translating into ${Languages.byName(language).label}…") }
            try {
                val t = SocialEngine.translate(settings.value, base)
                repo.update { s -> s.copy(translations = (s.translations + (key to t)).entries.toList().takeLast(80).associate { it.key to it.value }) }
            } catch (e: Exception) {
                _ui.update { it.copy(message = "Translation unavailable — showing English (${e.message?.take(80)})") }
            }
            _ui.update { it.copy(busy = false) }
            go(GrowScreen.Story(id))
        }
    }

    fun completeLesson(id: String, checkCorrect: Boolean, acceptChallenge: Boolean) = viewModelScope.launch {
        val l = lesson(id) ?: return@launch
        val first = id !in state.value.completed
        val base = (if (first) 20 else 5) + if (checkCorrect && id !in state.value.checkCorrect) 10 else 0
        repo.update { s ->
            val challenges = if (acceptChallenge && s.activeChallenges.none { it.lessonId == id })
                listOf(PracticeChallenge(lessonId = id, track = l.track, text = l.practice)) + s.challenges else s.challenges
            s.copy(
                completed = s.completed + (id to (s.completed[id] ?: System.currentTimeMillis())),
                checkCorrect = if (checkCorrect) (s.checkCorrect + id).distinct() else s.checkCorrect,
                challenges = challenges.take(60)
            )
        }
        reward(base, l.title, if (acceptChallenge) "Challenge accepted: ${l.practice}" else "Lesson complete")
        go(GrowScreen.TrackList(l.track))
    }

    // ------------------------------------------------------------------ practice challenges
    fun checkIn(challengeId: String, mood: Int, note: String) = viewModelScope.launch {
        val c = state.value.challenges.firstOrNull { it.id == challengeId } ?: return@launch
        repo.update { s -> s.copy(challenges = s.challenges.map { if (it.id == challengeId) it.copy(doneAt = System.currentTimeMillis(), mood = mood, note = note.trim()) else it }) }
        reward(25, "Real-world practice done!", c.text)
    }

    fun dropChallenge(challengeId: String) = viewModelScope.launch {
        repo.update { s -> s.copy(challenges = s.challenges.filterNot { it.id == challengeId }) }
    }

    // ------------------------------------------------------------------ guided scenarios
    fun allScenarios(): List<GuidedScenario> = Curriculum.scenarios + state.value.generatedScenarios
    fun scenario(id: String) = allScenarios().firstOrNull { it.id == id }

    fun startScenario(id: String) {
        _ui.update { it.copy(run = ScenarioRun(id)) }
        go(GrowScreen.Scenario(id))
    }

    fun choose(index: Int) = _ui.update { u ->
        val r = u.run ?: return@update u
        if (r.revealed != null) u else u.copy(run = r.copy(revealed = index, picks = r.picks + index))
    }

    fun nextNode() {
        val r = _ui.value.run ?: return
        val sc = scenario(r.scenarioId) ?: return
        if (r.node >= sc.nodes.lastIndex) {
            val score = r.picks.mapIndexed { i, p -> sc.nodes[i].choices.getOrNull(p)?.quality ?: 0 }.sum()
            _ui.update { it.copy(run = r.copy(finished = true, revealed = null)) }
            viewModelScope.launch {
                repo.update { s -> s.copy(scenarioBest = s.scenarioBest + (sc.id to maxOf(score, s.scenarioBest[sc.id] ?: 0))) }
                reward(15 + score * 5, sc.title, "Scenario score: $score / ${sc.maxScore}")
            }
        } else {
            _ui.update { it.copy(run = r.copy(node = r.node + 1, revealed = null)) }
        }
    }

    fun generateScenario(situation: String, track: Track) {
        if (situation.isBlank()) return
        if (!aiAvailable) { _ui.update { it.copy(message = "Add an AI key in Profile to create custom scenarios") }; return }
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, busyText = "Writing your practice scenario…") }
            try {
                val sc = SocialEngine.generateScenario(settings.value, situation, track)
                repo.update { s -> s.copy(generatedScenarios = (listOf(sc) + s.generatedScenarios).take(20)) }
                _ui.update { it.copy(busy = false) }
                startScenario(sc.id)
            } catch (e: Exception) {
                _ui.update { it.copy(busy = false, message = "Couldn't create a scenario: ${e.message?.take(100)}") }
            }
        }
    }

    // ------------------------------------------------------------------ speaking drills
    fun submitDrill(drillId: String, transcript: String) {
        val drill = Curriculum.drill(drillId) ?: return
        submitDrill(drill, transcript)
    }

    fun submitDrill(drill: SpeakingDrill, transcript: String) {
        if (transcript.isBlank()) return
        val fb = SocialEngine.score(drill, transcript)
        val result = DrillResult(drill.id, transcript.trim(), fb)
        _ui.update { it.copy(lastDrill = result, drillAiLoading = aiAvailable) }
        viewModelScope.launch {
            repo.update { s -> s.copy(drills = (listOf(result) + s.drills).take(100)) }
            reward(10 + fb.score / 10, drill.title, "Drill score: ${fb.score}/100")
            if (drill.id == "dr-st-oneslide" && fb.score >= 70) completeStage("oneslide")
            if (aiAvailable) {
                try {
                    val notes = SocialEngine.aiDrillFeedback(settings.value, drill, transcript)
                    _ui.update { u -> if (u.lastDrill?.at == result.at) u.copy(lastDrill = result.copy(feedback = fb.copy(aiNotes = notes))) else u }
                } catch (e: Exception) {
                    _ui.update { it.copy(message = "AI feedback unavailable: ${e.message?.take(80)}") }
                } finally {
                    _ui.update { it.copy(drillAiLoading = false) }
                }
            }
        }
    }

    // ------------------------------------------------------------------ executive presence
    fun newImpromptu(framework: String? = null) {
        val current = _ui.value.impromptu
        var q = Impromptu.random(framework)
        repeat(4) { if (q == current) q = Impromptu.random(framework) }
        _ui.update { it.copy(impromptu = q, lastDrill = null) }
    }

    fun editScript(text: String, context: ScriptContext, audience: String, length: ScriptLength, useAi: Boolean) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val result = if (useAi && aiAvailable) {
                _ui.update { it.copy(busy = true, busyText = "Editing for executive presence…") }
                try {
                    ScriptStudio.edit(settings.value, text, context, audience, length)
                } catch (e: Exception) {
                    _ui.update { it.copy(message = "AI editor unavailable (${e.message?.take(80)}) — showing offline clean-up") }
                    ScriptStudio.offline(text, context, audience)
                }
            } else ScriptStudio.offline(text, context, audience)
            repo.update { s -> s.copy(scripts = (listOf(result) + s.scripts).take(30)) }
            _ui.update { it.copy(busy = false, script = result) }
            reward(15, "Script polished", result.headline.ifBlank { context.label })
        }
    }

    fun openScript(edit: ScriptEdit?) = _ui.update { it.copy(script = edit) }
    fun deleteScript(id: String) = viewModelScope.launch {
        repo.update { s -> s.copy(scripts = s.scripts.filterNot { it.id == id }) }
        _ui.update { u -> if (u.script?.id == id) u.copy(script = null) else u }
    }

    /** Read a script aloud for rehearsal (one segment per paragraph). */
    fun rehearse(text: String) {
        val paras = text.split(Regex("\n\\s*\n|\n")).map { it.trim() }.filter { it.isNotBlank() }
        narrator.loadSegments(paras.mapIndexed { i, p -> Narrator.Segment("Part ${i + 1}", p) }, 0.95f, locale)
        narrator.play()
    }

    // ------------------------------------------------------------------ persuasive storytelling
    fun buildStory(material: String, audience: String, decision: String, useAi: Boolean) {
        if (material.isBlank()) return
        viewModelScope.launch {
            val result = if (useAi && aiAvailable) {
                _ui.update { it.copy(busy = true, busyText = "Restructuring into a decision-driven story…") }
                try {
                    StoryCoach.build(settings.value, material, audience, decision)
                } catch (e: Exception) {
                    _ui.update { it.copy(message = "AI story builder unavailable (${e.message?.take(80)}) — showing offline restructure") }
                    StoryCoach.offline(material, audience, decision)
                }
            } else StoryCoach.offline(material, audience, decision)
            repo.update { s -> s.copy(stories = (listOf(result) + s.stories).take(30)) }
            _ui.update { it.copy(busy = false, story = result, screen = GrowScreen.StoryBuilder) }
            reward(15, "Story restructured", result.complication.take(80))
        }
    }

    fun openStory(b: StoryBuild?) = _ui.update { it.copy(story = b) }
    fun deleteStory(id: String) = viewModelScope.launch {
        repo.update { s -> s.copy(stories = s.stories.filterNot { it.id == id }) }
        _ui.update { u -> if (u.story?.id == id) u.copy(story = null) else u }
    }

    fun completeStage(id: String) = viewModelScope.launch {
        val stage = StoryProgram.stages.firstOrNull { it.id == id } ?: return@launch
        val first = id !in state.value.storyStages
        repo.update { s -> s.copy(storyStages = s.storyStages + (id to System.currentTimeMillis())) }
        reward(if (first) 25 else 10, "Stage ${stage.number} · ${stage.title}", stage.goal)
    }

    // "So what? / At what cost?" ladder
    fun startLadder(observation: String = "") {
        _ui.update { it.copy(ladder = emptyList(), ladderLanded = false, ladderThinking = false) }
        if (observation.isNotBlank()) ladderSay(observation)
    }

    fun ladderSay(statement: String) {
        val text = statement.trim()
        if (text.isBlank() || _ui.value.ladderThinking || _ui.value.ladderLanded) return
        val history = _ui.value.ladder
        _ui.update { it.copy(ladder = history + StoryChallenge("", text), ladderThinking = true) }
        viewModelScope.launch {
            val offline = StoryAnalyzer.soWhat(text)
            var reply: String = offline ?: "LANDS: quantified impact, a timeframe and a clear contrast — that's an executive-grade statement."
            if (aiAvailable) {
                try {
                    val turns = buildList {
                        history.forEach { add(Turn(Turn.USER, it.answer)); add(Turn(Turn.ASSISTANT, it.challenge)) }
                        add(Turn(Turn.USER, text))
                    }
                    val out = AiRouter.complete(settings.value, StoryCoach.soWhatSystem(language), turns, search = false, maxTokens = 400).text.trim()
                    if (out.isNotBlank()) reply = out
                } catch (_: Exception) { /* offline reply stands */ }
            }
            val landed = reply.startsWith("LANDS", ignoreCase = true)
            val shown = if (landed) reply.substringAfter(":", reply).trim() else reply
            val ladder = history + StoryChallenge(shown, text)
            _ui.update { it.copy(ladder = ladder, ladderThinking = false, ladderLanded = landed) }
            if (landed) {
                repo.update { s -> s.copy(soWhatLadders = (listOf(SoWhatLadder(turns = ladder, landed = true)) + s.soWhatLadders).take(30)) }
                completeStage("stakes")
            }
        }
    }

    // Pacing lab (audio stays on the device)
    private var recorderInstance: VoiceRecorder? = null
    val recorder: VoiceRecorder get() = recorderInstance ?: VoiceRecorder(getApplication<Application>()).also { recorderInstance = it }

    fun setPacingScript(text: String) = _ui.update { it.copy(pacingScript = text) }

    fun startRecording(maxSec: Int = 90): Boolean {
        _ui.update { it.copy(pacing = null) }
        return recorder.start(maxSec) { viewModelScope.launch { stopRecording() } }.also { ok ->
            if (!ok) _ui.update { it.copy(message = "Couldn't open the microphone") }
        }
    }

    fun stopRecording() = viewModelScope.launch {
        val pcm = withContext(Dispatchers.IO) { recorder.stop() } ?: return@launch
        _ui.update { it.copy(analysing = true) }
        val script = _ui.value.pacingScript
        val words = script.split(Regex("\\s+")).count { w -> w.any(Char::isLetterOrDigit) }.takeIf { it > 0 }
        val comp = if (words != null) StoryAnalyzer.complicationWordIndex(script) else null
        val report = withContext(Dispatchers.Default) {
            VocalAnalyzer.analyze(VocalAnalyzer.pcm16ToDoubles(pcm), VoiceRecorder.RATE, words, comp)
        }
        repo.update { s -> s.copy(pacingRuns = (listOf(report.toRun()) + s.pacingRuns).take(60)) }
        _ui.update { it.copy(pacing = report, analysing = false) }
        if (report.speakingSec >= 15) {
            reward(10 + report.score / 10, "Delivery analysed", "Pacing score ${report.score}/100")
            if (report.speakingSec >= 45) completeStage("pacing")
        }
    }

    fun videoReviewed(checked: Int) = viewModelScope.launch {
        reward(10 + checked * 2, "Video reviewed", "$checked of 6 delivery checks ticked")
    }

    // 15-minute weekly routine
    fun saveRoutineAbt(text: String) = viewModelScope.launch { repo.update { it.copy(routineAbt = text) } }

    fun completeRoutine(abt: String) = viewModelScope.launch {
        val week = StoryProgram.weekKey()
        val already = week in state.value.routineWeeks
        repo.update { s -> s.copy(routineAbt = abt, routineWeeks = (s.routineWeeks + week).distinct().takeLast(104)) }
        if (!already) reward(30, "Weekly routine done", "Streak: ${StoryProgram.weekStreak(state.value.routineWeeks)} week(s)")
        else _ui.update { it.copy(message = "Already logged this week — nice extra rep") }
    }

    // ------------------------------------------------------------------ coach chat (with history)
    fun newChat() = viewModelScope.launch {
        val chat = CoachChat()
        repo.update { s -> s.copy(chats = listOf(chat) + s.chats) }
        go(GrowScreen.CoachThread(chat.id))
    }

    fun deleteChat(id: String) = viewModelScope.launch { repo.update { s -> s.copy(chats = s.chats.filterNot { it.id == id }) } }

    fun sendCoach(chatId: String, text: String) {
        val q = text.trim()
        if (q.isBlank() || _ui.value.coachSending) return
        if (!aiAvailable) { _ui.update { it.copy(message = "Add an AI key in Profile to chat with the coach") }; return }
        viewModelScope.launch {
            repo.update { s ->
                s.copy(chats = s.chats.map { c ->
                    if (c.id != chatId) c else c.copy(
                        title = if (c.messages.isEmpty()) q.take(48) else c.title,
                        messages = c.messages + ChatMessage(Turn.USER, q),
                        updatedAt = System.currentTimeMillis()
                    )
                }.sortedByDescending { it.updatedAt })
            }
            _ui.update { it.copy(coachSending = true) }
            try {
                val chat = state.value.chats.first { it.id == chatId }
                val recent = state.value.completed.entries.sortedByDescending { it.value }.take(5).mapNotNull { Curriculum.byId(it.key)?.title }
                val system = SocialEngine.coachSystem(language, state.value.goals, recent, settings.value.aboutMe)
                val out = AiRouter.complete(settings.value, system, chat.messages.takeLast(16).map { Turn(it.role, it.text) }, search = false, maxTokens = 900)
                repo.update { s ->
                    s.copy(chats = s.chats.map { c ->
                        if (c.id != chatId) c else c.copy(messages = c.messages + ChatMessage(Turn.ASSISTANT, out.text.ifBlank { "Sorry — I couldn't come up with an answer." }), updatedAt = System.currentTimeMillis())
                    })
                }
            } catch (e: Exception) {
                _ui.update { it.copy(message = "Coach unavailable: ${e.message?.take(100)}") }
            } finally {
                _ui.update { it.copy(coachSending = false) }
            }
        }
    }

    // ------------------------------------------------------------------ XP (shared with Learn)
    private suspend fun reward(base: Int, title: String, detail: String) {
        val levelBefore = learn.state.value.level
        var gained = 0
        val after = learn.updateState { s -> Gamification.award(s, base).also { gained = it.second }.first }
        _ui.update { it.copy(reward = GrowReward(gained, title, detail, after.streak, after.level.takeIf { l -> l > levelBefore })) }
    }

    override fun onCleared() {
        narratorInstance?.release()
        recorderInstance?.release()
        super.onCleared()
    }
}
