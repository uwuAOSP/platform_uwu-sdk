/*
 * SPDX-FileCopyrightText: The uwuAOSP Project
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package org.uwuaosp.compose.gallery.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.SecurityUpdateGood
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import org.uwuaosp.compose.gallery.R
import org.uwuaosp.compose.widget.preference.SettingsSection
import org.uwuaosp.compose.widget.preference.SwitchPreferenceRow
import org.uwuaosp.compose.widget.scaffold.SettingsScaffold
import org.uwuaosp.compose.widget.ui.SettingsStatusCard
import org.uwuaosp.compose.widget.ui.SettingsStatusCardProgress
import org.uwuaosp.compose.widget.ui.StatusCardAction
import org.uwuaosp.compose.widget.ui.StatusCardLevel
import org.uwuaosp.compose.widget.ui.StatusCardIconAction

private enum class CardStage(val label: Int, val title: Int, val action: Int) {
    Idle(R.string.status_card_idle, R.string.status_card_idle_title, R.string.status_card_check_action),
    Loading(R.string.status_card_loading, R.string.status_card_loading_title, R.string.status_card_loading),
    Available(R.string.status_card_available, R.string.status_card_available_title, R.string.status_card_download_action),
    Downloading(R.string.status_card_downloading, R.string.status_card_downloading_title, R.string.status_card_pause_action),
    Paused(R.string.status_card_paused, R.string.status_card_paused_title, R.string.status_card_resume_action),
    Ready(R.string.status_card_ready, R.string.status_card_ready_title, R.string.status_card_install_action),
    Installing(R.string.status_card_installing, R.string.status_card_installing_title, R.string.status_card_installing_action),
    Reboot(R.string.status_card_reboot, R.string.status_card_reboot_title, R.string.status_card_reboot_action),
    Failed(R.string.status_card_failed, R.string.status_card_failed_title, R.string.status_card_retry_action),
}

/** All state and sample data live here, never in the shared component. */
@Composable
fun StatusCardPage(onBack: () -> Unit) {
    var stage by rememberSaveable { mutableStateOf(CardStage.Idle) }
    var progress by rememberSaveable { mutableFloatStateOf(0.42f) }
    var enabled by rememberSaveable { mutableStateOf(true) }
    var summary by rememberSaveable { mutableStateOf(true) }
    val hasProgress = stage in setOf(CardStage.Downloading, CardStage.Paused, CardStage.Installing)
    LaunchedEffect(stage) {
        if (stage == CardStage.Loading) {
            delay(1800)
            stage = CardStage.Available
        }
    }
    val icon = rememberVectorPainter(
        when (stage) {
            CardStage.Ready -> Icons.AutoMirrored.Outlined.PlaylistAddCheck
            CardStage.Idle -> Icons.Outlined.SecurityUpdateGood
            CardStage.Reboot -> Icons.Outlined.RestartAlt
            CardStage.Failed -> Icons.Outlined.CloudOff
            else -> Icons.Outlined.SystemUpdate
        },
    )
    val level = when (stage) {
        CardStage.Idle, CardStage.Ready, CardStage.Reboot -> StatusCardLevel.Positive
        CardStage.Available, CardStage.Failed -> StatusCardLevel.Warning
        else -> StatusCardLevel.Default
    }
    SettingsScaffold(
        title = stringResource(R.string.status_card_title),
        showBackButton = true,
        onNavigateUp = onBack,
        startCollapsed = false,
    ) {
        val progressContent: (@Composable () -> Unit)? = if (hasProgress) {
            {
                SettingsStatusCardProgress(
                    progress = { progress },
                    text = stringResource(
                        R.string.status_card_progress,
                        (progress * 100).roundToInt(),
                        (progress * 2050).roundToInt(),
                    ),
                    paused = stage == CardStage.Paused,
                )
            }
        } else null
        SettingsStatusCard(
            title = stringResource(stage.title),
            icon = icon,
            summary = if (!summary || stage in setOf(CardStage.Idle, CardStage.Loading)) null
            else stringResource(
                if (stage == CardStage.Failed) R.string.status_card_error_summary
                else R.string.status_card_sample_summary,
            ),
            level = level,
            loading = stage == CardStage.Loading || stage == CardStage.Installing,
            iconKey = stage,
            iconSize = if (stage == CardStage.Failed) 40.dp else 48.dp,
            iconContentScale = ContentScale.Fit,
            animateIcon = stage != CardStage.Ready,
            action = StatusCardAction(
                label = stringResource(stage.action),
                enabled = enabled && stage !in setOf(CardStage.Loading, CardStage.Installing),
                onClick = {
                    stage = when (stage) {
                        CardStage.Idle, CardStage.Failed -> CardStage.Loading
                        CardStage.Available -> {
                            progress = 0f
                            CardStage.Downloading
                        }
                        CardStage.Downloading -> CardStage.Paused
                        CardStage.Paused -> CardStage.Downloading
                        CardStage.Ready -> {
                            progress = 0f
                            CardStage.Installing
                        }
                        CardStage.Reboot -> CardStage.Idle
                        else -> stage
                    }
                },
            ),
            progressContent = progressContent,
            leadingAction = if (stage == CardStage.Paused) {
                StatusCardIconAction(
                    icon = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.status_card_cancel_download),
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                    contentColor = MaterialTheme.colorScheme.error,
                    onClick = { stage = CardStage.Available; progress = 0f },
                )
            } else null,
        )
        SettingsSection(stringResource(R.string.status_card_controls)) {
            item {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.status_card_controls_summary))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardStage.entries.forEach { item ->
                            FilterChip(
                                selected = stage == item,
                                onClick = { stage = item },
                                label = { Text(stringResource(item.label)) },
                            )
                        }
                    }
                    Slider(
                        value = progress,
                        onValueChange = { progress = it },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = hasProgress && stage != CardStage.Paused,
                        onValueChangeFinished = {
                            if (progress >= 1f) {
                                stage = if (stage == CardStage.Installing) CardStage.Reboot
                                else CardStage.Ready
                            }
                        },
                    )
                }
            }
            item {
                SwitchPreferenceRow(
                    title = stringResource(R.string.status_card_enabled),
                    summary = "",
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                )
            }
            item {
                SwitchPreferenceRow(
                    title = stringResource(R.string.status_card_summary),
                    summary = "",
                    checked = summary,
                    onCheckedChange = { summary = it },
                )
            }
        }
    }
}
