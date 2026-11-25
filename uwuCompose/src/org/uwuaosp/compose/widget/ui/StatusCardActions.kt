/*
 * SPDX-FileCopyrightText: The uwuAOSP Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.uwuaosp.compose.widget.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

/** Small, interruptible bounds changes use Standard Fast Spatial; opacity uses Fast Effects. */
@Composable
internal fun StatusCardActions(
    primary: StatusCardAction,
    leading: StatusCardIconAction?,
    colors: StatusCardColors,
    modifier: Modifier,
    wrapWidth: Boolean = false,
) {
    val density = LocalDensity.current
    var height by remember { mutableStateOf(52.dp) }
    var retained by remember { mutableStateOf(leading) }
    SideEffect { if (leading != null) retained = leading }
    val displayed = leading ?: retained
    val reveal by animateFloatAsState(
        targetValue = if (leading != null) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 1400f),
        label = "status-leading-space",
    )
    val opacity by animateFloatAsState(
        targetValue = if (leading != null) 1f else 0f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 3800f),
        label = "status-leading-alpha",
    )
    val fraction = reveal.coerceIn(0f, 1f)
    Row(
        modifier.then(if (wrapWidth) Modifier.width(IntrinsicSize.Max) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width((height + 8.dp) * fraction).height(height).clipToBounds()
                .then(if (leading == null) Modifier.clearAndSetSemantics {} else Modifier),
            contentAlignment = Alignment.CenterStart,
        ) {
            displayed?.let { iconAction ->
                IconButton(
                    onClick = { leading?.takeIf { it.enabled }?.onClick?.invoke() },
                    enabled = leading?.enabled == true && fraction >= 0.95f,
                    modifier = Modifier.requiredSize(height)
                        .graphicsLayer { alpha = opacity.coerceIn(0f, 1f) }
                        .clip(CircleShape)
                        .background(iconAction.containerColor),
                ) {
                    Icon(
                        imageVector = iconAction.icon,
                        contentDescription = iconAction.contentDescription,
                        tint = iconAction.contentColor,
                    )
                }
            }
        }
        StatusAction(
            primary, colors,
            Modifier.weight(1f).onSizeChanged { height = with(density) { it.height.toDp() } },
        )
    }
}
