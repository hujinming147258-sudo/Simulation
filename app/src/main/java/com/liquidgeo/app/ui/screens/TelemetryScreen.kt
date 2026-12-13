package com.liquidgeo.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidgeo.app.data.model.CoordSystem
import com.liquidgeo.app.data.model.GnssConstellation
import com.liquidgeo.app.data.model.GnssSatellite
import com.liquidgeo.app.data.model.SimulationConfig
import com.liquidgeo.app.data.model.TelemetrySnapshot
import com.liquidgeo.app.engine.CoordConverter
import com.liquidgeo.app.engine.GnssTelemetrySimulator
import com.liquidgeo.app.engine.KinematicFrame
import com.liquidgeo.app.ui.glass.BalancedButtonText
import com.liquidgeo.app.ui.glass.CleanPillButton
import com.liquidgeo.app.ui.glass.LiquidGlassCard
import com.liquidgeo.app.ui.glass.LocalGlassTheme
import com.liquidgeo.app.ui.i18n.LocalSimStrings
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun TelemetryScreen(
    simConfig: SimulationConfig,
    telemetry: TelemetrySnapshot,
    onCopyNotice: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val theme = LocalGlassTheme.current
    val s = LocalSimStrings.current
    val clipboard = LocalClipboardManager.current

    val wgsLat = if (telemetry.isRunning) telemetry.wgsLat else simConfig.targetWgsLat
    val wgsLng = if (telemetry.isRunning) telemetry.wgsLng else simConfig.targetWgsLng
    val gcj = remember(wgsLat, wgsLng) { CoordConverter.wgsToGcj(wgsLat, wgsLng) }
    val bd = remember(wgsLat, wgsLng) { CoordConverter.wgsToBd(wgsLat, wgsLng) }

    val previewSatellites = remember(telemetry.satellites, wgsLat, wgsLng, simConfig.signalEnvironment) {
        telemetry.satellites.ifEmpty {
            GnssTelemetrySimulator.generateConstellation(
                wgsLat, wgsLng, simConfig.signalEnvironment, System.currentTimeMillis()
            )
        }
    }
    val previewNmea = remember(telemetry.latestNmea, wgsLat, wgsLng, simConfig.signalEnvironment) {
        telemetry.latestNmea ?: GnssTelemetrySimulator.generateNmea(
            frame = KinematicFrame(
                wgsLat = wgsLat,
                wgsLng = wgsLng,
                altitudeMeters = simConfig.baseAltitudeMeters,
                speedMps = if (telemetry.isRunning) telemetry.speedMps else 0f,
                bearingDeg = telemetry.bearingDeg,
                horizontalAccuracyMeters = simConfig.signalEnvironment.baseAccuracyMeters,
                verticalAccuracyMeters = simConfig.signalEnvironment.baseAccuracyMeters * 1.25f,
                distanceDeltaMeters = 0.0,
                routeProgressFraction = 0f,
                activeWaypointIndex = 0
            ),
            satellites = previewSatellites,
            env = simConfig.signalEnvironment,
            timestampMs = System.currentTimeMillis()
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Tri-system Coordinate Conversion Matrix
        item {
            LiquidGlassCard {
                Text(
                    text = "${s.coordMatrixTitle} (${if (telemetry.isRunning) s.liveInjectingTag else s.staticPreviewTag})",
                    color = theme.primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CoordMatrixRow(
                        system = CoordSystem.WGS84,
                        lat = wgsLat,
                        lng = wgsLng,
                        onCopy = { txt ->
                            clipboard.setText(AnnotatedString(txt))
                            onCopyNotice("已复制 WGS-84 坐标")
                        }
                    )
                    CoordMatrixRow(
                        system = CoordSystem.GCJ02,
                        lat = gcj.lat,
                        lng = gcj.lng,
                        onCopy = { txt ->
                            clipboard.setText(AnnotatedString(txt))
                            onCopyNotice("已复制 GCJ-02 火星坐标")
                        }
                    )
                    CoordMatrixRow(
                        system = CoordSystem.BD09,
                        lat = bd.lat,
                        lng = bd.lng,
                        onCopy = { txt ->
                            clipboard.setText(AnnotatedString(txt))
                            onCopyNotice("已复制 BD-09 百度坐标")
                        }
                    )
                }
            }
        }

        // 2. Symmetrical 2x2 Kinematics & Provider Metrics Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTileCard(
                        title = s.metricSpeedTitle,
                        value = String.format(Locale.US, "%.1f km/h", telemetry.speedMps * 3.6f),
                        sub = String.format(Locale.US, "%.2f m/s · %s %.0f°", telemetry.speedMps, s.headingLabel, telemetry.bearingDeg),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    MetricTileCard(
                        title = s.metricAltTitle,
                        value = String.format(Locale.US, "%.1f m", if (telemetry.isRunning) telemetry.altitudeMeters else simConfig.baseAltitudeMeters),
                        sub = String.format(Locale.US, "H ±%.1fm · V ±%.1fm", telemetry.horizontalAccuracyMeters, telemetry.verticalAccuracyMeters),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTileCard(
                        title = s.metricTimeTitle,
                        value = formatDuration(telemetry.elapsedTimeSec),
                        sub = String.format(Locale.US, "%.2f km · #%d", telemetry.distanceTraveledMeters / 1000.0, telemetry.frameCount),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    val providersText = if (telemetry.injectedProviders.isEmpty()) {
                        s.providerIdleText
                    } else {
                        telemetry.injectedProviders.joinToString(" · ") { it.uppercase(Locale.US) }
                    }
                    MetricTileCard(
                        title = s.metricProviderTitle,
                        value = if (telemetry.isRunning) String.format(Locale.US, s.providerActiveFmt, telemetry.injectedProviders.size) else s.providerIdleText,
                        sub = providersText,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        // 3. Multi-Constellation GNSS Skyplot Radar
        item {
            LiquidGlassCard {
                val usedCount = previewSatellites.count { it.usedInFix }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(Locale.US, s.skyplotTitleFmt, usedCount, previewSatellites.size),
                        color = theme.primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = s.signalEnvLabel(simConfig.signalEnvironment),
                        color = theme.accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    GnssSkyplotCanvas(
                        satellites = previewSatellites,
                        modifier = Modifier.size(210.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Constellation legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    GnssConstellation.entries.forEach { c ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(c.colorHex))
                            )
                            Text(
                                text = c.label,
                                color = theme.secondaryText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // CN0 Signal Bars in symmetric 2-column grid
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    previewSatellites.take(8).chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { sat ->
                                SatelliteCn0Bar(sat = sat, modifier = Modifier.weight(1f))
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // 4. NMEA-0183 Live Stream Card
        item {
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = s.nmeaTitle,
                            color = theme.primaryText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = s.nmeaSubtitle,
                            color = theme.secondaryText,
                            fontSize = 11.sp
                        )
                    }
                    CleanPillButton(
                        onClick = {
                            val block = listOf(
                                previewNmea.gga,
                                previewNmea.rmc,
                                previewNmea.vtg,
                                previewNmea.gsa
                            ).joinToString("\n")
                            clipboard.setText(AnnotatedString(block))
                            onCopyNotice("已复制完整 NMEA 报文帧")
                        },
                        minHeight = 34.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = theme.accentColor, modifier = Modifier.size(14.dp))
                        BalancedButtonText(s.copyFrameBtn, color = theme.primaryText, fontSize = 11.sp)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(theme.subSurfaceBg)
                        .border(1.dp, theme.borderColor, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(previewNmea.gga, previewNmea.rmc, previewNmea.vtg, previewNmea.gsa).forEach { line ->
                        Text(
                            text = line,
                            color = theme.primaryText,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoordMatrixRow(
    system: CoordSystem,
    lat: Double,
    lng: Double,
    onCopy: (String) -> Unit
) {
    val theme = LocalGlassTheme.current
    val s = LocalSimStrings.current
    val coordText = String.format(Locale.US, "%.6f, %.6f", lat, lng)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(theme.subSurfaceBg)
            .border(1.dp, theme.borderColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${system.label} · ${s.coordDesc(system)}",
                color = theme.secondaryText,
                fontSize = 11.sp
            )
            Text(
                text = coordText,
                color = theme.primaryText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
        CleanPillButton(
            onClick = { onCopy(coordText) },
            minHeight = 32.dp,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = theme.accentColor, modifier = Modifier.size(14.dp))
            BalancedButtonText(s.copyBtn, color = theme.primaryText, fontSize = 11.sp)
        }
    }
}

@Composable
private fun MetricTileCard(
    title: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    val theme = LocalGlassTheme.current
    LiquidGlassCard(modifier = modifier, contentPadding = 14.dp) {
        Text(text = title, color = theme.secondaryText, fontSize = 11.sp, maxLines = 1)
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            color = theme.primaryText,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(6.dp))
        Text(
            text = sub,
            color = theme.accentColor,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GnssSkyplotCanvas(
    satellites: List<GnssSatellite>,
    modifier: Modifier = Modifier
) {
    val theme = LocalGlassTheme.current
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier) {
        val r = min(size.width, size.height) / 2f - 16f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val ringColor = theme.borderColor

        // Elevation rings: 0 deg (outer), 30 deg, 60 deg
        listOf(1f, 0.667f, 0.333f).forEach { frac ->
            drawCircle(
                color = ringColor,
                radius = r * frac,
                center = Offset(cx, cy),
                style = Stroke(width = 1.4f)
            )
        }
        drawLine(ringColor, Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = 1.2f)
        drawLine(ringColor, Offset(cx, cy - r), Offset(cx, cy + r), strokeWidth = 1.2f)

        val dirs = listOf("N" to Offset(cx, cy - r - 10f), "E" to Offset(cx + r + 10f, cy), "S" to Offset(cx, cy + r + 10f), "W" to Offset(cx - r - 10f, cy))
        dirs.forEach { (lbl, pos) ->
            val m = textMeasurer.measure(lbl, TextStyle(color = theme.secondaryText, fontSize = 10.sp, fontWeight = FontWeight.Bold))
            drawText(m, topLeft = Offset(pos.x - m.size.width / 2f, pos.y - m.size.height / 2f))
        }

        satellites.forEach { sat ->
            val radial = ((90f - sat.elevationDeg) / 90f).coerceIn(0f, 1f) * r
            val azRad = Math.toRadians(sat.azimuthDeg.toDouble())
            val sx = cx + (radial * sin(azRad)).toFloat()
            val sy = cy - (radial * cos(azRad)).toFloat()
            val col = Color(sat.constellation.colorHex)

            drawCircle(
                color = if (sat.usedInFix) col else col.copy(alpha = 0.45f),
                radius = if (sat.usedInFix) 9f else 6.5f,
                center = Offset(sx, sy)
            )
            if (sat.usedInFix) {
                drawCircle(
                    color = Color.White,
                    radius = 9f,
                    center = Offset(sx, sy),
                    style = Stroke(width = 1.6f)
                )
            }
        }
    }
}

@Composable
private fun SatelliteCn0Bar(sat: GnssSatellite, modifier: Modifier = Modifier) {
    val theme = LocalGlassTheme.current
    val frac = ((sat.cn0DbHz - 10f) / 40f).coerceIn(0.05f, 1f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(theme.subSurfaceBg)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${sat.constellation.code}${sat.svid}",
                color = theme.primaryText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = String.format(Locale.US, "%.0f dB", sat.cn0DbHz),
                color = theme.secondaryText,
                fontSize = 10.sp
            )
        }
        LinearProgressIndicator(
            progress = { frac },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape),
            color = Color(sat.constellation.colorHex),
            trackColor = theme.borderColor,
            strokeCap = StrokeCap.Round
        )
    }
}

private fun formatDuration(sec: Long): String {
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}
