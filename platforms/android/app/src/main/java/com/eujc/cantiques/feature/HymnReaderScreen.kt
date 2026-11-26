package com.eujc.cantiques.feature

import android.app.Activity
import android.view.WindowManager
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eujc.cantiques.CantiquesAppViewModel
import com.eujc.cantiques.core.design.LocalCantiquesColors
import com.eujc.cantiques.core.design.ThemeTokens
import com.eujc.cantiques.core.model.CanonicalCorpus
import com.eujc.cantiques.core.model.Hymn
import com.eujc.cantiques.core.model.asCleanString
import com.eujc.cantiques.core.text.canonicalLanguageLabel
import com.eujc.cantiques.core.text.findHymnInCorpus
import com.eujc.cantiques.ui.ReaderComfortBottomSheet
import com.eujc.cantiques.ui.ShareHymnBottomSheet

@Composable
fun HymnReaderScreen(
    vm: CantiquesAppViewModel,
    categoryId: String,
    routeKey: String,
    onBack: () -> Unit,
    onRedirectHymn: (String, String) -> Unit,
    onOpenCategory: (String) -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalCantiquesColors.current
    val catalog by vm.catalog.collectAsState()
    val preferences by vm.preferences.collectAsState()
    val favorites by vm.favorites.collectAsState()

    var corpus by remember(categoryId) { mutableStateOf<CanonicalCorpus?>(null) }
    var loading by remember(categoryId) { mutableStateOf(true) }
    var selectedVersionIdx by remember(categoryId, routeKey) { mutableIntStateOf(0) }
    var showComfortSheet by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }

    LaunchedEffect(categoryId) {
        loading = true
        corpus = vm.loadCorpus(categoryId)
        loading = false
    }

    val lookup = remember(corpus, routeKey) {
        corpus?.let { findHymnInCorpus(it, routeKey) }
    }
    val hymn: Hymn? = lookup?.hymn

    LaunchedEffect(lookup) {
        val redir = lookup?.redirect
        if (redir != null && hymn == null) {
            onRedirectHymn(redir.toCategoryId ?: categoryId, redir.toHymnId)
        }
    }

    LaunchedEffect(hymn?.id) {
        if (hymn != null) {
            selectedVersionIdx = 0
            vm.recordRecent(hymn.id, categoryId)
        }
    }

    // Wake Lock via FLAG_KEEP_SCREEN_ON while reading
    DisposableEffect(preferences.keepScreenOn, context) {
        val window = (context as? Activity)?.window
        if (preferences.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val categoryLabel = remember(catalog, corpus, categoryId) {
        catalog?.categories?.firstOrNull { it.id == categoryId }?.label
            ?: corpus?.taxonomy?.categoryLabel
            ?: vm.t("hymn.categoryFallback")
    }

    val isFavorite = remember(favorites, hymn?.id) {
        hymn != null && favorites.any { it.id == hymn.id }
    }

    val version = hymn?.versions?.getOrNull(selectedVersionIdx) ?: hymn?.versions?.firstOrNull()

    val readerFontFamily = when (preferences.font) {
        "lora" -> FontFamily.Serif
        else -> FontFamily.SansSerif
    }
    val lyricSizeSp = (ThemeTokens.Typography.LYRICS_BASE_SIZE_SP * preferences.textScale).sp
    val lyricLineHeightSp = (ThemeTokens.Typography.LYRICS_BASE_SIZE_SP * preferences.textScale * ThemeTokens.Typography.LYRICS_LINE_HEIGHT_RATIO).sp

    Scaffold(
        containerColor = colors.bgPage,
        topBar = {
            Surface(
                color = colors.bgPage.copy(alpha = 0.96f),
                shadowElevation = 0.dp,
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = vm.t("category.backToLibrary"))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = categoryLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = version?.title ?: hymn?.title ?: vm.t("hymn.loading"),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (hymn != null && version != null) {
                            IconButton(
                                onClick = {
                                    vm.openReportCustomTab(
                                        context = context,
                                        scope = "cantique",
                                        categoryId = categoryId,
                                        hymnId = hymn.id,
                                        versionId = version.id,
                                    )
                                },
                            ) {
                                Icon(
                                    Icons.Outlined.Flag,
                                    contentDescription = vm.t("hymn.reportAction"),
                                    tint = colors.textSecondary,
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = colors.borderSoft)
                }
            }
        },
        bottomBar = {
            if (hymn != null && version != null) {
                Surface(
                    color = colors.bgElevated,
                    border = BorderStroke(1.dp, colors.borderSoft),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BottomBarAction(
                            icon = if (isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                            label = vm.t("hymn.favorite"),
                            active = isFavorite,
                            onClick = { vm.toggleFavorite(hymn.id, categoryId) },
                        )
                        BottomBarAction(
                            icon = Icons.Outlined.Tune,
                            label = vm.t("hymn.comfort"),
                            active = false,
                            onClick = { showComfortSheet = true },
                        )
                        BottomBarAction(
                            icon = Icons.Outlined.Share,
                            label = vm.t("hymn.share"),
                            active = false,
                            onClick = { showShareSheet = true },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        if (loading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else if (hymn == null || version == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = vm.t("hymn.notFound"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Button(onClick = { onOpenCategory(categoryId) }) {
                        Text(vm.t("hymn.viewCategory"))
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Header: Number, Title, Language & multi-version switcher
                item(key = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val num = version.source?.number.asCleanString()
                        val langLabel = canonicalLanguageLabel(version.language.code, version.language.label)
                        val metaLine = listOfNotNull(
                            num?.let { "N° $it" },
                            langLabel,
                            categoryLabel,
                        ).joinToString(" · ")
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentBrass,
                        )
                        Text(
                            text = version.title ?: hymn.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.textPrimary,
                        )

                        if (hymn.versions.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                hymn.versions.forEachIndexed { idx, v ->
                                    val active = idx == selectedVersionIdx
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedVersionIdx = idx },
                                        color = if (active) colors.accentPrimary else colors.bgElevated,
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) colors.accentPrimary else colors.borderStrong,
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = canonicalLanguageLabel(v.language.code, v.language.label),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (active) colors.textInverse else colors.textPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(top = 6.dp),
                            color = colors.borderSoft,
                        )
                    }
                }

                // Content blocks in canonical order
                var verseCounter = 0
                version.content.forEachIndexed { blkIdx, block ->
                    val cleanLines = block.lines.map { it.trim() }.filter { it.isNotEmpty() }
                    if (cleanLines.isEmpty()) return@forEachIndexed

                    if (block.type == "refrain") {
                        item(key = "blk_${blkIdx}_${block.id}") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.accentBrassSoft,
                                shape = RoundedCornerShape(16.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = vm.t("hymn.refrain"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accentBrass,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = cleanLines.joinToString("\n"),
                                        fontFamily = readerFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = lyricSizeSp,
                                        lineHeight = lyricLineHeightSp,
                                        color = colors.textPrimary,
                                    )
                                }
                            }
                        }
                    } else if (block.type == "comment") {
                        item(key = "blk_${blkIdx}_${block.id}") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.bgPageAlt,
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = vm.t("hymn.note"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textTertiary,
                                    )
                                    Text(
                                        text = cleanLines.joinToString("\n"),
                                        fontFamily = readerFontFamily,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = (lyricSizeSp.value * 0.92f).sp,
                                        lineHeight = (lyricLineHeightSp.value * 0.92f).sp,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        }
                    } else {
                        verseCounter++
                        val gutterLabel = if (block.type == "verse") {
                            block.number.asCleanString() ?: verseCounter.toString()
                        } else null

                        item(key = "blk_${blkIdx}_${block.id}") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                            ) {
                                if (gutterLabel != null) {
                                    Text(
                                        text = "$gutterLabel.",
                                        modifier = Modifier.width(34.dp),
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = lyricSizeSp,
                                        lineHeight = lyricLineHeightSp,
                                        color = colors.accentPrimary,
                                    )
                                }
                                Text(
                                    text = cleanLines.joinToString("\n"),
                                    modifier = Modifier.weight(1f),
                                    fontFamily = readerFontFamily,
                                    fontSize = lyricSizeSp,
                                    lineHeight = lyricLineHeightSp,
                                    color = colors.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComfortSheet) {
        ReaderComfortBottomSheet(
            vm = vm,
            preferences = preferences,
            onDismiss = { showComfortSheet = false },
        )
    }

    if (showShareSheet && hymn != null && version != null) {
        ShareHymnBottomSheet(
            vm = vm,
            hymn = hymn,
            version = version,
            categoryId = categoryId,
            categoryLabel = categoryLabel,
            routeKey = routeKey,
            fontPref = preferences.font,
            isDarkTheme = colors.isDark,
            onDismiss = { showShareSheet = false },
        )
    }
}

@Composable
private fun BottomBarAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalCantiquesColors.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) colors.accentBrass else colors.textPrimary,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) colors.accentBrass else colors.textSecondary,
            maxLines = 1,
        )
    }
}
