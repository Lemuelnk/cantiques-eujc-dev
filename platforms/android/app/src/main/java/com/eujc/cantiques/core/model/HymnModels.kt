package com.eujc.cantiques.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

fun JsonPrimitive?.asCleanString(): String? {
    if (this == null) return null
    val raw = this.content.trim()
    return if (raw.isEmpty() || raw == "null") null else raw
}

@Serializable
data class DomainDef(
    val id: String,
    val label: String,
    val description: String = "",
)

@Serializable
data class CategoryDef(
    val id: String,
    val domain: String,
    val order: Int = 0,
    val shortLabel: String = "",
    val title: String = "",
    val label: String = "",
    val status: String = "active",
    val dataFile: String? = null,
    val hymnCount: Int = 0,
    val languages: List<String> = emptyList(),
)

@Serializable
data class CatalogData(
    val schemaVersion: String = "2.0.0",
    val appName: String = "Cantiques EUJC",
    val generatedAt: String = "",
    val domains: List<DomainDef> = emptyList(),
    val categories: List<CategoryDef> = emptyList(),
)

@Serializable
data class StatsLanguageItem(
    val code: String,
    val label: String,
    val rawCodes: List<String> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class StatsData(
    val schemaVersion: String = "2.0.0",
    val generatedAt: String = "",
    val totalEntries: Int = 0,
    val uniqueHymns: Int = 0,
    val duplicateHymns: Int = 0,
    val totalVersions: Int = 0,
    val activeCategories: Int = 0,
    val plannedCategories: Int = 0,
    val activeLessons: Int = 0,
    val plannedLessons: Int = 0,
    val knownLanguagesCount: Int = 0,
    val languages: List<StatsLanguageItem> = emptyList(),
)

@Serializable
data class LanguageInfo(
    val code: String = "unknown",
    val label: String = "",
    val status: String? = null,
    val detection: String? = null,
)

@Serializable
data class ContentBlock(
    val id: String = "",
    val type: String = "verse",
    val number: JsonPrimitive? = null,
    val lines: List<String> = emptyList(),
)

@Serializable
data class HymnSource(
    val file: String? = null,
    val position: Int? = null,
    val number: JsonPrimitive? = null,
    val section: String? = null,
    val reference: String? = null,
)

@Serializable
data class HymnTaxonomy(
    val domain: String? = null,
    @SerialName("category_id") val categoryId: String? = null,
    @SerialName("category_label") val categoryLabel: String? = null,
    @SerialName("lesson_id") val lessonId: String? = null,
    @SerialName("lesson_label") val lessonLabel: String? = null,
)

@Serializable
data class AudioTrack(
    val id: String = "",
    val title: String? = null,
    val url: String = "",
    @SerialName("source_type") val sourceType: String = "hosted_audio",
    @SerialName("language_code") val languageCode: String? = null,
    @SerialName("duration_sec") val durationSec: Int? = null,
    val attribution: String? = null,
    val variant: String? = null,
    @SerialName("mime_type") val mimeType: String? = null,
    @SerialName("size_bytes") val sizeBytes: Long? = null,
    @SerialName("bitrate_kbps") val bitrateKbps: Int? = null,
    val license: String? = null,
    @SerialName("rights_verified") val rightsVerified: Boolean? = null,
)

@Serializable
data class HymnVersion(
    val id: String = "",
    val language: LanguageInfo = LanguageInfo(),
    val title: String? = null,
    val source: HymnSource? = null,
    val taxonomy: HymnTaxonomy? = null,
    val content: List<ContentBlock> = emptyList(),
    val audio: List<AudioTrack> = emptyList(),
)

@Serializable
data class HymnRedirect(
    @SerialName("from_hymn_id") val fromHymnId: String = "",
    @SerialName("from_category_id") val fromCategoryId: String? = null,
    @SerialName("to_hymn_id") val toHymnId: String = "",
    @SerialName("to_category_id") val toCategoryId: String? = null,
    val reason: String? = null,
)

@Serializable
data class Hymn(
    @SerialName("schema_version") val schemaVersion: String? = null,
    val id: String = "",
    val title: String = "",
    val status: String? = null,
    val aliases: List<String> = emptyList(),
    val versions: List<HymnVersion> = emptyList(),
    val audio: List<AudioTrack> = emptyList(),
)

@Serializable
data class CorpusTaxonomy(
    val domain: String = "",
    @SerialName("category_id") val categoryId: String = "",
    @SerialName("category_label") val categoryLabel: String = "",
    @SerialName("lesson_id") val lessonId: String? = null,
    @SerialName("lesson_label") val lessonLabel: String? = null,
)

@Serializable
data class CanonicalCorpus(
    @SerialName("schema_version") val schemaVersion: String = "1.0.0",
    @SerialName("corpus_status") val corpusStatus: String? = null,
    val taxonomy: CorpusTaxonomy = CorpusTaxonomy(),
    val hymns: List<Hymn> = emptyList(),
    val redirects: List<HymnRedirect> = emptyList(),
)

@Serializable
data class SearchLanguageBadge(
    val code: String,
    val label: String,
)

@Serializable
data class SearchVersionEntry(
    val languageCode: String = "",
    val languageLabel: String = "",
    val title: String = "",
    val normalizedTitle: String = "",
    val number: String = "",
    val previewLine: String = "",
    val hasAudio: Boolean = false,
    val audioCount: Int = 0,
)

@Serializable
data class SearchIndexItem(
    val id: String,
    val primaryCategory: String,
    val categories: List<String> = emptyList(),
    val domain: String,
    val routeKey: String,
    val number: String = "",
    val position: Int? = null,
    val title: String = "",
    val normalizedTitle: String = "",
    val languages: List<SearchLanguageBadge> = emptyList(),
    val versionCount: Int = 1,
    val versions: List<SearchVersionEntry> = emptyList(),
    val verseCount: Int = 0,
    val previewLine: String = "",
    val normalizedLyrics: String = "",
    val hasAudio: Boolean = false,
    val audioCount: Int = 0,
)

@Serializable
data class SearchIndexData(
    val schemaVersion: String = "2.0.0",
    val generatedAt: String = "",
    val totalUniqueHymns: Int = 0,
    val items: List<SearchIndexItem> = emptyList(),
)

@Serializable
data class UserPreferences(
    val theme: String = "system",
    val textScale: Float = 1f,
    val font: String = "open-sans",
    val uiFont: String = "pwa",
    val keepScreenOn: Boolean = true,
    val uiLanguage: String = "system",
)

@Serializable
data class StoredHymnRef(
    val id: String,
    val category: String,
    val ts: Long,
)

@Serializable
data class UserDataExport(
    val schemaVersion: String = "2.0.0",
    val exportedAt: String = "",
    val preferences: UserPreferences = UserPreferences(),
    val favorites: List<StoredHymnRef> = emptyList(),
    val recents: List<StoredHymnRef> = emptyList(),
)

@Serializable
data class OtaReleaseManifest(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256: String = "",
    val releaseNotes: String = "",
    val mandatory: Boolean = false,
    val publishedAt: String = "",
)
