package com.eujc.cantiques.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.eujc.cantiques.CantiquesAppViewModel
import com.eujc.cantiques.core.audio.AudioPlayerUiState
import com.eujc.cantiques.core.audio.AudioTrackContext
import com.eujc.cantiques.core.audio.formatDurationMs
import com.eujc.cantiques.core.design.LocalCantiquesColors
import com.eujc.cantiques.core.model.AudioTrack
import com.eujc.cantiques.core.text.canonicalLanguageLabel

fun isPlayableAudioTrack(track: AudioTrack): Boolean =
    track.url.isNotBlank() && track.sourceType != "youtube_ref"

@Composable
private fun variantLabelFor(vm: CantiquesAppViewModel, variant: String?): String = when (variant) {
    "vocal" -> vm.tr("audio.variantVocal")
    "instrumental" -> vm.tr("audio.variantInstrumental")
    "choir" -> vm.tr("audio.variantChoir")
    "accompaniment" -> vm.tr("audio.variantAccompaniment")
    else -> vm.tr("audio.variantOther")
}

private fun formatSpeedLabel(speed: Float): String = when {
    speed < 0.95f -> "0.85×"
    speed > 1.15f -> "1.25×"
    else -> "1×"
}

@Composable
fun HymnAudioPlayerCard(
    vm: CantiquesAppViewModel,
    tracks: List<AudioTrack>,
    trackContext: AudioTrackContext,
    audioState: AudioPlayerUiState,
    modifier: Modifier = Modifier,
) {
    if (tracks.isEmpty()) return

    val context = LocalContext.current
    val colors = LocalCantiquesColors.current

    var selectedTrackIdx by remember(trackContext.hymnId, trackContext.versionId, tracks) {
        val loadedIdx = audioState.currentTrack?.let { cur ->
            if (audioState.context?.hymnId == trackContext.hymnId) {
                tracks.indexOfFirst { it.id == cur.id && it.url == cur.url }.takeIf { it >= 0 }
            } else {
                null
            }
        }
        mutableIntStateOf(loadedIdx ?: 0)
    }

    LaunchedEffect(audioState.currentTrack?.id, audioState.currentTrack?.url, audioState.context?.hymnId) {
        val cur = audioState.currentTrack ?: return@LaunchedEffect
        if (audioState.context?.hymnId == trackContext.hymnId) {
            val idx = tracks.indexOfFirst { it.id == cur.id && it.url == cur.url }
            if (idx >= 0) selectedTrackIdx = idx
        }
    }

    var askedNotifPermission by rememberSaveable { mutableStateOf(false) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        // Playback starts regardless of notification permission result.
    }

    val requestNotifSoftIfNeeded = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedNotifPermission &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            askedNotifPermission = true
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val displayedTrack = tracks.getOrNull(selectedTrackIdx) ?: tracks.first()
    val keyId = displayedTrack.id.ifBlank { displayedTrack.url }
    val isThisTrackLoaded = audioState.currentTrack != null &&
        audioState.currentTrack.id == displayedTrack.id &&
        audioState.currentTrack.url == displayedTrack.url &&
        audioState.context?.hymnId == trackContext.hymnId
    val isPlayingThis = isThisTrackLoaded && audioState.isPlaying
    val isBufferingThis = isThisTrackLoaded && audioState.isBuffering

    val isDownloaded = audioState.downloadedTrackIds.contains(keyId)
    val downloadProgress = audioState.downloadingProgress[keyId]

    val effectiveDurationMs = if (isThisTrackLoaded && audioState.durationMs > 0L) {
        audioState.durationMs
    } else {
        (displayedTrack.durationSec?.toLong() ?: 0L) * 1_000L
    }
    val effectivePositionMs = if (isThisTrackLoaded) audioState.positionMs else 0L

    var isDraggingSlider by remember(keyId) { mutableStateOf(false) }
    var dragFraction by remember(keyId) { mutableFloatStateOf(0f) }

    val sliderFraction = if (isDraggingSlider) {
        dragFraction
    } else if (effectiveDurationMs > 0L) {
        (effectivePositionMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val trackCountLabel = if (tracks.size == 1) {
        vm.tr("audio.tracksCountSingular", mapOf("count" to tracks.size))
    } else {
        vm.tr("audio.tracksCount", mapOf("count" to tracks.size))
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.bgPageAlt,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            if (isPlayingThis) colors.accentTeal.copy(alpha = 0.45f) else colors.borderSoft,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top bar: icon + label + offline/speed/count pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Headphones,
                        contentDescription = null,
                        tint = colors.accentTeal,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = vm.tr("audio.sectionTitle").uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentTeal,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isDownloaded) {
                        Surface(
                            color = colors.accentTealSoft,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudDone,
                                    contentDescription = null,
                                    tint = colors.accentTeal,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = vm.tr("audio.offlineAvailable"),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.accentTeal,
                                )
                            }
                        }
                    }

                    if (isThisTrackLoaded) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(role = Role.Button) { vm.audioController.cyclePlaybackSpeed() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                color = colors.bgElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, colors.borderSoft),
                            ) {
                                Text(
                                    text = formatSpeedLabel(audioState.playbackSpeed),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    } else if (tracks.size > 1) {
                        Text(
                            text = trackCountLabel,
                            fontSize = 11.sp,
                            color = colors.textTertiary,
                        )
                    }
                }
            }

            // Track variant selector chips when >= 2 tracks
            if (tracks.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tracks.forEachIndexed { idx, track ->
                        val active = idx == selectedTrackIdx
                        val vLabel = variantLabelFor(vm, track.variant)
                        val customTitle = track.title?.takeIf { it.isNotBlank() }
                        val chipText = if (customTitle != null && !customTitle.equals(vLabel, ignoreCase = true)) {
                            "$vLabel · $customTitle"
                        } else {
                            vLabel
                        }
                        val durSuffix = track.durationSec?.takeIf { it > 0 }?.let {
                            " (${formatDurationMs(it * 1_000L)})"
                        }.orEmpty()
                        val trackKey = track.id.ifBlank { track.url }
                        val chipDownloaded = audioState.downloadedTrackIds.contains(trackKey)

                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .semantics { selected = active }
                                .clickable(role = Role.Button) {
                                    selectedTrackIdx = idx
                                    if (audioState.context?.hymnId == trackContext.hymnId && audioState.isPlaying) {
                                        requestNotifSoftIfNeeded()
                                        vm.audioController.playTrack(track, tracks, trackContext)
                                    }
                                },
                            color = if (active) colors.accentPrimary else colors.bgElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (active) colors.accentPrimary else colors.borderSoft,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (chipDownloaded) {
                                    Icon(
                                        imageVector = Icons.Outlined.CloudDone,
                                        contentDescription = null,
                                        tint = if (active) colors.textInverse else colors.accentTeal,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                                Text(
                                    text = "$chipText$durSuffix",
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) colors.textInverse else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Main playback controls row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            if (isThisTrackLoaded) {
                                vm.audioController.togglePlayPause()
                            } else {
                                requestNotifSoftIfNeeded()
                                vm.audioController.playTrack(displayedTrack, tracks, trackContext)
                            }
                        },
                    color = colors.accentPrimary,
                    shape = CircleShape,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isBufferingThis && !isPlayingThis) {
                            CircularProgressIndicator(
                                color = colors.textInverse,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlayingThis) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = vm.tr(if (isPlayingThis) "audio.pause" else "audio.play"),
                                tint = colors.textInverse,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    val primaryTitle = displayedTrack.title?.takeIf { it.isNotBlank() }
                        ?: trackContext.hymnTitle
                    val langLabel = canonicalLanguageLabel(
                        displayedTrack.languageCode ?: trackContext.languageCode,
                        trackContext.languageLabel,
                    )
                    val variantLabel = variantLabelFor(vm, displayedTrack.variant)
                    val metaLine = buildString {
                        if (langLabel.isNotBlank()) append(langLabel)
                        if (isNotEmpty()) append(" · ")
                        append(variantLabel)
                    }

                    Text(
                        text = primaryTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isBufferingThis && !isPlayingThis) vm.tr("audio.loading") else metaLine,
                        fontSize = 11.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Slider(
                        value = sliderFraction,
                        onValueChange = { fraction ->
                            if (isThisTrackLoaded && effectiveDurationMs > 0L) {
                                isDraggingSlider = true
                                dragFraction = fraction
                            }
                        },
                        onValueChangeFinished = {
                            if (isThisTrackLoaded && effectiveDurationMs > 0L) {
                                vm.audioController.seekTo((dragFraction * effectiveDurationMs).toLong())
                            }
                            isDraggingSlider = false
                        },
                        enabled = isThisTrackLoaded && effectiveDurationMs > 0L,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accentPrimary,
                            activeTrackColor = colors.accentPrimary,
                            inactiveTrackColor = colors.borderStrong,
                            disabledThumbColor = colors.textTertiary.copy(alpha = 0.45f),
                            disabledActiveTrackColor = colors.textTertiary.copy(alpha = 0.35f),
                            disabledInactiveTrackColor = colors.borderSoft,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val shownPosMs = if (isDraggingSlider && effectiveDurationMs > 0L) {
                            (dragFraction * effectiveDurationMs).toLong()
                        } else {
                            effectivePositionMs
                        }
                        Text(
                            text = formatDurationMs(shownPosMs),
                            fontSize = 11.sp,
                            color = colors.textTertiary,
                        )
                        Text(
                            text = if (effectiveDurationMs > 0L) formatDurationMs(effectiveDurationMs) else "--:--",
                            fontSize = 11.sp,
                            color = colors.textTertiary,
                        )
                    }
                }

                // Prev/Next quick skip if playlist > 1 and loaded, plus Offline Download button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (downloadProgress != null) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (downloadProgress < 0f) {
                                CircularProgressIndicator(
                                    color = colors.accentPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                CircularProgressIndicator(
                                    progress = { downloadProgress },
                                    color = colors.accentPrimary,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    } else {
                        IconButton(
                            onClick = {
                                if (isDownloaded) {
                                    vm.audioController.removeOfflineTrack(keyId) {
                                        Toast.makeText(
                                            context,
                                            vm.t("audio.removedOfflineToast"),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                } else {
                                    vm.audioController.downloadTrackOffline(displayedTrack) { ok ->
                                        Toast.makeText(
                                            context,
                                            vm.t(if (ok) "audio.downloadedToast" else "audio.downloadErrorToast"),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = if (isDownloaded) Icons.Outlined.CloudDone else Icons.Outlined.Download,
                                contentDescription = vm.tr(if (isDownloaded) "audio.removeOffline" else "audio.downloadOffline"),
                                tint = if (isDownloaded) colors.accentTeal else colors.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            if (tracks.size > 1 && isThisTrackLoaded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { vm.audioController.skipToPrevious() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SkipPrevious,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = vm.tr("hymn.prev"),
                            fontSize = 11.sp,
                            color = colors.textSecondary,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { vm.audioController.skipToNext() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = vm.tr("hymn.next"),
                            fontSize = 11.sp,
                            color = colors.textSecondary,
                        )
                        Icon(
                            imageVector = Icons.Outlined.SkipNext,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            val credits = listOfNotNull(
                displayedTrack.attribution?.takeIf { it.isNotBlank() },
                displayedTrack.license?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (credits.isNotBlank()) {
                Text(
                    text = credits,
                    fontSize = 11.sp,
                    color = colors.textTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isThisTrackLoaded && !audioState.errorMessage.isNullOrBlank()) {
                Text(
                    text = vm.tr("audio.playbackErrorToast"),
                    fontSize = 11.sp,
                    color = colors.statusError,
                )
            }
        }
    }
}

@Composable
fun MiniAudioPlayerBar(
    vm: CantiquesAppViewModel,
    audioState: AudioPlayerUiState,
    onOpenHymn: (categoryId: String, routeKey: String, lang: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = audioState.currentTrack ?: return
    val ctx = audioState.context ?: return
    val colors = LocalCantiquesColors.current

    val progress = if (audioState.durationMs > 0L) {
        (audioState.positionMs.toFloat() / audioState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.bgElevated,
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = colors.borderSoft)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = colors.accentPrimary,
                trackColor = colors.bgPageAlt,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.accentTealSoft)
                        .clickable(role = Role.Button) {
                            onOpenHymn(ctx.categoryId, ctx.routeKey, ctx.languageCode)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (audioState.isPlaying) Icons.Outlined.GraphicEq else Icons.Outlined.Headphones,
                        contentDescription = vm.tr("audio.openHymn"),
                        tint = colors.accentTeal,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) {
                            onOpenHymn(ctx.categoryId, ctx.routeKey, ctx.languageCode)
                        }
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    val primaryTitle = track.title?.takeIf { it.isNotBlank() } ?: ctx.hymnTitle
                    val langLabel = canonicalLanguageLabel(
                        track.languageCode ?: ctx.languageCode,
                        ctx.languageLabel,
                    )
                    val timeStr = if (audioState.durationMs > 0L) {
                        "${formatDurationMs(audioState.positionMs)} / ${formatDurationMs(audioState.durationMs)}"
                    } else {
                        formatDurationMs(audioState.positionMs)
                    }
                    val sub = listOfNotNull(
                        ctx.hymnTitle.takeIf { it != primaryTitle },
                        langLabel.takeIf { it.isNotBlank() },
                        timeStr,
                    ).joinToString(" · ")

                    Text(
                        text = primaryTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = sub,
                        fontSize = 11.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = { vm.audioController.togglePlayPause() },
                    modifier = Modifier.size(48.dp),
                ) {
                    if (audioState.isBuffering && !audioState.isPlaying) {
                        CircularProgressIndicator(
                            color = colors.accentPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(
                            imageVector = if (audioState.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = vm.tr(if (audioState.isPlaying) "audio.pause" else "audio.play"),
                            tint = colors.accentPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                IconButton(
                    onClick = { vm.audioController.stopPlayback() },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = vm.tr("audio.stop"),
                        tint = colors.textTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
