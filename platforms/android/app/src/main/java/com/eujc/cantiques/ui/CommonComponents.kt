package com.eujc.cantiques.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Monitor
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eujc.cantiques.BuildConfig
import com.eujc.cantiques.CantiquesAppViewModel
import com.eujc.cantiques.OtaUiState
import com.eujc.cantiques.core.data.OtaCheckResult
import com.eujc.cantiques.core.design.LocalCantiquesColors
import com.eujc.cantiques.core.design.LocalCantiquesFonts
import com.eujc.cantiques.core.design.ThemeTokens
import com.eujc.cantiques.core.design.readerFontFamilyFor
import com.eujc.cantiques.core.design.rememberAdaptiveLayoutSpec
import com.eujc.cantiques.core.model.Hymn
import com.eujc.cantiques.core.model.HymnVersion
import com.eujc.cantiques.core.model.UserPreferences
import com.eujc.cantiques.core.share.ShareCardRenderer
import com.eujc.cantiques.core.text.buildHighlightedSegments
import com.eujc.cantiques.core.text.formatHymnPlainText
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun EujcBrandEmblem(
    isDark: Boolean,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val assetPath = if (isDark) {
        "share/logo/logo-cantiques-eujc-sanctuaire.png"
    } else {
        "share/logo/logo-cantiques-eujc-albatre-or.png"
    }
    val bitmap = remember(assetPath) {
        runCatching {
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "EUJC",
            modifier = modifier
                .size(size)
                .clip(CircleShape),
            contentScale = ContentScale.Fit,
        )
    } else {
        val colors = LocalCantiquesColors.current
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(colors.accentPrimary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "E",
                color = colors.textInverse,
                fontFamily = LocalCantiquesFonts.current.display,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.45f).sp,
            )
        }
    }
}

@Composable
fun PwaTopAppBar(
    vm: CantiquesAppViewModel,
    onLogoClick: () -> Unit,
    showSearchAction: Boolean = false,
    onSearchClick: () -> Unit = {},
    showBrandEmblem: Boolean = true,
) {
    val colors = LocalCantiquesColors.current
    val fonts = LocalCantiquesFonts.current
    val adaptive = rememberAdaptiveLayoutSpec()
    Surface(
        color = colors.bgPageTranslucent,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .then(if (adaptive.useNavigationRail) Modifier else Modifier.displayCutoutPadding()),
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1120.dp)
                        .heightIn(min = 58.dp)
                        .padding(horizontal = adaptive.horizontalPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button, onClick = onLogoClick)
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (showBrandEmblem) {
                            EujcBrandEmblem(isDark = colors.isDark, size = 32.dp)
                        }
                        Text(
                            text = vm.tr("app.name"),
                            fontFamily = fonts.display,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (adaptive.isUltraCompact) 16.sp else 18.sp,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (showSearchAction) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(role = Role.Button, onClick = onSearchClick),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    modifier = Modifier.size(40.dp),
                                    color = colors.bgPageAlt,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, colors.borderSoft),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = vm.tr("nav.search"),
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button) {
                                    val next = if (colors.isDark) "light" else "dark"
                                    vm.updatePreferences { it.copy(theme = next) }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                modifier = Modifier.size(40.dp),
                                color = colors.bgPageAlt,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.borderSoft),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (colors.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                        contentDescription = vm.tr(if (colors.isDark) "theme.toLight" else "theme.toDark"),
                                        tint = if (colors.isDark) colors.accentBrass else colors.textSecondary,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = colors.borderSoft)
        }
    }
}

