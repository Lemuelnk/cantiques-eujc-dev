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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flag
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eujc.cantiques.CantiquesAppViewModel
import com.eujc.cantiques.core.design.LocalCantiquesColors
import com.eujc.cantiques.core.model.CanonicalCorpus
import com.eujc.cantiques.core.model.asCleanString
import com.eujc.cantiques.core.text.CategorySortMode
import com.eujc.cantiques.core.text.canonicalLanguageLabel
import com.eujc.cantiques.core.text.computeRouteKey
import com.eujc.cantiques.core.text.normalizeText
import com.eujc.cantiques.core.text.sortCategoryHymns
import com.eujc.cantiques.ui.HymnListCard

@Composable
fun LibraryScreen(
    vm: CantiquesAppViewModel,
    initialDomain: String? = null,
    onNavigateCategory: (String) -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalCantiquesColors.current
    val catalog by vm.catalog.collectAsState()

    var activeDomain by remember { mutableStateOf(initialDomain ?: "") }
    var filterQuery by remember { mutableStateOf("") }

    LaunchedEffect(initialDomain) {
        if (initialDomain != null) activeDomain = initialDomain
    }

    val domains = catalog?.domains.orEmpty()
    val normFilter = remember(filterQuery) { normalizeText(filterQuery).trim() }

    val filteredCategories = remember(catalog, activeDomain, normFilter) {
        catalog?.categories.orEmpty()
            .filter { cat ->
                (activeDomain.isEmpty() || cat.domain == activeDomain) &&
                    (normFilter.isEmpty() ||
                        normalizeText(cat.label).contains(normFilter) ||
                        normalizeText(cat.shortLabel).contains(normFilter))
            }
            .sortedBy { it.order }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = vm.t("library.title"),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
            )

            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(vm.t("library.filterPlaceholder")) },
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val allActive = activeDomain.isEmpty()
                Surface(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { activeDomain = "" },
                    color = if (allActive) colors.accentPrimary else colors.bgElevated,
                    border = BorderStroke(1.dp, if (allActive) colors.accentPrimary else colors.borderSoft),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = vm.t("search.allDomains"),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (allActive) colors.textInverse else colors.textSecondary,
                        )
                    }
                }

                domains.forEach { d ->
                    val active = activeDomain == d.id
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { activeDomain = d.id },
                        color = if (active) colors.accentPrimary else colors.bgElevated,
                        border = BorderStroke(1.dp, if (active) colors.accentPrimary else colors.borderSoft),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = vm.t("domains.${d.id}.label").takeIf { !it.startsWith("domains.") } ?: d.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.textInverse else colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }

        if (catalog == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filteredCategories, key = { it.id }) { cat ->
                    val isActive = cat.status == "active"
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = isActive) { onNavigateCategory(cat.id) },
                        color = colors.bgElevated,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.borderSoft),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (cat.shortLabel.isNotBlank() && cat.shortLabel != cat.label) {
                                    Text(
                                        text = cat.shortLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accentBrass,
                                    )
                                }
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                val countLabel = if (isActive) {
                                    if (cat.hymnCount == 1) {
                                        vm.t("library.hymnSingular", mapOf("count" to cat.hymnCount))
                                    } else {
                                        vm.t("library.hymnPlural", mapOf("count" to cat.hymnCount))
                                    }
                                } else {
                                    vm.t("library.comingSoon")
                                }
                                val langs = cat.languages.joinToString(", ") { canonicalLanguageLabel(it) }
                                Text(
                                    text = if (langs.isNotBlank()) "$countLabel · $langs" else countLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.textTertiary,
                                )
                            }
                        }
                    }
                }

                item(key = "library_report_cta") {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        color = colors.bgPageAlt,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = vm.t("library.reportPrompt"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                            OutlinedButton(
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
                                Text(vm.t("library.reportAction"))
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
    onNavigateHymn: (String, String) -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalCantiquesColors.current
    val catalog by vm.catalog.collectAsState()
    val favorites by vm.favorites.collectAsState()

    var corpus by remember(categoryId) { mutableStateOf<CanonicalCorpus?>(null) }
    var loading by remember(categoryId) { mutableStateOf(true) }
    var filterQuery by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf(CategorySortMode.SOURCE) }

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
    val sortedAndFiltered = remember(allHymns, sortBy, filterQuery, favoriteIds) {
        val sorted = sortCategoryHymns(allHymns, sortBy, favoriteIds)
        val normQ = normalizeText(filterQuery).trim()
        if (normQ.isEmpty()) sorted
        else sorted.filter { hymn ->
            val v0 = hymn.versions.firstOrNull()
            val title = v0?.title ?: hymn.title
            val num = v0?.source?.number.asCleanString().orEmpty()
            normalizeText(title).contains(normQ) ||
                num.contains(normQ) ||
                hymn.versions.any { v ->
                    v.content.any { blk -> blk.lines.any { line -> normalizeText(line).contains(normQ) } }
                }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = vm.t("category.backToLibrary"))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = categoryDef?.label ?: corpus?.taxonomy?.categoryLabel ?: vm.t("category.fallbackLabel"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (allHymns.isNotEmpty()) {
                    Text(
                        text = vm.t(
                            "category.filteredOf",
                            mapOf("filtered" to sortedAndFiltered.size, "total" to allHymns.size),
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                }
            }
            TextButton(
                onClick = {
                    vm.openReportCustomTab(context, scope = "liste-cantiques", categoryId = categoryId)
                },
            ) {
                Text(vm.t("hymn.reportAction"))
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(vm.t("category.filterPlaceholder")) },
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    CategorySortMode.SOURCE to vm.t("category.sortSource"),
                    CategorySortMode.ALPHA to vm.t("category.sortAlpha"),
                    CategorySortMode.FAVORITES to vm.t("category.sortFavorites"),
                ).forEach { (mode, label) ->
                    val active = sortBy == mode
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { sortBy = mode },
                        color = if (active) colors.accentPrimarySoft else colors.bgElevated,
                        border = BorderStroke(1.dp, if (active) colors.accentPrimary else colors.borderSoft),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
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

        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(sortedAndFiltered, key = { it.id }) { hymn ->
                    val v0 = hymn.versions.firstOrNull()
                    val num = v0?.source?.number.asCleanString()
                    val title = v0?.title ?: hymn.title
                    val langs = hymn.versions.joinToString(", ") {
                        canonicalLanguageLabel(it.language.code, it.language.label)
                    }
                    val preview = v0?.content?.firstOrNull()?.lines?.firstOrNull()
                    val routeKey = computeRouteKey(hymn, allHymns)

                    HymnListCard(
                        number = num,
                        title = title,
                        subtitle = if (hymn.versions.size > 1) {
                            "$langs · ${vm.t("category.versionsCount", mapOf("count" to hymn.versions.size))}"
                        } else langs,
                        previewLine = preview,
                        query = filterQuery,
                        isFavorite = favoriteIds.contains(hymn.id),
                        onToggleFavorite = { vm.toggleFavorite(hymn.id, categoryId) },
                        onClick = { onNavigateHymn(categoryId, routeKey) },
                    )
                }
            }
        }
    }
}
