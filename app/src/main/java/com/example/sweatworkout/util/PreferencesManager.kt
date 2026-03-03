package com.example.sweatworkout.util

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "sweatworkout_prefs")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LastType = stringPreferencesKey("last_transition_type")
    }

    val lastTransitionType: Flow<String?> =
        context.dataStore.data.map { prefs: Preferences -> prefs[Keys.LastType] }

    suspend fun setLastTransitionType(value: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LastType] = value
        }
    }
}

