package com.techfox.bananaprompt.ui.components.ingredient

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.techfox.bananaprompt.data.ImageEncryptionHelper
import com.techfox.bananaprompt.data.Ingredient
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.ui.GlasmioActivityIndicator as GlassActivityIndicator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun IngredientCard(
    ingredient: Ingredient,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ingredientsDir: File? = null,
) {
    val context = LocalContext.current
    val resolvedDir = ingredientsDir ?: remember(context) { File(context.filesDir, "ingredients") }
    val file = remember(ingredient.imagePath, resolvedDir) {
        File(resolvedDir, ingredient.imagePath)
    }

    var bitmap by remember(ingredient.id) { mutableStateOf<Bitmap?>(null) }

    if (ingredient.isEncrypted) {
        LaunchedEffect(ingredient.id, file) {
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

    val shape = remember { RoundedCornerShape(16.dp) }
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
            .background(LocalGlassColors.current.elevatedBackground)
            .clickable { onClick() },
    ) {
        if (!ingredient.isEncrypted) {
            AsyncImage(
                model = file,
                contentDescription = ingredient.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = ingredient.name,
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

        if (ingredient.name.isNotBlank()) {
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
                    text = ingredient.name,
                    style = IosTypography.caption1.copy(fontWeight = FontWeight.Medium),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
