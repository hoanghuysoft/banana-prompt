package com.techfox.bananaprompt.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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


    var selectedSortOption by remember { mutableStateOf(SortOption.LatestFirst) }
    var sortDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(key1 = navController.currentBackStackEntry) {
        isLoading = true
        prompts = PromptRepository.loadPrompts(context)
        pinnedPromptIds = PromptRepository.loadPinnedPromptIds(context)
        isLoading = false
    }

    val processedPrompts by remember(prompts, selectedSortOption) {
        derivedStateOf {
            val filtered = prompts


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



    // Featured prompts: top copied prompts (>= 10 copies), up to 5
    val featuredPrompts by remember(processedPrompts) {
        derivedStateOf {
            processedPrompts.filter { it.copyCount >= 10 }
                .sortedByDescending { it.copyCount }
                .take(5)
        }
    }

    val pinnedPromptsList by remember(processedPrompts, pinnedPromptIds) {
        derivedStateOf {
            processedPrompts.filter { pinnedPromptIds.contains(it.id) }
        }
    }

    val regularPrompts by remember(processedPrompts, featuredPrompts, pinnedPromptsList) {
        derivedStateOf {
            val excluded = (featuredPrompts + pinnedPromptsList).toSet()
            if (excluded.isEmpty()) processedPrompts else processedPrompts - excluded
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
            onDismissRequest = { selectedPromptForPin = null },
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
                        selectedPromptForPin = null
                    }) {
                        Text(if (pinnedPromptIds.contains(prompt.id)) "Unpin" else "Pin")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedPromptForPin = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.techfox.bananaprompt.R.mipmap.ic_launcher_foreground),
                            contentDescription = "App Logo",
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Banana",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate(Screen.AddPrompt.route) },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add Prompt"
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = modifier.fillMaxSize().padding(innerPadding)) {
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (prompts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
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
                            "Get started by adding your first AI prompt.",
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
                        bottom = 80.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                ) {

                if (pinnedPromptsList.isNotEmpty()) {
                    item(span = { GridItemSpan(this.maxLineSpan) }) {
                        Column {
                            Text(
                                text = "Pinned",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "Your favorite prompts",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    item(span = { GridItemSpan(this.maxLineSpan) }) {
                        HorizontalMultiBrowseCarousel(
                            state = rememberCarouselState { pinnedPromptsList.size },
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .padding(vertical = 8.dp),
                            preferredItemWidth = 220.dp,
                            itemSpacing = 8.dp,
                            contentPadding = PaddingValues(horizontal = 0.dp)
                        ) { index ->
                            val prompt = pinnedPromptsList[index]
                            PromptCard(
                                prompt = prompt,
                                onClick = {
                                    navController.navigate(
                                        Screen.PromptDetail.createRoute(prompt.id)
                                    )
                                },
                                onLongClick = {
                                    selectedPromptForPin = prompt
                                },
                                modifier = Modifier
                                    .height(260.dp)
                                    .maskClip(MaterialTheme.shapes.extraLarge),
                                isPinned = true,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope
                            )
                        }
                    }
                    item(span = { GridItemSpan(this.maxLineSpan) }) {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                if (featuredPrompts.isNotEmpty()) {
                    item(span = { GridItemSpan(this.maxLineSpan) }) {
                        Column {
                            Text(
                                text = "Featured Prompts",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "Most copied prompts",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    item(span = { GridItemSpan(this.maxLineSpan) }) {
                        HorizontalMultiBrowseCarousel(
                            state = rememberCarouselState { featuredPrompts.size },
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .padding(vertical = 8.dp),
                            preferredItemWidth = 220.dp,
                            itemSpacing = 8.dp,
                            contentPadding = PaddingValues(horizontal = 0.dp)
                        ) { index ->
                            val prompt = featuredPrompts[index]
                            PromptCard(
                                prompt = prompt,
                                onClick = {
                                    navController.navigate(
                                        Screen.PromptDetail.createRoute(prompt.id)
                                    )
                                },
                                onLongClick = {
                                    selectedPromptForPin = prompt
                                },
                                modifier = Modifier
                                    .height(260.dp)
                                    .maskClip(MaterialTheme.shapes.extraLarge),
                                isPinned = pinnedPromptIds.contains(prompt.id),
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope
                            )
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
                            selectedPromptForPin = prompt
                        },
                        isPinned = pinnedPromptIds.contains(prompt.id),
                        // Pass scopes here
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        modifier = Modifier.height(260.dp)
                    )
                }
                }
            }
        }
    }
}