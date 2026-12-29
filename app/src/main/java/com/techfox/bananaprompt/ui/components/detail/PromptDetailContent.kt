package com.techfox.bananaprompt.ui.components.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.navigation.LocalIsDualPane
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import java.io.File

@Composable
fun PromptDetailContent(
    currentPrompt: Prompt,
    imageModel: File?,
    onImageClick: () -> Unit,
    isImageVisible: Boolean,
    isImageViewerVisible: Boolean,
    externalSharedScope: SharedTransitionScope?,
    internalSharedScope: SharedTransitionScope,
    externalAnimatedScope: AnimatedVisibilityScope?,
    modifier: Modifier = Modifier
) {
    val formattedJson = remember(currentPrompt.promptText) {
        try {
            val json = Json { prettyPrint = true }
            val jsonObject = Json.decodeFromString<JsonElement>(currentPrompt.promptText)
            json.encodeToString(JsonElement.serializer(), jsonObject)
        } catch (_: Exception) {
            null
        }
    }

    Column(modifier = modifier) {
        AnimatedVisibility(
            visible = imageModel != null && isImageVisible,
            enter = expandVertically(
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(animationSpec = tween(220)),
            exit = shrinkVertically(
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
            ) + fadeOut(animationSpec = tween(180))
        ) {
            Column {
                if (imageModel != null) {
                    val imageShape = MaterialTheme.shapes.medium
                    with(internalSharedScope) {
                        AsyncImage(
                            model = imageModel,
                            contentDescription = currentPrompt.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .sharedElementWithCallerManagedVisibility(
                                    sharedContentState = rememberSharedContentState(
                                        key = "fullscreen-image-${currentPrompt.id}"
                                    ),
                                    visible = !isImageViewerVisible,
                                    boundsTransform = { _, _ ->
                                        spring(
                                            dampingRatio = 0.84f,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    },
                                    clipInOverlayDuringTransition = OverlayClip(imageShape),
                                    zIndexInOverlay = 2f
                                )
                                .clip(imageShape)
                                .clickable(enabled = !isImageViewerVisible) { onImageClick() },
                            contentScale = ContentScale.FillWidth
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        if (imageModel == null || !isImageVisible) {
            Spacer(modifier = Modifier.height(16.dp))
        }

        Text(
            text = "Full Prompt:",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        val isDualPane = LocalIsDualPane.current
        val activeSharedScope = if (!isDualPane) externalSharedScope else null
        val activeAnimatedScope = if (!isDualPane) externalAnimatedScope else null
        SelectionContainer {
            Text(
                text = formattedJson ?: currentPrompt.promptText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .then(
                        if (activeSharedScope != null && activeAnimatedScope != null) {
                            with(activeSharedScope) {
                                Modifier.sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "text-${currentPrompt.id}"),
                                    animatedVisibilityScope = activeAnimatedScope,
                                    boundsTransform = { _, _ ->
                                        spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                                    },
                                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth),
                                    zIndexInOverlay = 2f
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
            )
        }
    }
}
