package com.techfox.bananaprompt.ui.components.ingredient

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.techfox.bananaprompt.data.ImageEncryptionHelper
import com.techfox.bananaprompt.data.Ingredient
import com.techfox.bananaprompt.ui.components.rememberSheetSessionKey
import dev.liquiddroid.compose.GlassButtonSize
import dev.liquiddroid.compose.LiquidButton
import dev.liquiddroid.compose.LiquidSheet
import dev.liquiddroid.compose.LocalLiquidSheetContentPadding
import dev.liquiddroid.compose.rememberLiquidSheetState
import dev.liquiddroid.liquid.ButtonStyle
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioActivityIndicator as GlassActivityIndicator
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton as GlassSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar as GlassSheetTopToolbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun IngredientDetailBottomSheet(
    visible: Boolean,
    ingredient: Ingredient?,
    onDismiss: () -> Unit,
    onCopyClick: (Ingredient) -> Unit,
    onDeleteClick: ((Ingredient) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalGlassColors.current
    var bitmap by remember(ingredient?.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(ingredient?.id) {
        val current = ingredient ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val file = File(context.filesDir, "ingredients/${current.imagePath}")
            if (file.exists()) {
                val bytes = file.readBytes()
                val finalBytes = if (current.isEncrypted) ImageEncryptionHelper.decrypt(bytes) else bytes
                bitmap = BitmapFactory.decodeByteArray(finalBytes, 0, finalBytes.size)
            }
        }
    }

    val title = ingredient?.name?.ifBlank { "Ingredient" } ?: "Ingredient"
    val isSheetVisible = visible && ingredient != null
    val sessionKey = rememberSheetSessionKey(isSheetVisible)

    key(sessionKey) {
        val sheetState = rememberLiquidSheetState(skipPartiallyExpanded = true)

        LiquidSheet(
            visible = isSheetVisible,
            onDismissRequest = onDismiss,
            modifier = modifier,
            title = title,
            sheetState = sheetState,
            fitContent = true,
            topBar = {
                GlassSheetTopToolbar(
                    title = title,
                    actions = {
                        GlassSheetToolbarButton(onClick = onDismiss) {
                            SfIcon("xmark", "Close")
                        }
                    },
                )
            },
        ) {
            val current = ingredient
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(LocalLiquidSheetContentPadding.current)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val loaded = bitmap
                if (current != null && loaded != null) {
                    Image(
                        bitmap = loaded.asImageBitmap(),
                        contentDescription = "Ingredient image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(18.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    LiquidButton(
                        onClick = { onCopyClick(current) },
                        style = ButtonStyle.Prominent,
                        size = GlassButtonSize.Large,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SfIcon("doc.on.doc", null, tint = Color.White, size = 18.dp)
                        Text("Copy to clipboard", color = Color.White)
                    }
                    if (onDeleteClick != null) {
                        LiquidButton(
                            onClick = { onDeleteClick(current) },
                            style = ButtonStyle.Destructive,
                            size = GlassButtonSize.Large,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            SfIcon("trash", null, tint = colors.destructive, size = 18.dp)
                            Text("Delete Ingredient")
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        GlassActivityIndicator(size = 24.dp)
                    }
                }
            }
        }
    }
}
