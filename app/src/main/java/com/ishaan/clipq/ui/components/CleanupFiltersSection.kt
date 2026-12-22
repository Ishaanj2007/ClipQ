package com.ishaan.clipq.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ishaan.clipq.R
import com.ishaan.clipq.data.models.CleanupFilterConfig
import com.ishaan.clipq.ui.settings.SettingsToggleRow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CleanupFiltersSection(
    config: CleanupFilterConfig,
    onConfigChange: (CleanupFilterConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val activeFilterCount = listOf(
        config.splitSameLine,
        config.removeListNumbering,
        config.removeLeadingAt,
        config.removeDuplicates,
        config.removeBlankEntries,
        config.cleanInstagramUrls,
        config.trimWhitespace
    ).count { it }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cleanup_filters_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { expanded = !expanded }
                .testTag("cleanup_filters_header"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.section_cleanup_filters),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.cleanup_filters_summary, activeFilterCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) {
                    stringResource(R.string.editor_collapse)
                } else {
                    stringResource(R.string.editor_expand)
                },
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

        // Filter 1: Split entries on the same line
        SettingsToggleRow(
            title = stringResource(R.string.filter_split_same_line_title),
            subtitle = stringResource(R.string.filter_split_same_line_subtitle),
            checked = config.splitSameLine,
            enabled = true,
            onCheckedChange = { onConfigChange(config.copy(splitSameLine = it)) },
            testTag = "filter_split_same_line_switch"
        )

        if (config.splitSameLine) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.filter_separators_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SeparatorToggleChip(
                        label = stringResource(R.string.sep_spaces),
                        selected = config.separators.spaces,
                        onClick = {
                            onConfigChange(
                                config.copy(
                                    separators = config.separators.copy(spaces = !config.separators.spaces)
                                )
                            )
                        },
                        testTag = "sep_spaces_chip"
                    )
                    SeparatorToggleChip(
                        label = stringResource(R.string.sep_tabs),
                        selected = config.separators.tabs,
                        onClick = {
                            onConfigChange(
                                config.copy(
                                    separators = config.separators.copy(tabs = !config.separators.tabs)
                                )
                            )
                        },
                        testTag = "sep_tabs_chip"
                    )
                    SeparatorToggleChip(
                        label = stringResource(R.string.sep_commas),
                        selected = config.separators.commas,
                        onClick = {
                            onConfigChange(
                                config.copy(
                                    separators = config.separators.copy(commas = !config.separators.commas)
                                )
                            )
                        },
                        testTag = "sep_commas_chip"
                    )
                    SeparatorToggleChip(
                        label = stringResource(R.string.sep_semicolons),
                        selected = config.separators.semicolons,
                        onClick = {
                            onConfigChange(
                                config.copy(
                                    separators = config.separators.copy(semicolons = !config.separators.semicolons)
                                )
                            )
                        },
                        testTag = "sep_semicolons_chip"
                    )
                    SeparatorToggleChip(
                        label = stringResource(R.string.sep_pipes),
                        selected = config.separators.pipes,
                        onClick = {
                            onConfigChange(
                                config.copy(
                                    separators = config.separators.copy(pipes = !config.separators.pipes)
                                )
                            )
                        },
                        testTag = "sep_pipes_chip"
                    )
                }
            }
        }

        // Filter 2: Remove list numbering
        SettingsToggleRow(
            title = stringResource(R.string.filter_remove_numbering_title),
            subtitle = stringResource(R.string.filter_remove_numbering_subtitle),
            checked = config.removeListNumbering,
            enabled = true,
            onCheckedChange = { onConfigChange(config.copy(removeListNumbering = it)) },
            testTag = "filter_remove_numbering_switch"
        )

        // Filter 3: Remove leading @
        SettingsToggleRow(
            title = stringResource(R.string.filter_remove_at_title),
            subtitle = stringResource(R.string.filter_remove_at_subtitle),
            checked = config.removeLeadingAt,
            enabled = true,
            onCheckedChange = { onConfigChange(config.copy(removeLeadingAt = it)) },
            testTag = "filter_remove_at_switch"
        )

        // Filter 4: Remove duplicate entries
        SettingsToggleRow(
            title = stringResource(R.string.filter_remove_duplicates_title),
            subtitle = stringResource(R.string.filter_remove_duplicates_subtitle),
            checked = config.removeDuplicates,
            enabled = true,
            onCheckedChange = { onConfigChange(config.copy(removeDuplicates = it)) },
            testTag = "filter_remove_duplicates_switch"
        )

        // Filter 5: Remove blank entries
        SettingsToggleRow(
            title = stringResource(R.string.filter_remove_blanks_title),
            subtitle = stringResource(R.string.filter_remove_blanks_subtitle),
            checked = config.removeBlankEntries,
            enabled = true,
            onCheckedChange = { onConfigChange(config.copy(removeBlankEntries = it)) },
            testTag = "filter_remove_blanks_switch"
        )

        // Filter 6: Clean Instagram profile URLs
        SettingsToggleRow(
            title = stringResource(R.string.filter_clean_instagram_title),
            subtitle = stringResource(R.string.filter_clean_instagram_subtitle),
            checked = config.cleanInstagramUrls,
            enabled = true,
            onCheckedChange = { onConfigChange(config.copy(cleanInstagramUrls = it)) },
            testTag = "filter_clean_instagram_switch"
        )

        // Filter 7: Trim surrounding whitespace
        SettingsToggleRow(
            title = stringResource(R.string.filter_trim_whitespace_title),
            subtitle = stringResource(R.string.filter_trim_whitespace_subtitle),
            checked = config.trimWhitespace,
            enabled = true,
            onCheckedChange = { onConfigChange(config.copy(trimWhitespace = it)) },
            testTag = "filter_trim_whitespace_switch"
        )
            }
        }
    }
}

@Composable
private fun SeparatorToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        },
        shape = MaterialTheme.shapes.small,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    )
}
