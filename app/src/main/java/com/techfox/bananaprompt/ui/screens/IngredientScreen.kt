package com.techfox.bananaprompt.ui.screens

import android.graphics.Shader
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techfox.bananaprompt.data.Ingredient
import com.techfox.bananaprompt.ui.components.ingredient.AddIngredientDialog
import com.techfox.bananaprompt.ui.components.ingredient.IngredientCard
import com.techfox.bananaprompt.ui.components.ingredient.IngredientDetailBottomSheet
import com.techfox.bananaprompt.ui.viewmodel.IngredientViewModel
import io.github.neoruaa.glasmio.core.IosPageHorizontalPadding
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.createAnimatedBlurComposeRenderEffect
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableAction as GlassContentUnavailableAction
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration as GlassContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView as GlassContentUnavailableView
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody as GlassPageBody
import io.github.neoruaa.glasmio.scaffold.glasmioHorizontalContentPadding as glassHorizontalContentPadding
import io.github.neoruaa.glasmio.scaffold.glasmioHorizontalEdgeToEdge as glassHorizontalEdgeToEdge
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior as rememberGlassFlingBehavior
import kotlinx.coroutines.flow.SharedFlow
import java.io.File

@Composable
fun IngredientScreen(
    listState: LazyListState,
    collapseProgress: State<Float>,
    scrollEdgeProgress: State<Float>,
    contentPadding: PaddingValues,
    bottomPadding: Dp,
    dialogsBackdrop: Backdrop,
    addIngredientEvents: SharedFlow<Unit>,
    viewModel: IngredientViewModel = viewModel(),
) {
    val context = LocalContext.current
    val ingredientsDir = remember(context) { File(context.filesDir, "ingredients") }
    val ingredients by viewModel.ingredients.collectAsStateWithLifecycle()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val columns = when {
        screenWidthDp >= 840 -> 5
        screenWidthDp >= 600 -> 4
        else -> 3
    }
    val colors = LocalGlassColors.current
    val maxWidth = Modifier.widthIn(max = 640.dp).fillMaxWidth()

    var showAddDialog by remember { mutableStateOf(false) }
    var selectedIngredient by remember { mutableStateOf<Ingredient?>(null) }

    LaunchedEffect(addIngredientEvents) {
        addIngredientEvents.collect {
            showAddDialog = true
        }
    }

    val pagePadding = PaddingValues(
        start = IosPageHorizontalPadding,
        end = IosPageHorizontalPadding,
        top = contentPadding.calculateTopPadding(),
        bottom = bottomPadding + 24.dp,
    )

    CompositionLocalProvider(LocalBlurBackdrop provides dialogsBackdrop) {
        GlassPageBody(
            contentPadding = pagePadding,
            scrollBarState = listState,
            topBarBlurProgress = { scrollEdgeProgress.value },
        ) { body ->
            LazyColumn(
                state = listState,
                flingBehavior = rememberGlassFlingBehavior(),
                contentPadding = glassHorizontalContentPadding(body),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .glassHorizontalEdgeToEdge()
                    .consumeWindowInsets(body)
                    .imePadding(),
            ) {
                item(key = "title") {
                    Text(
                        text = "Ingredients",
                        style = IosTypography.largeTitle,
                        fontWeight = FontWeight.Bold,
                        color = colors.content,
                        modifier = maxWidth
                            .graphicsLayer {
                                val p = collapseProgress.value.coerceIn(0f, 1f)
                                alpha = 1f - p
                                scaleX = 1f - 0.04f * p
                                scaleY = scaleX
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                val blur = 6.dp.toPx() * p
                                clip = blur >= 0.5f
                                renderEffect = if (clip) {
                                    createAnimatedBlurComposeRenderEffect(blur, Shader.TileMode.CLAMP, size)
                                } else {
                                    null
                                }
                            }
                            .offset(y = (-6).dp)
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .semantics { heading() },
                    )
                }

                if (ingredients.isEmpty()) {
                    item(key = "empty") {
                        GlassContentUnavailableView(
                            GlassContentUnavailableConfiguration(
                                text = "No ingredients yet",
                                secondaryText = "Add character faces, reference images, or objects for your prompts.",
                                systemName = "square.stack",
                                button = GlassContentUnavailableAction("Add Ingredient") { showAddDialog = true },
                            ),
                            modifier = maxWidth.heightIn(min = 300.dp),
                        )
                    }
                } else {
                    val rows = ingredients.chunked(columns)
                    items(
                        items = rows,
                        key = { row -> "row-${row.first().id}" },
                        contentType = { "ingredient_row" },
                    ) { row ->
                        Row(
                            modifier = maxWidth,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (ingredient in row) {
                                key(ingredient.id) {
                                    IngredientCard(
                                        ingredient = ingredient,
                                        onClick = { selectedIngredient = ingredient },
                                        ingredientsDir = ingredientsDir,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            if (row.size < columns) {
                                Spacer(Modifier.weight((columns - row.size).toFloat()))
                            }
                        }
                    }
                }
            }
        }
    }

    var lastSelectedIngredient by remember { mutableStateOf<Ingredient?>(null) }
    if (selectedIngredient != null) {
        lastSelectedIngredient = selectedIngredient
    }

    AddIngredientDialog(
        visible = showAddDialog,
        onDismiss = { showAddDialog = false },
        onSave = { name, uri, useEncryption ->
            viewModel.addIngredient(
                name = name,
                imageUri = uri,
                useEncryption = useEncryption,
                onSuccess = { showAddDialog = false },
                onError = { error ->
                    Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                },
            )
        },
    )

    IngredientDetailBottomSheet(
        visible = selectedIngredient != null,
        ingredient = lastSelectedIngredient,
        onDismiss = { selectedIngredient = null },
        onCopyClick = { ingredient ->
            viewModel.copyToClipboard(
                ingredient = ingredient,
                onSuccess = {
                    Toast.makeText(context, "Image copied to clipboard", Toast.LENGTH_SHORT).show()
                },
                onError = {
                    Toast.makeText(context, "Copy failed", Toast.LENGTH_SHORT).show()
                },
            )
        },
        onDeleteClick = { ingredient ->
            viewModel.deleteIngredient(ingredient.id) {
                selectedIngredient = null
            }
        },
    )
}
