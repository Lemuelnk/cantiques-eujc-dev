package com.eujc.cantiques.core.text

import com.eujc.cantiques.core.model.CanonicalCorpus
import com.eujc.cantiques.core.model.CorpusTaxonomy
import com.eujc.cantiques.core.model.Hymn
import com.eujc.cantiques.core.model.LanguageInfo
import com.eujc.cantiques.core.model.HymnRedirect
import com.eujc.cantiques.core.model.HymnSource
import com.eujc.cantiques.core.model.HymnVersion
import com.eujc.cantiques.core.model.SearchIndexItem
import com.eujc.cantiques.core.model.SearchLanguageBadge
import com.eujc.cantiques.core.model.SearchVersionEntry
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TextUtilsTest {

    private fun makeHymn(
        id: String,
        number: String?,
        title: String,
        position: Int? = null,
        aliases: List<String> = emptyList(),
    ): Hymn {
        return Hymn(
            id = id,
            title = title,
            aliases = aliases,
            versions = listOf(
                HymnVersion(
                    id = "${id}_v1",
                    title = title,
                    language = LanguageInfo(code = "fr", label = "Français"),
                    source = HymnSource(
                        number = number?.let { JsonPrimitive(it) },
                        position = position,
                    ),
                ),
            ),
        )
    }

    @Test
    fun normalizeText_stripsAccentsAndLowercases() {
        assertEquals("a dieu soit la gloire, eternel", normalizeText("À Dieu soit la gloire, Éternel"))
        assertEquals("", normalizeText(null))
        assertEquals("176", normalizeText(176))
    }

    @Test
    fun canonicalLanguageCode_mapsLegacyAliases() {
        assertEquals("lua", canonicalLanguageCode("TSH"))
        assertEquals("ln", canonicalLanguageCode("lin"))
        assertEquals("sw", canonicalLanguageCode("SW"))
        assertEquals("unknown", canonicalLanguageCode("xyz"))
        assertEquals("Tshiluba", canonicalLanguageLabel("tsh"))
        assertEquals("Kikongo", canonicalLanguageLabel("unknown", "Kikongo"))
    }

    @Test
    fun hymnNumberSlug_handlesLigaturesAndPunctuation() {
        assertEquals("176", hymnNumberSlug("176"))
        assertEquals("12-bis", hymnNumberSlug("12-bis"))
        assertEquals("coeur-1", hymnNumberSlug("Cœur-1-"))
    }

    @Test
    fun computeAllRouteKeys_matchesComputeRouteKeyForDuplicates() {
        val hymns = listOf(
            makeHymn("h_first", "12", "Premier", position = 1),
            makeHymn("h_second", "12", "Deuxième", position = 2),
            makeHymn("h_third", "12", "Troisième", position = 3),
            makeHymn("h_nonum", null, "Sans numéro", position = 4),
        )

        val batch = computeAllRouteKeys(hymns)
        hymns.forEach { hymn ->
            assertEquals(computeRouteKey(hymn, hymns), batch[hymn.id])
        }
        assertEquals("12", batch["h_first"])
        assertEquals("12-h_second", batch["h_second"])
        assertEquals("12-h_third-2", batch["h_third"])
        assertEquals("h_nonum", batch["h_nonum"])
    }

    @Test
    fun findHymnInCorpus_resolvesIdAliasRouteKeyAndRedirect() {
        val corpus = CanonicalCorpus(
            taxonomy = CorpusTaxonomy(categoryId = "lesson-1", categoryLabel = "Leçon 1"),
            hymns = listOf(
                makeHymn("h_eden", "42", "Eden", position = 1, aliases = listOf("old_eden")),
            ),
            redirects = listOf(
                HymnRedirect(
                    fromHymnId = "merged_hymn",
                    toHymnId = "h_eden",
                    toCategoryId = "lesson-1",
                ),
            ),
        )

        assertEquals("h_eden", findHymnInCorpus(corpus, "h_eden").hymn?.id)
        assertEquals("h_eden", findHymnInCorpus(corpus, "42").hymn?.id)
        assertEquals("h_eden", findHymnInCorpus(corpus, "old_eden").hymn?.id)
        val redirectMatch = findHymnInCorpus(corpus, "merged_hymn")
        assertNull(redirectMatch.hymn)
        assertEquals("h_eden", redirectMatch.redirect?.toHymnId)
    }

    @Test
    fun buildHighlightedSegments_preservesAccentedText() {
        val segments = buildHighlightedSegments("À Éden, béni soit l’Éternel", "eden")
        assertEquals(
            listOf(
                HighlightSegment("À ", isMatch = false),
                HighlightSegment("Éden", isMatch = true),
                HighlightSegment(", béni soit l’Éternel", isMatch = false),
            ),
            segments,
        )
    }

    @Test
    fun filterSearchItems_findsMergedHymnAndRanksExactNumber() {
        val items = listOf(
            SearchIndexItem(
                id = "h_176",
                primaryCategory = "lesson-1-creation",
                categories = listOf("lesson-1-creation"),
                domain = "lessons",
                routeKey = "176",
                number = "176",
                position = 2,
                title = "Au commencement Dieu créa",
                normalizedTitle = "au commencement dieu crea · awali mu edeni",
                languages = listOf(
                    SearchLanguageBadge("fr", "Français"),
                    SearchLanguageBadge("sw", "Swahili"),
                ),
                versionCount = 2,
                versions = listOf(
                    SearchVersionEntry(
                        languageCode = "fr",
                        languageLabel = "Français",
                        title = "Au commencement Dieu créa",
                        normalizedTitle = "au commencement dieu crea",
                        number = "176",
                    ),
                    SearchVersionEntry(
                        languageCode = "sw",
                        languageLabel = "Swahili",
                        title = "Awali mu Edeni",
                        normalizedTitle = "awali mu edeni",
                        number = "176",
                        previewLine = "Mungu aliumba mbingu na dunia",
                    ),
                ),
                previewLine = "Au commencement Dieu créa les cieux",
                normalizedLyrics = "au commencement dieu crea les cieux awali mu edeni mungu aliumba",
            ),
            SearchIndexItem(
                id = "h_12",
                primaryCategory = "dimanche-louange",
                categories = listOf("dimanche-louange"),
                domain = "sunday",
                routeKey = "12",
                number = "12",
                position = 1,
                title = "Louons le Seigneur",
                normalizedTitle = "louons le seigneur",
                languages = listOf(SearchLanguageBadge("fr", "Français")),
                versionCount = 1,
                versions = listOf(
                    SearchVersionEntry(
                        languageCode = "fr",
                        languageLabel = "Français",
                        title = "Louons le Seigneur",
                        normalizedTitle = "louons le seigneur",
                        number = "12",
                    ),
                ),
                previewLine = "Chantons sa grâce éternelle",
                normalizedLyrics = "louons le seigneur chantons sa grace eternelle 176 fois",
            ),
        )

        val swMatches = filterSearchItems(items, query = "awali mu Edeni", mode = SearchMode.TITLE)
        assertEquals(1, swMatches.size)
        assertEquals("h_176", swMatches.first().id)

        val matchedVersion = resolveSearchMatchVersion(swMatches.first(), "awali mu Edeni")
        assertEquals("sw", matchedVersion?.languageCode)
        assertEquals("Awali mu Edeni", matchedVersion?.title)

        val numMatches = filterSearchItems(items, query = "176", mode = SearchMode.ALL)
        assertEquals(listOf("h_176", "h_12"), numMatches.map { it.id })

        val counts = computeSearchCounts(items, query = "176")
        assertEquals(SearchCounts(all = 2, title = 1, content = 1), counts)
    }

    @Test
    fun sortCategoryHymns_supportsSourceAlphaAndFavorites() {
        val hymns = listOf(
            makeHymn("b", "20", "Zèle du Seigneur", position = 2),
            makeHymn("a", "10", "Amour divin", position = 1),
        )

        assertEquals(listOf("a", "b"), sortCategoryHymns(hymns, CategorySortMode.SOURCE, emptySet()).map { it.id })
        assertEquals(listOf("a", "b"), sortCategoryHymns(hymns, CategorySortMode.ALPHA, emptySet()).map { it.id })
        assertEquals(listOf("b", "a"), sortCategoryHymns(hymns, CategorySortMode.FAVORITES, setOf("b")).map { it.id })
    }
}
