package com.liquidgeo.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SwapVert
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.liquidgeo.app.data.local.LocalGeoStore
import com.liquidgeo.app.data.model.RouteLoopMode
import com.liquidgeo.app.data.model.SavedRoute
import com.liquidgeo.app.data.model.SignalEnvironment
import com.liquidgeo.app.data.model.SimulationConfig
import com.liquidgeo.app.data.model.SpeedProfile
import com.liquidgeo.app.ui.glass.BalancedButtonText
import com.liquidgeo.app.ui.glass.CleanPillButton
import com.liquidgeo.app.ui.glass.LiquidButton
import com.liquidgeo.app.ui.glass.LiquidGlassCard
import com.liquidgeo.app.ui.glass.LiquidSlider
import com.liquidgeo.app.ui.glass.LiquidToggle
import com.liquidgeo.app.ui.glass.LocalGlassTheme
import com.liquidgeo.app.ui.i18n.LocalSimStrings
import java.util.Locale

@Composable
fun RouteScreen(
    simConfig: SimulationConfig,
    savedRoutes: List<SavedRoute>,
    onUpdateConfig: (Boolean, (SimulationConfig) -> SimulationConfig) -> Unit,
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
    contentPadding: PaddingValues
) {
    val theme = LocalGlassTheme.current
    val s = LocalSimStrings.current
    var showSaveRouteDialog by remember { mutableStateOf(false) }
    var routeNameDraft by remember { mutableStateOf("") }

    if (showSaveRouteDialog) {
        Dialog(onDismissRequest = { showSaveRouteDialog = false }) {
            LiquidGlassCard(cornerRadius = 24.dp, contentPadding = 18.dp) {
                Text(
                    text = s.saveRouteDialogTitle,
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
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    if (routeNameDraft.isEmpty()) {
                        Text(s.saveRouteDialogHint, color = theme.secondaryText, fontSize = 13.sp)
                    }
                    BasicTextField(
                        value = routeNameDraft,
                        onValueChange = { routeNameDraft = it },
                        singleLine = true,
                        textStyle = TextStyle(color = theme.primaryText, fontSize = 14.sp),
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
                        onClick = { showSaveRouteDialog = false },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        height = 44.dp
                    ) {
                        BalancedButtonText(s.cancelBtn, color = theme.primaryText, fontSize = 14.sp)
                    }
                    LiquidButton(
                        onClick = {
                            onSaveCurrentRoute(routeNameDraft)
                            routeNameDraft = ""
                            showSaveRouteDialog = false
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Speed & Altitude Kinematics Card
        item {
            LiquidGlassCard {
                Text(
                    text = s.kinematicsTitle,
                    color = theme.primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = String.format(
                        Locale.US,
                        s.currentSpeedFmt,
                        simConfig.speedMps,
                        simConfig.speedMps * 3.6f,
                        simConfig.baseAltitudeMeters
                    ),
                    color = theme.accentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))

                // Symmetrical 3x2 grid for speed presets
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpeedProfile.entries.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { profile ->
                                val selected = kotlin.math.abs(simConfig.speedMps - profile.defaultMps) < 0.15f
                                CleanPillButton(
                                    onClick = { onApplySpeedProfile(profile) },
                                    selected = selected,
                                    minHeight = 46.dp,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        BalancedButtonText(
                                            text = s.speedProfileLabel(profile),
                                            color = if (selected) Color.White else theme.primaryText,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = profile.kmhLabel,
                                            color = if (selected) Color.White.copy(alpha = 0.85f) else theme.secondaryText,
                                            fontSize = 10.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = String.format(Locale.US, s.fineTuneSpeedLabel, simConfig.speedMps),
                    color = theme.secondaryText,
                    fontSize = 12.sp
                )
                LiquidSlider(
                    value = { simConfig.speedMps.coerceIn(0f, 90f) },
                    onValueChange = { v -> onUpdateConfig(false) { it.copy(speedMps = v) } },
                    valueRange = 0f..90f
                )

                Spacer(Modifier.height(6.dp))
                Text(
                    text = String.format(Locale.US, s.baseAltitudeLabel, simConfig.baseAltitudeMeters),
                    color = theme.secondaryText,
                    fontSize = 12.sp
                )
                LiquidSlider(
                    value = { simConfig.baseAltitudeMeters.toFloat().coerceIn(-50f, 3500f) },
                    onValueChange = { v -> onUpdateConfig(false) { it.copy(baseAltitudeMeters = v.toDouble()) } },
                    valueRange = -50f..3500f
                )
            }
        }

        // 2. Deep Signal & Physics Engine Parameters Card
        item {
            LiquidGlassCard {
                Text(
                    text = s.physicsEngineTitle,
                    color = theme.primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))

                ToggleSettingRow(
                    title = s.ouDriftTitle,
                    subtitle = s.ouDriftDesc,
                    checked = simConfig.enableMicroDrift,
                    onCheckedChange = { on -> onUpdateConfig(false) { it.copy(enableMicroDrift = on) } }
                )

                if (simConfig.enableMicroDrift) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = String.format(Locale.US, s.driftRadiusLabel, simConfig.driftRadiusMeters),
                        color = theme.secondaryText,
                        fontSize = 12.sp
                    )
                    LiquidSlider(
                        value = { simConfig.driftRadiusMeters.coerceIn(0.5f, 10f) },
                        onValueChange = { v -> onUpdateConfig(false) { it.copy(driftRadiusMeters = v) } },
                        valueRange = 0.5f..10f
                    )
                }

                Spacer(Modifier.height(10.dp))
                ToggleSettingRow(
                    title = s.speedWaveTitle,
                    subtitle = s.speedWaveDesc,
                    checked = simConfig.enableSpeedFluctuation,
                    onCheckedChange = { on -> onUpdateConfig(false) { it.copy(enableSpeedFluctuation = on) } }
                )

                Spacer(Modifier.height(10.dp))
                ToggleSettingRow(
                    title = s.turnDecelTitle,
                    subtitle = s.turnDecelDesc,
                    checked = simConfig.enableTurnDeceleration,
                    onCheckedChange = { on -> onUpdateConfig(false) { it.copy(enableTurnDeceleration = on) } }
                )

                Spacer(Modifier.height(10.dp))
                ToggleSettingRow(
                    title = s.terrainAltTitle,
                    subtitle = s.terrainAltDesc,
                    checked = simConfig.enableAltitudeTerrain,
                    onCheckedChange = { on -> onUpdateConfig(false) { it.copy(enableAltitudeTerrain = on) } }
                )

                Spacer(Modifier.height(12.dp))
                Text(
                    text = s.signalEnvTitle,
                    color = theme.primaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SignalEnvironment.entries.forEach { env ->
                        val selected = simConfig.signalEnvironment == env
                        CleanPillButton(
                            onClick = { onSetSignalEnvironment(env) },
                            selected = selected,
                            minHeight = 42.dp,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            BalancedButtonText(
                                text = s.signalEnvLabel(env),
                                color = if (selected) Color.White else theme.primaryText,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "${s.updateRateTitle} (${simConfig.updateRateHz} Hz)",
                    color = theme.primaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                val rates = listOf(1, 2, 5, 10)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rates.forEach { hz ->
                        val selected = simConfig.updateRateHz == hz
                        CleanPillButton(
                            onClick = { onUpdateConfig(false) { it.copy(updateRateHz = hz) } },
                            selected = selected,
                            minHeight = 38.dp,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            BalancedButtonText(
                                text = "$hz Hz",
                                color = if (selected) Color.White else theme.primaryText,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // 3. Current Route Waypoints & GPX Import/Export Card
        item {
            val totalDist = remember(simConfig.waypoints) {
                LocalGeoStore.computeRouteDistance(simConfig.waypoints)
            }
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${s.currentWaypointsTitle} (${simConfig.waypoints.size})",
                            color = theme.primaryText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format(Locale.US, s.waypointsTipFmt, totalDist / 1000.0),
                            color = theme.secondaryText,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RouteLoopMode.entries.forEach { loop ->
                        val selected = simConfig.loopMode == loop
                        CleanPillButton(
                            onClick = { onSetLoopMode(loop) },
                            selected = selected,
                            minHeight = 38.dp,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            BalancedButtonText(
                                text = s.loopModeLabel(loop),
                                color = if (selected) Color.White else theme.primaryText,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                if (simConfig.waypoints.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        simConfig.waypoints.forEachIndexed { idx, wp ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(theme.subSurfaceBg)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${idx + 1}. ${wp.name}",
                                        color = theme.primaryText,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = String.format(Locale.US, "WGS84: %.6f, %.6f", wp.wgsLat, wp.wgsLng),
                                        color = theme.secondaryText,
                                        fontSize = 11.sp
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "删除航点",
                                    tint = theme.secondaryText,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { onRemoveWaypoint(wp.id) }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CleanPillButton(
                        onClick = onReverseWaypoints,
                        enabled = simConfig.waypoints.size >= 2,
                        minHeight = 40.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Icon(Icons.Rounded.SwapVert, contentDescription = null, tint = theme.primaryText, modifier = Modifier.size(16.dp))
                        BalancedButtonText(s.reverseWaypointsBtn, color = theme.primaryText, fontSize = 12.sp)
                    }
                    CleanPillButton(
                        onClick = onClearWaypoints,
                        enabled = simConfig.waypoints.isNotEmpty(),
                        minHeight = 40.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = theme.primaryText, modifier = Modifier.size(16.dp))
                        BalancedButtonText(s.clearWaypointsBtn, color = theme.primaryText, fontSize = 12.sp)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CleanPillButton(
                        onClick = onImportGpxClicked,
                        minHeight = 40.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = theme.accentColor, modifier = Modifier.size(16.dp))
                        BalancedButtonText(s.importGpxBtn, color = theme.primaryText, fontSize = 12.sp)
                    }
                    CleanPillButton(
                        onClick = onExportGpxClicked,
                        minHeight = 40.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = theme.accentColor, modifier = Modifier.size(16.dp))
                        BalancedButtonText(s.exportGpxBtn, color = theme.primaryText, fontSize = 12.sp)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidButton(
                        onClick = { showSaveRouteDialog = true },
                        enabled = simConfig.waypoints.size >= 2,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        height = 46.dp
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, tint = theme.primaryText, modifier = Modifier.size(16.dp))
                        BalancedButtonText(s.saveRouteBtn, color = theme.primaryText, fontSize = 13.sp)
                    }
                    LiquidButton(
                        onClick = onStartRouteOnMap,
                        enabled = simConfig.waypoints.size >= 2,
                        tint = theme.accentColor,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        height = 46.dp
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        BalancedButtonText(s.startRouteMapBtn, color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }

        // 4. Saved Routes Library
        if (savedRoutes.isNotEmpty()) {
            item {
                LiquidGlassCard {
                    Text(
                        text = "${s.savedRoutesTitle} (${savedRoutes.size})",
                        color = theme.primaryText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        savedRoutes.forEach { route ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(theme.subSurfaceBg)
                                    .border(1.dp, theme.borderColor, RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = route.name,
                                        color = theme.primaryText,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "%d 个航点 · %.2f km",
                                            route.waypoints.size,
                                            route.totalDistanceMeters / 1000.0
                                        ),
                                        color = theme.secondaryText,
                                        fontSize = 11.sp
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CleanPillButton(
                                        onClick = { onLoadSavedRoute(route) },
                                        selected = true,
                                        minHeight = 34.dp,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        BalancedButtonText(s.loadRouteBtn, color = Color.White, fontSize = 12.sp)
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "删除路线",
                                        tint = theme.secondaryText,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable { onDeleteSavedRoute(route.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val theme = LocalGlassTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                color = theme.primaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = theme.secondaryText,
                fontSize = 11.sp
            )
        }
        LiquidToggle(
            selected = { checked },
            onSelect = onCheckedChange
        )
    }
}
