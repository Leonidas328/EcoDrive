package com.ecodrive.app.car

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import com.ecodrive.app.model.FeedbackEvent
import com.ecodrive.app.model.LiveRunState
import com.ecodrive.app.model.RunStatus
import kotlin.math.min

/**
 * Clean matte OLED cluster renderer for Android Auto.
 * Shows only what a driver actually needs at a glance:
 * - Big 0–100 Drive Score + Grade (S/A/B/C/D)
 * - Live Speed (km/h) ring
 * - Single plain-English coaching line
 * - Distance / Hard Brakes / Smoothness bottom strip
 */
class NfsHudSurfaceRenderer(
    private val stateProvider: () -> LiveRunState
) : SurfaceCallback {

    private val handler = Handler(Looper.getMainLooper())
    private var surfaceContainer: SurfaceContainer? = null
    private var visibleArea: Rect? = null
    private var stableArea: Rect? = null
    private var isRendering = false

    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_SURFACE
        style = Paint.Style.FILL
    }
    private val hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_HAIRLINE
        strokeWidth = 2f
        style = Paint.Style.STROKE
    }
    private val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_PRIMARY
        typeface = Typeface.create("monospace", Typeface.BOLD)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_MUTED
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val arcTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_HAIRLINE
        strokeWidth = 10f
        strokeCap = Paint.Cap.ROUND
        style = Paint.Style.STROKE
    }
    private val arcFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 10f
        strokeCap = Paint.Cap.ROUND
        style = Paint.Style.STROKE
    }
    private val tempRect = RectF()

    private val renderRunnable = object : Runnable {
        override fun run() {
            if (!isRendering) return
            drawFrame()
            handler.postDelayed(this, FRAME_DELAY_MS)
        }
    }

    override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
        this.surfaceContainer = surfaceContainer
        if (!isRendering) {
            isRendering = true
            handler.post(renderRunnable)
        }
    }

    override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
        isRendering = false
        handler.removeCallbacks(renderRunnable)
        this.surfaceContainer = null
    }

    override fun onVisibleAreaChanged(visibleArea: Rect) {
        this.visibleArea = Rect(visibleArea)
    }

    override fun onStableAreaChanged(stableArea: Rect) {
        this.stableArea = Rect(stableArea)
    }

    fun release() {
        isRendering = false
        handler.removeCallbacks(renderRunnable)
        surfaceContainer = null
    }

    private fun drawFrame() {
        val container = surfaceContainer ?: return
        val surface = container.surface ?: return
        if (!surface.isValid) return

        val canvas = try {
            surface.lockCanvas(null)
        } catch (_: Throwable) {
            return
        } ?: return

        try {
            renderCluster(canvas, container.width.toFloat(), container.height.toFloat(), stateProvider())
        } finally {
            runCatching { surface.unlockCanvasAndPost(canvas) }
        }
    }

    private fun renderCluster(canvas: Canvas, width: Float, height: Float, state: LiveRunState) {
        canvas.drawColor(COLOR_VOID)

        val area = stableArea ?: visibleArea ?: Rect(0, 0, width.toInt(), height.toInt())
        val pad = min(area.width(), area.height()) * 0.055f
        val left = area.left + pad
        val top = area.top + pad
        val right = area.right - pad
        val bottom = area.bottom - pad
        val safeW = (right - left).coerceAtLeast(240f)
        val safeH = (bottom - top).coerceAtLeast(180f)

        val accent = when {
            state.feedback == FeedbackEvent.HARSH_BRAKE || state.feedback == FeedbackEvent.HARD_LAUNCH -> COLOR_CORAL
            state.score >= 78 -> COLOR_MINT
            state.score >= 58 -> COLOR_AMBER
            else -> COLOR_CORAL
        }

        // Top mode indicator
        val mode = when {
            state.status == RunStatus.ACTIVE && state.isDemoMode -> "ECODRIVE  ·  SIMULATED DEMO"
            state.status == RunStatus.ACTIVE -> "ECODRIVE  ·  ${state.tripType.label.uppercase()}"
            else -> "ECODRIVE"
        }
        labelPaint.textSize = (safeH * 0.04f).coerceIn(13f, 20f)
        labelPaint.color = COLOR_TEXT_MUTED
        labelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(mode, left, top + labelPaint.textSize, labelPaint)

        // Top-right Grade pill
        monoPaint.textSize = (safeH * 0.11f).coerceIn(24f, 48f)
        monoPaint.color = accent
        monoPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("GRADE ${state.grade.letter}", right, top + monoPaint.textSize * 0.85f, monoPaint)

        // Left: 0–100 Drive Score + plain-English coaching line
        val midY = top + safeH * 0.48f
        labelPaint.textSize = (safeH * 0.04f).coerceIn(12f, 20f)
        labelPaint.color = COLOR_TEXT_MUTED
        labelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("DRIVE SCORE (0–100)", left, midY - safeH * 0.14f, labelPaint)

        monoPaint.textSize = (safeH * 0.24f).coerceIn(52f, 118f)
        monoPaint.color = COLOR_TEXT_PRIMARY
        monoPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("${state.score}", left, midY + safeH * 0.07f, monoPaint)

        labelPaint.textSize = (safeH * 0.046f).coerceIn(14f, 22f)
        labelPaint.color = if (state.feedback == FeedbackEvent.HARSH_BRAKE || state.feedback == FeedbackEvent.HARD_LAUNCH) COLOR_CORAL else COLOR_TEXT_PRIMARY
        val msg = state.eventMessage.take(48)
        canvas.drawText(msg, left, midY + safeH * 0.18f, labelPaint)

        // Right: Speed ring mirroring 0–100 Drive Score
        val radius = min(safeW * 0.16f, safeH * 0.24f).coerceIn(56f, 120f)
        val cx = right - radius - 16f
        val cy = midY
        tempRect.set(cx - radius, cy - radius, cx + radius, cy + radius)
        canvas.drawArc(tempRect, 140f, 260f, false, arcTrackPaint)
        val sweep = (state.score / 100f).coerceIn(0f, 1f) * 260f
        arcFillPaint.color = accent
        canvas.drawArc(tempRect, 140f, sweep, false, arcFillPaint)

        monoPaint.textSize = (radius * 0.56f).coerceIn(24f, 58f)
        monoPaint.color = COLOR_TEXT_PRIMARY
        monoPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("${state.speedKmh.toInt()}", cx, cy + monoPaint.textSize * 0.22f, monoPaint)

        labelPaint.textSize = (radius * 0.18f).coerceIn(11f, 18f)
        labelPaint.color = COLOR_TEXT_MUTED
        labelPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("KM/H", cx, cy + radius * 0.45f, labelPaint)

        // Bottom clean stats strip: Distance | Hard Brakes | Clean Stops
        val stripH = (safeH * 0.14f).coerceIn(48f, 70f)
        val stripTop = bottom - stripH
        tempRect.set(left, stripTop, right, bottom)
        canvas.drawRoundRect(tempRect, 16f, 16f, cardPaint)
        canvas.drawRoundRect(tempRect, 16f, 16f, hairlinePaint)

        val cellW = (right - left) / 3f
        drawStat(canvas, left + cellW * 0.5f, stripTop, stripH, "DISTANCE", String.format("%.1f km", state.distanceKm), COLOR_TEXT_PRIMARY)
        drawStat(canvas, left + cellW * 1.5f, stripTop, stripH, "HARD BRAKES", "${state.harshBrakeCount}", if (state.harshBrakeCount > 0) COLOR_CORAL else COLOR_MINT)
        drawStat(canvas, left + cellW * 2.5f, stripTop, stripH, "SMOOTHNESS", "${state.smoothnessPct}%", accent)
    }

    private fun drawStat(canvas: Canvas, cx: Float, top: Float, h: Float, label: String, value: String, color: Int) {
        labelPaint.textSize = (h * 0.22f).coerceIn(10f, 15f)
        labelPaint.color = COLOR_TEXT_MUTED
        labelPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(label, cx, top + h * 0.38f, labelPaint)

        monoPaint.textSize = (h * 0.34f).coerceIn(14f, 24f)
        monoPaint.color = color
        monoPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(value, cx, top + h * 0.78f, monoPaint)
    }

    companion object {
        private const val FRAME_DELAY_MS = 33L
        private val COLOR_VOID = Color.parseColor("#07080A")
        private val COLOR_SURFACE = Color.parseColor("#101217")
        private val COLOR_HAIRLINE = Color.parseColor("#20252F")
        private val COLOR_MINT = Color.parseColor("#2EE59D")
        private val COLOR_AMBER = Color.parseColor("#FFB547")
        private val COLOR_CORAL = Color.parseColor("#FF5566")
        private val COLOR_TEXT_PRIMARY = Color.parseColor("#F6F7F9")
        private val COLOR_TEXT_MUTED = Color.parseColor("#667085")
    }
}
