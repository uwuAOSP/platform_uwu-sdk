/*
 * SPDX-FileCopyrightText: The Android Open Source Project
 * SPDX-FileCopyrightText: The uwuAOSP Project
 * SPDX-License-Identifier: Apache-2.0
 *
 * Compose port of the expressive status banner layout and motion.
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.uwuaosp.compose.widget.ui

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

data class StatusCardAction(
    val label: String,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/** Optional leading action; the caller owns its meaning, colors and operation. */
data class StatusCardIconAction(
    val icon: ImageVector,
    val contentDescription: String,
    val containerColor: Color,
    val contentColor: Color,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * A single status card containing an icon, title, optional summary/content, and action.
 *
 * This component has no application state, system properties, network requests or simulated
 * progress. [iconKey] identifies a status transition independently of progress updates. Set
 * [animateIcon] false for an immediately displayed foreground (such as a completion check).
 * [progressContent] is inside the card, above the action in portrait. All supplied painters
 * are rendered by Compose; no AndroidView or Preference is created.
 */
@Composable
fun SettingsStatusCard(
    title: String,
    icon: Painter?,
    modifier: Modifier = Modifier,
    summary: String? = null,
    level: StatusCardLevel = StatusCardLevel.Default,
    loading: Boolean = false,
    iconKey: Any? = icon,
    iconSize: Dp = 48.dp,
    iconContentScale: ContentScale = ContentScale.Inside,
    animateIcon: Boolean = true,
    action: StatusCardAction? = null,
    colors: StatusCardColors = StatusCardDefaults.colors(level),
    leadingAction: StatusCardIconAction? = null,
    progressContent: (@Composable () -> Unit)? = null,
) {
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    // Match native gravity's integer division for odd text heights.
    val center = StatusCardCenterVertically
    val binding = remember(title, summary, level, loading, iconKey, action?.label, action?.enabled) {
        Any()
    }
    Column(modifier.padding(vertical = 8.dp)) {
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.container)
                .padding(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                StatusIcon(
                    StatusVisual(icon, iconSize, iconContentScale, animateIcon, loading, colors, binding),
                )
                Column(
                    Modifier.weight(1f).align(center)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        title, Modifier.fillMaxWidth(),
                        color = colors.title, style = StatusCardDefaults.titleStyle(),
                    )
                    if (!summary.isNullOrEmpty()) {
                        Text(
                            summary, Modifier.fillMaxWidth(), maxLines = 3,
                            color = colors.summary, style = StatusCardDefaults.summaryStyle(),
                        )
                    }
                }
                if (landscape && action != null) {
                    StatusCardActions(
                        action, leadingAction, colors,
                        Modifier.align(center).padding(end = 16.dp).widthIn(min = 200.dp),
                        wrapWidth = true,
                    )
                }
            }
            if (progressContent != null) {
                Spacer(Modifier.height(16.dp))
                progressContent()
            }
            if (!landscape && action != null) {
                Spacer(Modifier.height(16.dp))
                StatusCardActions(action, leadingAction, colors, Modifier.fillMaxWidth())
            }
        }
    }
}

