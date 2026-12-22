package com.ishaan.clipq.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ishaan.clipq.R
import com.ishaan.clipq.update.GitHubReleaseInfo

@Composable
fun UpdateAvailableDialog(
    release: GitHubReleaseInfo,
    currentVersion: String,
    isDownloading: Boolean,
    downloadProgress: Float,
    downloadError: String?,
    onDownloadAndInstall: () -> Unit,
    onOpenReleasePage: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        title = {
            Text(
                text = stringResource(R.string.update_dialog_title, release.versionName),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.update_dialog_versions, currentVersion, release.versionName),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (release.releaseNotes.isNotBlank()) {
                    Text(
                        text = release.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (isDownloading) {
                    val percent = (downloadProgress * 100).toInt().coerceIn(0, 100)
                    Text(
                        text = stringResource(R.string.update_downloading, percent),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LinearProgressIndicator(
                        progress = { downloadProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (downloadError != null) {
                    Text(
                        text = downloadError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            if (release.apkDownloadUrl != null) {
                Button(
                    onClick = onDownloadAndInstall,
                    enabled = !isDownloading
                ) {
                    Text(text = stringResource(R.string.update_action_install))
                }
            } else {
                Button(
                    onClick = onOpenReleasePage,
                    enabled = !isDownloading
                ) {
                    Text(text = stringResource(R.string.update_action_open_github))
                }
            }
        },
        dismissButton = {
            if (!isDownloading) {
                TextButton(onClick = onOpenReleasePage) {
                    Text(text = stringResource(R.string.update_action_open_github))
                }
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.update_action_later))
                }
            }
        }
    )
}
