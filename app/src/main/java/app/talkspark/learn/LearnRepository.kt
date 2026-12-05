package app.talkspark.learn

import android.content.Context
import app.talkspark.data.AppJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.io.File

/**
 * Courses and learning state live in JSON files in app-private storage (courses can be large,
 * so they don't go in DataStore). Shared by the Learn and Spark view models.
 */
class LearnRepository private constructor(context: Context) {

    private val appContext = context.applicationContext

    private val dir = File(context.filesDir, "learn").apply { mkdirs() }
    private val coursesFile = File(dir, "courses.json")
    private val stateFile = File(dir, "state.json")
    private val mutex = Mutex()

    private val _courses = MutableStateFlow<List<Course>>(emptyList())
    val courses: StateFlow<List<Course>> = _courses.asStateFlow()

    private val _state = MutableStateFlow(LearnState())
    val state: StateFlow<LearnState> = _state.asStateFlow()

    @Volatile private var loaded = false

    /** Reads files once; later calls are no-ops. Writes always load first so saved data is never overwritten. */
    suspend fun load() = withContext(Dispatchers.IO) { mutex.withLock { ensureLoaded() } }

    private fun ensureLoaded() {
        if (loaded) return
        _courses.value = runCatching { AppJson.decodeFromString<List<Course>>(coursesFile.readText()) }.getOrDefault(emptyList())
        _state.value = runCatching { AppJson.decodeFromString<LearnState>(stateFile.readText()) }.getOrDefault(LearnState())
        loaded = true
    }

    suspend fun upsertCourse(course: Course) = updateCourses { list ->
        val i = list.indexOfFirst { it.id == course.id }
        if (i >= 0) list.toMutableList().also { it[i] = course } else listOf(course) + list
    }

    suspend fun deleteCourse(id: String) = updateCourses { list -> list.filterNot { it.id == id } }

    suspend fun updateCourses(transform: (List<Course>) -> List<Course>) = withContext(Dispatchers.IO) {
        mutex.withLock {
            ensureLoaded()
            val next = transform(_courses.value).take(120)
            _courses.value = next
            writeAtomically(coursesFile, AppJson.encodeToString(next))
        }
    }

    suspend fun updateState(transform: (LearnState) -> LearnState): LearnState = withContext(Dispatchers.IO) {
        mutex.withLock {
            ensureLoaded()
            val next = transform(_state.value)
            _state.value = next
            writeAtomically(stateFile, AppJson.encodeToString(next))
            onStateChanged(appContext)
            next
        }
    }

    private fun writeAtomically(file: File, text: String) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) { file.writeText(text); tmp.delete() }
    }

    companion object {
        /** Hook for the home-screen widget (set by the app; kept as a lambda so this class has no widget dependency). */
        @Volatile var onStateChanged: (Context) -> Unit = {}
        @Volatile private var instance: LearnRepository? = null
        fun get(context: Context): LearnRepository =
            instance ?: synchronized(this) { instance ?: LearnRepository(context.applicationContext).also { instance = it } }
    }
}
