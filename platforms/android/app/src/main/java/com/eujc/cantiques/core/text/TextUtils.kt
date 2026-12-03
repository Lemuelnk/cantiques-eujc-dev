package com.eujc.cantiques.core.text

import com.eujc.cantiques.core.model.CanonicalCorpus
import com.eujc.cantiques.core.model.Hymn
import com.eujc.cantiques.core.model.HymnRedirect
import com.eujc.cantiques.core.model.HymnVersion
import com.eujc.cantiques.core.model.SearchIndexItem
import com.eujc.cantiques.core.model.asCleanString
import java.text.Normalizer
import java.util.Locale

private val COMBINING_MARKS_REGEX = Regex("[\\u0300-\\u036f]")
private val DIGITS_ONLY_REGEX = Regex("^\\d+$")

enum class SearchMode {
    ALL,
    TITLE,
    CONTENT,
}

enum class CategorySortMode {
    SOURCE,
    ALPHA,
    FAVORITES,
}

data class SearchCounts(
    val all: Int,
    val title: Int,
    val content: Int,
)

data class HighlightSegment(
    val text: String,
    val isMatch: Boolean,
)

data class HymnLookupResult(
    val hymn: Hymn? = null,
    val redirect: HymnRedirect? = null,
)

fun normalizeText(value: Any?): String {
    val str = value?.toString() ?: return ""
    val nfd = Normalizer.normalize(str, Normalizer.Form.NFD)
    return COMBINING_MARKS_REGEX.replace(nfd, "").lowercase(Locale.ROOT)
}

fun canonicalLanguageCode(rawCode: String?): String {
    return when (rawCode?.lowercase(Locale.ROOT)?.trim() ?: "unknown") {
        "fr" -> "fr"
        "sw" -> "sw"
        "tsh", "lua" -> "lua"
        "lin", "ln" -> "ln"
        "autres" -> "autres"
        else -> "unknown"
    }
}

fun canonicalLanguageLabel(rawCode: String?, fallback: String? = null): String {
    return when (canonicalLanguageCode(rawCode)) {
        "fr" -> "Français"
        "sw" -> "Swahili"
        "lua" -> "Tshiluba"
        "ln" -> "Lingala"
        "autres" -> "Autres langues"
        else -> fallback?.takeIf { it.isNotBlank() } ?: "Langue indéterminée"
    }
}

fun hymnNumberSlug(number: String?): String {
    val s = number?.lowercase(Locale.ROOT) ?: return ""
    val out = StringBuilder()
    for (ch in s) {
        when {
            ch == '\u0153' -> out.append("oe")
            ch in 'a'..'z' || ch in '0'..'9' || ch == '_' -> out.append(ch)
            ch == '-' && out.isNotEmpty() && out.last() != '-' -> out.append('-')
        }
    }
    if (out.isNotEmpty() && out.last() == '-') {
        out.deleteCharAt(out.length - 1)
    }
    return out.toString()
}

fun computeRouteKey(hymn: Hymn, hymns: List<Hymn>): String {
    val num = hymn.versions.firstOrNull()?.source?.number.asCleanString() ?: return hymn.id
    val base = hymnNumberSlug(num)
    if (base.isEmpty()) return hymn.id

    val sameNumber = hymns.filter {
        hymnNumberSlug(it.versions.firstOrNull()?.source?.number.asCleanString()) == base
    }
    val index = sameNumber.indexOfFirst { it === hymn || it.id == hymn.id }
    if (index <= 0) return base

    val ident = hymnNumberSlug(hymn.id).ifEmpty { "doublon" }
    return if (index > 1) "$base-$ident-$index" else "$base-$ident"
}

fun computeAllRouteKeys(hymns: List<Hymn>): Map<String, String> {
    if (hymns.isEmpty()) return emptyMap()
    val result = HashMap<String, String>(hymns.size)
    val slugCounts = HashMap<String, Int>()
    for (hymn in hymns) {
        val num = hymn.versions.firstOrNull()?.source?.number.asCleanString()
        val base = if (num != null) hymnNumberSlug(num) else ""
        if (base.isEmpty()) {
            result[hymn.id] = hymn.id
            continue
        }
        val idx = slugCounts[base] ?: 0
        slugCounts[base] = idx + 1
        result[hymn.id] = if (idx == 0) {
            base
        } else {
            val ident = hymnNumberSlug(hymn.id).ifEmpty { "doublon" }
            if (idx > 1) "$base-$ident-$idx" else "$base-$ident"
        }
    }
    return result
}

fun findHymnInCorpus(corpus: CanonicalCorpus, routeKey: String): HymnLookupResult {
    val byId = corpus.hymns.firstOrNull { it.id == routeKey }
    if (byId != null) return HymnLookupResult(hymn = byId)

    val byAlias = corpus.hymns.firstOrNull { it.aliases.contains(routeKey) }
    if (byAlias != null) return HymnLookupResult(hymn = byAlias)

    val byRouteKey = corpus.hymns.firstOrNull { computeRouteKey(it, corpus.hymns) == routeKey }
    if (byRouteKey != null) return HymnLookupResult(hymn = byRouteKey)

    val redirect = corpus.redirects.firstOrNull { it.fromHymnId == routeKey }
    if (redirect != null) return HymnLookupResult(redirect = redirect)

    return HymnLookupResult()
}

