package com.techfox.bananaprompt.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class SheetSessionTrackerTest {

    @Test
    fun nextKey_incrementsOnlyOnHiddenToVisibleTransition() {
        val tracker = SheetSessionTracker()

        // Initially hidden
        assertEquals(0, tracker.nextKey(false))
        assertEquals(0, tracker.nextKey(false))

        // First open
        assertEquals(1, tracker.nextKey(true))
        assertEquals(1, tracker.nextKey(true))

        // Dismissing keeps the current session alive for exit animation
        assertEquals(1, tracker.nextKey(false))
        assertEquals(1, tracker.nextKey(false))

        // Second open creates a fresh session
        assertEquals(2, tracker.nextKey(true))
        assertEquals(2, tracker.nextKey(true))

        // Dismiss and reopen again
        assertEquals(2, tracker.nextKey(false))
        assertEquals(3, tracker.nextKey(true))
    }

    @Test
    fun nextKey_startsAtOneWhenInitiallyVisible() {
        val tracker = SheetSessionTracker()
        assertEquals(1, tracker.nextKey(true))
        assertEquals(1, tracker.nextKey(true))
        assertEquals(1, tracker.nextKey(false))
        assertEquals(2, tracker.nextKey(true))
    }
}
