package sk.couriermap.data.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import sk.couriermap.model.Session

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

@Serializable
data class StoredCookie(
    val name: String,
    val value: String,
    val expiresAt: Long,
    val domain: String,
    val path: String,
    val secure: Boolean,
    val httpOnly: Boolean,
    val hostOnly: Boolean,
)

class SessionStore(context: Context, private val json: Json) {
    private val store = context.sessionDataStore

    val session: Flow<Session?> = store.data.map { prefs ->
        prefs[SESSION]?.let { runCatching { json.decodeFromString<Session>(it) }.getOrNull() }
    }

    suspend fun saveSession(session: Session) {
        store.edit { it[SESSION] = json.encodeToString(session) }
    }

    suspend fun cookies(): List<StoredCookie> =
        store.data.first()[COOKIES]
            ?.let { runCatching { json.decodeFromString<List<StoredCookie>>(it) }.getOrNull() }
            .orEmpty()

    suspend fun saveCookies(cookies: List<StoredCookie>) {
        store.edit { it[COOKIES] = json.encodeToString(cookies) }
    }

    suspend fun clear() {
        store.edit {
            it.remove(SESSION)
            it.remove(COOKIES)
        }
    }

    private companion object {
        val SESSION = stringPreferencesKey("session")
        val COOKIES = stringPreferencesKey("cookies")
    }
}
