package com.techfox.bananaprompt.ui.components.settings

import androidx.compose.runtime.Composable
import dev.liquiddroid.compose.GlassAlertButton
import dev.liquiddroid.compose.GlassAlertRole
import dev.liquiddroid.compose.LiquidAlert

@Composable
fun RestoreBackupConfirmDialog(
    visible: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    LiquidAlert(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "Restore backup?",
        message = "Restoring from a backup will add prompts, pinned prompt records, and ingredients. Existing items with matching IDs will be overwritten, and images will be imported into local storage. Continue?",
        buttons = listOf(
            GlassAlertButton("Cancel", onDismiss, GlassAlertRole.Cancel),
            GlassAlertButton("Restore", onConfirm),
        ),
    )
}
