package com.techfox.bananaprompt.ui.screens

import android.content.ClipData
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import dev.liquiddroid.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurScope
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.techfox.bananaprompt.navigation.LocalIsDualPane
import com.techfox.bananaprompt.ui.components.detail.FullScreenImageViewer
import com.techfox.bananaprompt.ui.components.detail.IngredientBottomSheet
import com.techfox.bananaprompt.ui.components.detail.PromptDeleteDialog
import com.techfox.bananaprompt.ui.components.detail.PromptDetailContent
import com.techfox.bananaprompt.ui.components.detail.PromptDetailFabMenu
import com.techfox.bananaprompt.ui.components.detail.PromptDetailTopBar
import com.techfox.bananaprompt.ui.viewmodel.PromptDetailViewModel
import kotlinx.coroutines.launch
import java.io.File

private val DetailBoundsTransform = BoundsTransform { _, _ ->
    spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
}

private val DetailHeaderProgressiveBlurSpec = BlurRadiusSpec.verticalGradient(
    stops = listOf(
        BlurStop(fraction = 0.0f, radius = 0.dp),
        BlurStop(fraction = 0.30f, radius = 0.dp),
        BlurStop(fraction = 0.70f, radius = 7.dp),
        BlurStop(fraction = 1.0f, radius = 14.dp)
    )
)

private val DetailHeaderProgressiveBlurBlock: BlurScope.() -> Unit = {
    blurRadiusSpec = DetailHeaderProgressiveBlurSpec
}

