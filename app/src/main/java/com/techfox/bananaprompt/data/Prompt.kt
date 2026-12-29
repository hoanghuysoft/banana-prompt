package com.techfox.bananaprompt.data

import kotlinx.serialization.Serializable

@Serializable
data class Prompt(
    val id: String,
    val title: String,
    val model: PromptModel = PromptModel.DEFAULT,
    val promptText: String,
    val previewImage: String,
    val ingredientImage: String = "",
    val ingredientIds: List<String> = emptyList(),
    val outfitIds: List<String> = emptyList(),
    val createdDate: String = "",
    val copyCount: Int = 0,
    val openCount: Int = 0,
    val backgroundAlignmentY: Float? = null
)
