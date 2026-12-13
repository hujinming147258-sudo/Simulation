package com.liquidgeo.app.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidgeo.app.data.model.AppLanguage
import com.liquidgeo.app.data.model.GlassSettings
import com.liquidgeo.app.data.model.MapTileSource
import com.liquidgeo.app.data.model.RouteLoopMode
import com.liquidgeo.app.data.model.SavedRoute
import com.liquidgeo.app.data.model.SignalEnvironment
import com.liquidgeo.app.data.model.SimulationConfig
import com.liquidgeo.app.data.model.SpeedProfile
import com.liquidgeo.app.data.model.TelemetrySnapshot
import com.liquidgeo.app.ui.glass.BalancedButtonText
import com.liquidgeo.app.ui.glass.CleanPillButton
import com.liquidgeo.app.ui.glass.LiquidGlassCard
import com.liquidgeo.app.ui.glass.LiquidSegmentedControl
import com.liquidgeo.app.ui.glass.LiquidSlider
import com.liquidgeo.app.ui.glass.LocalGlassTheme
import com.liquidgeo.app.ui.i18n.LocalSimStrings

@Composable
fun SettingsScreen(
    settingsSection: Int,
    onSelectSettingsSection: (Int) -> Unit,
    glassSettings: GlassSettings,
    isDarkMode: Boolean,
    simConfig: SimulationConfig,
    telemetry: TelemetrySnapshot,
    savedRoutes: List<SavedRoute>,
    isMockAppSelected: Boolean,
    canDrawOverlay: Boolean,
    showSideDockToggle: Boolean,
    onSetDarkMode: (Boolean) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onUpdateConfig: (Boolean, (SimulationConfig) -> SimulationConfig) -> Unit,
    onUpdateGlassSettings: ((GlassSettings) -> GlassSettings) -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onApplySpeedProfile: (SpeedProfile) -> Unit,
    onSetSignalEnvironment: (SignalEnvironment) -> Unit,
    onSetLoopMode: (RouteLoopMode) -> Unit,
    onRemoveWaypoint: (String) -> Unit,
    onReverseWaypoints: () -> Unit,
    onClearWaypoints: () -> Unit,
    onSaveCurrentRoute: (String) -> Unit,
    onLoadSavedRoute: (SavedRoute) -> Unit,
    onDeleteSavedRoute: (String) -> Unit,
    onImportGpxClicked: () -> Unit,
    onExportGpxClicked: () -> Unit,
    onStartRouteOnMap: () -> Unit,
    onCopyNotice: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val s = LocalSimStrings.current
    val layoutDir = LocalLayoutDirection.current
    val startPad = contentPadding.calculateStartPadding(layoutDir)
    val endPad = contentPadding.calculateEndPadding(layoutDir)
    val topPad = contentPadding.calculateTopPadding()
    val bottomPad = contentPadding.calculateBottomPadding()
    val innerPadding = PaddingValues(start = startPad, end = endPad, top = 12.dp, bottom = bottomPad)

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = startPad, end = endPad, top = topPad)
        ) {
            LiquidGlassCard(contentPadding = 10.dp) {
                LiquidSegmentedControl(
                    items = listOf(s.settingsTabGeneral, s.settingsTabRoute, s.settingsTabTelemetry),
                    selectedIndex = settingsSection,
                    onSelect = onSelectSettingsSection
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (settingsSection) {
                1 -> RouteScreen(
                    simConfig = simConfig,
                    savedRoutes = savedRoutes,
                    onUpdateConfig = onUpdateConfig,
                    onApplySpeedProfile = onApplySpeedProfile,
                    onSetSignalEnvironment = onSetSignalEnvironment,
                    onSetLoopMode = onSetLoopMode,
                    onRemoveWaypoint = onRemoveWaypoint,
                    onReverseWaypoints = onReverseWaypoints,
                    onClearWaypoints = onClearWaypoints,
                    onSaveCurrentRoute = onSaveCurrentRoute,
                    onLoadSavedRoute = onLoadSavedRoute,
                    onDeleteSavedRoute = onDeleteSavedRoute,
                    onImportGpxClicked = onImportGpxClicked,
                    onExportGpxClicked = onExportGpxClicked,
                    onStartRouteOnMap = onStartRouteOnMap,
                    contentPadding = innerPadding
                )

                2 -> TelemetryScreen(
                    simConfig = simConfig,
                    telemetry = telemetry,
                    onCopyNotice = onCopyNotice,
                    contentPadding = innerPadding
                )

                else -> BaseSettingsList(
                    glassSettings = glassSettings,
                    isDarkMode = isDarkMode,
                    simConfig = simConfig,
                    isMockAppSelected = isMockAppSelected,
                    canDrawOverlay = canDrawOverlay,
                    showSideDockToggle = showSideDockToggle,
                    onSetDarkMode = onSetDarkMode,
                    onSelectLanguage = onSelectLanguage,
                    onUpdateConfig = onUpdateConfig,
                    onUpdateGlassSettings = onUpdateGlassSettings,
                    onOpenDeveloperSettings = onOpenDeveloperSettings,
                    onOpenOverlaySettings = onOpenOverlaySettings,
                    contentPadding = innerPadding
                )
            }
        }
    }
}

