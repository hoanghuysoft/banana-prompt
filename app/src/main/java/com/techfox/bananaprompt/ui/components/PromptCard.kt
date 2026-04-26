package com.techfox.bananaprompt.ui.components

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import coil3.compose.rememberAsyncImagePainter
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

/**
 * Extracts a Material You seed color from a local image file using Palette.
 * Falls back to a hue derived from [promptId] when no image is available or decoding fails.
 * The bitmap is sampled at 1/4 resolution (inSampleSize=4) since we only need representative
 * colors, not pixel-accurate data.
 */
@Composable
private fun rememberPromptSeedColor(imageFile: File?, promptId: String): Color {
    val fallbackSeed = remember(promptId) {
        val hue = (abs(promptId.hashCode()) % 360).toFloat()
        Color.hsv(hue, 0.45f, 0.75f)
    }

    val seedColor by produceState(
        initialValue = fallbackSeed,
        key1 = imageFile?.absolutePath
    ) {
        if (imageFile == null || !imageFile.exists()) return@produceState

        val swatch = withContext(Dispatchers.IO) {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            val bitmap = BitmapFactory.decodeFile(imageFile.absolutePath, opts)
                ?: return@withContext null
            val palette = Palette.from(bitmap).maximumColorCount(8).generate()
            palette.dominantSwatch
                ?: palette.vibrantSwatch
                ?: palette.mutedSwatch
        }
        if (swatch != null) value = Color(swatch.rgb)
    }

    return seedColor
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun PromptCard(
    prompt: Prompt,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    isPinned: Boolean = false,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    val context = LocalContext.current

    val imageFile = remember(prompt.previewImage, context) {
        if (prompt.previewImage.isNotBlank()) {
            File(context.filesDir, "images/${prompt.previewImage}")
        } else {
            null
        }
    }

    val randomImageUrl = remember(prompt.id) {
        val colorSeed = prompt.id.hashCode()
        "https://picsum.photos/seed/$colorSeed/400/300"
    }

    // Derive a per-card Material You color scheme from the image seed.
    val isDark = isSystemInDarkTheme()
    val seedColor = rememberPromptSeedColor(imageFile, prompt.id)
    val cardColorScheme = remember(seedColor, isDark) {
        dynamicColorScheme(seedColor, isDark)
    }

    with(sharedTransitionScope) {
        // Wrap only the card in the derived theme so shared element keys are
        // resolved in the outer (navigation) SharedTransitionScope as before.
        MaterialTheme(colorScheme = cardColorScheme) {
            Card(
                modifier = modifier
                    .sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "container-${prompt.id}"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillBounds),
                        zIndexInOverlay = 0f
                    )
                    .then(
                        if (onLongClick != null) {
                            Modifier.combinedClickable(
                                onClickLabel = "Open ${prompt.title}",
                                onClick = onClick,
                                onLongClick = onLongClick,
                                onLongClickLabel = if (isPinned) "Unpin prompt" else "Pin prompt"
                            )
                        } else {
                            Modifier.clickable(
                                onClickLabel = "Open ${prompt.title}",
                                onClick = onClick
                            )
                        }
                    ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    ) {
                        if (imageFile != null && imageFile.exists()) {
                            Image(
                                painter = rememberAsyncImagePainter(model = imageFile),
                                contentDescription = prompt.title,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .sharedElement(
                                        sharedContentState = rememberSharedContentState(key = "image-${prompt.id}"),
                                        animatedVisibilityScope = animatedVisibilityScope
                                    ),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = rememberAsyncImagePainter(model = randomImageUrl),
                                contentDescription = "Random placeholder image",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .sharedElement(
                                        sharedContentState = rememberSharedContentState(key = "image-${prompt.id}"),
                                        animatedVisibilityScope = animatedVisibilityScope
                                    ),
                                contentScale = ContentScale.Crop
                            )
                        }

                        // Gradient always uses the card-scoped surfaceContainer token
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "gradient-${prompt.id}"),
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillBounds),
                                    zIndexInOverlay = 1f
                                )
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.2f),
                                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f),
                                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.8f),
                                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 1.0f)
                                        ),
                                        startY = 0f,
                                        endY = Float.POSITIVE_INFINITY
                                    )
                                )
                        )

                        FilledTonalIconButton(
                            onClick = {
                                val clipboard =
                                    context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("AI Prompt", prompt.promptText)
                                clipboard.setPrimaryClip(clip)
                                PromptRepository.incrementCopyCount(context, prompt.id)
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            content = {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy prompt text",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        )

                        if (isPinned) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.9f),
                                shadowElevation = 4.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PushPin,
                                    contentDescription = "Pinned",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(16.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(25.dp),
                                contentAlignment = Alignment.TopStart
                            ) {
                                Text(
                                    text = prompt.title,
                                    modifier = Modifier
                                        .basicMarquee()
                                        .sharedBounds(
                                            sharedContentState = rememberSharedContentState(key = "title-${prompt.id}"),
                                            animatedVisibilityScope = animatedVisibilityScope
                                        ),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                contentAlignment = Alignment.TopStart
                            ) {
                                Text(
                                    text = prompt.promptText,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        lineHeight = 20.sp
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .sharedBounds(
                                            sharedContentState = rememberSharedContentState(key = "text-${prompt.id}"),
                                            animatedVisibilityScope = animatedVisibilityScope
                                        )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = "Banana 🍌",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            Text(
                                text = "${
                                    prompt.promptText.split(Regex("\\s+"))
                                        .filter { it.isNotBlank() }.size
                                } words",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}
