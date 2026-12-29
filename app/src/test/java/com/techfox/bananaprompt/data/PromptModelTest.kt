package com.techfox.bananaprompt.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptModelTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun fromId_resolvesKnownAndLegacyValues() {
        assertEquals(PromptModel.GEMINI, PromptModel.fromId("gemini"))
        assertEquals(PromptModel.CHATGPT, PromptModel.fromId("chatgpt"))
        assertEquals(PromptModel.GEMINI, PromptModel.fromId("GEMINI"))
        assertEquals(PromptModel.CHATGPT, PromptModel.fromId("CHATGPT"))
        assertEquals(PromptModel.CHATGPT, PromptModel.fromId(" ChatGPT "))
    }

    @Test
    fun fromId_fallsBackToDefaultForBlankOrUnknown() {
        assertEquals(PromptModel.DEFAULT, PromptModel.fromId(null))
        assertEquals(PromptModel.DEFAULT, PromptModel.fromId(""))
        assertEquals(PromptModel.DEFAULT, PromptModel.fromId("   "))
        assertEquals(PromptModel.DEFAULT, PromptModel.fromId("unknown-model"))
    }

    @Test
    fun jsonSerialization_roundTripsAndHandlesLegacyAndUnknown() {
        val prompt = Prompt(
            id = "p1",
            title = "Test",
            model = PromptModel.CHATGPT,
            promptText = "Hello",
            previewImage = ""
        )
        val encoded = json.encodeToString(prompt)
        assertTrue(encoded.contains("\"model\":\"chatgpt\""))

        val decoded = json.decodeFromString<Prompt>(encoded)
        assertEquals(PromptModel.CHATGPT, decoded.model)

        val geminiPrompt = prompt.copy(model = PromptModel.GEMINI)
        val encodedGeminiModel = json.encodeToString(PromptModel.GEMINI)
        assertEquals("\"gemini\"", encodedGeminiModel)
        val jsonWithDefaults = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        assertTrue(jsonWithDefaults.encodeToString(geminiPrompt).contains("\"model\":\"gemini\""))
        assertEquals(PromptModel.GEMINI, json.decodeFromString<Prompt>(json.encodeToString(geminiPrompt)).model)

        val legacyJson = """{"id":"p2","title":"Legacy","model":"CHATGPT","promptText":"Hi","previewImage":""}"""
        val decodedLegacy = json.decodeFromString<Prompt>(legacyJson)
        assertEquals(PromptModel.CHATGPT, decodedLegacy.model)

        val unknownJson = """{"id":"p3","title":"Future","model":"some_future_model","promptText":"Hi","previewImage":""}"""
        val decodedUnknown = json.decodeFromString<Prompt>(unknownJson)
        assertEquals(PromptModel.DEFAULT, decodedUnknown.model)
    }

    @Test
    fun registry_hasUniqueNonBlankIds() {
        val ids = PromptModel.all.map { it.id }
        assertTrue(ids.all { it.isNotBlank() })
        assertEquals(ids.size, ids.toSet().size)
    }
}
