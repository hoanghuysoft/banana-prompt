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
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.navigation.NavController
import coil3.asDrawable
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Size
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptRepository
import com.techfox.bananaprompt.navigation.Screen
import com.techfox.bananaprompt.utils.FaceDetectionHelper
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import me.saket.telephoto.zoomable.ZoomSpec
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState
import java.io.File
import kotlin.math.abs

@OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalSharedTransitionApi::class
)
@Composable
fun PromptDetailScreen(
    navController: NavController,
    promptId: String?,
    modifier: Modifier = Modifier
) {
    var prompt by remember { mutableStateOf<Prompt?>(null) }
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboard.current
    val scope = rememberCoroutineScope()

    var fabMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var isImageViewerVisible by remember { mutableStateOf(false) }
    var isContentImageVisible by rememberSaveable { mutableStateOf(false) }

    var imageAlignment by remember { mutableStateOf(Alignment.Center) }
    var imageContentScale by remember { mutableStateOf(ContentScale.Crop) }

    if (fabMenuExpanded) {
        BackHandler { fabMenuExpanded = false }
    }

    LaunchedEffect(promptId) {
        if (promptId != null) {
            val allPrompts = PromptRepository.loadPrompts(context)
            prompt = allPrompts.find { it.id == promptId }
        }
    }

    val configuration = LocalConfiguration.current
    LaunchedEffect(prompt, configuration) {
        if (prompt != null && prompt!!.previewImage.isNotBlank()) {
            if (prompt!!.backgroundAlignmentY != null) {
                imageAlignment = BiasAlignment(0f, prompt!!.backgroundAlignmentY!!)
                imageContentScale = ContentScale.Crop
            } else {
                val imageLoader = coil3.ImageLoader(context)
                val request = ImageRequest.Builder(context)
                    .data(File(context.filesDir, "images/${prompt!!.previewImage}"))
                    .size(Size.ORIGINAL)
                    .build()

                val result = imageLoader.execute(request)
                if (result is SuccessResult) {
                    val bitmap = result.image.asDrawable(context.resources).toBitmap()
                    val faceRect = FaceDetectionHelper.detectFace(context, bitmap)
                    if (faceRect != null) {
                        val imageHeight = bitmap.height
                        val faceCenterY = faceRect.centerY()
                        val normalizedY = (faceCenterY.toFloat() / imageHeight.toFloat()) * 2f - 1f

                        imageAlignment = BiasAlignment(0f, normalizedY)
                        imageContentScale = ContentScale.Crop

                        // Save the alignment
                        val allPrompts = PromptRepository.loadPrompts(context).toMutableList()
                        val promptToUpdate = allPrompts.find { it.id == prompt!!.id }
                        if (promptToUpdate != null) {
                            val updatedPrompt = promptToUpdate.copy(
                                backgroundAlignmentY = normalizedY
                            )
                            val index = allPrompts.indexOf(promptToUpdate)
                            allPrompts[index] = updatedPrompt
                            PromptRepository.savePrompts(context, allPrompts)
                            prompt = updatedPrompt
                        }
                    } else {
                        imageAlignment = Alignment.Center
                        imageContentScale = ContentScale.Crop
                    }
                }
            }
        }
    }

    if (showDeleteDialog && prompt != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Prompt?") },
            text = { Text("Are you sure you want to delete '${prompt!!.title}'? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        prompt?.let { currentPromptToDelete ->
                            if (currentPromptToDelete.previewImage.isNotBlank()) {
                                val imageFile = File(
                                    context.filesDir,
                                    "images/${currentPromptToDelete.previewImage}"
                                )
                                if (imageFile.exists()) {
                                    try {
                                        imageFile.delete()
                                    } catch (_: SecurityException) {
                                        Toast.makeText(
                                            context,
                                            "Error deleting image file.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }

                            val currentPrompts =
                                PromptRepository.loadPrompts(context).toMutableList()
                            currentPrompts.removeAll { it.id == currentPromptToDelete.id }
                            PromptRepository.savePrompts(context, currentPrompts)
                            Toast.makeText(context, "Prompt deleted", Toast.LENGTH_SHORT).show()
                            showDeleteDialog = false
                            navController.popBackStack()
                        }
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    SharedTransitionLayout {
        AnimatedContent(
            targetState = isImageViewerVisible,
            transitionSpec = {
                fadeIn(animationSpec = tween(300)) togetherWith
                        fadeOut(animationSpec = tween(300))
            },
            label = "ScreenStateAnimation"
        ) { isFullScreen ->
            val currentAnimatedVisibilityScope = this@AnimatedContent

            if (isFullScreen && prompt != null) {
                val imageModel = File(context.filesDir, "images/${prompt!!.previewImage}")
                FullScreenImageViewer(
                    imageModel = imageModel,
                    contentDescription = "Full screen view of ${prompt!!.title}",
                    onDismiss = { isImageViewerVisible = false },
                    animatedVisibilityScope = currentAnimatedVisibilityScope,
                    promptId = prompt!!.id
                )
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (prompt != null && prompt!!.previewImage.isNotBlank()) {
                        val backgroundImageModel =
                            File(context.filesDir, "images/${prompt!!.previewImage}")
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.3f)
                        ) {
                            Image(
                                painter = rememberAsyncImagePainter(model = backgroundImageModel),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = imageContentScale,
                                alignment = imageAlignment
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.Transparent,
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.3f),
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                                MaterialTheme.colorScheme.surface
                                            ),
                                            startY = 0f,
                                            endY = Float.POSITIVE_INFINITY
                                        )
                                    )
                            )
                        }
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        topBar = {
                            TopAppBar(
                                title = {
                                    Text(
                                        prompt?.title ?: "Prompt Detail",
                                        modifier = Modifier.basicMarquee(),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip,
                                    )
                                },
                                navigationIcon = {
                                    IconButton(onClick = { navController.popBackStack() }) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back"
                                        )
                                    }
                                },
                                modifier = Modifier.statusBarsPadding(),
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = Color.Transparent
                                ),
                                actions = {
                                    if (prompt?.previewImage?.isNotBlank() == true) {
                                        IconButton(
                                            onClick = {
                                                isContentImageVisible = !isContentImageVisible
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (isContentImageVisible)
                                                    Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                contentDescription = if (isContentImageVisible)
                                                    "Hide content image" else "Show content image"
                                            )
                                        }
                                    }
                                }
                            )
                        },
                        floatingActionButton = {
                            if (prompt != null) {
                                FloatingActionButtonMenu(
                                    expanded = fabMenuExpanded,
                                    button = {
                                        ToggleFloatingActionButton(
                                            checked = fabMenuExpanded,
                                            onCheckedChange = {
                                                fabMenuExpanded = !fabMenuExpanded
                                            },
                                            modifier = Modifier.semantics {
                                                stateDescription =
                                                    if (fabMenuExpanded) "Expanded" else "Collapsed"
                                                contentDescription = "Toggle menu"
                                            }
                                        ) {
                                            val icon =
                                                if (fabMenuExpanded) Icons.Filled.Close else Icons.Filled.Edit
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = if (fabMenuExpanded) "Close menu" else "Open menu"
                                            )
                                        }
                                    }
                                ) {
                                    FloatingActionButtonMenuItem(
                                        onClick = {
                                            scope.launch {
                                                clipboardManager.setClipEntry(
                                                    ClipEntry(
                                                        ClipData.newPlainText(
                                                            "Prompt Text",
                                                            prompt!!.promptText
                                                        )
                                                    )
                                                )
                                                Toast.makeText(
                                                    context,
                                                    "Prompt copied to clipboard!",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                            fabMenuExpanded = false
                                            PromptRepository.incrementCopyCount(
                                                context,
                                                prompt!!.id
                                            )
                                        },
                                        icon = {
                                            Icon(
                                                Icons.Filled.ContentCopy,
                                                contentDescription = null
                                            )
                                        },
                                        text = { Text("Copy Prompt") }
                                    )
                                    FloatingActionButtonMenuItem(
                                        onClick = {
                                            navController.navigate(
                                                Screen.EditPrompt.createRoute(
                                                    prompt!!.id
                                                )
                                            )
                                            fabMenuExpanded = false
                                        },
                                        icon = {
                                            Icon(
                                                Icons.Filled.Edit,
                                                contentDescription = null
                                            )
                                        },
                                        text = { Text("Edit Prompt") }
                                    )
                                    FloatingActionButtonMenuItem(
                                        onClick = {
                                            showDeleteDialog = true
                                            fabMenuExpanded = false
                                        },
                                        icon = {
                                            Icon(
                                                Icons.Filled.Delete,
                                                contentDescription = null
                                            )
                                        },
                                        text = { Text("Delete Prompt") }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        if (prompt == null) {
                            Column(
                                modifier = modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                if (promptId == null) {
                                    Text("Error: Prompt ID not provided.")
                                } else {
                                    Text("Prompt not found or is loading...")
                                }
                            }
                            return@Scaffold
                        }

                        val currentPrompt = prompt!!
                        val imageModel = remember(currentPrompt.previewImage, context) {
                            if (currentPrompt.previewImage.isNotBlank()) {
                                File(context.filesDir, "images/${currentPrompt.previewImage}")
                            } else {
                                null
                            }
                        }

                        PromptDetailContent(
                            currentPrompt = currentPrompt,
                            imageModel = imageModel,
                            onImageClick = { isImageViewerVisible = true },
                            animatedVisibilityScope = currentAnimatedVisibilityScope,
                            isImageVisible = isContentImageVisible,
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

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedTransitionScope.PromptDetailContent(
    currentPrompt: Prompt,
    imageModel: File?,
    onImageClick: () -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope,
    isImageVisible: Boolean,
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
            Image(
                painter = rememberAsyncImagePainter(model = imageModel),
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
            Spacer(modifier = Modifier.height(16.dp))
        } else {
            Spacer(modifier = Modifier.height(16.dp))
        }

        Text(text = "Full Prompt:", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        SelectionContainer {
            Text(
                text = formattedJson ?: currentPrompt.promptText,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedTransitionScope.FullScreenImageViewer(
    imageModel: File,
    contentDescription: String,
    onDismiss: () -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope,
    promptId: String
) {
    val zoomableState = rememberZoomableState(
        zoomSpec = ZoomSpec(maxZoomFactor = 3f)
    )
    val zoomableImageState = rememberZoomableImageState(zoomableState)

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    val dismissThreshold = 150f

    val alpha = if (isDragging) {
        (1f - (abs(dragOffsetY) / (dismissThreshold * 2))).coerceIn(0f, 1f)
    } else 1f

    val currentZoomFraction = zoomableState.zoomFraction
    if (currentZoomFraction != null) {
        if (currentZoomFraction <= 1f && !isDragging) {
            BackHandler { onDismiss() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = alpha * 0.8f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                val currentZoom = zoomableState.zoomFraction
                if (currentZoom != null) {
                    if (currentZoom <= 1f) onDismiss()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        ZoomableAsyncImage(
            model = imageModel,
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .offset(y = dragOffsetY.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { _ ->
                            val currentZoom = zoomableState.zoomFraction
                            if (currentZoom != null) {
                                if (currentZoom <= 1f) {
                                    isDragging = true
                                 }
                            }
                        },
                        onDragEnd = {
                            if (isDragging) {
                                if (abs(dragOffsetY) > dismissThreshold) {
                                    onDismiss()
                                } else {
                                    dragOffsetY = 0f
                                }
                                isDragging = false
                            }
                        },
                        onDrag = { _, dragAmount ->
                            val currentZoom = zoomableState.zoomFraction
                            if (currentZoom != null) {
                                if (currentZoom <= 1f && isDragging) {
                                    dragOffsetY += dragAmount.y * 0.3f
                                }
                            }
                        }
                    )
                }
                .sharedElement(
                    sharedContentState = rememberSharedContentState(key = "image-$promptId"),
                    animatedVisibilityScope = animatedVisibilityScope
                ),
            state = zoomableImageState,
            onLongClick = {
                val currentZoom = zoomableState.zoomFraction
                if (currentZoom != null) {
                    if (currentZoom <= 1f) onDismiss()
                }
            }
        )
    }
}
