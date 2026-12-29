package com.techfox.bananaprompt.ui.components.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.liquiddroid.compose.GlassButtonSize
import dev.liquiddroid.compose.LiquidButton
import dev.liquiddroid.compose.LiquidIconButton
import dev.liquiddroid.liquid.ButtonStyle
import io.github.neoruaa.glasmio.icons.SfIcon

@Composable
fun PromptDetailFabMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onCopyClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidButton(
                    onClick = onCopyClick,
                    style = ButtonStyle.Regular,
                    size = GlassButtonSize.Medium
                ) {
                    SfIcon("doc.on.doc", null, size = 16.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Prompt")
                }
                LiquidButton(
                    onClick = onEditClick,
                    style = ButtonStyle.Regular,
                    size = GlassButtonSize.Medium
                ) {
                    SfIcon("pencil", null, size = 16.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Prompt")
                }
                LiquidButton(
                    onClick = onDeleteClick,
                    style = ButtonStyle.Destructive,
                    size = GlassButtonSize.Medium
                ) {
                    SfIcon("trash", null, size = 16.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Prompt")
                }
            }
        }

        LiquidIconButton(
            onClick = { onExpandedChange(!expanded) },
            prominent = true,
            size = 56.dp,
            modifier = Modifier.semantics {
                stateDescription = if (expanded) "Expanded" else "Collapsed"
                contentDescription = "Toggle menu"
            }
        ) {
            SfIcon(
                systemName = if (expanded) "xmark" else "pencil",
                contentDescription = if (expanded) "Close menu" else "Open menu",
                tint = Color.White,
                size = 20.dp
            )
        }
    }
}
