package com.techfox.bananaprompt.ui.screens

import android.content.ClipData
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.techfox.bananaprompt.navigation.Screen
import com.techfox.bananaprompt.ui.components.core.ProgressiveBlurOverlay
import com.techfox.bananaprompt.ui.components.detail.FullScreenImageViewer
import com.techfox.bananaprompt.ui.components.detail.IngredientBottomSheet
import com.techfox.bananaprompt.ui.components.detail.PromptDeleteDialog
import com.techfox.bananaprompt.ui.components.detail.PromptDetailContent
import com.techfox.bananaprompt.ui.components.detail.PromptDetailFabMenu
import com.techfox.bananaprompt.ui.components.detail.PromptDetailTopBar
import com.techfox.bananaprompt.ui.viewmodel.PromptDetailViewModel
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun PromptDetailScreen(
    navController: NavController,
    promptId: String?,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    viewModel: PromptDetailViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboardManager = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val backdrop = rememberLayerBackdrop {
        drawContent()
    }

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
                    navController.popBackStack()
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

        AnimatedContent(
            targetState = uiState.isImageViewerVisible,
            transitionSpec = {
                fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
            },
            label = "ScreenStateAnimation"
        ) { isFullScreen ->
            val currentAnimatedVisibilityScope = this@AnimatedContent

            if (isFullScreen && uiState.prompt != null) {
                val imageModel = File(context.filesDir, "images/${uiState.prompt!!.previewImage}")
                with(internalSharedScope) {
                    FullScreenImageViewer(
                        imageModel = imageModel,
                        contentDescription = "Full screen view of ${uiState.prompt!!.title}",
                        onDismiss = { viewModel.setImageViewerVisible(false) },
                        animatedVisibilityScope = currentAnimatedVisibilityScope,
                        promptId = uiState.prompt!!.id
                    )
                }
            } else {
                with(sharedTransitionScope) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .sharedBounds(
                                sharedContentState = rememberSharedContentState(key = "container-${promptId ?: ""}"),
                                animatedVisibilityScope = animatedVisibilityScope,
                                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                                    ContentScale.FillBounds
                                ),
                                zIndexInOverlay = 0f
                            )
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        val prompt = uiState.prompt
                        if (prompt != null && prompt.previewImage.isNotBlank()) {
                            val backgroundImageModel =
                                File(context.filesDir, "images/${prompt.previewImage}")

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.3f)
                            ) {
                                AsyncImage(
                                    model = backgroundImageModel,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .sharedElement(
                                            sharedContentState = rememberSharedContentState(key = "image-${prompt.id}"),
                                            animatedVisibilityScope = animatedVisibilityScope,
                                            zIndexInOverlay = 0f
                                        )
                                        .layerBackdrop(backdrop),
                                    contentScale = uiState.imageContentScale,
                                    alignment = uiState.imageAlignment
                                )

                                ProgressiveBlurOverlay(backdrop = backdrop, tintColor = MaterialTheme.colorScheme.background)

                            }
                        }

                        Scaffold(
                            containerColor = Color.Transparent,
                            topBar = {
                                PromptDetailTopBar(
                                    prompt = prompt,
                                    promptId = promptId,
                                    isContentImageVisible = uiState.isContentImageVisible,
                                    onBackClick = { navController.popBackStack() },
                                    onShowIngredientClick = {
                                        viewModel.setShowIngredientBottomSheet(
                                            true
                                        )
                                    },
                                    onToggleContentImage = { viewModel.toggleContentImageVisible() },
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope
                                )
                            },
                            floatingActionButton = {
                                if (prompt != null) {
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
                                            navController.navigate(
                                                Screen.EditPrompt.createRoute(
                                                    prompt.id
                                                )
                                            )
                                        },
                                        onDeleteClick = {
                                            viewModel.setFabMenuExpanded(false)
                                            viewModel.setShowDeleteDialog(true)
                                        }
                                    )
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
                                    animatedVisibilityScope = currentAnimatedVisibilityScope,
                                    isImageVisible = uiState.isContentImageVisible,
                                    externalSharedScope = sharedTransitionScope,
                                    internalSharedScope = internalSharedScope,
                                    externalAnimatedScope = animatedVisibilityScope,
                                    modifier = modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                        .verticalScroll(rememberScrollState())
                                        .padding(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}