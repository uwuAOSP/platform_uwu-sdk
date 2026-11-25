/*
 * SPDX-FileCopyrightText: The Android Open Source Project
 * SPDX-FileCopyrightText: The uwuAOSP Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.uwuaosp.compose.widget.ui

import android.graphics.Typeface
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.google.android.material.R as MaterialR

/** Semantic icon colors; the primary action retains its own accessible colors. */
enum class StatusCardLevel { Default, Positive, Warning, Error, Inactive }

@Immutable
data class StatusCardColors(
    val container: Color,
    val title: Color,
    val summary: Color,
    val icon: Color,
    val iconContainer: Color,
    val actionContainer: Color,
    val actionContent: Color,
    val loadingIndicator: Color,
)

object StatusCardDefaults {
    @Composable
    fun colors(
        level: StatusCardLevel = StatusCardLevel.Default,
        darkTheme: Boolean = isSystemInDarkTheme(),
    ): StatusCardColors {
        val scheme = MaterialTheme.colorScheme
        val icon = when (level) {
            StatusCardLevel.Positive -> colorResource(MaterialR.color.m3_ref_palette_green60)
            StatusCardLevel.Warning -> colorResource(MaterialR.color.m3_ref_palette_yellow80)
            StatusCardLevel.Error -> colorResource(MaterialR.color.m3_ref_palette_red50)
            StatusCardLevel.Inactive -> Color(0xFFD1C2CB)
            StatusCardLevel.Default -> scheme.primary
        }
        val iconContainer = when (level) {
            StatusCardLevel.Positive -> colorResource(
                if (darkTheme) MaterialR.color.m3_ref_palette_green20
                else MaterialR.color.m3_ref_palette_green95,
            )
            StatusCardLevel.Warning -> colorResource(
                if (darkTheme) MaterialR.color.m3_ref_palette_yellow20
                else MaterialR.color.m3_ref_palette_yellow95,
            )
            StatusCardLevel.Error -> colorResource(
                if (darkTheme) MaterialR.color.m3_ref_palette_red20
                else MaterialR.color.m3_ref_palette_red95,
            )
            else -> scheme.surfaceContainerHigh
        }
        return StatusCardColors(
            container = scheme.surfaceBright,
            title = scheme.onSurface,
            summary = scheme.onSurfaceVariant,
            icon = icon,
            iconContainer = iconContainer,
            actionContainer = scheme.primary,
            actionContent = scheme.onPrimary,
            loadingIndicator = colorResource(
                if (darkTheme) MaterialR.color.m3_sys_color_dark_primary
                else MaterialR.color.m3_sys_color_light_primary,
            ),
        )
    }

    @Composable
    internal fun titleStyle() = statusTextStyle(
        appearance = android.R.style.TextAppearance_DeviceDefault_Widget_ActionBar_Title,
        fontSize = 22.sp,
        expressiveFontFamily = "variable-title-large-emphasized",
    )

    @Composable
    internal fun summaryStyle() = statusTextStyle(
        appearance = android.R.style.TextAppearance_DeviceDefault,
        fontSize = 14.sp,
        expressiveFontFamily = "variable-body-medium",
    )

    @Composable
    internal fun actionStyle() = statusTextStyle(
        appearance = android.R.style.TextAppearance_DeviceDefault_Medium,
        fontSize = 14.sp,
        expressiveFontFamily = "variable-label-large",
    )
}

/**
 * Typography is defined in Kotlin; only inherited platform font defaults are resolved.
 * Keep the original API 36 expressive families and TextView-compatible font padding.
 */
@Composable
private fun statusTextStyle(
    appearance: Int,
    fontSize: TextUnit,
    expressiveFontFamily: String,
): TextStyle {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration, appearance, fontSize, expressiveFontFamily) {
        val ids = intArrayOf(
            android.R.attr.fontFamily, android.R.attr.textStyle,
            android.R.attr.textFontWeight,
        ).sortedArray()
        val attributes = context.obtainStyledAttributes(appearance, ids)
        try {
            var typeface = Typeface.create(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                    expressiveFontFamily
                } else {
                    attributes.getString(ids.indexOf(android.R.attr.fontFamily)) ?: "sans-serif"
                },
                attributes.getInt(ids.indexOf(android.R.attr.textStyle), Typeface.NORMAL),
            )
            val weight = attributes.getInt(ids.indexOf(android.R.attr.textFontWeight), -1)
            if (weight >= 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                typeface = Typeface.create(typeface, weight, typeface.isItalic)
            }
            TextStyle(
                fontFamily = FontFamily(typeface),
                fontWeight = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    FontWeight(typeface.weight)
                } else if (typeface.isBold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (typeface.isItalic) FontStyle.Italic else FontStyle.Normal,
                fontSize = fontSize,
                letterSpacing = 0.em,
                platformStyle = PlatformTextStyle(includeFontPadding = true),
            )
        } finally {
            attributes.recycle()
        }
    }
}
