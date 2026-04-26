package com.techfox.bananaprompt.data

import android.content.Context
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.time.LocalDateTime

object PromptRepository {

    private const val PROMPT_FILE_NAME = "prompts.json"
    private const val PINNED_PROMPTS_FILE_NAME = "pinned_prompts.json"

    // Configure Json to be pretty print for easier debugging and ignore unknown keys for forward compatibility
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /**
     * Save prompts to local storage
     */
    fun savePrompts(context: Context, prompts: List<Prompt>) {
        try {
            val file = File(context.filesDir, PROMPT_FILE_NAME)
            val jsonString = json.encodeToString(
                kotlinx.serialization.builtins.ListSerializer(Prompt.serializer()),
                prompts
            )
            file.writeText(jsonString)
        } catch (e: IOException) {
            e.printStackTrace()
            // Handle error (e.g., show a toast or log)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Load prompts from local storage
     */
    fun loadPrompts(context: Context): List<Prompt> {
        return try {
            val file = File(context.filesDir, PROMPT_FILE_NAME)
            if (file.exists()) {
                val jsonString = file.readText()
                if (jsonString.isNotBlank()) {
                    val loadedPrompts = json.decodeFromString(
                        kotlinx.serialization.builtins.ListSerializer(Prompt.serializer()),
                        jsonString
                    )
                    // Clean up and migrate old data
                    loadedPrompts.map { prompt ->
                        var updated = prompt

                        // Remove http/https URLs from previewImage
                        if (updated.previewImage.startsWith("http://") ||
                            updated.previewImage.startsWith("https://")) {
                            updated = updated.copy(previewImage = "")
                        }

                        // Add createdDate if missing
                        if (updated.createdDate.isBlank()) {
                            updated = updated.copy(createdDate = LocalDateTime.now().toString())
                        }

                        updated
                    }
                } else {
                    emptyList()
                }
            } else {
                emptyList()
            }
        } catch (e: IOException) {
            e.printStackTrace()
            emptyList()
        } catch (e: kotlinx.serialization.SerializationException) {
            e.printStackTrace()
            emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    /**
     * Save pinned prompt IDs to local storage
     */
    fun savePinnedPromptIds(context: Context, pinnedIds: Set<String>) {
        try {
            val file = File(context.filesDir, PINNED_PROMPTS_FILE_NAME)
            val jsonString = json.encodeToString(
                kotlinx.serialization.builtins.SetSerializer(String.serializer()),
                pinnedIds
            )
            file.writeText(jsonString)
        } catch (e: IOException) {
            e.printStackTrace()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Load pinned prompt IDs from local storage
     */
    fun loadPinnedPromptIds(context: Context): Set<String> {
        return try {
            val file = File(context.filesDir, PINNED_PROMPTS_FILE_NAME)
            if (file.exists()) {
                val jsonString = file.readText()
                if (jsonString.isNotBlank()) {
                    json.decodeFromString(
                        kotlinx.serialization.builtins.SetSerializer(String.serializer()),
                        jsonString
                    )
                } else {
                    emptySet()
                }
            } else {
                emptySet()
            }
        } catch (e: IOException) {
            e.printStackTrace()
            emptySet()
        } catch (e: kotlinx.serialization.SerializationException) {
            e.printStackTrace()
            emptySet()
        } catch (e: Exception) {
            e.printStackTrace()
            emptySet()
        }
    }

    /**
     * Update an existing prompt
     */
    fun updatePrompt(context: Context, updatedPrompt: Prompt) {
        val prompts = loadPrompts(context).toMutableList()
        val index = prompts.indexOfFirst { it.id == updatedPrompt.id }
        if (index != -1) {
            prompts[index] = updatedPrompt
            savePrompts(context, prompts)
        }
    }

    /**
     * Delete a prompt
     */
    fun deletePrompt(context: Context, promptId: String) {
        val prompts = loadPrompts(context).toMutableList()
        prompts.removeAll { it.id == promptId }
        savePrompts(context, prompts)

        // Also remove from pinned if it was pinned
        val pinnedIds = loadPinnedPromptIds(context).toMutableSet()
        if (pinnedIds.remove(promptId)) {
            savePinnedPromptIds(context, pinnedIds)
        }
    }

    /**
     * Increment copy count for a prompt
     */
    fun incrementCopyCount(context: Context, promptId: String) {
        val prompts = loadPrompts(context).toMutableList()
        val index = prompts.indexOfFirst { it.id == promptId }
        if (index != -1) {
            val prompt = prompts[index]
            prompts[index] = prompt.copy(copyCount = prompt.copyCount + 1)
            savePrompts(context, prompts)
        }
    }

    /**
     * Increment open count for a prompt
     */
    fun incrementOpenCount(context: Context, promptId: String) {
        val prompts = loadPrompts(context).toMutableList()
        val index = prompts.indexOfFirst { it.id == promptId }
        if (index != -1) {
            val prompt = prompts[index]
            prompts[index] = prompt.copy(openCount = prompt.openCount + 1)
            savePrompts(context, prompts)
        }
    }

    /**
     * Get a single prompt by ID
     */
    fun getPromptById(context: Context, promptId: String): Prompt? {
        return loadPrompts(context).firstOrNull { it.id == promptId }
    }
}
