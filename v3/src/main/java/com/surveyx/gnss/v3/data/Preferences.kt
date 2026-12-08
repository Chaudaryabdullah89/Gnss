package com.surveyx.gnss.v3.data
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.surveyx.gnss.v3.core.Appearance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.catch
import java.io.IOException
private val Context.surveyPreferences by preferencesDataStore(name = "surveyx_v3")
class Preferences(context: Context) {
    private val store = context.applicationContext.surveyPreferences
    private val key = stringPreferencesKey("appearance")
    private val intro = booleanPreferencesKey("intro_seen")
    private val safeData = store.data.catch { if(it is IOException) emit(emptyPreferences()) else throw it }
    val appearance = safeData.map { Appearance.fromStored(it[key]) }
    val introSeen = safeData.map { it[intro] ?: false }
    suspend fun setAppearance(value: Appearance) { store.edit { it[key] = value.name } }
    suspend fun finishIntro() { store.edit { it[intro] = true } }
}
