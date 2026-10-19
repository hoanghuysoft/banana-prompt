package com.techfox.bananaprompt.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.rounded.Add
import com.techfox.bananaprompt.R
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.navigation.Screen
import com.techfox.bananaprompt.ui.components.PromptCard
import com.techfox.bananaprompt.ui.components.core.EmptyState
import com.techfox.bananaprompt.ui.components.core.EmptyStateAction
import com.techfox.bananaprompt.ui.components.core.EmptyStateTone
import com.techfox.bananaprompt.ui.components.home.FeaturedPromptsCarousel
import com.techfox.bananaprompt.ui.components.home.PromptPinDialog
import com.techfox.bananaprompt.ui.components.home.SortDropdown
import com.techfox.bananaprompt.ui.viewmodel.HomeViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun HomeScreen(
    navController: NavController,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    viewModel: HomeViewModel = viewModel()
) {
    val context = LocalContext.current
    val imagesDir = remember(context) { File(context.filesDir, "images") }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedPromptForPin by remember { mutableStateOf<Prompt?>(null) }

    PromptPinDialog(
        prompt = selectedPromptForPin,
        isPinned = selectedPromptForPin?.let { uiState.pinnedPromptIds.contains(it.id) } ?: false,
        canPinMore = uiState.pinnedPromptIds.size < 10,
        onConfirm = {
            selectedPromptForPin?.let { viewModel.togglePin(it) }
        },
        onDismiss = { selectedPromptForPin = null }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.google_logo),
                            contentDescription = "App Logo",
                            modifier = Modifier.size(28.dp)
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
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        Box(modifier = modifier.fillMaxSize().padding(innerPadding)) {
            val isAllEmpty = uiState.featuredPrompts.isEmpty() &&
                    uiState.pinnedPrompts.isEmpty() &&
                    uiState.regularPrompts.isEmpty()

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (isAllEmpty) {
                EmptyState(
                    title = "You're new. There is nothing here, yet.",
                    description = "Get started by adding your first AI banana prompt.",
                    icon = Icons.Outlined.FolderOpen,
                    tone = EmptyStateTone.Primary,
                    primaryAction = EmptyStateAction(
                        label = "Add Prompt",
                        onClick = { navController.navigate(Screen.AddPrompt.route) },
                        icon = Icons.Rounded.Add
                    )
                )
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
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (uiState.pinnedPrompts.isNotEmpty()) {
                        item(
                            key = "pinned_carousel",
                            span = { GridItemSpan(this.maxLineSpan) },
                            contentType = "carousel"
                        ) {
                            FeaturedPromptsCarousel(
                                title = "Pinned",
                                subtitle = "Your favorite prompts",
                                prompts = uiState.pinnedPrompts,
                                pinnedPromptIds = uiState.pinnedPromptIds,
                                onPromptClick = { prompt ->
                                    navController.navigate(Screen.PromptDetail.createRoute(prompt.id))
                                },
                                onPromptLongClick = { prompt ->
                                    selectedPromptForPin = prompt
                                },
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                imagesDir = imagesDir
                            )
                        }
                        item(
                            key = "pinned_spacer",
                            span = { GridItemSpan(this.maxLineSpan) },
                            contentType = "spacer"
                        ) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    if (uiState.featuredPrompts.isNotEmpty()) {
                        item(
                            key = "featured_carousel",
                            span = { GridItemSpan(this.maxLineSpan) },
                            contentType = "carousel"
                        ) {
                            FeaturedPromptsCarousel(
                                title = "Featured Prompts",
                                subtitle = "Most copied prompts",
                                prompts = uiState.featuredPrompts,
                                pinnedPromptIds = uiState.pinnedPromptIds,
                                onPromptClick = { prompt ->
                                    navController.navigate(Screen.PromptDetail.createRoute(prompt.id))
                                },
                                onPromptLongClick = { prompt ->
                                    selectedPromptForPin = prompt
                                },
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                imagesDir = imagesDir
                            )
                        }
                        item(
                            key = "featured_spacer",
                            span = { GridItemSpan(this.maxLineSpan) },
                            contentType = "spacer"
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    if (uiState.regularPrompts.isNotEmpty()) {
                        item(
                            key = "regular_header",
                            span = { GridItemSpan(this.maxLineSpan) },
                            contentType = "header"
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (uiState.featuredPrompts.isEmpty()) "All Prompts" else "More Prompts",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                SortDropdown(
                                    selectedOption = uiState.sortOption,
                                    onOptionSelected = { viewModel.setSortOption(it) }
                                )
                            }
                        }
                    }

                    items(
                        items = uiState.regularPrompts,
                        key = { it.id },
                        contentType = { "prompt_card" }
                    ) { prompt ->
                        PromptCard(
                            prompt = prompt,
                            onClick = {
                                navController.navigate(Screen.PromptDetail.createRoute(prompt.id))
                            },
                            onLongClick = {
                                selectedPromptForPin = prompt
                            },
                            isPinned = { uiState.pinnedPromptIds.contains(prompt.id) },
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            imagesDir = imagesDir,
                            modifier = Modifier.height(260.dp)
                        )
                    }
                }
            }
        }
    }
}