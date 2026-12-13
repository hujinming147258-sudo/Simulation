package com.liquidgeo.app.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Centered button text that avoids awkward single-character wraps and scales down cleanly if tight.
 */
@Composable
fun BalancedButtonText(
    text: String,
    color: Color,
    fontSize: TextUnit = 13.sp,
    minFontSize: TextUnit = 10.sp,
    fontWeight: FontWeight = FontWeight.SemiBold,
    modifier: Modifier = Modifier
) {
    var displayText by remember(text) { mutableStateOf(text) }
    var currentSize by remember(text, fontSize) { mutableStateOf(fontSize) }
    var maxLinesAllowed by remember(text) { mutableIntStateOf(2) }

    Text(
        text = displayText,
        color = color,
        fontSize = currentSize,
        lineHeight = (currentSize.value * 1.2f).sp,
        fontWeight = fontWeight,
        textAlign = TextAlign.Center,
        style = TextStyle(
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.Both
            )
        ),
        maxLines = maxLinesAllowed,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            if (result.lineCount > 1 && !displayText.contains('\n')) {
                val trimmed = displayText.trim()
                if (trimmed.length == 4 && !trimmed.contains(' ')) {
                    displayText = "${trimmed.substring(0, 2)}\n${trimmed.substring(2)}"
                } else if (trimmed.length == 6 && !trimmed.contains(' ')) {
                    displayText = "${trimmed.substring(0, 3)}\n${trimmed.substring(3)}"
                } else {
                    maxLinesAllowed = 1
                    if (currentSize.value > minFontSize.value) {
                        currentSize = (currentSize.value - 1f).coerceAtLeast(minFontSize.value).sp
                    }
                }
            } else if (result.didOverflowWidth && currentSize.value > minFontSize.value) {
                currentSize = (currentSize.value - 1f).coerceAtLeast(minFontSize.value).sp
            }
        },
        modifier = modifier
    )
}

@Composable
fun FitSingleLineText(
    text: String,
    color: Color,
    fontSize: TextUnit = 13.sp,
    minFontSize: TextUnit = 9.sp,
    fontWeight: FontWeight = FontWeight.SemiBold,
    textAlign: TextAlign = TextAlign.Center,
    modifier: Modifier = Modifier
) {
    var currentSize by remember(text, fontSize) { mutableStateOf(fontSize) }
    Text(
        text = text,
        color = color,
        fontSize = currentSize,
        fontWeight = fontWeight,
        textAlign = textAlign,
        style = TextStyle(
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.Both
            )
        ),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            if (result.didOverflowWidth && currentSize.value > minFontSize.value) {
                currentSize = (currentSize.value - 1f).coerceAtLeast(minFontSize.value).sp
            }
        },
        modifier = modifier
    )
}

/**
 * Calm, eye-friendly content card with subtle hairline border (no neon glow).
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    surfaceTint: Color = Color.Unspecified,
    interactive: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalGlassTheme.current
    val bgColor = if (surfaceTint.isSpecified) surfaceTint else theme.cardBg
    val shape = RoundedCornerShape(cornerRadius)
    val isInteractive = interactive || onClick != null
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleAnim by animateFloatAsState(
        targetValue = if (isInteractive && pressed) 0.985f else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "cardScale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scaleAnim
                scaleY = scaleAnim
            }
            .shadow(
                elevation = if (theme.isDark) 4.dp else 2.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.06f),
                spotColor = Color.Black.copy(alpha = 0.06f)
            )
            .clip(shape)
            .background(bgColor)
            .border(1.dp, theme.borderColor, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Floating translucent Liquid Glass panel for map HUD overlays.
 */
