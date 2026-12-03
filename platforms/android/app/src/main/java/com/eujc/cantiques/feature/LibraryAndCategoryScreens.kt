package com.eujc.cantiques.feature

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eujc.cantiques.CantiquesAppViewModel
import com.eujc.cantiques.core.design.AdaptiveCenteredBox
import com.eujc.cantiques.core.design.LocalCantiquesColors
import com.eujc.cantiques.core.design.rememberAdaptiveLayoutSpec
import com.eujc.cantiques.core.model.CanonicalCorpus
import com.eujc.cantiques.core.model.asCleanString
import com.eujc.cantiques.core.text.CategorySortMode
import com.eujc.cantiques.core.text.canonicalLanguageCode
import com.eujc.cantiques.core.text.canonicalLanguageLabel
import com.eujc.cantiques.core.text.computeAllRouteKeys
import com.eujc.cantiques.core.text.normalizeText
import com.eujc.cantiques.core.text.sortCategoryHymns
import com.eujc.cantiques.ui.GroupedCardItem
import com.eujc.cantiques.ui.PwaHymnCard
import com.eujc.cantiques.ui.PwaHymnRow
import com.eujc.cantiques.ui.PwaSubScreenHeader
import com.eujc.cantiques.ui.isPlayableAudioTrack

@Composable
fun LibraryScreen(
    vm: CantiquesAppViewModel,
    initialDomain: String? = null,
    onNavigateCategory: (String) -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalCantiquesColors.current
    val adaptive = rememberAdaptiveLayoutSpec()
    val catalog by vm.catalog.collectAsState()

    var activeDomain by rememberSaveable(initialDomain) {
        mutableStateOf(initialDomain?.takeIf { it.isNotBlank() } ?: "lessons")
    }
    var filterQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(initialDomain) {
        if (!initialDomain.isNullOrBlank()) activeDomain = initialDomain
    }

    val domains = catalog?.domains.orEmpty()
    val allCategories = catalog?.categories.orEmpty()
    val normFilter = remember(filterQuery) { normalizeText(filterQuery).trim() }

    val domainCounts = remember(allCategories) {
        allCategories.filter { it.status == "active" }.groupingBy { it.domain }.eachCount()
    }
    val activeCategoriesCount = remember(allCategories) {
        allCategories.count { it.status == "active" }
    }

    val currentDomainMeta = remember(domains, activeDomain) {
        domains.firstOrNull { it.id == activeDomain }
    }

    val filteredCategories = remember(allCategories, activeDomain, normFilter) {
        allCategories
            .filter { cat ->
                (activeDomain.isEmpty() || cat.domain == activeDomain) &&
                    (normFilter.isEmpty() ||
                        normalizeText(cat.label).contains(normFilter) ||
                        normalizeText(cat.shortLabel).contains(normFilter) ||
                        normalizeText(cat.title).contains(normFilter))
            }
            .sortedWith(compareBy<com.eujc.cantiques.core.model.CategoryDef> { it.status != "active" }.thenBy { it.order })
    }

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
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = vm.tr("library.title"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                )
                val sub = if (activeDomain.isNotEmpty() && currentDomainMeta != null) {
                    vm.tr("domains.${activeDomain}.description").takeIf { !it.startsWith("domains.") }
                        ?: currentDomainMeta.description
                } else {
                    vm.tr("library.subtitleFallback")
                }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            val domainTabsRow: @Composable (Modifier) -> Unit = { tabsMod ->
                Row(
                    modifier = tabsMod.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    domains.forEach { d ->
                        val active = activeDomain == d.id
                        val domLabel = vm.tr("domains.${d.id}.label").takeIf { !it.startsWith("domains.") } ?: d.label
                        val cnt = domainCounts[d.id] ?: 0
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { activeDomain = d.id },
                            color = if (active) colors.accentPrimary else colors.bgElevated,
                            border = BorderStroke(1.dp, if (active) colors.accentPrimary else colors.borderSoft),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "$domLabel ($cnt)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) colors.textInverse else colors.textSecondary,
                                )
                            }
                        }
                    }

                    val allActive = activeDomain.isEmpty()
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { activeDomain = "" },
                        color = if (allActive) colors.accentPrimary else colors.bgElevated,
                        border = BorderStroke(1.dp, if (allActive) colors.accentPrimary else colors.borderSoft),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${vm.tr("search.modeAll")} ($activeCategoriesCount)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (allActive) colors.textInverse else colors.textSecondary,
                            )
                        }
                    }
                }
            }

            val filterField: @Composable (Modifier) -> Unit = { fieldMod ->
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    modifier = fieldMod,
                    singleLine = true,
                    placeholder = {
                        Text(
                            vm.tr("library.filterPlaceholder"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filterQuery.isNotEmpty()) {
                            IconButton(onClick = { filterQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = null)
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.bgElevated,
                        unfocusedContainerColor = colors.bgElevated,
                        focusedBorderColor = colors.accentPrimary,
                        unfocusedBorderColor = colors.borderStrong,
                    ),
                )
            }

            if (adaptive.screenWidthDp >= 840) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    domainTabsRow(Modifier.weight(1f))
                    filterField(Modifier.widthIn(min = 240.dp, max = 320.dp))
                }
            } else {
                domainTabsRow(Modifier.fillMaxWidth())
                filterField(Modifier.fillMaxWidth())
            }
        }

        if (catalog == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (filteredCategories.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Surface(
                    color = colors.bgElevated,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, colors.borderSoft),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (normFilter.isNotEmpty()) vm.tr("library.emptyFilter") else vm.tr("library.emptyDomain"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                        OutlinedButton(onClick = {
                            filterQuery = ""
                            activeDomain = ""
                        }) {
                            Text(vm.tr("library.showAll"))
                        }
                    }
                }
            }
        } else {
            val cols = adaptive.gridColumns
            val catRows = filteredCategories.chunked(cols)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = adaptive.horizontalPadding, end = adaptive.horizontalPadding, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(catRows, key = { row -> "catrow_${row.joinToString("_") { it.id }}" }) { rowCats ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowCats.forEach { cat ->
                            val isActive = cat.status == "active"
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .alpha(if (isActive) 1f else 0.65f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable(enabled = isActive) { onNavigateCategory(cat.id) },
                                color = if (isActive) colors.bgElevated else colors.bgPageAlt,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, colors.borderSoft),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            if (cat.shortLabel.isNotBlank()) {
                                                Text(
                                                    text = cat.shortLabel.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isActive) colors.accentPrimary else colors.textTertiary,
                                                )
                                            }
                                            Text(
                                                text = cat.title.ifBlank { cat.label },
                                                style = MaterialTheme.typography.titleLarge,
                                                color = colors.textPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }

                                        if (!isActive) {
                                            Surface(
                                                color = colors.bgElevated,
                                                shape = RoundedCornerShape(999.dp),
                                                border = BorderStroke(1.dp, colors.borderSoft),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Lock,
                                                        contentDescription = null,
                                                        tint = colors.textTertiary,
                                                        modifier = Modifier.size(12.dp),
                                                    )
                                                    Text(
                                                        text = vm.tr("library.comingSoon"),
                                                        fontSize = 11.sp,
                                                        color = colors.textTertiary,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        val countLabel = if (isActive) {
                                            if (cat.hymnCount == 1) {
                                                vm.tr("library.hymnSingular", mapOf("count" to cat.hymnCount))
                                            } else {
                                                vm.tr("library.hymnPlural", mapOf("count" to cat.hymnCount))
                                            }
                                        } else {
                                            vm.tr("library.comingSoon")
                                        }
                                        val langs = cat.languages.joinToString(", ") { canonicalLanguageLabel(it) }
                                        Text(
                                            text = if (langs.isNotBlank()) "$countLabel · $langs" else countLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (isActive) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                                contentDescription = null,
                                                tint = colors.accentPrimary,
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        repeat(cols - rowCats.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                item(key = "library_report_cta") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        color = colors.bgPageAlt,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, colors.borderSoft),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = vm.tr("library.reportPrompt"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                            OutlinedButton(
                                shape = RoundedCornerShape(12.dp),
                                onClick = {
                                    val scope = when (activeDomain) {
                                        "lessons" -> "liste-lessons"
                                        "sunday" -> "liste-dimanche"
                                        "prayer" -> "liste-priere"
                                        "a-classer" -> "liste-autres"
                                        else -> "global"
                                    }
                                    vm.openReportCustomTab(context, scope = scope)
                                },
                            ) {
                                Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(vm.tr("library.reportAction"))
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
fun CategoryScreen(
    vm: CantiquesAppViewModel,
    categoryId: String,
    onBack: () -> Unit,
    onNavigateHymn: (String, String, String?) -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalCantiquesColors.current
    val adaptive = rememberAdaptiveLayoutSpec()
    val catalog by vm.catalog.collectAsState()
    val favorites by vm.favorites.collectAsState()

    var corpus by remember(categoryId) { mutableStateOf<CanonicalCorpus?>(null) }
    var loading by remember(categoryId) { mutableStateOf(true) }
    var filterQuery by rememberSaveable(categoryId) { mutableStateOf("") }
    var sortBy by rememberSaveable(categoryId) { mutableStateOf(CategorySortMode.SOURCE) }

    LaunchedEffect(categoryId) {
        loading = true
        corpus = vm.loadCorpus(categoryId)
        loading = false
    }

    val categoryDef = remember(catalog, categoryId) {
        catalog?.categories?.firstOrNull { it.id == categoryId }
    }
    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }

    val allHymns = corpus?.hymns.orEmpty()
    val routeKeyById = remember(allHymns) { computeAllRouteKeys(allHymns) }
    val sortedAndFiltered = remember(allHymns, sortBy, filterQuery, favoriteIds) {
        val sorted = sortCategoryHymns(allHymns, sortBy, favoriteIds)
        val normQ = normalizeText(filterQuery).trim()
        if (normQ.isEmpty()) sorted
        else sorted.filter { hymn ->
            if (normalizeText(hymn.title).contains(normQ)) return@filter true
            hymn.versions.any { v ->
                val vTitle = v.title.orEmpty()
                val vNum = v.source?.number.asCleanString().orEmpty()
                normalizeText(vTitle).contains(normQ) ||
                    vNum.contains(normQ) ||
                    v.content.any { blk -> blk.lines.any { line -> normalizeText(line).contains(normQ) } }
            }
        }
    }

    val displayTitle = categoryDef?.title?.ifBlank { categoryDef.label }
        ?: categoryDef?.label
        ?: corpus?.taxonomy?.categoryLabel
        ?: vm.tr("category.fallbackLabel")
    val eyebrow = categoryDef?.shortLabel?.takeIf { it.isNotBlank() && it != displayTitle }
    val langsSummary = categoryDef?.languages.orEmpty()
        .joinToString(", ") { canonicalLanguageLabel(it) }
    val countSummary = if (allHymns.isNotEmpty()) {
        val base = if (sortedAndFiltered.size == allHymns.size) {
            if (allHymns.size == 1) {
                vm.tr("library.hymnSingular", mapOf("count" to allHymns.size))
            } else {
                vm.tr("library.hymnPlural", mapOf("count" to allHymns.size))
            }
        } else {
            vm.tr(
                "category.filteredOf",
                mapOf("filtered" to sortedAndFiltered.size, "total" to allHymns.size),
            )
        }
        if (langsSummary.isNotBlank()) "$base · $langsSummary" else base
    } else null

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
            PwaSubScreenHeader(
                title = displayTitle,
                eyebrow = eyebrow,
                subtitle = countSummary,
                onBack = onBack,
                backContentDescription = vm.tr("category.backToLibrary"),
                trailing = {
                    Surface(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                vm.openReportCustomTab(
                                    context = context,
                                    scope = "liste-cantiques",
                                    categoryId = categoryId,
                                )
                            },
                        color = colors.bgElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.borderSoft),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Flag,
                                contentDescription = vm.tr("category.reportAction"),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
            )

            val catFilterInput: @Composable (Modifier) -> Unit = { mod ->
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    modifier = mod,
                    singleLine = true,
                    placeholder = {
                        Text(
                            vm.tr("category.filterPlaceholder"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filterQuery.isNotEmpty()) {
                            IconButton(onClick = { filterQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = null)
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.bgElevated,
                        unfocusedContainerColor = colors.bgElevated,
                        focusedBorderColor = colors.accentPrimary,
                        unfocusedBorderColor = colors.borderStrong,
                    ),
                )
            }

            val catSortChips: @Composable (Modifier) -> Unit = { mod ->
                Row(
                    modifier = mod.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        CategorySortMode.SOURCE to vm.tr("category.sortSource"),
                        CategorySortMode.ALPHA to vm.tr("category.sortAlpha"),
                        CategorySortMode.FAVORITES to vm.tr("category.sortFavorites"),
                    ).forEach { (mode, label) ->
                        val active = sortBy == mode
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { sortBy = mode },
                            color = if (active) colors.accentPrimarySoft else colors.bgElevated,
                            border = BorderStroke(1.dp, if (active) colors.accentPrimary else colors.borderSoft),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) colors.accentPrimary else colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }

            if (adaptive.screenWidthDp >= 840) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    catFilterInput(Modifier.weight(1f))
                    catSortChips(Modifier)
                }
            } else {
                catFilterInput(Modifier.fillMaxWidth())
                catSortChips(Modifier.fillMaxWidth())
            }
        }

        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (sortedAndFiltered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = vm.tr("category.emptyFilter"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = adaptive.horizontalPadding, end = adaptive.horizontalPadding, bottom = 24.dp),
                verticalArrangement = if (adaptive.twoColumnCards) Arrangement.spacedBy(10.dp) else Arrangement.Top,
            ) {
                if (adaptive.twoColumnCards) {
                    items(sortedAndFiltered.chunked(2), key = { pair -> "crow_${pair.joinToString("_") { it.id }}" }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { hymn ->
                                val v0 = hymn.versions.firstOrNull()
                                val normFilterQ = normalizeText(filterQuery).trim()
                                val primaryTitle = v0?.title ?: hymn.title
                                val primaryMatches = normFilterQ.isNotEmpty() && (
                                    normalizeText(primaryTitle).contains(normFilterQ) ||
                                        v0?.source?.number.asCleanString().orEmpty().contains(normFilterQ)
                                    )
                                val matchedVer = if (normFilterQ.isNotEmpty() && !primaryMatches) {
                                    hymn.versions.firstOrNull { v ->
                                        normalizeText(v.title.orEmpty()).contains(normFilterQ) ||
                                            v.source?.number.asCleanString().orEmpty().contains(normFilterQ) ||
                                            v.content.any { blk -> blk.lines.any { line -> normalizeText(line).contains(normFilterQ) } }
                                    }
                                } else {
                                    null
                                }
                                val activeVer = matchedVer ?: v0
                                val num = activeVer?.source?.number.asCleanString()
                                val title = activeVer?.title?.ifBlank { null } ?: hymn.title
                                val normShown = normalizeText(title)
                                val altTitles = hymn.versions
                                    .mapNotNull { it.title?.trim() }
                                    .filter { it.isNotEmpty() && normalizeText(it) != normShown }
                                    .distinct()
                                val langs = hymn.versions.joinToString(", ") {
                                    canonicalLanguageLabel(it.language.code, it.language.label)
                                }
                                val preview = activeVer?.content?.firstOrNull()?.lines?.firstOrNull()
                                val routeKey = routeKeyById[hymn.id] ?: hymn.id
                                val baseSub = if (hymn.versions.size > 1) {
                                    "$langs · ${vm.tr("category.versionsCount", mapOf("count" to hymn.versions.size))}"
                                } else {
                                    langs
                                }
                                val subtitleText = if (altTitles.isNotEmpty()) {
                                    "Aussi : ${altTitles.joinToString(" · ")} · $baseSub"
                                } else {
                                    baseSub
                                }
                                val targetLang = matchedVer?.language?.code?.let(::canonicalLanguageCode)
                                val hymnHasAudio = hymn.audio.any(::isPlayableAudioTrack) ||
                                    hymn.versions.any { v -> v.audio.any(::isPlayableAudioTrack) }

                                PwaHymnCard(
                                    number = num,
                                    title = title,
                                    subtitle = subtitleText,
                                    modifier = Modifier.weight(1f),
                                    previewLine = preview,
                                    query = filterQuery,
                                    showNumberBadge = true,
                                    isFavorite = favoriteIds.contains(hymn.id),
                                    hasAudio = hymnHasAudio,
                                    onToggleFavorite = { vm.toggleFavorite(hymn.id, categoryId) },
                                    onClick = { onNavigateHymn(categoryId, routeKey, targetLang) },
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    itemsIndexed(sortedAndFiltered, key = { _, h -> h.id }) { idx, hymn ->
                        val v0 = hymn.versions.firstOrNull()
                        val normFilterQ = normalizeText(filterQuery).trim()
                        val primaryTitle = v0?.title ?: hymn.title
                        val primaryMatches = normFilterQ.isNotEmpty() && (
                            normalizeText(primaryTitle).contains(normFilterQ) ||
                                v0?.source?.number.asCleanString().orEmpty().contains(normFilterQ)
                            )
                        val matchedVer = if (normFilterQ.isNotEmpty() && !primaryMatches) {
                            hymn.versions.firstOrNull { v ->
                                normalizeText(v.title.orEmpty()).contains(normFilterQ) ||
                                    v.source?.number.asCleanString().orEmpty().contains(normFilterQ) ||
                                    v.content.any { blk -> blk.lines.any { line -> normalizeText(line).contains(normFilterQ) } }
                            }
                        } else {
                            null
                        }
                        val activeVer = matchedVer ?: v0
                        val num = activeVer?.source?.number.asCleanString()
                        val title = activeVer?.title?.ifBlank { null } ?: hymn.title
                        val normShown = normalizeText(title)
                        val altTitles = hymn.versions
                            .mapNotNull { it.title?.trim() }
                            .filter { it.isNotEmpty() && normalizeText(it) != normShown }
                            .distinct()
                        val langs = hymn.versions.joinToString(", ") {
                            canonicalLanguageLabel(it.language.code, it.language.label)
                        }
                        val preview = activeVer?.content?.firstOrNull()?.lines?.firstOrNull()
                        val routeKey = routeKeyById[hymn.id] ?: hymn.id
                        val baseSub = if (hymn.versions.size > 1) {
                            "$langs · ${vm.tr("category.versionsCount", mapOf("count" to hymn.versions.size))}"
                        } else {
                            langs
                        }
                        val subtitleText = if (altTitles.isNotEmpty()) {
                            "Aussi : ${altTitles.joinToString(" · ")} · $baseSub"
                        } else {
                            baseSub
                        }
                        val targetLang = matchedVer?.language?.code?.let(::canonicalLanguageCode)
                        val hymnHasAudio = hymn.audio.any(::isPlayableAudioTrack) ||
                            hymn.versions.any { v -> v.audio.any(::isPlayableAudioTrack) }

                        GroupedCardItem(index = idx, count = sortedAndFiltered.size) {
                            PwaHymnRow(
                                number = num,
                                title = title,
                                subtitle = subtitleText,
                                previewLine = preview,
                                query = filterQuery,
                                showNumberBadge = true,
                                isFavorite = favoriteIds.contains(hymn.id),
                                hasAudio = hymnHasAudio,
                                onToggleFavorite = { vm.toggleFavorite(hymn.id, categoryId) },
                                onClick = { onNavigateHymn(categoryId, routeKey, targetLang) },
                            )
                        }
                    }
                }

                item(key = "category_report_cta") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (adaptive.twoColumnCards) 4.dp else 14.dp),
                        color = colors.bgPageAlt,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, colors.borderSoft),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = vm.tr("category.reportPrompt"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                            OutlinedButton(
                                shape = RoundedCornerShape(12.dp),
                                onClick = {
                                    vm.openReportCustomTab(
                                        context = context,
                                        scope = "liste-cantiques",
                                        categoryId = categoryId,
                                    )
                                },
                            ) {
                                Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(vm.tr("category.reportAction"))
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
