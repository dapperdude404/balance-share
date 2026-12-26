package studio.aryansingh.balanceshare.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsDataStore(private val context: Context) {
    companion object {
        private val DEFAULT_PORT = intPreferencesKey("default_port")
        private val THEME = stringPreferencesKey("theme")
        private val DESTINATION_URI = stringPreferencesKey("destination_uri")
    }

    val defaultPort: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[DEFAULT_PORT] ?: 5555
    }

    val theme: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[THEME] ?: "system"
    }

    val destinationUri: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[DESTINATION_URI]
    }

    suspend fun setDefaultPort(port: Int) {
        context.dataStore.edit { prefs ->
            prefs[DEFAULT_PORT] = port
        }
    }

    suspend fun setTheme(theme: String) {
        context.dataStore.edit { prefs ->
            prefs[THEME] = theme
        }
    }

    suspend fun setDestinationUri(uri: String?) {
        context.dataStore.edit { prefs ->
            if (uri == null) prefs.remove(DESTINATION_URI)
            else prefs[DESTINATION_URI] = uri
        }
    }
}