/** Optional wavy progress and caller-formatted details for a [SettingsStatusCard]. */
@Composable
fun SettingsStatusCardProgress(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    text: String? = null,
    paused: Boolean = false,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LinearWavyProgressIndicator(
            progress = { progress().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            waveSpeed = if (paused) 0.dp else 24.dp,
        )
        if (!text.isNullOrEmpty()) {
            Text(
                text, color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private val StatusCardCenterVertically = object : Alignment.Vertical {
    override fun align(size: Int, space: Int) = (space - size) / 2
}

@Composable
internal fun StatusAction(action: StatusCardAction, colors: StatusCardColors, modifier: Modifier) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val density = LocalDensity.current
    var height by remember { mutableFloatStateOf(0f) }
    var initialized by remember { mutableStateOf(false) }
    val corner = remember { Animatable(10000f) }
    LaunchedEffect(pressed, height, density) {
        if (height <= 0f) return@LaunchedEffect
        val target = if (pressed) with(density) { 12.dp.toPx() } else height / 2
        if (!initialized) {
            corner.snapTo(target)
            initialized = true
        } else {
            corner.animateTo(
                target,
                spring(dampingRatio = 0.9f, stiffness = 1400f, visibilityThreshold = 0.75f),
            )
        }
    }
    val shape = RoundedCornerShape(with(density) { corner.value.toDp() })
    CompositionLocalProvider(
        LocalRippleConfiguration provides RippleConfiguration(
            color = colors.actionContent,
            rippleAlpha = RippleAlpha(
                draggedAlpha = 0.16f, focusedAlpha = 0.1f,
                hoveredAlpha = 0.08f, pressedAlpha = 0.1f,
            ),
        ),
    ) {
        Box(
            modifier.onSizeChanged { height = it.height.toFloat() }
                .clip(shape)
                .background(
                    if (action.enabled) colors.actionContainer
                    else colors.actionContainer.copy(alpha = 97 / 255f),
                )
                .clickable(
                    interactionSource = interactions, indication = ripple(),
                    enabled = action.enabled, role = Role.Button, onClick = action.onClick,
                )
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                action.label,
                color = if (action.enabled) colors.actionContent
                else colors.actionContent.copy(alpha = 230 / 255f),
                style = StatusCardDefaults.actionStyle(), textAlign = TextAlign.Center,
            )
        }
    }
}

private data class StatusVisual(
    val icon: Painter?,
    val size: Dp,
    val contentScale: ContentScale,
    val animate: Boolean,
    val loading: Boolean,
    val colors: StatusCardColors,
    val binding: Any,
)

private val StatusIconSpring = spring<Float>(
    dampingRatio = 0.7f, stiffness = 800f, visibilityThreshold = 0.0015f,
)

@Composable
private fun StatusIcon(visual: StatusVisual) {
    var previous by remember { mutableStateOf(visual) }
    var outgoing by remember { mutableStateOf<StatusVisual?>(null) }
    var incomingVisible by remember { mutableStateOf(true) }
    var outgoingVisible by remember { mutableStateOf(false) }
    var outgoingScale by remember { mutableFloatStateOf(1f) }
    var incomingScale by remember { mutableFloatStateOf(1f) }
    var fromBackground by remember { mutableStateOf(visual.colors.iconContainer) }
    val backgroundFraction = remember { Animatable(1f) }
    val tintFraction = remember { Animatable(1f) }
    val loadingFactor = rememberStatusCardLoadingFactor(
        (visual.loading && incomingVisible) || (previous != visual && previous.loading) ||
            (outgoing?.loading == true && outgoingVisible),
    )
    LaunchedEffect(visual) {
        if (previous == visual) return@LaunchedEffect
        val from = previous
        previous = visual
        fromBackground = from.colors.iconContainer
        outgoing = from
        if ((coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f) == 0f ||
            (from.loading && visual.loading)
        ) {
            backgroundFraction.snapTo(1f)
            incomingScale = 1f
            incomingVisible = true
            outgoingVisible = false
            outgoing = null
            return@LaunchedEffect
        }
        coroutineScope {
            backgroundFraction.snapTo(0f)
            tintFraction.snapTo(0f)
            launch { backgroundFraction.animateTo(1f, tween(150, easing = LinearEasing)) }
            launch { tintFraction.animateTo(1f, tween(48, easing = LinearEasing)) }
            incomingVisible = false
            outgoingVisible = true
            incomingScale = 0.4f
            outgoingScale = 1f
            var revealed = false
            animate(1f, 0f, animationSpec = StatusIconSpring) { value, _ ->
                outgoingScale = value
                if (!revealed && value <= 0.4f) {
                    revealed = true
                    outgoingVisible = false
                    incomingVisible = true
                    launch {
                        animate(0.4f, 1f, animationSpec = StatusIconSpring) { scale, _ ->
                            incomingScale = scale
                        }
                    }
                }
            }
        }
        outgoing = null
    }
    Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(72.dp)) {
            // TransitionDrawable overlays the new color, without cross-fading the old layer.
            drawOval(fromBackground)
            drawOval(visual.colors.iconContainer, alpha = backgroundFraction.value)
        }
        if (outgoingVisible) {
            outgoing?.let { old ->
                StatusIconContent(
                    old, loadingFactor,
                    statusArgbLerp(old.colors.icon, visual.colors.icon, tintFraction.value),
                    Modifier.size(48.dp).graphicsLayer {
                        scaleX = outgoingScale
                        scaleY = outgoingScale
                    },
                )
            }
        }
        if (incomingVisible) {
            StatusIconContent(
                visual, loadingFactor, visual.colors.icon,
                Modifier.size(48.dp).graphicsLayer {
                    scaleX = incomingScale
                    scaleY = incomingScale
                },
            )
        }
        if (!visual.animate && !visual.loading) {
            StatusPainter(visual, visual.colors.icon)
        }
    }
}

@Composable
private fun StatusIconContent(
    visual: StatusVisual,
    loadingFactor: State<Float>,
    tint: Color,
    modifier: Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (visual.loading) {
            StatusCardLoadingIndicator(visual.colors.loadingIndicator, loadingFactor, Modifier.size(48.dp))
        } else if (visual.animate) {
            StatusPainter(visual, tint)
        }
    }
}

@Composable
private fun StatusPainter(visual: StatusVisual, tint: Color) {
    visual.icon?.let {
        Image(
            it, contentDescription = null, modifier = Modifier.size(visual.size),
            colorFilter = ColorFilter.tint(tint), contentScale = visual.contentScale,
        )
    }
}

/** Android ArgbEvaluator's gamma-correct outgoing-icon tint interpolation. */
private fun statusArgbLerp(from: Color, to: Color, fraction: Float): Color {
    val a = from.toArgb()
    val b = to.toArgb()
    fun channel(shift: Int, gamma: Boolean): Int {
        var start = ((a shr shift) and 255) / 255.0
        var end = ((b shr shift) and 255) / 255.0
        if (gamma) {
            start = start.pow(2.2)
            end = end.pow(2.2)
        }
        var value = start + fraction * (end - start)
        if (gamma) value = value.pow(1 / 2.2)
        return (value * 255).roundToInt().coerceIn(0, 255)
    }
    return Color(
        (channel(24, false) shl 24) or (channel(16, true) shl 16) or
            (channel(8, true) shl 8) or channel(0, true),
    )
}
