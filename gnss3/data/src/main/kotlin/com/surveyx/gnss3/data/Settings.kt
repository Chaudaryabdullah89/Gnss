package com.surveyx.gnss3.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** What the app remembers between visits */
data class AppSettings(
    val firstStartDone: Boolean = false,
    val currentProjectId: Long? = null,
    /** "system", "light", "dark" */
    val appearance: String = "system",
    val gloveMode: Boolean = false,
    /** "phone" or "receiver" */
    val positionSource: String = "phone",
    val lastTab: String = "home",
)

class SettingsStore(private val store: DataStore<Preferences>) {
    private object K {
        val first = booleanPreferencesKey("first_start_done"); val project = longPreferencesKey("current_project")
        val appearance = stringPreferencesKey("appearance"); val glove = booleanPreferencesKey("glove_mode")
        val source = stringPreferencesKey("position_source"); val tab = stringPreferencesKey("last_tab")
    }
    val settings: Flow<AppSettings> = store.data.map { p ->
        AppSettings(p[K.first] ?: false, p[K.project], p[K.appearance] ?: "system", p[K.glove] ?: false, p[K.source] ?: "phone", p[K.tab] ?: "home")
    }
    suspend fun setFirstStartDone(v: Boolean) = store.edit { it[K.first] = v }
    suspend fun setCurrentProject(id: Long) = store.edit { it[K.project] = id }
    suspend fun setAppearance(v: String) = store.edit { it[K.appearance] = v }
    suspend fun setGloveMode(v: Boolean) = store.edit { it[K.glove] = v }
    suspend fun setPositionSource(v: String) = store.edit { it[K.source] = v }
    suspend fun setLastTab(v: String) = store.edit { it[K.tab] = v }
}
