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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.eujc.cantiques.BuildConfig
import com.eujc.cantiques.CantiquesAppViewModel
import com.eujc.cantiques.core.data.OtaCheckResult
import com.eujc.cantiques.core.design.LocalCantiquesColors
import com.eujc.cantiques.core.design.ThemeTokens
import com.eujc.cantiques.ui.HymnListCard
import com.eujc.cantiques.ui.OtaUpdateBanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun FavoritesScreen(
    vm: CantiquesAppViewModel,
    onNavigateHymn: (String, String) -> Unit,
    onNavigateLibrary: () -> Unit,
) {
    val colors = LocalCantiquesColors.current
    val catalog by vm.catalog.collectAsState()
    val searchIndex by vm.searchIndex.collectAsState()
    val favorites by vm.favorites.collectAsState()

    val indexById = remember(searchIndex) { searchIndex?.items?.associateBy { it.id }.orEmpty() }
    val categoryMap = remember(catalog) { catalog?.categories?.associateBy { it.id }.orEmpty() }

    val resolved = remember(favorites, indexById) {
        favorites.mapNotNull { ref -> indexById[ref.id] }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = vm.t("favorites.title"),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
            )
            if (resolved.isNotEmpty()) {
                TextButton(onClick = { vm.clearFavorites() }) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(vm.t("favorites.clearAll"))
                }
            }
        }

        if (resolved.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = vm.t("favorites.emptyTitle"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = vm.t("favorites.emptyDesc"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    Button(
                        onClick = onNavigateLibrary,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary),
                    ) {
                        Text(vm.t("nav.library"))
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(resolved, key = { it.id }) { item ->
                    val catLabel = categoryMap[item.primaryCategory]?.label ?: item.primaryCategory
                    HymnListCard(
                        number = item.number.ifBlank { null },
                        title = item.title,
                        subtitle = catLabel,
                        isFavorite = true,
                        onToggleFavorite = { vm.toggleFavorite(item.id, item.primaryCategory) },
                        onClick = { onNavigateHymn(item.primaryCategory, item.routeKey) },
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    vm: CantiquesAppViewModel,
    onNavigateHymn: (String, String) -> Unit,
) {
    val colors = LocalCantiquesColors.current
    val catalog by vm.catalog.collectAsState()
    val searchIndex by vm.searchIndex.collectAsState()
    val recents by vm.recents.collectAsState()
    val favorites by vm.favorites.collectAsState()

    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }
    val indexById = remember(searchIndex) { searchIndex?.items?.associateBy { it.id }.orEmpty() }
    val categoryMap = remember(catalog) { catalog?.categories?.associateBy { it.id }.orEmpty() }

    val resolved = remember(recents, indexById) {
        recents.mapNotNull { ref -> indexById[ref.id] }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = vm.t("history.title"),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
            )
            if (resolved.isNotEmpty()) {
                TextButton(onClick = { vm.clearRecents() }) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(vm.t("favorites.clearAll"))
                }
            }
        }

        if (resolved.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = vm.t("history.emptyTitle"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textSecondary,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(resolved, key = { it.id }) { item ->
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
}

@Composable
fun SettingsScreen(
    vm: CantiquesAppViewModel,
    onNavigateHistory: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalCantiquesColors.current
    val scope = rememberCoroutineScope()
    val preferences by vm.preferences.collectAsState()
    val stats by vm.stats.collectAsState()
    val otaState by vm.otaState.collectAsState()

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
                if (ok) "Sauvegarde exportée." else "Erreur lors de l'export.",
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
                if (ok) "Sauvegarde importée." else "Fichier JSON invalide.",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "settings_title") {
            Text(
                text = vm.t("settings.title"),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
            )
        }

        // Theme & Comfort Card
        item(key = "comfort_card") {
            Surface(
                color = colors.bgElevated,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.borderSoft),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = vm.t("prefs.appearance"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            "system" to vm.t("theme.system"),
                            "light" to vm.t("theme.light"),
                            "dark" to vm.t("theme.dark"),
                        ).forEach { (id, label) ->
                            val active = preferences.theme == id
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { vm.updatePreferences { it.copy(theme = id) } },
                                color = if (active) colors.accentPrimary else colors.bgPageAlt,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) colors.textInverse else colors.textPrimary,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = vm.t("prefs.textSize"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeTokens.Typography.textScales.forEach { scale ->
                            val active = kotlin.math.abs(preferences.textScale - scale.multiplier) < 0.02f
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        vm.updatePreferences { it.copy(textScale = scale.multiplier) }
                                    },
                                color = if (active) colors.accentPrimary else colors.bgPageAlt,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                    Text(
                                        text = scale.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) colors.textInverse else colors.textPrimary,
                                        maxLines = 1,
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
                        Text(
                            text = vm.t("hymn.keepScreenOn"),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                        )
                        Switch(
                            checked = preferences.keepScreenOn,
                            onCheckedChange = { checked ->
                                vm.updatePreferences { it.copy(keepScreenOn = checked) }
                            },
                        )
                    }
                }
            }
        }

        // Language selector
        item(key = "language_card") {
            Surface(
                color = colors.bgElevated,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.borderSoft),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = vm.t("settings.languageTitle"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    val locales = listOf("system" to vm.t("theme.system")) +
                        ThemeTokens.uiLocales.map { it.code to it.nativeLabel }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        locales.chunked(3).forEach { rowLocales ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowLocales.forEach { (code, label) ->
                                    val active = preferences.uiLanguage == code
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                vm.updatePreferences { it.copy(uiLanguage = code) }
                                            },
                                        color = if (active) colors.accentPrimary else colors.bgPageAlt,
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (active) colors.textInverse else colors.textPrimary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Backup & History card
        item(key = "backup_card") {
            Surface(
                color = colors.bgElevated,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.borderSoft),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = vm.t("settings.backupTitle"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            onClick = { exportLauncher.launch("cantiques-eujc-sauvegarde.json") },
                        ) {
                            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(vm.t("settings.exportJson"))
                        }
                        OutlinedButton(
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(vm.t("settings.importJson"))
                        }
                    }
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        onClick = onNavigateHistory,
                    ) {
                        Text(vm.t("home.fullHistory"))
                    }
                }
            }
        }

        // OTA Updates + Version + Report
        item(key = "ota_about_card") {
            Surface(
                color = colors.bgElevated,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.borderSoft),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Application & Mises à jour",
                        style = MaterialTheme.typography.titleMedium,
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
                            text = "${s.uniqueHymns} cantiques · ${s.activeCategories} recueils",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textTertiary,
                        )
                    }

                    val avail = otaState.checkResult as? OtaCheckResult.UpdateAvailable
                    if (avail != null) {
                        OtaUpdateBanner(
                            otaState = otaState,
                            onInstallClick = { vm.downloadAndInstallUpdate(avail.manifest) },
                            onDismiss = { vm.dismissUpdateBanner(avail.manifest.versionCode) },
                        )
                    } else if (BuildConfig.ENABLE_SELF_UPDATE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val statusText = when (val res = otaState.checkResult) {
                                OtaCheckResult.UpToDate -> "Application à jour"
                                OtaCheckResult.NotConfigured -> "Canal OTA non configuré"
                                is OtaCheckResult.Error -> "Vérification impossible (${res.message})"
                                else -> if (otaState.checking) "Vérification en cours…" else "Canal OTA Supabase"
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                enabled = !otaState.checking,
                                onClick = { vm.checkForUpdates(silent = false) },
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Vérifier")
                            }
                        }
                    }

                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        onClick = { vm.openReportCustomTab(context, scope = "global") },
                    ) {
                        Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(vm.t("more.report"))
                    }
                }
            }
        }
    }
}
