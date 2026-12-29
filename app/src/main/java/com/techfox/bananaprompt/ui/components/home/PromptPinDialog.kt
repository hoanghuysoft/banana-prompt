package com.techfox.bananaprompt.ui.components.home

import androidx.compose.runtime.Composable
import com.techfox.bananaprompt.data.Prompt
import dev.liquiddroid.compose.GlassAlertButton
import dev.liquiddroid.compose.GlassAlertRole
import dev.liquiddroid.compose.LiquidAlert

@Composable
fun PromptPinDialog(
    prompt: Prompt?,
    isPinned: Boolean,
    canPinMore: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val message = when {
        isPinned -> "Remove this prompt from featured section?"
        !canPinMore -> "You can only pin up to 10 prompts. Unpin another prompt first."
        else -> "Pin this prompt to featured section?"
    }
    val buttons = buildList {
        add(GlassAlertButton("Cancel", onDismiss, GlassAlertRole.Cancel))
        if (canPinMore || isPinned) {
            add(
                GlassAlertButton(
                    if (isPinned) "Unpin" else "Pin",
                    {
                        onConfirm()
                        onDismiss()
                    },
                )
            )
        }
    }

    LiquidAlert(
        visible = prompt != null,
        onDismissRequest = onDismiss,
        title = if (isPinned) "Unpin Prompt?" else "Pin Prompt?",
        message = message,
        buttons = buttons,
    )
}
