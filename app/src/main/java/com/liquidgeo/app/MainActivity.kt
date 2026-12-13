package com.liquidgeo.app

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.liquidgeo.app.ui.glass.AppleDockBar
import com.liquidgeo.app.ui.glass.AppleSideDockRail
import com.liquidgeo.app.ui.glass.DockTabItem
import com.liquidgeo.app.ui.glass.GlassThemeState
import com.liquidgeo.app.ui.glass.LiquidAtmosphericBackground
import com.liquidgeo.app.ui.glass.LiquidGlassPill
import com.liquidgeo.app.ui.glass.LocalGlassBackdrop
import com.liquidgeo.app.ui.glass.LocalGlassTheme
import com.liquidgeo.app.ui.glass.SymmetricTopBar
import com.liquidgeo.app.ui.i18n.LocalSimStrings
import com.liquidgeo.app.ui.i18n.stringsFor
import com.liquidgeo.app.ui.screens.MapScreen
import com.liquidgeo.app.ui.screens.SavedPlacesScreen
import com.liquidgeo.app.ui.screens.SettingsScreen
import com.liquidgeo.app.viewmodel.MainViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SimulationRoot()
        }
    }
}

private object NoRippleIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        object : Modifier.Node() {}
    override fun hashCode(): Int = 0
    override fun equals(other: Any?): Boolean = other === this
}

