package com.eujc.cantiques.feature

import android.app.Activity
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eujc.cantiques.CantiquesAppViewModel
import com.eujc.cantiques.core.audio.AudioTrackContext
import com.eujc.cantiques.core.design.AdaptiveCenteredBox
import com.eujc.cantiques.core.design.LocalCantiquesColors
import com.eujc.cantiques.core.design.LocalCantiquesFonts
import com.eujc.cantiques.core.design.ThemeTokens
import com.eujc.cantiques.core.design.readerFontFamilyFor
import com.eujc.cantiques.core.design.rememberAdaptiveLayoutSpec
import com.eujc.cantiques.core.model.CanonicalCorpus
import com.eujc.cantiques.core.model.Hymn
import com.eujc.cantiques.core.model.asCleanString
import com.eujc.cantiques.core.text.canonicalLanguageCode
import com.eujc.cantiques.core.text.canonicalLanguageLabel
import com.eujc.cantiques.core.text.computeAllRouteKeys
import com.eujc.cantiques.core.text.findHymnInCorpus
import com.eujc.cantiques.ui.HymnAudioPlayerCard
import com.eujc.cantiques.ui.PwaReaderComfortPanel
import com.eujc.cantiques.ui.ReaderComfortBottomSheet
import com.eujc.cantiques.ui.ShareHymnBottomSheet
import com.eujc.cantiques.ui.isPlayableAudioTrack

