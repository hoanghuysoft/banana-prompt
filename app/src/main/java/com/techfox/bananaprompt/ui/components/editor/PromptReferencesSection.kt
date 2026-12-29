package com.techfox.bananaprompt.ui.components.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techfox.bananaprompt.data.Ingredient
import com.techfox.bananaprompt.data.Outfit
import com.techfox.bananaprompt.ui.components.reference.ReferenceImageCard
import com.techfox.bananaprompt.ui.components.rememberSheetSessionKey
import dev.liquiddroid.compose.GlassButtonSize
import dev.liquiddroid.compose.LiquidButton
import dev.liquiddroid.compose.LiquidSheet
import dev.liquiddroid.compose.LocalLiquidSheetContentPadding
import dev.liquiddroid.compose.rememberLiquidSheetState
import dev.liquiddroid.liquid.ButtonStyle
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration as GlassContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView as GlassContentUnavailableView
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList as GlassGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton as GlassSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar as GlassSheetTopToolbar

data class ReferencePickerItem(
    val id: String,
    val name: String,
    val imagePath: String,
    val isEncrypted: Boolean,
)

@Composable
fun PromptReferencesSection(
    availableIngredients: List<Ingredient>,
    selectedIngredientIds: List<String>,
    onToggleIngredient: (String) -> Unit,
    onRemoveIngredient: (String) -> Unit,
    availableOutfits: List<Outfit>,
    selectedOutfitIds: List<String>,
    onToggleOutfit: (String) -> Unit,
    onRemoveOutfit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showIngredientPicker by remember { mutableStateOf(false) }
    var showOutfitPicker by remember { mutableStateOf(false) }

    val ingredientItems = remember(availableIngredients) {
        availableIngredients.map {
            ReferencePickerItem(it.id, it.name, it.imagePath, it.isEncrypted)
        }
    }
    val outfitItems = remember(availableOutfits) {
        availableOutfits.map {
            ReferencePickerItem(it.id, it.name, it.imagePath, it.isEncrypted)
        }
    }

    val selectedIngredients = remember(ingredientItems, selectedIngredientIds) {
        val byId = ingredientItems.associateBy { it.id }
        selectedIngredientIds.distinct().mapNotNull { byId[it] }
    }
    val selectedOutfits = remember(outfitItems, selectedOutfitIds) {
        val byId = outfitItems.associateBy { it.id }
        selectedOutfitIds.distinct().mapNotNull { byId[it] }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ReferenceRowBlock(
            title = "INGREDIENTS",
            emptyHint = "No ingredients linked yet",
            dirName = "ingredients",
            selectedItems = selectedIngredients,
            onOpenPicker = { showIngredientPicker = true },
            onRemoveItem = onRemoveIngredient,
        )

        ReferenceRowBlock(
            title = "OUTFITS",
            emptyHint = "No outfits linked yet",
            dirName = "outfits",
            selectedItems = selectedOutfits,
            onOpenPicker = { showOutfitPicker = true },
            onRemoveItem = onRemoveOutfit,
        )
    }

    ReferencePickerBottomSheet(
        visible = showIngredientPicker,
        title = "Select Ingredients",
        emptyTitle = "No ingredients saved",
        emptySubtitle = "Add images in the Ingredients tab to link them here.",
        emptySymbol = "square.stack",
        dirName = "ingredients",
        items = ingredientItems,
        selectedIds = selectedIngredientIds,
        onToggleItem = onToggleIngredient,
        onDismiss = { showIngredientPicker = false },
    )

    ReferencePickerBottomSheet(
        visible = showOutfitPicker,
        title = "Select Outfits",
        emptyTitle = "No outfits saved",
        emptySubtitle = "Add images in the Outfits tab to link them here.",
        emptySymbol = "square.3.layers.3d",
        dirName = "outfits",
        items = outfitItems,
        selectedIds = selectedOutfitIds,
        onToggleItem = onToggleOutfit,
        onDismiss = { showOutfitPicker = false },
    )
}

