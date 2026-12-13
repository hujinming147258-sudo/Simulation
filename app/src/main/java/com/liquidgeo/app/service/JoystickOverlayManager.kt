package com.liquidgeo.app.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import com.liquidgeo.app.data.model.SimulationMode
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Floating frosted-glass 360-degree joystick overlay allowing real-time roaming control
 * while inspecting maps or location-dependent apps.
 */
class JoystickOverlayManager(private val context: Context) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: JoystickCanvasView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    fun canDrawOverlay(): Boolean = Settings.canDrawOverlays(context)

    fun show() {
        if (!canDrawOverlay() || overlayView != null) return
        val density = context.resources.displayMetrics.density
        val view = JoystickCanvasView(context)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            (172 * density).toInt(),
            (218 * density).toInt(),
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (24 * density).toInt()
            y = (220 * density).toInt()
        }

        view.onMoveWindow = { dx, dy ->
            layoutParams?.let { lp ->
                lp.x += dx.toInt()
                lp.y += dy.toInt()
                runCatching { windowManager.updateViewLayout(view, lp) }
            }
        }
        view.onToggleCollapse = { collapsed ->
            layoutParams?.let { lp ->
                val d = context.resources.displayMetrics.density
                lp.width = ((if (collapsed) 58 else 172) * d).toInt()
                lp.height = ((if (collapsed) 58 else 218) * d).toInt()
                runCatching { windowManager.updateViewLayout(view, lp) }
            }
        }

        overlayView = view
        layoutParams = params
        runCatching { windowManager.addView(view, params) }
        SimulationStateHub.setJoystickOverlayVisible(true)
    }

    fun hide() {
        overlayView?.let { v ->
            runCatching { windowManager.removeView(v) }
        }
        overlayView = null
        layoutParams = null
        SimulationStateHub.setJoystickVector(0f, 0f)
        SimulationStateHub.setJoystickOverlayVisible(false)
    }

    fun isShowing(): Boolean = overlayView != null

    private class JoystickCanvasView(context: Context) : View(context) {
        var onMoveWindow: ((Float, Float) -> Unit)? = null
        var onToggleCollapse: ((Boolean) -> Unit)? = null

        private val density = resources.displayMetrics.density
        private var collapsed = false

        private val speedPresets = floatArrayOf(1.4f, 2.8f, 5.5f, 13.9f, 30.0f)
        private val speedLabels = arrayOf("步行", "慢跑", "骑行", "驾车", "高速")
        private var speedIdx = 0

        private var thumbNormX = 0f
        private var thumbNormY = 0f
        private var activeMode = Mode.NONE
        private var lastRawX = 0f
        private var lastRawY = 0f
        private var downRawX = 0f
        private var downRawY = 0f

        private enum class Mode { NONE, JOYSTICK, DRAG_WINDOW }

        private val panelFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(226, 245, 247, 251)
            style = Paint.Style.FILL
        }
        private val panelBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 210, 216, 226)
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * density
        }
        private val padFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 232, 237, 246)
            style = Paint.Style.FILL
        }
        private val crosshairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(95, 100, 116, 139)
            strokeWidth = 1f * density
        }
        private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(37, 99, 235)
            style = Paint.Style.FILL
        }
        private val thumbInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        private val btnFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 234, 238, 246)
            style = Paint.Style.FILL
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 24, 27)
            textSize = 11.5f * density
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 10f * density
            textAlign = Paint.Align.CENTER
        }

        private val panelRect = RectF()
        private val leftBtnRect = RectF()
        private val rightBtnRect = RectF()

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()

            if (collapsed) {
                val r = min(w, h) / 2f - 2f * density
                canvas.drawCircle(w / 2f, h / 2f, r, panelFill)
                canvas.drawCircle(w / 2f, h / 2f, r, panelBorder)
                canvas.drawCircle(w / 2f, h / 2f, r * 0.44f, thumbPaint)
                textPaint.color = Color.WHITE
                canvas.drawText("摇", w / 2f, h / 2f + 4f * density, textPaint)
                textPaint.color = Color.rgb(24, 24, 27)
                return
            }

            panelRect.set(2f * density, 2f * density, w - 2f * density, h - 2f * density)
            val corner = 24f * density
            canvas.drawRoundRect(panelRect, corner, corner, panelFill)
            canvas.drawRoundRect(panelRect, corner, corner, panelBorder)

            // Drag handle bar
            val barW = 34f * density
            val barH = 4f * density
            canvas.drawRoundRect(
                w / 2f - barW / 2f, 10f * density,
                w / 2f + barW / 2f, 10f * density + barH,
                barH / 2f, barH / 2f, crosshairPaint
            )

            // Circular joystick pad
            val cx = w / 2f
            val cy = 90f * density
            val padRadius = 60f * density
            canvas.drawCircle(cx, cy, padRadius, padFill)
            canvas.drawCircle(cx, cy, padRadius, panelBorder)

            // Crosshair + N indicator
            canvas.drawLine(cx - padRadius + 10f * density, cy, cx + padRadius - 10f * density, cy, crosshairPaint)
            canvas.drawLine(cx, cy - padRadius + 10f * density, cx, cy + padRadius - 10f * density, crosshairPaint)
            canvas.drawText("N", cx, cy - padRadius + 14f * density, subTextPaint)

            // Thumb
            val maxTravel = padRadius - 18f * density
            val tx = cx + thumbNormX * maxTravel
            val ty = cy + thumbNormY * maxTravel
            canvas.drawCircle(tx, ty, 19f * density, thumbPaint)
            canvas.drawCircle(tx, ty, 7f * density, thumbInnerPaint)

            // Bottom symmetrical buttons (exact same size & centered text)
            val btnTop = h - 46f * density
            val btnBottom = h - 12f * density
            val gap = 8f * density
            val sidePad = 12f * density
            val btnW = (w - sidePad * 2f - gap) / 2f
            leftBtnRect.set(sidePad, btnTop, sidePad + btnW, btnBottom)
            rightBtnRect.set(sidePad + btnW + gap, btnTop, w - sidePad, btnBottom)

            val btnCorner = 14f * density
            canvas.drawRoundRect(leftBtnRect, btnCorner, btnCorner, btnFill)
            canvas.drawRoundRect(leftBtnRect, btnCorner, btnCorner, panelBorder)
            canvas.drawRoundRect(rightBtnRect, btnCorner, btnCorner, btnFill)
            canvas.drawRoundRect(rightBtnRect, btnCorner, btnCorner, panelBorder)

            val cfgSpeed = SimulationStateHub.config.value.speedMps
            val speedText = if (cfgSpeed > 0f) speedLabels[speedIdx] else "步行"
            val textY = (btnTop + btnBottom) / 2f + 4f * density
            canvas.drawText(speedText, leftBtnRect.centerX(), textY, textPaint)
            canvas.drawText("收起", rightBtnRect.centerX(), textY, textPaint)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val w = width.toFloat()
            val cx = w / 2f
            val cy = 90f * density
            val padRadius = 60f * density

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    downRawX = event.rawX
                    downRawY = event.rawY

                    if (collapsed) {
                        activeMode = Mode.DRAG_WINDOW
                        return true
                    }

                    val distFromCenter = hypot((event.x - cx).toDouble(), (event.y - cy).toDouble())
                    if (distFromCenter <= padRadius + 10f * density) {
                        activeMode = Mode.JOYSTICK
                        ensureJoystickMode()
                        updateThumb(event.x - cx, event.y - cy, padRadius - 18f * density)
                        return true
                    }

                    if (leftBtnRect.contains(event.x, event.y)) {
                        speedIdx = (speedIdx + 1) % speedPresets.size
                        val current = SimulationStateHub.config.value
                        SimulationStateHub.updateConfig(
                            current.copy(
                                mode = SimulationMode.JOYSTICK,
                                speedMps = speedPresets[speedIdx]
                            )
                        )
                        invalidate()
                        return true
                    }

                    if (rightBtnRect.contains(event.x, event.y)) {
                        collapsed = true
                        onToggleCollapse?.invoke(true)
                        invalidate()
                        return true
                    }

                    activeMode = Mode.DRAG_WINDOW
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    if (activeMode == Mode.JOYSTICK) {
                        updateThumb(event.x - cx, event.y - cy, padRadius - 18f * density)
                    } else if (activeMode == Mode.DRAG_WINDOW) {
                        val dx = event.rawX - lastRawX
                        val dy = event.rawY - lastRawY
                        lastRawX = event.rawX
                        lastRawY = event.rawY
                        onMoveWindow?.invoke(dx, dy)
                    }
                    return true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (activeMode == Mode.JOYSTICK) {
                        thumbNormX = 0f
                        thumbNormY = 0f
                        SimulationStateHub.setJoystickVector(0f, 0f)
                        invalidate()
                    } else if (activeMode == Mode.DRAG_WINDOW && collapsed) {
                        val moved = hypot((event.rawX - downRawX).toDouble(), (event.rawY - downRawY).toDouble())
                        if (moved < 8f * density) {
                            collapsed = false
                            onToggleCollapse?.invoke(false)
                            invalidate()
                        }
                    }
                    activeMode = Mode.NONE
                    return true
                }
            }
            return super.onTouchEvent(event)
        }

        private fun ensureJoystickMode() {
            val current = SimulationStateHub.config.value
            if (current.mode != SimulationMode.JOYSTICK) {
                SimulationStateHub.updateConfig(
                    current.copy(
                        mode = SimulationMode.JOYSTICK,
                        speedMps = speedPresets[speedIdx]
                    )
                )
            }
        }

        private fun updateThumb(dx: Float, dy: Float, maxTravel: Float) {
            val r = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            val clamped = min(r, maxTravel)
            val angle = atan2(dy, dx)
            thumbNormX = if (maxTravel > 0f) (clamped * cos(angle)) / maxTravel else 0f
            thumbNormY = if (maxTravel > 0f) (clamped * sin(angle)) / maxTravel else 0f
            // Screen Y down is South, so invert Y for North (+1)
            SimulationStateHub.setJoystickVector(thumbNormX, -thumbNormY)
            invalidate()
        }
    }
}
