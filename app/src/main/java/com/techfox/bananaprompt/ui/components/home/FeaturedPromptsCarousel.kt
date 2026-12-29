package com.techfox.bananaprompt.ui.components.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.ui.components.PromptCard
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.core.swipeBackExcluded
import java.io.File

@Composable
fun FeaturedPromptsCarousel(
    title: String,
    subtitle: String,
    prompts: List<Prompt>,
    pinnedPromptIds: Set<String>,
    onPromptClick: (Prompt) -> Unit,
    onPromptLongClick: (Prompt) -> Unit,
    modifier: Modifier = Modifier,
    imagesDir: File? = null,
) {
    if (prompts.isEmpty()) return
    val colors = LocalGlassColors.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = IosTypography.title2,
            fontWeight = FontWeight.Bold,
            color = colors.content,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = subtitle,
            style = IosTypography.subheadline,
            color = colors.secondaryContent,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .swipeBackExcluded(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 4.dp),
        ) {
            items(
                items = prompts,
                key = { it.id },
                contentType = { "featured_prompt_card" },
            ) { prompt ->
                PromptCard(
                    prompt = prompt,
                    onClick = { onPromptClick(prompt) },
                    onLongClick = { onPromptLongClick(prompt) },
                    isPinned = { pinnedPromptIds.contains(prompt.id) },
                    imagesDir = imagesDir,
                    modifier = Modifier
                        .width(236.dp)
                        .height(256.dp),
                )
            }
        }
    }
}
