package com.techfox.bananaprompt.data.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenAiCompatibleClientTest {

    @Test
    fun normalizeBaseUrl_handlesCanonicalAndPastedEndpoints() {
        assertEquals(
            "https://api.openai.com/v1",
            OpenAiCompatibleClient.normalizeBaseUrl("https://api.openai.com"),
        )
        assertEquals(
            "https://api.openai.com/v1",
            OpenAiCompatibleClient.normalizeBaseUrl("  https://api.openai.com/  "),
        )
        assertEquals(
            "https://api.openai.com/v1",
            OpenAiCompatibleClient.normalizeBaseUrl("https://api.openai.com/v1/"),
        )
        assertEquals(
            "https://api.openai.com/v1",
            OpenAiCompatibleClient.normalizeBaseUrl("https://api.openai.com/v1/chat/completions"),
        )
        assertEquals(
            "https://openrouter.ai/api/v1",
            OpenAiCompatibleClient.normalizeBaseUrl("https://openrouter.ai/api/v1/models"),
        )
        assertEquals(
            "https://api.groq.com/openai/v1",
            OpenAiCompatibleClient.normalizeBaseUrl("https://api.groq.com/openai/v1"),
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/openai",
            OpenAiCompatibleClient.normalizeBaseUrl("https://generativelanguage.googleapis.com/v1beta/openai/"),
        )
        assertEquals(
            "http://192.168.1.50:11434/v1",
            OpenAiCompatibleClient.normalizeBaseUrl("http://192.168.1.50:11434"),
        )
    }

    @Test(expected = AiProviderException::class)
    fun normalizeBaseUrl_rejectsBlankUrl() {
        OpenAiCompatibleClient.normalizeBaseUrl("   ")
    }

    @Test(expected = AiProviderException::class)
    fun normalizeBaseUrl_rejectsNonHttpScheme() {
        OpenAiCompatibleClient.normalizeBaseUrl("ftp://example.com/v1")
    }

    @Test
    fun displayHost_extractsHostName() {
        assertEquals(
            "api.openai.com",
            OpenAiCompatibleClient.displayHost("https://api.openai.com/v1"),
        )
        assertEquals(
            "openrouter.ai",
            OpenAiCompatibleClient.displayHost("https://openrouter.ai/api/v1/chat/completions"),
        )
    }

    @Test
    fun parseModelsResponse_parsesDeduplicatesAndSorts() {
        val raw = """
            {
              "object": "list",
              "data": [
                {"id": "gpt-4o-mini", "owned_by": "openai"},
                {"id": "claude-3.5", "display_name": "Claude 3.5", "description": "Anthropic model"},
                {"id": "gpt-4o-mini", "owned_by": "duplicate"}
              ]
            }
        """.trimIndent()

        val models = OpenAiCompatibleClient.parseModelsResponse(raw)
        assertEquals(2, models.size)
        assertEquals("claude-3.5", models[0].id)
        assertEquals("Claude 3.5", models[0].displayName)
        assertEquals("Anthropic model", models[0].description)
        assertEquals("gpt-4o-mini", models[1].id)
        assertEquals("gpt-4o-mini", models[1].displayName)
        assertEquals("openai", models[1].description)
    }

    @Test
    fun parseModelsResponse_supportsBareArray() {
        val raw = """[{"id":"llama3.2","name":"Llama 3.2"}]"""
        val models = OpenAiCompatibleClient.parseModelsResponse(raw)
        assertEquals(1, models.size)
        assertEquals("llama3.2", models[0].id)
        assertEquals("Llama 3.2", models[0].displayName)
    }

    @Test
    fun parseChatCompletionResponse_supportsStringAndArrayContent() {
        val stringReply = """
            {"choices":[{"message":{"role":"assistant","content":"  Neon Rain Samurai  "}}]}
        """.trimIndent()
        assertEquals(
            "Neon Rain Samurai",
            OpenAiCompatibleClient.parseChatCompletionResponse(stringReply, requireNonBlank = true),
        )

        val arrayReply = """
            {"choices":[{"message":{"role":"assistant","content":[{"type":"text","text":"Golden "},{"type":"text","text":"Hour"}]}}]}
        """.trimIndent()
        assertEquals(
            "Golden Hour",
            OpenAiCompatibleClient.parseChatCompletionResponse(arrayReply, requireNonBlank = true),
        )

        val emptyReply = """{"choices":[{"message":{"role":"assistant","content":""}}]}"""
        assertEquals(
            "",
            OpenAiCompatibleClient.parseChatCompletionResponse(emptyReply, requireNonBlank = false),
        )
    }

    @Test(expected = AiProviderException::class)
    fun parseChatCompletionResponse_rejectsEmptyWhenRequired() {
        val emptyReply = """{"choices":[{"message":{"role":"assistant","content":"   "}}]}"""
        OpenAiCompatibleClient.parseChatCompletionResponse(emptyReply, requireNonBlank = true)
    }

    @Test
    fun extractErrorMessage_parsesOpenAiErrorFormats() {
        val nested = """{"error":{"message":"Incorrect API key provided","type":"invalid_request_error"}}"""
        assertEquals(
            "HTTP 401: Incorrect API key provided",
            OpenAiCompatibleClient.extractErrorMessage(401, nested),
        )

        val plain = """{"message":"Model not found"}"""
        assertEquals(
            "HTTP 404: Model not found",
            OpenAiCompatibleClient.extractErrorMessage(404, plain),
        )

        val text = "Service temporarily unavailable"
        val result = OpenAiCompatibleClient.extractErrorMessage(503, text)
        assertTrue(result.contains("HTTP 503"))
        assertTrue(result.contains("Service temporarily unavailable"))
    }
}