@Composable
fun GroupedCardItem(
    index: Int,
    count: Int,
    cornerRadius: Dp = 20.dp,
    content: @Composable () -> Unit,
) {
    val colors = LocalCantiquesColors.current
    val isFirst = index == 0
    val isLast = index == count - 1
    val shape = RoundedCornerShape(
        topStart = if (isFirst) cornerRadius else 0.dp,
        topEnd = if (isFirst) cornerRadius else 0.dp,
        bottomStart = if (isLast) cornerRadius else 0.dp,
        bottomEnd = if (isLast) cornerRadius else 0.dp,
    )
    val borderColor = colors.borderSoft
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.bgElevated)
            .drawBehind {
                val strokePx = 1.dp.toPx()
                val half = strokePx / 2f
                val w = size.width
                val h = size.height
                val r = cornerRadius.toPx().coerceAtMost(minOf(w, h) / 2f)
                if (isFirst && isLast) {
                    drawRoundRect(
                        color = borderColor,
                        topLeft = Offset(half, half),
                        size = androidx.compose.ui.geometry.Size(w - strokePx, h - strokePx),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = strokePx),
                    )
                } else if (isFirst) {
                    val path = Path().apply {
                        moveTo(half, h)
                        lineTo(half, r)
                        arcTo(Rect(half, half, 2f * r - half, 2f * r - half), 180f, 90f, false)
                        lineTo(w - r, half)
                        arcTo(Rect(w - 2f * r + half, half, w - half, 2f * r - half), 270f, 90f, false)
                        lineTo(w - half, h)
                    }
                    drawPath(path, color = borderColor, style = Stroke(width = strokePx))
                } else if (isLast) {
                    val path = Path().apply {
                        moveTo(half, 0f)
                        lineTo(half, h - r)
                        arcTo(Rect(half, h - 2f * r + half, 2f * r - half, h - half), 180f, -90f, false)
                        lineTo(w - r, h - half)
                        arcTo(Rect(w - 2f * r + half, h - 2f * r + half, w - half, h - half), 90f, -90f, false)
                        lineTo(w - half, 0f)
                    }
                    drawPath(path, color = borderColor, style = Stroke(width = strokePx))
                } else {
                    drawLine(borderColor, Offset(half, 0f), Offset(half, h), strokeWidth = strokePx)
                    drawLine(borderColor, Offset(w - half, 0f), Offset(w - half, h), strokeWidth = strokePx)
                }
            },
    ) {
        content()
        if (!isLast) {
            HorizontalDivider(color = colors.borderSoft)
        }
    }
}

@Composable
fun PwaSubScreenHeader(
    title: String,
    eyebrow: String? = null,
    subtitle: String? = null,
    onBack: () -> Unit,
    backContentDescription: String,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = LocalCantiquesColors.current
    val adaptive = rememberAdaptiveLayoutSpec()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (adaptive.isUltraCompact) 10.dp else 12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.size(if (adaptive.isUltraCompact) 40.dp else 42.dp),
                color = colors.bgElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.borderSoft),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = backContentDescription,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (!eyebrow.isNullOrBlank()) {
                Text(
                    text = eyebrow.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (trailing != null) {
            trailing()
        }
    }
}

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
fun PwaHymnRow(
    number: String?,
    title: String,
    subtitle: String,
    previewLine: String? = null,
    query: String = "",
    showNumberBadge: Boolean = false,
    isFavorite: Boolean = false,
    hasAudio: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = LocalCantiquesColors.current
    val adaptive = rememberAdaptiveLayoutSpec()
    val startPad = if (adaptive.isUltraCompact) 12.dp else 16.dp
    val endPad = if (onToggleFavorite != null) {
        if (adaptive.isUltraCompact) 6.dp else 8.dp
    } else {
        startPad
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(
                start = startPad,
                end = endPad,
                top = 13.dp,
                bottom = 13.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (adaptive.isUltraCompact) 10.dp else 12.dp),
    ) {
        if (showNumberBadge) {
            Surface(
                modifier = Modifier
                    .widthIn(min = 46.dp)
                    .heightIn(min = 38.dp),
                color = colors.bgPageAlt,
                shape = RoundedCornerShape(10.dp),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (!number.isNullOrBlank()) "N° $number" else "-",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentPrimary,
                        maxLines = 1,
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!showNumberBadge && !number.isNullOrBlank()) {
                    Text(
                        text = "N° $number",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentPrimary,
                        maxLines = 1,
                    )
                }
                HighlightedText(
                    text = title,
                    query = query,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }

            if (!previewLine.isNullOrBlank()) {
                HighlightedText(
                    text = previewLine,
                    query = query,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontStyle = if (query.isNotBlank()) FontStyle.Italic else FontStyle.Normal,
                    ),
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (hasAudio) {
                Icon(
                    imageVector = Icons.Outlined.Headphones,
                    contentDescription = "Audio",
                    tint = colors.accentTeal,
                    modifier = Modifier
                        .padding(end = if (onToggleFavorite != null) 0.dp else 4.dp)
                        .size(16.dp),
                )
            }
            if (onToggleFavorite != null) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favori",
                        tint = if (isFavorite) colors.accentBrass else colors.textTertiary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
fun PwaHymnCard(
    number: String?,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    previewLine: String? = null,
    query: String = "",
    showNumberBadge: Boolean = false,
    isFavorite: Boolean = false,
    hasAudio: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = LocalCantiquesColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.bgElevated,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, colors.borderSoft),
    ) {
        PwaHymnRow(
            number = number,
            title = title,
            subtitle = subtitle,
            previewLine = previewLine,
            query = query,
            showNumberBadge = showNumberBadge,
            isFavorite = isFavorite,
            hasAudio = hasAudio,
            onToggleFavorite = onToggleFavorite,
            onClick = onClick,
        )
    }
}

@Composable
fun OtaUpdateBanner(
    otaState: OtaUiState,
    onInstallClick: () -> Unit,
    onDismiss: () -> Unit,
    allowDismiss: Boolean = true,
) {
    val result = otaState.checkResult as? OtaCheckResult.UpdateAvailable ?: return
    if (allowDismiss && otaState.dismissedManifestVersion == result.manifest.versionCode && !otaState.downloading) return

    val colors = LocalCantiquesColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.accentPrimarySoft,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, colors.accentPrimary.copy(alpha = 0.28f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (allowDismiss && !otaState.downloading && !result.manifest.mandatory) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Ignorer",
                            tint = colors.textSecondary,
                        )
                    }
                }
            }

            if (otaState.downloading) {
                if (otaState.downloadProgress < 0f) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.accentPrimary,
                    )
                    Text(
                        text = "Téléchargement en cours…",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                } else {
                    LinearProgressIndicator(
                        progress = { otaState.downloadProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.accentPrimary,
                    )
                    Text(
                        text = "Téléchargement… ${(otaState.downloadProgress * 100).toInt()} %",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(
                        onClick = onInstallClick,
                        shape = RoundedCornerShape(12.dp),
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
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.statusError,
                )
            }
        }
    }
}

