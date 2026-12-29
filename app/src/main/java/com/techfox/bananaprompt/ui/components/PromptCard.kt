package com.techfox.bananaprompt.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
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
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.icons.SfIcon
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

    Box(
        modifier = modifier
            .clip(cardShape)
            .background(cardColor)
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

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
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
                    contentAlignment = Alignment.Center,
                ) {
                    SfIcon("doc.on.doc", "Copy prompt text", tint = Color.White, size = 15.dp)
                }

                if (isPinned()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .clip(CircleShape)
                            .background(glassColors.accent.copy(alpha = 0.9f))
                            .padding(7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        SfIcon("pin", "Pinned", tint = Color.White, size = 13.dp)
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
                        style = IosTypography.headline.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.1).sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = glassColors.content,
                    )

                    Text(
                        text = prompt.promptText,
                        style = IosTypography.footnote.copy(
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
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(glassColors.content.copy(alpha = if (glassColors.isDark) 0.10f else 0.06f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Image(
                            painter = painterResource(id = prompt.model.iconRes),
                            contentDescription = prompt.model.displayName,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = prompt.model.displayName,
                            style = IosTypography.caption1.copy(
                                fontWeight = FontWeight.Medium,
                            ),
                            color = glassColors.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = "$wordCount words",
                        style = IosTypography.caption1,
                        color = glassColors.secondaryContent,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
