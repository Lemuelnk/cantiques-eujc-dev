package com.eujc.cantiques.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.eujc.cantiques.BuildConfig
import com.eujc.cantiques.CantiquesAppViewModel
import com.eujc.cantiques.OtaUiState
import com.eujc.cantiques.core.data.OtaCheckResult
import com.eujc.cantiques.core.design.LocalCantiquesColors
import com.eujc.cantiques.core.design.ThemeTokens
import com.eujc.cantiques.core.model.Hymn
import com.eujc.cantiques.core.model.HymnVersion
import com.eujc.cantiques.core.model.UserPreferences
import com.eujc.cantiques.core.model.asCleanString
import com.eujc.cantiques.core.share.ShareCardRenderer
import com.eujc.cantiques.core.text.buildHighlightedSegments
import com.eujc.cantiques.core.text.formatHymnPlainText
import kotlinx.coroutines.launch

@Composable
fun HighlightedText(
    text: String,
    query: String,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = LocalCantiquesColors.current.textPrimary,
    maxLines: Int = Int.MAX_VALUE,
) {
    val colors = LocalCantiquesColors.current
    val segments = remember(text, query) { buildHighlightedSegments(text, query) }
    val annotated = remember(segments, colors) {
        buildAnnotatedString {
            for (seg in segments) {
                if (seg.isMatch) {
                    withStyle(
                        SpanStyle(
                            background = colors.accentBrassSoft,
                            color = colors.accentBrass,
                            fontWeight = FontWeight.Bold,
                        ),
                    ) {
                        append(seg.text)
                    }
                } else {
                    append(seg.text)
                }
            }
        }
    }
    Text(
        text = annotated,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun HymnListCard(
    number: String?,
    title: String,
    subtitle: String,
    previewLine: String? = null,
    query: String = "",
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = LocalCantiquesColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = colors.bgElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.borderSoft),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!number.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.accentPrimarySoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = number,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                HighlightedText(
                    text = title,
                    query = query,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!previewLine.isNullOrBlank()) {
                    HighlightedText(
                        text = previewLine,
                        query = query,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textTertiary,
                        maxLines = 2,
                    )
                }
            }
            if (onToggleFavorite != null) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favori",
                        tint = if (isFavorite) colors.accentBrass else colors.textTertiary,
                    )
                }
            }
        }
    }
}

