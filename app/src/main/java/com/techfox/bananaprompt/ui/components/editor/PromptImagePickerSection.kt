package com.techfox.bananaprompt.ui.components.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.liquiddroid.compose.LiquidIconButton
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.icons.SfIcon
import sv.lib.squircleshape.SquircleShape

/**
 * Compact side-by-side Squircle media cards for picking optional Preview and Ingredient images.
 */
@Composable
fun PromptMediaPickerRow(
    previewImageModel: Any?,
    ingredientImageModel: Any?,
    onPickPreview: () -> Unit,
    onClearPreview: () -> Unit,
    onPickIngredient: () -> Unit,
    onClearIngredient: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalGlassColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "VISUALS",
                style = IosTypography.footnote,
                fontWeight = FontWeight.Medium,
                color = colors.secondaryContent
            )
            Text(
                text = "Optional",
                style = IosTypography.footnote,
                color = colors.tertiaryContent
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MediaSlotCard(
                label = "Preview",
                emptySymbolName = "photo",
                imageModel = previewImageModel,
                onPick = onPickPreview,
                onClear = onClearPreview,
                modifier = Modifier.weight(1f)
            )
            MediaSlotCard(
                label = "Ingredient",
                emptySymbolName = "square.stack",
                imageModel = ingredientImageModel,
                onPick = onPickIngredient,
                onClear = onClearIngredient,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MediaSlotCard(
    label: String,
    emptySymbolName: String,
    imageModel: Any?,
    onPick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalGlassColors.current
    val cardShape = remember { SquircleShape(24.dp) }
    val hasImage = imageModel != null

    Box(
        modifier = modifier
            .height(156.dp)
            .clip(cardShape)
            .background(colors.elevatedBackground)
            .then(
                if (hasImage) Modifier
                else Modifier.border(
                    width = 0.75.dp,
                    color = colors.separator,
                    shape = cardShape
                )
            )
            .clickable(onClick = onPick),
    ) {
        if (imageModel != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = imageModel,
                    contentDescription = "$label image",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.6f)
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = label,
                        style = IosTypography.caption1,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                    )
                }

                LiquidIconButton(
                    onClick = onClear,
                    size = 32.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    SfIcon("xmark", "Clear $label image", size = 14.dp)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.content.copy(alpha = if (colors.isDark) 0.10f else 0.06f)),
                    contentAlignment = Alignment.Center,
                ) {
                    SfIcon(
                        systemName = emptySymbolName,
                        contentDescription = null,
                        tint = colors.accent,
                        size = 20.dp
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = label,
                    style = IosTypography.subheadline,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.content
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Tap to add",
                    style = IosTypography.footnote,
                    color = colors.secondaryContent
                )
            }
        }
    }
}
