@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.techfox.bananaprompt.data

import android.content.Context
import com.techfox.bananaprompt.data.db.AppDatabase
import com.techfox.bananaprompt.data.db.PromptEntity_
import com.techfox.bananaprompt.data.db.encodeIdList
import com.techfox.bananaprompt.data.db.toEntity
import com.techfox.bananaprompt.data.db.toPrompt
import io.objectbox.kotlin.toFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * ObjectBox-backed repository for prompts and pinned prompt state.
 */
object PromptRepository {

    /**
     * Save/sync prompts to ObjectBox storage in a single transaction.
     */
    fun savePrompts(context: Context, prompts: List<Prompt>) {
        val db = AppDatabase.getInstance(context)
        val box = db.promptBox
        db.boxStore.runInTx {
            val existingByUuid = box.all.associateBy { it.uuid }
            val newUuids = prompts.map { it.id }.toSet()

            // Remove entities that are no longer in the list
            val toRemove = existingByUuid.filterKeys { it !in newUuids }.values
            if (toRemove.isNotEmpty()) {
                box.remove(toRemove)
            }

            // Put/update the entities
            val toPut = prompts.map { prompt ->
                val existing = existingByUuid[prompt.id]
                val millis = try {
                    LocalDateTime.parse(prompt.createdDate).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                } catch (_: Exception) {
                    System.currentTimeMillis()
                }
                prompt.toEntity(
                    id = existing?.id ?: 0,
                    isPinned = existing?.isPinned ?: false,
                    createdAtMillis = existing?.createdAtMillis?.takeIf { it > 0 } ?: millis
                )
            }
            box.put(toPut)
        }
    }

    /**
     * Load all prompts from ObjectBox.
     */
    fun loadPrompts(context: Context): List<Prompt> {
        val box = AppDatabase.getInstance(context).promptBox
        return box.query()
            .order(PromptEntity_.id)
            .build()
            .find()
            .map { it.toPrompt() }
    }

    /**
     * Reactive Flow of all prompts.
     */
    fun observePrompts(context: Context): Flow<List<Prompt>> =
        AppDatabase.getInstance(context).promptBox.query()
            .order(PromptEntity_.id)
            .build()
            .subscribe()
            .toFlow()
            .map { list -> list.map { it.toPrompt() } }
            .onStart { emit(withContext(Dispatchers.IO) { loadPrompts(context) }) }

    /**
     * Save pinned prompt IDs to ObjectBox.
     */
    fun savePinnedPromptIds(context: Context, pinnedIds: Set<String>) {
        val db = AppDatabase.getInstance(context)
        val box = db.promptBox
        db.boxStore.runInTx {
            val all = box.all
            var changed = false
            all.forEach { entity ->
                val shouldBePinned = pinnedIds.contains(entity.uuid)
                if (entity.isPinned != shouldBePinned) {
                    entity.isPinned = shouldBePinned
                    changed = true
                }
            }
            if (changed) {
                box.put(all)
            }
        }
    }

    /**
     * Load pinned prompt IDs from ObjectBox.
     */
    fun loadPinnedPromptIds(context: Context): Set<String> {
        val box = AppDatabase.getInstance(context).promptBox
        return box.query(PromptEntity_.isPinned.equal(true))
            .build()
            .find()
            .map { it.uuid }
            .toSet()
    }

    /**
     * Reactive Flow of pinned prompt IDs.
     */
    fun observePinnedPromptIds(context: Context): Flow<Set<String>> =
        AppDatabase.getInstance(context).promptBox.query(PromptEntity_.isPinned.equal(true))
            .build()
            .subscribe()
            .toFlow()
            .map { list -> list.map { it.uuid }.toSet() }
            .onStart { emit(withContext(Dispatchers.IO) { loadPinnedPromptIds(context) }) }

    /**
     * Update an existing prompt or create if absent.
     */
    fun updatePrompt(context: Context, updatedPrompt: Prompt) {
        val box = AppDatabase.getInstance(context).promptBox
        val existing = box.query(PromptEntity_.uuid.equal(updatedPrompt.id)).build().findFirst()
        if (existing != null) {
            existing.title = updatedPrompt.title
            existing.model = updatedPrompt.model.id
            existing.promptText = updatedPrompt.promptText
            existing.previewImage = updatedPrompt.previewImage
            existing.ingredientImage = updatedPrompt.ingredientImage
            existing.ingredientIdsJson = encodeIdList(updatedPrompt.ingredientIds)
            existing.outfitIdsJson = encodeIdList(updatedPrompt.outfitIds)
            existing.createdDate = updatedPrompt.createdDate
            existing.copyCount = updatedPrompt.copyCount
            existing.openCount = updatedPrompt.openCount
            existing.backgroundAlignmentY = updatedPrompt.backgroundAlignmentY
            box.put(existing)
        } else {
            val millis = try {
                LocalDateTime.parse(updatedPrompt.createdDate).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            } catch (_: Exception) {
                System.currentTimeMillis()
            }
            box.put(updatedPrompt.toEntity(id = 0, createdAtMillis = millis))
        }
    }

    /**
     * Delete a prompt by its UUID.
     */
    fun deletePrompt(context: Context, promptId: String) {
        val box = AppDatabase.getInstance(context).promptBox
        val existing = box.query(PromptEntity_.uuid.equal(promptId)).build().findFirst()
        if (existing != null) {
            box.remove(existing.id)
        }
    }

    /**
     * Increment copy count for a prompt.
     */
    fun incrementCopyCount(context: Context, promptId: String) {
        val box = AppDatabase.getInstance(context).promptBox
        val existing = box.query(PromptEntity_.uuid.equal(promptId)).build().findFirst()
        if (existing != null) {
            existing.copyCount += 1
            box.put(existing)
        }
    }

    /**
     * Increment open count for a prompt.
     */
    fun incrementOpenCount(context: Context, promptId: String) {
        val box = AppDatabase.getInstance(context).promptBox
        val existing = box.query(PromptEntity_.uuid.equal(promptId)).build().findFirst()
        if (existing != null) {
            existing.openCount += 1
            box.put(existing)
        }
    }

    /**
     * Get a single prompt by its UUID.
     */
    fun getPromptById(context: Context, promptId: String): Prompt? {
        val box = AppDatabase.getInstance(context).promptBox
        return box.query(PromptEntity_.uuid.equal(promptId))
            .build()
            .findFirst()
            ?.toPrompt()
    }

    /**
     * Reactive Flow for a single prompt by UUID.
     */
    fun observePromptById(context: Context, promptId: String): Flow<Prompt?> =
        AppDatabase.getInstance(context).promptBox.query(PromptEntity_.uuid.equal(promptId))
            .build()
            .subscribe()
            .toFlow()
            .map { list -> list.firstOrNull()?.toPrompt() }

    /**
     * Toggle pin status for a prompt.
     */
    fun togglePin(context: Context, promptId: String): Boolean {
        val box = AppDatabase.getInstance(context).promptBox
        val existing = box.query(PromptEntity_.uuid.equal(promptId)).build().findFirst() ?: return false
        existing.isPinned = !existing.isPinned
        box.put(existing)
        return existing.isPinned
    }
}
