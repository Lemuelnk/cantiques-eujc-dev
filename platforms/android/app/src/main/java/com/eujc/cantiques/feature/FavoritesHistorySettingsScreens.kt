package com.eujc.cantiques.feature

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eujc.cantiques.BuildConfig
import com.eujc.cantiques.CantiquesAppViewModel
import com.eujc.cantiques.core.audio.formatStorageSize
import com.eujc.cantiques.core.data.OtaCheckResult
import com.eujc.cantiques.core.design.AdaptiveCenteredBox
import com.eujc.cantiques.core.design.LocalCantiquesColors
import com.eujc.cantiques.core.design.LocalCantiquesLocale
import com.eujc.cantiques.core.design.ThemeTokens
import com.eujc.cantiques.core.design.fontsFor
import com.eujc.cantiques.core.design.rememberAdaptiveLayoutSpec
import com.eujc.cantiques.ui.GroupedCardItem
import com.eujc.cantiques.ui.OtaUpdateBanner
import com.eujc.cantiques.ui.PwaHymnCard
import com.eujc.cantiques.ui.PwaHymnRow
import com.eujc.cantiques.ui.PwaReaderComfortPanel
import com.eujc.cantiques.ui.PwaSubScreenHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun FavoritesScreen(
    vm: CantiquesAppViewModel,
    onBack: () -> Unit,
    onNavigateHymn: (String, String) -> Unit,
    onNavigateLibrary: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalCantiquesColors.current
    val adaptive = rememberAdaptiveLayoutSpec()
    val catalog by vm.catalog.collectAsState()
    val searchIndex by vm.searchIndex.collectAsState()
    val favorites by vm.favorites.collectAsState()

    var confirmClear by remember { mutableStateOf(false) }

    val indexById = remember(searchIndex) { searchIndex?.items?.associateBy { it.id }.orEmpty() }
    val categoryMap = remember(catalog) { catalog?.categories?.associateBy { it.id }.orEmpty() }

    val resolved = remember(favorites, indexById) {
        favorites.mapNotNull { ref -> indexById[ref.id]?.let { ref to it } }
    }
    val countSub = if (resolved.size > 1) {
        vm.tr("favorites.countPlural", mapOf("count" to resolved.size))
    } else {
        vm.tr("favorites.count", mapOf("count" to resolved.size))
    }

    AdaptiveCenteredBox(
        maxWidth = if (adaptive.screenWidthDp >= 840) 1040.dp else adaptive.maxContentWidth,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding, vertical = 16.dp),
            verticalArrangement = Arrangement.Top,
        ) {
        item(key = "fav_header") {
            Column(
                modifier = Modifier.padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PwaSubScreenHeader(
                    title = vm.tr("favorites.title"),
                    subtitle = countSub,
                    onBack = onBack,
                    backContentDescription = vm.tr("nav.more"),
                )

                if (favorites.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        if (!confirmClear) {
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { confirmClear = true },
                                color = colors.bgElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.borderSoft),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = vm.tr("favorites.clearAll"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            vm.clearFavorites()
                                            confirmClear = false
                                            Toast.makeText(
                                                context,
                                                vm.t("favorites.clearedToast"),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                    color = colors.statusError,
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = vm.tr("favorites.confirm"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { confirmClear = false },
                                    color = colors.bgElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, colors.borderSoft),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = vm.tr("favorites.cancel"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (resolved.isEmpty()) {
            item(key = "fav_empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.bgElevated,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, colors.borderSoft),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Favorite,
                            contentDescription = null,
                            tint = colors.accentBrass,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = vm.tr("favorites.emptyTitle"),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = vm.tr("favorites.emptyDesc"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onNavigateLibrary,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary),
                        ) {
                            Text(vm.tr("favorites.browseLibrary"))
                        }
                    }
                }
            }
        } else if (adaptive.twoColumnCards) {
            items(resolved.chunked(2), key = { row -> row.joinToString("_") { it.first.id } }) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { (ref, item) ->
                        val targetCat = ref.category.ifBlank { item.primaryCategory }
                        val catLabel = categoryMap[targetCat]?.shortLabel?.ifBlank { null }
                            ?: categoryMap[targetCat]?.label
                            ?: targetCat
                        val langLabel = item.languages.joinToString(", ") { it.label }
                        PwaHymnCard(
                            number = item.number.ifBlank { null },
                            title = item.title,
                            subtitle = "$catLabel · $langLabel",
                            modifier = Modifier.weight(1f),
                            isFavorite = true,
                            hasAudio = item.hasAudio,
                            onToggleFavorite = {
                                vm.toggleFavorite(item.id, targetCat)
                                Toast.makeText(
                                    context,
                                    vm.t("hymn.favRemovedToast"),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            onClick = { onNavigateHymn(targetCat, item.routeKey) },
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            itemsIndexed(resolved, key = { _, (ref, _) -> ref.id }) { idx, (ref, item) ->
                val targetCat = ref.category.ifBlank { item.primaryCategory }
                val catLabel = categoryMap[targetCat]?.shortLabel?.ifBlank { null }
                    ?: categoryMap[targetCat]?.label
                    ?: targetCat
                val langLabel = item.languages.joinToString(", ") { it.label }
                GroupedCardItem(index = idx, count = resolved.size) {
                    PwaHymnRow(
                        number = item.number.ifBlank { null },
                        title = item.title,
                        subtitle = "$catLabel · $langLabel",
                        isFavorite = true,
                        hasAudio = item.hasAudio,
                        onToggleFavorite = {
                            vm.toggleFavorite(item.id, targetCat)
                            Toast.makeText(
                                context,
                                vm.t("hymn.favRemovedToast"),
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        onClick = { onNavigateHymn(targetCat, item.routeKey) },
                    )
                }
            }
        }
    }
    }
}

@Composable
fun HistoryScreen(
    vm: CantiquesAppViewModel,
    onBack: () -> Unit,
    onNavigateHymn: (String, String) -> Unit,
    onNavigateSearch: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalCantiquesColors.current
    val adaptive = rememberAdaptiveLayoutSpec()
    val catalog by vm.catalog.collectAsState()
    val searchIndex by vm.searchIndex.collectAsState()
    val recents by vm.recents.collectAsState()
    val favorites by vm.favorites.collectAsState()

    var confirmClear by remember { mutableStateOf(false) }

    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }
    val indexById = remember(searchIndex) { searchIndex?.items?.associateBy { it.id }.orEmpty() }
    val categoryMap = remember(catalog) { catalog?.categories?.associateBy { it.id }.orEmpty() }

    val resolved = remember(recents, indexById) {
        recents.mapNotNull { ref -> indexById[ref.id]?.let { ref to it } }
    }

    AdaptiveCenteredBox(
        maxWidth = if (adaptive.screenWidthDp >= 840) 1040.dp else adaptive.maxContentWidth,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding, vertical = 16.dp),
            verticalArrangement = Arrangement.Top,
        ) {
        item(key = "hist_header") {
            Column(
                modifier = Modifier.padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PwaSubScreenHeader(
                    title = vm.tr("history.title"),
                    subtitle = vm.tr("history.subtitle"),
                    onBack = onBack,
                    backContentDescription = vm.tr("nav.more"),
                )

                if (recents.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        if (!confirmClear) {
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { confirmClear = true },
                                color = colors.bgElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.borderSoft),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = vm.tr("favorites.clearAll"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            vm.clearRecents()
                                            confirmClear = false
                                            Toast.makeText(
                                                context,
                                                vm.t("history.clearedToast"),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                    color = colors.statusError,
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = vm.tr("favorites.confirm"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { confirmClear = false },
                                    color = colors.bgElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, colors.borderSoft),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = vm.tr("favorites.cancel"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (resolved.isEmpty()) {
            item(key = "hist_empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.bgElevated,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, colors.borderSoft),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = vm.tr("history.emptyTitle"),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onNavigateSearch,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary),
                        ) {
                            Text(vm.tr("history.searchHymn"))
                        }
                    }
                }
            }
        } else if (adaptive.twoColumnCards) {
            items(resolved.chunked(2), key = { row -> row.joinToString("_") { it.first.id } }) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { (ref, item) ->
                        val targetCat = ref.category.ifBlank { item.primaryCategory }
                        val catLabel = categoryMap[targetCat]?.shortLabel?.ifBlank { null }
                            ?: categoryMap[targetCat]?.label
                            ?: targetCat
                        val langLabel = item.languages.joinToString(", ") { it.label }
                        PwaHymnCard(
                            number = item.number.ifBlank { null },
                            title = item.title,
                            subtitle = "$catLabel · $langLabel",
                            modifier = Modifier.weight(1f),
                            isFavorite = favoriteIds.contains(item.id),
                            hasAudio = item.hasAudio,
                            onToggleFavorite = { vm.toggleFavorite(item.id, targetCat) },
                            onClick = { onNavigateHymn(targetCat, item.routeKey) },
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            itemsIndexed(resolved, key = { _, (ref, _) -> ref.id }) { idx, (ref, item) ->
                val targetCat = ref.category.ifBlank { item.primaryCategory }
                val catLabel = categoryMap[targetCat]?.shortLabel?.ifBlank { null }
                    ?: categoryMap[targetCat]?.label
                    ?: targetCat
                val langLabel = item.languages.joinToString(", ") { it.label }
                GroupedCardItem(index = idx, count = resolved.size) {
                    PwaHymnRow(
                        number = item.number.ifBlank { null },
                        title = item.title,
                        subtitle = "$catLabel · $langLabel",
                        isFavorite = favoriteIds.contains(item.id),
                        hasAudio = item.hasAudio,
                        onToggleFavorite = { vm.toggleFavorite(item.id, targetCat) },
                        onClick = { onNavigateHymn(targetCat, item.routeKey) },
                    )
                }
            }
        }
    }
    }
}

@Composable
fun SettingsScreen(
    vm: CantiquesAppViewModel,
    onBack: () -> Unit,
    onNavigateHistory: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalCantiquesColors.current
    val adaptive = rememberAdaptiveLayoutSpec()
    val scope = rememberCoroutineScope()
    val preferences by vm.preferences.collectAsState()
    val stats by vm.stats.collectAsState()
    val otaState by vm.otaState.collectAsState()
    val audioState by vm.audioState.collectAsState()

    LaunchedEffect(Unit) {
        vm.audioController.refreshStorageStats()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val payload = vm.exportBackupJson()
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    }
                }.isSuccess
            }
            Toast.makeText(
                context,
                vm.t(if (ok) "settings.exportSuccess" else "settings.importError"),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
            val ok = raw != null && vm.importBackupJson(raw)
            Toast.makeText(
                context,
                vm.t(if (ok) "settings.importSuccess" else "settings.importError"),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val languageCard: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = colors.bgElevated,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, colors.borderSoft),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (adaptive.isUltraCompact) 14.dp else 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Language,
                        contentDescription = null,
                        tint = colors.accentPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = vm.tr("settings.languageTitle"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                }
                Text(
                    text = vm.tr("settings.languageDesc"),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )

                val effectiveLoc = LocalCantiquesLocale.current
                val langOptions = listOf(
                    Triple("system", vm.tr("settings.languageSystem"), effectiveLoc.uppercase()),
                ) + ThemeTokens.uiLocales.map { Triple(it.code, it.nativeLabel, it.englishLabel) }
                val langCols = if (adaptive.twoColumnCards) 3 else 2

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    langOptions.chunked(langCols).forEach { rowOptions ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowOptions.forEach { (code, primary, secondary) ->
                                val active = preferences.uiLanguage == code
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 54.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { vm.updatePreferences { it.copy(uiLanguage = code) } },
                                    color = if (active) colors.accentPrimarySoft else colors.bgPageAlt,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) colors.accentPrimary else colors.borderSoft,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = primary,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (active) colors.accentPrimary else colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = secondary,
                                            fontSize = 11.sp,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            repeat(langCols - rowOptions.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                if (effectiveLoc != "fr") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.bgPageAlt,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.borderSoft),
                    ) {
                        Text(
                            text = vm.tr("settings.languagePartialNotice"),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        }
    }

    val displayComfortCard: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = colors.bgElevated,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, colors.borderSoft),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (adaptive.isUltraCompact) 14.dp else 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = vm.tr("settings.displayTitle"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )

                // Interface Typography selector: PWA font vs Device system font
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = vm.tr("settings.uiFontTitle").uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary,
                    )
                    Text(
                        text = vm.tr("settings.uiFontDesc"),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    val uiFontOptions = listOf(
                        Triple("pwa", vm.tr("settings.uiFontPwa"), vm.tr("settings.uiFontPwaDesc")),
                        Triple("system", vm.tr("settings.uiFontSystem"), vm.tr("settings.uiFontSystemDesc")),
                    )
                    if (adaptive.isUltraCompact) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiFontOptions.forEach { (id, title, desc) ->
                                val active = preferences.uiFont == id
                                val previewFonts = fontsFor(id)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 58.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { vm.updatePreferences { it.copy(uiFont = id) } },
                                    color = if (active) colors.accentPrimarySoft else colors.bgPageAlt,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) colors.accentPrimary else colors.borderSoft,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = title,
                                            fontFamily = previewFonts.display,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = if (active) colors.accentPrimary else colors.textPrimary,
                                        )
                                        Text(
                                            text = desc,
                                            fontFamily = previewFonts.ui,
                                            fontSize = 11.sp,
                                            lineHeight = 14.sp,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            uiFontOptions.forEach { (id, title, desc) ->
                                val active = preferences.uiFont == id
                                val previewFonts = fontsFor(id)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 68.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { vm.updatePreferences { it.copy(uiFont = id) } },
                                    color = if (active) colors.accentPrimarySoft else colors.bgPageAlt,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) colors.accentPrimary else colors.borderSoft,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = title,
                                            fontFamily = previewFonts.display,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = if (active) colors.accentPrimary else colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = desc,
                                            fontFamily = previewFonts.ui,
                                            fontSize = 11.sp,
                                            lineHeight = 14.sp,
                                            color = colors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.borderSoft)

                PwaReaderComfortPanel(
                    vm = vm,
                    preferences = preferences,
                )
            }
        }
    }

    val backupCard: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = colors.bgElevated,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, colors.borderSoft),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (adaptive.isUltraCompact) 14.dp else 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = vm.tr("settings.backupTitle"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = vm.tr("settings.backupDesc"),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                if (adaptive.isUltraCompact) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp),
                            shape = RoundedCornerShape(12.dp),
                            onClick = { exportLauncher.launch("cantiques-eujc-sauvegarde.json") },
                        ) {
                            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(vm.tr("settings.exportJson"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp),
                            shape = RoundedCornerShape(12.dp),
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(vm.tr("settings.importJson"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp),
                            shape = RoundedCornerShape(12.dp),
                            onClick = { exportLauncher.launch("cantiques-eujc-sauvegarde.json") },
                        ) {
                            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(vm.tr("settings.exportJson"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp),
                            shape = RoundedCornerShape(12.dp),
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(vm.tr("settings.importJson"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                OutlinedButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp),
                    shape = RoundedCornerShape(12.dp),
                    onClick = onNavigateHistory,
                ) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(vm.tr("home.fullHistory"))
                }
            }
        }
    }

    val audioStorageCard: @Composable () -> Unit = {
        val storage = audioState.storageStats
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = colors.bgElevated,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, colors.borderSoft),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (adaptive.isUltraCompact) 14.dp else 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Headphones,
                        contentDescription = null,
                        tint = colors.accentTeal,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = vm.tr("audio.settingsTitle"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                }
                Text(
                    text = vm.tr(
                        "audio.settingsDesc",
                        mapOf(
                            "offlineCount" to storage.offlineCount,
                            "offlineSize" to formatStorageSize(storage.offlineBytes),
                            "cacheSize" to formatStorageSize(storage.streamCacheBytes),
                        ),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                OutlinedButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp),
                    enabled = storage.streamCacheBytes > 0L,
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                        vm.audioController.clearStreamCache {
                            Toast.makeText(
                                context,
                                vm.t("audio.cacheClearedToast"),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(vm.tr("audio.clearStreamCache"))
                }
                if (storage.offlineCount > 0 || storage.streamCacheBytes > 0L) {
                    OutlinedButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(12.dp),
                        onClick = {
                            vm.audioController.clearAllAudioStorage {
                                Toast.makeText(
                                    context,
                                    vm.t("audio.allClearedToast"),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(vm.tr("audio.clearAllAudio"))
                    }
                }
            }
        }
    }

    val otaAboutCard: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = colors.bgElevated,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, colors.borderSoft),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (adaptive.isUltraCompact) 14.dp else 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Application & Mises à jour",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) · ${BuildConfig.ENV_NAME}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                val s = stats
                if (s != null) {
                    Text(
                        text = "${s.uniqueHymns} cantiques · ${s.activeCategories} recueils · Hors ligne natif",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                    )
                }

                val avail = otaState.checkResult as? OtaCheckResult.UpdateAvailable
                if (avail != null) {
                    OtaUpdateBanner(
                        otaState = otaState,
                        onInstallClick = { vm.downloadAndInstallUpdate(avail.manifest) },
                        onDismiss = { vm.dismissUpdateBanner(avail.manifest.versionCode) },
                        allowDismiss = false,
                    )
                }
                if (BuildConfig.ENABLE_SELF_UPDATE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val statusText = when (val res = otaState.checkResult) {
                            OtaCheckResult.UpToDate -> "Application à jour"
                            OtaCheckResult.NotConfigured -> "Canal OTA non configuré"
                            is OtaCheckResult.UpdateAvailable -> "Mise à jour prête : v${res.manifest.versionName}"
                            is OtaCheckResult.Error -> "Vérification impossible (${res.message})"
                            else -> if (otaState.checking) "Vérification en cours…" else "Canal OTA Supabase"
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            enabled = !otaState.checking,
                            shape = RoundedCornerShape(12.dp),
                            onClick = { vm.checkForUpdates(silent = false) },
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Vérifier")
                        }
                    }
                }

                OutlinedButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp),
                    shape = RoundedCornerShape(12.dp),
                    onClick = { vm.openReportCustomTab(context, scope = "global") },
                ) {
                    Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(vm.tr("more.report"))
                }
            }
        }
    }

    AdaptiveCenteredBox(
        maxWidth = if (adaptive.screenWidthDp >= 840) 1120.dp else 760.dp,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "settings_header") {
                PwaSubScreenHeader(
                    title = vm.tr("settings.title"),
                    subtitle = vm.tr("settings.subtitle"),
                    onBack = onBack,
                    backContentDescription = vm.tr("nav.more"),
                )
            }

            if (adaptive.screenWidthDp >= 840) {
                item(key = "settings_bento") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            languageCard()
                            displayComfortCard()
                        }
                        Column(
                            modifier = Modifier.weight(0.9f),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            backupCard()
                            audioStorageCard()
                            otaAboutCard()
                        }
                    }
                }
            } else {
                item(key = "language_card") { languageCard() }
                item(key = "display_comfort_card") { displayComfortCard() }
                item(key = "backup_card") { backupCard() }
                item(key = "audio_storage_card") { audioStorageCard() }
                item(key = "ota_about_card") { otaAboutCard() }
            }
        }
    }
}
