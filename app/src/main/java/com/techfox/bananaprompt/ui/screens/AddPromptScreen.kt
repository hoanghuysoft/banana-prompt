package com.techfox.bananaprompt.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techfox.bananaprompt.ui.components.editor.PromptMediaPickerRow
import com.techfox.bananaprompt.ui.components.editor.PromptModelSelector
import com.techfox.bananaprompt.ui.components.editor.PromptTitleInput
import com.techfox.bananaprompt.ui.viewmodel.AddPromptViewModel
import dev.liquiddroid.compose.GlassButtonSize
import dev.liquiddroid.compose.LiquidButton
import dev.liquiddroid.compose.material3.AlertDialog
import dev.liquiddroid.compose.material3.IconButton
import dev.liquiddroid.compose.material3.OutlinedTextField
import dev.liquiddroid.compose.material3.TextButton
import dev.liquiddroid.liquid.ButtonStyle
import io.github.neoruaa.glasmio.core.IosPageHorizontalPadding
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody as GlassPageBody
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import sv.lib.squircleshape.SquircleShape
import java.io.File

@Composable
fun AddPromptScreen(
    promptId: String?,
    scrollState: ScrollState,
    scrollEdgeProgress: State<Float>,
    contentPadding: PaddingValues,
    dialogsBackdrop: Backdrop,
    onRegisterBackHandler: ((() -> Unit)?) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: AddPromptViewModel = viewModel(key = "editor-${promptId ?: "new"}"),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = LocalGlassColors.current
    var showDiscardDialog by remember { mutableStateOf(false) }

    LaunchedEffect(promptId) {
        scrollState.scrollTo(0)
        viewModel.initialize(promptId)
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val handleBackNavigation: () -> Unit = {
        if (uiState.hasUnsavedChanges && !uiState.isSaving) {
            showDiscardDialog = true
        } else if (!uiState.isSaving) {
            onNavigateBack()
        }
    }

    DisposableEffect(handleBackNavigation) {
        onRegisterBackHandler(handleBackNavigation)
        onDispose { onRegisterBackHandler(null) }
    }

    BackHandler(enabled = uiState.hasUnsavedChanges || uiState.isSaving) {
        handleBackNavigation()
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved edits. Are you sure you want to leave?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onNavigateBack()
                    }
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep editing")
                }
            },
        )
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? -> viewModel.setSelectedImageUri(uri) },
    )

    val ingredientImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? -> viewModel.setSelectedIngredientImageUri(uri) },
    )

    val avatarModel = remember(uiState.currentImageModel, context) {
        when (val m = uiState.currentImageModel) {
            is Uri -> m
            is String -> File(context.filesDir, "images/$m")
            else -> null
        }
    }

    val ingredientModel = remember(uiState.currentIngredientImageModel, context) {
        when (val m = uiState.currentIngredientImageModel) {
            is Uri -> m
            is String -> File(context.filesDir, "images/$m")
            else -> null
        }
    }

    val wordCount = remember(uiState.promptText) {
        if (uiState.promptText.isBlank()) 0
        else uiState.promptText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    val isValidJson = remember(uiState.promptText) {
        val trimmed = uiState.promptText.trim()
        !(!trimmed.startsWith("{") && !trimmed.startsWith("[")) && runCatching {
            Json.decodeFromString<JsonElement>(trimmed)
        }.isSuccess
    }

    val isFormReady = !uiState.isLoading && (!uiState.isEditMode || uiState.originalPrompt != null)
    val pagePadding = PaddingValues(
        start = IosPageHorizontalPadding,
        end = IosPageHorizontalPadding,
        top = contentPadding.calculateTopPadding() + 8.dp,
        bottom = 96.dp,
    )

    CompositionLocalProvider(LocalBlurBackdrop provides dialogsBackdrop) {
        Box(Modifier.fillMaxSize().background(colors.groupedBackground)) {
            GlassPageBody(
                contentPadding = pagePadding,
                scrollBarState = scrollState,
                topBarBlurProgress = { scrollEdgeProgress.value },
            ) { body ->
                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(body),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = colors.accent)
                            Spacer(Modifier.height(8.dp))
                            Text("Loading prompt details...", color = colors.secondaryContent)
                        }
                    }
                } else if (uiState.isEditMode && uiState.originalPrompt == null) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(body),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Could not load prompt for editing.",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.secondaryContent,
                        )
                    }
                } else {
                    val promptCardShape = remember { SquircleShape(24.dp) }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(body)
                            .imePadding(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        PromptMediaPickerRow(
                            previewImageModel = avatarModel,
                            ingredientImageModel = ingredientModel,
                            onPickPreview = {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onClearPreview = { viewModel.clearAvatar() },
                            onPickIngredient = {
                                ingredientImagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onClearIngredient = { viewModel.clearIngredientImage() },
                        )

                        PromptModelSelector(
                            selectedModel = uiState.selectedModel,
                            onModelSelected = { viewModel.setModel(it) },
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = promptCardShape,
                            color = colors.elevatedBackground,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column {
                                        Text(
                                            text = "Prompt",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.secondaryContent,
                                        )
                                        Text(
                                            text = "$wordCount ${if (wordCount == 1) "word" else "words"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.secondaryContent.copy(alpha = 0.7f),
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        AnimatedVisibility(
                                            visible = isValidJson,
                                            enter = fadeIn(),
                                            exit = fadeOut(),
                                        ) {
                                            LiquidButton(
                                                onClick = { viewModel.formatJsonPrompt() },
                                                size = GlassButtonSize.Small,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Code,
                                                    contentDescription = "Format JSON",
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("Format", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }

                                        LiquidButton(
                                            onClick = {
                                                val clipboard =
                                                    context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                val clipText = clipboard.primaryClip
                                                    ?.takeIf { it.itemCount > 0 }
                                                    ?.getItemAt(0)
                                                    ?.coerceToText(context)
                                                    ?.toString()
                                                    ?.trim()
                                                if (!clipText.isNullOrBlank()) {
                                                    viewModel.setPromptText(clipText)
                                                } else {
                                                    Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            size = GlassButtonSize.Small,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentPaste,
                                                contentDescription = "Paste prompt from clipboard",
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Paste", style = MaterialTheme.typography.labelMedium)
                                        }

                                        if (uiState.promptText.isNotBlank()) {
                                            IconButton(
                                                onClick = { viewModel.setPromptText("") },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Clear prompt",
                                                    modifier = Modifier.size(18.dp),
                                                    tint = colors.secondaryContent,
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = uiState.promptText,
                                    onValueChange = { viewModel.setPromptText(it) },
                                    placeholder = { Text("Paste or write your AI prompt here...") },
                                    minLines = 5,
                                    maxLines = 12,
                                    modifier = Modifier.fillMaxWidth(),
                                    isError = uiState.promptTextTouched && uiState.promptText.isBlank(),
                                )

                                if (uiState.promptTextTouched && uiState.promptText.isBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Prompt cannot be empty",
                                        color = colors.destructive,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }

                        PromptTitleInput(
                            title = uiState.title,
                            onTitleChange = { viewModel.setTitle(it) },
                            onGenerateTitle = { viewModel.generateTitle() },
                            isGeneratingTitle = uiState.isGeneratingTitle,
                            generateEnabled = uiState.promptText.isNotBlank(),
                            isError = uiState.titleTouched && uiState.title.isBlank() && uiState.promptText.isNotBlank(),
                        )

                        Spacer(Modifier.height(16.dp))
                    }
                }
            }

            if (isFormReady) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    LiquidButton(
                        onClick = { viewModel.savePrompt { onNavigateBack() } },
                        style = ButtonStyle.Prominent,
                        size = GlassButtonSize.Large,
                        enabled = uiState.isSaveEnabled,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Saving...", color = Color.White)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (uiState.isEditMode) "Save Changes" else "Save Prompt",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}
