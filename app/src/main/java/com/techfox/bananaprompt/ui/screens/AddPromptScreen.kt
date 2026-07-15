package com.techfox.bananaprompt.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil3.compose.rememberAsyncImagePainter
import com.google.genai.Client
import com.google.genai.types.GenerateContentResponse
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptModel
import com.techfox.bananaprompt.data.PromptRepository
import com.techfox.bananaprompt.ui.theme.GoogleSansFlex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.time.LocalDateTime
import java.util.UUID

private const val PREFS_NAME = "BananaPromptPrefs"
private const val KEY_GEMINI_API_KEY = "gemini_api_key"
private const val KEY_GEMINI_MODEL_NAME = "gemini_model_name"

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class, ExperimentalTextApi::class)
@ExperimentalMaterial3ExpressiveApi
@Composable
fun AddPromptScreen(
    navController: NavController,
    modifier: Modifier = Modifier,
    promptId: String? = null
) {
    val isEditMode = promptId != null
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sharedPreferences = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    var originalPrompt by remember { mutableStateOf<Prompt?>(null) }
    var title by remember { mutableStateOf("") }
    var selectedModel by remember { mutableStateOf(PromptModel.GEMINI) }
    var modelDropdownExpanded by remember { mutableStateOf(false) }
    var promptText by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var initialLocalImageFilename by remember { mutableStateOf<String?>(null) }
    var imageWasCleared by remember { mutableStateOf(false) }
    var selectedIngredientImageUri by remember { mutableStateOf<Uri?>(null) }
    var initialLocalIngredientImageFilename by remember { mutableStateOf<String?>(null) }
    var ingredientImageWasCleared by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(isEditMode) }
    var isGeneratingTitle by remember { mutableStateOf(false) }
    var promptTextTouched by remember { mutableStateOf(false) }
    var titleTouched by remember { mutableStateOf(false) }

    LaunchedEffect(promptId) {
        if (promptId == null) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        val loaded = PromptRepository.loadPrompts(context).find { it.id == promptId }
        if (loaded != null) {
            originalPrompt = loaded
            title = loaded.title
            selectedModel = loaded.model
            promptText = loaded.promptText
            if (loaded.previewImage.isNotBlank()) initialLocalImageFilename = loaded.previewImage
            if (loaded.ingredientImage.isNotBlank()) initialLocalIngredientImageFilename = loaded.ingredientImage
        } else {
            Toast.makeText(context, "Error: Banana not found.", Toast.LENGTH_LONG).show()
            navController.popBackStack()
        }
        isLoading = false
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                selectedImageUri = uri
                if (isEditMode) imageWasCleared = false
            }
        }
    )
    val ingredientImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                selectedIngredientImageUri = uri
                if (isEditMode) ingredientImageWasCleared = false
            }
        }
    )

    val currentImageModel by remember(selectedImageUri, initialLocalImageFilename, imageWasCleared, isEditMode, context) {
        derivedStateOf {
            if (!isEditMode) return@derivedStateOf selectedImageUri
            when {
                selectedImageUri != null -> selectedImageUri
                !imageWasCleared && initialLocalImageFilename != null ->
                    File(context.filesDir, "images/$initialLocalImageFilename")
                else -> null
            }
        }
    }
    val currentIngredientImageModel by remember(
        selectedIngredientImageUri,
        initialLocalIngredientImageFilename,
        ingredientImageWasCleared,
        isEditMode,
        context
    ) {
        derivedStateOf {
            if (!isEditMode) return@derivedStateOf selectedIngredientImageUri
            when {
                selectedIngredientImageUri != null -> selectedIngredientImageUri
                !ingredientImageWasCleared && initialLocalIngredientImageFilename != null ->
                    File(context.filesDir, "images/$initialLocalIngredientImageFilename")
                else -> null
            }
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
                            text = if (isEditMode) "Edit Banana" else "Add New Banana",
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
        if (isLoading) {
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
        } else if (isEditMode && originalPrompt == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Could not load banana for editing.", style = MaterialTheme.typography.titleMedium)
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { titleTouched = true; title = it },
                        label = { Text("Name") },
                        modifier = Modifier.weight(1f),
                        isError = titleTouched && title.isBlank() && promptText.isNotBlank()
                    )
                    FilledTonalIconButton(
                        onClick = {
                            scope.launch {
                                isGeneratingTitle = true
                                val apiKey = sharedPreferences.getString(KEY_GEMINI_API_KEY, "") ?: ""
                                val modelName = sharedPreferences.getString(KEY_GEMINI_MODEL_NAME, "gemini-1.5-flash") ?: "gemini-1.5-flash"
                                if (apiKey.isBlank()) {
                                    Toast.makeText(context, "Gemini API Key not set in Settings.", Toast.LENGTH_LONG).show()
                                    isGeneratingTitle = false
                                    return@launch
                                }
                                if (promptText.isBlank()) {
                                    Toast.makeText(context, "Enter your banana first to generate a name.", Toast.LENGTH_LONG).show()
                                    isGeneratingTitle = false
                                    return@launch
                                }
                                try {
                                    val client = Client.builder().apiKey(apiKey).build()
                                    val instruction = """
Act as an expert "Prompt Namer" for AI art. Your task is to distill the essence of the following detailed prompt into a concise and memorable title.
**Guidelines:** Length: 3 to 7 words. Capture the main subject, mood, and artistic style. Output ONLY the title itself. No introductions, explanations, quotes, or special characters.
**Prompt to title:** "$promptText"
"""
                                    val response: GenerateContentResponse = withContext(Dispatchers.IO) {
                                        client.models.generateContent(modelName, instruction, null)
                                    }
                                    val generatedText = response.text()
                                    if (!generatedText.isNullOrBlank()) {
                                        title = generatedText.trim()
                                        Toast.makeText(context, "Banana name generated!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Gemini couldn't generate a name. Try different banana.", Toast.LENGTH_LONG).show()
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Error generating name: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                } finally {
                                    isGeneratingTitle = false
                                }
                            }
                        },
                        enabled = promptText.isNotBlank() && !isGeneratingTitle,
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        content = {
                            if (isGeneratingTitle) {
                                CircularWavyProgressIndicator(modifier = Modifier.size(24.dp))
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = "Generate name with Gemini")
                            }
                        }
                    )
                }
                if (titleTouched && title.isBlank() && promptText.isNotBlank()) {
                    Text("Name cannot be empty if banana is present", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(16.dp))

                ExposedDropdownMenuBox(
                    expanded = modelDropdownExpanded,
                    onExpandedChange = { modelDropdownExpanded = !modelDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = if (selectedModel == PromptModel.CHATGPT) "CHATGPT" else "GEMINI",
                        onValueChange = { },
                        label = { Text("Model") },
                        readOnly = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelDropdownExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = modelDropdownExpanded,
                        onDismissRequest = { modelDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Gemini") },
                            onClick = {
                                selectedModel = PromptModel.GEMINI
                                modelDropdownExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("ChatGPT") },
                            onClick = {
                                selectedModel = PromptModel.CHATGPT
                                modelDropdownExpanded = false
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptTextTouched = true; promptText = it },
                    label = { Text("Banana") },
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    maxLines = 5,
                    isError = promptTextTouched && promptText.isBlank()
                )
                if (promptTextTouched && promptText.isBlank()) {
                    Text("Banana cannot be empty", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(16.dp))

                if (currentImageModel != null) {
                    Image(
                        painter = rememberAsyncImagePainter(model = currentImageModel),
                        contentDescription = if (isEditMode) "Avatar Preview" else "Selected avatar for banana",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .padding(vertical = 8.dp)
                            .clip(MaterialTheme.shapes.medium),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text("No avatar selected.", modifier = Modifier.padding(vertical = 8.dp), textAlign = TextAlign.Center)
                }
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isEditMode) {
                        OutlinedButton(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (currentImageModel != null) "Change Avatar" else "Select Avatar")
                        }
                        OutlinedButton(
                            onClick = {
                                selectedImageUri = null
                                imageWasCleared = true
                            },
                            modifier = Modifier.weight(1f),
                            enabled = currentImageModel != null
                        ) {
                            Text("Clear Avatar")
                        }
                    } else {
                        if (selectedImageUri != null) {
                            FilledTonalButton(onClick = { selectedImageUri = null }, modifier = Modifier.weight(1f)) {
                                Text("Clear selected avatar")
                            }
                        }
                        FilledTonalButton(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (selectedImageUri == null) "Select avatar" else "Change avatar")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Ingredient image",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (currentIngredientImageModel != null) {
                    Image(
                        painter = rememberAsyncImagePainter(model = currentIngredientImageModel),
                        contentDescription = "Ingredient image preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .padding(vertical = 8.dp)
                            .clip(MaterialTheme.shapes.medium),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text("No ingredient image selected.", modifier = Modifier.padding(vertical = 8.dp), textAlign = TextAlign.Center)
                }
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isEditMode) {
                        OutlinedButton(
                            onClick = { ingredientImagePickerLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (currentIngredientImageModel != null) "Change Ingredient" else "Select Ingredient")
                        }
                        OutlinedButton(
                            onClick = {
                                selectedIngredientImageUri = null
                                ingredientImageWasCleared = true
                            },
                            modifier = Modifier.weight(1f),
                            enabled = currentIngredientImageModel != null
                        ) {
                            Text("Clear Ingredient")
                        }
                    } else {
                        if (selectedIngredientImageUri != null) {
                            FilledTonalButton(
                                onClick = { selectedIngredientImageUri = null },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Clear ingredient")
                            }
                        }
                        FilledTonalButton(
                            onClick = { ingredientImagePickerLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (selectedIngredientImageUri == null) "Select ingredient" else "Change ingredient")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))

                val saveEnabled = title.isNotBlank() && promptText.isNotBlank() && (!isEditMode || originalPrompt != null)
                Button(
                    onClick = {
                        if (!saveEnabled) {
                            promptTextTouched = true
                            titleTouched = true
                            Toast.makeText(context, "Name and Banana cannot be empty.", Toast.LENGTH_LONG).show()
                            return@Button
                        }
                        if (isEditMode && originalPrompt != null) {
                            var finalImageIdentifier = initialLocalImageFilename ?: ""
                            var fileToDeleteOnSave: String? = null
                            var finalIngredientImageIdentifier = initialLocalIngredientImageFilename ?: ""
                            var ingredientFileToDeleteOnSave: String? = null
                            if (selectedImageUri != null) {
                                val newFileName = "${UUID.randomUUID()}.jpg"
                                try {
                                    val imagesDir = File(context.filesDir, "images")
                                    if (!imagesDir.exists()) imagesDir.mkdirs()
                                    val outputFile = File(imagesDir, newFileName)
                                    context.contentResolver.openInputStream(selectedImageUri!!)?.use { inputStream ->
                                        FileOutputStream(outputFile).use { outputStream ->
                                            val bitmap = BitmapFactory.decodeStream(inputStream)
                                            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
                                        }
                                    }
                                    finalImageIdentifier = newFileName
                                    if (initialLocalImageFilename != null && initialLocalImageFilename != newFileName) {
                                        fileToDeleteOnSave = initialLocalImageFilename
                                    }
                                } catch (e: IOException) {
                                    Toast.makeText(context, "Error saving new avatar: ${e.message}", Toast.LENGTH_LONG).show()
                                    return@Button
                                }
                            } else if (imageWasCleared) {
                                finalImageIdentifier = ""
                                if (initialLocalImageFilename != null) fileToDeleteOnSave = initialLocalImageFilename
                            } else {
                                finalImageIdentifier = initialLocalImageFilename ?: ""
                            }
                            if (selectedIngredientImageUri != null) {
                                val newIngredientFileName = "${UUID.randomUUID()}.jpg"
                                try {
                                    val imagesDir = File(context.filesDir, "images")
                                    if (!imagesDir.exists()) imagesDir.mkdirs()
                                    val outputFile = File(imagesDir, newIngredientFileName)
                                    context.contentResolver.openInputStream(selectedIngredientImageUri!!)?.use { inputStream ->
                                        FileOutputStream(outputFile).use { outputStream ->
                                            val bitmap = BitmapFactory.decodeStream(inputStream)
                                            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
                                        }
                                    }
                                    finalIngredientImageIdentifier = newIngredientFileName
                                    if (initialLocalIngredientImageFilename != null && initialLocalIngredientImageFilename != newIngredientFileName) {
                                        ingredientFileToDeleteOnSave = initialLocalIngredientImageFilename
                                    }
                                } catch (e: IOException) {
                                    Toast.makeText(context, "Error saving ingredient image: ${e.message}", Toast.LENGTH_LONG).show()
                                    return@Button
                                }
                            } else if (ingredientImageWasCleared) {
                                finalIngredientImageIdentifier = ""
                                if (initialLocalIngredientImageFilename != null) ingredientFileToDeleteOnSave = initialLocalIngredientImageFilename
                            } else {
                                finalIngredientImageIdentifier = initialLocalIngredientImageFilename ?: ""
                            }
                            fileToDeleteOnSave?.let {
                                if (it.isNotBlank()) {
                                    try { File(context.filesDir, "images/$it").delete() } catch (_: SecurityException) { }
                                }
                            }
                            ingredientFileToDeleteOnSave?.let {
                                if (it.isNotBlank()) {
                                    try { File(context.filesDir, "images/$it").delete() } catch (_: SecurityException) { }
                                }
                            }
                            val updated = originalPrompt!!.copy(
                                title = title,
                                model = selectedModel,
                                promptText = promptText,
                                previewImage = finalImageIdentifier,
                                ingredientImage = finalIngredientImageIdentifier,
                                backgroundAlignmentY = if (selectedImageUri != null || imageWasCleared) null else originalPrompt!!.backgroundAlignmentY
                            )
                            val list = PromptRepository.loadPrompts(context).toMutableList()
                            val index = list.indexOfFirst { it.id == updated.id }
                            if (index != -1) {
                                list[index] = updated
                                PromptRepository.savePrompts(context, list)
                                Toast.makeText(context, "Changes saved!", Toast.LENGTH_SHORT).show()
                                navController.popBackStack()
                            } else {
                                Toast.makeText(context, "Error: Could not find original banana to update.", Toast.LENGTH_LONG).show()
                            }
                        } else {
                            var finalPreviewImageIdentifier = ""
                            var finalIngredientImageIdentifier = ""
                            if (selectedImageUri != null) {
                                try {
                                    val imagesDir = File(context.filesDir, "images")
                                    if (!imagesDir.exists()) imagesDir.mkdirs()
                                    val uniqueFileName = "${UUID.randomUUID()}.jpg"
                                    val outputFile = File(imagesDir, uniqueFileName)
                                    context.contentResolver.openInputStream(selectedImageUri!!)?.use { inputStream ->
                                        FileOutputStream(outputFile).use { outputStream ->
                                            val bitmap = BitmapFactory.decodeStream(inputStream)
                                            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
                                        }
                                    }
                                    finalPreviewImageIdentifier = uniqueFileName
                                } catch (e: IOException) {
                                    Toast.makeText(context, "Error saving avatar: ${e.message}", Toast.LENGTH_LONG).show()
                                    return@Button
                                }
                            }
                            if (selectedIngredientImageUri != null) {
                                try {
                                    val imagesDir = File(context.filesDir, "images")
                                    if (!imagesDir.exists()) imagesDir.mkdirs()
                                    val uniqueFileName = "${UUID.randomUUID()}.jpg"
                                    val outputFile = File(imagesDir, uniqueFileName)
                                    context.contentResolver.openInputStream(selectedIngredientImageUri!!)?.use { inputStream ->
                                        FileOutputStream(outputFile).use { outputStream ->
                                            val bitmap = BitmapFactory.decodeStream(inputStream)
                                            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
                                        }
                                    }
                                    finalIngredientImageIdentifier = uniqueFileName
                                } catch (e: IOException) {
                                    Toast.makeText(context, "Error saving ingredient image: ${e.message}", Toast.LENGTH_LONG).show()
                                    return@Button
                                }
                            }
                            val newPrompt = Prompt(
                                id = UUID.randomUUID().toString(),
                                title = title,
                                model = selectedModel,
                                promptText = promptText,
                                previewImage = finalPreviewImageIdentifier,
                                ingredientImage = finalIngredientImageIdentifier,
                                createdDate = LocalDateTime.now().toString(),
                                copyCount = 0
                            )
                            val list = PromptRepository.loadPrompts(context).toMutableList()
                            list.add(newPrompt)
                            PromptRepository.savePrompts(context, list)
                            Toast.makeText(context, "Banana saved!", Toast.LENGTH_SHORT).show()
                            navController.popBackStack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    enabled = saveEnabled
                ) {
                    Text("Save Banana")
                }
            }
        }
    }
}
