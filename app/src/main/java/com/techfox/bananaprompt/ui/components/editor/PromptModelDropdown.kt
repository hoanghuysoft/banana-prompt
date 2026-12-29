package com.techfox.bananaprompt.ui.components.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techfox.bananaprompt.data.PromptModel
import dev.liquiddroid.compose.GlassButtonSize
import dev.liquiddroid.compose.LiquidButton
import dev.liquiddroid.liquid.ButtonStyle
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle as GlassPreferenceGroupTitle

@Composable
fun PromptModelSelector(
    selectedModel: PromptModel,
    onModelSelected: (PromptModel) -> Unit,
    modifier: Modifier = Modifier,
    models: List<PromptModel> = PromptModel.all,
) {
    val colors = LocalGlassColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        GlassPreferenceGroupTitle("Model")

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(
                items = models,
                key = { it.id },
            ) { model ->
                val isSelected = model == selectedModel
                LiquidButton(
                    onClick = { onModelSelected(model) },
                    style = if (isSelected) ButtonStyle.Prominent else ButtonStyle.Regular,
                    size = GlassButtonSize.Small,
                ) {
                    Icon(
                        painter = painterResource(id = model.iconRes),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = model.displayName,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) Color.White else colors.content,
                    )
                }
            }
        }
    }
}
