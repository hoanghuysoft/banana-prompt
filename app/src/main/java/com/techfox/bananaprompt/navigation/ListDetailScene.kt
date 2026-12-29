package com.techfox.bananaprompt.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.contains
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

/**
 * Indicates whether the current destination is rendered inside a side-by-side dual-pane [ListDetailScene].
 */
val LocalIsDualPane = compositionLocalOf { false }

/**
 * A [Scene] that displays a list [NavEntry] and a detail [NavEntry] side-by-side in a 45/55 split.
 */
data class ListDetailScene<T : Any>(
    override val key: Any,
    override val previousEntries: List<NavEntry<T>>,
    val listEntry: NavEntry<T>,
    val detailEntry: NavEntry<T>,
) : Scene<T> {
    override val entries: List<NavEntry<T>> = listOf(listEntry, detailEntry)

    override val content: @Composable () -> Unit = {
        CompositionLocalProvider(LocalIsDualPane provides true) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                ) {
                    listEntry.Content()
                }

                VerticalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                Box(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                ) {
                    AnimatedContent(
                        targetState = detailEntry,
                        contentKey = { entry -> entry.contentKey },
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing))
                        },
                        label = "DetailPaneTransition"
                    ) { entry ->
                        entry.Content()
                    }
                }
            }
        }
    }

    object ListKey : NavMetadataKey<Boolean>
    object DetailKey : NavMetadataKey<Boolean>

    companion object {
        fun listPane() = metadata {
            put(ListKey, true)
        }

        fun detailPane() = metadata {
            put(DetailKey, true)
        }
    }
}

@Composable
fun <T : Any> rememberListDetailSceneStrategy(
    isDualPaneWindow: Boolean
): ListDetailSceneStrategy<T> {
    return remember(isDualPaneWindow) {
        ListDetailSceneStrategy(isDualPaneWindow)
    }
}

/**
 * A [SceneStrategy] that returns a [ListDetailScene] when the window supports dual-pane layout
 * and a detail entry sits directly above a list entry.
 */
class ListDetailSceneStrategy<T : Any>(
    private val isDualPaneWindow: Boolean
) : SceneStrategy<T> {

    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        if (!isDualPaneWindow) {
            return null
        }

        val detailEntry = entries.lastOrNull()
            ?.takeIf { it.metadata.contains(ListDetailScene.DetailKey) }
            ?: return null

        val listEntry = entries.dropLast(1).lastOrNull()
            ?.takeIf { it.metadata.contains(ListDetailScene.ListKey) }
            ?: return null

        return ListDetailScene(
            key = listEntry.contentKey,
            previousEntries = entries.dropLast(1),
            listEntry = listEntry,
            detailEntry = detailEntry
        )
    }
}