@Composable
fun LiquidGlassSurfaceCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalGlassTheme.current
    val settings = theme.settings
    val shape = RoundedCornerShape(cornerRadius)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur((8f * settings.blurIntensity + 2f).dp.toPx())
                    lens(
                        refractionHeight = (12f + 6f * settings.glassStrength).dp.toPx(),
                        refractionAmount = (14f + 6f * settings.glassStrength).dp.toPx(),
                        depthEffect = true,
                        chromaticAberration = settings.chromaticAberration
                    )
                },
                highlight = { Highlight.Default.copy(alpha = if (theme.isDark) 0.22f else 0.14f) },
                shadow = { Shadow(radius = 12.dp, color = Color.Black.copy(alpha = 0.08f)) },
                onDrawSurface = { drawRect(theme.chromeSurfaceColor) }
            )
            .border(0.8.dp, theme.borderColor.copy(alpha = 0.78f), shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Clean solid-tinted symmetrical button / tile with strictly centered contents.
 */
@Composable
fun CleanPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    accentColor: Color = LocalGlassTheme.current.accentColor,
    cornerRadius: Dp = 14.dp,
    minHeight: Dp = 42.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit
) {
    val theme = LocalGlassTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleAnim by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = 600f),
        label = "pillScale"
    )
    val bg = if (selected) accentColor else theme.subSurfaceBg
    val borderCol = if (selected) accentColor else theme.borderColor

    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.5f)
            .heightIn(min = minHeight)
            .graphicsLayer {
                scaleX = scaleAnim
                scaleY = scaleAnim
            }
            .clip(shape)
            .background(bg)
            .border(1.dp, borderCol, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun LiquidButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    enabled: Boolean = true,
    isInteractive: Boolean = true,
    tint: Color = Color.Unspecified,
    surfaceColor: Color = Color.Unspecified,
    height: Dp = 48.dp,
    horizontalPadding: Dp = 16.dp,
    content: @Composable RowScope.() -> Unit
) {
    val theme = LocalGlassTheme.current
    val settings = theme.settings
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) {
        InteractiveHighlight(animationScope = animationScope)
    }

    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.5f)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur((2f + 4f * settings.blurIntensity).dp.toPx())
                    lens(
                        refractionHeight = (8f + 6f * settings.glassStrength).dp.toPx(),
                        refractionAmount = (14f + 8f * settings.glassStrength).dp.toPx(),
                        depthEffect = true,
                        chromaticAberration = settings.chromaticAberration
                    )
                },
                highlight = {
                    Highlight.Default.copy(alpha = if (theme.isDark) 0.24f else 0.16f)
                },
                shadow = {
                    Shadow(
                        radius = 8.dp,
                        color = Color.Black.copy(alpha = if (theme.isDark) 0.22f else 0.06f)
                    )
                },
                layerBlock = if (isInteractive && enabled) {
                    {
                        val width = size.width.coerceAtLeast(1f)
                        val heightPx = size.height.coerceAtLeast(1f)
                        val progress = interactiveHighlight.pressProgress
                        val scale = lerp(1f, 1f + 4f.dp.toPx() / heightPx, progress)

                        val maxShift = 4.dp.toPx()
                        val offset = interactiveHighlight.offset
                        translationX = maxShift * tanh(offset.x / 50f)
                        translationY = maxShift * tanh(offset.y / 50f)

                        val maxDragScale = 5f.dp.toPx() / heightPx
                        val offsetAngle = atan2(offset.y, offset.x)
                        scaleX = scale + maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension.coerceAtLeast(1f)) *
                            (width / heightPx).fastCoerceAtMost(1f)
                        scaleY = scale + maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension.coerceAtLeast(1f)) *
                            (heightPx / width).fastCoerceAtMost(1f)
                    }
                } else null,
                onDrawSurface = {
                    if (tint.isSpecified) {
                        drawRect(tint, blendMode = BlendMode.Hue)
                        drawRect(tint.copy(alpha = 0.88f))
                    } else if (surfaceColor.isSpecified) {
                        drawRect(surfaceColor)
                    } else {
                        drawRect(theme.subSurfaceBg.copy(alpha = 0.92f))
                    }
                }
            )
            .border(
                width = 1.dp,
                color = if (tint.isSpecified) Color.Transparent else theme.borderColor,
                shape = CircleShape
            )
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .then(
                if (isInteractive && enabled) {
                    Modifier
                        .then(interactiveHighlight.modifier)
                        .then(interactiveHighlight.gestureModifier)
                } else Modifier
            )
            .height(height)
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun LiquidGlassPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    accentColor: Color = LocalGlassTheme.current.accentColor,
    minHeight: Dp = 38.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    interactiveDrag: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val theme = LocalGlassTheme.current
    val settings = theme.settings
    val animationScope = rememberCoroutineScope()
    val highlight = remember(animationScope) { InteractiveHighlight(animationScope) }

    Row(
        modifier = modifier
            .heightIn(min = minHeight)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur((2f + 4f * settings.blurIntensity).dp.toPx())
                    lens(
                        refractionHeight = (7f + 5f * settings.glassStrength).dp.toPx(),
                        refractionAmount = (12f + 6f * settings.glassStrength).dp.toPx(),
                        depthEffect = true,
                        chromaticAberration = settings.chromaticAberration
                    )
                },
                highlight = {
                    Highlight.Default.copy(alpha = if (theme.isDark) 0.22f else 0.14f)
                },
                layerBlock = if (interactiveDrag) {
                    {
                        val width = size.width.coerceAtLeast(1f)
                        val heightPx = size.height.coerceAtLeast(1f)
                        val progress = highlight.pressProgress
                        val scale = lerp(1f, 1f + 3f.dp.toPx() / heightPx, progress)
                        val maxShift = 2.5f.dp.toPx()
                        val offset = highlight.offset
                        translationX = maxShift * tanh(offset.x / 55f)
                        translationY = maxShift * tanh(offset.y / 55f)

                        val maxDragScale = 3.5f.dp.toPx() / heightPx
                        val angle = atan2(offset.y, offset.x)
                        scaleX = scale + maxDragScale * abs(cos(angle) * offset.x / size.maxDimension.coerceAtLeast(1f)) *
                            (width / heightPx).fastCoerceAtMost(1f)
                        scaleY = scale + maxDragScale * abs(sin(angle) * offset.y / size.maxDimension.coerceAtLeast(1f)) *
                            (heightPx / width).fastCoerceAtMost(1f)
                    }
                } else null,
                onDrawSurface = {
                    if (selected) {
                        drawRect(accentColor.copy(alpha = 0.90f))
                    } else {
                        drawRect(theme.subSurfaceBg.copy(alpha = 0.90f))
                    }
                }
            )
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else theme.borderColor,
                shape = CircleShape
            )
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .then(if (interactiveDrag) highlight.modifier else Modifier)
            .then(if (interactiveDrag) highlight.gestureModifier else Modifier)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun LiquidSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val theme = LocalGlassTheme.current
    val settings = theme.settings
    val accentColor = theme.accentColor
    val count = items.size
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onSelect)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(Capsule())
            .border(1.dp, theme.borderColor, CircleShape),
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val innerPadPx = with(density) { 4.dp.toPx() }
        val slotWidthPx = ((constraints.maxWidth.toFloat() - innerPadPx * 2f) / count).coerceAtLeast(1f)
        val slotWidthDp = with(density) { slotWidthPx.toDp() }
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        var currentIdx by remember { mutableIntStateOf(selectedIndex.coerceIn(0, count - 1)) }

        val dampedDrag = remember(animationScope, count) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = currentIdx.toFloat(),
                valueRange = 0f..(count - 1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 1.06f,
                onDragStarted = {},
                onDragStopped = {
                    val target = targetValue.fastRoundToInt().fastCoerceIn(0, count - 1)
                    currentIdx = target
                    updateValue(target.toFloat())
                    currentOnSelect(target)
                },
                onDrag = { _, dragAmount ->
                    val next = (value + dragAmount.x / slotWidthPx * if (isLtr) 1f else -1f)
                        .fastCoerceIn(0f, (count - 1).toFloat())
                    snapValue(next)
                }
            )
        }

        LaunchedEffect(dampedDrag) {
            snapshotFlow { currentSelectedIndex }.collectLatest { idx ->
                val clamped = idx.coerceIn(0, count - 1)
                if (currentIdx != clamped) {
                    currentIdx = clamped
                    dampedDrag.animateToValue(clamped.toFloat())
                }
            }
        }

        Row(
            Modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        blur((4f + 4f * settings.blurIntensity).dp.toPx())
                        lens(
                            refractionHeight = (8f + 5f * settings.glassStrength).dp.toPx(),
                            refractionAmount = (12f + 6f * settings.glassStrength).dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = settings.chromaticAberration
                        )
                    },
                    highlight = { Highlight.Default.copy(alpha = if (theme.isDark) 0.20f else 0.12f) },
                    onDrawSurface = { drawRect(theme.subSurfaceBg.copy(alpha = 0.88f)) }
                )
                .fillMaxWidth()
                .height(46.dp)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { idx, label ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(Capsule())
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = {
                                currentIdx = idx
                                dampedDrag.animateToValue(idx.toFloat())
                                currentOnSelect(idx)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    BalancedButtonText(
                        text = label,
                        color = theme.primaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        val activeLabelsBackdrop = rememberLayerBackdrop()
        Row(
            Modifier
                .clearAndSetSemantics {}
                .alpha(0f)
                .layerBackdrop(activeLabelsBackdrop)
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        blur(4.dp.toPx())
                    },
                    onDrawSurface = { drawRect(theme.subSurfaceBg.copy(alpha = 0.88f)) }
                )
                .fillMaxWidth()
                .height(46.dp)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { label ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    BalancedButtonText(
                        text = label,
                        color = accentColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Box(
            Modifier
                .graphicsLayer {
                    val pos = if (isLtr) dampedDrag.value else (count - 1 - dampedDrag.value)
                    translationX = innerPadPx + pos * slotWidthPx
                }
                .then(dampedDrag.modifier)
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, activeLabelsBackdrop),
                    shape = { Capsule() },
                    effects = {
                        val progress = dampedDrag.pressProgress
                        lens(
                            10.dp.toPx() * (0.35f + 0.65f * progress),
                            14.dp.toPx() * (0.35f + 0.65f * progress),
                            chromaticAberration = settings.chromaticAberration
                        )
                    },
                    highlight = {
                        val progress = dampedDrag.pressProgress
                        Highlight.Default.copy(alpha = 0.18f + 0.20f * progress)
                    },
                    shadow = {
                        Shadow(radius = 6.dp, color = Color.Black.copy(alpha = 0.08f))
                    },
                    innerShadow = {
                        val progress = dampedDrag.pressProgress
                        InnerShadow(radius = 4.dp + 4.dp * progress, alpha = 0.10f + 0.12f * progress)
                    },
                    layerBlock = {
                        val v = dampedDrag.velocity.fastCoerceIn(-1f, 1f)
                        val stretch = abs(v) * 0.14f
                        scaleX = dampedDrag.scaleX * (1f + stretch)
                        scaleY = dampedDrag.scaleY * (1f - stretch * 0.45f)
                    },
                    onDrawSurface = {
                        val progress = dampedDrag.pressProgress
                        drawRect(accentColor.copy(alpha = 0.15f - 0.05f * progress))
                    }
                )
                .border(
                    width = 1.dp,
                    color = accentColor.copy(alpha = 0.40f),
                    shape = CircleShape
                )
                .width(slotWidthDp)
                .height(38.dp)
        )
    }
}

