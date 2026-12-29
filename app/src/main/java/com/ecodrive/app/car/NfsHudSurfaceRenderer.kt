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
 * Refined matte OLED digital cluster renderer for Android Auto.
 * Inspired by Polestar / Porsche Taycan HMI: zero clutter, crisp hairline dividers,
 * thin Signal Mint Eco-Boost arc, high-contrast tabular digits.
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
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_PRIMARY
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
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
    private val barBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_HAIRLINE
        style = Paint.Style.FILL
    }
    private val barFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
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
        val pad = min(area.width(), area.height()) * 0.05f
        val left = area.left + pad
        val top = area.top + pad
        val right = area.right - pad
        val bottom = area.bottom - pad
        val safeW = (right - left).coerceAtLeast(240f)
        val safeH = (bottom - top).coerceAtLeast(180f)

        val accent = when (state.feedback) {
            FeedbackEvent.HARSH_BRAKE, FeedbackEvent.HARD_LAUNCH -> COLOR_CORAL
            else -> COLOR_MINT
        }

        // Top subtle status line
        val mode = when {
            state.status == RunStatus.ACTIVE && state.isDemoMode -> "ECODRIVE  ·  DEMO"
            state.status == RunStatus.ACTIVE -> "ECODRIVE  ·  LIVE"
            else -> "ECODRIVE"
        }
        labelPaint.textSize = (safeH * 0.042f).coerceIn(13f, 22f)
        labelPaint.color = COLOR_TEXT_MUTED
        labelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(mode, left, top + labelPaint.textSize, labelPaint)

        // Top-right Rank indicator
        monoPaint.textSize = (safeH * 0.095f).coerceIn(22f, 44f)
        monoPaint.color = if (state.currentRank <= 3) COLOR_MINT else COLOR_TEXT_PRIMARY
        monoPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("#${state.currentRank}/${state.totalDrivers}", right, top + monoPaint.textSize * 0.85f, monoPaint)

        val gapLabel = if (state.gapToNextRival > 0) {
            "-${state.gapToNextRival} PTS TO ${state.nextRivalCallsign}"
        } else {
            "LEADING"
        }
        labelPaint.textSize = (safeH * 0.038f).coerceIn(12f, 19f)
        labelPaint.color = if (state.gapToNextRival > 0) COLOR_AMBER else COLOR_MINT
        labelPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(gapLabel, right, top + monoPaint.textSize + labelPaint.textSize + 6f, labelPaint)

        // Left: Eco Score + Multiplier
        val midY = top + safeH * 0.48f
        labelPaint.textSize = (safeH * 0.04f).coerceIn(12f, 20f)
        labelPaint.color = COLOR_TEXT_MUTED
        labelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("ECO SCORE", left, midY - safeH * 0.14f, labelPaint)

        monoPaint.textSize = (safeH * 0.22f).coerceIn(48f, 112f)
        monoPaint.color = COLOR_TEXT_PRIMARY
        monoPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("%,d".format(state.score), left, midY + safeH * 0.06f, monoPaint)

        val subText = if (state.feedback != FeedbackEvent.NONE) {
            String.format("x%.1f  ·  %s", state.comboMultiplier, state.feedback.label)
        } else {
            String.format("x%.1f  ·  BOOST %d%%", state.comboMultiplier, state.ecoBoostPct.toInt())
        }
        labelPaint.textSize = (safeH * 0.048f).coerceIn(14f, 24f)
        labelPaint.color = accent
        canvas.drawText(subText, left, midY + safeH * 0.16f, labelPaint)

        // Right: Thin calibrated speed + boost ring
        val radius = min(safeW * 0.16f, safeH * 0.24f).coerceIn(56f, 120f)
        val cx = right - radius - 16f
        val cy = midY
        tempRect.set(cx - radius, cy - radius, cx + radius, cy + radius)
        canvas.drawArc(tempRect, 140f, 260f, false, arcTrackPaint)
        val sweep = (state.ecoBoostPct / 100f).coerceIn(0f, 1f) * 260f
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

        // Clean single-row matte bottom telemetry strip
        val stripH = (safeH * 0.14f).coerceIn(48f, 72f)
        val stripTop = bottom - stripH
        tempRect.set(left, stripTop, right, bottom)
        canvas.drawRoundRect(tempRect, 16f, 16f, cardPaint)
        canvas.drawRoundRect(tempRect, 16f, 16f, hairlinePaint)

        val cellW = (right - left) / 3f
        drawBarCell(canvas, left + 20f, stripTop, cellW - 40f, stripH, "SMOOTH", state.smoothnessPct, accent)
        drawBarCell(canvas, left + cellW + 20f, stripTop, cellW - 40f, stripH, "BRAKE", state.brakingPct, accent)
        drawBarCell(canvas, left + cellW * 2f + 20f, stripTop, cellW - 40f, stripH, "STEADY", state.consistencyPct, accent)
    }

    private fun drawBarCell(
        canvas: Canvas,
        x: Float,
        top: Float,
        w: Float,
        h: Float,
        label: String,
        pct: Int,
        color: Int
    ) {
        val labelY = top + h * 0.40f
        labelPaint.textSize = (h * 0.23f).coerceIn(11f, 17f)
        labelPaint.color = COLOR_TEXT_MUTED
        labelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(label, x, labelY, labelPaint)

        monoPaint.textSize = (h * 0.25f).coerceIn(12f, 18f)
        monoPaint.color = COLOR_TEXT_PRIMARY
        monoPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("$pct%", x + w, labelY, monoPaint)

        val trackTop = top + h * 0.62f
        val trackBottom = trackTop + 6f
        tempRect.set(x, trackTop, x + w, trackBottom)
        canvas.drawRoundRect(tempRect, 3f, 3f, barBgPaint)

        tempRect.set(x, trackTop, x + w * (pct / 100f).coerceIn(0f, 1f), trackBottom)
        barFillPaint.color = color
        canvas.drawRoundRect(tempRect, 3f, 3f, barFillPaint)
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
