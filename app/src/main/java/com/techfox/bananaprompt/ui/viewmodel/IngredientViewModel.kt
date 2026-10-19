package com.techfox.bananaprompt.ui.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.techfox.bananaprompt.data.ImageEncryptionHelper
import com.techfox.bananaprompt.data.Ingredient
import com.techfox.bananaprompt.data.IngredientRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class IngredientViewModel(application: Application) : AndroidViewModel(application) {

    val ingredients: StateFlow<List<Ingredient>> =
        IngredientRepository.observeIngredients(application)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                emptyList()
            )

    fun addIngredient(
        name: String,
        imageUri: Uri,
        useEncryption: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>()
                val fileName = UUID.randomUUID().toString() + ".jpg"
                val dir = File(context.filesDir, "ingredients")
                if (!dir.exists()) dir.mkdirs()
                val destFile = File(dir, fileName)

                context.contentResolver.openInputStream(imageUri)?.use { input ->
                    val bytes = input.readBytes()
                    if (useEncryption) {
                        val encrypted = ImageEncryptionHelper.encrypt(bytes)
                        destFile.writeBytes(encrypted)
                    } else {
                        destFile.writeBytes(bytes)
                    }
                }

                val newIngredient = Ingredient(
                    name = name,
                    imagePath = fileName,
                    isEncrypted = useEncryption
                )
                IngredientRepository.addIngredient(context, newIngredient)

                withContext(Dispatchers.Main) {
                    onSuccess()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError(e.message ?: "Error saving ingredient image")
                }
            }
        }
    }

    fun deleteIngredient(ingredientId: String, onDone: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            IngredientRepository.deleteIngredient(getApplication(), ingredientId)
            withContext(Dispatchers.Main) {
                onDone()
            }
        }
    }

    fun copyToClipboard(
        ingredient: Ingredient,
        onSuccess: () -> Unit,
        onError: () -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>()
                val file = File(context.filesDir, "ingredients/${ingredient.imagePath}")
                val shareFile = if (ingredient.isEncrypted) {
                    val bytes = ImageEncryptionHelper.decrypt(file.readBytes())
                    val tempFile = File(context.cacheDir, "temp_share.jpg")
                    tempFile.writeBytes(bytes)
                    tempFile
                } else {
                    file
                }

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    shareFile
                )

                withContext(Dispatchers.Main) {
                    val manager = context.getSystemService(ClipboardManager::class.java)
                    manager?.setPrimaryClip(
                        ClipData.newUri(context.contentResolver, "Ingredient image", uri)
                    )
                    onSuccess()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError()
                }
            }
        }
    }
}
