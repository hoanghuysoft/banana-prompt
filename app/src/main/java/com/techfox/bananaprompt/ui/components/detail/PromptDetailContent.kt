package com.techfox.bananaprompt.ui.components.detail

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.Image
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import java.io.File

@Composable
fun PromptDetailContent(
    currentPrompt: Prompt,
    imageModel: File?,
    onImageClick: () -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope,
    isImageVisible: Boolean,
    externalSharedScope: SharedTransitionScope,
    internalSharedScope: SharedTransitionScope,
    externalAnimatedScope: AnimatedVisibilityScope,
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
        if (imageModel != null && isImageVisible) {
            with(internalSharedScope) {
                AsyncImage(
                    model = imageModel,
                    contentDescription = currentPrompt.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .sharedElement(
                            sharedContentState = rememberSharedContentState(key = "image-${currentPrompt.id}"),
                            animatedVisibilityScope = animatedVisibilityScope
                        )
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onImageClick() },
                    contentScale = ContentScale.FillWidth
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        } else {
            Spacer(modifier = Modifier.height(16.dp))
        }

        Text(
            text = "Full Prompt:",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        SelectionContainer {
            with(externalSharedScope) {
                Text(
                    text = formattedJson ?: currentPrompt.promptText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "text-${currentPrompt.id}"),
                            animatedVisibilityScope = externalAnimatedScope,
                            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth)
                        )
                )
            }
        }
    }
}
