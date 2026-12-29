package com.techfox.bananaprompt.ui.components.detail

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.rounded.Close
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
import com.techfox.bananaprompt.navigation.LocalIsDualPane

@Composable
fun PromptDetailTopBar(
    prompt: Prompt?,
    promptId: String?,
    isContentImageVisible: Boolean,
    onBackClick: () -> Unit,
    onShowIngredientClick: () -> Unit,
    onToggleContentImage: () -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    modifier: Modifier = Modifier
) {
    val isDualPane = LocalIsDualPane.current
    val activeSharedScope = if (!isDualPane) sharedTransitionScope else null
    val activeAnimatedScope = if (!isDualPane) animatedVisibilityScope else null
    TopAppBar(
        title = {
            Text(
                text = prompt?.title ?: "Prompt Detail",
                modifier = Modifier
                    .basicMarquee()
                    .then(
                        if (activeSharedScope != null && activeAnimatedScope != null) {
                            with(activeSharedScope) {
                                Modifier
                                    .sharedBounds(
                                        sharedContentState = rememberSharedContentState(
                                            key = "title-${promptId ?: ""}"
                                        ),
                                        animatedVisibilityScope = activeAnimatedScope,
                                        boundsTransform = BoundsTransform { _, _ ->
                                            spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                                        },
                                        zIndexInOverlay = 2f
                                    )
                                    .skipToLookaheadSize()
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
            )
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
                        imageVector = if (isDualPane) Icons.Rounded.Close else Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (isDualPane) "Close detail" else "Back"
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
