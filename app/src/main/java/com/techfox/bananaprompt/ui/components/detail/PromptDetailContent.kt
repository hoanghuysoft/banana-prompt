package com.techfox.bananaprompt.ui.components.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.techfox.bananaprompt.data.Ingredient
import com.techfox.bananaprompt.data.Outfit
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.ui.components.reference.ReferenceImageCard
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import java.io.File

@Composable
fun PromptDetailContent(
    currentPrompt: Prompt,
    imageModel: File?,
    onImageClick: () -> Unit,
    isImageVisible: Boolean,
    linkedIngredients: List<Ingredient> = emptyList(),
    linkedOutfits: List<Outfit> = emptyList(),
    onIngredientClick: (Ingredient) -> Unit = {},
    onOutfitClick: (Outfit) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = LocalGlassColors.current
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
            ) + fadeOut(animationSpec = tween(180)),
        ) {
            Column {
                if (imageModel != null) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = currentPrompt.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onImageClick() },
                        contentScale = ContentScale.FillWidth,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        Text(
            text = "Full Prompt",
            style = IosTypography.headline,
            fontWeight = FontWeight.SemiBold,
            color = colors.content,
        )
        Spacer(modifier = Modifier.height(8.dp))
        SelectionContainer {
            Text(
                text = formattedJson ?: currentPrompt.promptText,
                style = IosTypography.body,
                color = colors.content,
            )
        }

        if (linkedIngredients.isNotEmpty()) {
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "Ingredients (${linkedIngredients.size})",
                style = IosTypography.headline,
                fontWeight = FontWeight.SemiBold,
                color = colors.content,
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items = linkedIngredients, key = { it.id }) { ingredient ->
                    ReferenceImageCard(
                        cacheKey = "detail-ing-${ingredient.id}",
                        dirName = "ingredients",
                        imagePath = ingredient.imagePath,
                        name = ingredient.name,
                        isEncrypted = ingredient.isEncrypted,
                        onClick = { onIngredientClick(ingredient) },
                        cornerRadius = 14.dp,
                        modifier = Modifier.size(92.dp),
                    )
                }
            }
        }

        if (linkedOutfits.isNotEmpty()) {
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "Outfits (${linkedOutfits.size})",
                style = IosTypography.headline,
                fontWeight = FontWeight.SemiBold,
                color = colors.content,
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items = linkedOutfits, key = { it.id }) { outfit ->
                    ReferenceImageCard(
                        cacheKey = "detail-out-${outfit.id}",
                        dirName = "outfits",
                        imagePath = outfit.imagePath,
                        name = outfit.name,
                        isEncrypted = outfit.isEncrypted,
                        onClick = { onOutfitClick(outfit) },
                        cornerRadius = 14.dp,
                        modifier = Modifier.size(92.dp),
                    )
                }
            }
        }
    }
}