fun buildHighlightedSegments(source: String, rawQuery: String): List<HighlightSegment> {
    val query = normalizeText(rawQuery).trim()
    if (source.isEmpty() || query.isEmpty()) {
        return listOf(HighlightSegment(source, isMatch = false))
    }

    val normStr = StringBuilder()
    val normToOrigStart = ArrayList<Int>(source.length)
    val normToOrigEnd = ArrayList<Int>(source.length)

    var i = 0
    while (i < source.length) {
        val cp = source.codePointAt(i)
        val charLen = Character.charCount(cp)
        val piece = source.substring(i, i + charLen)
        val stripped = normalizeText(piece)
        for (ch in stripped) {
            normStr.append(ch)
            normToOrigStart.add(i)
            normToOrigEnd.add(i + charLen)
        }
        i += charLen
    }

    val norm = normStr.toString()
    val ranges = ArrayList<IntRange>()
    var fromIndex = 0
    while (fromIndex < norm.length) {
        val found = norm.indexOf(query, fromIndex)
        if (found == -1) break
        val start = normToOrigStart[found]
        val end = normToOrigEnd[found + query.length - 1]
        val last = ranges.lastOrNull()
        if (last != null && start <= last.last + 1) {
            ranges[ranges.lastIndex] = last.first until maxOf(last.last + 1, end)
        } else {
            ranges.add(start until end)
        }
        fromIndex = found + query.length
    }

    if (ranges.isEmpty()) return listOf(HighlightSegment(source, isMatch = false))

    val segments = ArrayList<HighlightSegment>()
    var cursor = 0
    for (range in ranges) {
        if (range.first > cursor) {
            segments.add(HighlightSegment(source.substring(cursor, range.first), isMatch = false))
        }
        segments.add(HighlightSegment(source.substring(range.first, range.last + 1), isMatch = true))
        cursor = range.last + 1
    }
    if (cursor < source.length) {
        segments.add(HighlightSegment(source.substring(cursor), isMatch = false))
    }
    return segments
}

private fun matchesFacetFilters(
    item: SearchIndexItem,
    domain: String,
    category: String,
    language: String,
): Boolean {
    if (domain.isNotEmpty() && item.domain != domain) return false
    if (category.isNotEmpty() && !item.categories.contains(category)) return false
    if (language.isNotEmpty() && item.languages.none { it.code == language }) return false
    return true
}

private fun itemMatchesTitle(
    item: SearchIndexItem,
    normQuery: String,
    rawTrimmed: String,
    isNumeric: Boolean,
): Boolean {
    if (item.normalizedTitle.contains(normQuery)) return true
    if (isNumeric && item.number.startsWith(rawTrimmed)) return true
    return item.versions.any { v ->
        v.normalizedTitle.contains(normQuery) || (isNumeric && v.number.startsWith(rawTrimmed))
    }
}

private fun titleMatchRank(item: SearchIndexItem, normQuery: String): Int {
    if (item.normalizedTitle.startsWith(normQuery) ||
        item.versions.any { it.normalizedTitle.startsWith(normQuery) }
    ) {
        return 2
    }
    if (item.normalizedTitle.contains(normQuery) ||
        item.versions.any { it.normalizedTitle.contains(normQuery) }
    ) {
        return 1
    }
    return 0
}

fun resolveSearchMatchVersion(
    item: SearchIndexItem,
    query: String,
    language: String = "",
): com.eujc.cantiques.core.model.SearchVersionEntry? {
    val versions = item.versions
    if (versions.isEmpty()) return null
    if (language.isNotEmpty()) {
        versions.firstOrNull { it.languageCode == language }?.let { return it }
    }
    val rawTrimmed = query.trim()
    val normQ = normalizeText(rawTrimmed)
    if (normQ.isEmpty()) return null
    val isNumeric = DIGITS_ONLY_REGEX.matches(rawTrimmed)
    val primaryMatches = normalizeText(item.title).contains(normQ) ||
        (isNumeric && item.number.startsWith(rawTrimmed))
    if (primaryMatches) return null
    return versions.firstOrNull { v ->
        v.normalizedTitle.contains(normQ) || (isNumeric && v.number.startsWith(rawTrimmed))
    }
}

private fun matchesQueryByMode(
    item: SearchIndexItem,
    normQuery: String,
    rawTrimmed: String,
    isNumeric: Boolean,
    mode: SearchMode,
): Boolean {
    if (normQuery.isEmpty()) return true
    val titleMatch = itemMatchesTitle(item, normQuery, rawTrimmed, isNumeric)
    val contentMatch = item.normalizedLyrics.contains(normQuery)
    return when (mode) {
        SearchMode.TITLE -> titleMatch
        SearchMode.CONTENT -> contentMatch
        SearchMode.ALL -> titleMatch || contentMatch
    }
}