@Composable
fun LiquidSlider(
    value: () -> Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    visibilityThreshold: Float = 0.005f,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    modifier: Modifier = Modifier
) {
    val theme = LocalGlassTheme.current
    val accentColor = theme.accentColor
    val trackColor = if (theme.isDark) {
        Color(0xFF787880).copy(0.38f)
    } else {
        Color(0xFF787878).copy(0.22f)
    }
    val trackBackdrop = rememberLayerBackdrop()
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(36.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val trackWidth = constraints.maxWidth.coerceAtLeast(1)
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()

        var isDragging by remember { mutableStateOf(false) }

        val dampedDragAnimation = remember(animationScope, valueRange.start, valueRange.endInclusive) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = currentValue().coerceIn(valueRange),
                valueRange = valueRange,
                visibilityThreshold = visibilityThreshold,
                initialScale = 1f,
                pressedScale = 1.38f,
                onDragStarted = {},
                onDragStopped = {
                    currentOnValueChange(this.value.coerceIn(this.valueRange.start, this.valueRange.endInclusive))
                },
                onDrag = { _, _ -> }
            )
        }

        LaunchedEffect(dampedDragAnimation) {
            snapshotFlow { currentValue().coerceIn(valueRange) }.collectLatest { v ->
                if (!isDragging && abs(dampedDragAnimation.value - v) > visibilityThreshold) {
                    dampedDragAnimation.updateValue(v)
                }
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .pointerInput(animationScope, trackWidth, valueRange) {
                    detectTapGestures { pos ->
                        val frac = (pos.x / trackWidth.toFloat()).coerceIn(0f, 1f)
                        val span = valueRange.endInclusive - valueRange.start
                        val target = (if (isLtr) valueRange.start + span * frac else valueRange.endInclusive - span * frac)
                            .coerceIn(valueRange)
                        dampedDragAnimation.animateToValue(target)
                        currentOnValueChange(target)
                    }
                }
                .pointerInput(animationScope, trackWidth, valueRange) {
                    detectHorizontalDragGestures(
                        onDragStart = { startOffset ->
                            isDragging = true
                            val frac = (startOffset.x / trackWidth.toFloat()).coerceIn(0f, 1f)
                            val span = valueRange.endInclusive - valueRange.start
                            val target = (if (isLtr) valueRange.start + span * frac else valueRange.endInclusive - span * frac)
                                .coerceIn(valueRange)
                            dampedDragAnimation.press()
                            dampedDragAnimation.snapValue(target)
                            currentOnValueChange(target)
                        },
                        onDragEnd = {
                            isDragging = false
                            dampedDragAnimation.release()
                            currentOnValueChange(dampedDragAnimation.value.coerceIn(valueRange))
                        },
                        onDragCancel = {
                            isDragging = false
                            dampedDragAnimation.release()
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        dampedDragAnimation.recordFingerVelocity(dragAmount)
                        val span = valueRange.endInclusive - valueRange.start
                        val delta = span * (dragAmount / trackWidth.toFloat())
                        val next = (if (isLtr) dampedDragAnimation.value + delta
                        else dampedDragAnimation.value - delta).coerceIn(valueRange)
                        dampedDragAnimation.snapValue(next)
                        currentOnValueChange(next)
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(Modifier.layerBackdrop(trackBackdrop)) {
                Box(
                    Modifier
                        .clip(Capsule())
                        .background(trackColor)
                        .height(6.dp)
                        .fillMaxWidth()
                )
                Box(
                    Modifier
                        .clip(Capsule())
                        .background(accentColor)
                        .height(6.dp)
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val width = (constraints.maxWidth * dampedDragAnimation.progress)
                                .fastRoundToInt()
                                .coerceIn(0, constraints.maxWidth)
                            layout(width, placeable.height) { placeable.place(0, 0) }
                        }
                )
            }
        }

        Box(
            Modifier
                .graphicsLayer {
                    val thumbW = size.width
                    val maxX = (trackWidth - thumbW).coerceAtLeast(0f)
                    val xPos = (trackWidth * dampedDragAnimation.progress - thumbW / 2f).fastCoerceIn(0f, maxX)
                    translationX = if (isLtr) xPos else maxX - xPos
                }
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(
                        backdrop,
                        rememberBackdrop(trackBackdrop) { drawBackdrop ->
                            val progress = dampedDragAnimation.pressProgress
                            val sx = lerp(2f / 3f, 1f, progress)
                            val sy = lerp(0f, 1f, progress)
                            scale(sx, sy) { drawBackdrop() }
                        }
                    ),
                    shape = { Capsule() },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        blur(6.dp.toPx() * (1f - progress))
                        lens(
                            10.dp.toPx() * progress,
                            14.dp.toPx() * progress,
                            chromaticAberration = true
                        )
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Ambient.copy(
                            width = Highlight.Ambient.width / 1.5f,
                            blurRadius = Highlight.Ambient.blurRadius / 1.5f,
                            alpha = progress * 0.65f
                        )
                    },
                    shadow = {
                        Shadow(radius = 4.dp, color = Color.Black.copy(alpha = 0.12f))
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(radius = 4.dp * progress, alpha = progress * 0.55f)
                    },
                    layerBlock = {
                        val v = dampedDragAnimation.velocity.fastCoerceIn(-1f, 1f)
                        val stretch = abs(v) * 0.16f
                        scaleX = dampedDragAnimation.scaleX * (1f + stretch)
                        scaleY = dampedDragAnimation.scaleY * (1f - stretch * 0.45f)
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        drawRect(Color.White.copy(alpha = 1f - progress * 0.85f))
                    }
                )
                .size(40.dp, 24.dp)
        )
    }
}

