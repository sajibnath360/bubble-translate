package com.vipin25.bubbletranslate.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class PrefsDataStore(private val context: Context) {
    private val TARGET_LANG_KEY = stringPreferencesKey("target_language_tag")

    val targetLanguageTag: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[TARGET_LANG_KEY] ?: "es" 
        }

    suspend fun setTargetLanguageTag(tag: String) {
        context.dataStore.edit { preferences ->
            preferences[TARGET_LANG_KEY] = tag
        }
    }
}
