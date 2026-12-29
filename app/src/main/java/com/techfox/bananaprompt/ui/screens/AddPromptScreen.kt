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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techfox.bananaprompt.ui.components.editor.PromptMediaPickerRow
import com.techfox.bananaprompt.ui.components.editor.PromptModelSelector
import com.techfox.bananaprompt.ui.components.editor.PromptReferencesSection
import com.techfox.bananaprompt.ui.components.editor.PromptTitleInput
import com.techfox.bananaprompt.ui.viewmodel.AddPromptViewModel
import dev.liquiddroid.compose.GlassAlertButton
import dev.liquiddroid.compose.GlassAlertRole
import dev.liquiddroid.compose.GlassButtonSize
import dev.liquiddroid.compose.LiquidAlert
import dev.liquiddroid.compose.LiquidButton
import dev.liquiddroid.compose.LiquidIconButton
import dev.liquiddroid.liquid.ButtonStyle
import io.github.neoruaa.glasmio.core.IosPageHorizontalPadding
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost as GlassBackdropHost
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody as GlassPageBody
import io.github.neoruaa.glasmio.ui.GlasmioActivityIndicator as GlassActivityIndicator
import io.github.neoruaa.glasmio.ui.GlasmioEditableText as GlassEditableText
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList as GlassGroupedList
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import java.io.File

data class EditorSaveAction(
    val enabled: Boolean,
    val isSaving: Boolean,
    val onSave: () -> Unit,
)