@Composable
fun LiquidToggle(
    selected: () -> Boolean,
    onSelect: (Boolean) -> Unit,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    modifier: Modifier = Modifier
) {
    val theme = LocalGlassTheme.current
    val accentColor = theme.accentColor
    val trackColor = if (theme.isDark) {
        Color(0xFF787880).copy(0.36f)
    } else {
        Color(0xFF787878).copy(0.24f)
    }

    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val dragWidth = with(density) { 20.dp.toPx() }
    val animationScope = rememberCoroutineScope()
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)

    var didDrag by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var fraction by remember { mutableFloatStateOf(if (selected()) 1f else 0f) }

    val dampedDragAnimation = remember(animationScope) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = fraction,
            valueRange = 0f..1f,
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 1.45f,
            onDragStarted = { didDrag = false },
            onDragStopped = {},
            onDrag = { _, _ -> }
        )
    }

    LaunchedEffect(dampedDragAnimation) {
        snapshotFlow { currentSelected() }.collectLatest { isSelected ->
            if (isDragging) return@collectLatest
            val target = if (isSelected) 1f else 0f
            if (abs(target - fraction) > 0.01f) {
                fraction = target
                dampedDragAnimation.animateToValue(target)
            }
        }
    }

    val trackBackdrop = rememberLayerBackdrop()

    Box(
        modifier
            .semantics { role = Role.Switch }
            .pointerInput(animationScope) {
                detectTapGestures {
                    val next = !currentSelected()
                    currentOnSelect(next)
                    val actual = if (currentSelected()) 1f else 0f
                    fraction = actual
                    dampedDragAnimation.animateToValue(actual)
                }
            }
            .pointerInput(animationScope) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        didDrag = false
                        isDragging = true
                        fraction = dampedDragAnimation.value
                        dampedDragAnimation.press()
                    },
                    onDragEnd = {
                        val next = if (didDrag) dampedDragAnimation.value >= 0.5f else !currentSelected()
                        isDragging = false
                        currentOnSelect(next)
                        val actual = if (currentSelected()) 1f else 0f
                        fraction = actual
                        dampedDragAnimation.animateToValue(actual)
                        dampedDragAnimation.release()
                        didDrag = false
                    },
                    onDragCancel = {
                        isDragging = false
                        val fallback = if (currentSelected()) 1f else 0f
                        fraction = fallback
                        dampedDragAnimation.animateToValue(fallback)
                        dampedDragAnimation.release()
                        didDrag = false
                    }
                ) { change, dragAmount ->
                    change.consume()
                    didDrag = true
                    val delta = dragAmount / dragWidth
                    fraction = if (isLtr) (fraction + delta).fastCoerceIn(0f, 1f)
                    else (fraction - delta).fastCoerceIn(0f, 1f)
                    dampedDragAnimation.snapValue(fraction)
                    dampedDragAnimation.recordFingerVelocity(dragAmount)
                }
            }
            .size(64.dp, 32.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .layerBackdrop(trackBackdrop)
                .clip(Capsule())
                .drawBehind {
                    drawRect(lerp(trackColor, accentColor, dampedDragAnimation.value))
                }
                .size(64.dp, 28.dp)
        )

        Box(
            Modifier
                .graphicsLayer {
                    val f = dampedDragAnimation.value
                    val padding = 2.dp.toPx()
                    translationX = if (isLtr) lerp(padding, padding + dragWidth, f)
                    else lerp(-padding, -(padding + dragWidth), f)
                }
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(
                        backdrop,
                        rememberBackdrop(trackBackdrop) { drawBackdrop ->
                            val progress = dampedDragAnimation.pressProgress
                            val sx = lerp(2f / 3f, 0.75f, progress)
                            val sy = lerp(0f, 0.75f, progress)
                            scale(sx, sy) { drawBackdrop() }
                        }
                    ),
                    shape = { Capsule() },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        blur(8.dp.toPx() * (1f - progress))
                        lens(
                            5.dp.toPx() * progress,
                            10.dp.toPx() * progress,
                            chromaticAberration = true
                        )
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Ambient.copy(
                            width = Highlight.Ambient.width / 1.5f,
                            blurRadius = Highlight.Ambient.blurRadius / 1.5f,
                            alpha = progress * 0.65f
                        )
                    },
                    shadow = {
                        Shadow(radius = 4.dp, color = Color.Black.copy(alpha = 0.10f))
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(radius = 4.dp * progress, alpha = progress * 0.55f)
                    },
                    layerBlock = {
                        val v = dampedDragAnimation.velocity.fastCoerceIn(-1f, 1f)
                        val stretch = abs(v) * 0.14f
                        scaleX = dampedDragAnimation.scaleX * (1f + stretch)
                        scaleY = dampedDragAnimation.scaleY * (1f - stretch * 0.45f)
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        drawRect(Color.White.copy(alpha = 1f - progress))
                    }
                )
                .size(40.dp, 24.dp)
        )
    }
}