@Composable
private fun ReferenceRowBlock(
    title: String,
    emptyHint: String,
    dirName: String,
    selectedItems: List<ReferencePickerItem>,
    onOpenPicker: () -> Unit,
    onRemoveItem: (String) -> Unit,
) {
    val colors = LocalGlassColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = IosTypography.footnote,
                    fontWeight = FontWeight.Medium,
                    color = colors.secondaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (selectedItems.isNotEmpty()) {
                    Text(
                        text = "${selectedItems.size}",
                        style = IosTypography.footnote,
                        color = colors.tertiaryContent,
                        maxLines = 1,
                    )
                }
            }

            LiquidButton(
                onClick = onOpenPicker,
                size = GlassButtonSize.Small,
            ) {
                SfIcon(
                    systemName = if (selectedItems.isEmpty()) "plus" else "pencil",
                    contentDescription = null,
                    size = 13.dp,
                )
                Text(if (selectedItems.isEmpty()) "Link" else "Edit")
            }
        }

        if (selectedItems.isEmpty()) {
            GlassGroupedList {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = emptyHint,
                        style = IosTypography.subheadline,
                        color = colors.tertiaryContent,
                    )
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items = selectedItems, key = { it.id }) { item ->
                    ReferenceImageCard(
                        cacheKey = "$dirName-${item.id}",
                        dirName = dirName,
                        imagePath = item.imagePath,
                        name = item.name,
                        isEncrypted = item.isEncrypted,
                        onClick = onOpenPicker,
                        onRemoveClick = { onRemoveItem(item.id) },
                        cornerRadius = 14.dp,
                        modifier = Modifier.size(84.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReferencePickerBottomSheet(
    visible: Boolean,
    title: String,
    emptyTitle: String,
    emptySubtitle: String,
    emptySymbol: String,
    dirName: String,
    items: List<ReferencePickerItem>,
    selectedIds: List<String>,
    onToggleItem: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sessionKey = rememberSheetSessionKey(visible)

    key(sessionKey) {
        val sheetState = rememberLiquidSheetState(skipPartiallyExpanded = true)

        LiquidSheet(
            visible = visible,
            onDismissRequest = onDismiss,
            title = title,
            sheetState = sheetState,
            fitContent = false,
            topBar = {
                GlassSheetTopToolbar(
                    title = title,
                    actions = {
                        GlassSheetToolbarButton(onClick = onDismiss) {
                            SfIcon("xmark", "Close")
                        }
                    },
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(LocalLiquidSheetContentPadding.current)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (items.isEmpty()) {
                    GlassContentUnavailableView(
                        GlassContentUnavailableConfiguration(
                            text = emptyTitle,
                            secondaryText = emptySubtitle,
                            systemName = emptySymbol,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 220.dp),
                    )
                } else {
                    val selectedSet = selectedIds.toSet()
                    val rows = items.chunked(3)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                for (item in row) {
                                    key(item.id) {
                                        ReferenceImageCard(
                                            cacheKey = "picker-$dirName-${item.id}",
                                            dirName = dirName,
                                            imagePath = item.imagePath,
                                            name = item.name,
                                            isEncrypted = item.isEncrypted,
                                            isSelected = item.id in selectedSet,
                                            onClick = { onToggleItem(item.id) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                if (row.size < 3) {
                                    Spacer(Modifier.weight((3 - row.size).toFloat()))
                                }
                            }
                        }
                    }
                }

                LiquidButton(
                    onClick = onDismiss,
                    style = ButtonStyle.Prominent,
                    size = GlassButtonSize.Large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SfIcon("checkmark", null, tint = Color.White, size = 17.dp)
                    Text(
                        text = if (selectedIds.isEmpty()) "Done" else "Done (${selectedIds.size} selected)",
                        color = Color.White,
                    )
                }
            }
        }
    }
}
