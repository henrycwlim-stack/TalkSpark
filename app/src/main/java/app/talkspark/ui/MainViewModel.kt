package app.talkspark.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.talkspark.ai.AiLocation
import app.talkspark.ai.AiParsing
import app.talkspark.ai.AiRouter
import app.talkspark.ai.PromptBuilder
import app.talkspark.ai.ProviderTestResult
import app.talkspark.ai.Turn
import app.talkspark.data.AiProvider
import app.talkspark.data.AppSettings
import app.talkspark.data.GeoPoint
import app.talkspark.data.HistoryEntry
import app.talkspark.data.LiveContext
import app.talkspark.data.Recipient
import app.talkspark.data.Repository
import app.talkspark.data.SessionInput
import app.talkspark.data.SuggestionResult
import app.talkspark.engine.RuleEngine
import app.talkspark.learn.LearnRepository
import app.talkspark.net.ContextBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class UiState(
    val loading: Boolean = false,
    val progress: String = "",
    val result: SuggestionResult? = null,
    val resultInput: SessionInput? = null,
    val showResult: Boolean = false,
    val error: String? = null,
    val locating: Boolean = false,
    val message: String? = null
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repository(app)
    private val learn = LearnRepository.get(app)
    private var lastContext: LiveContext? = null

    private val _input = MutableStateFlow(SessionInput())
    val input: StateFlow<SessionInput> = _input.asStateFlow()

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    val settings: StateFlow<AppSettings> =
        repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    val people: StateFlow<List<Recipient>> =
        repo.people.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val history: StateFlow<List<HistoryEntry>> =
        repo.history.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val favourites: StateFlow<List<String>> =
        repo.favourites.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // ------------------------------------------------------------------ input editing
    fun updateInput(transform: (SessionInput) -> SessionInput) = _input.update(transform)

    fun upsertRecipient(r: Recipient) = _input.update { s ->
        val list = s.recipients.toMutableList()
        val i = list.indexOfFirst { it.id == r.id }
        if (i >= 0) list[i] = r else list += r
        s.copy(recipients = list)
    }

    fun removeRecipient(id: String) = _input.update { s -> s.copy(recipients = s.recipients.filterNot { it.id == id }) }

    fun resetInput() {
        _input.value = SessionInput(city = settings.value.defaultCity)
    }

    // ------------------------------------------------------------------ people
    fun savePerson(r: Recipient) = viewModelScope.launch {
        repo.upsertPerson(r)
        // keep any copy in the current session in sync
        _input.update { s -> s.copy(recipients = s.recipients.map { if (it.id == r.id) r.copy(saved = true) else it }) }
    }

    fun deletePerson(id: String) = viewModelScope.launch { repo.deletePerson(id) }

    /** Records what was discussed so next time TalkSpark can suggest a callback ("how did X go?"). */
    fun logConversation(personIds: Set<String>, topics: List<String>) = viewModelScope.launch {
        val clean = topics.map { it.trim() }.filter { it.isNotBlank() }
        if (clean.isEmpty()) return@launch
        val pool = (people.value + _input.value.recipients).distinctBy { it.id }
        pool.filter { it.id in personIds }.forEach { p ->
            repo.upsertPerson(p.copy(lastTopics = (clean + p.lastTopics).distinct().take(6)))
        }
        _ui.update { it.copy(message = "Saved — you'll get a callback opener next time") }
    }

    // ------------------------------------------------------------------ history / favourites
    fun openHistory(entry: HistoryEntry) = _ui.update {
        it.copy(result = entry.result, resultInput = entry.input, showResult = true, error = null)
    }

    fun deleteHistory(id: String) = viewModelScope.launch { repo.deleteHistory(id) }
    fun clearHistory() = viewModelScope.launch { repo.clearHistory() }
    fun toggleFavourite(line: String) = viewModelScope.launch { repo.toggleFavourite(line) }
    fun saveSettings(s: AppSettings) = viewModelScope.launch {
        repo.saveSettings(s)
        _ui.update { it.copy(message = "Profile saved") }
    }

    // ------------------------------------------------------------------ AI provider tests (Profile)
    private val _providerTests = MutableStateFlow<Map<AiProvider, ProviderTestResult?>>(emptyMap())
    /** null value = test running. */
    val providerTests: StateFlow<Map<AiProvider, ProviderTestResult?>> = _providerTests.asStateFlow()

    fun testProvider(p: AiProvider, draft: AppSettings) {
        _providerTests.update { it + (p to null) }
        viewModelScope.launch {
            val r = AiRouter.test(p, draft)
            _providerTests.update { it + (p to r) }
        }
    }

    fun closeResult() = _ui.update { it.copy(showResult = false) }
    fun consumeMessage() = _ui.update { it.copy(message = null, error = null) }

    // ------------------------------------------------------------------ generation
    fun generate() {
        if (_ui.value.loading) return
        val inp = _input.value
        val s = settings.value
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, progress = "Reading the room…", error = null) }
            try {
                val ctx = ContextBuilder.build(inp, s) { msg -> _ui.update { it.copy(progress = msg) } }
                lastContext = ctx
                val situation = RuleEngine.effectiveSituation(inp)
                var notice: String? = ctx.warnings.takeIf { it.isNotEmpty() }?.joinToString(" · ")

                // Try the chosen AI provider, then the other one (if it has a key), then the offline engine.
                var result: SuggestionResult? = null
                val failures = mutableListOf<String>()
                for (p in s.aiOrder()) {
                    _ui.update { it.copy(progress = "Researching what's hot right now with ${p.label}${if (p.liveSearch) " + web search" else ""}…") }
                    try {
                        val out = AiRouter.completeWith(
                            p, s, PromptBuilder.SYSTEM,
                            listOf(Turn(Turn.USER, PromptBuilder.userPrompt(inp, situation, ctx, s.contentLanguage, s.aboutMe))),
                            search = true, maxSearches = s.maxWebSearches,
                            location = AiLocation(ctx.city, ctx.countryCode, ctx.timeZone)
                        )
                        val payload = AiParsing.parse(out.text) ?: throw java.io.IOException("reply wasn't usable JSON")
                        val ai = AiParsing.toResult(payload, situation, ctx, out.sources,
                            if (p.liveSearch) "${p.label} + live web search" else "${p.label} + live headlines")
                        result = mergeWithLive(ai, inp, ctx, s)
                        break
                    } catch (e: Exception) {
                        failures += "${p.label} unavailable (${e.message?.take(100)})"
                    }
                }
                if (failures.isNotEmpty()) {
                    val tail = if (result == null) " — showing offline suggestions" else ""
                    notice = listOfNotNull(notice, failures.joinToString(" · ") + tail).joinToString(" · ")
                }
                val finalResult = result ?: RuleEngine.generate(inp, ctx, s)
                val done = finalResult.copy(notice = notice, fromLearning = fromLearning(inp))
                _ui.update { it.copy(loading = false, result = done, resultInput = inp, showResult = true) }
                repo.addHistory(HistoryEntry(input = inp, result = done))
            } catch (e: Exception) {
                _ui.update { it.copy(loading = false, error = "Something went wrong: ${e.message}") }
            }
        }
    }

    /** Instant offline re-roll of lines using the last live context; keeps researched hot topics. */
    fun shuffle() {
        val ctx = lastContext ?: return generate()
        val current = _ui.value.result ?: return
        val inp = _ui.value.resultInput ?: _input.value
        val fresh = RuleEngine.generate(inp, ctx, settings.value)
        _ui.update {
            it.copy(result = fresh.copy(hotTopics = current.hotTopics, fromLearning = current.fromLearning, notice = current.notice, engine = current.engine + " · shuffled"))
        }
    }

    /**
     * Talking points from completed micro-courses, best matches first: courses whose topic overlaps
     * the recipients' interests/role or the situation description, then the most recent ones.
     */
    private suspend fun fromLearning(inp: SessionInput): List<app.talkspark.data.Suggestion> {
        if (learn.courses.value.isEmpty()) learn.load()
        val done = learn.courses.value.filter { it.isComplete && !it.isReview && it.summary.talkingPoints.isNotEmpty() }
        if (done.isEmpty()) return emptyList()
        val keywords = (inp.recipients.flatMap { it.interests + it.role } + inp.description + inp.venue)
            .flatMap { it.lowercase().split(Regex("[^a-z0-9]+")) }.filter { it.length > 3 }.toSet()
        val ranked = done.sortedWith(
            compareByDescending<app.talkspark.learn.Course> { c ->
                val words = (c.topic + " " + c.title).lowercase().split(Regex("[^a-z0-9]+")).toSet()
                words.count { it in keywords }
            }.thenByDescending { it.completedAt ?: 0L }
        )
        return ranked.take(3).map { c ->
            app.talkspark.data.Suggestion(c.summary.talkingPoints.random(), "From your course: ${c.emoji} ${c.title}")
        }
    }

    private fun mergeWithLive(ai: SuggestionResult, inp: SessionInput, ctx: LiveContext, s: AppSettings): SuggestionResult {
        val live = RuleEngine.hotTopics(inp, ctx, s, max = 6)
        val seen = ai.hotTopics.map { it.title.lowercase().take(30) }.toMutableSet()
        val extra = live.filter { seen.add(it.title.lowercase().take(30)) }
        val topics = (ai.hotTopics + extra).filter {
            it.safety == app.talkspark.data.Safety.SAFE || (s.showCaution && it.safety == app.talkspark.data.Safety.CAUTION)
        }.take(12)
        val engineTips = RuleEngine.tips(inp, RuleEngine.effectiveSituation(inp), ctx)
            .filter { it.startsWith("Your note on") }
        return ai.copy(hotTopics = topics, tips = ai.tips + engineTips)
    }

    // ------------------------------------------------------------------ location
    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(getApplication<Application>(), Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun useDeviceLocation() {
        if (!hasLocationPermission()) return
        viewModelScope.launch {
            _ui.update { it.copy(locating = true) }
            val lm = getApplication<Application>().getSystemService(LocationManager::class.java)
            val loc: Location? = withContext(Dispatchers.IO) {
                listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
                    .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
                    .maxByOrNull { it.time }
            } ?: currentLocation(lm)

            if (loc == null) {
                _ui.update { it.copy(locating = false, message = "Couldn't get a location fix — type your city instead") }
                return@launch
            }
            val (city, cc) = withContext(Dispatchers.IO) { reverseGeocode(loc.latitude, loc.longitude) }
            val geo = GeoPoint(loc.latitude, loc.longitude, city, cc)
            _input.update { it.copy(city = city, geo = geo) }
            _ui.update { it.copy(locating = false, message = if (city.isNotBlank()) "Location: $city" else "Location found") }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(lm: LocationManager): Location? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return withTimeoutOrNull(8_000) {
            suspendCancellableCoroutine<Location?> { cont ->
                runCatching {
                    lm.getCurrentLocation(
                        LocationManager.NETWORK_PROVIDER, null,
                        ContextCompat.getMainExecutor(getApplication<Application>())
                    ) { l -> if (cont.isActive) cont.resume(l) }
                }.onFailure { if (cont.isActive) cont.resume(null) }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocode(lat: Double, lon: Double): Pair<String, String> = runCatching {
        if (!Geocoder.isPresent()) return@runCatching "" to ""
        val a = Geocoder(getApplication<Application>(), Locale.ENGLISH).getFromLocation(lat, lon, 1)?.firstOrNull()
        val city = a?.locality ?: a?.subAdminArea ?: a?.adminArea ?: a?.countryName ?: ""
        city to (a?.countryCode ?: "")
    }.getOrDefault("" to "")
}
