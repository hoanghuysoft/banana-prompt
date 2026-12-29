package com.techfox.bananaprompt.ui.components.reference

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.techfox.bananaprompt.data.ImageEncryptionHelper
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioActivityIndicator as GlassActivityIndicator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Shared square media thumbnail card for ingredients and outfits, supporting
 * optional AES-encrypted storage, selection checkmark badge, and remove badge.
 */
@Composable
fun ReferenceImageCard(
    cacheKey: String,
    dirName: String,
    imagePath: String,
    name: String,
    isEncrypted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    baseDir: File? = null,
    cornerRadius: Dp = 16.dp,
    isSelected: Boolean = false,
    onRemoveClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val colors = LocalGlassColors.current
    val resolvedDir = baseDir ?: remember(context, dirName) { File(context.filesDir, dirName) }
    val file = remember(imagePath, resolvedDir) {
        File(resolvedDir, imagePath)
    }

    var bitmap by remember(cacheKey) { mutableStateOf<Bitmap?>(null) }

    if (isEncrypted) {
        LaunchedEffect(cacheKey, file) {
            withContext(Dispatchers.IO) {
                if (file.exists()) {
                    val bytes = file.readBytes()
                    val finalBytes = ImageEncryptionHelper.decrypt(bytes)
                    val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(finalBytes, 0, finalBytes.size, boundsOptions)
                    val targetDimension = 360
                    var sampleSize = 1
                    while (boundsOptions.outWidth / (sampleSize * 2) >= targetDimension &&
                        boundsOptions.outHeight / (sampleSize * 2) >= targetDimension
                    ) {
                        sampleSize *= 2
                    }
                    val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    bitmap = BitmapFactory.decodeByteArray(finalBytes, 0, finalBytes.size, decodeOptions)
                }
            }
        }
    }

    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val labelScrim = remember {
        Brush.verticalGradient(
            0f to Color.Transparent,
            1f to Color.Black.copy(alpha = 0.72f),
        )
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(colors.elevatedBackground)
            .then(
                if (isSelected) Modifier.border(width = 2.dp, color = colors.accent, shape = shape)
                else Modifier
            )
            .clickable { onClick() },
    ) {
        if (!isEncrypted) {
            AsyncImage(
                model = file,
                contentDescription = name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                GlassActivityIndicator(size = 20.dp)
            }
        }

        if (name.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(labelScrim)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Text(
                    text = name,
                    style = IosTypography.caption1.copy(fontWeight = FontWeight.Medium),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                SfIcon("checkmark", "Selected", tint = Color.White, size = 12.dp)
            }
        } else if (onRemoveClick != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(onClick = onRemoveClick),
                contentAlignment = Alignment.Center,
            ) {
                SfIcon("xmark", "Remove", tint = Color.White, size = 11.dp)
            }
        }
    }
}