data class DockTabItem(
    val title: String,
    val icon: ImageVector
)

private val LocalDockTabScale = staticCompositionLocalOf { { 1f } }

@Composable
fun AppleDockBar(
    tabs: List<DockTabItem>,
    selectedTabIndex: () -> Int,
    onTabSelected: (Int) -> Unit,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    modifier: Modifier = Modifier
) {
    val theme = LocalGlassTheme.current
    val settings = theme.settings
    val accentColor = theme.accentColor
    val containerColor = theme.chromeSurfaceColor
    val contentColor = theme.primaryText
    val tabsCount = tabs.size
    val tabsBackdrop = rememberLayerBackdrop()

    val currentSelectedTabIndex by rememberUpdatedState(selectedTabIndex)
    val currentOnTabSelected by rememberUpdatedState(onTabSelected)

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val innerPadDp = 5.dp
        val innerPadPx = with(density) { innerPadDp.toPx() }
        val tabWidthPx = ((constraints.maxWidth.toFloat() - innerPadPx * 2f) / tabsCount).coerceAtLeast(1f)
        val tabWidthDp = with(density) { tabWidthPx.toDp() }

        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density) {
            derivedStateOf {
                val maxW = constraints.maxWidth.coerceAtLeast(1)
                val fraction = (offsetAnimation.value / maxW).fastCoerceIn(-1f, 1f)
                with(density) { 4.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction)) }
            }
        }

        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        var currentIndex by remember { mutableIntStateOf(currentSelectedTabIndex()) }

        val dampedDragAnimation = remember(animationScope, tabsCount) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = currentSelectedTabIndex().toFloat(),
                valueRange = 0f..(tabsCount - 1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 74f / 54f,
                onDragStarted = {},
                onDragStopped = {
                    val targetIndex = value.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    animationScope.launch {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                },
                onDrag = { _, dragAmount ->
                    snapValue(
                        (value + dragAmount.x / tabWidthPx * if (isLtr) 1f else -1f)
                            .fastCoerceIn(0f, (tabsCount - 1).toFloat())
                    )
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                    }
                }
            )
        }

        LaunchedEffect(Unit) {
            snapshotFlow { currentSelectedTabIndex() }.collectLatest { index ->
                currentIndex = index
            }
        }
        LaunchedEffect(dampedDragAnimation) {
            snapshotFlow { currentIndex }
                .drop(1)
                .collectLatest { index ->
                    dampedDragAnimation.animateToValue(index.toFloat())
                    currentOnTabSelected(index)
                }
        }

        val interactiveHighlight = remember(animationScope) {
            InteractiveHighlight(
                animationScope = animationScope,
                position = { size, _ ->
                    Offset(
                        if (isLtr) innerPadPx + (dampedDragAnimation.value + 0.5f) * tabWidthPx + panelOffset
                        else size.width - innerPadPx - (dampedDragAnimation.value + 0.5f) * tabWidthPx + panelOffset,
                        size.height / 2f
                    )
                }
            )
        }

        val renderTabRow: @Composable RowScope.(tint: Color?) -> Unit = { tint ->
            tabs.forEachIndexed { index, item ->
                val scale = LocalDockTabScale.current
                val isSelected = currentIndex == index
                val itemColor = tint ?: if (isSelected) accentColor else contentColor.copy(alpha = 0.72f)
                Column(
                    Modifier
                        .clip(Capsule())
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            role = Role.Tab,
                            onClick = { currentIndex = index }
                        )
                        .fillMaxHeight()
                        .weight(1f)
                        .graphicsLayer {
                            val s = scale()
                            scaleX = s
                            scaleY = s
                        },
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = itemColor,
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = item.title,
                        color = itemColor,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            Modifier
                .graphicsLayer { translationX = panelOffset }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        blur((8f * settings.blurIntensity + 2f).dp.toPx())
                        lens(
                            refractionHeight = (16f + 8f * settings.glassStrength).dp.toPx(),
                            refractionAmount = (16f + 8f * settings.glassStrength).dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = settings.chromaticAberration
                        )
                    },
                    highlight = { Highlight.Default.copy(alpha = if (theme.isDark) 0.24f else 0.16f) },
                    shadow = { Shadow(radius = 14.dp, color = Color.Black.copy(alpha = 0.10f)) },
                    layerBlock = {
                        val progress = dampedDragAnimation.pressProgress
                        val scale = lerp(1f, 1f + 16.dp.toPx() / size.width.coerceAtLeast(1f), progress)
                        scaleX = scale
                        scaleY = scale
                    },
                    onDrawSurface = { drawRect(containerColor) }
                )
                .border(0.8.dp, theme.borderColor.copy(alpha = 0.75f), CircleShape)
                .then(interactiveHighlight.modifier)
                .height(64.dp)
                .fillMaxWidth()
                .padding(innerPadDp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            renderTabRow(null)
        }

        CompositionLocalProvider(
            LocalDockTabScale provides { lerp(1f, 1.18f, dampedDragAnimation.pressProgress) }
        ) {
            Row(
                Modifier
                    .clearAndSetSemantics {}
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .graphicsLayer { translationX = panelOffset }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            val progress = dampedDragAnimation.pressProgress
                            vibrancy()
                            blur(8.dp.toPx())
                            lens(24.dp.toPx() * progress, 24.dp.toPx() * progress)
                        },
                        highlight = {
                            val progress = dampedDragAnimation.pressProgress
                            Highlight.Default.copy(alpha = progress * 0.30f)
                        },
                        onDrawSurface = { drawRect(containerColor) }
                    )
                    .then(interactiveHighlight.modifier)
                    .height(54.dp)
                    .fillMaxWidth()
                    .padding(horizontal = innerPadDp)
                    .graphicsLayer(colorFilter = ColorFilter.tint(accentColor)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                renderTabRow(accentColor)
            }
        }

        Box(
            Modifier
                .graphicsLayer {
                    val pos = if (isLtr) dampedDragAnimation.value else (tabsCount - 1 - dampedDragAnimation.value)
                    translationX = innerPadPx + pos * tabWidthPx + panelOffset
                }
                .then(interactiveHighlight.gestureModifier)
                .then(dampedDragAnimation.modifier)
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                    shape = { Capsule() },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        lens(
                            10.dp.toPx() * progress,
                            14.dp.toPx() * progress,
                            chromaticAberration = settings.chromaticAberration
                        )
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Default.copy(alpha = progress * 0.36f)
                    },
                    shadow = {
                        val progress = dampedDragAnimation.pressProgress
                        Shadow(alpha = progress * 0.5f)
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(radius = 8.dp * progress, alpha = progress * 0.45f)
                    },
                    layerBlock = {
                        val v = dampedDragAnimation.velocity.fastCoerceIn(-1f, 1f)
                        val stretch = abs(v) * 0.16f
                        scaleX = dampedDragAnimation.scaleX * (1f + stretch)
                        scaleY = dampedDragAnimation.scaleY * (1f - stretch * 0.45f)
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        drawRect(
                            if (!theme.isDark) accentColor.copy(alpha = 0.12f)
                            else Color.White.copy(alpha = 0.14f),
                            alpha = 1f - progress
                        )
                        drawRect(Color.Black.copy(alpha = 0.03f * progress))
                    }
                )
                .width(tabWidthDp)
                .height(54.dp)
        )
    }
}

