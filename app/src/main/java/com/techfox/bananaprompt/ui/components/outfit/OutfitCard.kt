package com.techfox.bananaprompt.ui.components.outfit

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.techfox.bananaprompt.data.Outfit
import com.techfox.bananaprompt.ui.components.reference.ReferenceImageCard
import java.io.File

@Composable
fun OutfitCard(
    outfit: Outfit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    outfitsDir: File? = null,
    isSelected: Boolean = false,
) {
    ReferenceImageCard(
        cacheKey = "outfit-${outfit.id}",
        dirName = "outfits",
        imagePath = outfit.imagePath,
        name = outfit.name,
        isEncrypted = outfit.isEncrypted,
        onClick = onClick,
        modifier = modifier,
        baseDir = outfitsDir,
        isSelected = isSelected,
    )
}
