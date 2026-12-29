package com.techfox.bananaprompt.ui.components.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techfox.bananaprompt.data.PromptModel
import dev.liquiddroid.compose.material3.FilterChip

/**
 * 1-tap horizontal pill selector for choosing the target [PromptModel].
 */
@Composable
fun PromptModelSelector(
    selectedModel: PromptModel,
    onModelSelected: (PromptModel) -> Unit,
    modifier: Modifier = Modifier,
    models: List<PromptModel> = PromptModel.all
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Model",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = models,
                key = { it.id }
            ) { model ->
                val isSelected = model == selectedModel
                FilterChip(
                    selected = isSelected,
                    onClick = { onModelSelected(model) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = model.iconRes),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = {
                        Text(
                            text = model.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                )
            }
        }
    }
}
