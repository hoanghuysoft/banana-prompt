package com.techfox.bananaprompt.ui.components.detail

import dev.liquiddroid.compose.material3.AlertDialog
import androidx.compose.material3.Text
import dev.liquiddroid.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
fun PromptDeleteDialog(
    promptTitle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Prompt?") },
        text = { Text("Are you sure you want to delete '$promptTitle'? This action cannot be undone.") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