@Composable
fun OtaUpdateBanner(
    otaState: OtaUiState,
    onInstallClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val result = otaState.checkResult as? OtaCheckResult.UpdateAvailable ?: return
    if (otaState.dismissedManifestVersion == result.manifest.versionCode && !otaState.downloading) return

    val colors = LocalCantiquesColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.accentPrimarySoft,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.accentPrimary.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdate,
                        contentDescription = null,
                        tint = colors.accentPrimary,
                    )
                    Column {
                        Text(
                            text = "Mise à jour disponible : v${result.manifest.versionName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        if (result.manifest.releaseNotes.isNotBlank()) {
                            Text(
                                text = result.manifest.releaseNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (!otaState.downloading && !result.manifest.mandatory) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Ignorer",
                            tint = colors.textSecondary,
                        )
                    }
                }
            }

            if (otaState.downloading) {
                LinearProgressIndicator(
                    progress = { otaState.downloadProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.accentPrimary,
                )
                Text(
                    text = "Téléchargement… ${(otaState.downloadProgress * 100).toInt()} %",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(
                        onClick = onInstallClick,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary),
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Télécharger et installer")
                    }
                }
            }

            if (!otaState.installError.isNullOrBlank()) {
                Text(
                    text = otaState.installError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.statusError,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderComfortBottomSheet(
    vm: CantiquesAppViewModel,
    preferences: UserPreferences,
    onDismiss: () -> Unit,
) {
    val colors = LocalCantiquesColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bgSheet,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = vm.t("prefs.sheetTitle"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = vm.t("prefs.sheetSubtitle"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = vm.t("prefs.sheetClose"))
                }
            }

            // Theme selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = vm.t("prefs.appearance"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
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
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { vm.updatePreferences { it.copy(theme = id) } },
                            color = if (active) colors.accentPrimary else colors.bgPageAlt,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) colors.textInverse else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Text scale selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = vm.t("prefs.textSize"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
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
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    vm.updatePreferences { it.copy(textScale = scale.multiplier) }
                                },
                            color = if (active) colors.accentPrimary else colors.bgPageAlt,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                Text(
                                    text = scale.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) colors.textInverse else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Font family selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = vm.t("prefs.fontTitle"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "open-sans" to "Sans",
                        "lora" to "Serif",
                        "system" to vm.t("theme.system"),
                    ).forEach { (id, label) ->
                        val active = preferences.font == id
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { vm.updatePreferences { it.copy(font = id) } },
                            color = if (active) colors.accentPrimary else colors.bgPageAlt,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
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

            // Keep screen on switch
            Surface(
                color = colors.bgPageAlt,
                shape = RoundedCornerShape(14.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = vm.t("hymn.keepScreenOn"),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = if (preferences.keepScreenOn) vm.t("hymn.screenActive") else vm.t("hymn.screenAuto"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareHymnBottomSheet(
    vm: CantiquesAppViewModel,
    hymn: Hymn,
    version: HymnVersion,
    categoryId: String,
    categoryLabel: String,
    routeKey: String,
    fontPref: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalCantiquesColors.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var formatId by remember(version.id) { mutableStateOf(ShareCardRenderer.autoFormatFor(version)) }
    var themeId by remember(isDarkTheme) { mutableStateOf(if (isDarkTheme) "midnight" else "cream") }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var rendering by remember { mutableStateOf(true) }
    var copiedText by remember { mutableStateOf(false) }
    var copiedLink by remember { mutableStateOf(false) }

    val canonicalUrl = remember(categoryId, routeKey) {
        "${BuildConfig.PWA_BASE_URL}/cantique/$categoryId/$routeKey"
    }

    LaunchedEffect(hymn.id, version.id, formatId, themeId, fontPref) {
        rendering = true
        previewBitmap = runCatching {
            ShareCardRenderer.renderBitmap(context, hymn, version, formatId, themeId, fontPref)
        }.getOrNull()
        rendering = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bgSheet,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = vm.t("share.title"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = version.title ?: hymn.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = vm.t("share.close"))
                }
            }

            // Copy text & link buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    onClick = {
                        val text = formatHymnPlainText(hymn, version, categoryLabel, canonicalUrl)
                        copyToClipboard(context, "Cantique", text)
                        copiedText = true
                        Toast.makeText(context, vm.t("share.copiedLyricsToast"), Toast.LENGTH_SHORT).show()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                    Icon(
                        if (copiedText) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (copiedText) vm.t("share.copiedLyrics") else vm.t("share.copyLyrics"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    onClick = {
                        copyToClipboard(context, "Lien cantique", canonicalUrl)
                        copiedLink = true
                        Toast.makeText(context, vm.t("share.copiedLinkToast"), Toast.LENGTH_SHORT).show()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                    Icon(
                        if (copiedLink) Icons.Outlined.Check else Icons.Outlined.Link,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (copiedLink) vm.t("share.copiedLink") else vm.t("share.copyLink"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Themes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = vm.t("share.cardLabel"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textTertiary,
                )
                TextButton(onClick = { formatId = ShareCardRenderer.autoFormatFor(version) }) {
                    Text(vm.t("share.autoFormat"))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeTokens.shareThemes.values.forEach { th ->
                    val active = themeId == th.id
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { themeId = th.id },
                        color = if (active) colors.accentPrimarySoft else colors.bgPageAlt,
                        border = BorderStroke(
                            1.dp,
                            if (active) colors.accentPrimary else colors.borderSoft,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(th.background))
                                    .border(1.dp, colors.borderStrong, CircleShape),
                            )
                            Text(
                                text = th.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.accentPrimary else colors.textPrimary,
                            )
                        }
                    }
                }
            }

            // Formats
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeTokens.shareFormats.forEach { fmt ->
                    val active = formatId == fmt.id
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { formatId = fmt.id },
                        color = if (active) colors.accentPrimary else colors.bgPageAlt,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${fmt.id} · ${fmt.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.textInverse else colors.textSecondary,
                            )
                        }
                    }
                }
            }

            // Preview card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 320.dp),
                color = colors.bgPageAlt,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.borderSoft),
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Aperçu carte",
                            modifier = Modifier
                                .heightIn(max = 296.dp)
                                .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat())
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Fit,
                        )
                    } else if (rendering) {
                        CircularProgressIndicator()
                    }
                }
            }

            // Share PNG action
            Button(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                enabled = !rendering && previewBitmap != null,
                onClick = {
                    val bmp = previewBitmap ?: return@Button
                    scope.launch {
                        val uri = ShareCardRenderer.saveBitmapToShareUri(
                            context = context,
                            bitmap = bmp,
                            hymn = hymn,
                            version = version,
                            formatId = formatId,
                            themeId = themeId,
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, version.title ?: hymn.title)
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "${version.title ?: hymn.title} — Cantiques EUJC\n$canonicalUrl",
                            )
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, vm.t("share.shareButton")))
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(vm.t("share.shareButton"))
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
