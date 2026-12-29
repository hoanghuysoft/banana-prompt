package com.techfox.bananaprompt.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.techfox.bananaprompt.data.Ingredient
import com.techfox.bananaprompt.data.IngredientRepository
import com.techfox.bananaprompt.data.Outfit
import com.techfox.bananaprompt.data.OutfitRepository
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptRepository
import com.techfox.bananaprompt.data.ai.AiModelOption
import com.techfox.bananaprompt.data.ai.DEFAULT_AI_BASE_URL
import com.techfox.bananaprompt.data.ai.DEFAULT_AI_MODEL_NAME
import com.techfox.bananaprompt.data.ai.OpenAiCompatibleClient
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

internal const val AI_PREFS_NAME = "BananaPromptPrefs"
internal const val KEY_AI_BASE_URL = "ai_base_url"
internal const val KEY_AI_API_KEY = "ai_api_key"
internal const val KEY_AI_MODEL_NAME = "ai_model_name"

data class SettingsUiState(
    val aiBaseUrl: String = DEFAULT_AI_BASE_URL,
    val aiApiKey: String = "",
    val aiModelName: String = DEFAULT_AI_MODEL_NAME,
    val availableModels: List<AiModelOption> = emptyList(),
    val isFetchingModels: Boolean = false,
    val modelFetchError: String? = null,
    val isTestingConnection: Boolean = false,
    val connectionTestError: String? = null,
    val connectionTestSuccess: String? = null,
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
    private val sharedPreferences = application.getSharedPreferences(AI_PREFS_NAME, Context.MODE_PRIVATE)

    init {
        loadSettings()
    }

    fun loadSettings() {
        val baseUrl = sharedPreferences.getString(KEY_AI_BASE_URL, DEFAULT_AI_BASE_URL)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_AI_BASE_URL
        val apiKey = sharedPreferences.getString(KEY_AI_API_KEY, "") ?: ""
        val modelName = sharedPreferences.getString(KEY_AI_MODEL_NAME, DEFAULT_AI_MODEL_NAME)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_AI_MODEL_NAME
        _uiState.update {
            it.copy(
                aiBaseUrl = baseUrl,
                aiApiKey = apiKey,
                aiModelName = modelName
            )
        }
    }

    fun clearAiFeedback() {
        _uiState.update {
            it.copy(
                modelFetchError = null,
                connectionTestError = null,
                connectionTestSuccess = null,
            )
        }
    }

    fun fetchAvailableModels(baseUrl: String, apiKey: String) {
        val rawUrl = baseUrl.trim()
        if (rawUrl.isBlank()) {
            _uiState.update {
                it.copy(modelFetchError = "Enter a Base URL first to fetch models.")
            }
            return
        }

        _uiState.update {
            it.copy(
                isFetchingModels = true,
                modelFetchError = null,
                connectionTestError = null,
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val models = OpenAiCompatibleClient.fetchModels(rawUrl, apiKey)
                _uiState.update {
                    it.copy(
                        availableModels = models,
                        isFetchingModels = false,
                        modelFetchError = if (models.isEmpty()) "Endpoint returned no models." else null,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isFetchingModels = false,
                        modelFetchError = e.message ?: "Failed to fetch models",
                    )
                }
            }
        }
    }

    fun testAndSaveAiSettings(
        baseUrl: String,
        apiKey: String,
        modelName: String,
        onSuccess: () -> Unit,
    ) {
        val cleanedKey = apiKey.trim()
        val cleanedModel = modelName.trim()
        val normalizedUrl = try {
            OpenAiCompatibleClient.normalizeBaseUrl(baseUrl)
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    connectionTestError = e.message ?: "Invalid Base URL.",
                    connectionTestSuccess = null,
                )
            }
            return
        }

        if (cleanedModel.isBlank()) {
            _uiState.update {
                it.copy(
                    connectionTestError = "Enter or select a model ID first.",
                    connectionTestSuccess = null,
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isTestingConnection = true,
                connectionTestError = null,
                connectionTestSuccess = null,
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val reply = OpenAiCompatibleClient.testConnection(
                    baseUrl = normalizedUrl,
                    apiKey = cleanedKey,
                    modelName = cleanedModel,
                )
                sharedPreferences.edit {
                    putString(KEY_AI_BASE_URL, normalizedUrl)
                    putString(KEY_AI_API_KEY, cleanedKey)
                    putString(KEY_AI_MODEL_NAME, cleanedModel)
                }
                _uiState.update {
                    it.copy(
                        aiBaseUrl = normalizedUrl,
                        aiApiKey = cleanedKey,
                        aiModelName = cleanedModel,
                        isTestingConnection = false,
                        connectionTestError = null,
                        connectionTestSuccess = "Connected: ${reply.take(40)}",
                    )
                }
                _toastEvent.emit("AI provider verified and saved")
                withContext(Dispatchers.Main) {
                    onSuccess()
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isTestingConnection = false,
                        connectionTestError = e.message ?: "Connection test failed.",
                        connectionTestSuccess = null,
                    )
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
            val outfits = OutfitRepository.loadOutfits(context)

            if (prompts.isEmpty() && ingredients.isEmpty() && outfits.isEmpty()) {
                _toastEvent.emit("No prompts, ingredients, or outfits to export.")
                _uiState.update { it.copy(isExporting = false) }
                return@launch
            }

            val tempJsonFile = File(context.cacheDir, "prompts.json")
            val tempPinJsonFile = File(context.cacheDir, "pinned_prompts.json")
            val tempIngJsonFile = File(context.cacheDir, "ingredients.json")
            val tempOutfitJsonFile = File(context.cacheDir, "outfits.json")
            val tempImagesDir = File(context.cacheDir, "export_images")
            val tempIngDir = File(context.cacheDir, "export_ingredients")
            val tempOutfitDir = File(context.cacheDir, "export_outfits")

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
                if (outfits.isNotEmpty()) {
                    tempOutfitJsonFile.writeText(json.encodeToString(outfits))
                }
                if (tempImagesDir.exists()) tempImagesDir.deleteRecursively()
                tempImagesDir.mkdirs()
                if (tempIngDir.exists()) tempIngDir.deleteRecursively()
                tempIngDir.mkdirs()
                if (tempOutfitDir.exists()) tempOutfitDir.deleteRecursively()
                tempOutfitDir.mkdirs()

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

                val outfitImagesToExport = mutableSetOf<String>()
                outfits.forEach { outfit ->
                    if (outfit.imagePath.isNotBlank()) outfitImagesToExport.add(outfit.imagePath)
                }
                val outfitAppDir = File(context.filesDir, "outfits")
                if (outfitAppDir.exists()) {
                    outfitImagesToExport.forEach { imageName ->
                        val src = File(outfitAppDir, imageName)
                        if (src.exists()) {
                            src.copyTo(File(tempOutfitDir, imageName), overwrite = true)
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
                        if (tempOutfitJsonFile.exists()) {
                            zipOut.putNextEntry(ZipEntry("outfits.json"))
                            tempOutfitJsonFile.inputStream().use { it.copyTo(zipOut) }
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
                        tempOutfitDir.listFiles()?.forEach { outfitFile ->
                            zipOut.putNextEntry(ZipEntry("outfits/${outfitFile.name}"))
                            outfitFile.inputStream().use { it.copyTo(zipOut) }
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
                tempOutfitJsonFile.delete()
                tempImagesDir.deleteRecursively()
                tempIngDir.deleteRecursively()
                tempOutfitDir.deleteRecursively()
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

            val targetOutfitsDir = File(context.filesDir, "outfits")
            if (!targetOutfitsDir.exists()) targetOutfitsDir.mkdirs()

            var importedPromptsJson: String? = null
            var importedPinnedJson: String? = null
            var importedIngredientsJson: String? = null
            var importedOutfitsJson: String? = null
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
                                    entryName == "outfits.json" -> {
                                        importedOutfitsJson = zipIn.bufferedReader().readText()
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
                                    entryName.startsWith("outfits/") -> {
                                        val fileName = entryName.removePrefix("outfits/")
                                        if (fileName.isNotEmpty()) {
                                            val destFile = File(targetOutfitsDir, fileName)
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

                var outfitCount = 0
                if (importedOutfitsJson != null) {
                    val importedOutfits: List<Outfit> = json.decodeFromString(importedOutfitsJson)
                    val existingOutfits = OutfitRepository.loadOutfits(context).associateBy { it.id }.toMutableMap()
                    importedOutfits.forEach { importedOutfit ->
                        existingOutfits[importedOutfit.id] = importedOutfit
                    }
                    OutfitRepository.saveOutfits(context, existingOutfits.values.toList())
                    outfitCount = importedOutfits.size
                }

                _toastEvent.emit("Imported: $promptCount prompts, $ingredientCount ingredients, $outfitCount outfits, $imageCount images.")
            } catch (e: Exception) {
                _toastEvent.emit("Import failed: ${e.localizedMessage}")
            } finally {
                _uiState.update { it.copy(isImporting = false) }
            }
        }
    }
}
