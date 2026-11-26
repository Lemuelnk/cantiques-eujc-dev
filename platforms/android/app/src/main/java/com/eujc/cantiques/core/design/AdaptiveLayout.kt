package com.eujc.cantiques.core.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class WindowWidthClass {
    Compact,
    Medium,
    Expanded,
}

@Immutable
data class AdaptiveLayoutSpec(
    val widthClass: WindowWidthClass,
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val isUltraCompact: Boolean,
    val isLandscape: Boolean,
    val useNavigationRail: Boolean,
    val useTwoPaneReader: Boolean,
    val useTwoPaneSearch: Boolean,
    val twoColumnCards: Boolean,
    val gridColumns: Int,
    val horizontalPadding: Dp,
    val maxContentWidth: Dp,
)

@Composable
fun rememberAdaptiveLayoutSpec(): AdaptiveLayoutSpec {
    val configuration = LocalConfiguration.current
    val widthDp = configuration.screenWidthDp
    val heightDp = configuration.screenHeightDp

    return remember(widthDp, heightDp) {
        val widthClass = when {
            widthDp >= 840 -> WindowWidthClass.Expanded
            widthDp >= 600 -> WindowWidthClass.Medium
            else -> WindowWidthClass.Compact
        }
        val isUltraCompact = widthDp < 360
        AdaptiveLayoutSpec(
            widthClass = widthClass,
            screenWidthDp = widthDp,
            screenHeightDp = heightDp,
            isUltraCompact = isUltraCompact,
            isLandscape = widthDp > heightDp,
            useNavigationRail = widthDp >= 600,
            useTwoPaneReader = widthDp >= 840,
            useTwoPaneSearch = widthDp >= 840,
            twoColumnCards = widthDp >= 600,
            gridColumns = when {
                widthDp >= 840 -> 3
                widthDp >= 600 -> 2
                else -> 1
            },
            horizontalPadding = when {
                widthDp >= 840 -> 24.dp
                widthDp >= 600 -> 20.dp
                isUltraCompact -> 12.dp
                else -> 16.dp
            },
            maxContentWidth = when {
                widthDp >= 840 -> 1120.dp
                widthDp >= 600 -> 880.dp
                else -> Dp.Unspecified
            },
        )
    }
}

@Composable
fun AdaptiveCenteredBox(
    maxWidth: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = if (maxWidth != Dp.Unspecified) {
                Modifier.fillMaxWidth().widthIn(max = maxWidth)
            } else {
                Modifier.fillMaxWidth()
            },
            content = content,
        )
    }
}
