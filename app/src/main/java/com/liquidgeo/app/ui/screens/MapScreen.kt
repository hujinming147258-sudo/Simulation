package com.liquidgeo.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.liquidgeo.app.data.model.LatLngPoint
import com.liquidgeo.app.data.model.MapTileSource
import com.liquidgeo.app.data.model.SimulationConfig
import com.liquidgeo.app.data.model.SimulationMode
import com.liquidgeo.app.data.model.TelemetrySnapshot
import com.liquidgeo.app.data.remote.PlaceSearchResult
import com.liquidgeo.app.engine.CoordConverter
import com.liquidgeo.app.ui.glass.BalancedButtonText
import com.liquidgeo.app.ui.glass.CleanPillButton
import com.liquidgeo.app.ui.glass.LiquidButton
import com.liquidgeo.app.ui.glass.LiquidGlassCard
import com.liquidgeo.app.ui.glass.LiquidGlassSurfaceCard
import com.liquidgeo.app.ui.glass.LiquidSegmentedControl
import com.liquidgeo.app.ui.glass.LocalGlassTheme
import com.liquidgeo.app.ui.i18n.LocalSimStrings
import com.liquidgeo.app.ui.map.LiquidTileMap
import java.util.Locale

@Composable
fun MapScreen(
    simConfig: SimulationConfig,
    telemetry: TelemetrySnapshot,
    tileSource: MapTileSource,
    mapCenterLat: Double,
    mapCenterLng: Double,
    mapZoom: Float,
    realDeviceWgs: LatLngPoint?,
    mapEditRouteMode: Boolean,
    isMockAppSelected: Boolean,
    searchResults: List<PlaceSearchResult>,
    searchBusy: Boolean,
    onCameraMove: (Double, Double, Float) -> Unit,
    onZoomBy: (Float) -> Unit,
    onMapTapWgs: (Double, Double) -> Unit,
    onSearchTextChanged: (String) -> Unit,
    onSearchQuery: (String) -> Unit,
    onClearSearch: () -> Unit,
    onApplySearchResult: (PlaceSearchResult) -> Unit,
    onCycleTileSource: () -> Unit,
    onToggleEditRouteMode: () -> Unit,
    onSelectMode: (SimulationMode) -> Unit,
    onToggleSimulation: () -> Unit,
    onTogglePause: () -> Unit,
    onSavePlace: (String) -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onLocateActualDevice: () -> Unit,
    contentPadding: PaddingValues
) {
    val theme = LocalGlassTheme.current
    val s = LocalSimStrings.current
    val focusManager = LocalFocusManager.current
    val mapBackdrop = rememberLayerBackdrop()

    var query by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var placeNameDraft by remember { mutableStateOf("") }

    if (showSaveDialog) {
        Dialog(onDismissRequest = { showSaveDialog = false }) {
            LiquidGlassCard(cornerRadius = 24.dp, contentPadding = 18.dp) {
                Text(
                    text = s.saveDialogTitle,
                    color = theme.primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(theme.subSurfaceBg)
                        .border(1.dp, theme.borderColor, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (placeNameDraft.isEmpty()) {
                        Text(s.saveDialogHint, color = theme.secondaryText, fontSize = 13.sp)
                    }
                    BasicTextField(
                        value = placeNameDraft,
                        onValueChange = { placeNameDraft = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = theme.primaryText,
                            fontSize = 14.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        cursorBrush = SolidColor(theme.accentColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidButton(
                        onClick = { showSaveDialog = false },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        height = 44.dp
                    ) {
                        BalancedButtonText(s.cancelBtn, color = theme.primaryText, fontSize = 14.sp)
                    }
                    LiquidButton(
                        onClick = {
                            onSavePlace(placeNameDraft)
                            placeNameDraft = ""
                            showSaveDialog = false
                        },
                        tint = theme.accentColor,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        height = 44.dp
                    ) {
                        BalancedButtonText(s.confirmSaveBtn, color = Color.White, fontSize = 14.sp)
                    }
                }
            }
        }
    }

    val activeWgs = if (telemetry.isRunning) {
        LatLngPoint(telemetry.wgsLat, telemetry.wgsLng)
    } else {
        LatLngPoint(simConfig.targetWgsLat, simConfig.targetWgsLng)
    }
    val shownCoord = remember(activeWgs, simConfig.displayCoordSystem) {
        CoordConverter.fromWgs(activeWgs.lat, activeWgs.lng, simConfig.displayCoordSystem)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Layer 0: Native Compose Tile Map captured into mapBackdrop for real-time optical refraction
        LiquidTileMap(
            centerWgsLat = mapCenterLat,
            centerWgsLng = mapCenterLng,
            zoom = mapZoom,
            tileSource = tileSource,
            targetWgs = LatLngPoint(simConfig.targetWgsLat, simConfig.targetWgsLng),
            realDeviceWgs = realDeviceWgs,
            simWgs = if (telemetry.isRunning) LatLngPoint(telemetry.wgsLat, telemetry.wgsLng) else null,
            simBearingDeg = telemetry.bearingDeg,
            simAccuracyMeters = telemetry.horizontalAccuracyMeters,
            isRunning = telemetry.isRunning,
            waypoints = simConfig.waypoints,
            trailWgs = telemetry.recentTrailWgs,
            onCameraMove = onCameraMove,
            onMapTapWgs = onMapTapWgs,
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(mapBackdrop)
        )

        // Layer 1: Floating Liquid Glass HUD overlays respecting top/bottom symmetric contentPadding
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD: Search & Developer Options prompt
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassSurfaceCard(
                    backdrop = mapBackdrop,
                    cornerRadius = 20.dp,
                    contentPadding = 10.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = theme.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        BasicTextField(
                            value = query,
                            onValueChange = {
                                query = it
                                onSearchTextChanged(it)
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = theme.primaryText,
                                fontSize = 14.sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.Both
                                )
                            ),
                            cursorBrush = SolidColor(theme.accentColor),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    focusManager.clearFocus()
                                    onSearchQuery(query)
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .onFocusChanged { isSearchFocused = it.isFocused },
                            decorationBox = { innerTextField ->
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (query.isEmpty() && !isSearchFocused) {
                                        Text(
                                            text = s.searchPlaceholder,
                                            color = theme.secondaryText,
                                            fontSize = 13.sp,
                                            style = TextStyle(
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                lineHeightStyle = LineHeightStyle(
                                                    alignment = LineHeightStyle.Alignment.Center,
                                                    trim = LineHeightStyle.Trim.Both
                                                )
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                        if (searchBusy) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = theme.accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        } else if (query.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "清除",
                                tint = theme.secondaryText,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable {
                                        query = ""
                                        onClearSearch()
                                    }
                            )
                        }
                        CleanPillButton(
                            onClick = {
                                focusManager.clearFocus()
                                onSearchQuery(query)
                            },
                            selected = true,
                            minHeight = 34.dp,
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            BalancedButtonText(s.locateBtn, color = Color.White, fontSize = 12.sp)
                        }
                    }
                }

                AnimatedVisibility(visible = searchResults.isNotEmpty()) {
                    LiquidGlassSurfaceCard(
                        backdrop = mapBackdrop,
                        cornerRadius = 18.dp,
                        contentPadding = 10.dp
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            searchResults.take(5).forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(theme.subSurfaceBg.copy(alpha = 0.72f))
                                        .clickable {
                                            focusManager.clearFocus()
                                            onApplySearchResult(item)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = item.displayName,
                                        color = theme.primaryText,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = s.locateBtn,
                                        color = theme.accentColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = !isMockAppSelected) {
                    LiquidGlassSurfaceCard(
                        backdrop = mapBackdrop,
                        cornerRadius = 18.dp,
                        contentPadding = 10.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp)
                            ) {
                                Text(
                                    text = s.mockNotAuthorizedTitle,
                                    color = theme.primaryText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = s.mockNotAuthorizedDesc,
                                    color = theme.secondaryText,
                                    fontSize = 11.sp
                                )
                            }
                            CleanPillButton(
                                onClick = onOpenDeveloperSettings,
                                selected = true,
                                minHeight = 34.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                BalancedButtonText(s.goSettingsBtn, color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Middle Right Floating Tool Rail (5 uniform 42x42dp circular glass pills; no floating joystick button)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.CenterEnd
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    MapToolButton(
                        icon = Icons.Rounded.Add,
                        contentDesc = s.zoomInDesc,
                        active = false,
                        onClick = { onZoomBy(1f) }
                    )
                    MapToolButton(
                        icon = Icons.Rounded.Remove,
                        contentDesc = s.zoomOutDesc,
                        active = false,
                        onClick = { onZoomBy(-1f) }
                    )
                    MapToolButton(
                        icon = Icons.Rounded.MyLocation,
                        contentDesc = s.locateActualDesc,
                        active = false,
                        onClick = onLocateActualDevice
                    )
                    MapToolButton(
                        icon = Icons.Rounded.Layers,
                        contentDesc = "${s.switchMapDesc} (${s.tileSourceLabel(tileSource)})",
                        active = false,
                        onClick = onCycleTileSource
                    )
                    MapToolButton(
                        icon = Icons.Rounded.EditLocationAlt,
                        contentDesc = s.routeTapModeDesc,
                        active = mapEditRouteMode,
                        onClick = onToggleEditRouteMode
                    )
                }
            }

            // Bottom HUD: Mode Selector + Telemetry Summary + Symmetrical Action Buttons
            LiquidGlassSurfaceCard(
                backdrop = mapBackdrop,
                cornerRadius = 24.dp,
                contentPadding = 12.dp
            ) {
                val modes = SimulationMode.entries
                LiquidSegmentedControl(
                    items = modes.map { s.modeLabel(it) },
                    selectedIndex = modes.indexOf(simConfig.mode).coerceAtLeast(0),
                    onSelect = { idx -> onSelectMode(modes[idx]) },
                    backdrop = mapBackdrop
                )

                Spacer(Modifier.height(10.dp))

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "${simConfig.displayCoordSystem.label} · ${
                            String.format(Locale.US, "%.6f, %.6f", shownCoord.lat, shownCoord.lng)
                        }",
                        color = theme.primaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    val statusSub = if (telemetry.isRunning) {
                        val speedKmh = telemetry.speedMps * 3.6f
                        String.format(
                            Locale.US,
                            "%s %.1f km/h · %s %.0f° · %s ±%.1fm · %s %.0fm",
                            s.speedLabel, speedKmh, s.headingLabel, telemetry.bearingDeg,
                            s.accuracyLabel, telemetry.horizontalAccuracyMeters, s.altitudeLabel, telemetry.altitudeMeters
                        )
                    } else {
                        "WGS84: ${String.format(Locale.US, "%.6f, %.6f", activeWgs.lat, activeWgs.lng)} · ${s.tileSourceLabel(tileSource)}"
                    }
                    Text(
                        text = statusSub,
                        color = theme.secondaryText,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Symmetrical equal-height, equal-width dual action row (never displays floating joystick button)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (telemetry.isRunning) {
                        LiquidButton(
                            onClick = onTogglePause,
                            backdrop = mapBackdrop,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            height = 46.dp
                        ) {
                            Icon(
                                imageVector = if (telemetry.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = null,
                                tint = theme.primaryText,
                                modifier = Modifier.size(18.dp)
                            )
                            BalancedButtonText(
                                text = if (telemetry.isPaused) s.resumeSimAction else s.pauseSimAction,
                                color = theme.primaryText,
                                fontSize = 14.sp
                            )
                        }
                        LiquidButton(
                            onClick = onToggleSimulation,
                            tint = Color(0xFFDC2626),
                            backdrop = mapBackdrop,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            height = 46.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            BalancedButtonText(
                                text = s.stopSimAction,
                                color = Color.White,
                                fontSize = 14.sp
                            )
                        }
                    } else {
                        LiquidButton(
                            onClick = { showSaveDialog = true },
                            backdrop = mapBackdrop,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            height = 46.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                tint = theme.primaryText,
                                modifier = Modifier.size(17.dp)
                            )
                            BalancedButtonText(
                                text = s.savePlaceAction,
                                color = theme.primaryText,
                                fontSize = 14.sp
                            )
                        }
                        LiquidButton(
                            onClick = onToggleSimulation,
                            tint = theme.accentColor,
                            backdrop = mapBackdrop,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            height = 46.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            BalancedButtonText(
                                text = s.startSimAction,
                                color = Color.White,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapToolButton(
    icon: ImageVector,
    contentDesc: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val theme = LocalGlassTheme.current
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(if (active) theme.accentColor else theme.chromeSurfaceColor)
            .border(
                width = 1.dp,
                color = if (active) theme.accentColor else theme.borderColor,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = if (active) Color.White else theme.primaryText,
            modifier = Modifier.size(20.dp)
        )
    }
}