fun filterSearchItems(
    items: List<SearchIndexItem>,
    query: String,
    mode: SearchMode,
    domain: String = "",
    category: String = "",
    language: String = "",
): List<SearchIndexItem> {
    val rawTrimmed = query.trim()
    val normQuery = normalizeText(rawTrimmed)
    val isNumeric = DIGITS_ONLY_REGEX.matches(rawTrimmed)

    val matched = items.filter { item ->
        matchesFacetFilters(item, domain, category, language) &&
            matchesQueryByMode(item, normQuery, rawTrimmed, isNumeric, mode)
    }

    if (normQuery.isEmpty()) return matched

    return matched.sortedWith { a, b ->
        val aExactNum = if (isNumeric && (a.number == rawTrimmed || a.versions.any { it.number == rawTrimmed })) 3 else 0
        val bExactNum = if (isNumeric && (b.number == rawTrimmed || b.versions.any { it.number == rawTrimmed })) 3 else 0
        if (aExactNum != bExactNum) return@sortedWith bExactNum - aExactNum

        val aTitleRank = titleMatchRank(a, normQuery)
        val bTitleRank = titleMatchRank(b, normQuery)
        if (aTitleRank != bTitleRank) return@sortedWith bTitleRank - aTitleRank

        (a.position ?: 9999) - (b.position ?: 9999)
    }
}

fun computeSearchCounts(
    items: List<SearchIndexItem>,
    query: String,
    domain: String = "",
    category: String = "",
    language: String = "",
): SearchCounts {
    val rawTrimmed = query.trim()
    val normQuery = normalizeText(rawTrimmed)
    val isNumeric = DIGITS_ONLY_REGEX.matches(rawTrimmed)

    var all = 0
    var title = 0
    var content = 0

    for (item in items) {
        if (!matchesFacetFilters(item, domain, category, language)) continue
        if (normQuery.isEmpty()) {
            all++
            title++
            content++
            continue
        }
        val titleMatch = itemMatchesTitle(item, normQuery, rawTrimmed, isNumeric)
        val contentMatch = item.normalizedLyrics.contains(normQuery)
        if (titleMatch) title++
        if (contentMatch) content++
        if (titleMatch || contentMatch) all++
    }
    return SearchCounts(all = all, title = title, content = content)
}

fun sortCategoryHymns(
    hymns: List<Hymn>,
    sortBy: CategorySortMode,
    favoriteIds: Set<String>,
): List<Hymn> {
    return when (sortBy) {
        CategorySortMode.ALPHA -> hymns.sortedBy {
            normalizeText(it.versions.firstOrNull()?.title ?: it.title)
        }
        CategorySortMode.FAVORITES -> hymns.sortedWith(
            compareByDescending<Hymn> { favoriteIds.contains(it.id) }
                .thenBy { it.versions.firstOrNull()?.source?.position ?: 9999 },
        )
        CategorySortMode.SOURCE -> hymns.sortedBy {
            it.versions.firstOrNull()?.source?.position ?: 9999
        }
    }
}

fun formatHymnPlainText(
    hymn: Hymn,
    version: HymnVersion,
    categoryLabel: String,
    canonicalUrl: String,
): String {
    val num = version.source?.number.asCleanString()
    val title = (version.title ?: hymn.title).trim()
    val languageLabel = canonicalLanguageLabel(version.language.code, version.language.label)

    val lines = ArrayList<String>()
    if (!num.isNullOrEmpty()) {
        lines.add("N° $num")
    }
    lines.add(title)
    lines.add("$languageLabel · $categoryLabel")
    lines.add("")

    var verseCounter = 0
    for (block in version.content) {
        val blockLines = block.lines.map { it.trim() }.filter { it.isNotEmpty() }
        if (blockLines.isEmpty()) continue

        when (block.type) {
            "refrain" -> {
                lines.add("REFRAIN")
                lines.addAll(blockLines)
                lines.add("")
            }
            "comment" -> {
                lines.add("NOTE")
                lines.addAll(blockLines)
                lines.add("")
            }
            else -> {
                verseCounter++
                val labelNum = block.number.asCleanString() ?: verseCounter.toString()
                lines.add("$labelNum.  ${blockLines.first()}")
                for (extra in blockLines.drop(1)) {
                    lines.add("    $extra")
                }
                lines.add("")
            }
        }
    }

    lines.add("Cantiques EUJC")
    lines.add(canonicalUrl)
    return lines.joinToString("\n").trim()
}

fun getShareFilename(
    hymn: Hymn,
    version: HymnVersion,
    formatId: String,
    themeId: String,
): String {
    val rawNum = version.source?.number.asCleanString() ?: hymn.id.take(8)
    val numSlug = hymnNumberSlug(rawNum).ifEmpty { "cantique" }
    val formatSlug = formatId.replace(':', 'x')
    return "cantiques-eujc-$numSlug-$formatSlug-$themeId.png"
}
