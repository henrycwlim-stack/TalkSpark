package app.talkspark.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

private val Context.store by preferencesDataStore(name = "talkspark")

private object Keys {
    val PEOPLE = stringPreferencesKey("people")
    val HISTORY = stringPreferencesKey("history")
    val FAVS = stringPreferencesKey("favourites")
    val SETTINGS = stringPreferencesKey("settings")
}

private inline fun <reified T> decodeOr(raw: String?, default: T): T =
    if (raw.isNullOrBlank()) default
    else runCatching { AppJson.decodeFromString<T>(raw) }.getOrDefault(default)

/** Local-only persistence (DataStore, app-private storage). Nothing leaves the device here. */
class Repository(private val context: Context) {

    val people: Flow<List<Recipient>> = context.store.data.map { p ->
        decodeOr<List<Recipient>>(p[Keys.PEOPLE], emptyList()).sortedByDescending { it.updatedAt }
    }

    val history: Flow<List<HistoryEntry>> = context.store.data.map { p ->
        decodeOr<List<HistoryEntry>>(p[Keys.HISTORY], emptyList())
    }

    val favourites: Flow<List<String>> = context.store.data.map { p ->
        decodeOr<List<String>>(p[Keys.FAVS], emptyList())
    }

    val settings: Flow<AppSettings> = context.store.data.map { p ->
        decodeOr(p[Keys.SETTINGS], AppSettings())
    }

    suspend fun upsertPerson(person: Recipient) = context.store.edit { p ->
        val list = decodeOr<List<Recipient>>(p[Keys.PEOPLE], emptyList()).toMutableList()
        val updated = person.copy(saved = true, updatedAt = System.currentTimeMillis())
        val idx = list.indexOfFirst { it.id == person.id }
        if (idx >= 0) list[idx] = updated else list.add(updated)
        p[Keys.PEOPLE] = AppJson.encodeToString(list)
    }

    suspend fun deletePerson(id: String) = context.store.edit { p ->
        val list = decodeOr<List<Recipient>>(p[Keys.PEOPLE], emptyList()).filterNot { it.id == id }
        p[Keys.PEOPLE] = AppJson.encodeToString(list)
    }

    suspend fun addHistory(entry: HistoryEntry) = context.store.edit { p ->
        val list = decodeOr<List<HistoryEntry>>(p[Keys.HISTORY], emptyList())
        p[Keys.HISTORY] = AppJson.encodeToString((listOf(entry) + list).take(40))
    }

    suspend fun deleteHistory(id: String) = context.store.edit { p ->
        val list = decodeOr<List<HistoryEntry>>(p[Keys.HISTORY], emptyList()).filterNot { it.id == id }
        p[Keys.HISTORY] = AppJson.encodeToString(list)
    }

    suspend fun clearHistory() = context.store.edit { p -> p.remove(Keys.HISTORY) }

    suspend fun toggleFavourite(line: String) = context.store.edit { p ->
        val list = decodeOr<List<String>>(p[Keys.FAVS], emptyList())
        val next = if (line in list) list - line else listOf(line) + list
        p[Keys.FAVS] = AppJson.encodeToString(next.take(200))
    }

    suspend fun saveSettings(settings: AppSettings) = context.store.edit { p ->
        p[Keys.SETTINGS] = AppJson.encodeToString(settings)
    }
}
