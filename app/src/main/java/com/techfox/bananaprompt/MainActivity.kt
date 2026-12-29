package com.techfox.bananaprompt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import com.techfox.bananaprompt.navigation.AppPage
import com.techfox.bananaprompt.navigation.AppRootTabs
import com.techfox.bananaprompt.navigation.AppRoutes
import com.techfox.bananaprompt.navigation.changesTab
import com.techfox.bananaprompt.ui.components.PromptCard
import com.techfox.bananaprompt.ui.components.detail.FullScreenImageViewer
import com.techfox.bananaprompt.ui.screens.AddPromptScreen
import com.techfox.bananaprompt.ui.screens.HomeScreen
import com.techfox.bananaprompt.ui.screens.IngredientScreen
import com.techfox.bananaprompt.ui.screens.OutfitScreen
import com.techfox.bananaprompt.ui.screens.PromptDetailScreen
import com.techfox.bananaprompt.ui.screens.SettingsScreen
import com.techfox.bananaprompt.ui.theme.readGlassAppearance
import com.techfox.bananaprompt.ui.theme.saveGlassAppearance
import com.techfox.bananaprompt.ui.viewmodel.SearchViewModel
import dev.liquiddroid.compose.GlassSettings
import dev.liquiddroid.compose.LiquidGlassTheme
import dev.liquiddroid.compose.LiquidTabHost
import dev.liquiddroid.liquid.GlassAppearance
import io.github.neoruaa.glasmio.core.IosCardGroupSpacing
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost as GlassBackdropHost
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider as GlassBackdropProvider
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.rememberDetachedSharedGlassBackdrop
import io.github.neoruaa.glasmio.glass.rememberSharedGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.scaffold.GlasmioAdaptiveNavigationDefaults as GlassAdaptiveNavigationDefaults
import io.github.neoruaa.glasmio.scaffold.GlasmioAdaptiveNavigationScaffold as GlassAdaptiveNavigationScaffold
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration as GlassContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView as GlassContentUnavailableView
import io.github.neoruaa.glasmio.scaffold.GlasmioFloatingSearch as GlassFloatingSearch
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderAction as GlassHeaderAction
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderGroup as GlassHeaderGroup
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderMotion as GlassHeaderMotion
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderScrollState as GlassHeaderScrollState
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderSpec as GlassHeaderSpec
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationBackMenu as GlassNavigationBackMenu
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationBarWithTrailingItem as GlassNavigationBarWithTrailingItem
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationLayout as GlassNavigationLayout
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationOperation as GlassNavigationOperation
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationPhase as GlassNavigationPhase
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationScaffold as GlassNavigationScaffold
import io.github.neoruaa.glasmio.scaffold.GlasmioPageTitle as GlassPageTitle
import io.github.neoruaa.glasmio.scaffold.glasmioHorizontalContentPadding as glassHorizontalContentPadding
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationBarBottomMargin as glassNavigationBarBottomMargin
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationBarStyle as glassNavigationBarStyle
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationLayout as glassNavigationLayout
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationScrollHint as glassNavigationScrollHint
import io.github.neoruaa.glasmio.scaffold.navigation.GlasmioNavDisplay as GlassNavDisplay
import io.github.neoruaa.glasmio.scaffold.navigation.GlasmioNavHeaderMotion as GlassNavHeaderMotion
import io.github.neoruaa.glasmio.scaffold.navigation.iosPopTransitionSpec
import io.github.neoruaa.glasmio.scaffold.navigation.iosPredictivePopTransitionSpec
import io.github.neoruaa.glasmio.scaffold.navigation.iosTransitionSpec
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioAdaptiveNavigationState as rememberGlassAdaptiveNavigationState
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior as rememberGlassFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderCollapseState as rememberGlassHeaderCollapseState
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdgeState as rememberGlassHeaderScrollEdgeState
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioNavigationScrollState as rememberGlassNavigationScrollState
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioSearchTransition as rememberGlassSearchTransition
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBarStyle as GlassNavigationBarStyle
import io.github.neoruaa.glasmio.ui.GlasmioTabItem as GlassTabItem
import io.github.neoruaa.glasmio.ui.GlasmioTextSelectionHost as GlassTextSelectionHost
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import androidx.compose.material3.Text
import java.io.File

private val baseTabs = listOf(
    GlassTabItem<AppPage>(AppPage.Home, "Home", SfSymbol.House),
    GlassTabItem<AppPage>(AppPage.Ingredients, "Ingredients", SfSymbol.SquareStack),
    GlassTabItem<AppPage>(AppPage.Outfits, "Outfits", SfSymbol.Layers),
    GlassTabItem<AppPage>(AppPage.Settings, "Settings", SfSymbol.Gearshape),
)

