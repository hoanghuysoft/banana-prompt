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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.techfox.bananaprompt.ui.theme.GoogleSansFlex
import coil3.compose.rememberAsyncImagePainter
import com.google.genai.Client
import com.google.genai.types.GenerateContentResponse
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.time.LocalDateTime
import java.util.UUID

// import kotlinx.coroutines.delay // No longer needed for simulation

// Preferences Constants (ideally in a shared file)
private const val PREFS_NAME = "BananaPromptPrefs"
private const val KEY_GEMINI_API_KEY = "gemini_api_key"
private const val KEY_GEMINI_MODEL_NAME = "gemini_model_name"

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class,
    ExperimentalTextApi::class
)
@ExperimentalMaterial3ExpressiveApi
@Composable
fun AddPromptScreen(navController: NavController, modifier: Modifier = Modifier) {
    var title by remember { mutableStateOf("") }
    var promptText by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isGeneratingTitle by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sharedPreferences =
        remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri: Uri? -> selectedImageUri = uri }
    )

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
                            text = "Add New Banana",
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
                onValueChange = { title = it },
                label = { Text("Name") },
                modifier = Modifier.weight(1f),
                isError = title.isBlank() && promptText.isNotBlank() // Show error if title is blank but prompt has text
            )
            FilledTonalIconButton(
                onClick = {
                    scope.launch {
                        isGeneratingTitle = true
                        val apiKey = sharedPreferences.getString(KEY_GEMINI_API_KEY, "") ?: ""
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
                            val response: GenerateContentResponse = withContext(Dispatchers.IO) {
                                client.models.generateContent(modelName, instruction, null)
                            }

                            val generatedText = response.text()

                            if (!generatedText.isNullOrBlank()) {
                                title = generatedText.trim()
                                Toast.makeText(context, "Banana name generated!", Toast.LENGTH_SHORT)
                                    .show()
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
                                "Error generating name for this banana: ${e.localizedMessage}",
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
                        CircularWavyProgressIndicator(
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = "Generate name with Gemini")
                    }
                }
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
            isError = promptText.isBlank()
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (selectedImageUri != null) {
            Image(
                painter = rememberAsyncImagePainter(selectedImageUri),
                contentDescription = "Selected avatar for banana",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(vertical = 8.dp)
                    .clip(MaterialTheme.shapes.medium),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(8.dp))
        } else {
            Text(
                "No avatar selected.",
                modifier = Modifier.padding(vertical = 8.dp),
                textAlign = TextAlign.Center
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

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
            if (selectedImageUri != null) {
                clickableItem(
                    onClick = { selectedImageUri = null },
                    label = "Clear selected avatar"
                )
            }
            clickableItem(
                onClick = { imagePickerLauncher.launch("image/*") },
                label = if (selectedImageUri == null) "Select avatar" else "Change avatar"
            )
        }
        Spacer(modifier = Modifier.height(24.dp))

        FilledTonalButton(
            onClick = {
                if (title.isBlank() || promptText.isBlank()) {
                    Toast.makeText(
                        context,
                        "Name and Banana cannot be empty",
                        Toast.LENGTH_LONG
                    ).show()
                    return@FilledTonalButton
                }
                var finalPreviewImageIdentifier = ""
                if (selectedImageUri != null) {
                    try {
                        val imagesDir = File(context.filesDir, "images")
                        if (!imagesDir.exists()) {
                            imagesDir.mkdirs()
                        }
                        val uniqueFileName = "${UUID.randomUUID()}.jpg"
                        val outputFile = File(imagesDir, uniqueFileName)
                        context.contentResolver.openInputStream(selectedImageUri!!)
                            ?.use { inputStream ->
                                FileOutputStream(outputFile).use { outputStream ->
                                    val bitmap = BitmapFactory.decodeStream(inputStream)
                                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
                                    finalPreviewImageIdentifier = uniqueFileName
                                }
                            }
                    } catch (e: IOException) {
                        e.printStackTrace()
                        Toast.makeText(
                            context,
                            "Error saving avatar: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                        return@FilledTonalButton
                    }
                }
                val newPrompt = Prompt(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    promptText = promptText,
                    previewImage = finalPreviewImageIdentifier,
                    createdDate = LocalDateTime.now().toString(),
                    copyCount = 0
                )
                val currentPrompts = PromptRepository.loadPrompts(context).toMutableList()
                currentPrompts.add(newPrompt)
                PromptRepository.savePrompts(context, currentPrompts)
                Toast.makeText(context, "Banana saved!", Toast.LENGTH_SHORT).show()
                navController.popBackStack()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Save Banana")
        }
        }
    }
}
