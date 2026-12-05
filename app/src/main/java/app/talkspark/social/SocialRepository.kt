package app.talkspark.social

import android.content.Context
import app.talkspark.data.AppJson
import app.talkspark.learn.LearnRepository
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

/** Social-skills progress, challenges, drills and coach chats, stored as JSON in app-private storage. */
class SocialRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val file = File(File(context.filesDir, "social").apply { mkdirs() }, "state.json")
    private val mutex = Mutex()
    private var loaded = false

    private val _state = MutableStateFlow(SocialState())
    val state: StateFlow<SocialState> = _state.asStateFlow()

    suspend fun load() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (loaded) return@withLock
            _state.value = readFile(file)
            loaded = true
        }
    }

    suspend fun update(transform: (SocialState) -> SocialState): SocialState = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!loaded) { _state.value = readFile(file); loaded = true }
            val next = transform(_state.value)
            _state.value = next
            val tmp = File(file.parentFile, "state.json.tmp")
            tmp.writeText(AppJson.encodeToString(next))
            if (!tmp.renameTo(file)) { file.writeText(AppJson.encodeToString(next)); tmp.delete() }
            LearnRepository.onStateChanged(appContext)
            next
        }
    }

    companion object {
        @Volatile private var instance: SocialRepository? = null
        fun get(context: Context): SocialRepository =
            instance ?: synchronized(this) { instance ?: SocialRepository(context.applicationContext).also { instance = it } }

        /** Synchronous read for the widget. */
        fun readFile(file: File): SocialState =
            runCatching { AppJson.decodeFromString<SocialState>(file.readText()) }.getOrDefault(SocialState())

        fun stateFile(context: Context) = File(File(context.filesDir, "social"), "state.json")
    }
}
