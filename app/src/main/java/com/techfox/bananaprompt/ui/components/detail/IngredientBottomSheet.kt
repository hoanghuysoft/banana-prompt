package com.techfox.bananaprompt.ui.components.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import dev.liquiddroid.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil3.compose.rememberAsyncImagePainter
import com.techfox.bananaprompt.ui.components.core.BananaBottomSheet
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IngredientBottomSheet(
    ingredientImageFileName: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ingredientImageModel = remember(ingredientImageFileName, context) {
        if (ingredientImageFileName.isNotBlank()) {
            File(context.filesDir, "images/$ingredientImageFileName")
        } else {
            null
        }
    }

    BananaBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Ingredient image",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (ingredientImageModel != null && ingredientImageModel.exists()) {
                Image(
                    painter = rememberAsyncImagePainter(model = ingredientImageModel),
                    contentDescription = "Ingredient image",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(MaterialTheme.shapes.medium),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        copyImageToClipboard(context, ingredientImageModel)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy image to clipboard")
                }
            } else {
                Text(
                    text = "No ingredient image available.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun copyImageToClipboard(context: Context, file: File) {
    try {
        val manager = context.getSystemService(ClipboardManager::class.java)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        manager?.setPrimaryClip(
            ClipData.newUri(
                context.contentResolver,
                "Ingredient image",
                uri
            )
        )
        Toast.makeText(
            context,
            "Ingredient image copied to clipboard.",
            Toast.LENGTH_SHORT
        ).show()
    } catch (e: Exception) {
        Toast.makeText(
            context,
            "Copy failed: ${e.localizedMessage}",
            Toast.LENGTH_LONG
        ).show()
    }
}
