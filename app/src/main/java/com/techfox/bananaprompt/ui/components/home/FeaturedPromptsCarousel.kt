package com.techfox.bananaprompt.ui.components.home

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.ui.components.PromptCard
import sv.lib.squircleshape.SquircleShape

import java.io.File

@Composable
fun FeaturedPromptsCarousel(
    title: String,
    subtitle: String,
    prompts: List<Prompt>,
    pinnedPromptIds: Set<String>,
    onPromptClick: (Prompt) -> Unit,
    onPromptLongClick: (Prompt) -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    modifier: Modifier = Modifier,
    isSharedTransitionEnabled: (Prompt) -> Boolean = { true },
    imagesDir: File? = null
) {
    if (prompts.isEmpty()) return

    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold
            )
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
        )
        HorizontalMultiBrowseCarousel(
            state = rememberCarouselState { prompts.size },
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(vertical = 8.dp),
            preferredItemWidth = 220.dp,
            itemSpacing = 8.dp,
            contentPadding = PaddingValues(horizontal = 0.dp)
        ) { index ->
            val prompt = prompts[index]
            val enableShared = isSharedTransitionEnabled(prompt)
            PromptCard(
                prompt = prompt,
                onClick = { onPromptClick(prompt) },
                onLongClick = { onPromptLongClick(prompt) },
                modifier = Modifier
                    .height(260.dp)
                    .maskClip(SquircleShape(32.dp)),
                isPinned = { pinnedPromptIds.contains(prompt.id) },
                sharedTransitionScope = if (enableShared) sharedTransitionScope else null,
                animatedVisibilityScope = if (enableShared) animatedVisibilityScope else null,
                imagesDir = imagesDir
            )
        }
    }
}
