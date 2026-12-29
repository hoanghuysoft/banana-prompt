package com.techfox.bananaprompt.ui.components.home

import dev.liquiddroid.compose.material3.AlertDialog
import androidx.compose.material3.Text
import dev.liquiddroid.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.techfox.bananaprompt.data.Prompt

@Composable
fun PromptPinDialog(
    prompt: Prompt?,
    isPinned: Boolean,
    canPinMore: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (prompt == null) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isPinned) "Unpin Prompt?" else "Pin Prompt?")
        },
        text = {
            if (isPinned) {
                Text("Remove this prompt from featured section?")
            } else if (!canPinMore) {
                Text("You can only pin up to 10 prompts. Unpin another prompt first.")
            } else {
                Text("Pin this prompt to featured section?")
            }
        },
        confirmButton = {
            if (canPinMore || isPinned) {
                TextButton(onClick = {
                    onConfirm()
                    onDismiss()
                }) {
                    Text(if (isPinned) "Unpin" else "Pin")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
