package com.techfox.bananaprompt.ui.components.editor

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

@Composable
fun PromptImagePickerSection(
    modifier: Modifier = Modifier,
    title: String? = null,
    imageModel: Any?,
    isEditMode: Boolean,
    placeholderText: String,
    selectButtonText: String,
    changeButtonText: String,
    clearButtonText: String,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (imageModel != null) {
            AsyncImage(
                model = imageModel,
                contentDescription = title ?: "Image preview",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(vertical = 8.dp)
                    .clip(MaterialTheme.shapes.medium),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = placeholderText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                textAlign = TextAlign.Center
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isEditMode) {
                OutlinedButton(
                    onClick = onPickImage,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (imageModel != null) changeButtonText else selectButtonText)
                }
                OutlinedButton(
                    onClick = onClearImage,
                    modifier = Modifier.weight(1f),
                    enabled = imageModel != null
                ) {
                    Text(clearButtonText)
                }
            } else {
                if (imageModel != null) {
                    FilledTonalButton(
                        onClick = onClearImage,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(clearButtonText)
                    }
                }
                FilledTonalButton(
                    onClick = onPickImage,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (imageModel == null) selectButtonText else changeButtonText)
                }
            }
        }
    }
}
