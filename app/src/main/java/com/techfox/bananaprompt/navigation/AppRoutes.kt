package com.techfox.bananaprompt.navigation

import androidx.compose.runtime.Immutable
import java.io.Serializable

@Immutable
sealed interface AppPage : Serializable {
    val label: String

    data object Home : AppPage {
        override val label: String = "Banana"
    }

    data object Ingredients : AppPage {
        override val label: String = "Ingredients"
    }

    data object Outfits : AppPage {
        override val label: String = "Outfits"
    }

    data object Settings : AppPage {
        override val label: String = "Settings"
    }

    data object Search : AppPage {
        override val label: String = "Search"
    }

    data class PromptDetail(val promptId: String) : AppPage {
        override val label: String = "Prompt"
    }

    data object AddPrompt : AppPage {
        override val label: String = "New Prompt"
    }

    data class EditPrompt(val promptId: String) : AppPage {
        override val label: String = "Edit Prompt"
    }
}

val AppRootTabs: Set<AppPage> = setOf(AppPage.Home, AppPage.Ingredients, AppPage.Outfits, AppPage.Settings)

/**
 * Mirrors LiquidDroid gallery's GalleryRoutes: Search keeps its own overlay stack so closing
 * Search reveals the exact tab and detail screen that launched it. Each root tab preserves its
 * own detail stack.
 */
@Immutable
data class AppRoutes(
    val tab: AppPage = AppPage.Home,
    private val home: List<AppPage> = listOf(AppPage.Home),
    private val ingredients: List<AppPage> = listOf(AppPage.Ingredients),
    private val outfits: List<AppPage> = listOf(AppPage.Outfits),
    private val settings: List<AppPage> = listOf(AppPage.Settings),
    private val search: List<AppPage> = emptyList(),
) : Serializable {
    val path: List<AppPage>
        get() = when {
            search.isNotEmpty() -> search
            tab == AppPage.Home -> home
            tab == AppPage.Ingredients -> ingredients
            tab == AppPage.Outfits -> outfits
            else -> settings
        }

    fun select(target: AppPage): AppRoutes {
        if (target == AppPage.Search) return copy(search = listOf(AppPage.Search))
        if (search.isEmpty() && tab == target) {
            return when (target) {
                AppPage.Home -> copy(home = listOf(AppPage.Home))
                AppPage.Ingredients -> copy(ingredients = listOf(AppPage.Ingredients))
                AppPage.Outfits -> copy(outfits = listOf(AppPage.Outfits))
                AppPage.Settings -> copy(settings = listOf(AppPage.Settings))
                else -> this
            }
        }
        return copy(tab = target, search = emptyList())
    }

    fun push(target: AppPage): AppRoutes {
        if (target == AppPage.Search) return select(target)
        val current = path
        if (current.lastOrNull() == target) return this
        return when {
            search.isNotEmpty() -> copy(search = search + target)
            tab == AppPage.Home -> copy(home = home + target)
            tab == AppPage.Ingredients -> copy(ingredients = ingredients + target)
            tab == AppPage.Outfits -> copy(outfits = outfits + target)
            else -> copy(settings = settings + target)
        }
    }

    fun back(): AppRoutes = when {
        path.size > 1 -> backTo(path.dropLast(1))
        search.isNotEmpty() -> copy(search = emptyList())
        tab != AppPage.Home -> select(AppPage.Home)
        else -> this
    }

    fun backTo(prefix: List<AppPage>): AppRoutes {
        if (prefix.isEmpty() || prefix.size >= path.size || prefix != path.take(prefix.size)) {
            return this
        }
        return when {
            search.isNotEmpty() -> copy(search = prefix)
            tab == AppPage.Home -> copy(home = prefix)
            tab == AppPage.Ingredients -> copy(ingredients = prefix)
            tab == AppPage.Outfits -> copy(outfits = prefix)
            else -> copy(settings = prefix)
        }
    }
}

internal fun changesTab(owner: AppPage, from: AppPage, to: AppPage): Boolean {
    if (owner == AppPage.Search || from == to) return false
    return from in AppRootTabs && to in AppRootTabs
}
