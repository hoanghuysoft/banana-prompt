package com.techfox.bananaprompt.ui.screens

import android.graphics.Shader
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techfox.bananaprompt.data.ai.OpenAiCompatibleClient
import com.techfox.bananaprompt.ui.components.settings.AiProviderSettingsBottomSheet
import com.techfox.bananaprompt.ui.components.settings.RestoreBackupConfirmDialog
import com.techfox.bananaprompt.ui.viewmodel.SettingsViewModel
import dev.liquiddroid.compose.LiquidSegments
import dev.liquiddroid.liquid.GlassAppearance
import io.github.neoruaa.glasmio.core.IosCardGroupSpacing
import io.github.neoruaa.glasmio.core.IosPageHorizontalPadding
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.createAnimatedBlurComposeRenderEffect
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle as GlassPreferenceGroupTitle
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody as GlassPageBody
import io.github.neoruaa.glasmio.scaffold.glasmioHorizontalContentPadding as glassHorizontalContentPadding
import io.github.neoruaa.glasmio.scaffold.glasmioHorizontalEdgeToEdge as glassHorizontalEdgeToEdge
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior as rememberGlassFlingBehavior
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList as GlassGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow as GlassListRow

private val appearanceItems = GlassAppearance.entries.map { it to it.name }

@Composable
fun SettingsScreen(
    listState: LazyListState,
    collapseProgress: State<Float>,
    scrollEdgeProgress: State<Float>,
    contentPadding: PaddingValues,
    bottomPadding: Dp,
    appearance: GlassAppearance,
    onAppearanceChange: (GlassAppearance) -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = LocalGlassColors.current
    var showAiProviderSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val zipExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
        onResult = { uri: Uri? ->
            if (uri != null) {
                viewModel.exportDataToZip(uri)
            }
        }
    )

    val zipImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                viewModel.prepareZipImport(uri)
            }
        }
    )

    RestoreBackupConfirmDialog(
        visible = uiState.showZipImportConfirmDialog,
        onConfirm = { viewModel.confirmZipImport() },
        onDismiss = { viewModel.dismissImportDialog() },
    )

    AiProviderSettingsBottomSheet(
        visible = showAiProviderSheet,
        initialBaseUrl = uiState.aiBaseUrl,
        initialApiKey = uiState.aiApiKey,
        initialModelName = uiState.aiModelName,
        availableModels = uiState.availableModels,
        isFetchingModels = uiState.isFetchingModels,
        modelFetchError = uiState.modelFetchError,
        isTestingConnection = uiState.isTestingConnection,
        connectionTestError = uiState.connectionTestError,
        connectionTestSuccess = uiState.connectionTestSuccess,
        onFetchModels = { url, key -> viewModel.fetchAvailableModels(url, key) },
        onTestAndSave = { url, key, model ->
            viewModel.testAndSaveAiSettings(url, key, model) {
                showAiProviderSheet = false
            }
        },
        onDismiss = {
            showAiProviderSheet = false
            viewModel.clearAiFeedback()
        },
    )

    val appInfo = remember {
        try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val version = pInfo.versionName ?: "1.0"
            val build = pInfo.longVersionCode
            "Version $version ($build)"
        } catch (_: Exception) {
            "Version 1.0"
        }
    }

    val maxWidth = Modifier.widthIn(max = 560.dp).fillMaxWidth()
    val pagePadding = PaddingValues(
        start = IosPageHorizontalPadding,
        end = IosPageHorizontalPadding,
        top = contentPadding.calculateTopPadding(),
        bottom = bottomPadding + 24.dp,
    )

    GlassPageBody(
        contentPadding = pagePadding,
        scrollBarState = listState,
        topBarBlurProgress = { scrollEdgeProgress.value },
    ) { body ->
            LazyColumn(
                state = listState,
                flingBehavior = rememberGlassFlingBehavior(),
                contentPadding = glassHorizontalContentPadding(body),
                verticalArrangement = Arrangement.spacedBy(IosCardGroupSpacing),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .glassHorizontalEdgeToEdge()
                    .consumeWindowInsets(body)
                    .imePadding(),
            ) {
                item(key = "title") {
                    Text(
                        text = "Settings",
                        style = IosTypography.largeTitle,
                        fontWeight = FontWeight.Bold,
                        color = colors.content,
                        modifier = maxWidth
                            .graphicsLayer {
                                val p = collapseProgress.value.coerceIn(0f, 1f)
                                alpha = 1f - p
                                scaleX = 1f - 0.04f * p
                                scaleY = scaleX
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                val blur = 6.dp.toPx() * p
                                clip = blur >= 0.5f
                                renderEffect = if (clip) {
                                    createAnimatedBlurComposeRenderEffect(blur, Shader.TileMode.CLAMP, size)
                                } else {
                                    null
                                }
                            }
                            .offset(y = (-6).dp)
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .semantics { heading() },
                    )
                }

                item(key = "appearance") {
                    Box(maxWidth) {
                        LiquidSegments(
                            items = appearanceItems,
                            selected = appearance,
                            onSelected = onAppearanceChange,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                item(key = "data_backup") {
                    Box(maxWidth) {
                        androidx.compose.foundation.layout.Column {
                            GlassPreferenceGroupTitle("Data & backup")
                            GlassGroupedList {
                                GlassListRow(
                                    title = "Backup prompts",
                                    subtitle = "Export prompts and images to a ZIP file",
                                    systemName = "square.and.arrow.up",
                                    showTopSeparator = false,
                                    onClick = { zipExportLauncher.launch("BananaPrompts_Export.zip") },
                                )
                                GlassListRow(
                                    title = "Restore from backup",
                                    subtitle = "Import prompts from a ZIP file",
                                    systemName = "arrow.down.circle",
                                    showTopSeparator = true,
                                    onClick = { zipImportLauncher.launch(arrayOf("application/zip")) },
                                )
                            }
                        }
                    }
                }

                item(key = "ai") {
                    Box(maxWidth) {
                        androidx.compose.foundation.layout.Column {
                            GlassPreferenceGroupTitle("AI")
                            GlassGroupedList {
                                GlassListRow(
                                    title = "AI Provider",
                                    subtitle = if (uiState.aiBaseUrl.isNotBlank() && uiState.aiModelName.isNotBlank()) {
                                        "${OpenAiCompatibleClient.displayHost(uiState.aiBaseUrl)} · ${uiState.aiModelName}"
                                    } else {
                                        "Configure OpenAI-compatible endpoint"
                                    },
                                    systemName = "sparkles",
                                    showTopSeparator = false,
                                    onClick = { showAiProviderSheet = true },
                                )
                            }
                        }
                    }
                }

                item(key = "info") {
                    Box(maxWidth) {
                        androidx.compose.foundation.layout.Column {
                            GlassPreferenceGroupTitle("Info")
                            GlassGroupedList {
                                GlassListRow(
                                    title = "About",
                                    subtitle = appInfo,
                                    systemName = "info.circle",
                                    showTopSeparator = false,
                                    showDisclosure = false,
                                    onClick = {},
                                )
                            }
                        }
                    }
                }
        }
    }
}
