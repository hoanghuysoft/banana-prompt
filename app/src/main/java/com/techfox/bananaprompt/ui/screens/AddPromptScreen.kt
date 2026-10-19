package com.techfox.bananaprompt.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
<<<<<<< HEAD
=======
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
>>>>>>> f088bf444a4c0b4d70646e530c09d2fb6388f199
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.navigation.NavController
import com.techfox.bananaprompt.ui.components.editor.PromptImagePickerSection
import com.techfox.bananaprompt.ui.components.editor.PromptModelDropdown
import com.techfox.bananaprompt.ui.components.editor.PromptTitleInput
import com.techfox.bananaprompt.ui.theme.GoogleSansFlex
import com.techfox.bananaprompt.ui.viewmodel.AddPromptViewModel
import java.io.File

@OptIn(ExperimentalTextApi::class, ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddPromptScreen(
    modifier: Modifier = Modifier,
    navController: NavController,
<<<<<<< HEAD
    promptId: String? = null,
    viewModel: AddPromptViewModel = viewModel()
=======
    modifier: Modifier = Modifier,
    promptId: String? = null
>>>>>>> f088bf444a4c0b4d70646e530c09d2fb6388f199
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(promptId) {
        viewModel.initialize(promptId)
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri: Uri? -> viewModel.setSelectedImageUri(uri) }
    )

    val ingredientImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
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

    Scaffold(
        topBar = {
            MaterialTheme(typography = appBarTypography) {
                LargeTopAppBar(
                    title = {
                        Text(
                            text = if (uiState.isEditMode) "Edit Banana" else "Add New Banana",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp)) {
                            FilledTonalIconButton(
                                onClick = { navController.popBackStack() },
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
                    Text("Loading banana details...")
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
                    "Could not load banana for editing.",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        } else {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                PromptTitleInput(
                    title = uiState.title,
                    onTitleChange = { viewModel.setTitle(it) },
                    onGenerateTitle = { viewModel.generateTitle() },
                    isGeneratingTitle = uiState.isGeneratingTitle,
                    generateEnabled = uiState.promptText.isNotBlank(),
                    isError = uiState.titleTouched && uiState.title.isBlank() && uiState.promptText.isNotBlank()
                )
                Spacer(modifier = Modifier.height(16.dp))

                PromptModelDropdown(
                    selectedModel = uiState.selectedModel,
                    onModelSelected = { viewModel.setModel(it) }
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = uiState.promptText,
                    onValueChange = { viewModel.setPromptText(it) },
                    label = { Text("Banana") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    maxLines = 5,
                    isError = uiState.promptTextTouched && uiState.promptText.isBlank()
                )
                if (uiState.promptTextTouched && uiState.promptText.isBlank()) {
                    Text(
                        "Banana cannot be empty",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                PromptImagePickerSection(
                    imageModel = avatarModel,
                    isEditMode = uiState.isEditMode,
                    placeholderText = "No avatar selected.",
                    selectButtonText = "Select avatar",
                    changeButtonText = if (uiState.isEditMode) "Change Avatar" else "Change avatar",
                    clearButtonText = if (uiState.isEditMode) "Clear Avatar" else "Clear selected avatar",
                    onPickImage = { imagePickerLauncher.launch("image/*") },
                    onClearImage = { viewModel.clearAvatar() }
                )
                Spacer(modifier = Modifier.height(24.dp))

                PromptImagePickerSection(
                    title = "Ingredient image",
                    imageModel = ingredientModel,
                    isEditMode = uiState.isEditMode,
                    placeholderText = "No ingredient image selected.",
                    selectButtonText = if (uiState.isEditMode) "Select Ingredient" else "Select ingredient",
                    changeButtonText = if (uiState.isEditMode) "Change Ingredient" else "Change ingredient",
                    clearButtonText = if (uiState.isEditMode) "Clear Ingredient" else "Clear ingredient",
                    onPickImage = { ingredientImagePickerLauncher.launch("image/*") },
                    onClearImage = { viewModel.clearIngredientImage() }
                )
                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        viewModel.savePrompt {
                            navController.popBackStack()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    enabled = uiState.isSaveEnabled
                ) {
                    Text("Save Banana")
                }
            }
        }
    }
}
