package com.techfox.bananaprompt.ui.components.ingredient

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.rememberAsyncImagePainter
import com.techfox.bananaprompt.ui.components.rememberSheetSessionKey
import dev.liquiddroid.compose.GlassButtonSize
import dev.liquiddroid.compose.LiquidButton
import dev.liquiddroid.compose.LiquidSheet
import dev.liquiddroid.compose.LiquidSwitch
import dev.liquiddroid.compose.LocalLiquidSheetContentPadding
import dev.liquiddroid.compose.rememberLiquidSheetState
import dev.liquiddroid.liquid.ButtonStyle
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList as GlassGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow as GlassListRow
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton as GlassSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar as GlassSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioTextField as GlassTextField

@Composable
fun AddIngredientDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, uri: Uri, useEncryption: Boolean) -> Unit,
) {
    var selectedImageUri by remember(visible) { mutableStateOf<Uri?>(null) }
    var ingredientName by remember(visible) { mutableStateOf("") }
    var useEncryption by remember(visible) { mutableStateOf(false) }
    val colors = LocalGlassColors.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> selectedImageUri = uri },
    )

    val sessionKey = rememberSheetSessionKey(visible)

    key(sessionKey) {
        val sheetState = rememberLiquidSheetState(skipPartiallyExpanded = true, expandFittedForKeyboard = true)

        LiquidSheet(
            visible = visible,
            onDismissRequest = onDismiss,
            title = "Add Ingredient",
            sheetState = sheetState,
            fitContent = true,
            topBar = {
                GlassSheetTopToolbar(
                    title = "Add Ingredient",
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
                GlassGroupedList {
                    GlassTextField(
                        value = ingredientName,
                        onValueChange = { ingredientName = it },
                        placeholder = "Name (Optional)",
                        modifier = Modifier.semantics { contentDescription = "Ingredient name" },
                    )
                    GlassListRow(
                        title = "Enable Encryption",
                        subtitle = "Encrypted images are stored securely.",
                        showTopSeparator = true,
                        showDisclosure = false,
                        trailing = {
                            LiquidSwitch(
                                checked = useEncryption,
                                onCheckedChange = { useEncryption = it },
                                modifier = Modifier.semantics { contentDescription = "Enable encryption" },
                            )
                        },
                    )
                }

                if (selectedImageUri == null) {
                    LiquidButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        style = ButtonStyle.Regular,
                        size = GlassButtonSize.Large,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SfIcon("photo", null, size = 18.dp)
                        Text("Select Image", color = colors.content)
                    }
                } else {
                    Image(
                        painter = rememberAsyncImagePainter(model = selectedImageUri),
                        contentDescription = "Selected ingredient image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentScale = ContentScale.Crop,
                    )
                }

                LiquidButton(
                    onClick = {
                        val uri = selectedImageUri
                        if (uri != null) {
                            onSave(ingredientName, uri, useEncryption)
                        }
                    },
                    enabled = selectedImageUri != null,
                    style = ButtonStyle.Prominent,
                    size = GlassButtonSize.Large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Save",
                        style = IosTypography.headline,
                        color = if (selectedImageUri != null) Color.White else colors.secondaryContent,
                    )
                }
            }
        }
    }
}
