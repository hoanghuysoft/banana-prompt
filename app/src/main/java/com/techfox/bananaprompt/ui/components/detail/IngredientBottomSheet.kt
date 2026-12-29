package com.techfox.bananaprompt.ui.components.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil3.compose.rememberAsyncImagePainter
import com.techfox.bananaprompt.ui.components.rememberSheetSessionKey
import dev.liquiddroid.compose.GlassButtonSize
import dev.liquiddroid.compose.LiquidButton
import dev.liquiddroid.compose.LiquidSheet
import dev.liquiddroid.compose.LocalLiquidSheetContentPadding
import dev.liquiddroid.compose.rememberLiquidSheetState
import dev.liquiddroid.liquid.ButtonStyle
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton as GlassSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar as GlassSheetTopToolbar
import java.io.File

@Composable
fun IngredientBottomSheet(
    visible: Boolean,
    ingredientImageFileName: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalGlassColors.current
    val ingredientImageModel = remember(ingredientImageFileName, context) {
        if (ingredientImageFileName.isNotBlank()) {
            File(context.filesDir, "images/$ingredientImageFileName")
        } else {
            null
        }
    }
    val sessionKey = rememberSheetSessionKey(visible)

    key(sessionKey) {
        val sheetState = rememberLiquidSheetState(skipPartiallyExpanded = true)

        LiquidSheet(
            visible = visible,
            onDismissRequest = onDismiss,
            modifier = modifier,
            title = "Ingredient image",
            sheetState = sheetState,
            fitContent = true,
            topBar = {
                GlassSheetTopToolbar(
                    title = "Ingredient image",
                    actions = {
                        GlassSheetToolbarButton(onClick = onDismiss) {
                            SfIcon("xmark", "Close")
                        }
                    },
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(LocalLiquidSheetContentPadding.current)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (ingredientImageModel != null && ingredientImageModel.exists()) {
                    Image(
                        painter = rememberAsyncImagePainter(model = ingredientImageModel),
                        contentDescription = "Ingredient image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(18.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    LiquidButton(
                        onClick = { copyImageToClipboard(context, ingredientImageModel) },
                        style = ButtonStyle.Prominent,
                        size = GlassButtonSize.Large,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SfIcon("doc.on.doc", null, tint = Color.White, size = 18.dp)
                        Text("Copy image to clipboard", color = Color.White)
                    }
                } else {
                    Text(
                        text = "No ingredient image available.",
                        style = IosTypography.body,
                        color = colors.secondaryContent,
                    )
                }
            }
        }
    }
}

private fun copyImageToClipboard(context: Context, file: File) {
    try {
        val manager = context.getSystemService(ClipboardManager::class.java)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        manager?.setPrimaryClip(ClipData.newUri(context.contentResolver, "Ingredient image", uri))
        Toast.makeText(context, "Ingredient image copied to clipboard.", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Copy failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
    }
}
