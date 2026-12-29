package com.techfox.bananaprompt.ui.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.techfox.bananaprompt.data.ImageEncryptionHelper
import com.techfox.bananaprompt.data.Outfit
import com.techfox.bananaprompt.data.OutfitRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class OutfitViewModel(application: Application) : AndroidViewModel(application) {

    val outfits: StateFlow<List<Outfit>> =
        OutfitRepository.observeOutfits(application)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                emptyList()
            )

    fun addOutfit(
        name: String,
        imageUri: Uri,
        useEncryption: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>()
                val fileName = "${UUID.randomUUID()}.jpg"
                val dir = File(context.filesDir, "outfits")
                if (!dir.exists()) dir.mkdirs()
                val destFile = File(dir, fileName)

                context.contentResolver.openInputStream(imageUri)?.use { input ->
                    val bytes = input.readBytes()
                    if (useEncryption) {
                        destFile.writeBytes(ImageEncryptionHelper.encrypt(bytes))
                    } else {
                        destFile.writeBytes(bytes)
                    }
                }

                val newOutfit = Outfit(
                    name = name,
                    imagePath = fileName,
                    isEncrypted = useEncryption
                )
                OutfitRepository.addOutfit(context, newOutfit)

                withContext(Dispatchers.Main) {
                    onSuccess()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError(e.message ?: "Error saving outfit image")
                }
            }
        }
    }

    fun deleteOutfit(outfitId: String, onDone: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            OutfitRepository.deleteOutfit(getApplication(), outfitId)
            withContext(Dispatchers.Main) {
                onDone()
            }
        }
    }

    fun copyToClipboard(
        outfit: Outfit,
        onSuccess: () -> Unit,
        onError: () -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>()
                val file = File(context.filesDir, "outfits/${outfit.imagePath}")
                val shareFile = if (outfit.isEncrypted) {
                    val bytes = ImageEncryptionHelper.decrypt(file.readBytes())
                    val tempFile = File(context.cacheDir, "temp_outfit_share.jpg")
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
                        ClipData.newUri(context.contentResolver, "Outfit image", uri)
                    )
                    onSuccess()
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    onError()
                }
            }
        }
    }
}
