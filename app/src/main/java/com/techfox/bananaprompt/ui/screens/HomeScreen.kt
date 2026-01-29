package com.techfox.bananaprompt.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptRepository
import com.techfox.bananaprompt.navigation.Screen
import com.techfox.bananaprompt.ui.components.PromptCard
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

enum class SortOption(val displayName: String) {
    LatestFirst("Latest first"),
    OldestFirst("Oldest first"),
    NameAscending("Name (A-Z)"),
    NameDescending("Name (Z-A)"),
    MostCopiedFirst("Most copied first")
}

@OptIn(
    ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class,
    ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class
)
@Composable
fun HomeScreen(
    navController: NavController,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    val context = LocalContext.current
    var prompts by remember { mutableStateOf<List<Prompt>>(emptyList()) }
    var pinnedPromptIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedPromptForPin by remember { mutableStateOf<Prompt?>(null) }

    val searchFieldState = rememberTextFieldState()
    var searchBarActive by rememberSaveable { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var selectedSortOption by remember { mutableStateOf(SortOption.LatestFirst) }
    var sortDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(key1 = navController.currentBackStackEntry) {
        isLoading = true
        prompts = PromptRepository.loadPrompts(context)
        pinnedPromptIds = PromptRepository.loadPinnedPromptIds(context)
        isLoading = false
    }

    val currentSearchQuery = searchFieldState.text.toString()

    val processedPrompts by remember(prompts, currentSearchQuery, selectedSortOption) {
        derivedStateOf {
            val filtered = if (currentSearchQuery.isBlank()) {
                prompts
            } else {
                prompts.filter {
                    it.title.contains(currentSearchQuery, ignoreCase = true) ||
                            it.promptText.contains(currentSearchQuery, ignoreCase = true)
                }
            }

            when (selectedSortOption) {
                SortOption.LatestFirst -> filtered.sortedByDescending {
                    try {
                        LocalDateTime.parse(it.createdDate, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                    } catch (_: Exception) {
                        LocalDateTime.MIN
                    }
                }

                SortOption.OldestFirst -> filtered.sortedBy {
                    try {
                        LocalDateTime.parse(it.createdDate, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                    } catch (_: Exception) {
                        LocalDateTime.MAX
                    }
                }

                SortOption.NameAscending -> filtered.sortedBy { it.title.lowercase() }
                SortOption.NameDescending -> filtered.sortedByDescending { it.title.lowercase() }
                SortOption.MostCopiedFirst -> filtered.sortedByDescending { it.copyCount }
            }
        }
    }

    val searchSuggestions by remember(currentSearchQuery, prompts) {
        derivedStateOf {
            if (currentSearchQuery.isBlank() && searchBarActive) {
                emptyList()
            } else if (currentSearchQuery.isNotBlank()) {
                prompts.filter {
                    it.title.contains(currentSearchQuery, ignoreCase = true) ||
                            it.promptText.contains(currentSearchQuery, ignoreCase = true)
                }.take(5)
            } else {
                emptyList()
            }
        }
    }

    // Featured prompts: pinned prompts (up to 10) or high copy count prompts (>= 10)
    val featuredPrompts by remember(processedPrompts, pinnedPromptIds) {
        derivedStateOf {
            val pinned = processedPrompts.filter { pinnedPromptIds.contains(it.id) }.take(10)
            pinned.ifEmpty {
                processedPrompts.filter { it.copyCount >= 10 }
                    .sortedByDescending { it.copyCount }
                    .take(5)
            }
        }
    }

    val regularPrompts by remember(processedPrompts, featuredPrompts) {
        derivedStateOf {
            if (featuredPrompts.isEmpty()) processedPrompts else processedPrompts - featuredPrompts.toSet()
        }
    }

    fun togglePin(prompt: Prompt) {
        if (pinnedPromptIds.contains(prompt.id)) {
            pinnedPromptIds = pinnedPromptIds - prompt.id
        } else if (pinnedPromptIds.size < 10) {
            pinnedPromptIds = pinnedPromptIds + prompt.id
        }
        PromptRepository.savePinnedPromptIds(context, pinnedPromptIds)
    }

    selectedPromptForPin?.let { prompt ->
        AlertDialog(
            onDismissRequest = { },
            title = { Text(if (pinnedPromptIds.contains(prompt.id)) "Unpin Prompt?" else "Pin Prompt?") },
            text = {
                if (pinnedPromptIds.contains(prompt.id)) {
                    Text("Remove this prompt from featured section?")
                } else if (pinnedPromptIds.size >= 10) {
                    Text("You can only pin up to 10 prompts. Unpin another prompt first.")
                } else {
                    Text("Pin this prompt to featured section?")
                }
            },
            confirmButton = {
                if (pinnedPromptIds.size < 10 || pinnedPromptIds.contains(prompt.id)) {
                    TextButton(onClick = {
                        togglePin(prompt)
                    }) {
                        Text(if (pinnedPromptIds.contains(prompt.id)) "Unpin" else "Pin")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .animateContentSize()
                .padding(horizontal = if (!searchBarActive) 16.dp else 0.dp)
                .semantics { isTraversalGroup = true }
        ) {
            SearchBar(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .semantics { traversalIndex = -1f },
                inputField = {
                    SearchBarDefaults.InputField(
                        query = searchFieldState.text.toString(),
                        onQueryChange = { searchFieldState.edit { replace(0, length, it) } },
                        onSearch = {
                            searchBarActive = false
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        },
                        expanded = searchBarActive,
                        onExpandedChange = { searchBarActive = it },
                        placeholder = { Text("Search Prompts") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                        trailingIcon = {
                            if (searchFieldState.text.isNotBlank()) {
                                IconButton(onClick = {
                                    searchFieldState.edit {
                                        replace(0, length, "")
                                    }
                                }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                                }
                            }
                        }
                    )
                },
                expanded = searchBarActive,
                onExpandedChange = {
                    searchBarActive = it
                    if (!it) {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                },
            ) {
                if (searchSuggestions.isNotEmpty()) {
                    searchSuggestions.forEach { suggestionPrompt ->
                        ListItem(
                            headlineContent = { Text(suggestionPrompt.title) },
                            supportingContent = { Text(suggestionPrompt.promptText, maxLines = 1) },
                            modifier = Modifier
                                .clickable {
                                    searchFieldState.edit {
                                        replace(0, length, suggestionPrompt.title)
                                    }
                                    searchBarActive = false
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                                .fillMaxWidth()
                        )
                    }
                } else if (currentSearchQuery.isNotBlank()) {
                    Text(
                        text = "No suggestions found",
                        modifier = Modifier
                            .padding(16.dp)
                            .align(Alignment.CenterHorizontally)
                    )
                }
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (prompts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.Android,
                        contentDescription = "No Prompts",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "You're new. There is nothing here, yet.",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Get started by adding your first AI prompt in the Editor.",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    ElevatedButton(onClick = { navController.navigate(Screen.AddPrompt.route) }) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = "Add Prompt",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add New Prompt")
                    }
                }
            }
        } else if (currentSearchQuery.isNotBlank() && processedPrompts.isEmpty() && !searchBarActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = "No Results",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "No prompts found",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Try a different search term.",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                if (featuredPrompts.isNotEmpty()) {
                    item(span = { GridItemSpan(this.maxLineSpan) }) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Featured Prompts",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Text(
                                        text = if (pinnedPromptIds.isNotEmpty()) "Your pinned prompts" else "Most copied prompts",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                                if (pinnedPromptIds.isNotEmpty()) {
                                    Icon(
                                        Icons.Filled.PushPin,
                                        contentDescription = "Pinned",
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                    item(span = { GridItemSpan(this.maxLineSpan) }) {
                        LazyRow(
                            contentPadding = PaddingValues(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(featuredPrompts) { prompt ->
                                Box {
                                    PromptCard(
                                        prompt = prompt,
                                        onClick = {
                                            navController.navigate(
                                                Screen.PromptDetail.createRoute(prompt.id)
                                            )
                                        },
                                        onLongClick = {
                                        },
                                        modifier = Modifier.width(280.dp),
                                        isPinned = pinnedPromptIds.contains(prompt.id),
                                        // Pass scopes here
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope
                                    )
                                }
                            }
                        }
                    }
                    item(span = { GridItemSpan(this.maxLineSpan) }) {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                if (regularPrompts.isNotEmpty()) {
                    item(span = { GridItemSpan(this.maxLineSpan) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (featuredPrompts.isEmpty() && processedPrompts.isNotEmpty()) "All Prompts" else "More Prompts",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            ExposedDropdownMenuBox(
                                expanded = sortDropdownExpanded,
                                onExpandedChange = { sortDropdownExpanded = !sortDropdownExpanded },
                                modifier = Modifier
                                    .width(150.dp)
                            ) {
                                TextField(
                                    value = selectedSortOption.displayName,
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(
                                            expanded = sortDropdownExpanded
                                        )
                                    },
                                    modifier = Modifier.menuAnchor(
                                        ExposedDropdownMenuAnchorType.PrimaryEditable,
                                        enabled = true
                                    ),
                                    colors = ExposedDropdownMenuDefaults.textFieldColors(),
                                    textStyle = MaterialTheme.typography.bodyMedium
                                )
                                ExposedDropdownMenu(
                                    expanded = sortDropdownExpanded,
                                    onDismissRequest = { sortDropdownExpanded = false }
                                ) {
                                    SortOption.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    option.displayName,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            },
                                            onClick = {
                                                selectedSortOption = option
                                                sortDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                items(regularPrompts) { prompt ->
                    PromptCard(
                        prompt = prompt,
                        onClick = {
                            navController.navigate(Screen.PromptDetail.createRoute(prompt.id))
                        },
                        onLongClick = {
                        },
                        isPinned = pinnedPromptIds.contains(prompt.id),
                        // Pass scopes here
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope
                    )
                }
            }
        }
    }
}