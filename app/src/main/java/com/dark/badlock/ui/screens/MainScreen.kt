package com.dark.badlock.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dark.badlock.data.AppPreferences
import com.dark.badlock.data.GlassQuality
import com.dark.badlock.data.InstalledModule
import com.dark.badlock.data.ModuleState
import com.dark.badlock.logic.LaunchHelper
import com.dark.badlock.ui.BadlockViewModel
import com.dark.badlock.ui.ModuleFilter
import com.dark.badlock.ui.components.BottomFadeScrim
import com.dark.badlock.ui.components.ClockfaceInstructionsDialog
import com.dark.badlock.ui.components.ContinuousCornerShape
import com.dark.badlock.ui.components.EmptyStateView
import com.dark.badlock.ui.components.ErrorScreen
import com.dark.badlock.ui.components.GLASS_EDGE_WIDTH
import com.dark.badlock.ui.components.GlassFloatingDock
import com.dark.badlock.ui.components.GlassSearchField
import com.dark.badlock.ui.components.LocalAppBackdrop
import com.dark.badlock.ui.components.LocalGlassQuality
import com.dark.badlock.ui.components.ModuleCard
import com.dark.badlock.ui.components.ModuleDetailsSheet
import com.dark.badlock.ui.components.PillSegmentedControl
import com.dark.badlock.ui.components.SettingsSheet
import com.dark.badlock.ui.components.ShimmerModuleList
import com.dark.badlock.ui.components.SquirclePillShape
import com.dark.badlock.ui.components.backdrop.backdrops.layerBackdrop
import com.dark.badlock.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.dark.badlock.ui.components.floatingBarInsets
import com.dark.badlock.ui.components.glassContentColor
import com.dark.badlock.ui.components.isGlassSupported
import com.dark.badlock.ui.components.liquidGlass
import com.dark.badlock.ui.theme.BadlockThemeTokens
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainScreen(viewModel: BadlockViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val colors = BadlockThemeTokens.colors

    val moduleState by viewModel.moduleState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val appUpdateInfo by viewModel.appUpdateInfo.collectAsState()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val activeFilter by viewModel.moduleFilter.collectAsState()
    val themeMode by AppPreferences.themeMode.collectAsState()
    val glassQuality = LocalGlassQuality.current
    val recordBackdrop = glassQuality != GlassQuality.LITE && isGlassSupported()

    var selectedModule by remember { mutableStateOf<InstalledModule?>(null) }
    var showClockfaceDialog by remember { mutableStateOf<InstalledModule?>(null) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    // Record the scrolling canvas ONLY when blur/lens is active so LITE mode has zero capture overhead.
    val appBackdrop = rememberLayerBackdrop {
        drawRect(colors.background)
        drawContent()
    }

    LaunchedEffect(searchExpanded) {
        if (searchExpanded) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshData(force = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(context) {
        val packageReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                Log.d("BadlockAutoRefresh", "Package change detected, refreshing...")
                viewModel.refreshData(force = true)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(context, packageReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(packageReceiver) }
        }
    }

    // Self-update dialog
    if (showUpdateDialog && appUpdateInfo != null) {
        val info = appUpdateInfo!!
        AlertDialog(
            onDismissRequest = { viewModel.dismissUpdateDialog() },
            shape = ContinuousCornerShape(26.dp),
            containerColor = if (colors.isDark) Color(0xFF14161D) else colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(28.dp),
                )
            },
            title = {
                Text("Badlock Update Ready", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column {
                    Text(
                        "A newer release of Badlock is available on GitHub.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(SquirclePillShape())
                            .background(colors.warningContainer)
                            .border(GLASS_EDGE_WIDTH, colors.warning.copy(alpha = 0.35f), SquirclePillShape())
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "v${info.latestVersion}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.warning,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (!info.releaseNotes.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = info.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 6,
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        LaunchHelper.openUrl(context, info.downloadUrl)
                        viewModel.dismissUpdateDialog()
                    },
                    shape = SquirclePillShape(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White),
                ) {
                    Text("Download", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissUpdateDialog() }) {
                    Text("Later", color = colors.textSecondary)
                }
            },
        )
    }

    // Clockface Compose instructions dialog (replaces raw android.app.AlertDialog)
    showClockfaceDialog?.let { clockface ->
        ClockfaceInstructionsDialog(
            onOpenWallpaperSettings = {
                clockface.launchIntent?.let { runCatching { context.startActivity(it) } }
                    ?: LaunchHelper.openRelevantSettings(context, clockface.packageName)
            },
            onDismiss = { showClockfaceDialog = null },
        )
    }

    // Settings sheet (theme + glass quality tuned for budget vs flagship chipsets)
    if (showSettingsSheet) {
        SettingsSheet(
            themeMode = themeMode,
            glassQuality = glassQuality,
            onThemeModeChange = { AppPreferences.setThemeMode(context, it) },
            onGlassQualityChange = { AppPreferences.setGlassQuality(context, it) },
            onClearCache = { viewModel.clearCacheAndRefresh() },
            onDismiss = { showSettingsSheet = false },
        )
    }

    // Module details liquid sheet
    selectedModule?.let { module ->
        ModuleDetailsSheet(
            module = module,
            onDismiss = { selectedModule = null },
            onLaunch = {
                LaunchHelper.launchModule(
                    context = context,
                    module = module,
                    onClockfaceInstructions = { showClockfaceDialog = module },
                )
                selectedModule = null
            },
            onWebsite = {
                LaunchHelper.openUrl(context, module.apkMirrorMainPage)
                selectedModule = null
            },
            onAppInfo = {
                LaunchHelper.openAppInfo(context, module.packageName)
                selectedModule = null
            },
        )
    }

    val openModule: (InstalledModule) -> Unit = { module ->
        if (module.isInstalled) {
            LaunchHelper.launchModule(
                context = context,
                module = module,
                onClockfaceInstructions = { showClockfaceDialog = module },
            )
        } else {
            LaunchHelper.openUrl(context, module.apkMirrorMainPage)
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomDockInset = floatingBarInsets.asPaddingValues().calculateBottomPadding()

    CompositionLocalProvider(LocalAppBackdrop provides if (recordBackdrop) appBackdrop else null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            when (val state = moduleState) {
                is ModuleState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (recordBackdrop) Modifier.layerBackdrop(appBackdrop) else Modifier)
                            .background(colors.background),
                    ) {
                        AmbientHeaderGlow(hasUpdates = false)
                        Spacer(Modifier.height(statusBarTop + 18.dp))
                        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                            Text(
                                text = "Badlock",
                                style = MaterialTheme.typography.displayLarge,
                                color = colors.textPrimary,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Scanning Good Lock suite…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        ShimmerModuleList(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = bottomDockInset + 100.dp,
                            ),
                        )
                    }
                }

                is ModuleState.Error -> {
                    ErrorScreen(
                        errorMessage = state.message,
                        onRetry = { viewModel.refreshData(force = true) },
                    )
                }

                is ModuleState.Success -> {
                    val allModules = remember(state.modules) { state.modules.values.flatten() }
                    val updatableModules = remember(allModules) { allModules.filter { it.isUpdateAvailable } }
                    val installedCount = remember(allModules) { allModules.count { it.isInstalled } }
                    val tabs = remember { listOf("Make up", "Life up", "Updates") }
                    val pagerState = rememberPagerState(pageCount = { tabs.size })

                    // Backdrop-recorded content layer (skipped in LITE mode for max performance)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (recordBackdrop) Modifier.layerBackdrop(appBackdrop) else Modifier)
                            .background(colors.background),
                    ) {
                        // Subtle BitChord-style ambient top glow (pure radial gradient, zero GPU blur cost)
                        AmbientTopBackdropWash(
                            accent = if (updatableModules.isNotEmpty()) colors.ambientGlowWarning else colors.ambientGlowPrimary,
                        )

                        if (searchExpanded && searchQuery.isNotEmpty()) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = statusBarTop + 148.dp,
                                    bottom = bottomDockInset + 108.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (searchResults.isEmpty()) {
                                    item(key = "empty_search") {
                                        Box(modifier = Modifier.height(380.dp)) {
                                            EmptyStateView(
                                                title = "No Matches",
                                                subtitle = "No Good Lock modules match \"$searchQuery\".",
                                                icon = Icons.Rounded.SearchOff,
                                                tint = colors.textMuted,
                                            )
                                        }
                                    }
                                } else {
                                    item(key = "search_count") {
                                        Text(
                                            text = "${searchResults.size} result${if (searchResults.size == 1) "" else "s"}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                        )
                                    }
                                    items(items = searchResults, key = { it.packageName }) { module ->
                                        ModuleCard(
                                            module = module,
                                            onModuleClick = { openModule(module) },
                                            onModuleLongClick = { selectedModule = module },
                                            onWebsiteClick = { LaunchHelper.openUrl(context, module.apkMirrorMainPage) },
                                            onUpdateClick = {
                                                val url = module.latestVariantUrl ?: module.latestVersionUrl ?: module.apkMirrorMainPage
                                                LaunchHelper.openUrl(context, url)
                                            },
                                        )
                                    }
                                }
                            }
                        } else {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize(),
                                beyondViewportPageCount = 1,
                                verticalAlignment = Alignment.Top,
                            ) { page ->
                                val pageTitle = tabs[page]
                                val rawList = when (pageTitle) {
                                    "Updates" -> updatableModules
                                    else -> state.modules[pageTitle].orEmpty()
                                }
                                val displayedList = remember(rawList, activeFilter, pageTitle) {
                                    if (pageTitle == "Updates") {
                                        rawList
                                    } else {
                                        when (activeFilter) {
                                            ModuleFilter.ALL -> rawList
                                            ModuleFilter.INSTALLED -> rawList.filter { it.isInstalled }
                                            ModuleFilter.AVAILABLE -> rawList.filter { !it.isInstalled }
                                        }
                                    }
                                }

                                val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                val visibility = 1f - abs(pageOffset).coerceIn(0f, 1f)

                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            alpha = 0.25f + 0.75f * visibility
                                            scaleX = 0.98f + 0.02f * visibility
                                            scaleY = 0.98f + 0.02f * visibility
                                        },
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = statusBarTop + if (searchExpanded) 130.dp else 16.dp,
                                        bottom = bottomDockInset + 108.dp,
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    // Editorial One UI / BitChord large header scrolls naturally under glass controls
                                    if (!searchExpanded) {
                                        item(key = "header_$pageTitle") {
                                            BadlockHeroHeader(
                                                pageTitle = pageTitle,
                                                installedCount = installedCount,
                                                totalCount = allModules.size,
                                                updatableCount = updatableModules.size,
                                                isRefreshing = isRefreshing,
                                                showFilter = pageTitle != "Updates",
                                                activeFilter = activeFilter,
                                                onFilterSelect = { viewModel.updateModuleFilter(it) },
                                            )
                                        }
                                    }

                                    if (displayedList.isEmpty()) {
                                        item(key = "empty_$pageTitle") {
                                            Box(modifier = Modifier.height(340.dp)) {
                                                if (pageTitle == "Updates") {
                                                    EmptyStateView(
                                                        title = "All Up to Date",
                                                        subtitle = "Every installed Good Lock module is running the latest version we found.",
                                                        icon = Icons.Rounded.TaskAlt,
                                                        tint = colors.success,
                                                    )
                                                } else {
                                                    EmptyStateView(
                                                        title = "Nothing Here",
                                                        subtitle = "No modules match the '${activeFilter.label}' filter in $pageTitle.",
                                                        icon = Icons.Rounded.CheckCircle,
                                                        tint = colors.accent,
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        items(items = displayedList, key = { it.packageName }) { module ->
                                            ModuleCard(
                                                module = module,
                                                onModuleClick = { openModule(module) },
                                                onModuleLongClick = { selectedModule = module },
                                                onWebsiteClick = { LaunchHelper.openUrl(context, module.apkMirrorMainPage) },
                                                onUpdateClick = {
                                                    val url = module.latestVariantUrl ?: module.latestVersionUrl ?: module.apkMirrorMainPage
                                                    LaunchHelper.openUrl(context, url)
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Floating liquid glass top controls (Search + Refresh) — BitChord ArtworkPageChrome style
                    FloatingTopControls(
                        searchExpanded = searchExpanded,
                        searchQuery = searchQuery,
                        isRefreshing = isRefreshing,
                        searchFocusRequester = searchFocusRequester,
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        onToggleSearch = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (searchExpanded) {
                                viewModel.updateSearchQuery("")
                                searchExpanded = false
                            } else {
                                searchExpanded = true
                            }
                        },
                        onRefresh = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.refreshData(force = true)
                        },
                        onOpenSettings = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showSettingsSheet = true
                        },
                        modifier = Modifier.align(Alignment.TopCenter),
                    )

                    // Smooth eased bottom scrim behind the floating glass dock
                    AnimatedVisibility(
                        visible = !searchExpanded || searchQuery.isEmpty(),
                        enter = fadeIn() + slideInVertically { it / 2 },
                        exit = fadeOut() + slideOutVertically { it / 2 },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            BottomFadeScrim(
                                pageColor = colors.background,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                            GlassFloatingDock(
                                tabs = tabs,
                                currentPage = pagerState.currentPage,
                                updatableCount = updatableModules.size,
                                onTabClick = { index ->
                                    coroutineScope.launch { pagerState.animateScrollToPage(index) }
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .windowInsetsPadding(floatingBarInsets)
                                    .padding(horizontal = 20.dp)
                                    .padding(bottom = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AmbientTopBackdropWash(accent: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(380.dp)
            .background(
                Brush.radialGradient(
                    colors = listOf(accent, accent.copy(alpha = accent.alpha * 0.35f), Color.Transparent),
                    center = Offset(x = 850f, y = 40f),
                    radius = 1050f,
                ),
            ),
    )
}

@Composable
private fun AmbientHeaderGlow(hasUpdates: Boolean) {
    val colors = BadlockThemeTokens.colors
    AmbientTopBackdropWash(
        accent = if (hasUpdates) colors.ambientGlowWarning else colors.ambientGlowPrimary,
    )
}

@Composable
private fun FloatingTopControls(
    searchExpanded: Boolean,
    searchQuery: String,
    isRefreshing: Boolean,
    searchFocusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = glassContentColor()
    val spinTransition = rememberInfiniteTransition(label = "refreshSpin")
    val rotation by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "refreshRotation",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (searchExpanded) {
            GlassSearchField(
                query = searchQuery,
                onQueryChange = onQueryChange,
                focusRequester = searchFocusRequester,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .liquidGlass(shape = CircleShape, useLens = false)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggleSearch,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close search",
                    tint = contentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .height(44.dp)
                    .liquidGlass(shape = SquirclePillShape())
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onToggleSearch,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search modules",
                        tint = contentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = !isRefreshing,
                            onClick = onRefresh,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            color = contentColor,
                            strokeWidth = 2.dp,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { rotationZ = rotation },
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh",
                            tint = contentColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onOpenSettings,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = contentColor,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BadlockHeroHeader(
    pageTitle: String,
    installedCount: Int,
    totalCount: Int,
    updatableCount: Int,
    isRefreshing: Boolean,
    showFilter: Boolean,
    activeFilter: ModuleFilter,
    onFilterSelect: (ModuleFilter) -> Unit,
) {
    val colors = BadlockThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 8.dp),
    ) {
        // Reserve right-side breathing room for the floating 3-button glass pill
        Column(modifier = Modifier.padding(end = 136.dp, start = 4.dp)) {
            Text(
                text = "BADLOCK",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.8.sp,
                    fontSize = 10.5.sp,
                ),
                color = colors.accentSoft,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = pageTitle,
                style = MaterialTheme.typography.displayLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.height(10.dp))

        // Compact Samsung One UI / BitChord status chips strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusPill(
                text = "$installedCount / $totalCount installed",
                tint = colors.textSecondary,
                background = if (colors.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f),
            )
            if (updatableCount > 0) {
                StatusPill(
                    text = "$updatableCount update${if (updatableCount > 1) "s" else ""}",
                    tint = colors.warning,
                    background = colors.warningContainer,
                )
            } else {
                StatusPill(
                    text = "Up to date",
                    tint = colors.success,
                    background = colors.successContainer,
                )
            }
            if (isRefreshing) {
                StatusPill(
                    text = "Syncing…",
                    tint = colors.accentSoft,
                    background = colors.accentContainer,
                )
            }
        }

        if (showFilter) {
            Spacer(Modifier.height(14.dp))
            PillSegmentedControl(
                options = ModuleFilter.entries.map { it.label },
                selectedIndex = ModuleFilter.entries.indexOf(activeFilter),
                onSelect = { idx -> onFilterSelect(ModuleFilter.entries[idx]) },
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun StatusPill(
    text: String,
    tint: Color,
    background: Color,
) {
    val shape = remember { SquirclePillShape() }
    Box(
        modifier = Modifier
            .clip(shape)
            .background(background)
            .border(GLASS_EDGE_WIDTH, tint.copy(alpha = 0.18f), shape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
        )
    }
}
