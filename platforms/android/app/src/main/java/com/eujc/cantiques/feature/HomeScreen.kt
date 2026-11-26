package com.eujc.cantiques.feature

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eujc.cantiques.CantiquesAppViewModel
import com.eujc.cantiques.core.data.OtaCheckResult
import com.eujc.cantiques.core.design.LocalCantiquesColors
import com.eujc.cantiques.core.text.SearchMode
import com.eujc.cantiques.core.text.filterSearchItems
import com.eujc.cantiques.ui.HymnListCard
import com.eujc.cantiques.ui.OtaUpdateBanner

@Composable
fun HomeScreen(
    vm: CantiquesAppViewModel,
    onNavigateSearch: (String) -> Unit,
    onNavigateLibrary: (String?) -> Unit,
    onNavigateHymn: (String, String) -> Unit,
    onNavigateHistory: () -> Unit,
) {
    val colors = LocalCantiquesColors.current
    val catalog by vm.catalog.collectAsState()
    val stats by vm.stats.collectAsState()
    val searchIndex by vm.searchIndex.collectAsState()
    val recents by vm.recents.collectAsState()
    val favorites by vm.favorites.collectAsState()
    val otaState by vm.otaState.collectAsState()

    var quickQuery by remember { mutableStateOf("") }

    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }
    val indexById = remember(searchIndex) {
        searchIndex?.items?.associateBy { it.id }.orEmpty()
    }
    val categoryMap = remember(catalog) {
        catalog?.categories?.associateBy { it.id }.orEmpty()
    }

    val quickResults = remember(quickQuery, searchIndex) {
        val q = quickQuery.trim()
        val items = searchIndex?.items.orEmpty()
        if (q.isEmpty() || items.isEmpty()) emptyList()
        else filterSearchItems(items, query = q, mode = SearchMode.ALL)
    }

    val recentItems = remember(recents, indexById) {
        recents.take(5).mapNotNull { ref -> indexById[ref.id] }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // OTA banner if available
        val avail = otaState.checkResult as? OtaCheckResult.UpdateAvailable
        if (avail != null) {
            item(key = "ota_banner") {
                OtaUpdateBanner(
                    otaState = otaState,
                    onInstallClick = { vm.downloadAndInstallUpdate(avail.manifest) },
                    onDismiss = { vm.dismissUpdateBanner(avail.manifest.versionCode) },
                )
            }
        }

        // Hero + Search
        item(key = "hero") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = vm.t("app.name"),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = vm.t("home.subtitle"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                val s = stats
                if (s != null) {
                    Text(
                        text = vm.t(
                            "home.statsSummary",
                            mapOf(
                                "hymns" to s.uniqueHymns,
                                "categories" to s.activeCategories,
                                "languages" to s.knownLanguagesCount,
                            ),
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentBrass,
                    )
                }

                OutlinedTextField(
                    value = quickQuery,
                    onValueChange = { quickQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = vm.t("home.searchPlaceholder"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (quickQuery.isNotEmpty()) {
                            IconButton(onClick = { quickQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = vm.t("home.searchClear"))
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { onNavigateSearch(quickQuery.trim()) },
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.bgElevated,
                        unfocusedContainerColor = colors.bgElevated,
                        focusedBorderColor = colors.accentPrimary,
                        unfocusedBorderColor = colors.borderStrong,
                    ),
                )
            }
        }

        // Instant matches when typing
        if (quickQuery.trim().isNotEmpty()) {
            if (quickResults.isEmpty()) {
                item(key = "quick_empty") {
                    Surface(
                        color = colors.bgElevated,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.borderSoft),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = vm.t("home.noInstantMatch"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                            Button(
                                onClick = { onNavigateSearch(quickQuery.trim()) },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary),
                            ) {
                                Text(vm.t("home.searchSubmit"))
                            }
                        }
                    }
                }
            } else {
                items(quickResults.take(6), key = { "quick_${it.id}" }) { item ->
                    val catLabel = categoryMap[item.primaryCategory]?.label ?: item.primaryCategory
                    val langLabel = item.languages.joinToString(", ") { it.label }
                    HymnListCard(
                        number = item.number.ifBlank { null },
                        title = item.title,
                        subtitle = "$catLabel · $langLabel",
                        previewLine = item.previewLine,
                        query = quickQuery,
                        isFavorite = favoriteIds.contains(item.id),
                        onToggleFavorite = { vm.toggleFavorite(item.id, item.primaryCategory) },
                        onClick = { onNavigateHymn(item.primaryCategory, item.routeKey) },
                    )
                }
                item(key = "see_all_quick") {
                    Button(
                        onClick = { onNavigateSearch(quickQuery.trim()) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary),
                    ) {
                        Text(vm.t("home.seeAllResults", mapOf("count" to quickResults.size)))
                    }
                }
            }
        }

        // Explore Domains
        val catList = catalog?.categories.orEmpty()
        val domains = catalog?.domains.orEmpty()
        if (domains.isNotEmpty()) {
            item(key = "explore_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = vm.t("home.exploreTitle"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    TextButton(onClick = { onNavigateLibrary(null) }) {
                        Text(vm.t("home.seeAll"))
                    }
                }
            }

            items(domains, key = { "dom_${it.id}" }) { domain ->
                val domCats = catList.filter { it.domain == domain.id && it.status == "active" }
                val hymnTotal = domCats.sumOf { it.hymnCount }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onNavigateLibrary(domain.id) },
                    color = colors.bgElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.borderSoft),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = vm.t("domains.${domain.id}.label").takeIf { !it.startsWith("domains.") } ?: domain.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = vm.t("domains.${domain.id}.description").takeIf { !it.startsWith("domains.") } ?: domain.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = vm.t(
                                    "home.domainCounts",
                                    mapOf("categories" to domCats.size, "hymns" to hymnTotal),
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentPrimary,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textTertiary,
                        )
                    }
                }
            }
        }

        // Recent reads
        if (recentItems.isNotEmpty()) {
            item(key = "recent_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = vm.t("home.recentReads"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    TextButton(onClick = onNavigateHistory) {
                        Text(vm.t("home.fullHistory"))
                    }
                }
            }

            items(recentItems, key = { "rec_${it.id}" }) { item ->
                val catLabel = categoryMap[item.primaryCategory]?.label ?: item.primaryCategory
                HymnListCard(
                    number = item.number.ifBlank { null },
                    title = item.title,
                    subtitle = catLabel,
                    isFavorite = favoriteIds.contains(item.id),
                    onToggleFavorite = { vm.toggleFavorite(item.id, item.primaryCategory) },
                    onClick = { onNavigateHymn(item.primaryCategory, item.routeKey) },
                )
            }
        }
    }
}
