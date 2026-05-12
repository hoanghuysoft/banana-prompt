package com.techfox.bananaprompt.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Ingredient(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val imagePath: String, // Filename in internal storage
    val isEncrypted: Boolean = false
)
