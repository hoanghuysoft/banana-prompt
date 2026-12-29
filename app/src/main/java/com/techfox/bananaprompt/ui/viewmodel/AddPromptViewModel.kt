package com.techfox.bananaprompt.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.techfox.bananaprompt.data.Ingredient
import com.techfox.bananaprompt.data.IngredientRepository
import com.techfox.bananaprompt.data.Outfit
import com.techfox.bananaprompt.data.OutfitRepository
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptModel
import com.techfox.bananaprompt.data.PromptRepository
import com.techfox.bananaprompt.data.ai.AiProviderConfig
import com.techfox.bananaprompt.data.ai.DEFAULT_AI_BASE_URL
import com.techfox.bananaprompt.data.ai.DEFAULT_AI_MODEL_NAME
import com.techfox.bananaprompt.data.ai.OpenAiCompatibleClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.time.LocalDateTime
import java.util.UUID

data class AddPromptUiState(
    val isEditMode: Boolean = false,
    val originalPrompt: Prompt? = null,
    val title: String = "",
    val selectedModel: PromptModel = PromptModel.DEFAULT,
    val promptText: String = "",
    val selectedImageUri: Uri? = null,
    val initialLocalImageFilename: String? = null,
    val imageWasCleared: Boolean = false,
    val selectedIngredientImageUri: Uri? = null,
    val initialLocalIngredientImageFilename: String? = null,
    val ingredientImageWasCleared: Boolean = false,
    val selectedIngredientIds: List<String> = emptyList(),
    val selectedOutfitIds: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isGeneratingTitle: Boolean = false,
    val titleTouched: Boolean = false,
    val promptTextTouched: Boolean = false
) {
    val currentImageModel: Any?
        get() {
            if (!isEditMode) return selectedImageUri
            return when {
                selectedImageUri != null -> selectedImageUri
                !imageWasCleared && initialLocalImageFilename != null -> initialLocalImageFilename
                else -> null
            }
        }

    val currentIngredientImageModel: Any?
        get() {
            if (!isEditMode) return selectedIngredientImageUri
            return when {
                selectedIngredientImageUri != null -> selectedIngredientImageUri
                !ingredientImageWasCleared && initialLocalIngredientImageFilename != null -> initialLocalIngredientImageFilename
                else -> null
            }
        }

    val hasUnsavedChanges: Boolean
        get() = if (!isEditMode) {
            title.isNotBlank() ||
                promptText.isNotBlank() ||
                selectedImageUri != null ||
                selectedIngredientImageUri != null ||
                selectedIngredientIds.isNotEmpty() ||
                selectedOutfitIds.isNotEmpty() ||
                selectedModel != PromptModel.DEFAULT
        } else {
            val orig = originalPrompt
            if (orig == null) false
            else {
                title != orig.title ||
                    promptText != orig.promptText ||
                    selectedModel != orig.model ||
                    selectedImageUri != null ||
                    imageWasCleared ||
                    selectedIngredientImageUri != null ||
                    ingredientImageWasCleared ||
                    selectedIngredientIds != orig.ingredientIds ||
                    selectedOutfitIds != orig.outfitIds
            }
        }

    val isSaveEnabled: Boolean
        get() = !isSaving && title.isNotBlank() && promptText.isNotBlank() && (!isEditMode || originalPrompt != null)
}

class AddPromptViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AddPromptUiState())
    val uiState: StateFlow<AddPromptUiState> = _uiState.asStateFlow()

    val availableIngredients: StateFlow<List<Ingredient>> =
        IngredientRepository.observeIngredients(application)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                emptyList()
            )

    val availableOutfits: StateFlow<List<Outfit>> =
        OutfitRepository.observeOutfits(application)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                emptyList()
            )

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    private var initializedPromptId: String? = null

    fun initialize(promptId: String?) {
        if (initializedPromptId == promptId && _uiState.value.originalPrompt != null) return
        initializedPromptId = promptId

        if (promptId == null) {
            _uiState.update { it.copy(isEditMode = false, isLoading = false) }
            return
        }

        _uiState.update { it.copy(isEditMode = true, isLoading = true) }
        viewModelScope.launch {
            val context = getApplication<Application>()
            val loaded = PromptRepository.getPromptById(context, promptId)
            if (loaded != null) {
                _uiState.update {
                    it.copy(
                        isEditMode = true,
                        originalPrompt = loaded,
                        title = loaded.title,
                        selectedModel = loaded.model,
                        promptText = loaded.promptText,
                        initialLocalImageFilename = loaded.previewImage.takeIf { f -> f.isNotBlank() },
                        initialLocalIngredientImageFilename = loaded.ingredientImage.takeIf { f -> f.isNotBlank() },
                        selectedIngredientIds = loaded.ingredientIds,
                        selectedOutfitIds = loaded.outfitIds,
                        isLoading = false
                    )
                }
            } else {
                _uiState.update { it.copy(isLoading = false) }
                _toastEvent.emit("Error: Banana not found.")
            }
        }
    }

    fun setTitle(title: String) {
        _uiState.update { it.copy(title = title, titleTouched = true) }
    }

    fun setModel(model: PromptModel) {
        _uiState.update { it.copy(selectedModel = model) }
    }

    fun setPromptText(promptText: String) {
        _uiState.update { it.copy(promptText = promptText, promptTextTouched = true) }
    }

    fun setSelectedImageUri(uri: Uri?) {
        if (uri != null) {
            _uiState.update {
                it.copy(
                    selectedImageUri = uri,
                    imageWasCleared = if (it.isEditMode) false else it.imageWasCleared
                )
            }
        }
    }

    fun clearAvatar() {
        _uiState.update {
            it.copy(
                selectedImageUri = null,
                imageWasCleared = true
            )
        }
    }

    fun setSelectedIngredientImageUri(uri: Uri?) {
        if (uri != null) {
            _uiState.update {
                it.copy(
                    selectedIngredientImageUri = uri,
                    ingredientImageWasCleared = if (it.isEditMode) false else it.ingredientImageWasCleared
                )
            }
        }
    }

    fun clearIngredientImage() {
        _uiState.update {
            it.copy(
                selectedIngredientImageUri = null,
                ingredientImageWasCleared = true
            )
        }
    }

    fun toggleIngredientSelection(ingredientId: String) {
        _uiState.update { state ->
            val next = if (ingredientId in state.selectedIngredientIds) {
                state.selectedIngredientIds.filterNot { it == ingredientId }
            } else {
                state.selectedIngredientIds + ingredientId
            }
            state.copy(selectedIngredientIds = next)
        }
    }

    fun removeIngredientSelection(ingredientId: String) {
        _uiState.update { state ->
            state.copy(selectedIngredientIds = state.selectedIngredientIds.filterNot { it == ingredientId })
        }
    }

    fun toggleOutfitSelection(outfitId: String) {
        _uiState.update { state ->
            val next = if (outfitId in state.selectedOutfitIds) {
                state.selectedOutfitIds.filterNot { it == outfitId }
            } else {
                state.selectedOutfitIds + outfitId
            }
            state.copy(selectedOutfitIds = next)
        }
    }

    fun removeOutfitSelection(outfitId: String) {
        _uiState.update { state ->
            state.copy(selectedOutfitIds = state.selectedOutfitIds.filterNot { it == outfitId })
        }
    }

    fun generateTitle() {
        val promptText = _uiState.value.promptText
        if (promptText.isBlank()) {
            viewModelScope.launch {
                _toastEvent.emit("Enter your banana first to generate a name.")
            }
            return
        }

        viewModelScope.launch {
            val context = getApplication<Application>()
            val sharedPreferences = context.getSharedPreferences(AI_PREFS_NAME, Context.MODE_PRIVATE)
            val baseUrl = sharedPreferences.getString(KEY_AI_BASE_URL, DEFAULT_AI_BASE_URL)
                ?.trim().orEmpty()
            val apiKey = sharedPreferences.getString(KEY_AI_API_KEY, "")?.trim().orEmpty()
            val modelName = sharedPreferences.getString(KEY_AI_MODEL_NAME, DEFAULT_AI_MODEL_NAME)
                ?.trim().orEmpty()

            if (baseUrl.isBlank() || modelName.isBlank()) {
                _toastEvent.emit("Configure AI Provider in Settings.")
                return@launch
            }

            _uiState.update { it.copy(isGeneratingTitle = true) }
            try {
                val instruction = """
Act as an expert "Prompt Namer" for AI art. Your task is to distill the essence of the following detailed prompt into a concise and memorable title.
**Guidelines:** Length: 3 to 7 words. Capture the main subject, mood, and artistic style. Output ONLY the title itself. No introductions, explanations, quotes, or special characters.
**Prompt to title:** "$promptText"
""".trimIndent()
                val generatedText = withContext(Dispatchers.IO) {
                    OpenAiCompatibleClient.generateChatCompletion(
                        config = AiProviderConfig(
                            baseUrl = baseUrl,
                            apiKey = apiKey,
                            modelName = modelName,
                        ),
                        prompt = instruction,
                    )
                }.trim().trim('"', '\'', '`')
                if (generatedText.isNotBlank()) {
                    _uiState.update { it.copy(title = generatedText, titleTouched = true) }
                    _toastEvent.emit("Banana name generated!")
                } else {
                    _toastEvent.emit("AI couldn't generate a name. Try a different prompt.")
                }
            } catch (e: Exception) {
                _toastEvent.emit("Error generating name: ${e.message ?: "Unknown error"}")
            } finally {
                _uiState.update { it.copy(isGeneratingTitle = false) }
            }
        }
    }

    fun formatJsonPrompt() {
        val raw = _uiState.value.promptText
        if (raw.isBlank()) return
        try {
            val prettyJson = Json { prettyPrint = true }
            val jsonElement = Json.decodeFromString<JsonElement>(raw)
            val formatted = prettyJson.encodeToString(JsonElement.serializer(), jsonElement)
            _uiState.update { it.copy(promptText = formatted, promptTextTouched = true) }
            viewModelScope.launch {
                _toastEvent.emit("JSON formatted!")
            }
        } catch (_: Exception) {
            // Ignore non-JSON text
        }
    }

    fun savePrompt(onSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.isSaving) return
        if (!state.isSaveEnabled) {
            _uiState.update { it.copy(titleTouched = true, promptTextTouched = true) }
            viewModelScope.launch {
                _toastEvent.emit("Name and Banana cannot be empty.")
            }
            return
        }

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            try {
                if (state.isEditMode && state.originalPrompt != null) {
                    val original = state.originalPrompt
                    var finalImageIdentifier: String
                    var fileToDeleteOnSave: String? = null
                    var finalIngredientImageIdentifier: String
                    var ingredientFileToDeleteOnSave: String? = null

                    if (state.selectedImageUri != null) {
                        val newFileName = "${UUID.randomUUID()}.jpg"
                        saveUriToImagesDir(context, state.selectedImageUri, newFileName)
                        finalImageIdentifier = newFileName
                        if (state.initialLocalImageFilename != null && state.initialLocalImageFilename != newFileName) {
                            fileToDeleteOnSave = state.initialLocalImageFilename
                        }
                    } else if (state.imageWasCleared) {
                        finalImageIdentifier = ""
                        if (state.initialLocalImageFilename != null) fileToDeleteOnSave = state.initialLocalImageFilename
                    } else {
                        finalImageIdentifier = state.initialLocalImageFilename ?: ""
                    }

                    if (state.selectedIngredientImageUri != null) {
                        val newIngredientFileName = "${UUID.randomUUID()}.jpg"
                        saveUriToImagesDir(context, state.selectedIngredientImageUri, newIngredientFileName)
                        finalIngredientImageIdentifier = newIngredientFileName
                        if (state.initialLocalIngredientImageFilename != null && state.initialLocalIngredientImageFilename != newIngredientFileName) {
                            ingredientFileToDeleteOnSave = state.initialLocalIngredientImageFilename
                        }
                    } else if (state.ingredientImageWasCleared) {
                        finalIngredientImageIdentifier = ""
                        if (state.initialLocalIngredientImageFilename != null) ingredientFileToDeleteOnSave = state.initialLocalIngredientImageFilename
                    } else {
                        finalIngredientImageIdentifier = state.initialLocalIngredientImageFilename ?: ""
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

                    val updated = original.copy(
                        title = state.title,
                        model = state.selectedModel,
                        promptText = state.promptText,
                        previewImage = finalImageIdentifier,
                        ingredientImage = finalIngredientImageIdentifier,
                        ingredientIds = state.selectedIngredientIds.distinct(),
                        outfitIds = state.selectedOutfitIds.distinct(),
                        backgroundAlignmentY = if (state.selectedImageUri != null || state.imageWasCleared) null else original.backgroundAlignmentY
                    )

                    PromptRepository.updatePrompt(context, updated)
                    withContext(Dispatchers.Main) {
                        _toastEvent.emit("Changes saved!")
                        onSuccess()
                    }
                } else {
                    var finalPreviewImageIdentifier = ""
                    var finalIngredientImageIdentifier = ""

                    if (state.selectedImageUri != null) {
                        val uniqueFileName = "${UUID.randomUUID()}.jpg"
                        saveUriToImagesDir(context, state.selectedImageUri, uniqueFileName)
                        finalPreviewImageIdentifier = uniqueFileName
                    }

                    if (state.selectedIngredientImageUri != null) {
                        val uniqueFileName = "${UUID.randomUUID()}.jpg"
                        saveUriToImagesDir(context, state.selectedIngredientImageUri, uniqueFileName)
                        finalIngredientImageIdentifier = uniqueFileName
                    }

                    val newPrompt = Prompt(
                        id = UUID.randomUUID().toString(),
                        title = state.title,
                        model = state.selectedModel,
                        promptText = state.promptText,
                        previewImage = finalPreviewImageIdentifier,
                        ingredientImage = finalIngredientImageIdentifier,
                        ingredientIds = state.selectedIngredientIds.distinct(),
                        outfitIds = state.selectedOutfitIds.distinct(),
                        createdDate = LocalDateTime.now().toString(),
                        copyCount = 0
                    )

                    val list = PromptRepository.loadPrompts(context).toMutableList()
                    list.add(newPrompt)
                    PromptRepository.savePrompts(context, list)

                    withContext(Dispatchers.Main) {
                        _toastEvent.emit("Banana saved!")
                        onSuccess()
                    }
                }
            } catch (e: IOException) {
                withContext(Dispatchers.Main) {
                    _toastEvent.emit("Error saving image: ${e.message}")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _toastEvent.emit("Error saving banana: ${e.localizedMessage}")
                }
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun saveUriToImagesDir(context: Context, uri: Uri, fileName: String) {
        val imagesDir = File(context.filesDir, "images")
        if (!imagesDir.exists()) imagesDir.mkdirs()
        val outputFile = File(imagesDir, fileName)
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            FileOutputStream(outputFile).use { outputStream ->
                val bitmap = BitmapFactory.decodeStream(inputStream)
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
            }
        }
    }
}
