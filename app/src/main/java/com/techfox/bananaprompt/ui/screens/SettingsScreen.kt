package com.techfox.bananaprompt.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Icon
import dev.liquiddroid.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import dev.liquiddroid.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techfox.bananaprompt.ui.components.settings.GeminiSettingsBottomSheet
import com.techfox.bananaprompt.ui.components.settings.RestoreBackupConfirmDialog
import com.techfox.bananaprompt.ui.components.settings.SettingsSegmentedItem
import com.techfox.bananaprompt.ui.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showGeminiSheet by remember { mutableStateOf(false) }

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

    if (uiState.showZipImportConfirmDialog) {
        RestoreBackupConfirmDialog(
            onConfirm = { viewModel.confirmZipImport() },
            onDismiss = { viewModel.dismissImportDialog() }
        )
    }

    if (showGeminiSheet) {
        GeminiSettingsBottomSheet(
            initialApiKey = uiState.geminiApiKey,
            initialModelName = uiState.geminiModelName,
            availableModels = uiState.availableModels,
            isFetchingModels = uiState.isFetchingModels,
            modelFetchError = uiState.modelFetchError,
            onFetchModels = { key -> viewModel.fetchAvailableModels(key) },
            onSave = { key, model -> viewModel.saveGeminiSettings(key, model) },
            onDismiss = { showGeminiSheet = false }
        )
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val layoutDirection = LocalLayoutDirection.current

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        "Settings",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                    navigationIconContentColor = Color.Unspecified,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = Color.Unspecified
                )
            )
        },
        containerColor = Color.Transparent,
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { padding ->
        val bottomBarHeight = 88.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = padding.calculateStartPadding(layoutDirection) + 16.dp,
                    top = padding.calculateTopPadding(),
                    end = padding.calculateEndPadding(layoutDirection) + 16.dp,
                    bottom = padding.calculateBottomPadding() + bottomBarHeight
                )
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            // Section: Data & backup
            Text(
                text = "Data & backup",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                SettingsSegmentedItem(
                    icon = Icons.Default.FileUpload,
                    title = "Backup prompts",
                    subtitle = "Export prompts and images to a ZIP file",
                    containerColor = Color(0xFF40C4FF),
                    iconColor = Color(0xFF003B5C),
                    index = 0,
                    count = 2,
                    onClick = { zipExportLauncher.launch("BananaPrompts_Export.zip") }
                )
                SettingsSegmentedItem(
                    icon = Icons.Default.FileDownload,
                    title = "Restore from backup",
                    subtitle = "Import prompts from a ZIP file",
                    containerColor = Color(0xFF80da88),
                    iconColor = Color(0xFF00522c),
                    index = 1,
                    count = 2,
                    onClick = { zipImportLauncher.launch(arrayOf("application/zip")) }
                )
            }
            Spacer(modifier = Modifier.height(32.dp))

            // Section: AI
            Text(
                text = "AI",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                SettingsSegmentedItem(
                    icon = Icons.Default.SmartToy,
                    title = "Gemini AI",
                    subtitle = if (uiState.geminiApiKey.isNotBlank()) {
                        "${uiState.geminiModelName} • Key set"
                    } else {
                        "Configure API key and model"
                    },
                    containerColor = Color(0xFFD9BAFD),
                    iconColor = Color(0xFF5629A4),
                    index = 0,
                    count = 1,
                    onClick = { showGeminiSheet = true },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }
            Spacer(modifier = Modifier.height(32.dp))

            // Section: Info
            Text(
                text = "Info",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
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
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                SettingsSegmentedItem(
                    icon = Icons.Default.Info,
                    title = "About",
                    subtitle = appInfo,
                    containerColor = Color(0xFFa1c9ff),
                    iconColor = Color(0xFF0641a0),
                    index = 0,
                    count = 1,
                    onClick = { }
                )
            }
            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}
