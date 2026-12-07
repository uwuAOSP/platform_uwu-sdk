/*
 * SPDX-FileCopyrightText: The Android Open Source Project
 * SPDX-FileCopyrightText: The uwuAOSP Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.uwuaosp.compose.widget.preference

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.uwuaosp.compose.framework.theme.SettingsDimension

/**
 * Expressive SettingsLib two-target layout. Primary navigation and switch state are independent.
 *
 * Shape clipping belongs to the containing preference group, not the primary click target.
 */
@Composable
fun TwoTargetSwitchPreference(
    model: SwitchPreferenceModel,
    primaryEnabled: () -> Boolean = { true },
    primaryOnClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val enabled = primaryEnabled()
    val contentModifier = Modifier.alpha(if (enabled) 1f else 0.38f)
    Row(
        modifier = modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceBright)
            .padding(end = SettingsDimension.preferencePadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f)
                .then(
                    if (primaryOnClick != null) {
                        Modifier.clickable(enabled = enabled, onClick = primaryOnClick)
                    } else Modifier
                )
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .heightIn(min = SettingsDimension.preferenceMinHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(SettingsDimension.preferencePadding))
            model.icon?.let { icon ->
                Box(
                    modifier = contentModifier.size(40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    icon()
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(
                modifier = contentModifier.weight(1f)
                    .padding(vertical = SettingsDimension.preferenceVerticalPadding)
            ) {
                Text(
                    text = model.title,
                    modifier = Modifier.padding(vertical = 2.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
                val summary = model.summary()
                if (!summary.isNullOrEmpty()) {
                    Text(
                        text = if (summary is AnnotatedString) summary else AnnotatedString(summary.toString()),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                modifier = contentModifier.size(18.dp),
            )
        }
        Box(
            Modifier.padding(start = 8.dp, end = 12.dp)
                .size(width = 1.dp, height = 40.dp)
                .background(MaterialTheme.colorScheme.outline)
        )
        val checked = model.checked()
        Switch(
            checked = checked ?: false,
            onCheckedChange = if (checked != null) model.onCheckedChange else null,
            enabled = checked != null && model.changeable(),
            modifier = if (checked != null) {
                Modifier.semantics { contentDescription = model.title }
            } else Modifier,
            thumbContent = {
                Icon(
                    imageVector = if (checked == true) Icons.Filled.Check else Icons.Filled.Close,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                )
            },
        )
    }
}
