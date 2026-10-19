package com.techfox.bananaprompt.ui.components.detail

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription

@Composable
fun PromptDetailFabMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onCopyClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fabContainerColor = MaterialTheme.colorScheme.primaryContainer
    val fabContentColor = MaterialTheme.colorScheme.onPrimaryContainer

    FloatingActionButtonMenu(
        expanded = expanded,
        modifier = modifier,
        button = {
            ToggleFloatingActionButton(
                checked = expanded,
                onCheckedChange = { onExpandedChange(!expanded) },
                containerColor = { fabContainerColor },
                modifier = Modifier.semantics {
                    stateDescription = if (expanded) "Expanded" else "Collapsed"
                    contentDescription = "Toggle menu"
                }
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.Close else Icons.Filled.Edit,
                    contentDescription = if (expanded) "Close menu" else "Open menu",
                    tint = fabContentColor
                )
            }
        }
    ) {
        FloatingActionButtonMenuItem(
            onClick = onCopyClick,
            icon = {
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = null
                )
            },
            text = { Text("Copy Prompt") }
        )
        FloatingActionButtonMenuItem(
            onClick = onEditClick,
            icon = {
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = null
                )
            },
            text = { Text("Edit Prompt") }
        )
        FloatingActionButtonMenuItem(
            onClick = onDeleteClick,
            icon = {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = null
                )
            },
            text = { Text("Delete Prompt") }
        )
    }
}
