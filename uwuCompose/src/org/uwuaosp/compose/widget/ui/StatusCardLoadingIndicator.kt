/*
 * SPDX-FileCopyrightText: The Android Open Source Project
 * SPDX-FileCopyrightText: The uwuAOSP Project
 * SPDX-License-Identifier: Apache-2.0
 *
 * Compose port of Material Components' loading morph and rotation, which differ
 * from the stock Compose LoadingIndicator.
 */

package org.uwuaosp.compose.widget.ui

import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.toPath
import com.google.android.material.shape.MaterialShapes
import kotlin.math.floor
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val StatusMorphs by lazy {
    val shapes = listOf(
        MaterialShapes.SOFT_BURST, MaterialShapes.COOKIE_9, MaterialShapes.PENTAGON,
        MaterialShapes.PILL, MaterialShapes.SUNNY, MaterialShapes.COOKIE_4, MaterialShapes.OVAL,
    ).map { MaterialShapes.normalize(it, true, RectF(-1f, -1f, 1f, 1f)) }
    shapes.indices.map { Morph(shapes[it], shapes[(it + 1) % shapes.size]) }
}

@Composable
internal fun rememberStatusCardLoadingFactor(active: Boolean): State<Float> {
    val factor = remember { Animatable(0f) }
    val initialized = remember { mutableStateOf(false) }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        val durationScale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        if (durationScale == 0f) return@LaunchedEffect
        factor.snapTo(0f)
        initialized.value = true
        var target = 1f
        while (isActive) {
            val next = target++
            launch {
                factor.animateTo(
                    next,
                    spring(
                        dampingRatio = 0.6f, stiffness = 200f,
                        visibilityThreshold = 0.0075f,
                    ),
                )
            }
            delay((650 * durationScale).toLong().coerceAtLeast(1))
        }
    }
    // Match the reference's empty foreground on a cold, animation-disabled start.
    return remember { derivedStateOf { if (initialized.value) factor.value else Float.NaN } }
}

@Composable
internal fun StatusCardLoadingIndicator(color: Color, factor: State<Float>, modifier: Modifier) {
    val path = remember { Path() }
    val matrix = remember { Matrix() }
    Canvas(modifier.progressSemantics()) {
        val value = factor.value
        if (value.isNaN()) return@Canvas
        val whole = floor(value).toInt()
        StatusMorphs[Math.floorMod(whole, StatusMorphs.size)].toPath(value - whole, path)
        matrix.setScale(17.dp.toPx(), 17.dp.toPx())
        path.transform(matrix)
        withTransform({
            translate(size.width / 2, size.height / 2)
            rotate(-90f + (140f * value) % 360f, pivot = Offset.Zero)
        }) {
            drawPath(path.asComposePath(), color)
        }
    }
}
