package com.liquidgeo.app.ui.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidgeo.app.data.model.LatLngPoint
import com.liquidgeo.app.data.model.MapTileSource
import com.liquidgeo.app.data.model.Waypoint
import com.liquidgeo.app.engine.CoordConverter
import com.liquidgeo.app.ui.glass.LocalGlassTheme
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.tan

/**
 * Pure Compose Slippy-Map renderer that participates directly in Kyant's Backdrop layer graph,
 * enabling real-time Liquid Glass optical refraction over live street tiles and offline grid fallback.
 */
@Composable
fun LiquidTileMap(
    centerWgsLat: Double,
    centerWgsLng: Double,
    zoom: Float,
    tileSource: MapTileSource,
    targetWgs: LatLngPoint,
    realDeviceWgs: LatLngPoint?,
    simWgs: LatLngPoint?,
    simBearingDeg: Float,
    simAccuracyMeters: Float,
    isRunning: Boolean,
    waypoints: List<Waypoint>,
    trailWgs: List<LatLngPoint>,
    onCameraMove: (newCenterWgsLat: Double, newCenterWgsLng: Double, newZoom: Float) -> Unit,
    onMapTapWgs: (wgsLat: Double, wgsLng: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val theme = LocalGlassTheme.current
    val tileCache = remember(context) { MapTileCache(context) }
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()

    var tileVersion by remember { mutableIntStateOf(0) }
    val latestCenterLat by rememberUpdatedState(centerWgsLat)
    val latestCenterLng by rememberUpdatedState(centerWgsLng)
    val latestZoom by rememberUpdatedState(zoom)
    val latestSource by rememberUpdatedState(tileSource)
    val latestOnCamera by rememberUpdatedState(onCameraMove)
    val latestOnTap by rememberUpdatedState(onMapTapWgs)

    val useGcjTiles = tileSource == MapTileSource.AMAP_VECTOR
    val displayCenter = remember(centerWgsLat, centerWgsLng, useGcjTiles) {
        if (useGcjTiles) CoordConverter.wgsToGcj(centerWgsLat, centerWgsLng)
        else LatLngPoint(centerWgsLat, centerWgsLng)
    }

    val tileSizePx = 512.0 // crisp HiDPI scaling for @2x / scale=2 tiles

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(useGcjTiles) {
                detectTapGestures(
                    onTap = { tap ->
                        val curZoom = latestZoom.coerceIn(3f, 18.5f)
                        val curCenter = if (latestSource == MapTileSource.AMAP_VECTOR) {
                            CoordConverter.wgsToGcj(latestCenterLat, latestCenterLng)
                        } else {
                            LatLngPoint(latestCenterLat, latestCenterLng)
                        }
                        val tappedMapCoord = pixelToLatLng(
                            px = tap.x.toDouble(),
                            py = tap.y.toDouble(),
                            viewWidth = size.width.toDouble(),
                            viewHeight = size.height.toDouble(),
                            centerLat = curCenter.lat,
                            centerLng = curCenter.lng,
                            zoom = curZoom.toDouble(),
                            tileSize = tileSizePx
                        )
                        val tappedWgs = if (latestSource == MapTileSource.AMAP_VECTOR) {
                            CoordConverter.gcjToWgs(tappedMapCoord.lat, tappedMapCoord.lng)
                        } else {
                            tappedMapCoord
                        }
                        latestOnTap(tappedWgs.lat, tappedWgs.lng)
                    }
                )
            }
            .pointerInput(useGcjTiles) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    val curZoom = latestZoom.coerceIn(3f, 18.5f)
                    val newZoom = (curZoom + (ln(gestureZoom.toDouble()) / ln(2.0)).toFloat()).coerceIn(3f, 18.5f)
                    val curCenter = if (latestSource == MapTileSource.AMAP_VECTOR) {
                        CoordConverter.wgsToGcj(latestCenterLat, latestCenterLng)
                    } else {
                        LatLngPoint(latestCenterLat, latestCenterLng)
                    }
                    val worldPx = 2.0.pow(newZoom.toDouble()) * tileSizePx
                    val centerWorld = latLngToWorldPx(curCenter.lat, curCenter.lng, worldPx)
                    val nextWorldX = (centerWorld.x - pan.x).coerceIn(0.0, worldPx)
                    val nextWorldY = (centerWorld.y - pan.y).coerceIn(0.0, worldPx)
                    val nextMapCenter = worldPxToLatLng(nextWorldX, nextWorldY, worldPx)
                    val nextWgsCenter = if (latestSource == MapTileSource.AMAP_VECTOR) {
                        CoordConverter.gcjToWgs(nextMapCenter.lat, nextMapCenter.lng)
                    } else {
                        nextMapCenter
                    }
                    latestOnCamera(nextWgsCenter.lat.coerceIn(-85.0, 85.0), nextWgsCenter.lng, newZoom)
                }
            }
    ) {
        val bgFallback = if (tileSource == MapTileSource.CARTO_DARK || theme.isDark) {
            Color(0xFF141922)
        } else {
            Color(0xFFEAEFF6)
        }
        drawRect(bgFallback)

        // Read tileVersion so Canvas invalidates when async tiles finish loading
        @Suppress("UNUSED_EXPRESSION")
        tileVersion

        val clampedZoom = zoom.coerceIn(3f, 18.5f)
        val intZoom = floor(clampedZoom.toDouble()).toInt().coerceIn(3, 18)
        val scaleFactor = 2.0.pow((clampedZoom - intZoom).toDouble())
        val renderedTilePx = tileSizePx * scaleFactor
        val gridCount = 1 shl intZoom

        val worldPxAtZoom = renderedTilePx * gridCount
        val centerWorld = latLngToWorldPx(displayCenter.lat, displayCenter.lng, worldPxAtZoom)
        val topLeftWorldX = centerWorld.x - size.width / 2.0
        val topLeftWorldY = centerWorld.y - size.height / 2.0

        val minTileX = floor(topLeftWorldX / renderedTilePx).toInt()
        val maxTileX = floor((topLeftWorldX + size.width) / renderedTilePx).toInt()
        val minTileY = floor(topLeftWorldY / renderedTilePx).toInt().coerceIn(0, gridCount - 1)
        val maxTileY = floor((topLeftWorldY + size.height) / renderedTilePx).toInt().coerceIn(0, gridCount - 1)

        // Subtle offline coordinate grid underneath tiles
        val gridLineColor = if (theme.isDark || tileSource == MapTileSource.CARTO_DARK) {
            Color.White.copy(alpha = 0.06f)
        } else {
            Color.Black.copy(alpha = 0.05f)
        }

        val tilesToFetch = mutableListOf<Triple<Int, Int, Int>>()
        for (ty in minTileY..maxTileY) {
            for (txRaw in minTileX..maxTileX) {
                val tx = ((txRaw % gridCount) + gridCount) % gridCount
                val dx = (txRaw * renderedTilePx - topLeftWorldX).roundToInt()
                val dy = (ty * renderedTilePx - topLeftWorldY).roundToInt()
                val tileDrawSize = (renderedTilePx + 1.5).roundToInt()

                val bmp = tileCache.getCached(tileSource, intZoom, tx, ty)
                if (bmp != null) {
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset(dx, dy),
                        dstSize = IntSize(tileDrawSize, tileDrawSize)
                    )
                } else {
                    // Draw clean fallback tile grid cell
                    drawRect(
                        color = gridLineColor,
                        topLeft = Offset(dx.toFloat(), dy.toFloat()),
                        size = androidx.compose.ui.geometry.Size(tileDrawSize.toFloat(), tileDrawSize.toFloat()),
                        style = Stroke(width = 1f)
                    )
                    tilesToFetch += Triple(intZoom, tx, ty)
                }
            }
        }

        if (tilesToFetch.isNotEmpty()) {
            scope.launch {
                var loadedAny = false
                for ((z, x, y) in tilesToFetch.take(16)) {
                    if (tileCache.loadTile(tileSource, z, x, y) != null) {
                        loadedAny = true
                    }
                }
                if (loadedAny) {
                    tileVersion++
                }
            }
        }

        fun projectWgs(wgsLat: Double, wgsLng: Double): Offset {
            val mapCoord = if (useGcjTiles) CoordConverter.wgsToGcj(wgsLat, wgsLng) else LatLngPoint(wgsLat, wgsLng)
            val wp = latLngToWorldPx(mapCoord.lat, mapCoord.lng, worldPxAtZoom)
            return Offset((wp.x - topLeftWorldX).toFloat(), (wp.y - topLeftWorldY).toFloat())
        }

        // 1. Draw planned route polyline + waypoint nodes
        if (waypoints.size >= 2) {
            val path = Path()
            waypoints.forEachIndexed { idx, wp ->
                val pt = projectWgs(wp.wgsLat, wp.wgsLng)
                if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            drawPath(
                path = path,
                color = Color(0xFF2563EB).copy(alpha = 0.78f),
                style = Stroke(
                    width = 7f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 10f), 0f)
                )
            )
        }

        waypoints.forEachIndexed { idx, wp ->
            val pt = projectWgs(wp.wgsLat, wp.wgsLng)
            val nodeColor = when (idx) {
                0 -> Color(0xFF10B981)
                waypoints.lastIndex -> Color(0xFFEF4444)
                else -> Color(0xFF2563EB)
            }
            drawCircle(color = Color.White, radius = 12.dp.toPx(), center = pt)
            drawCircle(color = nodeColor, radius = 9.5.dp.toPx(), center = pt)
            val label = "${idx + 1}"
            val measured = textMeasurer.measure(
                text = label,
                style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(pt.x - measured.size.width / 2f, pt.y - measured.size.height / 2f)
            )
        }

        // 2. Draw live simulation breadcrumb trail
        if (trailWgs.size >= 2) {
            val trailPath = Path()
            trailWgs.forEachIndexed { idx, p ->
                val pt = projectWgs(p.lat, p.lng)
                if (idx == 0) trailPath.moveTo(pt.x, pt.y) else trailPath.lineTo(pt.x, pt.y)
            }
            drawPath(
                path = trailPath,
                color = Color(0xFF10B981).copy(alpha = 0.85f),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // 3. Draw real physical device position indicator (if available)
        if (realDeviceWgs != null) {
            val realOffset = projectWgs(realDeviceWgs.lat, realDeviceWgs.lng)
            drawCircle(color = Color(0xFF3B82F6).copy(alpha = 0.16f), radius = 22.dp.toPx(), center = realOffset)
            drawCircle(color = Color.White, radius = 9.dp.toPx(), center = realOffset)
            drawCircle(color = Color(0xFF3B82F6), radius = 6.5.dp.toPx(), center = realOffset)
        }

        // 4. Draw enlarged, high-visibility target anchor pin
        val targetOffset = projectWgs(targetWgs.lat, targetWgs.lng)
        drawTargetLocationPin(tip = targetOffset, accentColor = theme.accentColor)

        // 5. Draw active simulated GNSS position + accuracy halo + heading arrow
        if (isRunning && simWgs != null) {
            val simOffset = projectWgs(simWgs.lat, simWgs.lng)
            val metersPerPx = (156543.03392 * cos(Math.toRadians(simWgs.lat))) / (2.0.pow(clampedZoom.toDouble()) * 2.0)
            val accRadiusPx = (simAccuracyMeters / metersPerPx.coerceAtLeast(0.01)).toFloat()
                .coerceIn(18.dp.toPx(), 110.dp.toPx())

            drawCircle(
                color = Color(0xFF10B981).copy(alpha = 0.14f),
                radius = accRadiusPx,
                center = simOffset
            )
            drawCircle(
                color = Color(0xFF10B981).copy(alpha = 0.45f),
                radius = accRadiusPx,
                center = simOffset,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawBearingPuck(center = simOffset, bearingDeg = simBearingDeg)
        }
    }
}

private fun DrawScope.drawTargetLocationPin(tip: Offset, accentColor: Color) {
    // Ground halo & anchor dot
    drawCircle(color = accentColor.copy(alpha = 0.18f), radius = 24.dp.toPx(), center = tip)
    drawCircle(
        color = accentColor.copy(alpha = 0.45f),
        radius = 15.dp.toPx(),
        center = tip,
        style = Stroke(width = 1.5.dp.toPx())
    )
    drawCircle(color = accentColor, radius = 3.5.dp.toPx(), center = tip)

    // Pin body rising cleanly above the tapped coordinate tip
    val headRadius = 13.5.dp.toPx()
    val pinHeight = 35.dp.toPx()
    val headCenter = Offset(tip.x, tip.y - pinHeight + headRadius)

    val pinPath = Path().apply {
        moveTo(tip.x, tip.y - 2.dp.toPx())
        cubicTo(
            tip.x - headRadius * 0.45f, tip.y - pinHeight * 0.42f,
            headCenter.x - headRadius, headCenter.y + headRadius * 0.55f,
            headCenter.x - headRadius, headCenter.y
        )
        arcTo(
            rect = androidx.compose.ui.geometry.Rect(
                left = headCenter.x - headRadius,
                top = headCenter.y - headRadius,
                right = headCenter.x + headRadius,
                bottom = headCenter.y + headRadius
            ),
            startAngleDegrees = 180f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false
        )
        cubicTo(
            headCenter.x + headRadius, headCenter.y + headRadius * 0.55f,
            tip.x + headRadius * 0.45f, tip.y - pinHeight * 0.42f,
            tip.x, tip.y - 2.dp.toPx()
        )
        close()
    }

    drawPath(pinPath, color = Color.Black.copy(alpha = 0.16f))
    drawPath(pinPath, color = accentColor)
    drawPath(pinPath, color = Color.White, style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round))
    drawCircle(color = Color.White, radius = 5.dp.toPx(), center = headCenter)
}

