package com.techfox.bananaprompt.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.core.content.FileProvider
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
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    var prompt by remember { mutableStateOf<Prompt?>(null) }
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showIngredientBottomSheet by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboard.current
    val scope = rememberCoroutineScope()

    var fabMenuExpanded by rememberSaveable { mutableStateOf(false) }
    // State to toggle between the main detail view and the full-screen image viewer
    var isImageViewerVisible by remember { mutableStateOf(false) }
    // State for the small content image inside the scrollable text area
    var isContentImageVisible by rememberSaveable { mutableStateOf(false) }

    var imageAlignment by remember { mutableStateOf(Alignment.Center) }
    var imageContentScale by remember { mutableStateOf(ContentScale.Crop) }

    if (fabMenuExpanded) {
        BackHandler { fabMenuExpanded = false }
    }

    LaunchedEffect(promptId) {
        if (promptId != null) {
            PromptRepository.incrementOpenCount(context, promptId)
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
                            if (currentPromptToDelete.ingredientImage.isNotBlank()) {
                                val ingredientImageFile = File(
                                    context.filesDir,
                                    "images/${currentPromptToDelete.ingredientImage}"
                                )
                                if (ingredientImageFile.exists()) {
                                    try {
                                        ingredientImageFile.delete()
                                    } catch (_: SecurityException) {
                                        Toast.makeText(
                                            context,
                                            "Error deleting ingredient image.",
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
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showIngredientBottomSheet && prompt != null) {
        val ingredientImageModel = remember(prompt!!.ingredientImage, context) {
            if (prompt!!.ingredientImage.isNotBlank()) {
                File(context.filesDir, "images/${prompt!!.ingredientImage}")
            } else {
                null
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showIngredientBottomSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Ingredient image",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (ingredientImageModel != null && ingredientImageModel.exists()) {
                    Image(
                        painter = rememberAsyncImagePainter(model = ingredientImageModel),
                        contentDescription = "Ingredient image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(MaterialTheme.shapes.medium),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            try {
                                val manager =
                                    context.getSystemService(ClipboardManager::class.java)
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    ingredientImageModel
                                )
                                manager?.setPrimaryClip(
                                    ClipData.newUri(
                                        context.contentResolver,
                                        "Ingredient image",
                                        uri
                                    )
                                )
                                Toast.makeText(
                                    context,
                                    "Ingredient image copied to clipboard.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    "Copy failed: ${e.localizedMessage}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Copy image to clipboard")
                    }
                } else {
                    Text(
                        text = "No ingredient image available.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // This Layout handles the transition between the Detail View and the Full Screen Image Viewer
    SharedTransitionLayout {
        // Capture the internal scope of THIS SharedTransitionLayout
        val internalSharedScope = this

        AnimatedContent(
            targetState = isImageViewerVisible,
            transitionSpec = {
                fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
            },
            label = "ScreenStateAnimation"
        ) { isFullScreen ->
            // This scope belongs to the AnimatedContent (fade in/out), not shared transition
            val currentAnimatedVisibilityScope = this@AnimatedContent

            if (isFullScreen && prompt != null) {
                val imageModel = File(context.filesDir, "images/${prompt!!.previewImage}")

                // IMPORTANT: The viewer uses `internalSharedScope` (implicitly via receiver or passed param)
                // because it is inside SharedTransitionLayout { ... }
                with(internalSharedScope) {
                    FullScreenImageViewer(
                        imageModel = imageModel,
                        contentDescription = "Full screen view of ${prompt!!.title}",
                        onDismiss = { isImageViewerVisible = false },
                        animatedVisibilityScope = currentAnimatedVisibilityScope,
                        promptId = prompt!!.id // Pass ID to match key "image-${id}"
                    )
                }
            } else {
                // Main Detail Screen Content
                // This block uses the EXTERNAL navigation scope for entering the screen (list -> detail)
                // But passes the INTERNAL scope down for the detail -> fullscreen image transition.
                with(sharedTransitionScope) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            // Shared Bounds for Container Transform (List -> Detail)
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
                        if (prompt != null && prompt!!.previewImage.isNotBlank()) {
                            val backgroundImageModel =
                                File(context.filesDir, "images/${prompt!!.previewImage}")

                            Box(modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.3f)) {
                                Image(
                                    painter = rememberAsyncImagePainter(model = backgroundImageModel),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        // Shared Element for Header Image (List -> Detail Header)
                                        .sharedElement(
                                            sharedContentState = rememberSharedContentState(key = "image-${prompt!!.id}"),
                                            animatedVisibilityScope = animatedVisibilityScope,
                                            zIndexInOverlay = 0f
                                        ),
                                    contentScale = imageContentScale,
                                    alignment = imageAlignment
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        // Shared Bounds for Gradient (List -> Detail Gradient)
                                        .sharedBounds(
                                            sharedContentState = rememberSharedContentState(key = "gradient-${prompt!!.id}"),
                                            animatedVisibilityScope = animatedVisibilityScope,
                                            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillBounds),
                                            zIndexInOverlay = 1f
                                        )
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
                                            text = prompt?.title ?: "Prompt Detail",
                                            modifier = Modifier
                                                .basicMarquee()
                                                .sharedBounds(
                                                    sharedContentState = rememberSharedContentState(
                                                        key = "title-${promptId ?: ""}"
                                                    ),
                                                    animatedVisibilityScope = animatedVisibilityScope
                                                ),
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.5.sp
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Clip,
                                        )
                                    },
                                    navigationIcon = {
                                        FilledTonalIconButton(
                                            onClick = { navController.popBackStack() },
                                            shapes = IconButtonDefaults.shapes(),
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                contentColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            content = {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.ArrowBack,
                                                    contentDescription = "Back"
                                                )
                                            }
                                        )
                                    },
                                    modifier = Modifier.statusBarsPadding(),
                                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                                    actions = {
                                        if (prompt?.ingredientImage?.isNotBlank() == true) {
                                            IconButton(onClick = {
                                                showIngredientBottomSheet = true
                                            }) {
                                                Icon(
                                                    imageVector = Icons.Filled.Restaurant,
                                                    contentDescription = "Show ingredient image"
                                                )
                                            }
                                        }
                                        if (prompt?.previewImage?.isNotBlank() == true) {
                                            IconButton(onClick = {
                                                isContentImageVisible = !isContentImageVisible
                                            }) {
                                                Icon(
                                                    imageVector = if (isContentImageVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                    contentDescription = if (isContentImageVisible) "Hide content image" else "Show content image"
                                                )
                                            }
                                        }
                                    }
                                )
                            },
                            floatingActionButton = {
                                if (prompt != null) {
                                    val fabContainerColor = MaterialTheme.colorScheme.primaryContainer
                                    val fabContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    FloatingActionButtonMenu(
                                        expanded = fabMenuExpanded,
                                        button = {
                                            ToggleFloatingActionButton(
                                                checked = fabMenuExpanded,
                                                onCheckedChange = {
                                                    fabMenuExpanded = !fabMenuExpanded
                                                },
                                                containerColor = { fabContainerColor },
                                                modifier = Modifier.semantics {
                                                    stateDescription =
                                                        if (fabMenuExpanded) "Expanded" else "Collapsed"
                                                    contentDescription = "Toggle menu"
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (fabMenuExpanded) Icons.Filled.Close else Icons.Filled.Edit,
                                                    contentDescription = if (fabMenuExpanded) "Close menu" else "Open menu",
                                                    tint = fabContentColor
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
                                            onClick = { showDeleteDialog = true },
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
                                    if (promptId == null) Text("Error: Prompt ID not provided.")
                                    else Text("Prompt not found or is loading...")
                                }
                                return@Scaffold
                            }

                            val currentPrompt = prompt!!
                            val imageModel = remember(currentPrompt.previewImage, context) {
                                if (currentPrompt.previewImage.isNotBlank()) File(
                                    context.filesDir,
                                    "images/${currentPrompt.previewImage}"
                                ) else null
                            }

                            PromptDetailContent(
                                currentPrompt = currentPrompt,
                                imageModel = imageModel,
                                onImageClick = { isImageViewerVisible = true },
                                animatedVisibilityScope = currentAnimatedVisibilityScope,
                                isImageVisible = isContentImageVisible,
                                externalSharedScope = sharedTransitionScope, // Pass Nav Scope for text
                                internalSharedScope = internalSharedScope,   // PASS INTERNAL SCOPE for Image Viewer transition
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

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun PromptDetailContent(
    currentPrompt: Prompt,
    imageModel: File?,
    onImageClick: () -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope, // Internal Animated Content Scope
    isImageVisible: Boolean,
    externalSharedScope: SharedTransitionScope, // For Text transition (Nav)
    internalSharedScope: SharedTransitionScope, // For Image Viewer transition (Local)
    externalAnimatedScope: AnimatedVisibilityScope, // External Nav Animated Scope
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
            // FIX: Use the internalSharedScope here so it matches the scope of the FullScreenImageViewer
            with(internalSharedScope) {
                Image(
                    painter = rememberAsyncImagePainter(model = imageModel),
                    contentDescription = currentPrompt.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .sharedElement(
                            // Key matches "image-${id}" used in FullScreenImageViewer
                            sharedContentState = rememberSharedContentState(key = "image-${currentPrompt.id}"),
                            animatedVisibilityScope = animatedVisibilityScope // Uses the AnimatedContent scope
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
                            if (currentZoom != null && currentZoom <= 1f) {
                                isDragging = true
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
                            if (currentZoom != null && currentZoom <= 1f && isDragging) {
                                dragOffsetY += dragAmount.y * 0.3f
                            }
                        }
                    )
                }
                .sharedElement(
                    // Matches the key in PromptDetailContent: "image-${id}"
                    sharedContentState = rememberSharedContentState(key = "image-$promptId"),
                    animatedVisibilityScope = animatedVisibilityScope
                ),
            state = zoomableImageState,
            onLongClick = {
                val currentZoom = zoomableState.zoomFraction
                if (currentZoom != null && currentZoom <= 1f) onDismiss()
            }
        )
    }
}