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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MyLocation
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidgeo.app.data.model.CoordSystem
import com.liquidgeo.app.data.model.SavedPlace
import com.liquidgeo.app.engine.CoordConverter
import com.liquidgeo.app.ui.glass.BalancedButtonText
import com.liquidgeo.app.ui.glass.CleanPillButton
import com.liquidgeo.app.ui.glass.LiquidButton
import com.liquidgeo.app.ui.glass.LiquidGlassCard
import com.liquidgeo.app.ui.glass.LiquidSegmentedControl
import com.liquidgeo.app.ui.glass.LocalGlassTheme
import com.liquidgeo.app.ui.i18n.LocalSimStrings
import java.util.Locale

@Composable
fun SavedPlacesScreen(
    savedPlaces: List<SavedPlace>,
    displayCoordSystem: CoordSystem,
    onApplyCoordInput: (String, CoordSystem) -> Boolean,
    onApplyPlace: (SavedPlace) -> Unit,
    onAppendPlaceToRoute: (SavedPlace) -> Unit,
    onDeletePlace: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val theme = LocalGlassTheme.current
    val s = LocalSimStrings.current
    val focusManager = LocalFocusManager.current
    var inputSystem by remember { mutableStateOf(displayCoordSystem) }
    var coordInput by remember { mutableStateOf("") }

    val parsedPreview = remember(coordInput, inputSystem) {
        CoordConverter.parseCoordinateInput(coordInput)?.let { pt ->
            val wgs = CoordConverter.toWgs(pt.lat, pt.lng, inputSystem)
            val gcj = CoordConverter.wgsToGcj(wgs.lat, wgs.lng)
            val bd = CoordConverter.wgsToBd(wgs.lat, wgs.lng)
            Triple(wgs, gcj, bd)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Multi-Coordinate System Converter & Precision Jump Card
        item {
            LiquidGlassCard {
                Text(
                    text = s.coordConverterTitle,
                    color = theme.primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = s.coordConverterDesc,
                    color = theme.secondaryText,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))

                val systems = CoordSystem.entries
                LiquidSegmentedControl(
                    items = systems.map { it.label },
                    selectedIndex = systems.indexOf(inputSystem),
                    onSelect = { inputSystem = systems[it] }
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
                    if (coordInput.isEmpty()) {
                        Text(s.coordInputHint, color = theme.secondaryText, fontSize = 13.sp)
                    }
                    BasicTextField(
                        value = coordInput,
                        onValueChange = { coordInput = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = theme.primaryText,
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        cursorBrush = SolidColor(theme.accentColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (parsedPreview != null) {
                    Spacer(Modifier.height(10.dp))
                    val (wgs, gcj, bd) = parsedPreview
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(theme.subSurfaceBg)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "WGS-84: %.6f, %.6f", wgs.lat, wgs.lng),
                            color = theme.primaryText,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = String.format(Locale.US, "GCJ-02: %.6f, %.6f", gcj.lat, gcj.lng),
                            color = theme.secondaryText,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = String.format(Locale.US, "BD-09 : %.6f, %.6f", bd.lat, bd.lng),
                            color = theme.secondaryText,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidButton(
                        onClick = {
                            coordInput = ""
                            focusManager.clearFocus()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        height = 46.dp
                    ) {
                        BalancedButtonText(s.clearInputBtn, color = theme.primaryText, fontSize = 14.sp)
                    }
                    LiquidButton(
                        onClick = {
                            focusManager.clearFocus()
                            if (onApplyCoordInput(coordInput, inputSystem)) {
                                coordInput = ""
                            }
                        },
                        tint = theme.accentColor,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        height = 46.dp
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        BalancedButtonText(s.jumpToCoordBtn, color = Color.White, fontSize = 14.sp)
                    }
                }
            }
        }

        // 2. Saved Places Cards
        items(savedPlaces, key = { it.id }) { place ->
            val shown = remember(place, displayCoordSystem) {
                CoordConverter.fromWgs(place.wgsLat, place.wgsLng, displayCoordSystem)
            }
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = place.name,
                            color = theme.primaryText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${place.category} · ${displayCoordSystem.label}: ${
                                String.format(Locale.US, "%.6f, %.6f", shown.lat, shown.lng)
                            }",
                            color = theme.secondaryText,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "删除收藏",
                        tint = theme.secondaryText,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onDeletePlace(place.id) }
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CleanPillButton(
                        onClick = { onAppendPlaceToRoute(place) },
                        minHeight = 40.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, tint = theme.accentColor, modifier = Modifier.size(16.dp))
                        BalancedButtonText(s.addWaypointBtn, color = theme.primaryText, fontSize = 13.sp)
                    }
                    CleanPillButton(
                        onClick = { onApplyPlace(place) },
                        selected = true,
                        minHeight = 40.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        BalancedButtonText(s.setAnchorBtn, color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
