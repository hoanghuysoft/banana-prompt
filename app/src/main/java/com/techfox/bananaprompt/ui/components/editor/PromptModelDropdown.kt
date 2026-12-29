package com.techfox.bananaprompt.ui.components.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.techfox.bananaprompt.data.PromptModel
import dev.liquiddroid.compose.LiquidSegments
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle as GlassPreferenceGroupTitle

@Composable
fun PromptModelSelector(
    selectedModel: PromptModel,
    onModelSelected: (PromptModel) -> Unit,
    modifier: Modifier = Modifier,
    models: List<PromptModel> = PromptModel.all,
) {
    val items = remember(models) { models.map { it to it.displayName } }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        GlassPreferenceGroupTitle("Model")

        LiquidSegments(
            items = items,
            selected = selectedModel,
            onSelected = onModelSelected,
            modifier = Modifier.fillMaxWidth(),
            height = 36.dp,
        )
    }
}
