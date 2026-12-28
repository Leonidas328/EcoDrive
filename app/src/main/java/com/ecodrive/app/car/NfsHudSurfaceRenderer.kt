package com.ecodrive.app.car

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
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
 * Custom Canvas renderer for the Android Auto car screen Surface.
 * Delivers an NFS-inspired, high-contrast dark neon Eco-HUD while respecting
 * visibleArea and stableArea bounds from the car host.
 */
class NfsHudSurfaceRenderer(
    private val stateProvider: () -> LiveRunState
) : SurfaceCallback {

    private val handler = Handler(Looper.getMainLooper())
    private var surfaceContainer: SurfaceContainer? = null
    private var visibleArea: Rect? = null
    private var stableArea: Rect? = null
    private var isRendering = false
    private var gridOffset = 0f

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(40, 0, 229, 255)
        strokeWidth = 2f
        style = Paint.Style.STROKE
    }
    private val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(215, 13, 21, 34)
        style = Paint.Style.FILL
    }
    private val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(140, 0, 229, 255)
        strokeWidth = 2.5f
        style = Paint.Style.STROKE
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_PRIMARY
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT_MUTED
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val arcTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(80, 255, 255, 255)
        strokeWidth = 18f
        strokeCap = Paint.Cap.ROUND
        style = Paint.Style.STROKE
    }
    private val arcFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 18f
        strokeCap = Paint.Cap.ROUND
        style = Paint.Style.STROKE
    }
    private val barBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(65, 255, 255, 255)
        style = Paint.Style.FILL
    }
    private val barFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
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
            val state = stateProvider()
            renderHud(canvas, container.width.toFloat(), container.height.toFloat(), state)
        } finally {
            runCatching { surface.unlockCanvasAndPost(canvas) }
        }
    }

    private fun renderHud(canvas: Canvas, width: Float, height: Float, state: LiveRunState) {
        // 1. Background gradient
        bgPaint.shader = LinearGradient(
            0f, 0f, 0f, height,
            COLOR_BG_TOP, COLOR_BG_BOTTOM,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        // 2. Subtle animated NFS horizon grid
        val speedFactor = if (state.status == RunStatus.ACTIVE) (state.speedKmh / 60f).coerceIn(0.2f, 2.2f) else 0.15f
        gridOffset = (gridOffset + speedFactor * 3.5f) % 48f
        val horizonY = height * 0.62f
        val centerX = width * 0.5f

        gridPaint.color = Color.argb(38, 0, 229, 255)
        for (i in -6..6) {
            val bottomX = centerX + i * (width / 6.5f)
            canvas.drawLine(centerX + i * 24f, horizonY, bottomX, height, gridPaint)
        }
        var y = horizonY + gridOffset
        while (y < height) {
            val alpha = (((y - horizonY) / (height - horizonY)) * 60f).toInt().coerceIn(8, 60)
            gridPaint.color = Color.argb(alpha, 0, 229, 255)
            canvas.drawLine(0f, y, width, y, gridPaint)
            y += 48f
        }

        // Compute safe drawing bounds respecting Car host chrome
        val area = stableArea ?: visibleArea ?: Rect(0, 0, width.toInt(), height.toInt())
        val pad = min(area.width(), area.height()) * 0.045f
        val left = area.left + pad
        val top = area.top + pad
        val right = area.right - pad
        val bottom = area.bottom - pad
        val safeW = (right - left).coerceAtLeast(240f)
        val safeH = (bottom - top).coerceAtLeast(180f)

        val accentColor = when (state.feedback) {
            FeedbackEvent.HARSH_BRAKE, FeedbackEvent.HARD_LAUNCH -> COLOR_CORAL
            FeedbackEvent.BOOST_READY -> COLOR_EMERALD
            FeedbackEvent.GREEN_WAVE, FeedbackEvent.GENTLE_BRAKE -> COLOR_CYAN
            FeedbackEvent.NONE -> if (state.ecoBoostPct >= 75f) COLOR_EMERALD else COLOR_CYAN
        }

        // 3. Top Header Row: Brand/Mode Badge (Left) + Live Rank Card (Right)
        val modeText = when {
            state.status == RunStatus.ACTIVE && state.isDemoMode -> "ECODRIVE  •  DEMO RUN"
            state.status == RunStatus.ACTIVE -> "ECODRIVE  •  LIVE"
            state.status == RunStatus.FINISHED -> "RUN COMPLETE"
            else -> "ECODRIVE  •  READY"
        }
        pillPaint.color = Color.argb(200, 14, 24, 38)
        tempRect.set(left, top, left + safeW * 0.36f, top + 46f)
        canvas.drawRoundRect(tempRect, 23f, 23f, pillPaint)
        cardStrokePaint.color = accentColor
        canvas.drawRoundRect(tempRect, 23f, 23f, cardStrokePaint)

        labelPaint.textSize = (safeH * 0.042f).coerceIn(14f, 24f)
        labelPaint.color = accentColor
        labelPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(modeText, tempRect.centerX(), tempRect.centerY() + labelPaint.textSize * 0.34f, labelPaint)

        // Top-right Rank card
        val rankCardW = (safeW * 0.34f).coerceIn(170f, 340f)
        val rankCardH = (safeH * 0.24f).coerceIn(78f, 128f)
        tempRect.set(right - rankCardW, top, right, top + rankCardH)
        canvas.drawRoundRect(tempRect, 20f, 20f, cardFillPaint)
        cardStrokePaint.color = if (state.currentRank <= 3) COLOR_EMERALD else COLOR_CYAN
        canvas.drawRoundRect(tempRect, 20f, 20f, cardStrokePaint)

        labelPaint.textSize = (rankCardH * 0.19f).coerceIn(12f, 20f)
        labelPaint.color = COLOR_TEXT_MUTED
        labelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("IRL RANK", tempRect.left + 20f, tempRect.top + rankCardH * 0.28f, labelPaint)

        textPaint.textSize = (rankCardH * 0.48f).coerceIn(28f, 56f)
        textPaint.color = if (state.currentRank <= 3) COLOR_EMERALD else COLOR_TEXT_PRIMARY
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("#${state.currentRank}", tempRect.left + 20f, tempRect.top + rankCardH * 0.72f, textPaint)

        labelPaint.textSize = (rankCardH * 0.22f).coerceIn(12f, 22f)
        labelPaint.color = COLOR_TEXT_MUTED
        labelPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("/ ${state.totalDrivers}", tempRect.right - 20f, tempRect.top + rankCardH * 0.68f, labelPaint)

        val gapLabel = if (state.gapToNextRival > 0) {
            "-${state.gapToNextRival} PTS TO ${state.nextRivalCallsign}"
        } else {
            "P1 LEADER!"
        }
        labelPaint.textSize = (rankCardH * 0.17f).coerceIn(11f, 18f)
        labelPaint.color = if (state.gapToNextRival == 0) COLOR_EMERALD else COLOR_AMBER
        labelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(gapLabel, tempRect.left + 20f, tempRect.bottom - 14f, labelPaint)

        // 4. Left Hero Score + Combo Multiplier
        val heroCenterY = top + safeH * 0.44f
        labelPaint.textSize = (safeH * 0.045f).coerceIn(14f, 24f)
        labelPaint.color = COLOR_TEXT_MUTED
        labelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("ECO SCORE", left + 8f, heroCenterY - safeH * 0.11f, labelPaint)

        textPaint.textSize = (safeH * 0.22f).coerceIn(52f, 118f)
        textPaint.color = COLOR_TEXT_PRIMARY
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(state.score.toString(), left + 6f, heroCenterY + safeH * 0.06f, textPaint)

        // Combo pill right below score
        val comboText = String.format("COMBO x%.1f", state.comboMultiplier)
        val comboW = (safeW * 0.24f).coerceIn(140f, 240f)
        val comboTop = heroCenterY + safeH * 0.11f
        tempRect.set(left + 6f, comboTop, left + 6f + comboW, comboTop + 44f)
        pillPaint.color = Color.argb(60, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        canvas.drawRoundRect(tempRect, 14f, 14f, pillPaint)
        cardStrokePaint.color = accentColor
        canvas.drawRoundRect(tempRect, 14f, 14f, cardStrokePaint)

        textPaint.textSize = (safeH * 0.048f).coerceIn(15f, 26f)
        textPaint.color = accentColor
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(comboText, tempRect.centerX(), tempRect.centerY() + textPaint.textSize * 0.34f, textPaint)

        // Live event feedback chip next to combo
        if (state.feedback != FeedbackEvent.NONE) {
            val fbX = tempRect.right + 18f
            labelPaint.textSize = (safeH * 0.046f).coerceIn(14f, 24f)
            labelPaint.color = accentColor
            labelPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(state.feedback.label, fbX, tempRect.centerY() + labelPaint.textSize * 0.34f, labelPaint)
        }

        // 5. Right Eco-Boost Radial Arc Gauge
        val gaugeRadius = (min(safeW * 0.16f, safeH * 0.25f)).coerceIn(58f, 128f)
        val gaugeCx = right - gaugeRadius - 24f
        val gaugeCy = top + safeH * 0.54f
        tempRect.set(gaugeCx - gaugeRadius, gaugeCy - gaugeRadius, gaugeCx + gaugeRadius, gaugeCy + gaugeRadius)

        canvas.drawArc(tempRect, 135f, 270f, false, arcTrackPaint)
        val sweep = (state.ecoBoostPct / 100f).coerceIn(0f, 1f) * 270f
        arcFillPaint.color = accentColor
        canvas.drawArc(tempRect, 135f, sweep, false, arcFillPaint)

        textPaint.textSize = (gaugeRadius * 0.44f).coerceIn(22f, 52f)
        textPaint.color = COLOR_TEXT_PRIMARY
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("${state.speedKmh.toInt()}", gaugeCx, gaugeCy + textPaint.textSize * 0.22f, textPaint)

        labelPaint.textSize = (gaugeRadius * 0.18f).coerceIn(11f, 20f)
        labelPaint.color = COLOR_TEXT_MUTED
        canvas.drawText("KM/H", gaugeCx, gaugeCy + gaugeRadius * 0.44f, labelPaint)

        labelPaint.color = accentColor
        canvas.drawText("BOOST ${state.ecoBoostPct.toInt()}%", gaugeCx, gaugeCy + gaugeRadius * 0.78f, labelPaint)

        // 6. Bottom Telemetry Bar
        val barH = (safeH * 0.16f).coerceIn(56f, 84f)
        val barTop = bottom - barH
        tempRect.set(left, barTop, right, bottom)
        canvas.drawRoundRect(tempRect, 18f, 18f, cardFillPaint)
        cardStrokePaint.color = Color.argb(95, 0, 229, 255)
        canvas.drawRoundRect(tempRect, 18f, 18f, cardStrokePaint)

        val cellW = (right - left) / 3f
        drawMetricBar(canvas, left + 20f, barTop, cellW - 36f, barH, "SMOOTH", state.smoothnessPct, COLOR_CYAN)
        drawMetricBar(canvas, left + cellW + 16f, barTop, cellW - 36f, barH, "BRAKE", state.brakingPct, COLOR_EMERALD)
        drawMetricBar(canvas, left + cellW * 2f + 16f, barTop, cellW - 36f, barH, "STEADY", state.consistencyPct, COLOR_AMBER)
    }

    private fun drawMetricBar(
        canvas: Canvas,
        x: Float,
        top: Float,
        width: Float,
        height: Float,
        label: String,
        pct: Int,
        color: Int
    ) {
        val labelY = top + height * 0.38f
        labelPaint.textSize = (height * 0.24f).coerceIn(11f, 18f)
        labelPaint.color = COLOR_TEXT_MUTED
        labelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(label, x, labelY, labelPaint)

        labelPaint.color = color
        labelPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("$pct%", x + width, labelY, labelPaint)

        val trackTop = top + height * 0.56f
        val trackBottom = trackTop + (height * 0.22f).coerceIn(8f, 16f)
        tempRect.set(x, trackTop, x + width, trackBottom)
        canvas.drawRoundRect(tempRect, 8f, 8f, barBgPaint)

        val fillW = width * (pct / 100f).coerceIn(0f, 1f)
        tempRect.set(x, trackTop, x + fillW, trackBottom)
        barFillPaint.color = color
        canvas.drawRoundRect(tempRect, 8f, 8f, barFillPaint)
    }

    companion object {
        private const val FRAME_DELAY_MS = 33L // ~30 fps smooth, battery-friendly
        private val COLOR_BG_TOP = Color.parseColor("#060A12")
        private val COLOR_BG_BOTTOM = Color.parseColor("#0C1628")
        private val COLOR_CYAN = Color.parseColor("#00E5FF")
        private val COLOR_EMERALD = Color.parseColor("#00E676")
        private val COLOR_AMBER = Color.parseColor("#FFAB00")
        private val COLOR_CORAL = Color.parseColor("#FF5252")
        private val COLOR_TEXT_PRIMARY = Color.parseColor("#F5F9FF")
        private val COLOR_TEXT_MUTED = Color.parseColor("#8FA3BF")
    }
}