@Composable
fun AppleSideDockRail(
    tabs: List<DockTabItem>,
    selectedTabIndex: () -> Int,
    onTabSelected: (Int) -> Unit,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    modifier: Modifier = Modifier
) {
    val theme = LocalGlassTheme.current
    val settings = theme.settings
    val accentColor = theme.accentColor
    val containerColor = theme.chromeSurfaceColor
    val contentColor = theme.primaryText
    val tabsCount = tabs.size.coerceAtLeast(1)
    val tabsBackdrop = rememberLayerBackdrop()

    val currentSelectedTabIndex by rememberUpdatedState(selectedTabIndex)
    val currentOnTabSelected by rememberUpdatedState(onTabSelected)

    BoxWithConstraints(
        modifier = modifier.width(74.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        val density = LocalDensity.current
        val innerPadDp = 5.dp
        val innerPadPx = with(density) { innerPadDp.toPx() }
        val tabHeightDp = ((maxHeight - innerPadDp * 2f) / tabsCount).coerceIn(42.dp, 58.dp)
        val tabHeightPx = with(density) { tabHeightDp.toPx() }.coerceAtLeast(1f)
        val totalHeightDp = tabHeightDp * tabsCount + innerPadDp * 2f
        val railShape = RoundedCornerShape(37.dp)

        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density, totalHeightDp) {
            derivedStateOf {
                val maxH = with(density) { totalHeightDp.toPx() }.coerceAtLeast(1f)
                val fraction = (offsetAnimation.value / maxH).fastCoerceIn(-1f, 1f)
                with(density) { 4.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction)) }
            }
        }

        val animationScope = rememberCoroutineScope()
        var currentIndex by remember { mutableIntStateOf(currentSelectedTabIndex()) }

        val dampedDragAnimation = remember(animationScope, tabsCount, tabHeightPx) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = currentSelectedTabIndex().toFloat(),
                valueRange = 0f..(tabsCount - 1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 74f / 54f,
                onDragStarted = {},
                onDragStopped = {
                    val targetIndex = value.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    animationScope.launch {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                },
                onDrag = { _, dragAmount ->
                    snapValue(
                        (value + dragAmount.y / tabHeightPx)
                            .fastCoerceIn(0f, (tabsCount - 1).toFloat())
                    )
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount.y)
                    }
                },
                verticalAxis = true
            )
        }

        LaunchedEffect(Unit) {
            snapshotFlow { currentSelectedTabIndex() }.collectLatest { index ->
                currentIndex = index
            }
        }
        LaunchedEffect(dampedDragAnimation) {
            snapshotFlow { currentIndex }
                .drop(1)
                .collectLatest { index ->
                    dampedDragAnimation.animateToValue(index.toFloat())
                    currentOnTabSelected(index)
                }
        }

        val interactiveHighlight = remember(animationScope, tabHeightPx) {
            InteractiveHighlight(
                animationScope = animationScope,
                position = { size, _ ->
                    Offset(
                        size.width / 2f,
                        innerPadPx + (dampedDragAnimation.value + 0.5f) * tabHeightPx + panelOffset
                    )
                }
            )
        }

        val renderTabColumn: @Composable ColumnScope.(tint: Color?) -> Unit = { tint ->
            tabs.forEachIndexed { index, item ->
                val scale = LocalDockTabScale.current
                val isSelected = currentIndex == index
                val itemColor = tint ?: if (isSelected) accentColor else contentColor.copy(alpha = 0.72f)
                Column(
                    Modifier
                        .clip(RoundedCornerShape(32.dp))
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            role = Role.Tab,
                            onClick = { currentIndex = index }
                        )
                        .fillMaxWidth()
                        .height(tabHeightDp)
                        .graphicsLayer {
                            val s = scale()
                            scaleX = s
                            scaleY = s
                        },
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = itemColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = item.title,
                        color = itemColor,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Column(
            Modifier
                .graphicsLayer { translationY = panelOffset }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { railShape },
                    effects = {
                        vibrancy()
                        blur((8f * settings.blurIntensity + 2f).dp.toPx())
                        lens(
                            refractionHeight = (16f + 8f * settings.glassStrength).dp.toPx(),
                            refractionAmount = (16f + 8f * settings.glassStrength).dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = settings.chromaticAberration
                        )
                    },
                    highlight = { Highlight.Default.copy(alpha = if (theme.isDark) 0.24f else 0.16f) },
                    shadow = { Shadow(radius = 14.dp, color = Color.Black.copy(alpha = 0.10f)) },
                    layerBlock = {
                        val progress = dampedDragAnimation.pressProgress
                        val scale = lerp(1f, 1f + 16.dp.toPx() / size.height.coerceAtLeast(1f), progress)
                        scaleX = scale
                        scaleY = scale
                    },
                    onDrawSurface = { drawRect(containerColor) }
                )
                .border(0.8.dp, theme.borderColor.copy(alpha = 0.75f), railShape)
                .then(interactiveHighlight.modifier)
                .width(74.dp)
                .height(totalHeightDp)
                .padding(innerPadDp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            renderTabColumn(null)
        }

        CompositionLocalProvider(
            LocalDockTabScale provides { lerp(1f, 1.18f, dampedDragAnimation.pressProgress) }
        ) {
            Column(
                Modifier
                    .clearAndSetSemantics {}
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .graphicsLayer { translationY = panelOffset }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { railShape },
                        effects = {
                            val progress = dampedDragAnimation.pressProgress
                            vibrancy()
                            blur(8.dp.toPx())
                            lens(24.dp.toPx() * progress, 24.dp.toPx() * progress)
                        },
                        highlight = {
                            val progress = dampedDragAnimation.pressProgress
                            Highlight.Default.copy(alpha = progress * 0.30f)
                        },
                        onDrawSurface = { drawRect(containerColor) }
                    )
                    .then(interactiveHighlight.modifier)
                    .width(64.dp)
                    .height(totalHeightDp)
                    .padding(vertical = innerPadDp)
                    .graphicsLayer(colorFilter = ColorFilter.tint(accentColor)),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                renderTabColumn(accentColor)
            }
        }

        Box(
            Modifier
                .graphicsLayer {
                    translationY = innerPadPx + dampedDragAnimation.value * tabHeightPx + panelOffset
                }
                .then(interactiveHighlight.gestureModifier)
                .then(dampedDragAnimation.modifier)
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                    shape = { RoundedCornerShape(32.dp) },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        lens(
                            10.dp.toPx() * progress,
                            14.dp.toPx() * progress,
                            chromaticAberration = settings.chromaticAberration
                        )
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Default.copy(alpha = progress * 0.36f)
                    },
                    shadow = {
                        val progress = dampedDragAnimation.pressProgress
                        Shadow(alpha = progress * 0.5f)
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(radius = 8.dp * progress, alpha = progress * 0.45f)
                    },
                    layerBlock = {
                        val v = dampedDragAnimation.velocity.fastCoerceIn(-1f, 1f)
                        val stretch = abs(v) * 0.16f
                        scaleY = dampedDragAnimation.scaleY * (1f + stretch)
                        scaleX = dampedDragAnimation.scaleX * (1f - stretch * 0.45f)
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        drawRect(
                            if (!theme.isDark) accentColor.copy(alpha = 0.12f)
                            else Color.White.copy(alpha = 0.14f),
                            alpha = 1f - progress
                        )
                        drawRect(Color.Black.copy(alpha = 0.03f * progress))
                    }
                )
                .width(64.dp)
                .height(tabHeightDp)
        )
    }
}

