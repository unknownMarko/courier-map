package sk.couriermap.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsStore(context: Context) {
    private val store = context.settingsDataStore

    val depotId: Flow<Long?> = store.data.map { prefs -> prefs[DEPOT]?.takeIf { it > 0 } }

    suspend fun savedDepotId(): Long? = depotId.first()

    suspend fun saveDepotId(id: Long?) {
        store.edit { it[DEPOT] = id ?: ALL_DEPOTS }
    }

    private companion object {
        val DEPOT = longPreferencesKey("depot_id")
        const val ALL_DEPOTS = 0L
    }
}
