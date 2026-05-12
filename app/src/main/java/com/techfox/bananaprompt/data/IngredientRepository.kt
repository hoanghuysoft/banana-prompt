package com.techfox.bananaprompt.data

import android.content.Context
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

object IngredientRepository {
    private const val INGREDIENT_FILE_NAME = "ingredients.json"

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun saveIngredients(context: Context, ingredients: List<Ingredient>) {
        try {
            val file = File(context.filesDir, INGREDIENT_FILE_NAME)
            val jsonString = json.encodeToString(
                ListSerializer(Ingredient.serializer()),
                ingredients
            )
            file.writeText(jsonString)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun loadIngredients(context: Context): List<Ingredient> {
        return try {
            val file = File(context.filesDir, INGREDIENT_FILE_NAME)
            if (file.exists()) {
                val jsonString = file.readText()
                if (jsonString.isNotBlank()) {
                    json.decodeFromString(
                        ListSerializer(Ingredient.serializer()),
                        jsonString
                    )
                } else {
                    emptyList()
                }
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun deleteIngredient(context: Context, ingredientId: String) {
        val ingredients = loadIngredients(context).toMutableList()
        val toDelete = ingredients.find { it.id == ingredientId }
        if (toDelete != null) {
            // Delete actual image file
            val file = File(context.filesDir, "ingredients/${toDelete.imagePath}")
            if (file.exists()) file.delete()
            ingredients.remove(toDelete)
            saveIngredients(context, ingredients)
        }
    }

    fun addIngredient(context: Context, ingredient: Ingredient) {
        val ingredients = loadIngredients(context).toMutableList()
        ingredients.add(0, ingredient)
        saveIngredients(context, ingredients)
    }
}
