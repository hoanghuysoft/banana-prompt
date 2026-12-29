package com.techfox.bananaprompt.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.layout.ContentScale
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil3.ImageLoader
import coil3.asDrawable
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Size
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptRepository
import com.techfox.bananaprompt.utils.FaceDetectionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PromptDetailUiState(
    val prompt: Prompt? = null,
    val isLoading: Boolean = true,
    val imageAlignment: Alignment = Alignment.Center,
    val imageContentScale: ContentScale = ContentScale.Crop,
    val showDeleteDialog: Boolean = false,
    val showIngredientBottomSheet: Boolean = false,
    val fabMenuExpanded: Boolean = false,
    val isImageViewerVisible: Boolean = false,
    val isContentImageVisible: Boolean = false
)

class PromptDetailViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(PromptDetailUiState())
    val uiState: StateFlow<PromptDetailUiState> = _uiState.asStateFlow()

    private var currentPromptId: String? = null

    fun primePrompt(promptId: String?) {
        if (promptId == null) return
        if (currentPromptId == promptId && _uiState.value.prompt != null) {
            return
        }
        val cached = runCatching {
            PromptRepository.getPromptById(getApplication(), promptId)
        }.getOrNull()
        if (cached != null) {
            _uiState.update {
                it.copy(
                    prompt = cached,
                    isLoading = false,
                    imageAlignment = cached.backgroundAlignmentY?.let { y -> BiasAlignment(0f, y) }
                        ?: Alignment.Center,
                    imageContentScale = ContentScale.Crop
                )
            }
        }
    }

    fun loadPrompt(promptId: String?) {
        if (promptId == null) {
            _uiState.update { it.copy(isLoading = false, prompt = null) }
            return
        }
        if (currentPromptId == promptId && _uiState.value.prompt != null) {
            return
        }
        currentPromptId = promptId

        viewModelScope.launch {
            val context = getApplication<Application>()
            withContext(Dispatchers.IO) {
                PromptRepository.incrementOpenCount(context, promptId)
            }

            PromptRepository.observePromptById(context, promptId).collect { loadedPrompt ->
                _uiState.update {
                    it.copy(
                        prompt = loadedPrompt,
                        isLoading = false
                    )
                }
                if (loadedPrompt != null && loadedPrompt.previewImage.isNotBlank()) {
                    resolveImageAlignment(context, loadedPrompt)
                }
            }
        }
    }

    private suspend fun resolveImageAlignment(context: Context, prompt: Prompt) {
        if (prompt.backgroundAlignmentY != null) {
            _uiState.update {
                it.copy(
                    imageAlignment = BiasAlignment(0f, prompt.backgroundAlignmentY),
                    imageContentScale = ContentScale.Crop
                )
            }
            return
        }

        withContext(Dispatchers.IO) {
            val imageFile = File(context.filesDir, "images/${prompt.previewImage}")
            if (!imageFile.exists()) return@withContext

            val imageLoader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(imageFile)
                .size(Size.ORIGINAL)
                .build()

            val result = imageLoader.execute(request)
            if (result is SuccessResult) {
                val bitmap = result.image.asDrawable(context.resources).toBitmap()
                val faceRect = FaceDetectionHelper.detectFace(context, bitmap)
                if (faceRect != null) {
                    val imageHeight = bitmap.height
                    val faceCenterY = faceRect.centerY()
                    val normalizedY = (faceCenterY.toFloat() / imageHeight.toFloat()) * 2f - 1f

                    val updatedPrompt = prompt.copy(backgroundAlignmentY = normalizedY)
                    PromptRepository.updatePrompt(context, updatedPrompt)

                    _uiState.update {
                        it.copy(
                            prompt = updatedPrompt,
                            imageAlignment = BiasAlignment(0f, normalizedY),
                            imageContentScale = ContentScale.Crop
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            imageAlignment = Alignment.Center,
                            imageContentScale = ContentScale.Crop
                        )
                    }
                }
            }
        }
    }

    fun setFabMenuExpanded(expanded: Boolean) {
        _uiState.update { it.copy(fabMenuExpanded = expanded) }
    }

    fun setImageViewerVisible(visible: Boolean) {
        _uiState.update { it.copy(isImageViewerVisible = visible) }
    }

    fun toggleContentImageVisible() {
        _uiState.update { it.copy(isContentImageVisible = !it.isContentImageVisible) }
    }

    fun setShowDeleteDialog(show: Boolean) {
        _uiState.update { it.copy(showDeleteDialog = show) }
    }

    fun setShowIngredientBottomSheet(show: Boolean) {
        _uiState.update { it.copy(showIngredientBottomSheet = show) }
    }

    fun onPromptCopied() {
        val promptId = currentPromptId ?: return
        viewModelScope.launch {
            PromptRepository.incrementCopyCount(getApplication(), promptId)
        }
    }

    fun deletePrompt(onSuccess: () -> Unit) {
        val prompt = _uiState.value.prompt ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            if (prompt.previewImage.isNotBlank()) {
                val imageFile = File(context.filesDir, "images/${prompt.previewImage}")
                if (imageFile.exists()) {
                    try { imageFile.delete() } catch (_: SecurityException) { }
                }
            }
            if (prompt.ingredientImage.isNotBlank()) {
                val ingredientImageFile = File(context.filesDir, "images/${prompt.ingredientImage}")
                if (ingredientImageFile.exists()) {
                    try { ingredientImageFile.delete() } catch (_: SecurityException) { }
                }
            }
            PromptRepository.deletePrompt(context, prompt.id)
            withContext(Dispatchers.Main) {
                setShowDeleteDialog(false)
                onSuccess()
            }
        }
    }
}
