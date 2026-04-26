package com.techfox.bananaprompt.ui.screens

import android.content.Context
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptRepository
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val PREFS_NAME = "BananaPromptPrefs"
private const val KEY_GEMINI_API_KEY = "gemini_api_key"
private const val KEY_GEMINI_MODEL_NAME = "gemini_model_name"

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@ExperimentalMaterial3ExpressiveApi
@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    val sharedPreferences =
        remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    var showZipImportConfirmDialog by remember { mutableStateOf(false) }
    var selectedZipUriForImport by remember { mutableStateOf<Uri?>(null) }

    var geminiApiKey by remember { mutableStateOf("") }
    var geminiModelName by remember { mutableStateOf("gemini-1.5-flash") }

    LaunchedEffect(Unit) {
        geminiApiKey = sharedPreferences.getString(KEY_GEMINI_API_KEY, "") ?: ""
        geminiModelName = sharedPreferences.getString(KEY_GEMINI_MODEL_NAME, "gemini-1.5-flash")
            ?: "gemini-1.5-flash"
    }

    val zipExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
        onResult = { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            val prompts = PromptRepository.loadPrompts(context)
            val pinnedPrompt = PromptRepository.loadPinnedPromptIds(context)
            if (prompts.isEmpty()) {
                Toast.makeText(context, "No prompts to export.", Toast.LENGTH_SHORT).show()
                return@rememberLauncherForActivityResult
            }
            val tempJsonFile = File(context.cacheDir, "prompts.json")
            val tempPinJsonFile = File(context.cacheDir, "pinned_prompts.json")
            val tempImagesDir = File(context.cacheDir, "export_images")
            try {
                val jsonString = json.encodeToString(prompts)
                tempJsonFile.writeText(jsonString)
                val pinString = json.encodeToString(pinnedPrompt)
                tempPinJsonFile.writeText(pinString)
                if (tempImagesDir.exists()) tempImagesDir.deleteRecursively()
                tempImagesDir.mkdirs()
                val imageNamesToExport = mutableSetOf<String>()
                prompts.forEach { prompt ->
                    if (prompt.previewImage.isNotBlank()) {
                        imageNamesToExport.add(prompt.previewImage)
                    }
                    if (prompt.ingredientImage.isNotBlank()) {
                        imageNamesToExport.add(prompt.ingredientImage)
                    }
                }
                imageNamesToExport.forEach { imageName ->
                    val sourceImageFile = File(context.filesDir, "images/$imageName")
                    if (sourceImageFile.exists()) {
                        sourceImageFile.copyTo(
                            File(tempImagesDir, imageName),
                            overwrite = true
                        )
                    }
                }
                context.contentResolver.openOutputStream(uri)?.use { fos ->
                    ZipOutputStream(fos).use { zos ->
                        zos.putNextEntry(ZipEntry("prompts.json"))
                        FileInputStream(tempJsonFile).use { it.copyTo(zos) }
                        zos.closeEntry()
                        zos.putNextEntry(ZipEntry("pinned_prompts.json"))
                        FileInputStream(tempPinJsonFile).use { it.copyTo(zos) }
                        zos.closeEntry()
                        tempImagesDir.listFiles()?.forEach { imageFile ->
                            zos.putNextEntry(ZipEntry("images/${imageFile.name}"))
                            FileInputStream(imageFile).use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }
                Toast.makeText(context, "Prompts exported to ZIP!", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "ZIP Export failed: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                if (tempJsonFile.exists()) tempJsonFile.delete()
                if (tempPinJsonFile.exists()) tempPinJsonFile.delete()
                if (tempImagesDir.exists()) tempImagesDir.deleteRecursively()
            }
        }
    )

    val zipImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                selectedZipUriForImport = uri
                showZipImportConfirmDialog = true
            }
        }
    )

    fun dismissImportDialog() {
        showZipImportConfirmDialog = false
        selectedZipUriForImport = null
    }

    if (showZipImportConfirmDialog && selectedZipUriForImport != null) {
        AlertDialog(
            onDismissRequest = { dismissImportDialog() },
            title = { Text("Confirm Import") },
            text = {
                Text(
                    "Importing from ZIP will replace all current prompts and images. " +
                        "This action cannot be undone. Continue?"
                )
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        val importUri = selectedZipUriForImport!!
                        try {
                            val imagesDir = File(context.filesDir, "images")
                            if (imagesDir.exists()) {
                                imagesDir.listFiles()?.forEach { it.delete() }
                            }
                            PromptRepository.savePrompts(context, emptyList())
                            var jsonString: String? = null
                            var pinString: String? = null
                            val appImagesDir = File(context.filesDir, "images")
                            if (!appImagesDir.exists()) appImagesDir.mkdirs()
                            context.contentResolver.openInputStream(importUri)?.use { fis ->
                                ZipInputStream(fis).use { zis ->
                                    var zipEntry: ZipEntry?
                                    while (zis.nextEntry.also { zipEntry = it } != null) {
                                        val entryName = zipEntry!!.name
                                        if (entryName == "prompts.json") {
                                            jsonString = zis.bufferedReader().readText()
                                        } else if (entryName == "pinned_prompts.json") {
                                            pinString = zis.bufferedReader().readText()
                                        } else if (entryName.startsWith("images/") && !zipEntry!!.isDirectory) {
                                            val imageName = entryName.substringAfter("images/")
                                            if (imageName.isNotBlank()) {
                                                val outputFile = File(appImagesDir, imageName)
                                                FileOutputStream(outputFile).use { fos ->
                                                    zis.copyTo(fos)
                                                }
                                            }
                                        }
                                        zis.closeEntry()
                                    }
                                }
                            }
                            if (jsonString != null) {
                                val importedPrompts =
                                    json.decodeFromString<List<Prompt>>(jsonString)
                                PromptRepository.savePrompts(context, importedPrompts)
                                Toast.makeText(
                                    context,
                                    "Prompts and images imported from ZIP!",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "ZIP Import failed: prompts.json not found.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                            if (pinString != null) {
                                val importedPinned =
                                    json.decodeFromString<Set<String>>(pinString)
                                PromptRepository.savePinnedPromptIds(context, importedPinned)
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            Toast.makeText(
                                context,
                                "ZIP Import failed: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        dismissImportDialog()
                    }
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { dismissImportDialog() }) { Text("Cancel") }
            }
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
        // Extra bottom padding so list content scrolls above the floating bottom bar
        val bottomBarHeight = 88.dp
        LazyColumn(
            contentPadding = PaddingValues(
                start = padding.calculateStartPadding(layoutDirection),
                top = padding.calculateTopPadding(),
                end = padding.calculateEndPadding(layoutDirection),
                bottom = padding.calculateBottomPadding() + bottomBarHeight
            ),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item { Spacer(modifier = Modifier.height(20.dp)) }

            // Section: Data & backup
            item {
                Text(
                    text = "Data & backup",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                )
            }
            item {
                SettingsItemCard(
                    icon = Icons.Default.FileUpload,
                    title = "Backup prompts",
                    subtitle = "Export prompts and images to a ZIP file",
                    containerColor = Color(0xFF40C4FF),
                    iconColor = Color(0xFF003B5C),
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = 4.dp,
                        bottomEnd = 4.dp
                    ),
                    onClick = { zipExportLauncher.launch("BananaPrompts_Export.zip") }
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
            item {
                SettingsItemCard(
                    icon = Icons.Default.FileDownload,
                    title = "Restore from backup",
                    subtitle = "Import prompts from a ZIP file",
                    containerColor = Color(0xFF80da88),
                    iconColor = Color(0xFF00522c),
                    shape = RoundedCornerShape(
                        topStart = 4.dp,
                        topEnd = 4.dp,
                        bottomStart = 20.dp,
                        bottomEnd = 20.dp
                    ),
                    onClick = { zipImportLauncher.launch(arrayOf("application/zip")) }
                )
                Spacer(modifier = Modifier.height(32.dp))
            }

            // Section: AI
            item {
                Text(
                    text = "AI",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                )
            }
            item {
                SettingsGeminiCard(
                    geminiApiKey = geminiApiKey,
                    onApiKeyChange = {
                        geminiApiKey = it
                        sharedPreferences.edit { putString(KEY_GEMINI_API_KEY, it) }
                    },
                    geminiModelName = geminiModelName,
                    onModelNameChange = {
                        geminiModelName = it
                        sharedPreferences.edit { putString(KEY_GEMINI_MODEL_NAME, it) }
                    }
                )
                Spacer(modifier = Modifier.height(32.dp))
            }

            // Section: Info
            item {
                Text(
                    text = "Info",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                )
            }
            item {
                val appInfo = remember {
                    try {
                        val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                        val version = pInfo.versionName ?: "1.0"
                        val build = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            pInfo.longVersionCode
                        } else {
                            @Suppress("DEPRECATION")
                            pInfo.versionCode.toLong()
                        }
                        "Version $version ($build)"
                    } catch (e: Exception) {
                        "Version 1.0"
                    }
                }
                SettingsItemCard(
                    icon = Icons.Default.Info,
                    title = "About",
                    subtitle = appInfo,
                    containerColor = Color(0xFFa1c9ff),
                    iconColor = Color(0xFF0641a0),
                    shape = RoundedCornerShape(20.dp),
                    onClick = { /* placeholder */ }
                )
                Spacer(modifier = Modifier.height(48.dp))
            }
        }
    }
}

@Composable
private fun SettingsItemCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    containerColor: Color,
    iconColor: Color,
    shape: Shape,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "press"
    )

    val animatedShape = remember(shape, pressProgress) {
        if (shape is RoundedCornerShape) {
            object : Shape {
                override fun createOutline(
                    size: Size,
                    layoutDirection: LayoutDirection,
                    density: Density
                ): Outline {
                    val targetPx = with(density) { 20.dp.toPx() }
                    fun lerp(start: Float, stop: Float, fraction: Float) =
                        (1 - fraction) * start + fraction * stop

                    val ts = lerp(shape.topStart.toPx(size, density), targetPx, pressProgress)
                    val te = lerp(shape.topEnd.toPx(size, density), targetPx, pressProgress)
                    val bs = lerp(shape.bottomStart.toPx(size, density), targetPx, pressProgress)
                    val be = lerp(shape.bottomEnd.toPx(size, density), targetPx, pressProgress)

                    return Outline.Rounded(
                        androidx.compose.ui.geometry.RoundRect(
                            rect = androidx.compose.ui.geometry.Rect(
                                0f, 0f, size.width, size.height
                            ),
                            topLeft = androidx.compose.ui.geometry.CornerRadius(ts),
                            topRight = androidx.compose.ui.geometry.CornerRadius(te),
                            bottomRight = androidx.compose.ui.geometry.CornerRadius(be),
                            bottomLeft = androidx.compose.ui.geometry.CornerRadius(bs)
                        )
                    )
                }
            }
        } else shape
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(animatedShape),
        shape = animatedShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        ListItem(
            headlineContent = {
                Text(
                    text = title,
                    fontWeight = FontWeight.Normal,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            supportingContent = {
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            leadingContent = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            modifier = Modifier
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick
                )
                .padding(vertical = 4.dp),
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

@Composable
private fun SettingsGeminiCard(
    geminiApiKey: String,
    onApiKeyChange: (String) -> Unit,
    geminiModelName: String,
    onModelNameChange: (String) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "press"
    )

    val shape = RoundedCornerShape(20.dp)
    val animatedShape = remember(pressProgress) {
        object : Shape {
            override fun createOutline(
                size: Size,
                layoutDirection: LayoutDirection,
                density: Density
            ): Outline {
                val targetPx = with(density) { 20.dp.toPx() }
                fun lerp(start: Float, stop: Float, fraction: Float) =
                    (1 - fraction) * start + fraction * stop
                val ts = lerp(shape.topStart.toPx(size, density), targetPx, pressProgress)
                val te = lerp(shape.topEnd.toPx(size, density), targetPx, pressProgress)
                val bs = lerp(shape.bottomStart.toPx(size, density), targetPx, pressProgress)
                val be = lerp(shape.bottomEnd.toPx(size, density), targetPx, pressProgress)
                return Outline.Rounded(
                    androidx.compose.ui.geometry.RoundRect(
                        rect = androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height),
                        topLeft = androidx.compose.ui.geometry.CornerRadius(ts),
                        topRight = androidx.compose.ui.geometry.CornerRadius(te),
                        bottomRight = androidx.compose.ui.geometry.CornerRadius(be),
                        bottomLeft = androidx.compose.ui.geometry.CornerRadius(bs)
                    )
                )
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().clip(animatedShape),
        shape = animatedShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            ListItem(
                headlineContent = {
                    Text(
                        "Gemini API",
                        fontWeight = FontWeight.Normal,
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                supportingContent = {
                    Text(
                        "API key and model",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingContent = {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFD9BAFD)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SmartToy,
                            contentDescription = null,
                            tint = Color(0xFF5629A4),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                modifier = Modifier.padding(vertical = 4.dp),
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )

            OutlinedTextField(
                value = geminiApiKey,
                onValueChange = onApiKeyChange,
                label = { Text("API Key") },
                placeholder = { Text("Enter your Gemini API key") },
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = geminiModelName,
                onValueChange = onModelNameChange,
                label = { Text("Model Name") },
                placeholder = { Text("gemini-1.5-flash") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Your API key is stored locally and securely. Never share it with anyone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
