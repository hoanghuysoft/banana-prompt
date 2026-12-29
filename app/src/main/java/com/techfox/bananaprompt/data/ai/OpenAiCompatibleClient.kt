package com.techfox.bananaprompt.data.ai

import androidx.compose.runtime.Immutable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

const val DEFAULT_AI_BASE_URL = "https://api.openai.com/v1"
const val DEFAULT_AI_MODEL_NAME = "gpt-4o-mini"

@Immutable
data class AiProviderConfig(
    val baseUrl: String = DEFAULT_AI_BASE_URL,
    val apiKey: String = "",
    val modelName: String = "",
)

@Immutable
data class AiModelOption(
    val id: String,
    val displayName: String,
    val description: String = "",
)

class AiProviderException(
    message: String,
    val statusCode: Int? = null,
    cause: Throwable? = null,
) : IOException(message, cause)

object OpenAiCompatibleClient {

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Normalizes an OpenAI-compatible API base URL:
     * - trims whitespace and trailing slashes
     * - strips trailing `/chat/completions` or `/models` if pasted in full
     * - appends `/v1` when only a bare origin (no path segment) is provided
     * - verifies the scheme is http or https with a non-blank host
     */
    fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isBlank()) {
            throw AiProviderException("Enter a Base URL (e.g. $DEFAULT_AI_BASE_URL).")
        }

        val uri = try {
            URI(trimmed)
        } catch (e: Exception) {
            throw AiProviderException("Invalid Base URL format.", cause = e)
        }

        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") {
            throw AiProviderException("Base URL must start with https:// or http://.")
        }
        if (uri.host.isNullOrBlank()) {
            throw AiProviderException("Base URL must include a valid host name.")
        }

        val rawPath = uri.rawPath.orEmpty().trimEnd('/')
        val cleanedPath = when {
            rawPath.endsWith("/chat/completions") -> rawPath.removeSuffix("/chat/completions")
            rawPath.endsWith("/models") -> rawPath.removeSuffix("/models")
            else -> rawPath
        }.trimEnd('/')

        val finalPath = if (cleanedPath.isEmpty()) "/v1" else cleanedPath
        val authority = uri.rawAuthority
        return "$scheme://$authority$finalPath"
    }

    /**
     * Extracts a short host label for display in Settings (e.g. `api.openai.com`).
     */
    fun displayHost(baseUrl: String): String {
        return try {
            val uri = URI(normalizeBaseUrl(baseUrl))
            uri.host ?: baseUrl.trim()
        } catch (_: Exception) {
            baseUrl.trim()
        }
    }

    /**
     * Lists models via `GET {baseUrl}/models`.
     * Sends `Authorization: Bearer <apiKey>` only when `apiKey` is non-blank.
     */
    fun fetchModels(baseUrl: String, apiKey: String): List<AiModelOption> {
        val normalized = normalizeBaseUrl(baseUrl)
        val endpoint = "$normalized/models"
        val response = executeRequest(
            url = endpoint,
            method = "GET",
            apiKey = apiKey,
            body = null,
        )
        if (response.code !in 200..299) {
            throw AiProviderException(
                extractErrorMessage(response.code, response.body),
                statusCode = response.code,
            )
        }
        return parseModelsResponse(response.body)
    }

    /**
     * Tests the endpoint & model via a minimal `POST {baseUrl}/chat/completions` call.
     * Throws [AiProviderException] if the endpoint, key, or model fails.
     * Returns the assistant reply preview text (or `"OK"` if reply content is empty on a valid 2xx choice).
     */
    fun testConnection(baseUrl: String, apiKey: String, modelName: String): String {
        val normalized = normalizeBaseUrl(baseUrl)
        val cleanedModel = modelName.trim()
        if (cleanedModel.isBlank()) {
            throw AiProviderException("Enter or select a model ID before testing.")
        }

        val payload = buildChatCompletionPayload(
            modelName = cleanedModel,
            userPrompt = "Reply with OK.",
        )
        val response = executeRequest(
            url = "$normalized/chat/completions",
            method = "POST",
            apiKey = apiKey,
            body = payload,
        )
        if (response.code !in 200..299) {
            throw AiProviderException(
                extractErrorMessage(response.code, response.body),
                statusCode = response.code,
            )
        }

        val parsed = parseChatCompletionResponse(response.body, requireNonBlank = false)
        return parsed.ifBlank { "OK" }
    }

    /**
     * Sends a single-turn user prompt to `POST {baseUrl}/chat/completions`.
     */
    fun generateChatCompletion(config: AiProviderConfig, prompt: String): String {
        val normalized = normalizeBaseUrl(config.baseUrl)
        val cleanedModel = config.modelName.trim()
        if (cleanedModel.isBlank()) {
            throw AiProviderException("No model configured in AI Provider settings.")
        }

        val payload = buildChatCompletionPayload(
            modelName = cleanedModel,
            userPrompt = prompt,
        )
        val response = executeRequest(
            url = "$normalized/chat/completions",
            method = "POST",
            apiKey = config.apiKey,
            body = payload,
        )
        if (response.code !in 200..299) {
            throw AiProviderException(
                extractErrorMessage(response.code, response.body),
                statusCode = response.code,
            )
        }
        return parseChatCompletionResponse(response.body, requireNonBlank = true)
    }

    internal fun buildChatCompletionPayload(modelName: String, userPrompt: String): String {
        val message = JsonObject(
            mapOf(
                "role" to JsonPrimitive("user"),
                "content" to JsonPrimitive(userPrompt),
            )
        )
        val root = JsonObject(
            mapOf(
                "model" to JsonPrimitive(modelName),
                "messages" to JsonArray(listOf(message)),
            )
        )
        return root.toString()
    }

    internal fun parseModelsResponse(rawBody: String): List<AiModelOption> {
        val root = try {
            json.parseToJsonElement(rawBody)
        } catch (e: Exception) {
            throw AiProviderException("Invalid JSON response from /models.", cause = e)
        }

        val items: JsonArray = when (root) {
            is JsonObject -> root["data"] as? JsonArray
                ?: throw AiProviderException("Unexpected /models response: missing \"data\" array.")
            is JsonArray -> root
            else -> throw AiProviderException("Unexpected /models response format.")
        }

        val options = mutableListOf<AiModelOption>()
        for (element in items) {
            val obj = element as? JsonObject ?: continue
            val id = obj["id"]?.asStringOrNull()?.trim().orEmpty()
            if (id.isBlank()) continue
            val displayName = obj["display_name"]?.asStringOrNull()?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: obj["name"]?.asStringOrNull()?.trim()?.takeIf { it.isNotBlank() }
                ?: id
            val description = obj["description"]?.asStringOrNull()?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: obj["owned_by"]?.asStringOrNull()?.trim().orEmpty()
            options.add(
                AiModelOption(
                    id = id,
                    displayName = displayName,
                    description = description,
                )
            )
        }

        return options
            .distinctBy { it.id }
            .sortedBy { it.id.lowercase() }
    }

    internal fun parseChatCompletionResponse(rawBody: String, requireNonBlank: Boolean): String {
        val root = try {
            json.parseToJsonElement(rawBody).jsonObject
        } catch (e: Exception) {
            throw AiProviderException("Invalid JSON response from /chat/completions.", cause = e)
        }

        val choices = root["choices"] as? JsonArray
        if (choices.isNullOrEmpty()) {
            throw AiProviderException("Endpoint response contained no completion choices.")
        }

        val firstChoice = choices[0] as? JsonObject
            ?: throw AiProviderException("Unexpected completion choice format.")
        val message = firstChoice["message"] as? JsonObject
        val contentElement = message?.get("content")
        val text = extractContentText(contentElement).trim()

        if (requireNonBlank && text.isBlank()) {
            throw AiProviderException("Model returned an empty response.")
        }
        return text
    }

    private fun extractContentText(element: JsonElement?): String {
        if (element == null) return ""
        return when (element) {
            is JsonPrimitive -> element.contentOrNull.orEmpty()
            is JsonArray -> element.mapNotNull { part ->
                when (part) {
                    is JsonPrimitive -> part.contentOrNull
                    is JsonObject -> part["text"]?.asStringOrNull()
                    else -> null
                }
            }.joinToString(separator = "")
            else -> ""
        }
    }

    internal fun extractErrorMessage(statusCode: Int, rawBody: String): String {
        val trimmed = rawBody.trim()
        if (trimmed.isNotEmpty()) {
            val parsed = runCatching {
                val obj = json.parseToJsonElement(trimmed).jsonObject
                when (val error = obj["error"]) {
                    is JsonObject -> error["message"]?.asStringOrNull()
                    is JsonPrimitive -> error.contentOrNull
                    else -> null
                } ?: obj["message"]?.asStringOrNull()
            }.getOrNull()?.trim()

            if (!parsed.isNullOrBlank()) {
                return "HTTP $statusCode: $parsed"
            }
            val snippet = trimmed.replace(Regex("\\s+"), " ").take(180)
            return "HTTP $statusCode: $snippet"
        }
        return "HTTP $statusCode from endpoint."
    }

    private fun JsonElement.asStringOrNull(): String? {
        return (this as? JsonPrimitive)?.contentOrNull
    }

    private data class HttpResponse(val code: Int, val body: String)

    private fun executeRequest(
        url: String,
        method: String,
        apiKey: String,
        body: String?,
    ): HttpResponse {
        val connection = try {
            URL(url).openConnection() as HttpURLConnection
        } catch (e: Exception) {
            throw AiProviderException("Could not open connection to $url.", cause = e)
        }

        return try {
            connection.requestMethod = method
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/json")
            val trimmedKey = apiKey.trim()
            if (trimmedKey.isNotEmpty()) {
                connection.setRequestProperty("Authorization", "Bearer $trimmedKey")
            }

            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                val bytes = body.toByteArray(Charsets.UTF_8)
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.outputStream.use { out ->
                    out.write(bytes)
                    out.flush()
                }
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResponse(code = code, body = responseText)
        } catch (e: AiProviderException) {
            throw e
        } catch (e: IOException) {
            val msg = e.message.orEmpty()
            if (msg.contains("CLEARTEXT communication", ignoreCase = true)) {
                throw AiProviderException(
                    "HTTP (cleartext) connections are blocked by Android security policy. Use an https:// endpoint.",
                    cause = e,
                )
            }
            throw AiProviderException(
                msg.ifBlank { "Network error connecting to endpoint." },
                cause = e,
            )
        } finally {
            connection.disconnect()
        }
    }
}
