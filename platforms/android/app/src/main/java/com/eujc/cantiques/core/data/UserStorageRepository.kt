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
import kotlinx.serialization.json.jsonObject
import java.time.Instant

private val Context.cantiquesDataStore by preferencesDataStore(name = "cantiques_eujc_store")

class UserStorageRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private fun normalizePreferences(raw: UserPreferences): UserPreferences {
        val validThemes = setOf("light", "dark", "system")
        val validFonts = setOf("system", "open-sans", "lora", "atkinson")
        val validUiFonts = setOf("pwa", "system")
        val validLocales = setOf("system", "fr", "en", "sw", "ln", "kg")
        val validScales = listOf(0.85f, 1f, 1.15f, 1.3f)
        val matchedScale = validScales.firstOrNull { kotlin.math.abs(it - raw.textScale) < 0.02f } ?: 1f
        return raw.copy(
            theme = if (raw.theme in validThemes) raw.theme else "system",
            textScale = matchedScale,
            font = if (raw.font in validFonts) raw.font else "open-sans",
            uiFont = if (raw.uiFont in validUiFonts) raw.uiFont else "pwa",
            uiLanguage = if (raw.uiLanguage in validLocales) raw.uiLanguage else "system",
        )
    }

    private object Keys {
        val PREFERENCES = stringPreferencesKey("cantiques_eujc_preferences")
        val FAVORITES = stringPreferencesKey("cantiques_eujc_favoris")
        val RECENTS = stringPreferencesKey("cantiques_eujc_recents")
    }

    val preferencesFlow: Flow<UserPreferences> = context.cantiquesDataStore.data.map { prefs ->
        prefs[Keys.PREFERENCES]?.let { raw ->
            runCatching { normalizePreferences(json.decodeFromString<UserPreferences>(raw)) }.getOrNull()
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
                runCatching { normalizePreferences(json.decodeFromString<UserPreferences>(it)) }.getOrNull()
            } ?: UserPreferences()
            store[Keys.PREFERENCES] = json.encodeToString(normalizePreferences(transform(current)))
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

    companion object {
        private const val MAX_IMPORT_BYTES = 512 * 1024
        private const val MAX_FAVORITES = 2000
        private const val MAX_RECENTS = 20
        private const val MAX_ID_LENGTH = 128
        private const val MAX_CATEGORY_LENGTH = 64
    }

    suspend fun importBackupJson(rawJson: String): Result<UserDataExport> = runCatching {
        require(rawJson.isNotBlank() && rawJson.length <= MAX_IMPORT_BYTES) {
            "Sauvegarde invalide ou trop volumineuse"
        }
        val obj = json.parseToJsonElement(rawJson).jsonObject
        require("preferences" in obj || "favorites" in obj || "recents" in obj) {
            "Sauvegarde invalide"
        }
        val parsed = json.decodeFromString<UserDataExport>(rawJson)
        require(parsed.schemaVersion.length <= 32) {
            "Version de sauvegarde invalide"
        }
        val normalizedPrefs = normalizePreferences(parsed.preferences)
        val cleanFavs = parsed.favorites
            .map { StoredHymnRef(id = it.id.trim(), category = it.category.trim(), ts = it.ts) }
            .filter { it.id.isNotBlank() && it.id.length <= MAX_ID_LENGTH && it.category.length <= MAX_CATEGORY_LENGTH }
            .distinctBy { it.id }
            .take(MAX_FAVORITES)
        val cleanRecents = parsed.recents
            .map { StoredHymnRef(id = it.id.trim(), category = it.category.trim(), ts = it.ts) }
            .filter { it.id.isNotBlank() && it.id.length <= MAX_ID_LENGTH && it.category.length <= MAX_CATEGORY_LENGTH }
            .distinctBy { it.id }
            .take(MAX_RECENTS)
        context.cantiquesDataStore.edit { store ->
            store[Keys.PREFERENCES] = json.encodeToString(normalizedPrefs)
            store[Keys.FAVORITES] = json.encodeToString(cleanFavs)
            store[Keys.RECENTS] = json.encodeToString(cleanRecents)
        }
        parsed.copy(preferences = normalizedPrefs, favorites = cleanFavs, recents = cleanRecents)
    }
}