private val homeSelectedTabs = listOf(
    GlassTabItem<AppPage>(AppPage.Home, "Home", SfSymbol.HouseFilled),
    GlassTabItem<AppPage>(AppPage.Ingredients, "Ingredients", SfSymbol.SquareStack),
    GlassTabItem<AppPage>(AppPage.Outfits, "Outfits", SfSymbol.Layers),
    GlassTabItem<AppPage>(AppPage.Settings, "Settings", SfSymbol.Gearshape),
)

private val ingredientsSelectedTabs = listOf(
    GlassTabItem<AppPage>(AppPage.Home, "Home", SfSymbol.House),
    GlassTabItem<AppPage>(AppPage.Ingredients, "Ingredients", SfSymbol.SquareStackFilled),
    GlassTabItem<AppPage>(AppPage.Outfits, "Outfits", SfSymbol.Layers),
    GlassTabItem<AppPage>(AppPage.Settings, "Settings", SfSymbol.Gearshape),
)

private val outfitsSelectedTabs = listOf(
    GlassTabItem<AppPage>(AppPage.Home, "Home", SfSymbol.House),
    GlassTabItem<AppPage>(AppPage.Ingredients, "Ingredients", SfSymbol.SquareStack),
    GlassTabItem<AppPage>(AppPage.Outfits, "Outfits", SfSymbol.Layers),
    GlassTabItem<AppPage>(AppPage.Settings, "Settings", SfSymbol.Gearshape),
)

private val settingsSelectedTabs = listOf(
    GlassTabItem<AppPage>(AppPage.Home, "Home", SfSymbol.House),
    GlassTabItem<AppPage>(AppPage.Ingredients, "Ingredients", SfSymbol.SquareStack),
    GlassTabItem<AppPage>(AppPage.Outfits, "Outfits", SfSymbol.Layers),
    GlassTabItem<AppPage>(AppPage.Settings, "Settings", SfSymbol.Settings),
)

private val searchTabItem = GlassTabItem<AppPage>(AppPage.Search, "Search", SfSymbol.Search)
private val warmPages: List<AppPage> = listOf(AppPage.Settings, AppPage.Outfits, AppPage.Ingredients, AppPage.Home)
private val rootEntry: List<AppPage> = listOf(AppPage.Home)

@Stable
data class DetailHeaderUi(
    val title: String = "Prompt",
    val hasIngredient: Boolean = false,
    val hasPreviewImage: Boolean = false,
    val isImageVisible: Boolean = true,
    val onShowIngredient: () -> Unit = {},
    val onToggleImage: () -> Unit = {},
)

@Stable
data class FullScreenImagePayload(
    val file: File,
    val contentDescription: String,
)

private class TabScrollState(
    val list: LazyListState,
    val collapse: State<Float>,
    val edge: State<Float>,
) {
    val header = GlassHeaderScrollState(
        collapseProgress = { collapse.value },
        scrollEdgeProgress = { edge.value },
    )
}

@Composable
private fun rememberTabScrollState(): TabScrollState {
    val list = rememberLazyListState()
    val collapse = rememberGlassHeaderCollapseState(list)
    val edge = rememberGlassHeaderScrollEdgeState(list)
    return remember(list, collapse, edge) { TabScrollState(list, collapse, edge) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            var appearance by remember { mutableStateOf(readGlassAppearance(context)) }
            val glassSettings = remember(appearance) {
                GlassSettings(appearance = appearance)
            }
            val dark = if (appearance == GlassAppearance.System) {
                isSystemInDarkTheme()
            } else {
                appearance == GlassAppearance.Dark
            }
            val window = LocalActivity.current?.window
            LaunchedEffect(window, dark) {
                window?.let {
                    val controller = WindowCompat.getInsetsController(it, it.decorView)
                    controller.isAppearanceLightStatusBars = !dark
                    controller.isAppearanceLightNavigationBars = !dark
                }
            }

            val updateAppearance: (GlassAppearance) -> Unit = { next ->
                appearance = next
                saveGlassAppearance(context, next)
            }

            LiquidGlassTheme(settings = glassSettings) {
                BananaPromptGalleryShell(
                    appearance = appearance,
                    dark = dark,
                    onAppearanceChange = updateAppearance,
                )
            }
        }
    }
}