/**
 * Symmetrical Floating Liquid Glass Top Bar matching AppleDockBar's 64.dp capsule geometry.
 * Left and right pills share identical dimensions (92.dp x 40.dp) for strict symmetry.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SymmetricTopBar(
    title: String,
    isRunning: Boolean,
    statusLabel: String,
    coordLabel: String,
    onToggleSimulationClick: () -> Unit,
    onCoordCycleClick: () -> Unit,
    onTitleLongPress: () -> Unit = {},
    backdrop: Backdrop = LocalGlassBackdrop.current,
    modifier: Modifier = Modifier
) {
    val theme = LocalGlassTheme.current
    val settings = theme.settings

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur((8f * settings.blurIntensity + 2f).dp.toPx())
                    lens(
                        refractionHeight = (16f + 8f * settings.glassStrength).dp.toPx(),
                        refractionAmount = (16f + 8f * settings.glassStrength).dp.toPx(),
                        depthEffect = true,
                        chromaticAberration = settings.chromaticAberration
                    )
                },
                highlight = { Highlight.Default.copy(alpha = if (theme.isDark) 0.24f else 0.16f) },
                shadow = { Shadow(radius = 14.dp, color = Color.Black.copy(alpha = 0.09f)) },
                onDrawSurface = { drawRect(theme.chromeSurfaceColor) }
            )
            .border(0.8.dp, theme.borderColor.copy(alpha = 0.75f), CircleShape)
            .height(64.dp)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassPill(
            onClick = onToggleSimulationClick,
            selected = isRunning,
            accentColor = if (isRunning) Color(0xFF10B981) else theme.accentColor,
            backdrop = backdrop,
            minHeight = 40.dp,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(92.dp)
                .height(40.dp)
        ) {
            FitSingleLineText(
                text = statusLabel,
                color = if (isRunning) Color.White else theme.primaryText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }

        Text(
            text = title,
            color = theme.primaryText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 100.dp)
                .combinedClickable(
                    interactionSource = null,
                    indication = null,
                    onClick = {},
                    onLongClick = onTitleLongPress
                )
        )

        LiquidGlassPill(
            onClick = onCoordCycleClick,
            backdrop = backdrop,
            minHeight = 40.dp,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(92.dp)
                .height(40.dp)
        ) {
            FitSingleLineText(
                text = coordLabel,
                color = theme.accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}
