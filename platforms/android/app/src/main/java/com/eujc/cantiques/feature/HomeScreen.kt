package com.eujc.cantiques.feature

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eujc.cantiques.CantiquesAppViewModel
import com.eujc.cantiques.core.data.OtaCheckResult
import com.eujc.cantiques.core.design.AdaptiveCenteredBox
import com.eujc.cantiques.core.design.LocalCantiquesColors
import com.eujc.cantiques.core.design.rememberAdaptiveLayoutSpec
import com.eujc.cantiques.core.text.SearchMode
import com.eujc.cantiques.core.text.filterSearchItems
import com.eujc.cantiques.core.text.normalizeText
import com.eujc.cantiques.core.text.resolveSearchMatchVersion
import com.eujc.cantiques.ui.OtaUpdateBanner
import com.eujc.cantiques.ui.PwaHymnCard
import com.eujc.cantiques.ui.PwaHymnRow

private val STARTER_IDS = listOf("dimanche-louange", "priere-invocation", "lesson-1-creation")

@Composable
fun HomeScreen(
    vm: CantiquesAppViewModel,
    onNavigateSearch: (String) -> Unit,
    onNavigateLibrary: (String?) -> Unit,
    onNavigateCategory: (String) -> Unit,
    onNavigateHymn: (String, String, String?) -> Unit,
    onNavigateFavorites: () -> Unit,
    onNavigateHistory: () -> Unit,
) {
    val colors = LocalCantiquesColors.current
    val adaptive = rememberAdaptiveLayoutSpec()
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
        recents.take(6).mapNotNull { ref ->
            indexById[ref.id]?.let { item -> ref to item }
        }
    }

    val starterCategories = remember(catalog) {
        val all = catalog?.categories.orEmpty()
        STARTER_IDS.mapNotNull { id -> all.firstOrNull { it.id == id && it.status == "active" } }
    }

    AdaptiveCenteredBox(
        maxWidth = adaptive.maxContentWidth,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = adaptive.horizontalPadding,
                vertical = if (adaptive.useNavigationRail) 22.dp else 18.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp),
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

        // PWA-style Editorial Hero Card + Embedded Search
        item(key = "hero_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.bgElevated,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, colors.borderSoft),
                shadowElevation = if (colors.isDark) 0.dp else 1.dp,
            ) {
                val splitHero = adaptive.screenWidthDp >= 720
                val heroIntro: @Composable (Modifier) -> Unit = { colModifier ->
                    Column(
                        modifier = colModifier,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = vm.tr("app.church").uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.6.sp,
                            color = colors.accentPrimary,
                        )

                        Text(
                            text = vm.tr("app.tagline"),
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.textPrimary,
                        )

                        Text(
                            text = vm.tr("home.subtitle"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )

                        val s = stats
                        if (s != null) {
                            Text(
                                text = vm.tr(
                                    "home.statsSummary",
                                    mapOf(
                                        "hymns" to s.uniqueHymns,
                                        "categories" to s.activeCategories,
                                        "languages" to s.knownLanguagesCount,
                                    ),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = colors.textTertiary,
                            )
                        }

                        // Quick Favorites pill (exact match to HomePage.tsx mobile shortcut)
                        Surface(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onNavigateFavorites),
                            color = colors.bgPageAlt,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.borderSoft),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Favorite,
                                    contentDescription = null,
                                    tint = colors.accentBrass,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = vm.tr("nav.favoritesCount", mapOf("count" to favorites.size)),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary,
                                )
                            }
                        }
                    }
                }

                val heroSearch: @Composable (Modifier) -> Unit = { colModifier ->
                    Column(
                        modifier = colModifier,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Embedded PWA Search Field with right-side accent submit button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.bgPage)
                                .border(1.dp, colors.borderStrong, RoundedCornerShape(16.dp))
                                .padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = colors.textTertiary,
                                modifier = Modifier.size(20.dp),
                            )

                            Box(modifier = Modifier.weight(1f)) {
                                if (quickQuery.isEmpty()) {
                                    Text(
                                        text = vm.tr("home.searchPlaceholder"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textTertiary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = quickQuery,
                                    onValueChange = { quickQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = colors.textPrimary,
                                    ),
                                    cursorBrush = SolidColor(colors.accentPrimary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = { onNavigateSearch(quickQuery.trim()) },
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            if (quickQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { quickQuery = "" },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = vm.tr("home.searchClear"),
                                        tint = colors.textTertiary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onNavigateSearch(quickQuery.trim()) },
                                color = colors.accentPrimary,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                        contentDescription = vm.tr("home.searchSubmit"),
                                        tint = colors.textInverse,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        // Instant results inside unified divided container
                        if (quickQuery.trim().isNotEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.bgPage,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, colors.borderSoft),
                            ) {
                                if (searchIndex == null) {
                                    Box(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = vm.tr("home.indexLoading"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                        )
                                    }
                                } else if (quickResults.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onNavigateSearch(quickQuery.trim()) }
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = vm.tr("home.noInstantMatch"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                        )
                                    }
                                } else {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        val topMatches = quickResults.take(6)
                                        topMatches.forEachIndexed { idx, item ->
                                            val catLabel = categoryMap[item.primaryCategory]?.shortLabel?.ifBlank { null }
                                                ?: categoryMap[item.primaryCategory]?.label
                                                ?: item.primaryCategory
                                            val langLabel = item.languages.joinToString(", ") { it.label }
                                            val matchedVer = resolveSearchMatchVersion(item, quickQuery)
                                            val displayTitle = matchedVer?.title?.ifBlank { null } ?: item.title
                                            val displayNumber = matchedVer?.number?.ifBlank { null } ?: item.number.ifBlank { null }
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
                                            PwaHymnRow(
                                                number = displayNumber,
                                                title = displayTitle,
                                                subtitle = subtitleText,
                                                query = quickQuery,
                                                isFavorite = favoriteIds.contains(item.id),
                                                hasAudio = item.hasAudio,
                                                onClick = { onNavigateHymn(item.primaryCategory, item.routeKey, matchedVer?.languageCode) },
                                            )
                                            if (idx < topMatches.lastIndex) {
                                                HorizontalDivider(color = colors.borderSoft)
                                            }
                                        }
                                        HorizontalDivider(color = colors.borderSoft)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onNavigateSearch(quickQuery.trim()) }
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = vm.tr("home.seeAllResults", mapOf("count" to quickResults.size)),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.accentPrimary,
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                                contentDescription = null,
                                                tint = colors.accentPrimary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val cardPadH = if (adaptive.isUltraCompact) 14.dp else 20.dp
                val cardPadV = if (splitHero) 24.dp else 22.dp
                if (splitHero) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = cardPadH, vertical = cardPadV),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        heroIntro(Modifier.weight(1.05f))
                        heroSearch(Modifier.weight(1f))
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = cardPadH, vertical = cardPadV),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        heroIntro(Modifier.fillMaxWidth())
                        heroSearch(Modifier.fillMaxWidth())
                    }
                }
            }
        }

        // Domain Explorer (4 domain cards matching HomePage.tsx)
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
                        text = vm.tr("home.exploreTitle"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    TextButton(onClick = { onNavigateLibrary(null) }) {
                        Text(vm.tr("home.seeAll"))
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            val domainRows = if (adaptive.twoColumnCards) domains.chunked(2) else domains.map { listOf(it) }
            items(domainRows, key = { row -> "domrow_${row.joinToString("_") { it.id }}" }) { rowDomains ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowDomains.forEach { domain ->
                        val domCats = catList.filter { it.domain == domain.id && it.status == "active" }
                        val hymnTotal = domCats.sumOf { it.hymnCount }

                        val (iconVector, iconBg, iconTint) = when (domain.id) {
                            "lessons" -> Triple(Icons.Outlined.MenuBook, colors.accentPrimarySoft, colors.accentPrimary)
                            "sunday" -> Triple(Icons.Outlined.WbSunny, colors.accentBrassSoft, colors.accentBrass)
                            "prayer" -> Triple(Icons.Outlined.LocalFireDepartment, colors.domainIndigoSoft, colors.domainIndigo)
                            else -> Triple(Icons.Outlined.FolderOpen, colors.accentTealSoft, colors.accentTeal)
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onNavigateLibrary(domain.id) },
                            color = colors.bgElevated,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, colors.borderSoft),
                        ) {
                            Column(
                                modifier = Modifier.padding(if (adaptive.isUltraCompact) 14.dp else 18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(iconBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = iconVector,
                                            contentDescription = null,
                                            tint = iconTint,
                                            modifier = Modifier.size(21.dp),
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = vm.tr("domains.${domain.id}.label").takeIf { !it.startsWith("domains.") }
                                                ?: domain.label,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = colors.textPrimary,
                                        )
                                        Text(
                                            text = vm.tr("domains.${domain.id}.description").takeIf { !it.startsWith("domains.") }
                                                ?: domain.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                HorizontalDivider(color = colors.borderSoft)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = vm.tr(
                                            "home.domainCounts",
                                            mapOf("categories" to domCats.size, "hymns" to hymnTotal),
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary,
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                        contentDescription = null,
                                        tint = colors.textTertiary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (adaptive.twoColumnCards && rowDomains.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Recent reads OR Quick Starts (matching HomePage.tsx)
        if (recentItems.isNotEmpty()) {
            item(key = "recent_section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = vm.tr("home.recentReads"),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                        )
                        TextButton(onClick = onNavigateHistory) {
                            Text(vm.tr("home.fullHistory"))
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    if (adaptive.twoColumnCards) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            recentItems.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    pair.forEach { (ref, item) ->
                                        val targetCat = ref.category.ifBlank { item.primaryCategory }
                                        val catLabel = categoryMap[targetCat]?.shortLabel?.ifBlank { null }
                                            ?: categoryMap[targetCat]?.label
                                            ?: targetCat
                                        PwaHymnCard(
                                            number = item.number.ifBlank { null },
                                            title = item.title,
                                            subtitle = catLabel,
                                            modifier = Modifier.weight(1f),
                                            isFavorite = favoriteIds.contains(item.id),
                                            hasAudio = item.hasAudio,
                                            onClick = { onNavigateHymn(targetCat, item.routeKey, null) },
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.bgElevated,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, colors.borderSoft),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                recentItems.forEachIndexed { idx, (ref, item) ->
                                    val targetCat = ref.category.ifBlank { item.primaryCategory }
                                    val catLabel = categoryMap[targetCat]?.shortLabel?.ifBlank { null }
                                        ?: categoryMap[targetCat]?.label
                                        ?: targetCat
                                    PwaHymnRow(
                                        number = item.number.ifBlank { null },
                                        title = item.title,
                                        subtitle = catLabel,
                                        isFavorite = favoriteIds.contains(item.id),
                                        hasAudio = item.hasAudio,
                                        onClick = { onNavigateHymn(targetCat, item.routeKey, null) },
                                    )
                                    if (idx < recentItems.lastIndex) {
                                        HorizontalDivider(color = colors.borderSoft)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (starterCategories.isNotEmpty()) {
            item(key = "quick_starts_section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = vm.tr("home.quickStarts"),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                        )
                        TextButton(onClick = { onNavigateLibrary(null) }) {
                            Text(vm.tr("nav.library"))
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    val starterRows = if (adaptive.twoColumnCards) starterCategories.chunked(2) else starterCategories.map { listOf(it) }
                    starterRows.forEach { rowCats ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            rowCats.forEach { cat ->
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onNavigateCategory(cat.id) },
                                    color = colors.bgElevated,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, colors.borderSoft),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            if (cat.shortLabel.isNotBlank()) {
                                                Text(
                                                    text = cat.shortLabel.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.accentPrimary,
                                                )
                                            }
                                            Text(
                                                text = cat.title.ifBlank { cat.label },
                                                style = MaterialTheme.typography.titleLarge,
                                                color = colors.textPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val countText = if (cat.hymnCount == 1) {
                                                vm.tr("library.hymnSingular", mapOf("count" to cat.hymnCount))
                                            } else {
                                                vm.tr("library.hymnPlural", mapOf("count" to cat.hymnCount))
                                            }
                                            Text(
                                                text = countText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary,
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = vm.tr("home.open"),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.accentPrimary,
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                                contentDescription = null,
                                                tint = colors.accentPrimary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            if (adaptive.twoColumnCards && rowCats.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
    }
}
