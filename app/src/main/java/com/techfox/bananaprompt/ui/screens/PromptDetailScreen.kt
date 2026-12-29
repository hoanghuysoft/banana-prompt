package com.techfox.bananaprompt.ui.screens

import android.content.ClipData
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import io.github.neoruaa.glasmio.ui.GlasmioActivityIndicator as GlassActivityIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurScope
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.techfox.bananaprompt.DetailHeaderUi
import com.techfox.bananaprompt.ui.components.detail.IngredientBottomSheet
import com.techfox.bananaprompt.ui.components.detail.PromptDeleteDialog
import com.techfox.bananaprompt.ui.components.detail.PromptDetailContent
import com.techfox.bananaprompt.ui.components.detail.PromptDetailFabMenu
import com.techfox.bananaprompt.ui.viewmodel.PromptDetailViewModel
import io.github.neoruaa.glasmio.core.IosPageHorizontalPadding
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost as GlassBackdropHost
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider as GlassBackdropProvider
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody as GlassPageBody
import kotlinx.coroutines.launch
import java.io.File

private val DetailHeaderProgressiveBlurSpec = BlurRadiusSpec.verticalGradient(
    stops = listOf(
        BlurStop(fraction = 0.0f, radius = 0.dp),
        BlurStop(fraction = 0.30f, radius = 0.dp),
        BlurStop(fraction = 0.70f, radius = 7.dp),
        BlurStop(fraction = 1.0f, radius = 14.dp),
    )
)

private val DetailHeaderProgressiveBlurBlock: BlurScope.() -> Unit = {
    blurRadiusSpec = DetailHeaderProgressiveBlurSpec
}

