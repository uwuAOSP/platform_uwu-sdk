/*
 * SPDX-FileCopyrightText: The uwuAOSP Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.uwuaosp.compose.settingslib

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Optional data carried in the existing SettingsLib ToggleInfo extras. */
object ConnectedChoiceExtras {
    const val RESELECT_ACTION = "org.uwuaosp.settings.choice.RESELECT_ACTION"
    const val ACTION_LABEL = "org.uwuaosp.settings.choice.ACTION_LABEL"
    const val HINT_ID = "org.uwuaosp.settings.choice.HINT_ID"
    const val HINT_TEXT = "org.uwuaosp.settings.choice.HINT_TEXT"
}

data class ConnectedChoiceHint(val id: String, val text: String)

class ConnectedChoice(
    val label: String,
    val icon: @Composable () -> Unit,
    val reselect: (() -> Unit)? = null,
    val reselectLabel: String? = null,
    val hint: ConnectedChoiceHint? = null,
)

private val ChoiceCaretSize = DpSize(12.dp, 8.dp)
private val ChoiceCaretGap = 2.dp

/** Single selection with an optional second action on the currently selected button. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConnectedChoiceGroup(
    choices: List<ConnectedChoice>,
    selectedIndex: Int?,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
    shouldShowHint: (String) -> Boolean,
    onHintShown: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = ToggleButtonDefaults.toggleButtonColors(
        containerColor = scheme.secondaryContainer,
        contentColor = scheme.onSecondaryContainer,
        checkedContainerColor = scheme.secondary,
        checkedContentColor = scheme.onSecondary,
    )
    Row(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        choices.forEachIndexed { index, choice ->
            val checked = index == selectedIndex
            val shapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                choices.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            val click = {
                if (checked) {
                    choice.hint?.let { onHintShown(it.id) }
                    choice.reselect?.invoke()
                } else {
                    onSelect(index)
                }
                Unit
            }
            Column(modifier = Modifier.weight(1f)) {
                val button: @Composable (beforeClick: () -> Unit) -> Unit = { beforeClick ->
                    ToggleButton(
                        checked = checked,
                        enabled = enabled,
                        onCheckedChange = {
                            beforeClick()
                            click()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).semantics {
                            role = Role.RadioButton
                            selected = checked
                            contentDescription = choice.label
                            if (checked && choice.reselect != null) {
                                onClick(label = choice.reselectLabel, action = null)
                            }
                        },
                        shapes = shapes,
                        colors = colors,
                    ) { choice.icon() }
                }
                val hint = choice.hint
                // Keep the tooltip anchor composed when selection changes so M3 can
                // animate the same ToggleButton between its connected and checked shapes.
                if (hint != null) {
                    ChoiceTooltip(hint, checked && enabled, shouldShowHint, onHintShown, button)
                } else {
                    button {}
                }
                Text(
                    text = choice.label,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        .clearAndSetSemantics {},
                    style = if (checked) MaterialTheme.typography.labelLarge
                        else MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceTooltip(
    hint: ConnectedChoiceHint,
    eligible: Boolean,
    shouldShowHint: (String) -> Boolean,
    onHintShown: (String) -> Unit,
    content: @Composable (() -> Unit) -> Unit,
) {
    val tooltip = rememberTooltipState(isPersistent = true)
    val colors = MaterialTheme.colorScheme
    val canShow by rememberUpdatedState(shouldShowHint)
    val markShown by rememberUpdatedState(onHintShown)
    LaunchedEffect(hint.id, eligible) {
        if (!eligible) {
            tooltip.dismiss()
            return@LaunchedEffect
        }
        delay(600)
        if (!canShow(hint.id)) return@LaunchedEffect
        coroutineScope {
            val show = launch { tooltip.show() }
            snapshotFlow { tooltip.isVisible }.first { it }
            markShown(hint.id)
            delay(4_000)
            tooltip.dismiss()
            show.cancel()
        }
    }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            positioning = TooltipAnchorPosition.Above,
            spacingBetweenTooltipAndAnchor = ChoiceCaretSize.height + ChoiceCaretGap,
        ),
        state = tooltip,
        focusable = false,
        enableUserInput = false,
        tooltip = {
            PlainTooltip(
                shape = RoundedCornerShape(16.dp),
                caretShape = TooltipDefaults.caretShape(ChoiceCaretSize),
                containerColor = colors.tertiary,
                contentColor = colors.onTertiary,
                shadowElevation = 2.dp,
                maxWidth = 360.dp,
            ) {
                Text(
                    text = hint.text,
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                )
            }
        },
        content = { content { tooltip.dismiss() } },
    )
}
