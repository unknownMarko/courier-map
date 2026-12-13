package sk.couriermap.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import sk.couriermap.model.ThemeMode

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** [defaultServerUrl] is the API server from the build; one entered in the app takes its place. */
class SettingsStore(context: Context, private val defaultServerUrl: String) {
    private val store = context.settingsDataStore

    val depotId: Flow<Long?> = store.data.map { prefs -> prefs[DEPOT]?.takeIf { it > 0 } }

    /** The API server's base URL without a trailing slash; blank when neither the build nor the user set one. */
    val serverUrl: Flow<String> = store.data.map { prefs -> prefs[SERVER] ?: defaultServerUrl }.distinctUntilChanged()

    val theme: Flow<ThemeMode> = store.data
        .map { prefs -> prefs[THEME]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: ThemeMode.SYSTEM }
        .distinctUntilChanged()

    suspend fun savedDepotId(): Long? = depotId.first()

    suspend fun saveDepotId(id: Long?) {
        store.edit { it[DEPOT] = id ?: ALL_DEPOTS }
    }

    /** Saving the build's own server drops the override, so a later build with another default takes effect. */
    suspend fun saveServerUrl(url: String) {
        store.edit { if (url == defaultServerUrl) it.remove(SERVER) else it[SERVER] = url }
    }

    suspend fun saveTheme(mode: ThemeMode) {
        store.edit { it[THEME] = mode.name }
    }

    private companion object {
        val DEPOT = longPreferencesKey("depot_id")
        val SERVER = stringPreferencesKey("server_url")
        val THEME = stringPreferencesKey("theme")
        const val ALL_DEPOTS = 0L
    }
}