@Composable
fun PromptDetailScreen(
    promptId: String,
    scrollState: ScrollState,
    scrollEdgeProgress: State<Float>,
    contentPadding: PaddingValues,
    bottomPadding: Dp,
    dialogsBackdrop: Backdrop,
    barBackdrop: Backdrop,
    onHeaderUpdate: (DetailHeaderUi) -> Unit,
    onHeaderDispose: () -> Unit,
    onBackClick: () -> Unit,
    onEditClick: (String) -> Unit,
    onOpenFullScreenImage: (File, String) -> Unit,
    viewModel: PromptDetailViewModel = viewModel(key = "detail-$promptId"),
) {
    remember(promptId) {
        viewModel.primePrompt(promptId)
        true
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboardManager = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val colors = LocalGlassColors.current
    val prompt = uiState.prompt

    LaunchedEffect(promptId) {
        scrollState.scrollTo(0)
        viewModel.loadPrompt(promptId)
    }

    LaunchedEffect(prompt?.id, prompt?.title, prompt?.ingredientImage, prompt?.previewImage, uiState.isContentImageVisible) {
        onHeaderUpdate(
            DetailHeaderUi(
                title = prompt?.title?.ifBlank { "Prompt" } ?: "Prompt",
                hasIngredient = prompt?.ingredientImage?.isNotBlank() == true,
                hasPreviewImage = prompt?.previewImage?.isNotBlank() == true,
                isImageVisible = uiState.isContentImageVisible,
                onShowIngredient = { viewModel.setShowIngredientBottomSheet(true) },
                onToggleImage = { viewModel.toggleContentImageVisible() },
            )
        )
    }

    DisposableEffect(promptId) {
        onDispose { onHeaderDispose() }
    }

    if (uiState.fabMenuExpanded) {
        BackHandler { viewModel.setFabMenuExpanded(false) }
    }

    val pagePadding = PaddingValues(
        start = IosPageHorizontalPadding,
        end = IosPageHorizontalPadding,
        top = contentPadding.calculateTopPadding(),
        bottom = bottomPadding + 96.dp,
    )

    GlassBackdropHost(
        modifier = Modifier.fillMaxSize(),
        sampledContent = { _ ->
            Box(Modifier.fillMaxSize().background(colors.groupedBackground)) {
                if (prompt != null && prompt.previewImage.isNotBlank()) {
                    val backgroundImageModel = remember(prompt.previewImage, context) {
                        File(context.filesDir, "images/${prompt.previewImage}")
                    }
                    val bg = colors.groupedBackground
                    val headerFadeBrush = remember(bg) {
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.25f to Color.Transparent,
                            0.55f to bg.copy(alpha = 0.42f),
                            0.82f to bg.copy(alpha = 0.88f),
                            0.96f to bg,
                            1.0f to bg,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.32f),
                    ) {
                        AsyncImage(
                            model = backgroundImageModel,
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(DetailHeaderProgressiveBlurBlock),
                            contentScale = uiState.imageContentScale,
                            alignment = uiState.imageAlignment,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(headerFadeBrush),
                        )
                    }
                }
            }
        },
        overlayContent = { artwork ->
            CompositionLocalProvider(LocalBlurBackdrop provides dialogsBackdrop) {
                PromptDeleteDialog(
                    visible = uiState.showDeleteDialog && prompt != null,
                    promptTitle = prompt?.title ?: "",
                    onConfirm = {
                        viewModel.deletePrompt {
                            Toast.makeText(context, "Prompt deleted", Toast.LENGTH_SHORT).show()
                            onBackClick()
                        }
                    },
                    onDismiss = { viewModel.setShowDeleteDialog(false) },
                )

                IngredientBottomSheet(
                    visible = uiState.showIngredientBottomSheet && prompt != null,
                    ingredientImageFileName = prompt?.ingredientImage ?: "",
                    onDismiss = { viewModel.setShowIngredientBottomSheet(false) },
                )

                Box(Modifier.fillMaxSize()) {
                    GlassPageBody(
                        contentPadding = pagePadding,
                        scrollBarState = scrollState,
                        topBarBlurProgress = { scrollEdgeProgress.value },
                        background = {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .drawWithContent { drawLayer(artwork.graphicsLayer) },
                            )
                        },
                    ) { body ->
                        if (uiState.isLoading) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(body),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                GlassActivityIndicator(size = 24.dp)
                            }
                        } else if (prompt == null) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(body),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = "Prompt not found.",
                                    style = IosTypography.body,
                                    color = colors.secondaryContent,
                                )
                            }
                        } else {
                            val imageModel = remember(prompt.previewImage, context) {
                                if (prompt.previewImage.isNotBlank()) {
                                    File(context.filesDir, "images/${prompt.previewImage}")
                                } else {
                                    null
                                }
                            }
                            PromptDetailContent(
                                currentPrompt = prompt,
                                imageModel = imageModel,
                                onImageClick = {
                                    if (imageModel != null) {
                                        onOpenFullScreenImage(imageModel, "Full screen view of ${prompt.title}")
                                    }
                                },
                                isImageVisible = uiState.isContentImageVisible,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState)
                                    .padding(body),
                            )
                            Spacer(Modifier.height(16.dp))
                        }
                    }

                    if (prompt != null) {
                        GlassBackdropProvider(barBackdrop) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(end = 20.dp, bottom = 20.dp),
                            ) {
                                PromptDetailFabMenu(
                                    expanded = uiState.fabMenuExpanded,
                                    onExpandedChange = { viewModel.setFabMenuExpanded(it) },
                                    onCopyClick = {
                                        scope.launch {
                                            clipboardManager.setClipEntry(
                                                ClipEntry(ClipData.newPlainText("Prompt Text", prompt.promptText))
                                            )
                                            Toast.makeText(context, "Prompt copied to clipboard!", Toast.LENGTH_SHORT).show()
                                        }
                                        viewModel.setFabMenuExpanded(false)
                                        viewModel.onPromptCopied()
                                    },
                                    onEditClick = {
                                        viewModel.setFabMenuExpanded(false)
                                        onEditClick(prompt.id)
                                    },
                                    onDeleteClick = {
                                        viewModel.setFabMenuExpanded(false)
                                        viewModel.setShowDeleteDialog(true)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
    )
}
