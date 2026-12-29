package com.techfox.bananaprompt.ui.components.settings

import dev.liquiddroid.compose.material3.AlertDialog
import androidx.compose.material3.Text
import dev.liquiddroid.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
fun RestoreBackupConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restore backup?") },
        text = {
            Text(
                "Restoring from a backup will add prompts, pinned prompt records, and ingredients. Existing items with matching IDs will be overwritten, and images will be imported into local storage. Continue?"
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Restore")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