@Composable
fun HymnReaderScreen(
    vm: CantiquesAppViewModel,
    categoryId: String,
    routeKey: String,
    initialLang: String? = null,
    onBack: () -> Unit,
    onRedirectHymn: (String, String) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenSearch: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalCantiquesColors.current
    val adaptive = rememberAdaptiveLayoutSpec()
    val catalog by vm.catalog.collectAsState()
    val preferences by vm.preferences.collectAsState()
    val favorites by vm.favorites.collectAsState()
    val preferredLang by vm.preferredHymnLang.collectAsState()
    val audioState by vm.audioState.collectAsState()

    var corpus by remember(categoryId) { mutableStateOf<CanonicalCorpus?>(null) }
    var loading by remember(categoryId) { mutableStateOf(true) }
    var selectedVersionIdx by rememberSaveable(categoryId, routeKey) { mutableIntStateOf(0) }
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

    LaunchedEffect(hymn?.id, initialLang) {
        val current = hymn ?: return@LaunchedEffect
        val targetLang = initialLang?.takeIf { it.isNotBlank() }?.let(::canonicalLanguageCode) ?: preferredLang
        val prefIdx = targetLang?.let { pref ->
            current.versions.indexOfFirst { canonicalLanguageCode(it.language.code) == pref }
        } ?: -1
        selectedVersionIdx = if (prefIdx >= 0) prefIdx else 0
        vm.recordRecent(current.id, categoryId)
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

    val categoryMeta = remember(catalog, categoryId) {
        catalog?.categories?.firstOrNull { it.id == categoryId }
    }
    val fallbackCategoryLabel = vm.tr("hymn.categoryFallback")
    val categoryShortLabel = remember(categoryMeta, corpus, categoryId, fallbackCategoryLabel) {
        categoryMeta?.shortLabel?.takeIf { it.isNotBlank() }
            ?: categoryMeta?.title?.takeIf { it.isNotBlank() }
            ?: corpus?.taxonomy?.categoryLabel
            ?: fallbackCategoryLabel
    }
    val categoryLabel = remember(categoryMeta, corpus, categoryId, fallbackCategoryLabel) {
        categoryMeta?.title?.takeIf { it.isNotBlank() }
            ?: categoryMeta?.label?.takeIf { it.isNotBlank() }
            ?: corpus?.taxonomy?.categoryLabel
            ?: fallbackCategoryLabel
    }

    val rawHymns = corpus?.hymns.orEmpty()
    val orderedHymns = remember(rawHymns) {
        rawHymns.sortedBy { it.versions.firstOrNull()?.source?.position ?: 9999 }
    }
    val routeKeyById = remember(rawHymns) { computeAllRouteKeys(rawHymns) }
    val currentIdx = remember(orderedHymns, hymn?.id) {
        if (hymn == null) -1 else orderedHymns.indexOfFirst { it.id == hymn.id }
    }
    val prevHymn = if (currentIdx > 0) orderedHymns[currentIdx - 1] else null
    val nextHymn = if (currentIdx >= 0 && currentIdx < orderedHymns.lastIndex) orderedHymns[currentIdx + 1] else null

    val isFavorite = remember(favorites, hymn?.id) {
        hymn != null && favorites.any { it.id == hymn.id }
    }

    val version = hymn?.versions?.getOrNull(selectedVersionIdx) ?: hymn?.versions?.firstOrNull()
    val versionAudioTracks = remember(hymn?.id, version?.id) {
        if (hymn == null || version == null) emptyList()
        else {
            val verLang = canonicalLanguageCode(version.language.code)
            val fromVer = version.audio.filter(::isPlayableAudioTrack)
            val fromHymn = hymn.audio.filter { track ->
                isPlayableAudioTrack(track) &&
                    (track.languageCode.isNullOrBlank() || canonicalLanguageCode(track.languageCode) == verLang)
            }
            (fromVer + fromHymn).distinctBy { it.id.ifBlank { it.url } }
        }
    }
    val allPlayableHymnTracks = remember(hymn?.id) {
        if (hymn == null) emptyList()
        else (hymn.audio + hymn.versions.flatMap { it.audio })
            .filter(::isPlayableAudioTrack)
            .distinctBy { it.id.ifBlank { it.url } }
    }
    val otherAudioVersions = remember(hymn?.id, version?.id) {
        if (hymn == null || version == null) emptyList()
        else hymn.versions.mapIndexedNotNull { idx, v ->
            if (v.id == version.id) return@mapIndexedNotNull null
            val vLang = canonicalLanguageCode(v.language.code)
            val hasOwn = v.audio.any(::isPlayableAudioTrack) ||
                hymn.audio.any {
                    isPlayableAudioTrack(it) &&
                        !it.languageCode.isNullOrBlank() &&
                        canonicalLanguageCode(it.languageCode) == vLang
                }
            if (hasOwn) idx to v else null
        }
    }

    LaunchedEffect(allPlayableHymnTracks) {
        if (allPlayableHymnTracks.isNotEmpty()) {
            vm.audioController.syncDownloadedStateForTracks(allPlayableHymnTracks)
        }
    }

    val readerFontFamily = readerFontFamilyFor(preferences.font)
    val lyricSizeSp = (ThemeTokens.Typography.LYRICS_BASE_SIZE_SP * preferences.textScale).sp
    val lyricLineHeightSp =
        (ThemeTokens.Typography.LYRICS_BASE_SIZE_SP * preferences.textScale * ThemeTokens.Typography.LYRICS_LINE_HEIGHT_RATIO).sp

    Scaffold(
        containerColor = colors.bgPage,
        topBar = {
            Surface(
                color = colors.bgPageTranslucent,
                shadowElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .displayCutoutPadding(),
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1120.dp)
                                .heightIn(min = 56.dp)
                                .padding(horizontal = adaptive.horizontalPadding, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button, onClick = onBack)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = vm.tr("category.backToLibrary"),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = categoryShortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // Wake Lock toggle pill (matching HymnPage.tsx)
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .semantics { selected = preferences.keepScreenOn }
                                    .clickable(role = Role.Button) {
                                        val next = !preferences.keepScreenOn
                                        vm.updatePreferences { it.copy(keepScreenOn = next) }
                                        Toast.makeText(
                                            context,
                                            vm.t(if (next) "hymn.wakeLockOnToast" else "hymn.wakeLockOffToast"),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    },
                                color = if (preferences.keepScreenOn) colors.accentBrassSoft else colors.bgPageAlt,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (preferences.keepScreenOn) {
                                        colors.accentBrassBright.copy(alpha = 0.35f)
                                    } else {
                                        colors.borderSoft
                                    },
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Smartphone,
                                        contentDescription = vm.tr("hymn.keepScreenOn"),
                                        tint = if (preferences.keepScreenOn) colors.accentBrass else colors.textSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    if (!adaptive.isUltraCompact) {
                                        Text(
                                            text = vm.tr(
                                                if (preferences.keepScreenOn) "hymn.screenActive" else "hymn.screenAuto",
                                            ),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (preferences.keepScreenOn) colors.accentBrass else colors.textSecondary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = onOpenSearch,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = vm.tr("nav.search"),
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(20.dp),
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
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Flag,
                                        contentDescription = vm.tr("hymn.reportAction"),
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = colors.borderSoft)
                }
            }
        },
        bottomBar = {
            if (hymn != null && version != null && !adaptive.useTwoPaneReader) {
                Surface(
                    color = colors.bgPageTranslucent,
                    shadowElevation = 0.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .displayCutoutPadding(),
                    ) {
                        HorizontalDivider(color = colors.borderSoft)
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 640.dp)
                                    .heightIn(min = if (adaptive.isUltraCompact) 56.dp else 60.dp)
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                            WorshipBarAction(
                                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                                label = vm.tr("hymn.prev"),
                                enabled = prevHymn != null,
                                active = false,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    if (prevHymn != null) {
                                        val targetKey = routeKeyById[prevHymn.id] ?: prevHymn.id
                                        onRedirectHymn(categoryId, targetKey)
                                    }
                                },
                            )
                            WorshipBarAction(
                                icon = if (isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                                label = vm.tr("hymn.favorite"),
                                enabled = true,
                                active = isFavorite,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val nextFav = !isFavorite
                                    vm.toggleFavorite(hymn.id, categoryId)
                                    Toast.makeText(
                                        context,
                                        vm.t(if (nextFav) "hymn.favAddedToast" else "hymn.favRemovedToast"),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                            )
                            WorshipBarAction(
                                icon = Icons.Outlined.Share,
                                label = vm.tr("hymn.share"),
                                enabled = true,
                                active = false,
                                modifier = Modifier.weight(1f),
                                onClick = { showShareSheet = true },
                            )
                            WorshipBarAction(
                                icon = Icons.Outlined.Tune,
                                label = vm.tr("hymn.comfort"),
                                enabled = true,
                                active = false,
                                modifier = Modifier.weight(1f),
                                onClick = { showComfortSheet = true },
                            )
                            WorshipBarAction(
                                icon = Icons.AutoMirrored.Outlined.ArrowForward,
                                label = vm.tr("hymn.next"),
                                enabled = nextHymn != null,
                                active = false,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    if (nextHymn != null) {
                                        val targetKey = routeKeyById[nextHymn.id] ?: nextHymn.id
                                        onRedirectHymn(categoryId, targetKey)
                                    }
                                },
                            )
                        }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        if (loading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = colors.accentPrimary)
            }
        } else if (hymn == null || version == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = vm.tr("hymn.notFound"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onOpenCategory(categoryId) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary),
                        ) {
                            Text(vm.tr("hymn.viewCategory"))
                        }
                        OutlinedButton(
                            onClick = onOpenSearch,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(vm.tr("nav.search"))
                        }
                    }
                }
            }
        } else {
            val editorialSheet: @Composable () -> Unit = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.bgElevated,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, colors.borderSoft),
                    shadowElevation = if (colors.isDark) 0.dp else 1.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (adaptive.isUltraCompact) 14.dp else 20.dp,
                                vertical = if (adaptive.isUltraCompact) 20.dp else 24.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                            // Header: tracked N°, Serif title, Language · Category, language switcher
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val num = version.source?.number.asCleanString()
                                if (num != null) {
                                    Text(
                                        text = "N° $num",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.8.sp,
                                        color = colors.accentPrimary,
                                    )
                                }

                                Text(
                                    text = version.title ?: hymn.title,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = colors.textPrimary,
                                )

                                val langLabel = canonicalLanguageLabel(version.language.code, version.language.label)
                                Text(
                                    text = "$langLabel · $categoryLabel",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )

                                if (hymn.versions.size > 1) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(top = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        hymn.versions.forEachIndexed { idx, v ->
                                            val active = idx == selectedVersionIdx
                                            Surface(
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .semantics { selected = active }
                                                    .clickable(role = Role.Tab) {
                                                        selectedVersionIdx = idx
                                                        vm.setPreferredHymnLang(canonicalLanguageCode(v.language.code))
                                                    },
                                                color = if (active) colors.accentPrimary else colors.bgPageAlt,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (active) colors.accentPrimary else colors.borderSoft,
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = canonicalLanguageLabel(v.language.code, v.language.label),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (active) colors.textInverse else colors.textSecondary,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(top = 10.dp),
                                    color = colors.borderSoft,
                                )
                            }

                            if (versionAudioTracks.isNotEmpty()) {
                                val resolvedRouteKey = routeKeyById[hymn.id] ?: routeKey
                                val trackContext = AudioTrackContext(
                                    hymnId = hymn.id,
                                    hymnTitle = version.title?.takeIf { it.isNotBlank() } ?: hymn.title,
                                    hymnNumber = version.source?.number.asCleanString(),
                                    categoryId = categoryId,
                                    routeKey = resolvedRouteKey,
                                    versionId = version.id,
                                    languageCode = canonicalLanguageCode(version.language.code),
                                    languageLabel = canonicalLanguageLabel(version.language.code, version.language.label),
                                )
                                HymnAudioPlayerCard(
                                    vm = vm,
                                    tracks = versionAudioTracks,
                                    trackContext = trackContext,
                                    audioState = audioState,
                                )
                            } else if (otherAudioVersions.isNotEmpty()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = colors.bgPageAlt,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, colors.borderSoft),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Headphones,
                                            contentDescription = null,
                                            tint = colors.accentTeal,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = vm.tr("audio.otherVersionHint"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                        )
                                        otherAudioVersions.forEach { (idx, v) ->
                                            Surface(
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable(role = Role.Button) {
                                                        selectedVersionIdx = idx
                                                        vm.setPreferredHymnLang(canonicalLanguageCode(v.language.code))
                                                    },
                                                color = colors.accentTealSoft,
                                                shape = RoundedCornerShape(10.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = canonicalLanguageLabel(v.language.code, v.language.label),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = colors.accentTeal,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Lyrics Blocks in canonical order
                            var verseCounter = 0
                            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                                version.content.forEach { block ->
                                    val cleanLines = block.lines.map { it.trim() }.filter { it.isNotEmpty() }
                                    if (cleanLines.isEmpty()) return@forEach

                                    when (block.type) {
                                        "refrain" -> {
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                color = colors.accentBrassSoft,
                                                shape = RoundedCornerShape(16.dp),
                                                border = BorderStroke(
                                                    1.dp,
                                                    colors.accentBrassBright.copy(alpha = 0.28f),
                                                ),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = vm.tr("hymn.refrain").uppercase(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.accentBrass,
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
                                        "comment" -> {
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
                                                        text = vm.tr("hymn.note").uppercase(),
                                                        style = MaterialTheme.typography.labelSmall,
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
                                        else -> {
                                            verseCounter++
                                            val gutterLabel = if (block.type == "verse") {
                                                block.number.asCleanString() ?: verseCounter.toString()
                                            } else {
                                                null
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(
                                                    if (adaptive.isUltraCompact) 8.dp else 10.dp,
                                                ),
                                            ) {
                                                if (gutterLabel != null) {
                                                    Text(
                                                        text = "$gutterLabel.",
                                                        modifier = Modifier
                                                            .width(if (adaptive.isUltraCompact) 22.dp else 28.dp)
                                                            .padding(top = 2.dp),
                                                        textAlign = TextAlign.End,
                                                        fontFamily = LocalCantiquesFonts.current.ui,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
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

                            // Inside-card Report Footer
                            HorizontalDivider(color = colors.borderSoft)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = vm.tr("hymn.reportPrompt"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textTertiary,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = {
                                        vm.openReportCustomTab(
                                            context = context,
                                            scope = "cantique",
                                            categoryId = categoryId,
                                            hymnId = hymn.id,
                                            versionId = version.id,
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Flag,
                                        contentDescription = null,
                                        tint = colors.accentPrimary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = vm.tr("hymn.reportAction"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accentPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

            if (adaptive.useTwoPaneReader) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .displayCutoutPadding(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1160.dp)
                            .fillMaxHeight(),
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
                        ) {
                            item(key = "editorial_sheet_${hymn.id}_${version.id}") {
                                AdaptiveCenteredBox(maxWidth = 680.dp) {
                                    editorialSheet()
                                }
                            }
                        }

                        VerticalDivider(color = colors.borderSoft)

                        Column(
                            modifier = Modifier
                                .width(340.dp)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            // Quick Actions & Prev/Next Card
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.bgElevated,
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.dp, colors.borderSoft),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = vm.tr("hymn.desktopRailActions").uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary,
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedButton(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            enabled = prevHymn != null,
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            onClick = {
                                                if (prevHymn != null) {
                                                    val targetKey = routeKeyById[prevHymn.id] ?: prevHymn.id
                                                    onRedirectHymn(categoryId, targetKey)
                                                }
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(vm.tr("hymn.prev"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            enabled = nextHymn != null,
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            onClick = {
                                                if (nextHymn != null) {
                                                    val targetKey = routeKeyById[nextHymn.id] ?: nextHymn.id
                                                    onRedirectHymn(categoryId, targetKey)
                                                }
                                            },
                                        ) {
                                            Text(vm.tr("hymn.next"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Spacer(Modifier.width(5.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .semantics { selected = isFavorite }
                                                .clickable(role = Role.Button) {
                                                    val nextFav = !isFavorite
                                                    vm.toggleFavorite(hymn.id, categoryId)
                                                    Toast.makeText(
                                                        context,
                                                        vm.t(if (nextFav) "hymn.favAddedToast" else "hymn.favRemovedToast"),
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                },
                                            color = if (isFavorite) colors.accentBrassSoft else colors.bgPageAlt,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isFavorite) colors.accentBrassBright.copy(alpha = 0.35f) else colors.borderSoft,
                                            ),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                            ) {
                                                Icon(
                                                    imageVector = if (isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                                                    contentDescription = null,
                                                    tint = if (isFavorite) colors.accentBrass else colors.textSecondary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    text = vm.tr("hymn.favorite"),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isFavorite) colors.accentBrass else colors.textPrimary,
                                                    maxLines = 1,
                                                )
                                            }
                                        }

                                        OutlinedButton(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            onClick = { showShareSheet = true },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Share,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(vm.tr("hymn.share"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }

                            // Inline Reading Comfort Card
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.bgElevated,
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.dp, colors.borderSoft),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = vm.tr("prefs.sheetTitle").uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary,
                                    )
                                    PwaReaderComfortPanel(
                                        vm = vm,
                                        preferences = preferences,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .displayCutoutPadding(),
                    contentPadding = PaddingValues(
                        horizontal = if (adaptive.isUltraCompact) 10.dp else adaptive.horizontalPadding,
                        vertical = 16.dp,
                    ),
                ) {
                    item(key = "editorial_sheet_${hymn.id}_${version.id}") {
                        AdaptiveCenteredBox(maxWidth = 680.dp) {
                            editorialSheet()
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
private fun WorshipBarAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = LocalCantiquesColors.current
    val tint = if (active) colors.accentBrass else colors.textSecondary
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.32f)
            .clip(RoundedCornerShape(12.dp))
            .semantics { selected = active }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}