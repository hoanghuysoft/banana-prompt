package com.techfox.bananaprompt.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * Tracks a monotonically increasing session ID that advances on every `visible: false -> true`
 * transition while staying constant during `visible: true -> false`.
 *
 * Wrapping `rememberLiquidSheetState` + `LiquidSheet` in `key(sessionKey)` gives each open a
 * fresh `GlasmioSheetState` and `GlasmioBottomSheet` instance (avoiding a vendored
 * `GlasmioBottomSheet` lifecycle bug where stale `dismissRequested`, `shown`, `presented`, and
 * anchor state can persist after dismissal and block reopening) while keeping the exiting sheet
 * mounted so its slide-down animation completes normally.
 */
@Composable
fun rememberSheetSessionKey(visible: Boolean): Int {
    val tracker = remember { SheetSessionTracker() }
    return tracker.nextKey(visible)
}

internal class SheetSessionTracker {
    var sessionId: Int = 0
        private set
    private var wasVisible: Boolean = false

    fun nextKey(visible: Boolean): Int {
        if (visible && !wasVisible) {
            sessionId += 1
        }
        wasVisible = visible
        return sessionId
    }
}
