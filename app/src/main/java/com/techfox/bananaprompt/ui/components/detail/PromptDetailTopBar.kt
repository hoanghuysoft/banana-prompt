package com.techfox.bananaprompt.ui.components.detail

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.techfox.bananaprompt.data.Prompt

@Composable
fun PromptDetailTopBar(
    prompt: Prompt?,
    promptId: String?,
    isContentImageVisible: Boolean,
    onBackClick: () -> Unit,
    onShowIngredientClick: () -> Unit,
    onToggleContentImage: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier
) {
    TopAppBar(
        title = {
            with(sharedTransitionScope) {
                Text(
                    text = prompt?.title ?: "Prompt Detail",
                    modifier = Modifier
                        .basicMarquee()
                        .sharedBounds(
                            sharedContentState = rememberSharedContentState(
                                key = "title-${promptId ?: ""}"
                            ),
                            animatedVisibilityScope = animatedVisibilityScope
                        ),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }
        },
        navigationIcon = {
            FilledTonalIconButton(
                onClick = onBackClick,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                content = {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
            )
        },
        modifier = modifier.statusBarsPadding(),
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        actions = {
            if (prompt?.ingredientImage?.isNotBlank() == true) {
                IconButton(onClick = onShowIngredientClick) {
                    Icon(
                        imageVector = Icons.Filled.Restaurant,
                        contentDescription = "Show ingredient image"
                    )
                }
            }
            if (prompt?.previewImage?.isNotBlank() == true) {
                IconButton(onClick = onToggleContentImage) {
                    Icon(
                        imageVector = if (isContentImageVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (isContentImageVisible) "Hide content image" else "Show content image"
                    )
                }
            }
        }
    )
}