@Composable
private fun BaseSettingsList(
    glassSettings: GlassSettings,
    isDarkMode: Boolean,
    simConfig: SimulationConfig,
    isMockAppSelected: Boolean,
    canDrawOverlay: Boolean,
    showSideDockToggle: Boolean,
    onSetDarkMode: (Boolean) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onUpdateConfig: (Boolean, (SimulationConfig) -> SimulationConfig) -> Unit,
    onUpdateGlassSettings: ((GlassSettings) -> GlassSettings) -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    contentPadding: PaddingValues
) {
    val theme = LocalGlassTheme.current
    val s = LocalSimStrings.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Multi-language switcher (symmetrical 3-column pill row)
        item {
            LiquidGlassCard {
                Text(
                    text = s.languageTitle,
                    color = theme.primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = s.languageDesc,
                    color = theme.secondaryText,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val active = glassSettings.appLanguage == lang
                        CleanPillButton(
                            onClick = { onSelectLanguage(lang) },
                            selected = active,
                            minHeight = 42.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            BalancedButtonText(
                                text = lang.displayName,
                                color = if (active) Color.White else theme.primaryText,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // 2. Appearance Mode: Only Light / Dark symmetrical 50/50 toggle
        item {
            LiquidGlassCard {
                Text(
                    text = s.appearanceTitle,
                    color = theme.primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = s.appearanceDesc,
                    color = theme.secondaryText,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CleanPillButton(
                        onClick = { onSetDarkMode(false) },
                        selected = !isDarkMode,
                        minHeight = 44.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        BalancedButtonText(
                            text = s.lightModeBtn,
                            color = if (!isDarkMode) Color.White else theme.primaryText,
                            fontSize = 13.sp
                        )
                    }
                    CleanPillButton(
                        onClick = { onSetDarkMode(true) },
                        selected = isDarkMode,
                        minHeight = 44.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        BalancedButtonText(
                            text = s.darkModeBtn,
                            color = if (isDarkMode) Color.White else theme.primaryText,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // 3. System Permissions & Multi-Provider Test Injection
        item {
            LiquidGlassCard {
                Text(
                    text = s.providersTitle,
                    color = theme.primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isMockAppSelected) s.mockGrantedText else s.mockPendingText,
                    color = if (isMockAppSelected) Color(0xFF10B981) else theme.accentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CleanPillButton(
                        onClick = onOpenDeveloperSettings,
                        selected = !isMockAppSelected,
                        minHeight = 40.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        BalancedButtonText(
                            text = if (isMockAppSelected) s.devOptionsOkBtn else s.devOptionsGrantBtn,
                            color = if (!isMockAppSelected) Color.White else theme.primaryText,
                            fontSize = 12.sp
                        )
                    }
                    CleanPillButton(
                        onClick = onOpenOverlaySettings,
                        selected = !canDrawOverlay,
                        minHeight = 40.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        BalancedButtonText(
                            text = if (canDrawOverlay) s.overlayOkBtn else s.overlayGrantBtn,
                            color = if (!canDrawOverlay) Color.White else theme.primaryText,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                ToggleSettingRow(
                    title = s.gpsProviderTitle,
                    subtitle = s.gpsProviderDesc,
                    checked = simConfig.injectGpsProvider,
                    onCheckedChange = { onUpdateConfig(false) { c -> c.copy(injectGpsProvider = it) } }
                )
                Spacer(Modifier.height(10.dp))
                ToggleSettingRow(
                    title = s.networkProviderTitle,
                    subtitle = s.networkProviderDesc,
                    checked = simConfig.injectNetworkProvider,
                    onCheckedChange = { onUpdateConfig(false) { c -> c.copy(injectNetworkProvider = it) } }
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Spacer(Modifier.height(10.dp))
                    ToggleSettingRow(
                        title = s.fusedProviderTitle,
                        subtitle = s.fusedProviderDesc,
                        checked = simConfig.injectFusedProvider,
                        onCheckedChange = { onUpdateConfig(false) { c -> c.copy(injectFusedProvider = it) } }
                    )
                }
            }
        }

        // 4. Map Tile Source Selector (Symmetrical 2x2 Grid)
        item {
            LiquidGlassCard {
                Text(
                    text = s.mapSourceTitle,
                    color = theme.primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = s.mapSourceDesc,
                    color = theme.secondaryText,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MapTileSource.entries.chunked(2).forEach { rowSources ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSources.forEach { src ->
                                val active = glassSettings.mapTileSource == src
                                CleanPillButton(
                                    onClick = { onUpdateGlassSettings { it.copy(mapTileSourceId = src.id) } },
                                    selected = active,
                                    minHeight = 42.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    BalancedButtonText(
                                        text = s.tileSourceLabel(src),
                                        color = if (active) Color.White else theme.primaryText,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Liquid Glass Optical Parameters & Layout Settings
        item {
            LiquidGlassCard {
                Text(
                    text = s.glassTitle,
                    color = theme.primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))

                Text(
                    text = "${s.glassStrengthLabel} (${(glassSettings.glassStrength * 100).toInt()}%)",
                    color = theme.secondaryText,
                    fontSize = 12.sp
                )
                LiquidSlider(
                    value = { glassSettings.glassStrength },
                    onValueChange = { v -> onUpdateGlassSettings { it.copy(glassStrength = v) } },
                    valueRange = 0.2f..1.0f
                )

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${s.blurIntensityLabel} (${(glassSettings.blurIntensity * 100).toInt()}%)",
                    color = theme.secondaryText,
                    fontSize = 12.sp
                )
                LiquidSlider(
                    value = { glassSettings.blurIntensity },
                    onValueChange = { v -> onUpdateGlassSettings { it.copy(blurIntensity = v) } },
                    valueRange = 0.1f..1.0f
                )

                Spacer(Modifier.height(12.dp))
                ToggleSettingRow(
                    title = s.chromaticTitle,
                    subtitle = s.chromaticDesc,
                    checked = glassSettings.chromaticAberration,
                    onCheckedChange = { onUpdateGlassSettings { gs -> gs.copy(chromaticAberration = it) } }
                )

                Spacer(Modifier.height(10.dp))
                ToggleSettingRow(
                    title = s.hideTopBannerTitle,
                    subtitle = s.hideTopBannerDesc,
                    checked = glassSettings.hideTopBanner,
                    onCheckedChange = { onUpdateGlassSettings { gs -> gs.copy(hideTopBanner = it) } }
                )

                if (showSideDockToggle) {
                    Spacer(Modifier.height(10.dp))
                    ToggleSettingRow(
                        title = s.sideDockRightTitle,
                        subtitle = s.sideDockRightDesc,
                        checked = glassSettings.sideDockRight,
                        onCheckedChange = { onUpdateGlassSettings { gs -> gs.copy(sideDockRight = it) } }
                    )
                }
            }
        }
    }
}
