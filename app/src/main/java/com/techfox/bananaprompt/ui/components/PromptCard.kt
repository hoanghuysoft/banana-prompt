package com.techfox.bananaprompt.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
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
import io.github.neoruaa.glasmio.core.LocalGlassColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import sv.lib.squircleshape.SquircleShape
import java.io.File

private val CardProgressiveBlurSpec = BlurRadiusSpec.verticalGradient(
    stops = listOf(
        BlurStop(fraction = 0.0f, radius = 0.dp),
        BlurStop(fraction = 0.35f, radius = 0.dp),
        BlurStop(fraction = 0.72f, radius = 6.dp),
        BlurStop(fraction = 1.0f, radius = 12.dp),
    )
)

private val CardProgressiveBlurBlock: BlurScope.() -> Unit = {
    blurRadiusSpec = CardProgressiveBlurSpec
}

@Composable
fun PromptCard(
    prompt: Prompt,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    isPinned: () -> Boolean = { false },
    imagesDir: File? = null,
    onCopyClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val glassColors = LocalGlassColors.current

    val resolvedImagesDir = imagesDir ?: remember(context) { File(context.filesDir, "images") }
    val imageModel = remember(prompt.previewImage, resolvedImagesDir) {
        if (prompt.previewImage.isNotBlank()) File(resolvedImagesDir, prompt.previewImage) else null
    }
    val randomImageUrl = remember(prompt.id) {
        "https://picsum.photos/seed/${prompt.id.hashCode()}/400/300"
    }

    val cardColor = glassColors.elevatedBackground
    val gradientBrush = remember(cardColor) {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.30f to Color.Transparent,
            0.60f to cardColor.copy(alpha = 0.38f),
            0.84f to cardColor.copy(alpha = 0.85f),
            0.96f to cardColor,
            1.0f to cardColor,
        )
    }

    val wordCount = remember(prompt.promptText) {
        if (prompt.promptText.isBlank()) 0
        else prompt.promptText.split(Regex("\\s+")).count { it.isNotBlank() }
    }

    val hasCustomImage = prompt.previewImage.isNotBlank()
    val cardShape = remember { SquircleShape(26.dp) }
    val cardTopShape = remember { SquircleShape(topStart = 26.dp, topEnd = 26.dp) }

    Surface(
        modifier = modifier
            .clip(cardShape)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        onClickLabel = "Open ${prompt.title}",
                        onClick = onClick,
                        onLongClick = onLongClick,
                        onLongClickLabel = if (isPinned()) "Unpin prompt" else "Pin prompt",
                    )
                } else {
                    Modifier.clickable(
                        onClickLabel = "Open ${prompt.title}",
                        onClick = onClick,
                    )
                }
            ),
        shape = cardShape,
        color = cardColor,
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.05f)
                    .clip(cardTopShape),
            ) {
                AsyncImage(
                    model = if (hasCustomImage) imageModel else randomImageUrl,
                    contentDescription = if (hasCustomImage) prompt.title else "Random placeholder image",
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (hasCustomImage) Modifier.blur(CardProgressiveBlurBlock) else Modifier),
                    contentScale = ContentScale.Crop,
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(gradientBrush),
                )

                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (onCopyClick != null) {
                                onCopyClick()
                            } else {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("AI Prompt", prompt.promptText))
                                scope.launch(Dispatchers.IO) {
                                    PromptRepository.incrementCopyCount(context, prompt.id)
                                }
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy prompt text",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                if (isPinned()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        shape = CircleShape,
                        color = glassColors.accent.copy(alpha = 0.9f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = "Pinned",
                            tint = Color.White,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(14.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.95f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = prompt.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.1).sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = glassColors.content,
                    )

                    Text(
                        text = prompt.promptText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 17.sp,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = glassColors.secondaryContent,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = glassColors.content.copy(alpha = if (glassColors.isDark) 0.10f else 0.06f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                painter = painterResource(id = prompt.model.iconRes),
                                contentDescription = prompt.model.displayName,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = prompt.model.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = glassColors.content,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = "$wordCount words",
                        style = MaterialTheme.typography.labelSmall,
                        color = glassColors.secondaryContent,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
