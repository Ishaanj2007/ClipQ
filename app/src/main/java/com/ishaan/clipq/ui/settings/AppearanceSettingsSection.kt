package com.ishaan.clipq.ui.settings

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ishaan.clipq.R
import com.ishaan.clipq.data.models.AppearanceMode

@Composable
fun AppearanceSettingsSection(
    appearanceMode: AppearanceMode,
    dynamicColorEnabled: Boolean,
    floatingOverlayEnabled: Boolean,
    hasOverlayPermission: Boolean,
    isQueueActive: Boolean,
    isOverlayVisible: Boolean,
    onAppearanceModeChange: (AppearanceMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onFloatingOverlayToggle: (Boolean) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onReopenOverlay: () -> Unit,
    currentVersion: String = "",
    isCheckingUpdate: Boolean = false,
    onCheckForUpdates: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("appearance_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.section_appearance),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        val modes = listOf(
            AppearanceMode.SYSTEM to stringResource(R.string.theme_mode_system),
            AppearanceMode.LIGHT to stringResource(R.string.theme_mode_light),
            AppearanceMode.DARK to stringResource(R.string.theme_mode_dark)
        )

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("appearance_mode_selector")
        ) {
            modes.forEachIndexed { index, (mode, label) ->
                SegmentedButton(
                    selected = appearanceMode == mode,
                    onClick = { onAppearanceModeChange(mode) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = modes.size,
                        baseShape = MaterialTheme.shapes.small
                    ),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        activeBorderColor = MaterialTheme.colorScheme.primary,
                        inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("theme_mode_${mode.name.lowercase()}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        SettingsToggleRow(
            title = stringResource(R.string.dynamic_color_title),
            subtitle = if (dynamicSupported) {
                stringResource(R.string.dynamic_color_subtitle)
            } else {
                stringResource(R.string.dynamic_color_unavailable)
            },
            checked = dynamicColorEnabled && dynamicSupported,
            enabled = dynamicSupported,
            onCheckedChange = onDynamicColorChange,
            testTag = "dynamic_color_switch"
        )

        SettingsToggleRow(
            title = stringResource(R.string.floating_overlay_title),
            subtitle = stringResource(R.string.floating_overlay_subtitle),
            checked = floatingOverlayEnabled,
            enabled = true,
            onCheckedChange = onFloatingOverlayToggle,
            testTag = "floating_overlay_switch"
        )

        if (floatingOverlayEnabled && !hasOverlayPermission) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.floating_overlay_permission_required),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                OutlinedButton(
                    onClick = onRequestOverlayPermission,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("grant_overlay_permission_button")
                ) {
                    Text(
                        text = stringResource(R.string.floating_overlay_grant_button),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        } else if (floatingOverlayEnabled && hasOverlayPermission && isQueueActive && !isOverlayVisible) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onReopenOverlay,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("reopen_overlay_button")
                ) {
                    Text(
                        text = stringResource(R.string.floating_overlay_reopen),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        if (currentVersion.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.updates_title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.updates_subtitle, currentVersion),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onCheckForUpdates,
                    enabled = !isCheckingUpdate,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("check_updates_button")
                ) {
                    Text(
                        text = if (isCheckingUpdate) {
                            stringResource(R.string.updates_checking)
                        } else {
                            stringResource(R.string.updates_check_button)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                }
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