@Composable
fun PwaReaderComfortPanel(
    vm: CantiquesAppViewModel,
    preferences: UserPreferences,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCantiquesColors.current
    val previewFont = readerFontFamilyFor(preferences.font)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Live Typography Preview Box (matching PWA ReaderPreferencesPanel)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = colors.bgPageAlt,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, colors.borderSoft),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = vm.tr("prefs.previewLabel").uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                )
                Text(
                    text = vm.tr("prefs.previewSample"),
                    fontFamily = previewFont,
                    fontSize = (16f * preferences.textScale).sp,
                    lineHeight = (16f * preferences.textScale * 1.55f).sp,
                    color = colors.textPrimary,
                )
            }
        }

        // Theme (Apparence)
        val adaptive = rememberAdaptiveLayoutSpec()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = vm.tr("prefs.appearance").uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    Triple("system", vm.tr("theme.system"), Icons.Outlined.Monitor),
                    Triple("light", vm.tr("theme.light"), Icons.Outlined.LightMode),
                    Triple("dark", vm.tr("theme.dark"), Icons.Outlined.DarkMode),
                ).forEach { (id, label, icon) ->
                    val active = preferences.theme == id
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = if (adaptive.isUltraCompact) 54.dp else 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .semantics { selected = active }
                            .clickable(role = Role.Button) { vm.updatePreferences { it.copy(theme = id) } },
                        color = if (active) colors.accentPrimarySoft else colors.bgPageAlt,
                        border = BorderStroke(1.dp, if (active) colors.accentPrimary else colors.borderSoft),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        if (adaptive.isUltraCompact) {
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (active) colors.accentPrimary else colors.textSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) colors.accentPrimary else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (active) colors.accentPrimary else colors.textSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) colors.accentPrimary else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Text Scale (Taille des paroles + %)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = vm.tr("prefs.textSize").uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                )
                Text(
                    text = "${(preferences.textScale * 100f).roundToInt()} %",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentPrimary,
                )
            }
            val scaleLabels = mapOf(
                0.85f to vm.tr("prefs.scaleSm"),
                1f to vm.tr("prefs.scaleMd"),
                1.15f to vm.tr("prefs.scaleLg"),
                1.3f to vm.tr("prefs.scaleXl"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeTokens.Typography.textScales.forEach { scale ->
                    val active = kotlin.math.abs(preferences.textScale - scale.multiplier) < 0.02f
                    val label = scaleLabels[scale.multiplier] ?: scale.label
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .semantics { selected = active }
                            .clickable(role = Role.Button) {
                                vm.updatePreferences { it.copy(textScale = scale.multiplier) }
                            },
                        color = if (active) colors.accentPrimarySoft else colors.bgPageAlt,
                        border = BorderStroke(1.dp, if (active) colors.accentPrimary else colors.borderSoft),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "A",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (15f * scale.multiplier).sp,
                                color = if (active) colors.accentPrimary else colors.textPrimary,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                color = if (active) colors.accentPrimary else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Font Family 2x2 grid (matching PWA ReaderPreferencesPanel)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = vm.tr("prefs.fontTitle").uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary,
            )
            val fontOptions = listOf(
                Triple("open-sans", "Open Sans", vm.tr("prefs.fontOpenSansDesc")),
                Triple("lora", "Lora", vm.tr("prefs.fontLoraDesc")),
                Triple("atkinson", "Atkinson", vm.tr("prefs.fontAtkinsonDesc")),
                Triple("system", vm.tr("prefs.fontSystem"), vm.tr("prefs.fontSystemDesc")),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fontOptions.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { (id, title, desc) ->
                            val active = preferences.font == id
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 58.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .semantics { selected = active }
                                    .clickable(role = Role.Button) { vm.updatePreferences { it.copy(font = id) } },
                                color = if (active) colors.accentPrimarySoft else colors.bgPageAlt,
                                border = BorderStroke(1.dp, if (active) colors.accentPrimary else colors.borderSoft),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = readerFontFamilyFor(id),
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) colors.accentPrimary else colors.textPrimary,
                                    )
                                    Text(
                                        text = desc,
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
        }

        // Wake Lock card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button) { vm.updatePreferences { it.copy(keepScreenOn = !it.keepScreenOn) } },
            color = colors.bgPageAlt,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, colors.borderSoft),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Smartphone,
                    contentDescription = null,
                    tint = colors.accentPrimary,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = vm.tr("hymn.keepScreenOn"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = vm.tr("prefs.wakeLockDesc"),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                Switch(
                    checked = preferences.keepScreenOn,
                    onCheckedChange = { checked ->
                        vm.updatePreferences { it.copy(keepScreenOn = checked) }
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = colors.accentPrimary),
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
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = vm.tr("prefs.sheetTitle"),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = vm.tr("prefs.sheetSubtitle"),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = vm.tr("prefs.sheetClose"))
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
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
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
                        text = vm.tr("share.title"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = version.title ?: hymn.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = vm.tr("share.close"))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    shape = RoundedCornerShape(12.dp),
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
                        text = if (copiedText) vm.tr("share.copiedLyrics") else vm.tr("share.copyLyrics"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    shape = RoundedCornerShape(12.dp),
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
                        text = if (copiedLink) vm.tr("share.copiedLink") else vm.tr("share.copyLink"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = vm.tr("share.cardLabel").uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                )
                TextButton(onClick = { formatId = ShareCardRenderer.autoFormatFor(version) }) {
                    Text(vm.tr("share.autoFormat"))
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
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .semantics { selected = active }
                            .clickable(role = Role.Button) { themeId = th.id },
                        color = if (active) colors.accentPrimarySoft else colors.bgPageAlt,
                        border = BorderStroke(
                            1.dp,
                            if (active) colors.accentPrimary else colors.borderSoft,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val themeIcon = when (th.id) {
                                "cream" -> Icons.Outlined.LightMode
                                "midnight" -> Icons.Outlined.DarkMode
                                "forest" -> Icons.Outlined.Park
                                else -> Icons.Outlined.Spa
                            }
                            val themeIconTint = Color(
                                if (th.id == "cream" || th.id == "forest") th.accentLight else th.accent
                            )
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color(th.background))
                                    .border(1.dp, colors.borderStrong, RoundedCornerShape(7.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = themeIcon,
                                    contentDescription = null,
                                    tint = themeIconTint,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                text = th.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.accentPrimary else colors.textPrimary,
                            )
                        }
                    }
                }
            }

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
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .semantics { selected = active }
                            .clickable(role = Role.Button) { formatId = fmt.id },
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

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 320.dp),
                color = colors.bgPageAlt,
                shape = RoundedCornerShape(18.dp),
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

            Button(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                enabled = !rendering && previewBitmap != null,
                shape = RoundedCornerShape(14.dp),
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
                                "${version.title ?: hymn.title} - Cantiques EUJC\n$canonicalUrl",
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
                Text(vm.tr("share.shareButton"))
            }
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
