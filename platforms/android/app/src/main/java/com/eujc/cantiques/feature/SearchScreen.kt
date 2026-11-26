package com.eujc.cantiques.feature

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eujc.cantiques.CantiquesAppViewModel
import com.eujc.cantiques.core.design.LocalCantiquesColors
import com.eujc.cantiques.core.text.SearchMode
import com.eujc.cantiques.core.text.computeSearchCounts
import com.eujc.cantiques.core.text.filterSearchItems
import com.eujc.cantiques.ui.HymnListCard

@Composable
fun SearchScreen(
    vm: CantiquesAppViewModel,
    initialQuery: String = "",
    onNavigateHymn: (String, String) -> Unit,
) {
    val colors = LocalCantiquesColors.current
    val catalog by vm.catalog.collectAsState()
    val searchIndex by vm.searchIndex.collectAsState()
    val favorites by vm.favorites.collectAsState()

    var query by remember { mutableStateOf(initialQuery) }
    var mode by remember { mutableStateOf(SearchMode.ALL) }
    var domainFilter by remember { mutableStateOf("") }
    var languageFilter by remember { mutableStateOf("") }
    var visibleLimit by remember { mutableIntStateOf(50) }

    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank()) {
            query = initialQuery
        }
    }

    LaunchedEffect(query, mode, domainFilter, languageFilter) {
        visibleLimit = 50
    }

    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }
    val categoryMap = remember(catalog) {
        catalog?.categories?.associateBy { it.id }.orEmpty()
    }

    val items = searchIndex?.items.orEmpty()
    val counts = remember(items, query, domainFilter, languageFilter) {
        computeSearchCounts(items, query = query, domain = domainFilter, language = languageFilter)
    }
    val filtered = remember(items, query, mode, domainFilter, languageFilter) {
        filterSearchItems(
            items = items,
            query = query,
            mode = mode,
            domain = domainFilter,
            language = languageFilter,
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = vm.t("search.title"),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = {
                    Text(
                        text = vm.t("search.placeholder"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = vm.t("search.clear"))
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

            // Mode segmented pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    Triple(SearchMode.ALL, vm.t("search.modeAll"), counts.all),
                    Triple(SearchMode.TITLE, vm.t("search.modeTitle"), counts.title),
                    Triple(SearchMode.CONTENT, vm.t("search.modeContent"), counts.content),
                ).forEach { (m, label, count) ->
                    val active = mode == m
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { mode = m },
                        color = if (active) colors.accentPrimary else colors.bgElevated,
                        border = BorderStroke(1.dp, if (active) colors.accentPrimary else colors.borderSoft),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$label ($count)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.textInverse else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Language chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "" to vm.t("search.langAll"),
                    "sw" to "Swahili",
                    "lua" to "Tshiluba",
                    "ln" to "Lingala",
                    "fr" to "Français",
                    "autres" to vm.t("search.langOthers"),
                ).forEach { (code, label) ->
                    val active = languageFilter == code
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { languageFilter = code },
                        color = if (active) colors.accentPrimarySoft else colors.bgElevated,
                        border = BorderStroke(1.dp, if (active) colors.accentPrimary else colors.borderSoft),
                        shape = RoundedCornerShape(10.dp),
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

            // Domain chips
            val domains = catalog?.domains.orEmpty()
            if (domains.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val allDomainsActive = domainFilter.isEmpty()
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { domainFilter = "" },
                        color = if (allDomainsActive) colors.accentBrassSoft else colors.bgElevated,
                        border = BorderStroke(1.dp, if (allDomainsActive) colors.accentBrass else colors.borderSoft),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = vm.t("search.allDomains"),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (allDomainsActive) colors.accentBrass else colors.textSecondary,
                            )
                        }
                    }

                    domains.forEach { d ->
                        val active = domainFilter == d.id
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { domainFilter = d.id },
                            color = if (active) colors.accentBrassSoft else colors.bgElevated,
                            border = BorderStroke(1.dp, if (active) colors.accentBrass else colors.borderSoft),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = vm.t("domains.${d.id}.label").takeIf { !it.startsWith("domains.") } ?: d.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) colors.accentBrass else colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (searchIndex == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = vm.t("search.emptyTitle"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = vm.t("search.emptyDesc"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    Button(
                        onClick = {
                            query = ""
                            mode = SearchMode.ALL
                            domainFilter = ""
                            languageFilter = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary),
                    ) {
                        Text(vm.t("search.resetFilters"))
                    }
                }
            }
        } else {
            val slice = filtered.take(visibleLimit)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "count_line") {
                    val countText = if (filtered.size == 1) {
                        vm.t("search.resultSingular", mapOf("count" to filtered.size))
                    } else {
                        vm.t("search.resultPlural", mapOf("count" to filtered.size))
                    }
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textTertiary,
                    )
                }

                items(slice, key = { it.id }) { item ->
                    val catLabel = categoryMap[item.primaryCategory]?.label ?: item.primaryCategory
                    val langLabel = item.languages.joinToString(", ") { it.label }
                    HymnListCard(
                        number = item.number.ifBlank { null },
                        title = item.title,
                        subtitle = "$catLabel · $langLabel",
                        previewLine = item.previewLine,
                        query = query,
                        isFavorite = favoriteIds.contains(item.id),
                        onToggleFavorite = { vm.toggleFavorite(item.id, item.primaryCategory) },
                        onClick = { onNavigateHymn(item.primaryCategory, item.routeKey) },
                    )
                }

                if (filtered.size > slice.size) {
                    item(key = "show_more") {
                        OutlinedButton(
                            onClick = { visibleLimit += 50 },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                        ) {
                            Text(
                                vm.t(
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
