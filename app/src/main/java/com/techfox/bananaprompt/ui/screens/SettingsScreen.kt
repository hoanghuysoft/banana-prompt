package com.techfox.bananaprompt.ui.screens

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptRepository
import com.techfox.bananaprompt.ui.components.liquidglass.LocalBackdrop
import com.techfox.bananaprompt.ui.components.liquidglass.LiquidButton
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
    val backdrop = LocalBackdrop.current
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
                prompts.forEach { prompt ->
                    if (prompt.previewImage.isNotBlank()) {
                        val sourceImageFile =
                            File(context.filesDir, "images/${prompt.previewImage}")
                        if (sourceImageFile.exists()) {
                            sourceImageFile.copyTo(
                                File(tempImagesDir, prompt.previewImage),
                                overwrite = true
                            )
                        }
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

    if (showZipImportConfirmDialog && selectedZipUriForImport != null) {
        AlertDialog(
            onDismissRequest = {
            },
            title = { Text("Confirm Import") },
            text = { Text("Importing from ZIP will replace all current prompts and images. This action cannot be undone. Continue?") },
            confirmButton = {
                TextButton(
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
                                        } else if (entryName.startsWith("images/") && !zipEntry.isDirectory) {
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
                        } finally {
                        }
                    }
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                    }
                ) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Settings",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Data Management Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text(
                            "Data Management",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        "Backup and restore your prompts and images",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (backdrop != null) {
                            LiquidButton(
                                onClick = { zipExportLauncher.launch("BananaPrompts_Export.zip") },
                                backdrop = backdrop,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FileUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Backup")
                            }

                            LiquidButton(
                                onClick = { zipImportLauncher.launch(arrayOf("application/zip")) },
                                backdrop = backdrop,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FileDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Restore")
                            }
                        }
                    }
                }
            }

            // Gemini AI Settings Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text(
                            "Gemini AI Settings",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedTextField(
                        value = geminiApiKey,
                        onValueChange = {
                            geminiApiKey = it
                            sharedPreferences.edit { putString(KEY_GEMINI_API_KEY, it) }
                        },
                        label = { Text("API Key") },
                        placeholder = { Text("Enter your Gemini API key") },
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                    )

                    OutlinedTextField(
                        value = geminiModelName,
                        onValueChange = {
                            geminiModelName = it
                            sharedPreferences.edit { putString(KEY_GEMINI_MODEL_NAME, it) }
                        },
                        label = { Text("Model Name") },
                        placeholder = { Text("gemini-1.5-flash") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )

                    Text(
                        text = "Your API key is stored locally and securely. Never share it with anyone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
