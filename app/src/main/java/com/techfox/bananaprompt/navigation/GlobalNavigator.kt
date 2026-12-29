package com.techfox.bananaprompt.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute : NavKey {
    @Serializable data object Home : AppRoute
    @Serializable data object Search : AppRoute
    @Serializable data object Ingredient : AppRoute
    @Serializable data object Settings : AppRoute
    @Serializable data object AddPrompt : AppRoute
    @Serializable data class PromptDetail(val promptId: String) : AppRoute
    @Serializable data class EditPrompt(val promptId: String) : AppRoute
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
