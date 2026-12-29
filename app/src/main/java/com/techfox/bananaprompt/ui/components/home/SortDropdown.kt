package com.techfox.bananaprompt.ui.components.home

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.techfox.bananaprompt.ui.viewmodel.SortOption
import dev.liquiddroid.compose.GlassButtonSize
import dev.liquiddroid.compose.LiquidButton
import dev.liquiddroid.compose.LiquidMenu
import dev.liquiddroid.compose.LiquidMenuItem
import io.github.neoruaa.glasmio.icons.SfIcon

@Composable
fun SortDropdown(
    selectedOption: SortOption,
    onOptionSelected: (SortOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    LiquidMenu(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        itemCount = SortOption.entries.size,
        reserveCheckmarkSpace = true,
        modifier = modifier,
        anchor = { open ->
            LiquidButton(
                onClick = open,
                size = GlassButtonSize.Small,
            ) {
                Text(text = selectedOption.displayName)
                SfIcon("arrow.up.arrow.down", "Sort prompts", size = 14.dp)
            }
        },
    ) { layer, close ->
        SortOption.entries.forEach { option ->
            LiquidMenuItem(
                title = option.displayName,
                checked = selectedOption == option,
                backdrop = layer,
                onClick = {
                    onOptionSelected(option)
                    close()
                },
            )
        }
    }
}
