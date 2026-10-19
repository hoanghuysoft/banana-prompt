package com.techfox.bananaprompt.ui.screens

import android.widget.Toast
import java.io.File
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.rounded.Add
import androidx.compose.runtime.collectAsState
import com.techfox.bananaprompt.data.Ingredient
import com.techfox.bananaprompt.ui.components.core.EmptyState
import com.techfox.bananaprompt.ui.components.core.EmptyStateAction
import com.techfox.bananaprompt.ui.components.core.EmptyStateTone
import com.techfox.bananaprompt.ui.components.ingredient.AddIngredientDialog
import com.techfox.bananaprompt.ui.components.ingredient.IngredientCard
import com.techfox.bananaprompt.ui.components.ingredient.IngredientDetailBottomSheet
import com.techfox.bananaprompt.ui.viewmodel.IngredientViewModel

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3Api::class)
@Composable
fun IngredientScreen(
    navController: NavController,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    viewModel: IngredientViewModel = viewModel()
) {
    val context = LocalContext.current
    val ingredientsDir = remember(context) { File(context.filesDir, "ingredients") }
    val ingredients by viewModel.ingredients.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var selectedIngredient by remember { mutableStateOf<Ingredient?>(null) }

    val savedStateHandle = navController.currentBackStackEntry?.savedStateHandle
    val shouldShowAdd by savedStateHandle?.getStateFlow("showAddIngredient", false)?.collectAsState(initial = false) ?: remember { mutableStateOf(false) }

    LaunchedEffect(shouldShowAdd) {
        if (shouldShowAdd) {
            showAddDialog = true
            savedStateHandle?.set("showAddIngredient", false)
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = "Ingredients",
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
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = Color.Transparent,
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (ingredients.isEmpty()) {
                EmptyState(
                    title = "No ingredients saved yet",
                    description = "Add character faces, reference images or ingredients to use in your prompts.",
                    icon = Icons.Outlined.PermMedia,
                    tone = EmptyStateTone.Primary,
                    primaryAction = EmptyStateAction(
                        label = "Add Ingredient",
                        onClick = { showAddDialog = true },
                        icon = Icons.Rounded.Add
                    )
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = 80.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = ingredients,
                        key = { it.id },
                        contentType = { "ingredient_card" }
                    ) { ingredient ->
                        IngredientCard(
                            ingredient = ingredient,
                            onClick = { selectedIngredient = ingredient },
                            ingredientsDir = ingredientsDir
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddIngredientDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, uri, useEncryption ->
                viewModel.addIngredient(
                    name = name,
                    imageUri = uri,
                    useEncryption = useEncryption,
                    onSuccess = {
                        showAddDialog = false
                    },
                    onError = { error ->
                        Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        )
    }

    selectedIngredient?.let { ingredient ->
        IngredientDetailBottomSheet(
            ingredient = ingredient,
            onDismiss = { selectedIngredient = null },
            onCopyClick = {
                viewModel.copyToClipboard(
                    ingredient = ingredient,
                    onSuccess = {
                        Toast.makeText(context, "Image copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    onError = {
                        Toast.makeText(context, "Copy failed", Toast.LENGTH_SHORT).show()
                    }
                )
            },
            onDeleteClick = {
                viewModel.deleteIngredient(ingredient.id) {
                    selectedIngredient = null
                }
            }
        )
    }
}
