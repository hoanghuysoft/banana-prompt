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
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.navigation.NavController
import com.google.genai.Client
import com.google.genai.types.GenerateContentResponse
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptRepository
import com.techfox.bananaprompt.ui.theme.GoogleSansFlex
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

import coil3.compose.rememberAsyncImagePainter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Preferences Constants (ideally in a shared file)
private const val PREFS_NAME = "BananaPromptPrefs"
private const val KEY_GEMINI_API_KEY = "gemini_api_key"
private const val KEY_GEMINI_MODEL_NAME = "gemini_model_name"

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class,
    ExperimentalTextApi::class
)
@ExperimentalMaterial3ExpressiveApi
@Composable
fun EditPromptScreen(
    navController: NavController,
    promptId: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var originalPrompt by remember { mutableStateOf<Prompt?>(null) }
    var title by remember { mutableStateOf("") }
    var promptText by remember { mutableStateOf("") }

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var initialLocalImageFilename by remember { mutableStateOf<String?>(null) }
    var imageWasCleared by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(true) }
    var isGeneratingTitle by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val sharedPreferences =
        remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    LaunchedEffect(promptId) {
        isLoading = true
        val loadedPrompt = PromptRepository.loadPrompts(context).find { it.id == promptId }
        if (loadedPrompt != null) {
            originalPrompt = loadedPrompt
            title = loadedPrompt.title
            promptText = loadedPrompt.promptText
            if (loadedPrompt.previewImage.isNotBlank()) {
                initialLocalImageFilename = loadedPrompt.previewImage
            }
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
                imageWasCleared = false // Picking new image overrides clear
            }
        }
    )

    val currentImageModel by remember(
        selectedImageUri,
        initialLocalImageFilename,
        imageWasCleared,
        context
    ) {
        derivedStateOf {
            when {
                selectedImageUri != null -> selectedImageUri // New image selected
                !imageWasCleared && initialLocalImageFilename != null -> File(
                    context.filesDir,
                    "images/$initialLocalImageFilename"
                ) // Original image and not cleared
                else -> null // No image or image was cleared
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
                            "Edit Banana",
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
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back"
                                    )
                                }
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.largeTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { innerPadding ->
        if (isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(8.dp))
                Text("Loading banana details...")
            }
        } else if (originalPrompt == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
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
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Name") },
                        modifier = Modifier.weight(1f),
                        isError = title.isBlank() && !isLoading && promptText.isNotBlank()
                    )
                    FilledTonalIconButton(
                        onClick = {
                            scope.launch {
                                isGeneratingTitle = true
                                val apiKey =
                                    sharedPreferences.getString(KEY_GEMINI_API_KEY, "") ?: ""
                                val modelName = sharedPreferences.getString(
                                    KEY_GEMINI_MODEL_NAME,
                                    "gemini-1.5-flash"
                                ) ?: "gemini-1.5-flash"

                                if (apiKey.isBlank()) {
                                    Toast.makeText(
                                        context,
                                        "Gemini API Key not set in Settings.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    isGeneratingTitle = false
                                    return@launch
                                }
                                if (promptText.isBlank()) {
                                    Toast.makeText(
                                        context,
                                        "Enter your banana first to generate a name.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    isGeneratingTitle = false
                                    return@launch
                                }

                                try {
                                    val client = Client.builder().apiKey(apiKey).build()
                                    val instruction = """
    Act as an expert "Prompt Namer" for AI art. Your task is to distill the essence of the following detailed prompt into a concise and memorable title.

    **Guidelines:**
    - Length: 3 to 7 words.
    - Capture the main subject, mood, and artistic style.
    - Output ONLY the title itself. No introductions, explanations, quotes, or special characters.

    **Prompt to title:**
    "$promptText"
    """
                                    val response: GenerateContentResponse =
                                        withContext(Dispatchers.IO) {
                                            client.models.generateContent(
                                                modelName,
                                                instruction,
                                                null
                                            )
                                        }

                                    val generatedText = response.text()

                                    if (!generatedText.isNullOrBlank()) {
                                        title = generatedText.trim()
                                        Toast.makeText(
                                            context,
                                            "Name generated!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Gemini couldn't generate a name. Try different banana.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        context,
                                        "Error generating a name: ${e.localizedMessage}",
                                        Toast.LENGTH_LONG
                                    ).show()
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
                                Icon(
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = "Generate name with Gemini"
                                )
                            }
                        }
                    )
                }
                if (title.isBlank() && !isLoading && promptText.isNotBlank()) { // Error message for title
                    Text(
                        "Name cannot be empty if banana is present",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    label = { Text("Banana") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    maxLines = 5,
                    isError = promptText.isBlank() && !isLoading
                )
                if (promptText.isBlank() && !isLoading) {
                    Text(
                        "Banana cannot be empty",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                // Image Preview
                if (currentImageModel != null) {
                    Image(
                        painter = rememberAsyncImagePainter(model = currentImageModel),
                        contentDescription = "Avatar Preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .padding(vertical = 8.dp)
                            .clip(MaterialTheme.shapes.medium),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text("No avatar selected.", modifier = Modifier.padding(vertical = 8.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))

                ButtonGroup(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    overflowIndicator = { state ->
                        IconButton(onClick = { state.show() }) {
                            Icon(
                                Icons.Filled.MoreHoriz,
                                contentDescription = "More options"
                            )
                        }
                    }
                ) {
                    clickableItem(
                        onClick = { imagePickerLauncher.launch("image/*") },
                        label = if (currentImageModel != null) "Change Avatar" else "Select Avatar"
                    )
                    clickableItem(
                        onClick = {
                            selectedImageUri = null
                            imageWasCleared = true
                        },
                        label = "Clear Avatar",
                        enabled = currentImageModel != null
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (title.isBlank() || promptText.isBlank()) {
                            Toast.makeText(
                                context,
                                "Name and Banana cannot be empty.",
                                Toast.LENGTH_LONG
                            ).show()
                            return@Button
                        }

                        var finalImageIdentifier = initialLocalImageFilename ?: ""
                        var fileToDeleteOnSave: String? = null

                        if (selectedImageUri != null) { // New image selected
                            val newFileName = "${UUID.randomUUID()}.jpg"
                            try {
                                val imagesDir = File(context.filesDir, "images")
                                if (!imagesDir.exists()) imagesDir.mkdirs()
                                val outputFile = File(imagesDir, newFileName)
                                context.contentResolver.openInputStream(selectedImageUri!!)
                                    ?.use { inputStream ->
                                        FileOutputStream(outputFile).use { outputStream ->
                                            val bitmap = BitmapFactory.decodeStream(inputStream)
                                            bitmap.compress(
                                                Bitmap.CompressFormat.JPEG,
                                                85,
                                                outputStream
                                            )
                                            finalImageIdentifier = newFileName
                                            if (initialLocalImageFilename != null && initialLocalImageFilename != newFileName) {
                                                fileToDeleteOnSave = initialLocalImageFilename
                                            }
                                        }
                                    }
                            } catch (e: IOException) {
                                Toast.makeText(
                                    context,
                                    "Error saving new avatar: ${e.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                                return@Button
                            }
                        } else if (imageWasCleared) { // Image was explicitly cleared
                            finalImageIdentifier = ""
                            if (initialLocalImageFilename != null) {
                                fileToDeleteOnSave = initialLocalImageFilename
                            }
                        } else {
                            finalImageIdentifier = initialLocalImageFilename ?: ""
                        }

                        fileToDeleteOnSave?.let {
                            if (it.isNotBlank()) {
                                try {
                                    File(context.filesDir, "images/$it").delete()
                                } catch (e: SecurityException) {
                                    Toast.makeText(
                                        context,
                                        "Error deleting old avatar: $it",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }

                        originalPrompt?.let {
                            val updatedPrompt = it.copy(
                                title = title,
                                promptText = promptText,
                                previewImage = finalImageIdentifier,
                                backgroundAlignmentY = if (selectedImageUri != null || imageWasCleared) null else it.backgroundAlignmentY
                            )
                            val currentPrompts =
                                PromptRepository.loadPrompts(context).toMutableList()
                            val index =
                                currentPrompts.indexOfFirst { p -> p.id == updatedPrompt.id }
                            if (index != -1) {
                                currentPrompts[index] = updatedPrompt
                                PromptRepository.savePrompts(context, currentPrompts)
                                Toast.makeText(context, "Changes saved!", Toast.LENGTH_SHORT).show()
                                navController.popBackStack()
                            } else {
                                Toast.makeText(
                                    context,
                                    "Error: Could not find original banana to update.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    enabled = !isLoading && originalPrompt != null
                ) {
                    Text("Save Banana")
                }
            }
        }
    }
}
