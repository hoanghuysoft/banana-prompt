package com.techfox.bananaprompt.navigation

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.net.URLEncoder

sealed class AppRoute {
    object Home : AppRoute()
    object Search : AppRoute()
    object Ingredient : AppRoute()
    object Settings : AppRoute()
    object AddPrompt : AppRoute()
    data class PromptDetail(val promptId: String) : AppRoute()
    data class EditPrompt(val promptId: String) : AppRoute()
}

fun AppRoute.toRouteString(): String {
    return when (this) {
        is AppRoute.Home -> "home"
        is AppRoute.Search -> "search"
        is AppRoute.Ingredient -> "ingredient"
        is AppRoute.Settings -> "settings"
        is AppRoute.AddPrompt -> "add_prompt"
        is AppRoute.PromptDetail -> {
            val encodedId = URLEncoder.encode(promptId, "UTF-8")
            "prompt_detail/$encodedId"
        }
        is AppRoute.EditPrompt -> {
            val encodedId = URLEncoder.encode(promptId, "UTF-8")
            "edit_prompt/$encodedId"
        }
    }
}

sealed class NavigationEvent {
    data class NavigateTo(val route: AppRoute) : NavigationEvent()
    data class ReplaceWith(val route: AppRoute) : NavigationEvent()
    object PopBackStack : NavigationEvent()
}

object GlobalNavigator {
    private val _navigationEvents = MutableSharedFlow<NavigationEvent>(
        extraBufferCapacity = 64
    )
    val navigationEvents: SharedFlow<NavigationEvent> = _navigationEvents.asSharedFlow()

    fun navigateTo(route: AppRoute) {
        _navigationEvents.tryEmit(NavigationEvent.NavigateTo(route))
    }

    fun replaceWith(route: AppRoute) {
        _navigationEvents.tryEmit(NavigationEvent.ReplaceWith(route))
    }

    fun popBackStack() {
        _navigationEvents.tryEmit(NavigationEvent.PopBackStack)
    }
}
