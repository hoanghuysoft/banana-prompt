package com.techfox.bananaprompt.ui.components.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.liquiddroid.compose.GlassButtonSize
import dev.liquiddroid.compose.LiquidButton
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioActivityIndicator as GlassActivityIndicator
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList as GlassGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioTextField as GlassTextField

@Composable
fun PromptTitleInput(
    title: String,
    onTitleChange: (String) -> Unit,
    onGenerateTitle: () -> Unit,
    isGeneratingTitle: Boolean,
    generateEnabled: Boolean,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalGlassColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "TITLE",
                style = IosTypography.footnote,
                fontWeight = FontWeight.Medium,
                color = colors.secondaryContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp)
                    .semantics { heading() },
            )
            LiquidButton(
                onClick = onGenerateTitle,
                enabled = generateEnabled && !isGeneratingTitle,
                size = GlassButtonSize.Small,
            ) {
                if (isGeneratingTitle) {
                    GlassActivityIndicator(size = 14.dp)
                    Spacer(Modifier.width(4.dp))
                    Text("Naming...")
                } else {
                    SfIcon("sparkles", "Generate title with Gemini", size = 14.dp)
                    Text("Auto-name")
                }
            }
        }

        GlassGroupedList {
            GlassTextField(
                value = title,
                onValueChange = onTitleChange,
                placeholder = "Give this prompt a short title...",
                modifier = Modifier.semantics { contentDescription = "Prompt title" },
            )
        }

        if (isError) {
            Text(
                text = "Title cannot be empty",
                color = colors.destructive,
                style = IosTypography.footnote,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
    }
}
