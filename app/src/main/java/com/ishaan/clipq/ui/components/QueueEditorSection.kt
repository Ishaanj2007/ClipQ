package com.ishaan.clipq.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.ishaan.clipq.R
import com.ishaan.clipq.ui.theme.MonoCodeStyle
import com.ishaan.clipq.ui.theme.clipQTextFieldColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun QueueEditorSection(
    editorValue: TextFieldValue,
    processedEntryCount: Int,
    onValueChange: (TextFieldValue) -> Unit,
    onFormatAsLines: () -> Unit,
    onPasteFromClipboard: () -> Unit,
    onImportTxt: () -> Unit,
    onSelectAll: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    val entriesLabel = if (processedEntryCount == 1) {
        stringResource(R.string.editor_entries_count_singular)
    } else {
        stringResource(R.string.editor_entries_count, processedEntryCount)
    }
    val charsLabel = stringResource(R.string.editor_chars_count, editorValue.text.length)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .testTag("queue_editor_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.section_queue_editor),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entriesLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("processed_entry_count")
                )
                Text(
                    text = charsLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("editor_char_count")
                )
            }
        }

        OutlinedTextField(
            value = editorValue,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .heightIn(
                    min = if (isExpanded) 340.dp else 148.dp,
                    max = if (isExpanded) 560.dp else 240.dp
                )
                .onFocusEvent { focusState ->
                    if (focusState.isFocused) {
                        coroutineScope.launch {
                            bringIntoViewRequester.bringIntoView()
                        }
                    }
                }
                .testTag("queue_editor_input"),
            textStyle = MonoCodeStyle.copy(color = MaterialTheme.colorScheme.onSurface),
            placeholder = {
                Text(
                    text = stringResource(R.string.editor_placeholder),
                    style = MonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            },
            shape = MaterialTheme.shapes.medium,
            colors = clipQTextFieldColors(MaterialTheme.colorScheme),
            minLines = if (isExpanded) 14 else 5,
            maxLines = if (isExpanded) 30 else 10
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = { isExpanded = !isExpanded },
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("editor_expand_toggle_button")
            ) {
                Icon(
                    imageVector = if (isExpanded) {
                        Icons.Outlined.CloseFullscreen
                    } else {
                        Icons.Outlined.OpenInFull
                    },
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isExpanded) {
                        stringResource(R.string.editor_collapse)
                    } else {
                        stringResource(R.string.editor_expand)
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EditorActionButton(
                label = stringResource(R.string.action_format_lines),
                icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                enabled = editorValue.text.isNotEmpty(),
                onClick = onFormatAsLines,
                testTag = "format_lines_button"
            )
            EditorActionButton(
                label = stringResource(R.string.action_paste),
                icon = Icons.Outlined.ContentPaste,
                enabled = true,
                onClick = onPasteFromClipboard,
                testTag = "paste_button"
            )
            EditorActionButton(
                label = stringResource(R.string.action_import_txt),
                icon = Icons.Outlined.UploadFile,
                enabled = true,
                onClick = onImportTxt,
                testTag = "import_txt_button"
            )
            EditorActionButton(
                label = stringResource(R.string.action_select_all),
                icon = Icons.Outlined.SelectAll,
                enabled = editorValue.text.isNotEmpty(),
                onClick = onSelectAll,
                testTag = "select_all_button"
            )
            EditorActionButton(
                label = stringResource(R.string.action_clear),
                icon = Icons.Outlined.Clear,
                enabled = editorValue.text.isNotEmpty(),
                onClick = onClear,
                testTag = "clear_editor_button"
            )
        }
    }
}

@Composable
private fun EditorActionButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
