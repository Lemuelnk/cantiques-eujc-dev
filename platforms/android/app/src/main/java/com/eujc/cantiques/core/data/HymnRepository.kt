package com.eujc.cantiques.core.data

import android.content.Context
import com.eujc.cantiques.core.model.CanonicalCorpus
import com.eujc.cantiques.core.model.CatalogData
import com.eujc.cantiques.core.model.CategoryDef
import com.eujc.cantiques.core.model.SearchIndexData
import com.eujc.cantiques.core.model.StatsData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

class HymnRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val mutex = Mutex()
    private var catalogCache: CatalogData? = null
    private var statsCache: StatsData? = null
    private var searchIndexCache: SearchIndexData? = null
    private val corpusCache = ConcurrentHashMap<String, CanonicalCorpus>()

    suspend fun loadCatalog(): CatalogData = mutex.withLock {
        catalogCache?.let { return it }
        val loaded = withContext(Dispatchers.IO) {
            val raw = context.assets.open("data/catalog.json").bufferedReader().use { it.readText() }
            json.decodeFromString<CatalogData>(raw)
        }
        catalogCache = loaded
        loaded
    }

    suspend fun loadStats(): StatsData = mutex.withLock {
        statsCache?.let { return it }
        val loaded = withContext(Dispatchers.IO) {
            val raw = context.assets.open("data/stats.json").bufferedReader().use { it.readText() }
            json.decodeFromString<StatsData>(raw)
        }
        statsCache = loaded
        loaded
    }

    suspend fun loadSearchIndex(): SearchIndexData = mutex.withLock {
        searchIndexCache?.let { return it }
        val loaded = withContext(Dispatchers.IO) {
            val raw = context.assets.open("data/search-index.json").bufferedReader().use { it.readText() }
            json.decodeFromString<SearchIndexData>(raw)
        }
        searchIndexCache = loaded
        loaded
    }

    suspend fun loadCorpusByCategory(categoryId: String): CanonicalCorpus? {
        corpusCache[categoryId]?.let { return it }
        val catalog = loadCatalog()
        val cat: CategoryDef = catalog.categories.firstOrNull { it.id == categoryId } ?: return null
        val dataFile = cat.dataFile ?: return null
        if (cat.status != "active") return null

        val loaded = withContext(Dispatchers.IO) {
            val raw = context.assets.open("data/$dataFile").bufferedReader().use { it.readText() }
            json.decodeFromString<CanonicalCorpus>(raw)
        }
        corpusCache.putIfAbsent(categoryId, loaded)
        return corpusCache[categoryId] ?: loaded
    }
}