@Composable
fun AddPromptScreen(
    promptId: String?,
    scrollState: ScrollState,
    scrollEdgeProgress: State<Float>,
    contentPadding: PaddingValues,
    dialogsBackdrop: Backdrop,
    onRegisterBackHandler: ((() -> Unit)?) -> Unit,
    onRegisterSaveAction: (EditorSaveAction?) -> Unit = {},
    onNavigateBack: () -> Unit,
    viewModel: AddPromptViewModel = viewModel(key = "editor-${promptId ?: "new"}"),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val availableIngredients by viewModel.availableIngredients.collectAsStateWithLifecycle()
    val availableOutfits by viewModel.availableOutfits.collectAsStateWithLifecycle()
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

    val handleSave: () -> Unit = {
        viewModel.savePrompt { onNavigateBack() }
    }

    DisposableEffect(handleBackNavigation) {
        onRegisterBackHandler(handleBackNavigation)
        onDispose { onRegisterBackHandler(null) }
    }

    DisposableEffect(uiState.isSaveEnabled, uiState.isSaving, handleSave) {
        onRegisterSaveAction(
            EditorSaveAction(
                enabled = uiState.isSaveEnabled,
                isSaving = uiState.isSaving,
                onSave = handleSave,
            )
        )
        onDispose { onRegisterSaveAction(null) }
    }

    BackHandler(enabled = uiState.hasUnsavedChanges || uiState.isSaving) {
        handleBackNavigation()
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

    val pagePadding = PaddingValues(
        start = IosPageHorizontalPadding,
        end = IosPageHorizontalPadding,
        top = contentPadding.calculateTopPadding() + 8.dp,
        bottom = 24.dp,
    )

    GlassBackdropHost(
        sampledColor = colors.groupedBackground,
        modifier = Modifier.fillMaxSize(),
        overlayContent = {
            CompositionLocalProvider(LocalBlurBackdrop provides dialogsBackdrop) {
                LiquidAlert(
                    visible = showDiscardDialog,
                    onDismissRequest = { showDiscardDialog = false },
                    title = "Discard changes?",
                    message = "You have unsaved edits. Are you sure you want to leave?",
                    buttons = listOf(
                        GlassAlertButton("Keep editing", { showDiscardDialog = false }, GlassAlertRole.Cancel),
                        GlassAlertButton(
                            "Discard",
                            {
                                showDiscardDialog = false
                                onNavigateBack()
                            },
                            GlassAlertRole.Destructive,
                        ),
                    ),
                )

                Box(Modifier.fillMaxSize()) {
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
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            GlassActivityIndicator(size = 24.dp)
                            Text(
                                "Loading prompt details...",
                                style = IosTypography.subheadline,
                                color = colors.secondaryContent,
                            )
                        }
                    }
                } else if (uiState.isEditMode && uiState.originalPrompt == null) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(body),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Could not load prompt for editing.",
                            style = IosTypography.headline,
                            color = colors.secondaryContent,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                            .verticalScroll(scrollState)
                            .padding(body),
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

                        PromptReferencesSection(
                            availableIngredients = availableIngredients,
                            selectedIngredientIds = uiState.selectedIngredientIds,
                            onToggleIngredient = { viewModel.toggleIngredientSelection(it) },
                            onRemoveIngredient = { viewModel.removeIngredientSelection(it) },
                            availableOutfits = availableOutfits,
                            selectedOutfitIds = uiState.selectedOutfitIds,
                            onToggleOutfit = { viewModel.toggleOutfitSelection(it) },
                            onRemoveOutfit = { viewModel.removeOutfitSelection(it) },
                        )

                        PromptModelSelector(
                            selectedModel = uiState.selectedModel,
                            onModelSelected = { viewModel.setModel(it) },
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "PROMPT",
                                        style = IosTypography.footnote,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.secondaryContent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.semantics { heading() },
                                    )
                                    Text(
                                        text = "$wordCount ${if (wordCount == 1) "word" else "words"}",
                                        style = IosTypography.footnote,
                                        color = colors.tertiaryContent,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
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
                                            Text("Format")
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
                                        SfIcon("doc.on.doc", "Paste prompt from clipboard", size = 14.dp)
                                        Text("Paste")
                                    }

                                    if (uiState.promptText.isNotBlank()) {
                                        LiquidIconButton(
                                            onClick = { viewModel.setPromptText("") },
                                            size = 32.dp,
                                        ) {
                                            SfIcon("xmark", "Clear prompt", size = 14.dp)
                                        }
                                    }
                                }
                            }

                            GlassGroupedList {
                                var promptFieldValue by remember {
                                    mutableStateOf(
                                        TextFieldValue(
                                            text = uiState.promptText,
                                            selection = TextRange(uiState.promptText.length),
                                        )
                                    )
                                }
                                LaunchedEffect(uiState.promptText) {
                                    if (promptFieldValue.text != uiState.promptText) {
                                        val len = uiState.promptText.length
                                        promptFieldValue = TextFieldValue(
                                            text = uiState.promptText,
                                            selection = TextRange(len),
                                        )
                                    }
                                }
                                GlassEditableText(
                                    value = promptFieldValue,
                                    onValueChange = { next ->
                                        promptFieldValue = next
                                        if (next.text != uiState.promptText) {
                                            viewModel.setPromptText(next.text)
                                        }
                                    },
                                    singleLine = false,
                                    textStyle = IosTypography.body.copy(color = colors.content),
                                    cursorBrush = SolidColor(colors.accent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 140.dp, max = 300.dp)
                                        .padding(16.dp),
                                    decorationBox = { innerTextField ->
                                        Box(Modifier.fillMaxWidth()) {
                                            if (promptFieldValue.text.isEmpty()) {
                                                Text(
                                                    text = "Paste or write your AI prompt here...",
                                                    style = IosTypography.body,
                                                    color = colors.secondaryContent,
                                                )
                                            }
                                            innerTextField()
                                        }
                                    },
                                )
                            }

                            if (uiState.promptTextTouched && uiState.promptText.isBlank()) {
                                Text(
                                    text = "Prompt cannot be empty",
                                    color = colors.destructive,
                                    style = IosTypography.footnote,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                )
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

                        Spacer(Modifier.height(4.dp))

                        LiquidButton(
                            onClick = handleSave,
                            style = ButtonStyle.Prominent,
                            size = GlassButtonSize.Large,
                            enabled = uiState.isSaveEnabled,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (uiState.isSaving) {
                                GlassActivityIndicator(size = 18.dp, color = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text("Saving...", color = Color.White)
                            } else {
                                SfIcon("checkmark", null, tint = Color.White, size = 18.dp)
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
        },
    )
}
