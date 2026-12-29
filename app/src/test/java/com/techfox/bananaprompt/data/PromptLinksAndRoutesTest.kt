package com.techfox.bananaprompt.data

import com.techfox.bananaprompt.data.db.decodeIdList
import com.techfox.bananaprompt.data.db.encodeIdList
import com.techfox.bananaprompt.navigation.AppPage
import com.techfox.bananaprompt.navigation.AppRoutes
import org.junit.Assert.assertEquals
import org.junit.Test

class PromptLinksAndRoutesTest {

    @Test
    fun encodeAndDecodeIdList_roundTripsAndDeduplicates() {
        val encoded = encodeIdList(listOf("ing-1", "  ing-2 ", "ing-1", "", "   "))
        val decoded = decodeIdList(encoded)
        assertEquals(listOf("ing-1", "ing-2"), decoded)
    }

    @Test
    fun decodeIdList_handlesBlankAndCorruptInput() {
        assertEquals(emptyList<String>(), decodeIdList(null))
        assertEquals(emptyList<String>(), decodeIdList(""))
        assertEquals(emptyList<String>(), decodeIdList("not-json"))
    }

    @Test
    fun appRoutes_supportsOutfitsTabAndDetailStack() {
        val routes = AppRoutes()
            .select(AppPage.Outfits)
        assertEquals(AppPage.Outfits, routes.tab)
        assertEquals(listOf(AppPage.Outfits), routes.path)

        val pushed = routes.push(AppPage.PromptDetail("p1"))
        assertEquals(listOf(AppPage.Outfits, AppPage.PromptDetail("p1")), pushed.path)

        val popped = pushed.back()
        assertEquals(listOf(AppPage.Outfits), popped.path)
    }
}
