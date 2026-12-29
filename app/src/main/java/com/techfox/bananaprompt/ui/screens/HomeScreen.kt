package com.techfox.bananaprompt.ui.screens

import android.graphics.Shader
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techfox.bananaprompt.R
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.ui.components.PromptCard
import com.techfox.bananaprompt.ui.components.home.FeaturedPromptsCarousel
import com.techfox.bananaprompt.ui.components.home.PromptPinDialog
import com.techfox.bananaprompt.ui.components.home.SortDropdown
import com.techfox.bananaprompt.ui.viewmodel.HomeViewModel
import io.github.neoruaa.glasmio.core.IosCardGroupSpacing
import io.github.neoruaa.glasmio.core.IosPageHorizontalPadding
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.createAnimatedBlurComposeRenderEffect
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableAction as GlassContentUnavailableAction
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration as GlassContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView as GlassContentUnavailableView
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody as GlassPageBody
import io.github.neoruaa.glasmio.scaffold.glasmioHorizontalContentPadding as glassHorizontalContentPadding
import io.github.neoruaa.glasmio.scaffold.glasmioHorizontalEdgeToEdge as glassHorizontalEdgeToEdge
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior as rememberGlassFlingBehavior
import java.io.File

@Composable
fun HomeScreen(
    listState: LazyListState,
    collapseProgress: State<Float>,
    scrollEdgeProgress: State<Float>,
    contentPadding: PaddingValues,
    bottomPadding: Dp,
    onAddPromptClick: () -> Unit,
    onPromptClick: (String) -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val imagesDir = remember(context) { File(context.filesDir, "images") }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedPromptForPin by remember { mutableStateOf<Prompt?>(null) }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val columns = when {
        screenWidthDp >= 840 -> 4
        screenWidthDp >= 600 -> 3
        else -> 2
    }
    val colors = LocalGlassColors.current
    val maxWidth = Modifier.widthIn(max = 640.dp).fillMaxWidth()

    PromptPinDialog(
        prompt = selectedPromptForPin,
        isPinned = selectedPromptForPin?.let { uiState.pinnedPromptIds.contains(it.id) } ?: false,
        canPinMore = uiState.pinnedPromptIds.size < 10,
        onConfirm = {
            selectedPromptForPin?.let { viewModel.togglePin(it) }
        },
        onDismiss = { selectedPromptForPin = null }
    )

    val pagePadding = PaddingValues(
        start = IosPageHorizontalPadding,
        end = IosPageHorizontalPadding,
        top = contentPadding.calculateTopPadding(),
        bottom = bottomPadding + 24.dp,
    )

    GlassPageBody(
        contentPadding = pagePadding,
        scrollBarState = listState,
        topBarBlurProgress = { scrollEdgeProgress.value },
    ) { body ->
            val isAllEmpty = uiState.featuredPrompts.isEmpty() &&
                uiState.pinnedPrompts.isEmpty() &&
                uiState.regularPrompts.isEmpty()

            LazyColumn(
                state = listState,
                flingBehavior = rememberGlassFlingBehavior(),
                contentPadding = glassHorizontalContentPadding(body),
                verticalArrangement = Arrangement.spacedBy(IosCardGroupSpacing),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .glassHorizontalEdgeToEdge()
                    .consumeWindowInsets(body)
                    .imePadding(),
            ) {
                item(key = "title") {
                    Row(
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
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.google_logo),
                            contentDescription = null,
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Banana",
                            style = IosTypography.largeTitle,
                            fontWeight = FontWeight.Bold,
                            color = colors.content,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                }

                if (uiState.isLoading) {
                    item(key = "loading") {
                        Box(
                            modifier = maxWidth.heightIn(min = 280.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            io.github.neoruaa.glasmio.ui.GlasmioActivityIndicator(size = 24.dp)
                        }
                    }
                } else if (uiState.errorMessage != null) {
                    item(key = "error") {
                        GlassContentUnavailableView(
                            GlassContentUnavailableConfiguration(
                                text = "Could not load prompts",
                                secondaryText = uiState.errorMessage ?: "An unexpected database error occurred.",
                                systemName = "exclamationmark.triangle",
                            ),
                            modifier = maxWidth.heightIn(min = 300.dp),
                        )
                    }
                } else if (isAllEmpty) {
                    item(key = "empty") {
                        GlassContentUnavailableView(
                            GlassContentUnavailableConfiguration(
                                text = "No prompts yet",
                                secondaryText = "Add your first AI banana prompt to get started.",
                                systemName = "sparkles",
                                button = GlassContentUnavailableAction("Add Prompt", onAddPromptClick),
                            ),
                            modifier = maxWidth.heightIn(min = 300.dp),
                        )
                    }
                } else {
                    if (uiState.pinnedPrompts.isNotEmpty()) {
                        item(key = "pinned_carousel", contentType = "carousel") {
                            FeaturedPromptsCarousel(
                                title = "Pinned",
                                subtitle = "Your favorite prompts",
                                prompts = uiState.pinnedPrompts,
                                pinnedPromptIds = uiState.pinnedPromptIds,
                                onPromptClick = { onPromptClick(it.id) },
                                onPromptLongClick = { selectedPromptForPin = it },
                                imagesDir = imagesDir,
                                modifier = maxWidth,
                            )
                        }
                    }

                    if (uiState.featuredPrompts.isNotEmpty()) {
                        item(key = "featured_carousel", contentType = "carousel") {
                            FeaturedPromptsCarousel(
                                title = "Featured Prompts",
                                subtitle = "Most copied prompts",
                                prompts = uiState.featuredPrompts,
                                pinnedPromptIds = uiState.pinnedPromptIds,
                                onPromptClick = { onPromptClick(it.id) },
                                onPromptLongClick = { selectedPromptForPin = it },
                                imagesDir = imagesDir,
                                modifier = maxWidth,
                            )
                        }
                    }

                    if (uiState.regularPrompts.isNotEmpty()) {
                        item(key = "regular_header", contentType = "header") {
                            Row(
                                modifier = maxWidth.padding(top = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (uiState.featuredPrompts.isEmpty()) "All Prompts" else "More Prompts",
                                    style = IosTypography.title2,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.content,
                                    modifier = Modifier.weight(1f).semantics { heading() },
                                )
                                SortDropdown(
                                    selectedOption = uiState.sortOption,
                                    onOptionSelected = { viewModel.setSortOption(it) },
                                )
                            }
                        }

                        val rows = uiState.regularPrompts.chunked(columns)
                        items(
                            items = rows,
                            key = { row -> "row-${row.first().id}" },
                            contentType = { "prompt_row" },
                        ) { row ->
                            Row(
                                modifier = maxWidth,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                for (prompt in row) {
                                    key(prompt.id) {
                                        PromptCard(
                                            prompt = prompt,
                                            onClick = { onPromptClick(prompt.id) },
                                            onLongClick = { selectedPromptForPin = prompt },
                                            isPinned = { uiState.pinnedPromptIds.contains(prompt.id) },
                                            imagesDir = imagesDir,
                                            modifier = Modifier.weight(1f).height(256.dp),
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
}