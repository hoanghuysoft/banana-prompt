@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.techfox.bananaprompt.data

import android.content.Context
import com.techfox.bananaprompt.data.db.AppDatabase
import com.techfox.bananaprompt.data.db.IngredientEntity_
import com.techfox.bananaprompt.data.db.toEntity
import com.techfox.bananaprompt.data.db.toIngredient
import io.objectbox.kotlin.toFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

/**
 * ObjectBox-backed repository for ingredients.
 */
object IngredientRepository {

    /**
     * Save/sync ingredients to ObjectBox storage in a single transaction.
     */
    fun saveIngredients(context: Context, ingredients: List<Ingredient>) {
        val db = AppDatabase.getInstance(context)
        val box = db.ingredientBox
        db.boxStore.runInTx {
            val existingByUuid = box.all.associateBy { it.uuid }
            val newUuids = ingredients.map { it.id }.toSet()

            // Remove entities that are no longer in the list
            val toRemove = existingByUuid.filterKeys { it !in newUuids }.values
            if (toRemove.isNotEmpty()) {
                box.remove(toRemove)
            }

            // Put/update the entities
            val toPut = ingredients.mapIndexed { index, ing ->
                val existing = existingByUuid[ing.id]
                ing.toEntity(
                    id = existing?.id ?: 0,
                    createdAtMillis = existing?.createdAtMillis?.takeIf { it > 0 }
                        ?: (System.currentTimeMillis() - index * 10L)
                )
            }
            box.put(toPut)
        }
    }

    /**
     * Load all ingredients from ObjectBox ordered latest first.
     */
    fun loadIngredients(context: Context): List<Ingredient> {
        val box = AppDatabase.getInstance(context).ingredientBox
        return box.query()
            .orderDesc(IngredientEntity_.createdAtMillis)
            .orderDesc(IngredientEntity_.id)
            .build()
            .find()
            .map { it.toIngredient() }
    }

    /**
     * Reactive Flow of all ingredients ordered latest first.
     */
    fun observeIngredients(context: Context): Flow<List<Ingredient>> =
        AppDatabase.getInstance(context).ingredientBox.query()
            .orderDesc(IngredientEntity_.createdAtMillis)
            .orderDesc(IngredientEntity_.id)
            .build()
            .subscribe()
            .toFlow()
            .map { list -> list.map { it.toIngredient() } }

    /**
     * Delete an ingredient and its associated image file.
     */
    fun deleteIngredient(context: Context, ingredientId: String) {
        val box = AppDatabase.getInstance(context).ingredientBox
        val toDelete = box.query(IngredientEntity_.uuid.equal(ingredientId)).build().findFirst()
        if (toDelete != null) {
            val file = File(context.filesDir, "ingredients/${toDelete.imagePath}")
            if (file.exists()) file.delete()
            box.remove(toDelete.id)
        }
    }

    /**
     * Add an ingredient to ObjectBox.
     */
    fun addIngredient(context: Context, ingredient: Ingredient) {
        val box = AppDatabase.getInstance(context).ingredientBox
        val existing = box.query(IngredientEntity_.uuid.equal(ingredient.id)).build().findFirst()
        box.put(
            ingredient.toEntity(
                id = existing?.id ?: 0,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    /**
     * Get an ingredient by its UUID.
     */
    fun getIngredientById(context: Context, ingredientId: String): Ingredient? {
        val box = AppDatabase.getInstance(context).ingredientBox
        return box.query(IngredientEntity_.uuid.equal(ingredientId))
            .build()
            .findFirst()
            ?.toIngredient()
    }

    /**
     * Resolve multiple ingredients preserving the requested ID order.
     */
    fun getIngredientsByIds(context: Context, ingredientIds: List<String>): List<Ingredient> {
        if (ingredientIds.isEmpty()) return emptyList()
        val byId = loadIngredients(context).associateBy { it.id }
        return ingredientIds.distinct().mapNotNull { byId[it] }
    }
}
