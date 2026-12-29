package com.techfox.bananaprompt.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Outfit(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val imagePath: String, // Filename inside filesDir/outfits
    val isEncrypted: Boolean = false
)
