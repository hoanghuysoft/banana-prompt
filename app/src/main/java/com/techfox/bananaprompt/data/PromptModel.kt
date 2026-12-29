package com.techfox.bananaprompt.data

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.techfox.bananaprompt.R
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Represents an AI model associated with a prompt, including its display label and icon resource.
 */
@Immutable
@Serializable(with = PromptModelSerializer::class)
data class PromptModel(
    val id: String,
    val displayName: String,
    @param:DrawableRes @get:DrawableRes val iconRes: Int,
) {
    companion object {
        val GEMINI = PromptModel(
            id = "gemini",
            displayName = "Gemini",
            iconRes = R.drawable.gemini
        )

        val CHATGPT = PromptModel(
            id = "chatgpt",
            displayName = "ChatGPT",
            iconRes = R.drawable.chatgpt_logo
        )

        val METAAI = PromptModel(
            id = "metaai",
            displayName = "Meta AI",
            iconRes = R.drawable.meta_ai
        )

        /**
         * Registry of all supported prompt models.
         * Adding a new [PromptModel] here automatically makes it available in the dropdown and cards.
         */
        val all: List<PromptModel> = listOf(
            GEMINI,
            CHATGPT,
            METAAI
        )

        val DEFAULT: PromptModel = GEMINI

        fun fromId(raw: String?): PromptModel {
            if (raw.isNullOrBlank()) return DEFAULT
            val normalized = raw.trim()
            return all.firstOrNull { it.id.equals(normalized, ignoreCase = true) } ?: DEFAULT
        }
    }
}

/**
 * Serializes [PromptModel] as its string [PromptModel.id] and resolves known IDs on deserialization.
 */
object PromptModelSerializer : KSerializer<PromptModel> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("com.techfox.bananaprompt.data.PromptModel", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: PromptModel) {
        encoder.encodeString(value.id)
    }

    override fun deserialize(decoder: Decoder): PromptModel {
        return PromptModel.fromId(decoder.decodeString())
    }
}
