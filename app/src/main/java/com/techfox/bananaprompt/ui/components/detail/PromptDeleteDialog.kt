package com.techfox.bananaprompt.ui.components.detail

import androidx.compose.runtime.Composable
import dev.liquiddroid.compose.GlassAlertButton
import dev.liquiddroid.compose.GlassAlertRole
import dev.liquiddroid.compose.LiquidAlert

@Composable
fun PromptDeleteDialog(
    visible: Boolean,
    promptTitle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    LiquidAlert(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "Delete Prompt?",
        message = "Are you sure you want to delete '$promptTitle'? This action cannot be undone.",
        buttons = listOf(
            GlassAlertButton("Cancel", onDismiss, GlassAlertRole.Cancel),
            GlassAlertButton("Delete", onConfirm, GlassAlertRole.Destructive),
        ),
    )
}
