package com.techfox.bananaprompt.ui.components.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.techfox.bananaprompt.ui.viewmodel.GeminiModelOption
import dev.liquiddroid.compose.GlassButtonSize
import dev.liquiddroid.compose.LiquidButton
import dev.liquiddroid.compose.LiquidIconButton
import dev.liquiddroid.compose.LiquidSheet
import dev.liquiddroid.compose.LocalLiquidSheetContentPadding
import dev.liquiddroid.compose.rememberLiquidSheetState
import dev.liquiddroid.liquid.ButtonStyle
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle as GlassPreferenceGroupTitle
import io.github.neoruaa.glasmio.ui.GlasmioActivityIndicator as GlassActivityIndicator
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList as GlassGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow as GlassListRow
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton as GlassSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar as GlassSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioTextField as GlassTextField

@Composable
fun GeminiSettingsBottomSheet(
    visible: Boolean,
    initialApiKey: String,
    initialModelName: String,
    availableModels: List<GeminiModelOption>,
    isFetchingModels: Boolean,
    modelFetchError: String?,
    onFetchModels: (String) -> Unit,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalGlassColors.current
    var apiKey by remember(visible, initialApiKey) { mutableStateOf(initialApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var draftModelName by remember(visible, initialModelName) { mutableStateOf(initialModelName) }
    var modelFilter by remember(visible) { mutableStateOf("") }

    LaunchedEffect(visible) {
        if (visible && initialApiKey.isNotBlank() && availableModels.isEmpty() && !isFetchingModels) {
            onFetchModels(initialApiKey)
        }
    }

    val filteredModels = remember(availableModels, modelFilter) {
        val q = modelFilter.trim()
        if (q.isEmpty()) availableModels
        else availableModels.filter {
            it.id.contains(q, ignoreCase = true) || it.displayName.contains(q, ignoreCase = true)
        }
    }

    val sheetState = rememberLiquidSheetState(skipPartiallyExpanded = true, expandFittedForKeyboard = true)

    LiquidSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = "Gemini AI",
        sheetState = sheetState,
        fitContent = false,
        topBar = {
            GlassSheetTopToolbar(
                title = "Gemini AI",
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassPreferenceGroupTitle("API Key")
                GlassGroupedList {
                    GlassTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        placeholder = "Enter your Gemini API key",
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailing = {
                            LiquidIconButton(
                                onClick = { showApiKey = !showApiKey },
                                size = 30.dp,
                            ) {
                                SfIcon(
                                    if (showApiKey) "eye.slash" else "eye",
                                    if (showApiKey) "Hide API key" else "Show API key",
                                    size = 16.dp,
                                )
                            }
                        },
                        modifier = Modifier.semantics { contentDescription = "Gemini API key" },
                    )
                }
                Text(
                    text = "Your API key is stored locally on this device.",
                    style = IosTypography.footnote,
                    color = colors.secondaryContent,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "MODEL",
                        style = IosTypography.footnote,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                        color = colors.secondaryContent,
                        maxLines = 1,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 16.dp),
                    )
                    LiquidButton(
                        onClick = { onFetchModels(apiKey) },
                        enabled = apiKey.isNotBlank() && !isFetchingModels,
                        size = GlassButtonSize.Small,
                    ) {
                        if (isFetchingModels) {
                            GlassActivityIndicator(size = 14.dp)
                            Spacer(Modifier.width(4.dp))
                            Text("Fetching...")
                        } else {
                            SfIcon("arrow.clockwise", null, size = 14.dp)
                            Text(if (availableModels.isEmpty()) "Fetch models" else "Refresh")
                        }
                    }
                }

                GlassGroupedList {
                    GlassTextField(
                        value = draftModelName,
                        onValueChange = { draftModelName = it },
                        placeholder = "gemini-2.5-flash",
                        modifier = Modifier.semantics { contentDescription = "Gemini model ID" },
                    )
                }

                if (modelFetchError != null) {
                    Text(
                        text = modelFetchError,
                        style = IosTypography.footnote,
                        color = colors.destructive,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }

                if (availableModels.isNotEmpty()) {
                    if (availableModels.size > 6) {
                        GlassGroupedList {
                            GlassTextField(
                                value = modelFilter,
                                onValueChange = { modelFilter = it },
                                placeholder = "Filter models...",
                                modifier = Modifier.semantics { contentDescription = "Filter models" },
                            )
                        }
                    }

                    GlassGroupedList(modifier = Modifier.heightIn(max = 280.dp)) {
                        if (filteredModels.isEmpty()) {
                            GlassListRow(
                                title = "No models match \"$modelFilter\"",
                                showTopSeparator = false,
                                showDisclosure = false,
                            )
                        } else {
                            filteredModels.forEachIndexed { index, model ->
                                val isSelected = model.id == draftModelName.trim()
                                GlassListRow(
                                    title = model.displayName,
                                    subtitle = model.id,
                                    showTopSeparator = index > 0,
                                    showDisclosure = false,
                                    onClick = { draftModelName = model.id },
                                    trailing = {
                                        if (isSelected) {
                                            SfIcon("checkmark", "Selected", tint = colors.accent, size = 17.dp)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            LiquidButton(
                onClick = {
                    onSave(apiKey, draftModelName)
                    onDismiss()
                },
                style = ButtonStyle.Prominent,
                size = GlassButtonSize.Large,
                modifier = Modifier.fillMaxWidth(),
            ) {
                SfIcon("checkmark", null, tint = Color.White, size = 17.dp)
                Text("Save", color = Color.White)
            }
        }
    }
}
