package com.ishaan.clipq.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ishaan.clipq.R
import com.ishaan.clipq.data.models.TimerConfig
import com.ishaan.clipq.ui.theme.MonoMetricMediumStyle
import com.ishaan.clipq.ui.theme.clipQTextFieldColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerConfigSection(
    secondsInput: String,
    millisecondsInput: String,
    timerConfig: TimerConfig,
    enabled: Boolean,
    onSecondsInputChange: (String) -> Unit,
    onMillisecondsInputChange: (String) -> Unit,
    onSelectPresetSeconds: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("timer_config_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.section_timer_config),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = secondsInput,
                onValueChange = onSecondsInputChange,
                enabled = enabled,
                singleLine = true,
                label = {
                    Text(
                        text = stringResource(R.string.timer_seconds_label),
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                textStyle = MonoMetricMediumStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = MaterialTheme.shapes.medium,
                colors = clipQTextFieldColors(MaterialTheme.colorScheme),
                isError = !timerConfig.isValid,
                modifier = Modifier
                    .weight(1f)
                    .testTag("timer_seconds_input")
            )

            OutlinedTextField(
                value = millisecondsInput,
                onValueChange = onMillisecondsInputChange,
                enabled = enabled,
                singleLine = true,
                label = {
                    Text(
                        text = stringResource(R.string.timer_milliseconds_label),
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                textStyle = MonoMetricMediumStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = MaterialTheme.shapes.medium,
                colors = clipQTextFieldColors(MaterialTheme.colorScheme),
                isError = !timerConfig.isValid,
                modifier = Modifier
                    .weight(1f)
                    .testTag("timer_milliseconds_input")
            )
        }

        val presets = listOf(
            1 to stringResource(R.string.preset_1s),
            3 to stringResource(R.string.preset_3s),
            5 to stringResource(R.string.preset_5s),
            10 to stringResource(R.string.preset_10s)
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { (presetSeconds, label) ->
                val isSelected =
                    timerConfig.sanitizedSeconds == presetSeconds &&
                        timerConfig.sanitizedMilliseconds == 0
                FilterChip(
                    selected = isSelected,
                    enabled = enabled,
                    onClick = { onSelectPresetSeconds(presetSeconds) },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge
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
                        enabled = enabled,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("timer_preset_${presetSeconds}s")
                )
            }
        }

        if (timerConfig.isValid) {
            Text(
                text = stringResource(R.string.timer_summary_format, timerConfig.formattedInterval()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("timer_interval_summary")
            )
        } else {
            Text(
                text = stringResource(R.string.timer_invalid_interval),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("timer_interval_error")
            )
        }
    }
}
