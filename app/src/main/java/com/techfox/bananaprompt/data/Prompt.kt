package com.techfox.bananaprompt.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
enum class PromptModel {
    @SerialName("gemini")
    GEMINI,

    @SerialName("chatgpt")
    CHATGPT
}

@Serializable
data class Prompt(
    val id: String,
    val title: String,
    val model: PromptModel = PromptModel.GEMINI,
    val promptText: String,
    val previewImage: String,
    val ingredientImage: String = "",
    val createdDate: String = "",
    val copyCount: Int = 0,
    val openCount: Int = 0,
    val backgroundAlignmentY: Float? = null
)
