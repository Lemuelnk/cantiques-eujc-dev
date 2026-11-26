package com.eujc.cantiques.core.data

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class I18nManager(private val context: Context) {
    private val dictionaries = ConcurrentHashMap<String, Map<String, String>>()
    private val json = Json { ignoreUnknownKeys = true }

    private fun loadDictionary(locale: String): Map<String, String> {
        dictionaries[locale]?.let { return it }
        val loaded = runCatching {
            val raw = context.assets.open("i18n/$locale.json").bufferedReader().use { it.readText() }
            val obj = json.parseToJsonElement(raw).jsonObject
            obj.mapValues { (_, v) -> v.jsonPrimitive.content }
        }.getOrElse { emptyMap() }
        dictionaries.putIfAbsent(locale, loaded)
        return dictionaries[locale] ?: loaded
    }

    fun resolveEffectiveLocale(preference: String): String {
        val supported = setOf("fr", "en", "sw", "ln", "kg")
        if (preference in supported) return preference
        val sysLang = Locale.getDefault().language.lowercase(Locale.ROOT)
        return if (sysLang in supported) sysLang else "fr"
    }

    fun t(
        key: String,
        locale: String,
        params: Map<String, Any?> = emptyMap(),
    ): String {
        val primary = loadDictionary(locale)
        val fallback = loadDictionary("fr")
        var text = primary[key] ?: fallback[key] ?: key
        if (params.isNotEmpty()) {
            for ((k, v) in params) {
                text = text.replace("{$k}", v?.toString() ?: "")
            }
        }
        return text
    }
}
