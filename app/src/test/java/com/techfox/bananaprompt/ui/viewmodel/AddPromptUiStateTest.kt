package com.techfox.bananaprompt.ui.viewmodel

import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AddPromptUiStateTest {

    @Test
    fun hasUnsavedChanges_inAddMode_tracksDirtyFields() {
        val clean = AddPromptUiState()
        assertFalse(clean.hasUnsavedChanges)

        assertTrue(clean.copy(title = "My Title").hasUnsavedChanges)
        assertTrue(clean.copy(promptText = "A cat").hasUnsavedChanges)
        assertTrue(clean.copy(selectedModel = PromptModel.CHATGPT).hasUnsavedChanges)
        assertTrue(clean.copy(selectedIngredientIds = listOf("i1")).hasUnsavedChanges)
        assertTrue(clean.copy(selectedOutfitIds = listOf("o1")).hasUnsavedChanges)
    }

    @Test
    fun hasUnsavedChanges_inEditMode_tracksDiffsFromOriginal() {
        val original = Prompt(
            id = "p1",
            title = "Sunset",
            model = PromptModel.GEMINI,
            promptText = "Golden hour landscape",
            previewImage = "img.jpg",
            ingredientImage = "ing.jpg",
            ingredientIds = listOf("i1"),
            outfitIds = listOf("o1")
        )
        val unchanged = AddPromptUiState(
            isEditMode = true,
            originalPrompt = original,
            title = original.title,
            selectedModel = original.model,
            promptText = original.promptText,
            initialLocalImageFilename = original.previewImage,
            initialLocalIngredientImageFilename = original.ingredientImage,
            selectedIngredientIds = original.ingredientIds,
            selectedOutfitIds = original.outfitIds
        )
        assertFalse(unchanged.hasUnsavedChanges)

        assertTrue(unchanged.copy(title = "Sunset v2").hasUnsavedChanges)
        assertTrue(unchanged.copy(promptText = "Updated").hasUnsavedChanges)
        assertTrue(unchanged.copy(selectedModel = PromptModel.CHATGPT).hasUnsavedChanges)
        assertTrue(unchanged.copy(imageWasCleared = true).hasUnsavedChanges)
        assertTrue(unchanged.copy(ingredientImageWasCleared = true).hasUnsavedChanges)
        assertTrue(unchanged.copy(selectedIngredientIds = listOf("i1", "i2")).hasUnsavedChanges)
        assertTrue(unchanged.copy(selectedOutfitIds = emptyList()).hasUnsavedChanges)
    }

    @Test
    fun isSaveEnabled_respectsBlankFieldsAndSavingLock() {
        val valid = AddPromptUiState(title = "Title", promptText = "Prompt")
        assertTrue(valid.isSaveEnabled)

        assertFalse(valid.copy(isSaving = true).isSaveEnabled)
        assertFalse(valid.copy(title = "   ").isSaveEnabled)
        assertFalse(valid.copy(promptText = "").isSaveEnabled)
    }
}
