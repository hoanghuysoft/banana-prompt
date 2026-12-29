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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techfox.bananaprompt.ui.components.editor.PromptMediaPickerRow
import com.techfox.bananaprompt.ui.components.editor.PromptModelSelector
import com.techfox.bananaprompt.ui.components.editor.PromptTitleInput
import com.techfox.bananaprompt.ui.theme.GoogleSansFlex
import com.techfox.bananaprompt.ui.viewmodel.AddPromptViewModel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import sv.lib.squircleshape.SquircleShape
import java.io.File

@OptIn(ExperimentalTextApi::class)
@Composable
fun AddPromptScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    promptId: String? = null,
    viewModel: AddPromptViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showDiscardDialog by remember { mutableStateOf(false) }

    LaunchedEffect(promptId) {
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
            }
        )
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? -> viewModel.setSelectedImageUri(uri) }
    )

    val ingredientImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? -> viewModel.setSelectedIngredientImageUri(uri) }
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
            Json.decodeFromString<JsonElement>(
                trimmed
            )
        }.isSuccess
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val appBarTypography = MaterialTheme.typography.copy(
        headlineMedium = MaterialTheme.typography.displaySmall.copy(
            fontFamily = GoogleSansFlex,
            fontWeight = FontWeight.Normal
        ),
        titleLarge = MaterialTheme.typography.titleLarge.copy(
            fontFamily = GoogleSansFlex,
            fontWeight = FontWeight.Normal
        )
    )
    val isFormReady = !uiState.isLoading && (!uiState.isEditMode || uiState.originalPrompt != null)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            MaterialTheme(typography = appBarTypography) {
                LargeTopAppBar(
                    title = {
                        Text(
                            text = if (uiState.isEditMode) "Edit Prompt" else "New Prompt",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp)) {
                            FilledTonalIconButton(
                                onClick = handleBackNavigation,
                                shapes = IconButtonDefaults.shapes(),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                content = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back"
                                    )
                                }
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.background,
                        navigationIconContentColor = Color.Unspecified,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        actionIconContentColor = Color.Unspecified
                    )
                )
            }
        },
        bottomBar = {
            if (isFormReady) {
                Surface(
                    color = Color.Transparent,
                    tonalElevation = 0.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.savePrompt {
                                    onNavigateBack()
                                }
                            },
                            shape = ButtonDefaults.shape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            enabled = uiState.isSaveEnabled
                        ) {
                            if (uiState.isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Saving...")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (uiState.isEditMode) "Save Changes" else "Save Prompt")
                            }
                        }
                    }
                }
            }
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Loading prompt details...")
                }
            }
        } else if (uiState.isEditMode && uiState.originalPrompt == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Could not load prompt for editing.",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        } else {
            val promptCardShape = remember { SquircleShape(24.dp) }
            val promptFieldShape = remember { SquircleShape(16.dp) }

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))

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
                    onClearIngredient = { viewModel.clearIngredientImage() }
                )

                PromptModelSelector(
                    selectedModel = uiState.selectedModel,
                    onModelSelected = { viewModel.setModel(it) }
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = promptCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Prompt",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$wordCount ${if (wordCount == 1) "word" else "words"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AnimatedVisibility(
                                    visible = isValidJson,
                                    enter = fadeIn(),
                                    exit = fadeOut()
                                ) {
                                    FilledTonalButton(
                                        onClick = { viewModel.formatJsonPrompt() },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(
                                            horizontal = 10.dp,
                                            vertical = 6.dp
                                        ),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Code,
                                            contentDescription = "Format JSON",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Format",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }

                                FilledTonalButton(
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
                                            Toast.makeText(
                                                context,
                                                "Clipboard is empty",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(
                                        horizontal = 10.dp,
                                        vertical = 6.dp
                                    ),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentPaste,
                                        contentDescription = "Paste prompt from clipboard",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Paste",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }

                                if (uiState.promptText.isNotBlank()) {
                                    IconButton(
                                        onClick = { viewModel.setPromptText("") },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear prompt",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = uiState.promptText,
                            onValueChange = { viewModel.setPromptText(it) },
                            placeholder = { Text("Paste or write your AI prompt here...") },
                            minLines = 5,
                            maxLines = 12,
                            shape = promptFieldShape,
                            modifier = Modifier.fillMaxWidth(),
                            isError = uiState.promptTextTouched && uiState.promptText.isBlank()
                        )

                        if (uiState.promptTextTouched && uiState.promptText.isBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Prompt cannot be empty",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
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
                    isError = uiState.titleTouched && uiState.title.isBlank() && uiState.promptText.isNotBlank()
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
