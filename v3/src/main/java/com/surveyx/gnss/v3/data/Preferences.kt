package com.surveyx.gnss.v3.data
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.surveyx.gnss.v3.core.Appearance
import kotlinx.coroutines.flow.map
private val Context.surveyPreferences by preferencesDataStore(name = "surveyx_v3")
class Preferences(context: Context) {
    private val store = context.applicationContext.surveyPreferences
    private val key = stringPreferencesKey("appearance")
    val appearance = store.data.map { Appearance.fromStored(it[key]) }
    suspend fun setAppearance(value: Appearance) { store.edit { it[key] = value.name } }
}
