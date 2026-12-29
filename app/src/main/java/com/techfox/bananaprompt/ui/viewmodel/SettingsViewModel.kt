package com.techfox.bananaprompt.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.genai.Client
import com.google.genai.types.ListModelsConfig
import com.techfox.bananaprompt.data.Ingredient
import com.techfox.bananaprompt.data.IngredientRepository
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val PREFS_NAME = "BananaPromptPrefs"
private const val KEY_GEMINI_API_KEY = "gemini_api_key"
private const val KEY_GEMINI_MODEL_NAME = "gemini_model_name"

@Immutable
data class GeminiModelOption(
    val id: String,
    val displayName: String,
    val description: String = ""
)

data class SettingsUiState(
    val geminiApiKey: String = "",
    val geminiModelName: String = "gemini-1.5-flash",
    val availableModels: List<GeminiModelOption> = emptyList(),
    val isFetchingModels: Boolean = false,
    val modelFetchError: String? = null,
    val isExporting: Boolean = false,
    val isImporting: Boolean = false,
    val showZipImportConfirmDialog: Boolean = false,
    val selectedZipUriForImport: Uri? = null
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val sharedPreferences = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        loadSettings()
    }

    fun loadSettings() {
        val apiKey = sharedPreferences.getString(KEY_GEMINI_API_KEY, "") ?: ""
        val modelName = sharedPreferences.getString(KEY_GEMINI_MODEL_NAME, "gemini-1.5-flash") ?: "gemini-1.5-flash"
        _uiState.update {
            it.copy(
                geminiApiKey = apiKey,
                geminiModelName = modelName
            )
        }
    }

    fun setGeminiApiKey(key: String) {
        sharedPreferences.edit { putString(KEY_GEMINI_API_KEY, key) }
        _uiState.update { it.copy(geminiApiKey = key) }
    }

    fun setGeminiModelName(modelName: String) {
        sharedPreferences.edit { putString(KEY_GEMINI_MODEL_NAME, modelName) }
        _uiState.update { it.copy(geminiModelName = modelName) }
    }

    fun saveGeminiSettings(apiKey: String, modelName: String) {
        val cleanedKey = apiKey.trim()
        val cleanedModel = modelName.trim().ifBlank { "gemini-1.5-flash" }
        sharedPreferences.edit {
            putString(KEY_GEMINI_API_KEY, cleanedKey)
            putString(KEY_GEMINI_MODEL_NAME, cleanedModel)
        }
        _uiState.update {
            it.copy(
                geminiApiKey = cleanedKey,
                geminiModelName = cleanedModel
            )
        }
        viewModelScope.launch {
            _toastEvent.emit("Gemini settings saved")
        }
    }

    fun fetchAvailableModels(apiKeyOverride: String? = null) {
        val key = (apiKeyOverride ?: _uiState.value.geminiApiKey).trim()
        if (key.isBlank()) {
            _uiState.update {
                it.copy(modelFetchError = "Enter an API key first to fetch models.")
            }
            return
        }

        _uiState.update { it.copy(isFetchingModels = true, modelFetchError = null) }
        viewModelScope.launch(Dispatchers.IO) {
            var client: Client? = null
            try {
                client = Client.builder().apiKey(key).build()
                val pager = client.models.list(ListModelsConfig.builder().pageSize(100).build())
                val options = mutableListOf<GeminiModelOption>()
                for (model in pager) {
                    val id = model.name().orElse("").removePrefix("models/").trim()
                    val actions = model.supportedActions().orElse(emptyList())
                    if (id.isNotBlank() && (actions.isEmpty() || actions.any { it.equals("generateContent", ignoreCase = true) })) {
                        val displayName = model.displayName().orElse(id).ifBlank { id }
                        val description = model.description().orElse("")
                        options.add(
                            GeminiModelOption(
                                id = id,
                                displayName = displayName,
                                description = description
                            )
                        )
                    }
                }
                val sorted = options
                    .distinctBy { it.id }
                    .sortedWith(
                        compareByDescending<GeminiModelOption> { it.id.startsWith("gemini", ignoreCase = true) }
                            .thenByDescending { it.id }
                    )

                _uiState.update {
                    it.copy(
                        availableModels = sorted,
                        isFetchingModels = false,
                        modelFetchError = if (sorted.isEmpty()) "No compatible models found." else null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isFetchingModels = false,
                        modelFetchError = e.localizedMessage ?: "Failed to fetch models"
                    )
                }
            } finally {
                try {
                    client?.close()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun prepareZipImport(uri: Uri) {
        _uiState.update {
            it.copy(
                selectedZipUriForImport = uri,
                showZipImportConfirmDialog = true
            )
        }
    }

    fun dismissImportDialog() {
        _uiState.update {
            it.copy(
                selectedZipUriForImport = null,
                showZipImportConfirmDialog = false
            )
        }
    }

    fun exportDataToZip(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            _uiState.update { it.copy(isExporting = true) }

            val prompts = PromptRepository.loadPrompts(context)
            val pinnedPrompt = PromptRepository.loadPinnedPromptIds(context)
            val ingredients = IngredientRepository.loadIngredients(context)

            if (prompts.isEmpty() && ingredients.isEmpty()) {
                _toastEvent.emit("No prompts or ingredients to export.")
                _uiState.update { it.copy(isExporting = false) }
                return@launch
            }

            val tempJsonFile = File(context.cacheDir, "prompts.json")
            val tempPinJsonFile = File(context.cacheDir, "pinned_prompts.json")
            val tempIngJsonFile = File(context.cacheDir, "ingredients.json")
            val tempImagesDir = File(context.cacheDir, "export_images")
            val tempIngDir = File(context.cacheDir, "export_ingredients")

            try {
                if (prompts.isNotEmpty()) {
                    tempJsonFile.writeText(json.encodeToString(prompts))
                }
                if (pinnedPrompt.isNotEmpty()) {
                    tempPinJsonFile.writeText(json.encodeToString(pinnedPrompt))
                }
                if (ingredients.isNotEmpty()) {
                    tempIngJsonFile.writeText(json.encodeToString(ingredients))
                }
                if (tempImagesDir.exists()) tempImagesDir.deleteRecursively()
                tempImagesDir.mkdirs()
                if (tempIngDir.exists()) tempIngDir.deleteRecursively()
                tempIngDir.mkdirs()

                val imageNamesToExport = mutableSetOf<String>()
                prompts.forEach { prompt ->
                    if (prompt.previewImage.isNotBlank()) imageNamesToExport.add(prompt.previewImage)
                    if (prompt.ingredientImage.isNotBlank()) imageNamesToExport.add(prompt.ingredientImage)
                }
                val imagesAppDir = File(context.filesDir, "images")
                if (imagesAppDir.exists()) {
                    imageNamesToExport.forEach { imageName ->
                        val src = File(imagesAppDir, imageName)
                        if (src.exists()) {
                            src.copyTo(File(tempImagesDir, imageName), overwrite = true)
                        }
                    }
                }

                val ingredientImagesToExport = mutableSetOf<String>()
                ingredients.forEach { ing ->
                    if (ing.imagePath.isNotBlank()) ingredientImagesToExport.add(ing.imagePath)
                }
                val ingredientAppDir = File(context.filesDir, "ingredients")
                if (ingredientAppDir.exists()) {
                    ingredientImagesToExport.forEach { imageName ->
                        val src = File(ingredientAppDir, imageName)
                        if (src.exists()) {
                            src.copyTo(File(tempIngDir, imageName), overwrite = true)
                        }
                    }
                }

                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    ZipOutputStream(outputStream).use { zipOut ->
                        if (tempJsonFile.exists()) {
                            zipOut.putNextEntry(ZipEntry("prompts.json"))
                            tempJsonFile.inputStream().use { it.copyTo(zipOut) }
                            zipOut.closeEntry()
                        }
                        if (tempPinJsonFile.exists()) {
                            zipOut.putNextEntry(ZipEntry("pinned_prompts.json"))
                            tempPinJsonFile.inputStream().use { it.copyTo(zipOut) }
                            zipOut.closeEntry()
                        }
                        if (tempIngJsonFile.exists()) {
                            zipOut.putNextEntry(ZipEntry("ingredients.json"))
                            tempIngJsonFile.inputStream().use { it.copyTo(zipOut) }
                            zipOut.closeEntry()
                        }
                        tempImagesDir.listFiles()?.forEach { imageFile ->
                            zipOut.putNextEntry(ZipEntry("images/${imageFile.name}"))
                            imageFile.inputStream().use { it.copyTo(zipOut) }
                            zipOut.closeEntry()
                        }
                        tempIngDir.listFiles()?.forEach { ingFile ->
                            zipOut.putNextEntry(ZipEntry("ingredients/${ingFile.name}"))
                            ingFile.inputStream().use { it.copyTo(zipOut) }
                            zipOut.closeEntry()
                        }
                    }
                }
                _toastEvent.emit("Export completed successfully.")
            } catch (e: Exception) {
                _toastEvent.emit("Export failed: ${e.localizedMessage}")
            } finally {
                tempJsonFile.delete()
                tempPinJsonFile.delete()
                tempIngJsonFile.delete()
                tempImagesDir.deleteRecursively()
                tempIngDir.deleteRecursively()
                _uiState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun confirmZipImport() {
        val uri = _uiState.value.selectedZipUriForImport ?: return
        dismissImportDialog()

        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            _uiState.update { it.copy(isImporting = true) }

            val targetImagesDir = File(context.filesDir, "images")
            if (!targetImagesDir.exists()) targetImagesDir.mkdirs()

            val targetIngredientsDir = File(context.filesDir, "ingredients")
            if (!targetIngredientsDir.exists()) targetIngredientsDir.mkdirs()

            var importedPromptsJson: String? = null
            var importedPinnedJson: String? = null
            var importedIngredientsJson: String? = null
            var imageCount = 0

            try {
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    ZipInputStream(inputStream).use { zipIn ->
                        var entry = zipIn.nextEntry
                        while (entry != null) {
                            val entryName = entry.name
                            if (!entry.isDirectory) {
                                when {
                                    entryName == "prompts.json" -> {
                                        importedPromptsJson = zipIn.bufferedReader().readText()
                                    }
                                    entryName == "pinned_prompts.json" -> {
                                        importedPinnedJson = zipIn.bufferedReader().readText()
                                    }
                                    entryName == "ingredients.json" -> {
                                        importedIngredientsJson = zipIn.bufferedReader().readText()
                                    }
                                    entryName.startsWith("images/") -> {
                                        val fileName = entryName.removePrefix("images/")
                                        if (fileName.isNotEmpty()) {
                                            val destFile = File(targetImagesDir, fileName)
                                            FileOutputStream(destFile).use { out -> zipIn.copyTo(out) }
                                            imageCount++
                                        }
                                    }
                                    entryName.startsWith("ingredients/") || entryName.startsWith("ingredient_images/") -> {
                                        val fileName = if (entryName.startsWith("ingredients/")) {
                                            entryName.removePrefix("ingredients/")
                                        } else {
                                            entryName.removePrefix("ingredient_images/")
                                        }
                                        if (fileName.isNotEmpty()) {
                                            val destFile = File(targetIngredientsDir, fileName)
                                            FileOutputStream(destFile).use { out -> zipIn.copyTo(out) }
                                            imageCount++
                                        }
                                    }
                                }
                            }
                            zipIn.closeEntry()
                            entry = zipIn.nextEntry
                        }
                    }
                }

                var promptCount = 0
                if (importedPromptsJson != null) {
                    val importedPrompts: List<Prompt> = json.decodeFromString(importedPromptsJson)
                    val existingPrompts = PromptRepository.loadPrompts(context).associateBy { it.id }.toMutableMap()
                    importedPrompts.forEach { importedPrompt ->
                        existingPrompts[importedPrompt.id] = importedPrompt
                    }
                    PromptRepository.savePrompts(context, existingPrompts.values.toList())
                    promptCount = importedPrompts.size
                }

                if (importedPinnedJson != null) {
                    val importedPinnedIds: Set<String> = json.decodeFromString(importedPinnedJson)
                    val existingPinnedIds = PromptRepository.loadPinnedPromptIds(context)
                    val mergedPinnedIds = existingPinnedIds + importedPinnedIds
                    PromptRepository.savePinnedPromptIds(context, mergedPinnedIds)
                }

                var ingredientCount = 0
                if (importedIngredientsJson != null) {
                    val importedIngredients: List<Ingredient> = json.decodeFromString(importedIngredientsJson)
                    val existingIngredients = IngredientRepository.loadIngredients(context).associateBy { it.id }.toMutableMap()
                    importedIngredients.forEach { importedIngredient ->
                        existingIngredients[importedIngredient.id] = importedIngredient
                    }
                    IngredientRepository.saveIngredients(context, existingIngredients.values.toList())
                    ingredientCount = importedIngredients.size
                }

                _toastEvent.emit("Imported: $promptCount prompts, $ingredientCount ingredients, $imageCount images.")
            } catch (e: Exception) {
                _toastEvent.emit("Import failed: ${e.localizedMessage}")
            } finally {
                _uiState.update { it.copy(isImporting = false) }
            }
        }
    }
}
