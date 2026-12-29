package com.techfox.bananaprompt.data.db

import android.content.Context
import android.util.Log
import com.techfox.bananaprompt.data.Ingredient
import com.techfox.bananaprompt.data.Prompt
import io.objectbox.BoxStore
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import androidx.core.content.edit

/**
 * Automatically migrates existing user data from JSON files (prompts.json, pinned_prompts.json, ingredients.json)
 * to ObjectBox on first run, preserving all prompt items, pinned statuses, and ingredients.
 */
object JsonToObjectBoxMigrator {
    private const val TAG = "JsonToOBMigrator"
    private const val PREFS_NAME = "objectbox_migration_prefs"
    private const val KEY_MIGRATED = "migrated_from_json_v1"

    private const val PROMPT_FILE_NAME = "prompts.json"
    private const val PINNED_PROMPTS_FILE_NAME = "pinned_prompts.json"
    private const val INGREDIENT_FILE_NAME = "ingredients.json"

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun migrateIfNeeded(context: Context, boxStore: BoxStore) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_MIGRATED, false)) {
            return
        }

        val promptFile = File(context.filesDir, PROMPT_FILE_NAME)
        val pinnedFile = File(context.filesDir, PINNED_PROMPTS_FILE_NAME)
        val ingredientFile = File(context.filesDir, INGREDIENT_FILE_NAME)

        val hasAnyFile = promptFile.exists() || pinnedFile.exists() || ingredientFile.exists()

        if (!hasAnyFile) {
            prefs.edit { putBoolean(KEY_MIGRATED, true) }
            return
        }

        try {
            boxStore.runInTx {
                migratePrompts(context, boxStore, promptFile, pinnedFile)
                migrateIngredients(context, boxStore, ingredientFile)
            }

            prefs.edit { putBoolean(KEY_MIGRATED, true) }
            Log.i(TAG, "Successfully migrated JSON storage to ObjectBox.")
        } catch (e: Exception) {
            Log.e(TAG, "Error migrating JSON storage to ObjectBox", e)
        }
    }

    private fun migratePrompts(
        context: Context,
        boxStore: BoxStore,
        promptFile: File,
        pinnedFile: File
    ) {
        val promptBox = boxStore.boxFor(PromptEntity::class.java)
        if (promptBox.count() > 0) return

        val pinnedIds = if (pinnedFile.exists()) {
            try {
                val text = pinnedFile.readText()
                if (text.isNotBlank()) {
                    json.decodeFromString(SetSerializer(String.serializer()), text)
                } else emptySet()
            } catch (e: Exception) {
                Log.w(TAG, "Failed reading pinned prompts during migration", e)
                emptySet()
            }
        } else emptySet()

        if (promptFile.exists()) {
            try {
                val text = promptFile.readText()
                if (text.isNotBlank()) {
                    val loadedPrompts = json.decodeFromString(ListSerializer(Prompt.serializer()), text)
                    val entities = loadedPrompts.map { prompt ->
                        var p = prompt
                        if (p.previewImage.startsWith("http://") || p.previewImage.startsWith("https://")) {
                            p = p.copy(previewImage = "")
                        }
                        if (p.createdDate.isBlank()) {
                            p = p.copy(createdDate = LocalDateTime.now().toString())
                        }
                        val millis = try {
                            LocalDateTime.parse(p.createdDate).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        } catch (_: Exception) {
                            System.currentTimeMillis()
                        }
                        p.toEntity(
                            id = 0,
                            isPinned = pinnedIds.contains(p.id),
                            createdAtMillis = millis
                        )
                    }
                    if (entities.isNotEmpty()) {
                        promptBox.put(entities)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed reading prompts.json during migration", e)
            }
        }
    }

    private fun migrateIngredients(context: Context, boxStore: BoxStore, ingredientFile: File) {
        val ingredientBox = boxStore.boxFor(IngredientEntity::class.java)
        if (ingredientBox.count() > 0) return

        if (ingredientFile.exists()) {
            try {
                val text = ingredientFile.readText()
                if (text.isNotBlank()) {
                    val loaded = json.decodeFromString(ListSerializer(Ingredient.serializer()), text)
                    val entities = loaded.mapIndexed { index, ing ->
                        ing.toEntity(
                            id = 0,
                            createdAtMillis = System.currentTimeMillis() - (index * 1000L)
                        )
                    }
                    if (entities.isNotEmpty()) {
                        ingredientBox.put(entities)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed reading ingredients.json during migration", e)
            }
        }
    }
}