private fun DrawScope.drawBearingPuck(center: Offset, bearingDeg: Float) {
    drawCircle(color = Color.White, radius = 14.dp.toPx(), center = center)
    drawCircle(color = Color(0xFF10B981), radius = 11.dp.toPx(), center = center)
    rotate(degrees = bearingDeg, pivot = center) {
        val tipY = center.y - 7.5.dp.toPx()
        val baseY = center.y + 5.dp.toPx()
        val halfW = 4.5.dp.toPx()
        val arrow = Path().apply {
            moveTo(center.x, tipY)
            lineTo(center.x + halfW, baseY)
            lineTo(center.x, center.y + 1.8.dp.toPx())
            lineTo(center.x - halfW, baseY)
            close()
        }
        drawPath(arrow, color = Color.White)
    }
}

private data class WorldPx(val x: Double, val y: Double)

private fun latLngToWorldPx(lat: Double, lng: Double, worldPx: Double): WorldPx {
    val clampedLat = lat.coerceIn(-85.0511, 85.0511)
    val siny = sin(Math.toRadians(clampedLat))
    val x = (lng + 180.0) / 360.0 * worldPx
    val y = (0.5 - ln((1.0 + siny) / (1.0 - siny)) / (4.0 * PI)) * worldPx
    return WorldPx(x, y)
}

private fun worldPxToLatLng(worldX: Double, worldY: Double, worldPx: Double): LatLngPoint {
    val lng = (worldX / worldPx) * 360.0 - 180.0
    val n = PI - 2.0 * PI * (worldY / worldPx)
    val lat = Math.toDegrees(atan(sinh(n)))
    return LatLngPoint(lat.coerceIn(-85.0511, 85.0511), ((lng + 540.0) % 360.0) - 180.0)
}

private fun pixelToLatLng(
    px: Double,
    py: Double,
    viewWidth: Double,
    viewHeight: Double,
    centerLat: Double,
    centerLng: Double,
    zoom: Double,
    tileSize: Double
): LatLngPoint {
    val worldPx = 2.0.pow(zoom) * tileSize
    val centerWorld = latLngToWorldPx(centerLat, centerLng, worldPx)
    val targetWorldX = (centerWorld.x - viewWidth / 2.0 + px).coerceIn(0.0, worldPx)
    val targetWorldY = (centerWorld.y - viewHeight / 2.0 + py).coerceIn(0.0, worldPx)
    return worldPxToLatLng(targetWorldX, targetWorldY, worldPx)
}
