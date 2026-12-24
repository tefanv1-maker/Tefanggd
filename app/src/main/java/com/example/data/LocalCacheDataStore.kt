package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.neonDataStore: DataStore<Preferences> by preferencesDataStore(name = "neon_circuit_prefs")

class LocalCacheDataStore(private val context: Context) {

    private object Keys {
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HAS_SEEN_TUTORIAL = booleanPreferencesKey("has_seen_tutorial")
    }

    val hapticsEnabled: Flow<Boolean> = context.neonDataStore.data.map { prefs ->
        prefs[Keys.HAPTICS_ENABLED] ?: true
    }

    val hasSeenTutorial: Flow<Boolean> = context.neonDataStore.data.map { prefs ->
        prefs[Keys.HAS_SEEN_TUTORIAL] ?: false
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.neonDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setTutorialSeen(seen: Boolean = true) {
        context.neonDataStore.edit { it[Keys.HAS_SEEN_TUTORIAL] = seen }
    }
}
