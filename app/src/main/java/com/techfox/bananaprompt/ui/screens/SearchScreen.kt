package com.techfox.bananaprompt.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techfox.bananaprompt.ui.components.PromptCard
import com.techfox.bananaprompt.ui.components.core.EmptyState
import com.techfox.bananaprompt.ui.components.core.EmptyStatePresets
import com.techfox.bananaprompt.ui.utils.AdaptiveGridCells
import com.techfox.bananaprompt.ui.viewmodel.SearchViewModel
import dev.liquiddroid.compose.GlassRecipe
import dev.liquiddroid.compose.LiquidPane
import dev.liquiddroid.compose.material3.Scaffold
import java.io.File

@Composable
fun SearchScreen(
    onPromptClick: (String) -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    viewModel: SearchViewModel = viewModel()
) {
    val context = LocalContext.current
    val imagesDir = remember(context) { File(context.filesDir, "images") }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val searchBarState = rememberSearchBarState(initialValue = SearchBarValue.Expanded)
    val textFieldState = rememberTextFieldState(initialText = uiState.query)
    val layoutDirection = LocalLayoutDirection.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect {
            viewModel.onQueryChange(it)
        }
    }

    LaunchedEffect(uiState.query) {
        if (textFieldState.text.toString() != uiState.query) {
            textFieldState.setTextAndPlaceCursorAtEnd(uiState.query)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LiquidPane(
                shape = CircleShape,
                recipe = GlassRecipe.RegularMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics {
                        isTraversalGroup = true
                        traversalIndex = -1f
                    }
            ) {
                SearchBarDefaults.InputField(
                    textFieldState = textFieldState,
                    searchBarState = searchBarState,
                    onSearch = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search Prompts") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (textFieldState.text.isNotBlank()) {
                            IconButton(onClick = {
                                textFieldState.clearText()
                                viewModel.clearQuery()
                            }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        val gridBottomPadding = maxOf(innerPadding.calculateBottomPadding(), navBarBottom + 88.dp)

        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (uiState.query.isBlank()) {
            if (uiState.trendingPrompts.isEmpty()) {
                EmptyState(
                    title = "Search for your prompts",
                    description = "Type keywords or model names to find your saved prompts.",
                    icon = Icons.Default.Search,
                    modifier = Modifier.padding(innerPadding)
                )
            } else {
                LazyVerticalGrid(
                    columns = AdaptiveGridCells(minCellWidth = 185.dp, minColumns = 2),
                    contentPadding = PaddingValues(
                        start = innerPadding.calculateStartPadding(layoutDirection) + 16.dp,
                        end = innerPadding.calculateEndPadding(layoutDirection) + 16.dp,
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        bottom = gridBottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(
                        key = "trending_header",
                        span = { GridItemSpan(this.maxLineSpan) },
                        contentType = "header"
                    ) {
                        Text(
                            text = "Trending prompt",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 4.dp, bottom = 0.dp)
                        )
                    }
                    items(
                        items = uiState.trendingPrompts,
                        key = { it.id },
                        contentType = { "prompt_card" }
                    ) { prompt ->
                        PromptCard(
                            prompt = prompt,
                            onClick = {
                                onPromptClick(prompt.id)
                            },
                            onLongClick = { viewModel.togglePin(prompt) },
                            isPinned = { uiState.pinnedPromptIds.contains(prompt.id) },
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            imagesDir = imagesDir,
                            modifier = Modifier.height(260.dp)
                        )
                    }
                }
            }
        } else if (uiState.filteredPrompts.isEmpty()) {
            EmptyStatePresets.NoSearchResults(
                query = uiState.query,
                onClear = {
                    textFieldState.clearText()
                    viewModel.clearQuery()
                },
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyVerticalGrid(
                columns = AdaptiveGridCells(minCellWidth = 185.dp, minColumns = 2),
                contentPadding = PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection) + 16.dp,
                    end = innerPadding.calculateEndPadding(layoutDirection) + 16.dp,
                    top = innerPadding.calculateTopPadding() + 16.dp,
                    bottom = gridBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = uiState.filteredPrompts,
                    key = { it.id },
                    contentType = { "prompt_card" }
                ) { prompt ->
                    PromptCard(
                        prompt = prompt,
                        onClick = {
                            onPromptClick(prompt.id)
                        },
                        onLongClick = { viewModel.togglePin(prompt) },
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
