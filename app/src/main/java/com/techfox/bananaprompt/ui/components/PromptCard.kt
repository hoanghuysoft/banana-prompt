package com.techfox.bananaprompt.ui.components

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurScope
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptRepository
import com.techfox.bananaprompt.navigation.LocalIsDualPane
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import sv.lib.squircleshape.SquircleShape
import java.io.File

private val CardDetailBoundsTransform = BoundsTransform { _, _ ->
    spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
}

private val CardProgressiveBlurSpec = BlurRadiusSpec.verticalGradient(
    stops = listOf(
        BlurStop(fraction = 0.0f, radius = 0.dp),
        BlurStop(fraction = 0.35f, radius = 0.dp),
        BlurStop(fraction = 0.72f, radius = 6.dp),
        BlurStop(fraction = 1.0f, radius = 12.dp)
    )
)

private val CardProgressiveBlurBlock: BlurScope.() -> Unit = {
    blurRadiusSpec = CardProgressiveBlurSpec
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun PromptCard(
    prompt: Prompt,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    isPinned: () -> Boolean = { false },
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    imagesDir: File? = null,
    onCopyClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val resolvedImagesDir = imagesDir ?: remember(context) { File(context.filesDir, "images") }
    val imageModel = remember(prompt.previewImage, resolvedImagesDir) {
        if (prompt.previewImage.isNotBlank()) {
            File(resolvedImagesDir, prompt.previewImage)
        } else {
            null
        }
    }
    val randomImageUrl = remember(prompt.id) {
        val colorSeed = prompt.id.hashCode()
        "https://picsum.photos/seed/$colorSeed/400/300"
    }

    val surfaceContainer = MaterialTheme.colorScheme.surfaceContainer
    val gradientBrush = remember(surfaceContainer) {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.25f to Color.Transparent,
            0.55f to surfaceContainer.copy(alpha = 0.35f),
            0.80f to surfaceContainer.copy(alpha = 0.82f),
            0.94f to surfaceContainer,
            1.0f to surfaceContainer
        )
    }

    val wordCount = remember(prompt.promptText) {
        if (prompt.promptText.isBlank()) 0
        else prompt.promptText.split(Regex("\\s+")).count { it.isNotBlank() }
    }

    val hasCustomImage = prompt.previewImage.isNotBlank()
    val cardShape = remember { SquircleShape(32.dp) }
    val cardTopShape = remember { SquircleShape(topStart = 32.dp, topEnd = 32.dp) }
    val isDualPane = LocalIsDualPane.current
    val activeSharedScope = if (!isDualPane) sharedTransitionScope else null
    val activeAnimatedScope = if (!isDualPane) animatedVisibilityScope else null

    Card(
        modifier = modifier
            .then(
                if (activeSharedScope != null && activeAnimatedScope != null) {
                    with(activeSharedScope) {
                        Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "container-${prompt.id}"),
                            animatedVisibilityScope = activeAnimatedScope,
                            boundsTransform = CardDetailBoundsTransform,
                            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillBounds),
                            clipInOverlayDuringTransition = OverlayClip(cardShape),
                            zIndexInOverlay = 0f
                        )
                    }
                } else {
                    Modifier
                }
            )
                .then(
                    if (onLongClick != null) {
                        Modifier.combinedClickable(
                            onClickLabel = "Open ${prompt.title}",
                            onClick = onClick,
                            onLongClick = onLongClick,
                            onLongClickLabel = if (isPinned()) "Unpin prompt" else "Pin prompt"
                        )
                    } else {
                        Modifier.clickable(
                            onClickLabel = "Open ${prompt.title}",
                            onClick = onClick
                        )
                    }
                ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 2.dp
            ),
            shape = cardShape,
            colors = CardDefaults.cardColors(
                containerColor = surfaceContainer
            )
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(cardTopShape)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (activeSharedScope != null && activeAnimatedScope != null) {
                                    with(activeSharedScope) {
                                        Modifier.sharedBounds(
                                            sharedContentState = rememberSharedContentState(key = "image-${prompt.id}"),
                                            animatedVisibilityScope = activeAnimatedScope,
                                            boundsTransform = CardDetailBoundsTransform,
                                            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                                                ContentScale.FillBounds
                                            ),
                                            clipInOverlayDuringTransition = OverlayClip(cardTopShape),
                                            zIndexInOverlay = 1f
                                        )
                                    }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        AsyncImage(
                            model = if (hasCustomImage) imageModel else randomImageUrl,
                            contentDescription = if (hasCustomImage) prompt.title else "Random placeholder image",
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (hasCustomImage) Modifier.blur(CardProgressiveBlurBlock)
                                    else Modifier
                                ),
                            contentScale = ContentScale.Crop
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(gradientBrush)
                        )
                    }

                    FilledTonalIconButton(
                        onClick = {
                            if (onCopyClick != null) {
                                onCopyClick()
                            } else {
                                val clipboard =
                                    context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("AI Prompt", prompt.promptText)
                                clipboard.setPrimaryClip(clip)
                                scope.launch(Dispatchers.IO) {
                                    PromptRepository.incrementCopyCount(context, prompt.id)
                                }
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        content = {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy prompt text",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )

                    if (isPinned()) {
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
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = prompt.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(25.dp)
                                .basicMarquee()
                                .then(
                                    if (activeSharedScope != null && activeAnimatedScope != null) {
                                        with(activeSharedScope) {
                                            Modifier.sharedBounds(
                                                sharedContentState = rememberSharedContentState(key = "title-${prompt.id}"),
                                                animatedVisibilityScope = activeAnimatedScope,
                                                boundsTransform = CardDetailBoundsTransform,
                                                zIndexInOverlay = 2f
                                            )
                                        }
                                    } else {
                                        Modifier
                                    }
                                ),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = prompt.promptText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                lineHeight = 20.sp
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .then(
                                    if (activeSharedScope != null && activeAnimatedScope != null) {
                                        with(activeSharedScope) {
                                            Modifier.sharedBounds(
                                                sharedContentState = rememberSharedContentState(key = "text-${prompt.id}"),
                                                animatedVisibilityScope = activeAnimatedScope,
                                                boundsTransform = CardDetailBoundsTransform,
                                                zIndexInOverlay = 2f
                                            )
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = prompt.model.iconRes),
                                    contentDescription = prompt.model.displayName,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = prompt.model.displayName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Text(
                            text = "$wordCount words",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun PromptCard(
    prompt: Prompt,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    isPinned: Boolean,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    imagesDir: File? = null,
    onCopyClick: (() -> Unit)? = null
) = PromptCard(
    prompt = prompt,
    onClick = onClick,
    modifier = modifier,
    onLongClick = onLongClick,
    isPinned = { isPinned },
    sharedTransitionScope = sharedTransitionScope,
    animatedVisibilityScope = animatedVisibilityScope,
    imagesDir = imagesDir,
    onCopyClick = onCopyClick
)
