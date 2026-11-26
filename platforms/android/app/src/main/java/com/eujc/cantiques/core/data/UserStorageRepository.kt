package com.eujc.cantiques.core.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.eujc.cantiques.core.model.StoredHymnRef
import com.eujc.cantiques.core.model.UserDataExport
import com.eujc.cantiques.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant

private val Context.cantiquesDataStore by preferencesDataStore(name = "cantiques_eujc_store")

class UserStorageRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private object Keys {
        val PREFERENCES = stringPreferencesKey("cantiques_eujc_preferences")
        val FAVORITES = stringPreferencesKey("cantiques_eujc_favoris")
        val RECENTS = stringPreferencesKey("cantiques_eujc_recents")
    }

    val preferencesFlow: Flow<UserPreferences> = context.cantiquesDataStore.data.map { prefs ->
        prefs[Keys.PREFERENCES]?.let { raw ->
            runCatching { json.decodeFromString<UserPreferences>(raw) }.getOrNull()
        } ?: UserPreferences()
    }

    val favoritesFlow: Flow<List<StoredHymnRef>> = context.cantiquesDataStore.data.map { prefs ->
        prefs[Keys.FAVORITES]?.let { raw ->
            runCatching { json.decodeFromString<List<StoredHymnRef>>(raw) }.getOrNull()
        } ?: emptyList()
    }

    val recentsFlow: Flow<List<StoredHymnRef>> = context.cantiquesDataStore.data.map { prefs ->
        prefs[Keys.RECENTS]?.let { raw ->
            runCatching { json.decodeFromString<List<StoredHymnRef>>(raw) }.getOrNull()
        } ?: emptyList()
    }

    suspend fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        context.cantiquesDataStore.edit { store ->
            val current = store[Keys.PREFERENCES]?.let {
                runCatching { json.decodeFromString<UserPreferences>(it) }.getOrNull()
            } ?: UserPreferences()
            store[Keys.PREFERENCES] = json.encodeToString(transform(current))
        }
    }

    suspend fun toggleFavorite(id: String, category: String): Boolean {
        var added = false
        context.cantiquesDataStore.edit { store ->
            val list = store[Keys.FAVORITES]?.let {
                runCatching { json.decodeFromString<List<StoredHymnRef>>(it) }.getOrNull()
            }?.toMutableList() ?: mutableListOf()

            val idx = list.indexOfFirst { it.id == id }
            if (idx >= 0) {
                list.removeAt(idx)
                added = false
            } else {
                list.add(0, StoredHymnRef(id = id, category = category, ts = System.currentTimeMillis()))
                added = true
            }
            store[Keys.FAVORITES] = json.encodeToString(list)
        }
        return added
    }

    suspend fun clearFavorites() {
        context.cantiquesDataStore.edit { store ->
            store[Keys.FAVORITES] = "[]"
        }
    }

    suspend fun recordRecent(id: String, category: String) {
        context.cantiquesDataStore.edit { store ->
            val list = store[Keys.RECENTS]?.let {
                runCatching { json.decodeFromString<List<StoredHymnRef>>(it) }.getOrNull()
            }?.toMutableList() ?: mutableListOf()

            list.removeAll { it.id == id }
            list.add(0, StoredHymnRef(id = id, category = category, ts = System.currentTimeMillis()))
            val capped = list.take(20)
            store[Keys.RECENTS] = json.encodeToString(capped)
        }
    }

    suspend fun clearRecents() {
        context.cantiquesDataStore.edit { store ->
            store[Keys.RECENTS] = "[]"
        }
    }

    suspend fun exportBackupJson(): String {
        val prefs = preferencesFlow.first()
        val favs = favoritesFlow.first()
        val recents = recentsFlow.first()
        val payload = UserDataExport(
            schemaVersion = "2.0.0",
            exportedAt = Instant.now().toString(),
            preferences = prefs,
            favorites = favs,
            recents = recents,
        )
        return json.encodeToString(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<UserDataExport> = runCatching {
        val parsed = json.decodeFromString<UserDataExport>(rawJson)
        context.cantiquesDataStore.edit { store ->
            store[Keys.PREFERENCES] = json.encodeToString(parsed.preferences)
            store[Keys.FAVORITES] = json.encodeToString(parsed.favorites)
            store[Keys.RECENTS] = json.encodeToString(parsed.recents.take(20))
        }
        parsed
    }
}