@Composable
fun SimulationRoot(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val preset = vm.activeThemePreset()
    val glassTheme = GlassThemeState(preset = preset, settings = vm.glassSettings)

    val bgBackdrop = rememberLayerBackdrop()
    val contentBackdrop = rememberLayerBackdrop()
    val chromeBackdrop = rememberCombinedBackdrop(bgBackdrop, contentBackdrop)

    val colorScheme = if (glassTheme.isDark) {
        darkColorScheme(primary = glassTheme.accentColor)
    } else {
        lightColorScheme(primary = glassTheme.accentColor)
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        vm.refreshSystemFlags()
    }

    LaunchedEffect(Unit) {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            needed += Manifest.permission.ACCESS_FINE_LOCATION
            needed += Manifest.permission.ACCESS_COARSE_LOCATION
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            needed += Manifest.permission.POST_NOTIFICATIONS
        }
        if (needed.isNotEmpty()) {
            permLauncher.launch(needed.toTypedArray())
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshSystemFlags()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(telemetry.lastError) {
        telemetry.lastError?.let { vm.showError(it) }
    }

    LaunchedEffect(vm.statusNotice) {
        if (vm.statusNotice != null) {
            delay(2600)
            vm.clearStatusNotice()
        }
    }

    LaunchedEffect(vm.errorNotice) {
        if (vm.errorNotice != null) {
            delay(3800)
            vm.clearErrorNotice()
        }
    }

    val importGpxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (content != null) {
                val fileName = queryDisplayName(context, uri) ?: "ImportedTrack.gpx"
                vm.importGpxOrKml(content, fileName)
            } else {
                vm.showError("无法读取所选轨迹文件")
            }
        }
    }

    val exportGpxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/gpx+xml")
    ) { uri: Uri? ->
        if (uri != null) {
            val gpxXml = vm.buildCurrentGpxExport()
            if (gpxXml != null) {
                val ok = runCatching {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                        it.write(gpxXml)
                    }
                }.isSuccess
                if (ok) vm.showNotice("GPX 轨迹已成功导出") else vm.showError("写入 GPX 文件失败")
            }
        }
    }

    val simStrings = stringsFor(vm.glassSettings.appLanguage)

    // Streamlined 3-tab Dock: Map, Saved Places, Settings
    val dockTabs = listOf(
        DockTabItem(simStrings.tabMap, Icons.Rounded.Explore),
        DockTabItem(simStrings.tabSaved, Icons.Rounded.Bookmark),
        DockTabItem(simStrings.tabSettings, Icons.Rounded.Tune)
    )
    val panelTitles = listOf(simStrings.titleMap, simStrings.titleSaved, simStrings.titleSettings)

    MaterialTheme(colorScheme = colorScheme) {
        CompositionLocalProvider(
            LocalIndication provides NoRippleIndication,
            LocalGlassBackdrop provides bgBackdrop,
            LocalGlassTheme provides glassTheme,
            LocalSimStrings provides simStrings
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                LiquidAtmosphericBackground(
                    preset = preset,
                    isDark = glassTheme.isDark,
                    modifier = Modifier.layerBackdrop(bgBackdrop)
                )

                val config = LocalConfiguration.current
                val density = LocalDensity.current
                val layoutDir = LocalLayoutDirection.current
                val isLandscape = config.screenWidthDp > config.screenHeightDp
                val isTablet = config.smallestScreenWidthDp >= 600 || config.screenWidthDp >= 600
                val useSideDock = isLandscape || isTablet
                val isDockRight = vm.glassSettings.sideDockRight
                val isCompactHeight = config.screenHeightDp < 480

                val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
                val safeStart = safeInsets.calculateLeftPadding(layoutDir)
                val safeEnd = safeInsets.calculateRightPadding(layoutDir)
                val isImeVisible = WindowInsets.ime.getBottom(density) > 0

                val leftReserve = when {
                    useSideDock && !isDockRight -> safeStart + 92.dp
                    useSideDock -> maxOf(safeStart, 16.dp) + 4.dp
                    else -> 16.dp
                }
                val rightReserve = when {
                    useSideDock && isDockRight -> safeEnd + 92.dp
                    useSideDock -> maxOf(safeEnd, 16.dp) + 4.dp
                    else -> 16.dp
                }
                val availableContentWidth = config.screenWidthDp.dp - leftReserve - rightReserve
                val tabletExtraSide = if (useSideDock && availableContentWidth > 840.dp) {
                    (availableContentWidth - 840.dp) / 2f
                } else {
                    0.dp
                }
                val contentStartPad by animateDpAsState(
                    targetValue = leftReserve + tabletExtraSide,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
                    label = "contentStartPad"
                )
                val contentEndPad by animateDpAsState(
                    targetValue = rightReserve + tabletExtraSide,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
                    label = "contentEndPad"
                )

                val showTopBanner = !vm.glassSettings.hideTopBanner
                val topBannerSpacer by animateDpAsState(
                    targetValue = if (showTopBanner) {
                        if (isCompactHeight) 76.dp else 86.dp
                    } else {
                        10.dp
                    },
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
                    label = "topBannerSpacer"
                )

                val symmetricContentPadding = PaddingValues(
                    start = contentStartPad,
                    end = contentEndPad,
                    top = statusTop + topBannerSpacer,
                    bottom = when {
                        isImeVisible -> 18.dp
                        useSideDock -> navBottom + 18.dp
                        else -> navBottom + 88.dp
                    }
                )

                AnimatedContent(
                    targetState = vm.selectedTab,
                    transitionSpec = {
                        val forward = targetState > initialState
                        val offsetSpec = spring<IntOffset>(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 360f
                        )
                        val floatSpec = spring<Float>(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 360f
                        )
                        (slideInHorizontally(offsetSpec) { w -> if (forward) w / 4 else -w / 4 } +
                            fadeIn(floatSpec) +
                            scaleIn(floatSpec, initialScale = 0.96f)) togetherWith
                            (slideOutHorizontally(offsetSpec) { w -> if (forward) -w / 5 else w / 5 } +
                                fadeOut(floatSpec) +
                                scaleOut(floatSpec, targetScale = 0.97f))
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .layerBackdrop(contentBackdrop),
                    label = "panelTransition"
                ) { tab ->
                    when (tab) {
                        0 -> MapScreen(
                            simConfig = vm.simConfig,
                            telemetry = telemetry,
                            tileSource = vm.glassSettings.mapTileSource,
                            mapCenterLat = vm.mapCenterLat,
                            mapCenterLng = vm.mapCenterLng,
                            mapZoom = vm.mapZoom,
                            realDeviceWgs = vm.realDeviceWgs,
                            mapEditRouteMode = vm.mapEditRouteMode,
                            isMockAppSelected = vm.isMockAppSelected,
                            searchResults = vm.searchResults,
                            searchBusy = vm.searchBusy,
                            onCameraMove = { lat, lng, z -> vm.updateCamera(lat, lng, z) },
                            onZoomBy = { d -> vm.zoomBy(d) },
                            onMapTapWgs = { lat, lng -> vm.onMapTapped(lat, lng) },
                            onSearchTextChanged = { q -> vm.onSearchInputChanged(q) },
                            onSearchQuery = { q -> vm.searchAddress(q) },
                            onClearSearch = { vm.clearSearchResults() },
                            onApplySearchResult = { res -> vm.applySearchResult(res) },
                            onCycleTileSource = { vm.cycleTileSource() },
                            onToggleEditRouteMode = { vm.toggleMapEditRouteMode() },
                            onSelectMode = { mode -> vm.setSimulationMode(mode) },
                            onToggleSimulation = { vm.toggleSimulation() },
                            onTogglePause = { vm.togglePauseSimulation() },
                            onSavePlace = { name -> vm.saveCurrentPointAsPlace(name) },
                            onOpenDeveloperSettings = { vm.openDeveloperSettings() },
                            onLocateActualDevice = { vm.locateActualDevicePosition() },
                            contentPadding = symmetricContentPadding
                        )

                        1 -> SavedPlacesScreen(
                            savedPlaces = vm.savedPlaces,
                            displayCoordSystem = vm.simConfig.displayCoordSystem,
                            onApplyCoordInput = { raw, sys -> vm.setTargetFromCoordInput(raw, sys) },
                            onApplyPlace = { vm.applySavedPlace(it) },
                            onAppendPlaceToRoute = { vm.appendPlaceToRoute(it) },
                            onDeletePlace = { vm.deleteSavedPlace(it) },
                            contentPadding = symmetricContentPadding
                        )

                        else -> SettingsScreen(
                            settingsSection = vm.settingsSection,
                            onSelectSettingsSection = { vm.selectSettingsSection(it) },
                            glassSettings = vm.glassSettings,
                            isDarkMode = vm.isDarkMode(),
                            simConfig = vm.simConfig,
                            telemetry = telemetry,
                            savedRoutes = vm.savedRoutes,
                            isMockAppSelected = vm.isMockAppSelected,
                            canDrawOverlay = vm.canDrawOverlay,
                            showSideDockToggle = useSideDock,
                            onSetDarkMode = { vm.setDarkMode(it) },
                            onSelectLanguage = { vm.setLanguage(it) },
                            onUpdateConfig = { reset, block -> vm.updateSimConfig(reset, block) },
                            onUpdateGlassSettings = { vm.updateGlassSettings(it) },
                            onOpenDeveloperSettings = { vm.openDeveloperSettings() },
                            onOpenOverlaySettings = { vm.openOverlayPermissionSettings() },
                            onApplySpeedProfile = { vm.applySpeedProfile(it) },
                            onSetSignalEnvironment = { vm.setSignalEnvironment(it) },
                            onSetLoopMode = { vm.setLoopMode(it) },
                            onRemoveWaypoint = { vm.removeWaypoint(it) },
                            onReverseWaypoints = { vm.reverseWaypoints() },
                            onClearWaypoints = { vm.clearWaypoints() },
                            onSaveCurrentRoute = { vm.saveCurrentRoute(it) },
                            onLoadSavedRoute = { vm.loadSavedRoute(it) },
                            onDeleteSavedRoute = { vm.deleteSavedRoute(it) },
                            onImportGpxClicked = { importGpxLauncher.launch(arrayOf("*/*")) },
                            onExportGpxClicked = {
                                if (vm.buildCurrentGpxExport() != null) {
                                    exportGpxLauncher.launch("Simulation_Route.gpx")
                                }
                            },
                            onStartRouteOnMap = {
                                vm.updateSimConfig(resetEngine = true) {
                                    it.copy(mode = com.liquidgeo.app.data.model.SimulationMode.ROUTE)
                                }
                                vm.selectTab(0)
                                if (!telemetry.isRunning) {
                                    vm.toggleSimulation()
                                }
                            },
                            onCopyNotice = { vm.showNotice(it) },
                            contentPadding = symmetricContentPadding
                        )
                    }
                }

                // Top Symmetrical Floating Liquid Glass Header Capsule
                AnimatedVisibility(
                    visible = showTopBanner,
                    enter = slideInVertically(spring(dampingRatio = 0.84f, stiffness = 360f)) { -it } + fadeIn(),
                    exit = slideOutVertically(spring(dampingRatio = 0.84f, stiffness = 360f)) { -it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(
                            start = contentStartPad,
                            end = contentEndPad,
                            top = if (isCompactHeight) 6.dp else 10.dp,
                            bottom = 10.dp
                        )
                ) {
                    SymmetricTopBar(
                        title = panelTitles.getOrElse(vm.selectedTab) { "Simulation" },
                        isRunning = telemetry.isRunning,
                        statusLabel = if (telemetry.isRunning) simStrings.statusRunning else simStrings.statusIdle,
                        coordLabel = vm.simConfig.displayCoordSystem.code,
                        onToggleSimulationClick = { vm.toggleSimulation() },
                        onCoordCycleClick = { vm.cycleCoordSystem() },
                        onTitleLongPress = {
                            vm.selectTab(2)
                            vm.selectSettingsSection(2)
                        },
                        backdrop = chromeBackdrop
                    )
                }

                val floatingPillTopPad by animateDpAsState(
                    targetValue = if (showTopBanner) {
                        if (isCompactHeight) 72.dp else 82.dp
                    } else {
                        10.dp
                    },
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
                    label = "floatingPillTopPad"
                )

                // Top Floating Error Pill
                AnimatedVisibility(
                    visible = vm.errorNotice != null,
                    enter = slideInVertically(spring(stiffness = 380f)) { -it } + fadeIn(),
                    exit = slideOutVertically(spring(stiffness = 380f)) { -it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(
                            top = floatingPillTopPad,
                            start = contentStartPad + 4.dp,
                            end = contentEndPad + 4.dp
                        )
                ) {
                    LiquidGlassPill(
                        onClick = { vm.clearErrorNotice() },
                        selected = true,
                        backdrop = chromeBackdrop,
                        accentColor = Color(0xFFDC2626)
                    ) {
                        Text(
                            text = "⚠ ${vm.errorNotice.orEmpty()}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Top Floating Status Notice Pill
                AnimatedVisibility(
                    visible = vm.statusNotice != null && vm.errorNotice == null,
                    enter = slideInVertically(spring(stiffness = 380f)) { -it } + fadeIn(),
                    exit = slideOutVertically(spring(stiffness = 380f)) { -it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(
                            top = floatingPillTopPad,
                            start = contentStartPad + 8.dp,
                            end = contentEndPad + 8.dp
                        )
                ) {
                    LiquidGlassPill(
                        onClick = { vm.clearStatusNotice() },
                        selected = true,
                        backdrop = chromeBackdrop,
                        accentColor = glassTheme.accentColor
                    ) {
                        Text(
                            text = vm.statusNotice.orEmpty(),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Adaptive 3-Tab Liquid Glass Navigation Dock
                AnimatedVisibility(
                    visible = useSideDock && !(isCompactHeight && isImeVisible) && !isDockRight,
                    enter = slideInHorizontally(spring(stiffness = 380f)) { -it } + fadeIn(),
                    exit = slideOutHorizontally(spring(stiffness = 380f)) { -it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(
                            start = maxOf(safeStart, 10.dp),
                            top = statusTop + 8.dp,
                            bottom = navBottom + 8.dp
                        )
                ) {
                    AppleSideDockRail(
                        tabs = dockTabs,
                        selectedTabIndex = { vm.selectedTab },
                        onTabSelected = { vm.selectTab(it) },
                        backdrop = chromeBackdrop
                    )
                }

                AnimatedVisibility(
                    visible = useSideDock && !(isCompactHeight && isImeVisible) && isDockRight,
                    enter = slideInHorizontally(spring(stiffness = 380f)) { it } + fadeIn(),
                    exit = slideOutHorizontally(spring(stiffness = 380f)) { it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(
                            end = maxOf(safeEnd, 10.dp),
                            top = statusTop + 8.dp,
                            bottom = navBottom + 8.dp
                        )
                ) {
                    AppleSideDockRail(
                        tabs = dockTabs,
                        selectedTabIndex = { vm.selectedTab },
                        onTabSelected = { vm.selectTab(it) },
                        backdrop = chromeBackdrop
                    )
                }

                AnimatedVisibility(
                    visible = !useSideDock && !isImeVisible,
                    enter = slideInVertically(spring(stiffness = 380f)) { it } + fadeIn(),
                    exit = slideOutVertically(spring(stiffness = 380f)) { it } + fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    AppleDockBar(
                        tabs = dockTabs,
                        selectedTabIndex = { vm.selectedTab },
                        onTabSelected = { vm.selectTab(it) },
                        backdrop = chromeBackdrop,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }.getOrNull()
}
