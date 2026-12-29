package com.techfox.bananaprompt.navigation

import androidx.navigation3.runtime.NavKey

/**
 * Handles navigation events (forward, replace, and back) by updating the navigation state.
 */
class Navigator(val state: NavigationState) {
    fun navigate(route: NavKey) {
        when {
            route in state.backStacks.keys -> {
                state.topLevelRoute = route
            }
            route is AppRoute.PromptDetail -> {
                openPromptDetail(route.promptId)
            }
            else -> {
                state.backStacks[state.topLevelRoute]?.add(route)
            }
        }
    }

    fun openPromptDetail(promptId: String) {
        val currentStack = state.backStacks[state.topLevelRoute] ?: return
        val target = AppRoute.PromptDetail(promptId)
        if (currentStack.lastOrNull() == target) return
        if (currentStack.lastOrNull() is AppRoute.PromptDetail) {
            currentStack.removeLastOrNull()
        }
        currentStack.add(target)
    }

    fun replaceWith(route: NavKey) {
        if (route in state.backStacks.keys) {
            state.topLevelRoute = route
        } else {
            val currentStack = state.backStacks[state.topLevelRoute] ?: return
            if (currentStack.size > 1) {
                currentStack.removeLastOrNull()
            }
            currentStack.add(route)
        }
    }

    fun goBack() {
        val currentStack = state.backStacks[state.topLevelRoute]
            ?: error("Stack for ${state.topLevelRoute} not found")
        val currentRoute = currentStack.lastOrNull() ?: return

        if (currentRoute == state.topLevelRoute) {
            state.topLevelRoute = state.startRoute
        } else {
            currentStack.removeLastOrNull()
        }
    }
}
