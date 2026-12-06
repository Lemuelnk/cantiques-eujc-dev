package com.eujc.cantiques.feature

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eujc.cantiques.CantiquesAppViewModel
import com.eujc.cantiques.core.design.AdaptiveCenteredBox
import com.eujc.cantiques.core.design.LocalCantiquesColors
import com.eujc.cantiques.core.design.rememberAdaptiveLayoutSpec
import com.eujc.cantiques.core.text.SearchMode
import com.eujc.cantiques.core.text.computeSearchCounts
import com.eujc.cantiques.core.text.filterSearchItems
import com.eujc.cantiques.core.text.normalizeText
import com.eujc.cantiques.core.text.resolveSearchMatchVersion
import com.eujc.cantiques.ui.GroupedCardItem
import com.eujc.cantiques.ui.PwaHymnCard
import com.eujc.cantiques.ui.PwaHymnRow

@Composable
fun SearchScreen(
    vm: CantiquesAppViewModel,
    initialQuery: String = "",
    onNavigateHymn: (String, String, String?) -> Unit,
) {
    val colors = LocalCantiquesColors.current
    val adaptive = rememberAdaptiveLayoutSpec()
    val catalog by vm.catalog.collectAsState()
    val searchIndex by vm.searchIndex.collectAsState()
    val favorites by vm.favorites.collectAsState()

    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var mode by rememberSaveable { mutableStateOf(SearchMode.ALL) }
    var domainFilter by rememberSaveable { mutableStateOf("") }
    var categoryFilter by rememberSaveable { mutableStateOf("") }
    var languageFilter by rememberSaveable { mutableStateOf("") }
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    var visibleLimit by rememberSaveable { mutableIntStateOf(50) }

    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank() && initialQuery != query) {
            query = initialQuery
            visibleLimit = 50
        }
    }

    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }
    val categoryMap = remember(catalog) {
        catalog?.categories?.associateBy { it.id }.orEmpty()
    }
    val activeCategories = remember(catalog, domainFilter) {
        catalog?.categories.orEmpty()
            .filter { it.status == "active" && (domainFilter.isEmpty() || it.domain == domainFilter) }
            .sortedBy { it.order }
    }

    val items = searchIndex?.items.orEmpty()
    val counts = remember(items, query, domainFilter, categoryFilter, languageFilter) {
        computeSearchCounts(
            items = items,
            query = query,
            domain = domainFilter,
            category = categoryFilter,
            language = languageFilter,
        )
    }
    val filtered = remember(items, query, mode, domainFilter, categoryFilter, languageFilter) {
        filterSearchItems(
            items = items,
            query = query,
            mode = mode,
            domain = domainFilter,
            category = categoryFilter,
            language = languageFilter,
        )
    }

    val activeCollectionFiltersCount = listOf(domainFilter, categoryFilter).count { it.isNotEmpty() }

    val searchInputField: @Composable () -> Unit = {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                visibleLimit = 50
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = {
                Text(
                    text = vm.tr("search.placeholder"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            query = ""
                            visibleLimit = 50
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = vm.tr("search.clear"))
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.bgElevated,
                unfocusedContainerColor = colors.bgElevated,
                focusedBorderColor = colors.accentPrimary,
                unfocusedBorderColor = colors.borderStrong,
            ),
        )
    }

    val segmentedModeBar: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = colors.bgElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, colors.borderSoft),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    Triple(SearchMode.ALL, vm.tr("search.modeAll"), counts.all),
                    Triple(SearchMode.TITLE, vm.tr("search.modeTitle"), counts.title),
                    Triple(SearchMode.CONTENT, vm.tr("search.modeContent"), counts.content),
                ).forEach { (m, label, count) ->
                    val active = mode == m
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .semantics { selected = active }
                            .clickable(role = Role.Tab) {
                                mode = m
                                visibleLimit = 50
                            },
                        color = if (active) colors.accentPrimary else colors.bgElevated,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = if (adaptive.isUltraCompact) 3.dp else 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$label ($count)",
                                fontSize = if (adaptive.isUltraCompact) 11.sp else 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) colors.textInverse else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }

    val languageOptions = listOf(
        "" to vm.tr("search.langAll"),
        "sw" to "Swahili",
        "lua" to "Tshiluba",
        "ln" to "Lingala",
        "fr" to "Français",
        "autres" to vm.tr("search.langOthers"),
    )

    val collectionsFilterCard: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = colors.bgElevated,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, colors.borderSoft),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = vm.tr("search.domainLabel").uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary,
                    )
                    if (domainFilter.isNotEmpty() || categoryFilter.isNotEmpty() || languageFilter.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                domainFilter = ""
                                categoryFilter = ""
                                languageFilter = ""
                                visibleLimit = 50
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(vm.tr("search.resetFilters"), fontSize = 12.sp)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val allDomainsActive = domainFilter.isEmpty()
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .semantics { selected = allDomainsActive }
                            .clickable(role = Role.Tab) {
                                domainFilter = ""
                                categoryFilter = ""
                                visibleLimit = 50
                            },
                        color = if (allDomainsActive) colors.accentPrimarySoft else colors.bgPageAlt,
                        border = BorderStroke(1.dp, if (allDomainsActive) colors.accentPrimary else colors.borderSoft),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = vm.tr("search.allDomains"),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (allDomainsActive) colors.accentPrimary else colors.textSecondary,
                            )
                        }
                    }

                    catalog?.domains.orEmpty().forEach { d ->
                        val active = domainFilter == d.id
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .semantics { selected = active }
                                .clickable(role = Role.Tab) {
                                    domainFilter = d.id
                                    categoryFilter = ""
                                    visibleLimit = 50
                                },
                            color = if (active) colors.accentPrimarySoft else colors.bgPageAlt,
                            border = BorderStroke(1.dp, if (active) colors.accentPrimary else colors.borderSoft),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = vm.tr("domains.${d.id}.label").takeIf { !it.startsWith("domains.") } ?: d.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) colors.accentPrimary else colors.textSecondary,
                                )
                            }
                        }
                    }
                }

                if (activeCategories.isNotEmpty()) {
                    Text(
                        text = vm.tr("search.categoryLabel").uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val allCatsActive = categoryFilter.isEmpty()
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .semantics { selected = allCatsActive }
                                .clickable(role = Role.Tab) {
                                    categoryFilter = ""
                                    visibleLimit = 50
                                },
                            color = if (allCatsActive) colors.accentBrassSoft else colors.bgPageAlt,
                            border = BorderStroke(1.dp, if (allCatsActive) colors.accentBrass else colors.borderSoft),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = vm.tr("search.allCategories"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (allCatsActive) colors.accentBrass else colors.textSecondary,
                                )
                            }
                        }

                        activeCategories.forEach { cat ->
                            val active = categoryFilter == cat.id
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .semantics { selected = active }
                                    .clickable(role = Role.Tab) {
                                        categoryFilter = cat.id
                                        visibleLimit = 50
                                    },
                                color = if (active) colors.accentBrassSoft else colors.bgPageAlt,
                                border = BorderStroke(1.dp, if (active) colors.accentBrass else colors.borderSoft),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = cat.label.ifBlank { cat.shortLabel },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) colors.accentBrass else colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val resultsPane: @Composable (Modifier) -> Unit = { paneMod ->
        Box(modifier = paneMod) {
            if (searchIndex == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                        color = colors.bgElevated,
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, colors.borderSoft),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = vm.tr("search.emptyTitle"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = vm.tr("search.emptyDesc"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                            Button(
                                onClick = {
                                    query = ""
                                    mode = SearchMode.ALL
                                    domainFilter = ""
                                    categoryFilter = ""
                                    languageFilter = ""
                                    visibleLimit = 50
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary),
                            ) {
                                Text(vm.tr("search.resetFilters"))
                            }
                        }
                    }
                }
            } else {
                val slice = filtered.take(visibleLimit)
                val gridResults = adaptive.twoColumnCards && !adaptive.useTwoPaneSearch ||
                    (adaptive.useTwoPaneSearch && adaptive.screenWidthDp >= 1040)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = adaptive.horizontalPadding,
                        end = adaptive.horizontalPadding,
                        top = if (adaptive.useTwoPaneSearch) 18.dp else 0.dp,
                        bottom = 24.dp,
                    ),
                    verticalArrangement = if (gridResults) Arrangement.spacedBy(10.dp) else Arrangement.Top,
                ) {
                    item(key = "count_line") {
                        val countText = if (filtered.size == 1) {
                            vm.tr("search.resultSingular", mapOf("count" to filtered.size))
                        } else {
                            vm.tr("search.resultPlural", mapOf("count" to filtered.size))
                        }
                        Text(
                            text = countText,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textTertiary,
                            modifier = Modifier
                                .padding(bottom = if (gridResults) 2.dp else 12.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }

                    if (gridResults) {
                        items(slice.chunked(2), key = { pair -> "srow_${pair.joinToString("_") { it.id }}" }) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                pair.forEach { item ->
                                    val catLabel = categoryMap[item.primaryCategory]?.shortLabel?.ifBlank { null }
                                        ?: categoryMap[item.primaryCategory]?.label
                                        ?: item.primaryCategory
                                    val langLabel = item.languages.joinToString(", ") { it.label }
                                    val matchedVer = resolveSearchMatchVersion(item, query, languageFilter)
                                    val displayTitle = matchedVer?.title?.ifBlank { null } ?: item.title
                                    val displayNumber = matchedVer?.number?.ifBlank { null } ?: item.number.ifBlank { null }
                                    val displayPreview = matchedVer?.previewLine?.ifBlank { null } ?: item.previewLine
                                    val normShown = normalizeText(displayTitle)
                                    val altTitles = item.versions
                                        .map { it.title }
                                        .filter { it.isNotBlank() && normalizeText(it) != normShown }
                                        .distinct()
                                    val subtitleText = if (altTitles.isNotEmpty()) {
                                        "Aussi : ${altTitles.joinToString(" · ")} · $catLabel · $langLabel"
                                    } else {
                                        "$catLabel · $langLabel"
                                    }
                                    PwaHymnCard(
                                        number = displayNumber,
                                        title = displayTitle,
                                        subtitle = subtitleText,
                                        modifier = Modifier.weight(1f),
                                        previewLine = displayPreview,
                                        query = query,
                                        isFavorite = favoriteIds.contains(item.id),
                                        hasAudio = item.hasAudio,
                                        onToggleFavorite = { vm.toggleFavorite(item.id, item.primaryCategory) },
                                        onClick = { onNavigateHymn(item.primaryCategory, item.routeKey, matchedVer?.languageCode) },
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        itemsIndexed(slice, key = { _, item -> item.id }) { idx, item ->
                            val catLabel = categoryMap[item.primaryCategory]?.shortLabel?.ifBlank { null }
                                ?: categoryMap[item.primaryCategory]?.label
                                ?: item.primaryCategory
                            val langLabel = item.languages.joinToString(", ") { it.label }
                            val matchedVer = resolveSearchMatchVersion(item, query, languageFilter)
                            val displayTitle = matchedVer?.title?.ifBlank { null } ?: item.title
                            val displayNumber = matchedVer?.number?.ifBlank { null } ?: item.number.ifBlank { null }
                            val displayPreview = matchedVer?.previewLine?.ifBlank { null } ?: item.previewLine
                            val normShown = normalizeText(displayTitle)
                            val altTitles = item.versions
                                .map { it.title }
                                .filter { it.isNotBlank() && normalizeText(it) != normShown }
                                .distinct()
                            val subtitleText = if (altTitles.isNotEmpty()) {
                                "Aussi : ${altTitles.joinToString(" · ")} · $catLabel · $langLabel"
                            } else {
                                "$catLabel · $langLabel"
                            }
                            GroupedCardItem(index = idx, count = slice.size) {
                                PwaHymnRow(
                                    number = displayNumber,
                                    title = displayTitle,
                                    subtitle = subtitleText,
                                    previewLine = displayPreview,
                                    query = query,
                                    isFavorite = favoriteIds.contains(item.id),
                                    hasAudio = item.hasAudio,
                                    onToggleFavorite = { vm.toggleFavorite(item.id, item.primaryCategory) },
                                    onClick = { onNavigateHymn(item.primaryCategory, item.routeKey, matchedVer?.languageCode) },
                                )
                            }
                        }
                    }

                    if (filtered.size > slice.size) {
                        item(key = "show_more") {
                            OutlinedButton(
                                onClick = { visibleLimit += 50 },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp)
                                    .heightIn(min = 48.dp),
                            ) {
                                Text(
                                    vm.tr(
                                        "search.showMore",
                                        mapOf("remaining" to (filtered.size - slice.size)),
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (adaptive.useTwoPaneSearch) {
        AdaptiveCenteredBox(
            maxWidth = 1240.dp,
            modifier = Modifier.fillMaxSize(),
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .width(332.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = adaptive.horizontalPadding, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = vm.tr("search.title"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                    )

                    searchInputField()
                    segmentedModeBar()

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = vm.tr("search.langAllFull").uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                        )
                        languageOptions.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { (code, label) ->
                                    val active = languageFilter == code
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .semantics { selected = active }
                                            .clickable(role = Role.Tab) {
                                                languageFilter = code
                                                visibleLimit = 50
                                            },
                                        color = if (active) colors.accentPrimary else colors.bgElevated,
                                        border = BorderStroke(1.dp, if (active) colors.accentPrimary else colors.borderSoft),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.CenterStart,
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (active) colors.textInverse else colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    collectionsFilterCard()
                }

                VerticalDivider(color = colors.borderSoft)

                resultsPane(Modifier.weight(1f).fillMaxHeight())
            }
        }
    } else {
        AdaptiveCenteredBox(
            maxWidth = adaptive.maxContentWidth,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = adaptive.horizontalPadding, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
            // Header row: "Rechercher" + "Recueils" toggle button (matching SearchPage.tsx)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = vm.tr("search.title"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                )

                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .semantics { selected = filtersOpen }
                        .clickable(role = Role.Button) { filtersOpen = !filtersOpen },
                    color = if (filtersOpen || activeCollectionFiltersCount > 0) {
                        colors.accentPrimarySoft
                    } else {
                        colors.bgElevated
                    },
                    border = BorderStroke(
                        1.dp,
                        if (filtersOpen || activeCollectionFiltersCount > 0) colors.accentPrimary else colors.borderSoft,
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = if (filtersOpen || activeCollectionFiltersCount > 0) {
                                colors.accentPrimary
                            } else {
                                colors.textSecondary
                            },
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = vm.tr("search.filtersButton"),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (filtersOpen || activeCollectionFiltersCount > 0) {
                                colors.accentPrimary
                            } else {
                                colors.textSecondary
                            },
                        )
                        if (activeCollectionFiltersCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(colors.accentPrimary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = activeCollectionFiltersCount.toString(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textInverse,
                                )
                            }
                        }
                    }
                }
            }

            searchInputField()
            segmentedModeBar()

            // Language chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                languageOptions.forEach { (code, label) ->
                    val active = languageFilter == code
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .semantics { selected = active }
                            .clickable(role = Role.Tab) {
                                languageFilter = code
                                visibleLimit = 50
                            },
                        color = if (active) colors.accentPrimary else colors.bgElevated,
                        border = BorderStroke(1.dp, if (active) colors.accentPrimary else colors.borderSoft),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.textInverse else colors.textSecondary,
                            )
                        }
                    }
                }
            }

            // Collapsible Recueils & Catégories Drawer
            AnimatedVisibility(visible = filtersOpen) {
                collectionsFilterCard()
            }
        }

        resultsPane(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}