@Composable
private fun BananaPromptGalleryShell(
    appearance: GlassAppearance,
    dark: Boolean,
    onAppearanceChange: (GlassAppearance) -> Unit,
) {
    val context = LocalContext.current
    val imagesDir = remember(context) { File(context.filesDir, "images") }
    var routes by rememberSaveable { mutableStateOf(AppRoutes()) }
    val requested = remember { mutableStateOf<AppPage?>(null) }

    val path = routes.path
    val current = path.last()
    val top = path.first()
    val searching = current == AppPage.Search
    val detailStack = remember(path) { rootEntry + path.drop(1) }
    val dockSelection = if (top == AppPage.Search) routes.tab else top
    val selectedRoot = rememberUpdatedState(top)
    val currentPage = rememberUpdatedState(current)

    val homeScroll = rememberTabScrollState()
    val ingredientsScroll = rememberTabScrollState()
    val outfitsScroll = rememberTabScrollState()
    val settingsScroll = rememberTabScrollState()
    val detailScrollState = rememberScrollState()
    val editorScrollState = rememberScrollState()
    val addIngredientEvents = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
    val addOutfitEvents = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }

    val detailHeaders = remember { mutableStateOf<Map<String, DetailHeaderUi>>(emptyMap()) }
    val editorBackHandler = remember { mutableStateOf<(() -> Unit)?>(null) }
    val editorSaveAction = remember { mutableStateOf<com.techfox.bananaprompt.ui.screens.EditorSaveAction?>(null) }
    var fullScreenImage by remember { mutableStateOf<FullScreenImagePayload?>(null) }

    val density = LocalDensity.current
    val detailEdgePx = with(density) { 40.dp.toPx() }
    val detailEdge = remember(detailScrollState, detailEdgePx) {
        derivedStateOf { (detailScrollState.value / detailEdgePx).coerceIn(0f, 1f) }
    }
    val editorEdge = remember(editorScrollState, detailEdgePx) {
        derivedStateOf { (editorScrollState.value / detailEdgePx).coerceIn(0f, 1f) }
    }
    val detailHeaderScroll = remember(detailEdge) {
        GlassHeaderScrollState(
            collapseProgress = { 1f },
            scrollEdgeProgress = { detailEdge.value },
        )
    }
    val editorHeaderScroll = remember(editorEdge) {
        GlassHeaderScrollState(
            collapseProgress = { 1f },
            scrollEdgeProgress = { editorEdge.value },
        )
    }

    val activeTabScroll = when (current) {
        AppPage.Home -> homeScroll.list
        AppPage.Ingredients -> ingredientsScroll.list
        AppPage.Outfits -> outfitsScroll.list
        AppPage.Settings -> settingsScroll.list
        else -> null
    }
    val navScroll = rememberGlassNavigationScrollState(
        scrollState = activeTabScroll ?: when (current) {
            is AppPage.PromptDetail -> detailScrollState
            else -> editorScrollState
        },
        enabled = !searching && current in AppRootTabs,
    )

    val scope = rememberCoroutineScope()
    val feedback = LocalHapticFeedback.current

    fun navigate(next: AppRoutes, opening: Boolean = false) {
        requested.value = null
        if (next == routes) return
        if (opening) feedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
        navScroll.expand()
        routes = next
    }

    fun chooseTab(target: AppPage, fromDock: Boolean = false) {
        val active = routes.path
        if (requested.value == target) return
        if (requested.value != null && active.singleOrNull() == target) {
            requested.value = null
            feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
            return
        }
        if (active.size == 1 && target == active.first() && target != AppPage.Search) {
            navScroll.expand()
            val list = when (target) {
                AppPage.Home -> homeScroll.list
                AppPage.Ingredients -> ingredientsScroll.list
                AppPage.Outfits -> outfitsScroll.list
                AppPage.Settings -> settingsScroll.list
                else -> null
            }
            if (list != null && list.canScrollBackward) {
                feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                scope.launch { list.animateScrollToItem(0) }
            }
        } else {
            val next = routes.select(target)
            if (next != routes) {
                feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                if (fromDock && target != AppPage.Search && active.size == 1 && next.path.size == 1) {
                    requested.value = target
                } else {
                    navigate(next)
                }
            }
        }
    }

    fun openPromptDetail(promptId: String) = navigate(routes.push(AppPage.PromptDetail(promptId)), opening = true)
    fun openAddPrompt() = navigate(routes.push(AppPage.AddPrompt), opening = true)
    fun openEditPrompt(promptId: String) = navigate(routes.push(AppPage.EditPrompt(promptId)), opening = true)

    val back: () -> Unit = {
        if (routes.path == path) {
            navigate(routes.back())
        }
    }

    val headerBackAction: () -> Unit = {
        val currentTarget = currentPage.value
        if (currentTarget is AppPage.AddPrompt || currentTarget is AppPage.EditPrompt) {
            editorBackHandler.value?.invoke() ?: back()
        } else {
            back()
        }
    }

    BackHandler(enabled = fullScreenImage == null && detailStack.size == 1 && current != AppPage.Home && !searching) {
        back()
    }

    val motion = remember {
        GlassNavHeaderMotion(detailStack.last()) { from, to, pop ->
            val fromPage = from.pageFor(selectedRoot.value)
            val toPage = to.pageFor(selectedRoot.value)
            when {
                changesTab(selectedRoot.value, fromPage, toPage) -> GlassNavigationOperation.Tab
                pop -> GlassNavigationOperation.Pop
                else -> GlassNavigationOperation.Push
            }
        }
    }
    val headerMotion = rememberDockHeader(motion, top)

    val layer = rememberLayerBackdrop()
    val bar = rememberSharedGlassBackdrop(layer, layer)
    val dialogs = rememberDetachedSharedGlassBackdrop(bar) { true }

    val bottomInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom))
    val margin = glassNavigationBarBottomMargin(bottomInsets)
    val style = glassNavigationBarStyle()
    val layout = glassNavigationLayout()
    val direction = LocalLayoutDirection.current
    val densityValue = density.density
    val bottomInsetDp = bottomInsets.asPaddingValues().calculateBottomPadding()
    val dockBottomPadding = bottomInsetDp + margin + style.surfaceHeight

    val searchViewModel: SearchViewModel = viewModel()
    val searchUiState by searchViewModel.uiState.collectAsStateWithLifecycle()
    var searchInput by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(searchUiState.query))
    }
    val searchOrigin = remember { mutableStateOf<Rect?>(null) }
    val searchTransition = rememberGlassSearchTransition(searching)
    val panel = rememberGlassAdaptiveNavigationState()
    val resultList = rememberLazyListState()
    val searchActive by rememberUpdatedState(searching)
    val autoFocusSearch = remember(searching) { searching && searchInput.text.isEmpty() }

    LaunchedEffect(searchInput.text) {
        searchViewModel.onQueryChange(searchInput.text)
    }

    fun editSearch(value: TextFieldValue) {
        if (!searchActive) return
        if (value.text != searchInput.text) {
            resultList.requestScrollToItem(0)
        }
        searchInput = value
    }

    Box(Modifier.fillMaxSize()) {
        GlassTextSelectionHost(backdrop = bar) {
            GlassAdaptiveNavigationScaffold(
                state = panel,
                layout = layout,
                contentBackdrop = layer,
                sidebar = {},
            ) {
                GlassFloatingSearch(
                    active = searching,
                    query = searchInput,
                    onQueryChange = ::editSearch,
                    autoFocus = autoFocusSearch,
                    onSearch = { query ->
                        val first = searchUiState.filteredPrompts.firstOrNull()
                        if (query.isNotBlank() && first != null) {
                            openPromptDetail(first.id)
                        }
                    },
                    onDismiss = {
                        if (searchActive) {
                            feedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            back()
                        }
                    },
                    placeholder = "Search prompts",
                    cancelLabel = "Cancel",
                    backdrop = layer,
                    sourceBoundsInWindow = searchOrigin.value,
                    transition = searchTransition,
                    results = { searchPadding ->
                        val screenWidthDp = LocalConfiguration.current.screenWidthDp
                        val columns = if (screenWidthDp >= 600) 3 else 2
                        val shownPrompts = if (searchInput.text.isBlank()) {
                            searchUiState.trendingPrompts
                        } else {
                            searchUiState.filteredPrompts
                        }
                        LazyColumn(
                            state = resultList,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = glassHorizontalContentPadding(searchPadding),
                            flingBehavior = rememberGlassFlingBehavior(),
                            verticalArrangement = Arrangement.spacedBy(IosCardGroupSpacing),
                        ) {
                            if (shownPrompts.isEmpty()) {
                                item(key = "empty") {
                                    GlassContentUnavailableView(
                                        if (searchInput.text.isBlank()) {
                                            GlassContentUnavailableConfiguration.empty(
                                                "Search prompts",
                                                "Find saved prompts by title or text.",
                                                "magnifyingglass",
                                            )
                                        } else {
                                            GlassContentUnavailableConfiguration.search(
                                                "No results",
                                                "Try a different keyword.",
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp),
                                    )
                                }
                            } else {
                                item(key = "header") {
                                    Text(
                                        text = if (searchInput.text.isBlank()) "Trending prompts" else "Results",
                                        style = IosTypography.title2,
                                        color = LocalGlassColors.current.content,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    )
                                }
                                val rows = shownPrompts.chunked(columns)
                                items(rows, key = { row -> row.first().id }) { row ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        for (prompt in row) {
                                            key(prompt.id) {
                                                PromptCard(
                                                    prompt = prompt,
                                                    onClick = { openPromptDetail(prompt.id) },
                                                    onLongClick = { searchViewModel.togglePin(prompt) },
                                                    isPinned = { searchUiState.pinnedPromptIds.contains(prompt.id) },
                                                    imagesDir = imagesDir,
                                                    modifier = Modifier.weight(1f).height(256.dp),
                                                )
                                            }
                                        }
                                        if (row.size < columns) {
                                            Spacer(Modifier.weight((columns - row.size).toFloat()))
                                        }
                                    }
                                }
                            }
                        }
                    },
                ) {
                    GlassNavigationBackMenu(
                        backStack = path,
                        pageTitle = { page ->
                            when (page) {
                                is AppPage.PromptDetail -> detailHeaders.value[page.promptId]?.title ?: "Prompt"
                                else -> page.label
                            }
                        },
                        backdrop = layer,
                        onBackStackChange = { prefix -> navigate(routes.backTo(prefix)) },
                    ) { popAction ->
                        Box(Modifier.fillMaxSize()) {
                            GlassNavigationScaffold(
                                motion = headerMotion,
                                contentBackdrop = layer,
                                header = { token ->
                                    val page = token as AppPage
                                    buildHeaderSpec(
                                        page = page,
                                        homeHeader = homeScroll.header,
                                        ingredientsHeader = ingredientsScroll.header,
                                        outfitsHeader = outfitsScroll.header,
                                        settingsHeader = settingsScroll.header,
                                        detailHeaderScroll = detailHeaderScroll,
                                        editorHeaderScroll = editorHeaderScroll,
                                        detailUi = if (page is AppPage.PromptDetail) detailHeaders.value[page.promptId] else null,
                                        editorSaveAction = editorSaveAction.value,
                                        dark = dark,
                                        pop = if (page !in AppRootTabs && page != AppPage.Search) {
                                            val base = popAction(page)
                                            base.copy(onClick = headerBackAction)
                                        } else {
                                            null
                                        },
                                        onAddPrompt = ::openAddPrompt,
                                        onAddIngredient = { addIngredientEvents.tryEmit(Unit) },
                                        onAddOutfit = { addOutfitEvents.tryEmit(Unit) },
                                        onToggleTheme = {
                                            feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                            onAppearanceChange(
                                                if (dark) GlassAppearance.Light else GlassAppearance.Dark
                                            )
                                        },
                                    )
                                },
                            ) { padding ->
                                val drawTab: @Composable (AppPage) -> Unit = { tab ->
                                    Box(Modifier.fillMaxSize().nestedScroll(navScroll.nestedScrollConnection)) {
                                        GlassBackdropHost(
                                            sampledColor = LocalGlassColors.current.groupedBackground,
                                            modifier = Modifier.fillMaxSize(),
                                            overlayContent = {
                                                CompositionLocalProvider(LocalBlurBackdrop provides dialogs) {
                                                    when (tab) {
                                                        AppPage.Home -> HomeScreen(
                                                            listState = homeScroll.list,
                                                            collapseProgress = homeScroll.collapse,
                                                            scrollEdgeProgress = homeScroll.edge,
                                                            contentPadding = padding,
                                                            bottomPadding = dockBottomPadding,
                                                            onAddPromptClick = ::openAddPrompt,
                                                            onPromptClick = ::openPromptDetail,
                                                        )
                                                        AppPage.Ingredients -> IngredientScreen(
                                                            listState = ingredientsScroll.list,
                                                            collapseProgress = ingredientsScroll.collapse,
                                                            scrollEdgeProgress = ingredientsScroll.edge,
                                                            contentPadding = padding,
                                                            bottomPadding = dockBottomPadding,
                                                            addIngredientEvents = addIngredientEvents,
                                                        )
                                                        AppPage.Outfits -> OutfitScreen(
                                                            listState = outfitsScroll.list,
                                                            collapseProgress = outfitsScroll.collapse,
                                                            scrollEdgeProgress = outfitsScroll.edge,
                                                            contentPadding = padding,
                                                            bottomPadding = dockBottomPadding,
                                                            addOutfitEvents = addOutfitEvents,
                                                        )
                                                        AppPage.Settings -> SettingsScreen(
                                                            listState = settingsScroll.list,
                                                            collapseProgress = settingsScroll.collapse,
                                                            scrollEdgeProgress = settingsScroll.edge,
                                                            contentPadding = padding,
                                                            bottomPadding = dockBottomPadding,
                                                            appearance = appearance,
                                                            onAppearanceChange = onAppearanceChange,
                                                        )
                                                        else -> Unit
                                                    }
                                                }
                                            },
                                        )
                                        // Soften scrolled content edges gently behind the floating glass dock
                                        val bg = LocalGlassColors.current.groupedBackground
                                        val edgeBrush = remember(bg) {
                                            Brush.verticalGradient(
                                                0f to bg.copy(alpha = 0f),
                                                0.55f to bg.copy(alpha = 0.58f),
                                                1f to bg.copy(alpha = 0.86f),
                                            )
                                        }
                                        Spacer(
                                            Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .height(dockBottomPadding + 14.dp)
                                                .background(edgeBrush)
                                        )
                                        GlassPageTitle(tab)
                                    }
                                }

                                GlassNavDisplay(
                                    backStack = detailStack,
                                    motion = motion,
                                    onBack = headerBackAction,
                                    retainedTabKeys = setOf(AppPage.Home),
                                    modifier = Modifier.fillMaxSize(),
                                    transitionSpec = {
                                        if (switchingTabs(selectedRoot.value)) fadeIn() togetherWith fadeOut()
                                        else iosTransitionSpec<AppPage>(direction, densityValue).invoke(this)
                                    },
                                    popTransitionSpec = {
                                        if (switchingTabs(selectedRoot.value)) fadeIn() togetherWith fadeOut()
                                        else iosPopTransitionSpec<AppPage>(direction, densityValue).invoke(this)
                                    },
                                    predictivePopTransitionSpec = { edge ->
                                        if (switchingTabs(selectedRoot.value)) fadeIn() togetherWith fadeOut()
                                        else iosPredictivePopTransitionSpec<AppPage>(direction, densityValue).invoke(this, edge)
                                    },
                                ) { page ->
                                    NavEntry(key = page, contentKey = page) {
                                        Box(Modifier.fillMaxSize()) {
                                            when (page) {
                                                AppPage.Home -> LiquidTabHost(
                                                    selectedRoot.value,
                                                    prepare = warmPages,
                                                ) { tab, _ -> drawTab(tab) }
                                                is AppPage.PromptDetail -> PromptDetailScreen(
                                                    promptId = page.promptId,
                                                    scrollState = detailScrollState,
                                                    scrollEdgeProgress = detailEdge,
                                                    contentPadding = padding,
                                                    bottomPadding = bottomInsetDp,
                                                    dialogsBackdrop = dialogs,
                                                    onHeaderUpdate = { ui ->
                                                        detailHeaders.value = detailHeaders.value + (page.promptId to ui)
                                                    },
                                                    onHeaderDispose = {
                                                        detailHeaders.value = detailHeaders.value - page.promptId
                                                    },
                                                    onBackClick = back,
                                                    onEditClick = ::openEditPrompt,
                                                    onOpenFullScreenImage = { file, desc ->
                                                        fullScreenImage = FullScreenImagePayload(file, desc)
                                                    },
                                                )
                                                AppPage.AddPrompt -> AddPromptScreen(
                                                    promptId = null,
                                                    scrollState = editorScrollState,
                                                    scrollEdgeProgress = editorEdge,
                                                    contentPadding = padding,
                                                    dialogsBackdrop = dialogs,
                                                    onRegisterBackHandler = { handler ->
                                                        editorBackHandler.value = handler
                                                    },
                                                    onRegisterSaveAction = { action ->
                                                        editorSaveAction.value = action
                                                    },
                                                    onNavigateBack = back,
                                                )
                                                is AppPage.EditPrompt -> AddPromptScreen(
                                                    promptId = page.promptId,
                                                    scrollState = editorScrollState,
                                                    scrollEdgeProgress = editorEdge,
                                                    contentPadding = padding,
                                                    dialogsBackdrop = dialogs,
                                                    onRegisterBackHandler = { handler ->
                                                        editorBackHandler.value = handler
                                                    },
                                                    onRegisterSaveAction = { action ->
                                                        editorSaveAction.value = action
                                                    },
                                                    onNavigateBack = back,
                                                )
                                                else -> Unit
                                            }
                                            if (page !in AppRootTabs && page != AppPage.Search) {
                                                GlassPageTitle(page)
                                            }
                                        }
                                    }
                                }
                            }

                            // Keep the floating dock OUTSIDE GlassNavigationScaffold so its
                            // layerBackdrop only records page content, never the bar sampling it.
                            val showBottomDock = path.size == 1 && !searching
                            val dockVisible by remember(searchTransition.progressState) {
                                derivedStateOf { searchTransition.progressState.value < 1f }
                            }
                            if (showBottomDock || (searching && dockVisible)) {
                                val side = if (style == GlassNavigationBarStyle.Horizontal) {
                                    GlassAdaptiveNavigationDefaults.HorizontalLayoutSideMargin
                                } else {
                                    GlassAdaptiveNavigationDefaults.PortraitLayoutSideMargin
                                }
                                GlassBackdropProvider(bar) {
                                    val pending = requested.value
                                    LaunchedEffect(pending) {
                                        if (pending != null && requested.value == pending) {
                                            navigate(routes.select(pending))
                                        }
                                    }
                                    val selected = pending ?: dockSelection
                                    val items = when (selected) {
                                        AppPage.Home -> homeSelectedTabs
                                        AppPage.Ingredients -> ingredientsSelectedTabs
                                        AppPage.Outfits -> outfitsSelectedTabs
                                        AppPage.Settings -> settingsSelectedTabs
                                        else -> baseTabs
                                    }
                                    GlassNavigationBarWithTrailingItem(
                                        detachTrailingItem = true,
                                        items = items,
                                        trailingItem = searchTabItem,
                                        selectedKey = selected,
                                        style = style,
                                        backdrop = bar,
                                        onSelected = { chooseTab(it, fromDock = true) },
                                        onReselect = { chooseTab(it, fromDock = true) },
                                        onExpand = {
                                            navScroll.expand()
                                            feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        },
                                        compactProgress = navScroll.compactProgress,
                                        onItemBoundsChanged = { key, bounds ->
                                            if (key == AppPage.Search && !searching) {
                                                searchOrigin.value = bounds
                                            }
                                        },
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .widthIn(max = 620.dp)
                                            .graphicsLayer {
                                                val p = searchTransition.progressState.value.coerceIn(0f, 1f)
                                                alpha = 1f - p
                                                scaleX = 1f - 0.08f * p
                                                scaleY = scaleX
                                            }
                                            .fillMaxWidth()
                                            .padding(horizontal = side)
                                            .padding(bottom = margin)
                                            .glassNavigationScrollHint(navScroll.scrollHintProgress)
                                            .windowInsetsPadding(bottomInsets),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = fullScreenImage != null,
            enter = fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)),
            exit = fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing)),
            label = "FullScreenImageViewerOverlay",
        ) {
            fullScreenImage?.let { payload ->
                FullScreenImageViewer(
                    imageModel = payload.file,
                    contentDescription = payload.contentDescription,
                    onDismiss = { fullScreenImage = null },
                )
            }
        }
    }
}

private fun Any.pageFor(tab: AppPage): AppPage = if (this == AppPage.Home) tab else this as AppPage

@Composable
private fun rememberDockHeader(detail: GlassNavHeaderMotion, selected: AppPage): GlassHeaderMotion {
    val tab = remember { GlassNavHeaderMotion(selected) }
    val active = rememberUpdatedState(selected)
    LaunchedEffect(selected) {
        val previous = tab.interactionKey
        if (previous != selected) {
            tab.begin(previous, selected, GlassNavigationOperation.Tab, GlassNavigationPhase.Settling)
            delay(190)
            tab.finish(selected)
        }
    }
    return remember(detail, tab) {
        object : GlassHeaderMotion {
            override val frame = derivedStateOf {
                val nav = detail.frame.value
                val dock = tab.frame.value
                val id = nav.transitionId + dock.transitionId
                if (nav.fromEntryKey == AppPage.Home && nav.toEntryKey == AppPage.Home) {
                    dock.copy(transitionId = id)
                } else {
                    nav.copy(
                        transitionId = id,
                        fromEntryKey = nav.fromEntryKey.pageFor(active.value),
                        toEntryKey = nav.toEntryKey.pageFor(active.value),
                    )
                }
            }
        }
    }
}

private fun AnimatedContentTransitionScope<Scene<AppPage>>.switchingTabs(tab: AppPage): Boolean =
    changesTab(
        tab,
        initialState.entries.last().contentKey.pageFor(tab),
        targetState.entries.last().contentKey.pageFor(tab),
    )

private fun buildHeaderSpec(
    page: AppPage,
    homeHeader: GlassHeaderScrollState,
    ingredientsHeader: GlassHeaderScrollState,
    outfitsHeader: GlassHeaderScrollState,
    settingsHeader: GlassHeaderScrollState,
    detailHeaderScroll: GlassHeaderScrollState,
    editorHeaderScroll: GlassHeaderScrollState,
    detailUi: DetailHeaderUi?,
    editorSaveAction: com.techfox.bananaprompt.ui.screens.EditorSaveAction?,
    dark: Boolean,
    pop: GlassHeaderAction?,
    onAddPrompt: () -> Unit,
    onAddIngredient: () -> Unit,
    onAddOutfit: () -> Unit,
    onToggleTheme: () -> Unit,
): GlassHeaderSpec {
    val leadingGroups = if (pop != null) listOf(GlassHeaderGroup("start", listOf(pop))) else emptyList()
    return when (page) {
        AppPage.Home -> GlassHeaderSpec(
            title = "Banana",
            scrollState = homeHeader,
            leading = emptyList(),
            trailing = listOf(
                GlassHeaderGroup(
                    "end",
                    listOf(
                        GlassHeaderAction("add_prompt", "add_prompt", "Add prompt", onAddPrompt) {
                            SfIcon("plus", null, size = 19.dp)
                        }
                    )
                )
            ),
        )
        AppPage.Ingredients -> GlassHeaderSpec(
            title = "Ingredients",
            scrollState = ingredientsHeader,
            leading = emptyList(),
            trailing = listOf(
                GlassHeaderGroup(
                    "end",
                    listOf(
                        GlassHeaderAction("add_ingredient", "add_ingredient", "Add ingredient", onAddIngredient) {
                            SfIcon("plus", null, size = 19.dp)
                        }
                    )
                )
            ),
        )
        AppPage.Outfits -> GlassHeaderSpec(
            title = "Outfits",
            scrollState = outfitsHeader,
            leading = emptyList(),
            trailing = listOf(
                GlassHeaderGroup(
                    "end",
                    listOf(
                        GlassHeaderAction("add_outfit", "add_outfit", "Add outfit", onAddOutfit) {
                            SfIcon("plus", null, size = 19.dp)
                        }
                    )
                )
            ),
        )
        AppPage.Settings -> GlassHeaderSpec(
            title = "Settings",
            scrollState = settingsHeader,
            leading = emptyList(),
            trailing = listOf(
                GlassHeaderGroup(
                    "end",
                    listOf(
                        GlassHeaderAction("scheme", dark, if (dark) "Light mode" else "Dark mode", onToggleTheme) {
                            SfIcon(if (dark) "sun.max" else "moon", null)
                        }
                    )
                )
            ),
        )
        is AppPage.PromptDetail -> {
            val actions = buildList {
                if (detailUi?.hasIngredient == true) {
                    add(
                        GlassHeaderAction("ingredient", "ingredient", "Show ingredient image", detailUi.onShowIngredient) {
                            SfIcon("photo", null, size = 18.dp)
                        }
                    )
                }
                if (detailUi?.hasPreviewImage == true) {
                    add(
                        GlassHeaderAction(
                            "toggle_image",
                            detailUi.isImageVisible,
                            if (detailUi.isImageVisible) "Hide preview image" else "Show preview image",
                            detailUi.onToggleImage
                        ) {
                            SfIcon(if (detailUi.isImageVisible) "eye.slash" else "eye", null, size = 18.dp)
                        }
                    )
                }
            }
            GlassHeaderSpec(
                title = detailUi?.title ?: "Prompt",
                scrollState = detailHeaderScroll,
                leading = leadingGroups,
                trailing = if (actions.isEmpty()) emptyList() else listOf(GlassHeaderGroup("end", actions)),
            )
        }
        AppPage.AddPrompt -> GlassHeaderSpec(
            title = "New Prompt",
            scrollState = editorHeaderScroll,
            leading = leadingGroups,
            trailing = editorSaveAction?.let { save ->
                listOf(
                    GlassHeaderGroup(
                        "end",
                        listOf(
                            GlassHeaderAction(
                                key = "save_prompt",
                                visualKey = save.enabled to save.isSaving,
                                contentDescription = "Save prompt",
                                onClick = save.onSave,
                                enabled = save.enabled,
                            ) {
                                SfIcon("checkmark", null, size = 18.dp)
                            }
                        )
                    )
                )
            } ?: emptyList(),
        )
        is AppPage.EditPrompt -> GlassHeaderSpec(
            title = "Edit Prompt",
            scrollState = editorHeaderScroll,
            leading = leadingGroups,
            trailing = editorSaveAction?.let { save ->
                listOf(
                    GlassHeaderGroup(
                        "end",
                        listOf(
                            GlassHeaderAction(
                                key = "save_prompt",
                                visualKey = save.enabled to save.isSaving,
                                contentDescription = "Save changes",
                                onClick = save.onSave,
                                enabled = save.enabled,
                            ) {
                                SfIcon("checkmark", null, size = 18.dp)
                            }
                        )
                    )
                )
            } ?: emptyList(),
        )
        AppPage.Search -> GlassHeaderSpec(
            title = "Search",
            leading = leadingGroups,
            trailing = emptyList(),
        )
    }
}