@Composable
fun PromptDetailScreen(
    promptId: String?,
    onBackClick: () -> Unit,
    onEditClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    viewModel: PromptDetailViewModel = viewModel()
) {
    remember(promptId) {
        viewModel.primePrompt(promptId)
        true
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboardManager = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val isDualPane = LocalIsDualPane.current
    val activeSharedScope = if (!isDualPane) sharedTransitionScope else null
    val activeAnimatedScope = if (!isDualPane) animatedVisibilityScope else null

    LaunchedEffect(promptId) {
        viewModel.loadPrompt(promptId)
    }

    if (uiState.fabMenuExpanded) {
        BackHandler { viewModel.setFabMenuExpanded(false) }
    }

    if (uiState.showDeleteDialog && uiState.prompt != null) {
        PromptDeleteDialog(
            promptTitle = uiState.prompt!!.title,
            onConfirm = {
                viewModel.deletePrompt {
                    Toast.makeText(context, "Prompt deleted", Toast.LENGTH_SHORT).show()
                    onBackClick()
                }
            },
            onDismiss = { viewModel.setShowDeleteDialog(false) }
        )
    }

    if (uiState.showIngredientBottomSheet && uiState.prompt != null) {
        IngredientBottomSheet(
            ingredientImageFileName = uiState.prompt!!.ingredientImage,
            onDismiss = { viewModel.setShowIngredientBottomSheet(false) }
        )
    }

    SharedTransitionLayout {
        val internalSharedScope = this

        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (activeSharedScope != null && activeAnimatedScope != null) {
                            with(activeSharedScope) {
                                Modifier.sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "container-${promptId ?: ""}"),
                                    animatedVisibilityScope = activeAnimatedScope,
                                    boundsTransform = DetailBoundsTransform,
                                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                                        ContentScale.FillBounds
                                    ),
                                    zIndexInOverlay = 0f
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
                    .background(MaterialTheme.colorScheme.background)
            ) {
                    val prompt = uiState.prompt
                    if (prompt != null && prompt.previewImage.isNotBlank()) {
                        val backgroundImageModel = remember(prompt.previewImage, context) {
                            File(context.filesDir, "images/${prompt.previewImage}")
                        }
                        val backgroundColor = MaterialTheme.colorScheme.background
                        val headerFadeBrush = remember(backgroundColor) {
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.25f to Color.Transparent,
                                0.55f to backgroundColor.copy(alpha = 0.38f),
                                0.80f to backgroundColor.copy(alpha = 0.85f),
                                0.94f to backgroundColor,
                                1.0f to backgroundColor
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.3f)
                                .then(
                                    if (activeSharedScope != null && activeAnimatedScope != null) {
                                        with(activeSharedScope) {
                                            Modifier.sharedBounds(
                                                sharedContentState = rememberSharedContentState(key = "image-${prompt.id}"),
                                                animatedVisibilityScope = activeAnimatedScope,
                                                boundsTransform = DetailBoundsTransform,
                                                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                                                    ContentScale.FillBounds
                                                ),
                                                zIndexInOverlay = 1f
                                            )
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            AsyncImage(
                                model = backgroundImageModel,
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .blur(DetailHeaderProgressiveBlurBlock),
                                contentScale = uiState.imageContentScale,
                                alignment = uiState.imageAlignment
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(headerFadeBrush)
                            )
                        }
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        topBar = {
                            PromptDetailTopBar(
                                prompt = prompt,
                                promptId = promptId,
                                isContentImageVisible = uiState.isContentImageVisible,
                                onBackClick = onBackClick,
                                onShowIngredientClick = {
                                    viewModel.setShowIngredientBottomSheet(true)
                                },
                                onToggleContentImage = { viewModel.toggleContentImageVisible() },
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope
                            )
                        },
                        floatingActionButton = {
                            if (prompt != null) {
                                Box(
                                    modifier = if (isDualPane) Modifier.padding(bottom = 84.dp) else Modifier
                                ) {
                                    PromptDetailFabMenu(
                                        expanded = uiState.fabMenuExpanded,
                                        onExpandedChange = { viewModel.setFabMenuExpanded(it) },
                                        onCopyClick = {
                                            scope.launch {
                                                clipboardManager.setClipEntry(
                                                    ClipEntry(
                                                        ClipData.newPlainText(
                                                            "Prompt Text",
                                                            prompt.promptText
                                                        )
                                                    )
                                                )
                                                Toast.makeText(
                                                    context,
                                                    "Prompt copied to clipboard!",
                                                    Toast.LENGTH_SHORT
                                                ).show()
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
                                        }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        if (uiState.isLoading) {
                            Column(
                                modifier = modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        } else if (prompt == null) {
                            Column(
                                modifier = modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                if (promptId == null) Text("Error: Prompt ID not provided.")
                                else Text("Prompt not found.")
                            }
                        } else {
                            val imageModel = remember(prompt.previewImage, context) {
                                if (prompt.previewImage.isNotBlank()) {
                                    File(context.filesDir, "images/${prompt.previewImage}")
                                } else null
                            }

                            PromptDetailContent(
                                currentPrompt = prompt,
                                imageModel = imageModel,
                                onImageClick = { viewModel.setImageViewerVisible(true) },
                                isImageVisible = uiState.isContentImageVisible,
                                isImageViewerVisible = uiState.isImageViewerVisible,
                                externalSharedScope = sharedTransitionScope,
                                internalSharedScope = internalSharedScope,
                                externalAnimatedScope = animatedVisibilityScope,
                                modifier = modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState)
                                    .padding(innerPadding)
                                    .padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 16.dp,
                                        bottom = if (isDualPane) 96.dp else 16.dp
                                    )
                            )
                        }
                    }
                }

            AnimatedVisibility(
                visible = uiState.isImageViewerVisible &&
                    uiState.prompt != null &&
                    uiState.prompt!!.previewImage.isNotBlank(),
                enter = fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)),
                exit = fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing)),
                label = "FullScreenImageViewerOverlay"
            ) {
                val activePrompt = uiState.prompt
                if (activePrompt != null && activePrompt.previewImage.isNotBlank()) {
                    val viewerImageModel = remember(activePrompt.previewImage, context) {
                        File(context.filesDir, "images/${activePrompt.previewImage}")
                    }
                    with(internalSharedScope) {
                        FullScreenImageViewer(
                            imageModel = viewerImageModel,
                            contentDescription = "Full screen view of ${activePrompt.title}",
                            onDismiss = { viewModel.setImageViewerVisible(false) },
                            animatedVisibilityScope = this@AnimatedVisibility,
                            promptId = activePrompt.id
                        )
                    }
                }
            }
        }
    }
}
